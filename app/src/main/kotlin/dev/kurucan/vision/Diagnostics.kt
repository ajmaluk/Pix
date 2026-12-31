package dev.kurucan.vision

import android.os.PowerManager
import java.util.Locale
import kotlin.math.ceil

/**
 * Lightweight runtime diagnostics with zero per-frame allocation in the hot path.
 *
 * Frame intervals are recorded into a fixed-size primitive ring buffer; summary snapshots are
 * produced at most ~1 Hz into a bounded circular session log. Unavailable signals are labelled
 * explicitly rather than coerced to zero.
 */
object Diagnostics {
    /** Assumption/target threshold for a 60 Hz frame budget (16.67 ms) with ~5 ms jitter slack. */
    const val DROPPED_FRAME_THRESHOLD_MS = 22f
    /** Intervals above this are treated as pause/resume lifecycle gaps, not dropped render frames. */
    const val MAX_FRAME_INTERVAL_MS = 500f
    const val DEFAULT_SAMPLE_CAPACITY = 1800 // 30 minutes at 1 Hz
    const val DEFAULT_FRAME_WINDOW = 120 // ~2 seconds at 60 Hz

    enum class HandStatus {
        OFF,
        STARTING,
        SEARCHING,
        VISIBLE,
        LOW_CONFIDENCE,
        LOST,
        THERMAL_PAUSED,
        ERROR,
        UNAVAILABLE,
    }

    enum class CameraStatus {
        OFF,
        OPENING,
        LIVE_CAMERAX,
        LIVE_ARCORE_TRACKING,
        ARCORE_LOST,
        ARCORE_STALLED,
        NO_PERMISSION,
        THERMAL_PAUSED,
        ERROR,
        UNAVAILABLE,
    }

    data class Sample(
        val uptimeMs: Long,
        val frameIntervalMs: Float,
        val p95FrameMs: Float,
        val worstFrameMs: Float,
        val fps: Float,
        val droppedFrames: Long,
        val totalFrames: Long,
        val thermalStatus: Int,
        val thermalLevel: ThermalGuard.Level,
        val thermalHeadroom: Float?,
        val batteryTempC: Float?,
        val batteryPercent: Int?,
        /** Standard non-root Android does not expose SoC die temp reliably; kept explicit as unavailable. */
        val socTempC: Float?,
        val handStatus: HandStatus,
        val cameraStatus: CameraStatus,
        val windowCount: Int,
        val maxWindows: Int,
        val note: String = "",
    )

    fun thermalStatusName(status: Int): String = when (status) {
        PowerManager.THERMAL_STATUS_NONE -> "NONE"
        PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
        PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
        PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
        PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
        PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
        PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
        else -> "UNAVAILABLE"
    }

    fun formatOverlayLines(s: Sample): List<String> {
        val fpsText = if (s.frameIntervalMs > 0f) {
            String.format(Locale.US, "FPS %.1f | avg %.1f | p95 %.1f | max %.1f ms | drop %d", s.fps, s.frameIntervalMs, s.p95FrameMs, s.worstFrameMs, s.droppedFrames)
        } else {
            "FPS UNAVAILABLE | drop ${s.droppedFrames}"
        }
        val battTemp = s.batteryTempC?.let { String.format(Locale.US, "%.1fC", it) } ?: "UNAVAIL"
        val battPct = s.batteryPercent?.let { "$it%" } ?: "UNAVAIL"
        val headroom = s.thermalHeadroom?.let { String.format(Locale.US, "%.2f", it) } ?: "UNAVAIL"
        val soc = s.socTempC?.let { String.format(Locale.US, "%.1fC", it) } ?: "UNAVAIL"
        val thermalLine = "Thermal ${thermalStatusName(s.thermalStatus)}/${s.thermalLevel} | HR $headroom | Batt $battTemp $battPct | SoC $soc"
        val statusLine = "Hand ${s.handStatus} | Cam ${s.cameraStatus} | Win ${s.windowCount}/${s.maxWindows}"
        return if (s.note.isEmpty()) listOf(fpsText, thermalLine, statusLine)
        else listOf(fpsText, thermalLine, statusLine, s.note)
    }

