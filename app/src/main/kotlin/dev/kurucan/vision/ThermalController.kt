package dev.kurucan.vision

import android.os.PowerManager

/**
 * Adaptive thermal/performance ladder sitting alongside the hard [ThermalGuard].
 *
 * Escalation order (cool -> hot):
 *   FULL -> RENDER_SCALE -> PASSTHROUGH_RES -> HAND_RATE -> ENV_EFFECTS ->
 *   WINDOW_FPS -> SUSPEND_SECONDARY -> CAMERA_PAUSED_HOT -> SAFE_EXIT.
 *
 * Hard guard preservation:
 *   - >= 43 C battery OR PowerManager.THERMAL_STATUS_SEVERE => CAMERA_PAUSED_HOT (camera paused)
 *   - >= 47 C battery OR PowerManager.THERMAL_STATUS_CRITICAL => SAFE_EXIT (VR exits)
 *
 * Temperature provenance is kept explicit: Android thermal status, headroom, and battery
 * temperature are distinguished; SoC and skin/surface temperatures remain null/UNAVAILABLE
 * unless a device exposes a documented standard source.
 */
class ThermalController(
    private val hysteresisC: Float = HYSTERESIS_C,
    private val recoveryDwellMs: Long = RECOVERY_DWELL_MS,
) {
    enum class Rung(
        val renderScale: Float,
        val passthroughW: Int,
        val passthroughH: Int,
        val handActiveMs: Long,
        val handIdleMs: Long,
        val handAbsentMs: Long,
        val envEffectsReduced: Boolean,
        val windowFps: Float,
        val suspendSecondary: Boolean,
        val pauseCamera: Boolean,
        val safeExit: Boolean,
    ) {
        FULL(1.4f, 1280, 960, 30L, 60L, 140L, false, 30f, false, false, false),
        RENDER_SCALE(1.2f, 1280, 960, 30L, 60L, 140L, false, 30f, false, false, false),
        PASSTHROUGH_RES(1.1f, 960, 720, 30L, 60L, 140L, false, 30f, false, false, false),
        HAND_RATE(1.0f, 960, 720, 60L, 120L, 250L, false, 30f, false, false, false),
        ENV_EFFECTS(1.0f, 640, 480, 80L, 150L, 300L, true, 30f, false, false, false),
        WINDOW_FPS(0.9f, 640, 480, 100L, 200L, 400L, true, 20f, false, false, false),
        SUSPEND_SECONDARY(0.85f, 640, 480, 150L, 280L, 500L, true, 15f, true, false, false),
        CAMERA_PAUSED_HOT(0.85f, 640, 480, 200L, 400L, 600L, true, 15f, true, true, false),
        SAFE_EXIT(0.85f, 640, 480, 200L, 400L, 600L, true, 0f, true, true, true),
    }

    data class ThermalReading(
        /** PowerManager.THERMAL_STATUS_* or -1 when unavailable. */
        val androidThermalStatus: Int,
        /** Battery temp in C from ACTION_BATTERY_CHANGED, or null when unavailable. */
        val batteryTempC: Float?,
        /** API 30+ PowerManager.getThermalHeadroom forecast (0..1+), or null when unavailable. */
        val thermalHeadroom: Float? = null,
        /** Explicitly null on standard non-root Android unless a documented API supplies it. */
        val socTempC: Float? = null,
        /** Explicitly null unless a documented surface sensor API supplies it. */
        val surfaceTempC: Float? = null,
    )

    enum class WorkloadProfile(
        val label: String,
        val needsCamera: Boolean,
        val needsHands: Boolean,
        val needsRoomPlanes: Boolean,
        val notes: String,
    ) {
        IDLE_HOME("Home launcher", false, false, false, "Lowest sustained load; keep room plane finding disabled."),
        ROOM_SCAN("Room scan", true, false, true, "Peak CPU from ARCore plane finding; disable planes immediately after scan."),
        MR_PASSTHROUGH("MR passthrough", true, true, false, "High sustained heat: camera/ARCore + MediaPipe + stereo compose."),
        SINGLE_WINDOW("Single app window", false, false, false, "Baseline target workload: one virtual display at 30 fps target."),
        MULTI_WINDOW("Multi-window (2-3)", false, false, false, "High memory/bandwidth; secondary windows suspend before camera-off."),
        CINEMA("Cinema mode", false, false, false, "Dimmed surroundings; skip room painting and plane finding."),
        DEMO_RECORDING("Demo recording", false, false, false, "Adds 1080p30 MediaCodec encode and extra render pass; expect faster heating."),
    }

    @Volatile
    var rung: Rung = Rung.FULL
        private set

    private var lastChangeMs: Long = Long.MIN_VALUE / 2

    fun reset() {
        rung = Rung.FULL
        lastChangeMs = Long.MIN_VALUE / 2
    }

    /**
     * Evaluates the next rung. Escalation (hotter) happens immediately; recovery (cooler) steps
     * down one rung at a time only after [hysteresisC] margin and [recoveryDwellMs] cooldown.
     * [Rung.SAFE_EXIT] is sticky for the session.
     */
    fun evaluate(reading: ThermalReading, nowMs: Long): Rung {
        if (rung == Rung.SAFE_EXIT) return Rung.SAFE_EXIT
        val target = requiredRung(reading, rung, hysteresisC)
        val next = when {
            target.ordinal > rung.ordinal -> {
                lastChangeMs = nowMs
                target
            }
            target.ordinal < rung.ordinal && nowMs - lastChangeMs >= recoveryDwellMs -> {
                lastChangeMs = nowMs
                Rung.entries[rung.ordinal - 1]
            }
            else -> rung
        }
        rung = next
        return next
    }

    companion object {
        const val HYSTERESIS_C = 1.5f
        const val RECOVERY_DWELL_MS = 10_000L

        /** Hard guard thresholds preserved identically from [ThermalGuard]. */
        const val HARD_HOT_BATTERY_C = 43.0f
        const val HARD_CRITICAL_BATTERY_C = 47.0f

        private val BATTERY_THRESHOLDS = mapOf(
            Rung.RENDER_SCALE to 37.5f,
            Rung.PASSTHROUGH_RES to 38.5f,
            Rung.HAND_RATE to 39.5f,
            Rung.ENV_EFFECTS to 40.5f,
            Rung.WINDOW_FPS to 41.5f,
            Rung.SUSPEND_SECONDARY to 42.3f,
            Rung.CAMERA_PAUSED_HOT to HARD_HOT_BATTERY_C,
            Rung.SAFE_EXIT to HARD_CRITICAL_BATTERY_C,
        )

        fun requiredRung(reading: ThermalReading, current: Rung, hysteresisC: Float = HYSTERESIS_C): Rung {
            val statusRung = rungForAndroidStatus(reading.androidThermalStatus)
            val temp = reading.batteryTempC?.takeIf { it.isFinite() && it > 0f }
            val battRung = if (temp == null) Rung.FULL else {
                var highest = Rung.FULL
                for ((candidate, limit) in BATTERY_THRESHOLDS) {
                    val trigger = if (current.ordinal >= candidate.ordinal) limit - hysteresisC else limit
                    if (temp >= trigger && candidate.ordinal > highest.ordinal) {
                        highest = candidate
                    }
                }
                highest
            }
            return if (statusRung.ordinal >= battRung.ordinal) statusRung else battRung
        }

        /** Maps Android PowerManager thermal status (distinct from battery temp) to minimum protective rung. */
        fun rungForAndroidStatus(status: Int): Rung = when {
            status >= PowerManager.THERMAL_STATUS_CRITICAL -> Rung.SAFE_EXIT
            status >= PowerManager.THERMAL_STATUS_SEVERE -> Rung.CAMERA_PAUSED_HOT
            status >= PowerManager.THERMAL_STATUS_MODERATE -> Rung.HAND_RATE
            status >= PowerManager.THERMAL_STATUS_LIGHT -> Rung.RENDER_SCALE
            else -> Rung.FULL
        }

        fun selectWorkload(
            scanning: Boolean,
            cinema: Boolean,
            recording: Boolean,
            passthrough: Boolean,
            windowCount: Int,
        ): WorkloadProfile = when {
            scanning -> WorkloadProfile.ROOM_SCAN
            recording -> WorkloadProfile.DEMO_RECORDING
            cinema -> WorkloadProfile.CINEMA
            windowCount >= 2 -> WorkloadProfile.MULTI_WINDOW
            windowCount == 1 -> WorkloadProfile.SINGLE_WINDOW
            passthrough -> WorkloadProfile.MR_PASSTHROUGH
            else -> WorkloadProfile.IDLE_HOME
        }

        fun sourceSummary(reading: ThermalReading): String {
            val api = "api=${Diagnostics.thermalStatusName(reading.androidThermalStatus)}"
            val batt = reading.batteryTempC?.let { "batt=${"%.1f".format(java.util.Locale.US, it)}C" } ?: "batt=UNAVAIL"
            val hr = reading.thermalHeadroom?.let { "hr=${"%.2f".format(java.util.Locale.US, it)}" } ?: "hr=UNAVAIL"
            val soc = reading.socTempC?.let { "soc=${"%.1f".format(java.util.Locale.US, it)}C" } ?: "soc=UNAVAIL"
            val skin = reading.surfaceTempC?.let { "skin=${"%.1f".format(java.util.Locale.US, it)}C" } ?: "skin=UNAVAIL"
            return "$api $batt $hr $soc $skin"
        }
    }
}
