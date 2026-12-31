package dev.kurucan.vision

import kotlin.math.acos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Fixed-capacity, zero-allocation timestamped head-pose ring buffer.
 *
 * Stores unit quaternions (x, y, z, w) in a single monotonic timestamp domain so camera/hand
 * frames can be projected with the pose from capture time rather than the current render pose.
 * Mismatched domains, empty buffers, resets (e.g. recenter), and stale timestamps fail explicitly.
 */
class HeadPoseBuffer(
    private val capacity: Int = DEFAULT_CAPACITY,
    private val maxStaleNs: Long = DEFAULT_MAX_STALE_NS,
    private val maxFutureSkewNs: Long = DEFAULT_MAX_FUTURE_SKEW_NS,
    val domain: TimestampDomain = TimestampDomain.ELAPSED_REALTIME_NANOS,
) {
    init {
        require(capacity >= 2) { "capacity must be >= 2" }
        require(maxStaleNs > 0L) { "maxStaleNs must be > 0" }
    }

    enum class TimestampDomain {
        ELAPSED_REALTIME_NANOS,
        UPTIME_NANOS,
        UNKNOWN,
    }

    enum class LookupStatus {
        EXACT,
        INTERPOLATED,
        CLAMPED_RECENT,
        STALE,
        EMPTY,
        DOMAIN_MISMATCH,
    }

    private val lock = Any()
    private val stamps = LongArray(capacity)
    private val quats = FloatArray(capacity * 4)
    private var head = 0 // index of oldest entry when full, or 0 while filling
    private var count = 0
    var epoch = 0L
        private set

    fun size(): Int = synchronized(lock) { count }

    fun reset() {
        synchronized(lock) {
            head = 0
            count = 0
            epoch++
        }
    }

    /**
     * Records a quaternion sample in [sampleDomain]. Returns false if rejected due to domain
     * mismatch, non-finite values, or backward timestamp ordering.
     */
    fun record(
        timestampNs: Long,
        qx: Float,
        qy: Float,
        qz: Float,
        qw: Float,
        sampleDomain: TimestampDomain = domain,
    ): Boolean {
        if (sampleDomain != domain || sampleDomain == TimestampDomain.UNKNOWN) return false
        if (timestampNs <= 0L) return false
        if (!qx.isFinite() || !qy.isFinite() || !qz.isFinite() || !qw.isFinite()) return false
        val norm = sqrt(qx * qx + qy * qy + qz * qz + qw * qw)
        if (!norm.isFinite() || norm < 1e-5f) return false
        val nx = qx / norm
        val ny = qy / norm
        val nz = qz / norm
        val nw = qw / norm
        synchronized(lock) {
            if (count > 0) {
                val lastIdx = (head + count - 1) % capacity
                val lastStamp = stamps[lastIdx]
                if (timestampNs < lastStamp) {
                    // Large backward jump usually means a clock reset; drop stale history cleanly.
                    if (lastStamp - timestampNs > RESET_BACKWARD_JUMP_NS) {
                        head = 0
                        count = 0
                        epoch++
                    } else {
                        return false
                    }
                } else if (timestampNs == lastStamp) {
                    val o = lastIdx * 4
                    quats[o] = nx; quats[o + 1] = ny; quats[o + 2] = nz; quats[o + 3] = nw
                    return true
                }
            }
            val writeIdx = if (count < capacity) {
                (head + count).also { count++ } % capacity
            } else {
                head.also { head = (head + 1) % capacity }
            }
            stamps[writeIdx] = timestampNs
            val o = writeIdx * 4
            quats[o] = nx; quats[o + 1] = ny; quats[o + 2] = nz; quats[o + 3] = nw
            return true
        }
    }

    /**
     * Looks up the pose at [queryTimestampNs] in [queryDomain]. Writes unit quaternion (x,y,z,w)
     * into [outQuat] only when status is [LookupStatus.EXACT], [LookupStatus.INTERPOLATED], or
     * [LookupStatus.CLAMPED_RECENT].
     */
    fun sampleAt(
        queryTimestampNs: Long,
        queryDomain: TimestampDomain,
        outQuat: FloatArray,
        nowNs: Long = queryTimestampNs,
    ): LookupStatus {
        require(outQuat.size >= 4) { "outQuat must have length >= 4" }
        if (queryDomain != domain || queryDomain == TimestampDomain.UNKNOWN) return LookupStatus.DOMAIN_MISMATCH
        if (queryTimestampNs <= 0L) return LookupStatus.STALE
        if (nowNs - queryTimestampNs > maxStaleNs) return LookupStatus.STALE
        synchronized(lock) {
            if (count == 0) return LookupStatus.EMPTY
            val oldestIdx = head
            val newestIdx = (head + count - 1) % capacity
            val oldestStamp = stamps[oldestIdx]
            val newestStamp = stamps[newestIdx]
            if (queryTimestampNs < oldestStamp) return LookupStatus.STALE
            if (queryTimestampNs > newestStamp) {
                return if (queryTimestampNs - newestStamp <= maxFutureSkewNs) {
                    copyQuat(newestIdx, outQuat)
                    LookupStatus.CLAMPED_RECENT
                } else {
                    LookupStatus.STALE
                }
            }
            if (queryTimestampNs == newestStamp) {
                copyQuat(newestIdx, outQuat)
                return LookupStatus.EXACT
            }
            if (queryTimestampNs == oldestStamp) {
                copyQuat(oldestIdx, outQuat)
                return LookupStatus.EXACT
            }
            // Reverse scan hits the newest camera frames in 1-2 iterations on typical sensors.
            var hiOffset = count - 1
            while (hiOffset > 0) {
                val loOffset = hiOffset - 1
                val loIdx = (head + loOffset) % capacity
                val hiIdx = (head + hiOffset) % capacity
                val loStamp = stamps[loIdx]
                val hiStamp = stamps[hiIdx]
                if (queryTimestampNs == loStamp) {
                    copyQuat(loIdx, outQuat)
                    return LookupStatus.EXACT
                }
                if (queryTimestampNs in (loStamp + 1)..<hiStamp) {
                    val span = (hiStamp - loStamp).toDouble()
                    val t = ((queryTimestampNs - loStamp).toDouble() / span).toFloat().coerceIn(0f, 1f)
                    slerp(quats, loIdx * 4, quats, hiIdx * 4, t, outQuat)
                    return LookupStatus.INTERPOLATED
                }
                hiOffset--
            }
            return LookupStatus.STALE
        }
    }

    private fun copyQuat(idx: Int, out: FloatArray) {
        val o = idx * 4
        out[0] = quats[o]
        out[1] = quats[o + 1]
        out[2] = quats[o + 2]
        out[3] = quats[o + 3]
    }

    companion object {
        const val DEFAULT_CAPACITY = 256 // ~1 second at 250 Hz gyro/rotation vector rate
        const val DEFAULT_MAX_STALE_NS = 300_000_000L // 300 ms
        const val DEFAULT_MAX_FUTURE_SKEW_NS = 100_000_000L // 100 ms
        private const val RESET_BACKWARD_JUMP_NS = 1_000_000_000L

        /** Returns true when a sensor/camera timestamp is plausibly in the same clock domain as [refElapsedNs]. */
        fun isCompatibleClock(sampleNs: Long, refElapsedNs: Long, maxDiffNs: Long = 500_000_000L): Boolean {
            if (sampleNs <= 0L || refElapsedNs <= 0L) return false
            val diff = refElapsedNs - sampleNs
            return diff in -100_000_000L..maxDiffNs
        }

        /** Shortest-arc quaternion SLERP into [out] (x, y, z, w). */
        fun slerp(a: FloatArray, aOff: Int, b: FloatArray, bOff: Int, t: Float, out: FloatArray) {
            var ax = a[aOff]; var ay = a[aOff + 1]; var az = a[aOff + 2]; var aw = a[aOff + 3]
            var bx = b[bOff]; var by = b[bOff + 1]; var bz = b[bOff + 2]; var bw = b[bOff + 3]
            var dot = ax * bx + ay * by + az * bz + aw * bw
            if (dot < 0f) {
                dot = -dot
                bx = -bx; by = -by; bz = -bz; bw = -bw
            }
            val w0: Float
            val w1: Float
            if (dot > 0.9995f) {
                w0 = 1f - t
                w1 = t
            } else {
                val theta = acos(dot.coerceIn(-1f, 1f))
                val sinTheta = sin(theta)
                w0 = sin((1f - t) * theta) / sinTheta
                w1 = sin(t * theta) / sinTheta
            }
            val rx = ax * w0 + bx * w1
            val ry = ay * w0 + by * w1
            val rz = az * w0 + bz * w1
            val rw = aw * w0 + bw * w1
            val inv = 1f / sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(1e-6f)
            out[0] = rx * inv
            out[1] = ry * inv
            out[2] = rz * inv
            out[3] = rw * inv
        }
    }
}
