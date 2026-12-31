package dev.kurucan.vision

import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsTest {
    @Test fun ringBufferTracksFpsP95AndDrops() {
        val d = SessionDiagnostics(sampleCapacity = 10, frameWindow = 10)
        // 8 frames at 16ms, 2 frames at 25ms (dropped > 22ms)
        repeat(8) { d.recordFrame(16_000_000L) }
        repeat(2) { d.recordFrame(25_000_000L) }
        // Lifecycle gap (> 500ms) ignored as dropped frame
        d.recordFrame(900_000_000L)

        val s = d.captureSnapshot(
            uptimeMs = 1000L,
            thermalStatus = PowerManager.THERMAL_STATUS_LIGHT,
            thermalLevel = ThermalGuard.Level.COOL,
            thermalHeadroom = 0.42f,
            batteryTempC = 36.5f,
            batteryPercent = 82,
            handStatus = Diagnostics.HandStatus.VISIBLE,
            cameraStatus = Diagnostics.CameraStatus.LIVE_ARCORE_TRACKING,
            windowCount = 1,
            maxWindows = 3,
        )
        assertEquals(10L, s.totalFrames)
        assertEquals(2L, s.droppedFrames)
        assertEquals(1L, d.frameStats().third)
        assertEquals(17.8f, s.frameIntervalMs, 0.05f)
        assertEquals(25.0f, s.p95FrameMs, 0.05f)
        assertEquals(25.0f, s.worstFrameMs, 0.05f)
        assertEquals(1000f / 17.8f, s.fps, 0.1f)
        assertEquals(36.5f, s.batteryTempC!!, 0.01f)
        assertEquals(82, s.batteryPercent)
        assertNull(s.socTempC)
    }

    @Test fun boundedSessionLogEvictsOldest() {
        val d = SessionDiagnostics(sampleCapacity = 3, frameWindow = 4)
        for (i in 1..5) {
            d.recordFrame(16_000_000L)
            d.captureSnapshot(
                uptimeMs = i * 1000L,
                thermalStatus = PowerManager.THERMAL_STATUS_NONE,
                thermalLevel = ThermalGuard.Level.COOL,
                thermalHeadroom = null,
                batteryTempC = 35f,
                batteryPercent = 50,
                handStatus = Diagnostics.HandStatus.SEARCHING,
                cameraStatus = Diagnostics.CameraStatus.LIVE_CAMERAX,
                windowCount = 0,
                maxWindows = 3,
            )
        }
        val retained = d.retainedSamples()
        assertEquals(3, retained.size)
        assertEquals(listOf(3000L, 4000L, 5000L), retained.map { it.uptimeMs })
        assertEquals(5L, d.totalSamples)
        assertEquals(2L, d.evictedSamples)
    }

    @Test fun unavailableSignalsAreLabelledNotZeroed() {
        val d = SessionDiagnostics(sampleCapacity = 5, frameWindow = 4)
        val s = d.captureSnapshot(
            uptimeMs = 500L,
            thermalStatus = -1,
            thermalLevel = ThermalGuard.Level.COOL,
            thermalHeadroom = Float.NaN,
            batteryTempC = 0f,
            batteryPercent = -1,
            handStatus = Diagnostics.HandStatus.UNAVAILABLE,
            cameraStatus = Diagnostics.CameraStatus.NO_PERMISSION,
            windowCount = 0,
            maxWindows = 3,
        )
        assertEquals(-1f, s.frameIntervalMs, 0.01f)
        assertNull(s.thermalHeadroom)
        assertNull(s.batteryTempC)
        assertNull(s.batteryPercent)
        assertNull(s.socTempC)

        val overlay = Diagnostics.formatOverlayLines(s).joinToString("\n")
        assertTrue(overlay.contains("UNAVAILABLE"))
        assertTrue(overlay.contains("SoC UNAVAIL"))
        assertTrue(overlay.contains("Batt UNAVAIL UNAVAIL"))
        assertFalse(overlay.contains("0.0C"))

        val csv = d.exportCsv("test-device")
        assertTrue(csv.contains("# retained_samples=1"))
        assertTrue(csv.contains("UNAVAILABLE"))
        assertTrue(csv.contains(",UNAVAILABLE,UNAVAILABLE,"))
    }

    @Test fun p95WrapAroundUsesLatestWindow() {
        val d = SessionDiagnostics(sampleCapacity = 5, frameWindow = 4)
        // Old slow frames evicted from 4-slot frame window
        repeat(4) { d.recordFrame(40_000_000L) }
        d.captureSnapshot(1000L, 0, ThermalGuard.Level.COOL, null, 35f, 80, Diagnostics.HandStatus.OFF, Diagnostics.CameraStatus.OFF, 0, 3)
        repeat(4) { d.recordFrame(10_000_000L) }
        val s2 = d.captureSnapshot(2000L, 0, ThermalGuard.Level.COOL, null, 35f, 80, Diagnostics.HandStatus.OFF, Diagnostics.CameraStatus.OFF, 0, 3)
        assertEquals(10.0f, s2.frameIntervalMs, 0.05f)
        assertEquals(10.0f, s2.p95FrameMs, 0.05f)
        assertEquals(4L, s2.droppedFrames) // cumulative
        assertEquals(8L, s2.totalFrames)
    }
}
