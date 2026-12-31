package dev.kurucan.vision

import android.os.PowerManager
import dev.kurucan.vision.ThermalController.Rung
import dev.kurucan.vision.ThermalController.ThermalReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalControllerTest {
    @Test fun ladderStepsDownInOrderAcrossBatteryTemps() {
        val c = ThermalController()
        val steps = listOf(
            36.0f to Rung.FULL,
            37.5f to Rung.RENDER_SCALE,
            38.5f to Rung.PASSTHROUGH_RES,
            39.5f to Rung.HAND_RATE,
            40.5f to Rung.ENV_EFFECTS,
            41.5f to Rung.WINDOW_FPS,
            42.3f to Rung.SUSPEND_SECONDARY,
            43.0f to Rung.CAMERA_PAUSED_HOT,
        )
        var t = 0L
        for ((temp, expected) in steps) {
            t += 1000L
            assertEquals("temp=$temp", expected, c.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_NONE, temp), t))
        }
        assertTrue(c.rung.pauseCamera)
        assertTrue(c.rung.suspendSecondary)
        assertFalse(c.rung.safeExit)
    }

    @Test fun hardGuardEnforcedForBothBatteryTempAndThermalStatus() {
        val c1 = ThermalController()
        // Immediate jump to HOT camera pause at 43C battery
        val hot = c1.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_NONE, 43.0f), 1000L)
        assertEquals(Rung.CAMERA_PAUSED_HOT, hot)
        assertTrue(hot.pauseCamera)

        // Immediate jump to SAFE_EXIT at 47C battery, sticky
        val exit = c1.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_NONE, 47.0f), 2000L)
        assertEquals(Rung.SAFE_EXIT, exit)
        assertTrue(exit.safeExit)
        // Cooling down does not undo SAFE_EXIT once triggered
        assertEquals(Rung.SAFE_EXIT, c1.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_NONE, 25.0f), 60_000L))

        // Android thermal status alone enforces SEVERE -> pause camera, CRITICAL -> safe exit
        val c2 = ThermalController()
        assertEquals(Rung.CAMERA_PAUSED_HOT, c2.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_SEVERE, 30.0f), 1000L))
        assertEquals(Rung.SAFE_EXIT, c2.evaluate(ThermalReading(PowerManager.THERMAL_STATUS_CRITICAL, null), 2000L))
    }

    @Test fun hysteresisAndDwellPreventOscillation() {
        val c = ThermalController(hysteresisC = 1.5f, recoveryDwellMs = 10_000L)
        // Escalate to ENV_EFFECTS (40.5C)
        assertEquals(Rung.ENV_EFFECTS, c.evaluate(ThermalReading(0, 40.5f), 0L))
        // Small dip of 1.0C (< 1.5C hysteresis) must stay at ENV_EFFECTS even after dwell
        assertEquals(Rung.ENV_EFFECTS, c.evaluate(ThermalReading(0, 39.5f), 15_000L))
        // Cool below hysteresis (38.0C) but BEFORE dwell -> stay at ENV_EFFECTS
        assertEquals(Rung.ENV_EFFECTS, c.evaluate(ThermalReading(0, 38.0f), 5_000L))
        // After dwell -> recover ONE step at a time (ENV_EFFECTS -> HAND_RATE)
        assertEquals(Rung.HAND_RATE, c.evaluate(ThermalReading(0, 38.0f), 10_000L))
        // Wait another dwell -> HAND_RATE -> PASSTHROUGH_RES
        assertEquals(Rung.PASSTHROUGH_RES, c.evaluate(ThermalReading(0, 35.0f), 20_000L))
    }

    @Test fun unavailableTempsAndSourceSummaryAreDistinguished() {
        val r = ThermalReading(
            androidThermalStatus = PowerManager.THERMAL_STATUS_LIGHT,
            batteryTempC = null,
            thermalHeadroom = 0.55f,
            socTempC = null,
            surfaceTempC = null,
        )
        assertEquals(Rung.RENDER_SCALE, ThermalController.requiredRung(r, Rung.FULL))
        val summary = ThermalController.sourceSummary(r)
        assertTrue(summary.contains("api=LIGHT"))
        assertTrue(summary.contains("batt=UNAVAIL"))
        assertTrue(summary.contains("hr=0.55"))
        assertTrue(summary.contains("soc=UNAVAIL"))
        assertTrue(summary.contains("skin=UNAVAIL"))
    }

    @Test fun workloadSelectionDocumentsEngineNeeds() {
        assertEquals(ThermalController.WorkloadProfile.ROOM_SCAN, ThermalController.selectWorkload(true, false, false, true, 0))
        assertEquals(ThermalController.WorkloadProfile.DEMO_RECORDING, ThermalController.selectWorkload(false, false, true, false, 1))
        assertEquals(ThermalController.WorkloadProfile.CINEMA, ThermalController.selectWorkload(false, true, false, false, 1))
        assertEquals(ThermalController.WorkloadProfile.MULTI_WINDOW, ThermalController.selectWorkload(false, false, false, false, 2))
        assertEquals(ThermalController.WorkloadProfile.SINGLE_WINDOW, ThermalController.selectWorkload(false, false, false, false, 1))
        assertEquals(ThermalController.WorkloadProfile.MR_PASSTHROUGH, ThermalController.selectWorkload(false, false, false, true, 0))
        assertEquals(ThermalController.WorkloadProfile.IDLE_HOME, ThermalController.selectWorkload(false, false, false, false, 0))
    }
}