    fun exportHeader(deviceLabel: String, retained: Int, total: Long, evicted: Long): String = buildString {
        appendLine("# Pix XR Diagnostics Session Log")
        appendLine("# device=$deviceLabel")
        appendLine("# dropped_threshold_ms=$DROPPED_FRAME_THRESHOLD_MS (ASSUMPTION target for 60Hz+jitter)")
        appendLine("# retained_samples=$retained total_samples=$total evicted_samples=$evicted")
        appendLine("# provenance: fps/frame_ms/dropped/window_count=MEASURED; thermal_status/headroom/battery=MEASURED when present else UNAVAILABLE; soc_temp_c=UNAVAILABLE (no standard non-root API)")
        appendLine("uptime_ms,fps,fps_src,frame_avg_ms,frame_p95_ms,frame_worst_ms,dropped_frames,total_frames,thermal_status,thermal_src,thermal_level,thermal_headroom,headroom_src,battery_temp_c,batt_temp_src,battery_pct,batt_pct_src,soc_temp_c,soc_src,hand_status,camera_status,windows,max_windows,note")
    }

    fun formatCsvRow(s: Sample): String {
        val hasFrames = s.frameIntervalMs > 0f
        val fpsStr = if (hasFrames) String.format(Locale.US, "%.2f", s.fps) else ""
        val avgStr = if (hasFrames) String.format(Locale.US, "%.2f", s.frameIntervalMs) else ""
        val p95Str = if (hasFrames) String.format(Locale.US, "%.2f", s.p95FrameMs) else ""
        val worstStr = if (hasFrames) String.format(Locale.US, "%.2f", s.worstFrameMs) else ""
        val fpsSrc = if (hasFrames) "MEASURED" else "UNAVAILABLE"
        val thName = thermalStatusName(s.thermalStatus)
        val thSrc = if (thName == "UNAVAILABLE") "UNAVAILABLE" else "MEASURED"
        val hrStr = s.thermalHeadroom?.let { String.format(Locale.US, "%.3f", it) } ?: ""
        val hrSrc = if (s.thermalHeadroom != null) "MEASURED" else "UNAVAILABLE"
        val btStr = s.batteryTempC?.let { String.format(Locale.US, "%.1f", it) } ?: ""
        val btSrc = if (s.batteryTempC != null) "MEASURED" else "UNAVAILABLE"
        val bpStr = s.batteryPercent?.toString() ?: ""
        val bpSrc = if (s.batteryPercent != null) "MEASURED" else "UNAVAILABLE"
        val socStr = s.socTempC?.let { String.format(Locale.US, "%.1f", it) } ?: ""
        val socSrc = if (s.socTempC != null) "MEASURED" else "UNAVAILABLE"
        val safeNote = s.note.replace(',', ';').replace('\n', ' ')
        return "${s.uptimeMs},$fpsStr,$fpsSrc,$avgStr,$p95Str,$worstStr,${s.droppedFrames},${s.totalFrames},$thName,$thSrc,${s.thermalLevel},$hrStr,$hrSrc,$btStr,$btSrc,$bpStr,$bpSrc,$socStr,$socSrc,${s.handStatus},${s.cameraStatus},${s.windowCount},${s.maxWindows},$safeNote"
    }
}

