package dev.kurucan.vision

import dev.kurucan.vision.HeadPoseBuffer.LookupStatus
import dev.kurucan.vision.HeadPoseBuffer.TimestampDomain
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class HeadPoseBufferTest {
    private fun yawQuat(rad: Float) = floatArrayOf(0f, sin(rad / 2f), 0f, cos(rad / 2f))

    @Test fun exactAndSlerpInterpolationWorkAcrossSamples() {
        val buf = HeadPoseBuffer(capacity = 8, maxStaleNs = 500_000_000L)
        val q0 = yawQuat(0f)
        val q90 = yawQuat((Math.PI / 2.0).toFloat())
        assertTrue(buf.record(100_000_000L, q0[0], q0[1], q0[2], q0[3]))
        assertTrue(buf.record(200_000_000L, q90[0], q90[1], q90[2], q90[3]))

        val out = FloatArray(4)
        assertEquals(LookupStatus.EXACT, buf.sampleAt(100_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 220_000_000L))
        assertArrayEquals(q0, out, 1e-5f)

        assertEquals(LookupStatus.INTERPOLATED, buf.sampleAt(150_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 220_000_000L))
        assertArrayEquals(yawQuat((Math.PI / 4.0).toFloat()), out, 1e-4f)
    }

    @Test fun wrapAroundAndStaleAndDomainMismatchAreHandled() {
        val buf = HeadPoseBuffer(capacity = 3, maxStaleNs = 200_000_000L, maxFutureSkewNs = 50_000_000L)
        val out = FloatArray(4)
        assertEquals(LookupStatus.EMPTY, buf.sampleAt(100_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out))

        // Domain mismatch rejected on both record and lookup
        assertFalse(buf.record(100_000_000L, 0f, 0f, 0f, 1f, TimestampDomain.UPTIME_NANOS))
        assertTrue(buf.record(100_000_000L, 0f, 0f, 0f, 1f))
        assertTrue(buf.record(150_000_000L, 0f, 0f, 0f, 1f))
        assertTrue(buf.record(200_000_000L, 0f, 0f, 0f, 1f))
        assertTrue(buf.record(250_000_000L, 0f, 0f, 0f, 1f)) // evicts 100ms
        assertEquals(3, buf.size())

        assertEquals(LookupStatus.DOMAIN_MISMATCH, buf.sampleAt(200_000_000L, TimestampDomain.UNKNOWN, out, nowNs = 250_000_000L))
        // Evicted oldest sample -> STALE
        assertEquals(LookupStatus.STALE, buf.sampleAt(100_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 250_000_000L))
        // Too old relative to nowNs -> STALE
        assertEquals(LookupStatus.STALE, buf.sampleAt(200_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 500_000_000L))
        // Slightly ahead of latest within skew -> CLAMPED_RECENT
        assertEquals(LookupStatus.CLAMPED_RECENT, buf.sampleAt(275_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 280_000_000L))
        // Too far ahead -> STALE
        assertEquals(LookupStatus.STALE, buf.sampleAt(350_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out, nowNs = 350_000_000L))
    }

    @Test fun resetClearsHistoryAndIncrementsEpoch() {
        val buf = HeadPoseBuffer(capacity = 4)
        val out = FloatArray(4)
        buf.record(100_000_000L, 0f, 0f, 0f, 1f)
        val before = buf.epoch
        buf.reset()
        assertEquals(before + 1, buf.epoch)
        assertEquals(0, buf.size())
        assertEquals(LookupStatus.EMPTY, buf.sampleAt(100_000_000L, TimestampDomain.ELAPSED_REALTIME_NANOS, out))
    }

    @Test fun clockDomainCompatibilityCheck() {
        assertTrue(HeadPoseBuffer.isCompatibleClock(950_000_000L, 1_000_000_000L))
        assertFalse(HeadPoseBuffer.isCompatibleClock(100_000_000L, 1_000_000_000L))
        assertFalse(HeadPoseBuffer.isCompatibleClock(0L, 1_000_000_000L))
    }
}