class SessionDiagnostics(
    private val sampleCapacity: Int = Diagnostics.DEFAULT_SAMPLE_CAPACITY,
    frameWindow: Int = Diagnostics.DEFAULT_FRAME_WINDOW,
) {
    init {
        require(sampleCapacity > 0) { "sampleCapacity must be > 0" }
        require(frameWindow > 0) { "frameWindow must be > 0" }
    }

    private val lock = Any()
    private val intervalsMs = FloatArray(frameWindow)
    private val scratch = FloatArray(frameWindow)
    private var frameHead = 0
    private var frameCount = 0
    private var windowWorstMs = 0f
    private var windowSumMs = 0f
    private var windowSamples = 0
    private var totalFrames = 0L
    private var droppedFrames = 0L
    private var lifecycleGaps = 0L

    private val samples = arrayOfNulls<Diagnostics.Sample>(sampleCapacity)
    private var sampleHead = 0
    private var sampleCount = 0
    var totalSamples = 0L
        private set
    var evictedSamples = 0L
        private set

    /**
     * Records one frame interval in nanoseconds on the render thread.
     * Strictly zero allocations and zero logging.
     */
    fun recordFrame(intervalNs: Long) {
        if (intervalNs <= 0L) return
        val ms = intervalNs * 1e-6f
        if (ms > Diagnostics.MAX_FRAME_INTERVAL_MS) {
            lifecycleGaps++
            return
        }
        totalFrames++
        if (ms > Diagnostics.DROPPED_FRAME_THRESHOLD_MS) droppedFrames++
        intervalsMs[frameHead] = ms
        frameHead = (frameHead + 1) % intervalsMs.size
        if (frameCount < intervalsMs.size) frameCount++
        windowSumMs += ms
        windowSamples++
        if (ms > windowWorstMs) windowWorstMs = ms
    }

    /** Resets cumulative counters for a fresh session while keeping pre-allocated buffers. */
    fun reset() {
        frameHead = 0
        frameCount = 0
        windowWorstMs = 0f
        windowSumMs = 0f
        windowSamples = 0
        totalFrames = 0L
        droppedFrames = 0L
        lifecycleGaps = 0L
        synchronized(lock) {
            samples.fill(null)
            sampleHead = 0
            sampleCount = 0
            totalSamples = 0L
            evictedSamples = 0L
        }
    }

    /**
     * Takes a snapshot (call at <= 1 Hz, never per frame) and appends it to the bounded session log.
     */
    fun captureSnapshot(
        uptimeMs: Long,
        thermalStatus: Int,
        thermalLevel: ThermalGuard.Level,
        thermalHeadroom: Float?,
        batteryTempC: Float?,
        batteryPercent: Int?,
        handStatus: Diagnostics.HandStatus,
        cameraStatus: Diagnostics.CameraStatus,
        windowCount: Int,
        maxWindows: Int,
        note: String = "",
    ): Diagnostics.Sample {
        val avgMs: Float
        val worstMs: Float
        val p95Ms: Float
        val fps: Float
        if (windowSamples > 0) {
            avgMs = windowSumMs / windowSamples
            worstMs = windowWorstMs
            fps = 1000f / avgMs
            p95Ms = computeP95Locked()
            windowSumMs = 0f
            windowSamples = 0
            windowWorstMs = 0f
        } else if (frameCount > 0) {
            var sum = 0f
            var maxVal = 0f
            for (i in 0 until frameCount) {
                val v = intervalsMs[i]
                sum += v
                if (v > maxVal) maxVal = v
            }
            avgMs = sum / frameCount
            worstMs = maxVal
            fps = 1000f / avgMs
            p95Ms = computeP95Locked()
        } else {
            avgMs = -1f
            worstMs = -1f
            p95Ms = -1f
            fps = -1f
        }
        val cleanHeadroom = thermalHeadroom?.takeIf { it.isFinite() && it >= 0f }
        val cleanBattTemp = batteryTempC?.takeIf { it.isFinite() && it > 0f }
        val cleanBattPct = batteryPercent?.takeIf { it in 0..100 }
        val sample = Diagnostics.Sample(
            uptimeMs = uptimeMs,
            frameIntervalMs = avgMs,
            p95FrameMs = p95Ms,
            worstFrameMs = worstMs,
            fps = fps,
            droppedFrames = droppedFrames,
            totalFrames = totalFrames,
            thermalStatus = thermalStatus,
            thermalLevel = thermalLevel,
            thermalHeadroom = cleanHeadroom,
            batteryTempC = cleanBattTemp,
            batteryPercent = cleanBattPct,
            socTempC = null,
            handStatus = handStatus,
            cameraStatus = cameraStatus,
            windowCount = windowCount,
            maxWindows = maxWindows,
            note = note,
        )
        synchronized(lock) {
            if (sampleCount == samples.size) {
                evictedSamples++
                samples[sampleHead] = sample
                sampleHead = (sampleHead + 1) % samples.size
            } else {
                val writeIndex = (sampleHead + sampleCount) % samples.size
                samples[writeIndex] = sample
                sampleCount++
            }
            totalSamples++
        }
        return sample
    }

    private fun computeP95Locked(): Float {
        if (frameCount == 0) return -1f
        System.arraycopy(intervalsMs, 0, scratch, 0, frameCount)
        java.util.Arrays.sort(scratch, 0, frameCount)
        val idx = (ceil(frameCount * 0.95) - 1).toInt().coerceIn(0, frameCount - 1)
        return scratch[idx]
    }

    fun retainedSamples(): List<Diagnostics.Sample> = synchronized(lock) {
        val out = ArrayList<Diagnostics.Sample>(sampleCount)
        for (i in 0 until sampleCount) {
            samples[(sampleHead + i) % samples.size]?.let(out::add)
        }
        out
    }

    fun exportCsv(deviceLabel: String): String {
        val rows = retainedSamples()
        val evicted: Long
        val total: Long
        synchronized(lock) {
            evicted = evictedSamples
            total = totalSamples
        }
        return buildString(256 + rows.size * 128) {
            append(Diagnostics.exportHeader(deviceLabel, rows.size, total, evicted))
            for (r in rows) appendLine(Diagnostics.formatCsvRow(r))
        }
    }

    fun latestSample(): Diagnostics.Sample? = synchronized(lock) {
        if (sampleCount == 0) null
        else samples[(sampleHead + sampleCount - 1) % samples.size]
    }

    fun frameStats(): Triple<Long, Long, Long> = Triple(totalFrames, droppedFrames, lifecycleGaps)
}
