package dev.kurucan.vision

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import kotlin.math.max
import kotlin.math.min

/**
 * Per-device optical and geometric calibration profile replacing hardcoded Poco F5 constants.
 *
 * Fields cover: camera intrinsics, camera-to-head extrinsic, eye/IPD, display/lens distortion,
 * and timestamps. Unmeasured values are labelled explicitly via [CalibrationSource].
 */
data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val androidSdk: Int,
    val camera: CameraIntrinsics,
    val cameraToHead: CameraExtrinsic,
    val eye: EyeProfile,
    val displayLens: DisplayLensProfile,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val cameraIntrinsicsUpdatedAtMs: Long,
) {
    enum class CalibrationSource {
        ARCORE_INTRINSICS,
        CAMERA2_INTRINSICS,
        CAMERA2_SENSOR_GEOMETRY,
        MEASURED_PROFILE,
        DEFAULT_FALLBACK,
    }

    data class CameraIntrinsics(
        val fxNorm: Float,
        val fyNorm: Float,
        val cxNorm: Float,
        val cyNorm: Float,
        val camTanX: Float,
        val camTanY: Float,
        val imageWidth: Int,
        val imageHeight: Int,
        val source: CalibrationSource,
        val radialDistortion: List<Float> = emptyList(),
    )

    data class CameraExtrinsic(
        val offsetMetersX: Float = 0f,
        val offsetMetersY: Float = 0f,
        val offsetMetersZ: Float = 0f,
        val rotEulerDegX: Float = 0f,
        val rotEulerDegY: Float = 0f,
        val rotEulerDegZ: Float = 0f,
        val source: CalibrationSource = CalibrationSource.DEFAULT_FALLBACK,
    )

    data class EyeProfile(
        val ipdMm: Int,
        val lensDistanceMm: Int,
        val distortionPercent: Int,
    )

    data class DisplayLensProfile(
        val widthPx: Int,
        val heightPx: Int,
        val xdpi: Float,
        val ydpi: Float,
        val widthMeters: Float,
        val heightMeters: Float,
        val refreshRateHz: Float,
        val k1Base: Float = LensGeometry.DEFAULT_K1,
        val k2Base: Float = LensGeometry.DEFAULT_K2,
    )

    fun withCamera(next: CameraIntrinsics, nowMs: Long): DeviceProfile =
        copy(camera = next, updatedAtMs = nowMs, cameraIntrinsicsUpdatedAtMs = nowMs)

    fun withEye(next: EyeProfile, nowMs: Long): DeviceProfile =
        copy(eye = next, updatedAtMs = nowMs)

    fun withDisplaySize(widthPx: Int, heightPx: Int, xdpi: Float, ydpi: Float, nowMs: Long): DeviceProfile {
        val safeXdpi = xdpi.takeIf { it.isFinite() && it > 1f } ?: displayLens.xdpi
        val safeYdpi = ydpi.takeIf { it.isFinite() && it > 1f } ?: displayLens.ydpi
        return copy(
            displayLens = displayLens.copy(
                widthPx = widthPx.coerceAtLeast(1),
                heightPx = heightPx.coerceAtLeast(1),
                xdpi = safeXdpi,
                ydpi = safeYdpi,
                widthMeters = widthPx.coerceAtLeast(1) / safeXdpi * METERS_PER_INCH,
                heightMeters = heightPx.coerceAtLeast(1) / safeYdpi * METERS_PER_INCH,
            ),
            updatedAtMs = nowMs,
        )
    }

    fun summary(): String =
        "$manufacturer $model (SDK $androidSdk) cam=${camera.source} tan=(${"%.3f".format(java.util.Locale.US, camera.camTanX)},${"%.3f".format(java.util.Locale.US, camera.camTanY)}) ext=${cameraToHead.source} ipd=${eye.ipdMm}mm lens=${eye.lensDistanceMm}mm dist=${eye.distortionPercent}% disp=${displayLens.widthPx}x${displayLens.heightPx}@${displayLens.refreshRateHz.toInt()}Hz"

    /** Deterministic line-oriented serialization (zero external JSON dependency, JVM-testable). */
    fun serialize(): String = buildString {
        appendLine("manufacturer=$manufacturer")
        appendLine("model=$model")
        appendLine("androidSdk=$androidSdk")
        appendLine("cam.fxNorm=${camera.fxNorm}")
        appendLine("cam.fyNorm=${camera.fyNorm}")
        appendLine("cam.cxNorm=${camera.cxNorm}")
        appendLine("cam.cyNorm=${camera.cyNorm}")
        appendLine("cam.tanX=${camera.camTanX}")
        appendLine("cam.tanY=${camera.camTanY}")
        appendLine("cam.width=${camera.imageWidth}")
        appendLine("cam.height=${camera.imageHeight}")
        appendLine("cam.source=${camera.source.name}")
        appendLine("cam.distortion=${camera.radialDistortion.joinToString(",")}")
        appendLine("ext.tx=${cameraToHead.offsetMetersX}")
        appendLine("ext.ty=${cameraToHead.offsetMetersY}")
        appendLine("ext.tz=${cameraToHead.offsetMetersZ}")
        appendLine("ext.rx=${cameraToHead.rotEulerDegX}")
        appendLine("ext.ry=${cameraToHead.rotEulerDegY}")
        appendLine("ext.rz=${cameraToHead.rotEulerDegZ}")
        appendLine("ext.source=${cameraToHead.source.name}")
        appendLine("eye.ipdMm=${eye.ipdMm}")
        appendLine("eye.lensMm=${eye.lensDistanceMm}")
        appendLine("eye.distortionPct=${eye.distortionPercent}")
        appendLine("disp.widthPx=${displayLens.widthPx}")
        appendLine("disp.heightPx=${displayLens.heightPx}")
        appendLine("disp.xdpi=${displayLens.xdpi}")
        appendLine("disp.ydpi=${displayLens.ydpi}")
        appendLine("disp.widthM=${displayLens.widthMeters}")
        appendLine("disp.heightM=${displayLens.heightMeters}")
        appendLine("disp.refreshHz=${displayLens.refreshRateHz}")
        appendLine("disp.k1=${displayLens.k1Base}")
        appendLine("disp.k2=${displayLens.k2Base}")
        appendLine("ts.createdAtMs=$createdAtMs")
        appendLine("ts.updatedAtMs=$updatedAtMs")
        appendLine("ts.camUpdatedAtMs=$cameraIntrinsicsUpdatedAtMs")
    }

    companion object {
        const val METERS_PER_INCH = 0.0254f
        /** Generic uncalibrated fallback (NOT specific to Poco F5 or verified Galaxy A54). */
        const val DEFAULT_FALLBACK_TAN_X = 0.70f
        const val DEFAULT_FALLBACK_TAN_Y = 0.525f
        private const val MIN_TAN = 0.2f
        private const val MAX_TAN = 2.0f

        fun fallbackIntrinsics(width: Int = 1280, height: Int = 960): CameraIntrinsics = CameraIntrinsics(
            fxNorm = 0.5f / DEFAULT_FALLBACK_TAN_X,
            fyNorm = 0.5f / DEFAULT_FALLBACK_TAN_Y,
            cxNorm = 0.5f,
            cyNorm = 0.5f,
            camTanX = DEFAULT_FALLBACK_TAN_X,
            camTanY = DEFAULT_FALLBACK_TAN_Y,
            imageWidth = width,
            imageHeight = height,
            source = CalibrationSource.DEFAULT_FALLBACK,
        )

        /** Converts pixel-space camera intrinsics into normalized intrinsics + symmetric view tangents. */
        fun fromPixelIntrinsics(
            fx: Float,
            fy: Float,
            cx: Float,
            cy: Float,
            width: Int,
            height: Int,
            source: CalibrationSource,
            radialDistortion: List<Float> = emptyList(),
        ): CameraIntrinsics? {
            if (width <= 0 || height <= 0) return null
            if (!fx.isFinite() || !fy.isFinite() || !cx.isFinite() || !cy.isFinite()) return null
            if (fx <= 0f || fy <= 0f) return null
            val fxNorm = fx / width
            val fyNorm = fy / height
            val cxNorm = cx / width
            val cyNorm = cy / height
            if (fxNorm !in 0.1f..5f || fyNorm !in 0.1f..5f) return null
            val tanX = (0.5f / fxNorm).coerceIn(MIN_TAN, MAX_TAN)
            val tanY = (0.5f / fyNorm).coerceIn(MIN_TAN, MAX_TAN)
            return CameraIntrinsics(
                fxNorm = fxNorm,
                fyNorm = fyNorm,
                cxNorm = cxNorm,
                cyNorm = cyNorm,
                camTanX = tanX,
                camTanY = tanY,
                imageWidth = width,
                imageHeight = height,
                source = source,
                radialDistortion = radialDistortion.filter { it.isFinite() },
            )
        }

        /** Converts normalized ARCore texture intrinsics (fx/w, fy/h, cx/w, cy/h). */
        fun fromArCoreNormalized(
            fxNorm: Float,
            fyNorm: Float,
            cxNorm: Float,
            cyNorm: Float,
            width: Int,
            height: Int,
        ): CameraIntrinsics? {
            if (!fxNorm.isFinite() || !fyNorm.isFinite() || !cxNorm.isFinite() || !cyNorm.isFinite()) return null
            if (fxNorm !in 0.1f..5f || fyNorm !in 0.1f..5f) return null
            val tanX = (0.5f / fxNorm).coerceIn(MIN_TAN, MAX_TAN)
            val tanY = (0.5f / fyNorm).coerceIn(MIN_TAN, MAX_TAN)
            return CameraIntrinsics(
                fxNorm = fxNorm,
                fyNorm = fyNorm,
                cxNorm = cxNorm,
                cyNorm = cyNorm,
                camTanX = tanX,
                camTanY = tanY,
                imageWidth = width.coerceAtLeast(1),
                imageHeight = height.coerceAtLeast(1),
                source = CalibrationSource.ARCORE_INTRINSICS,
            )
        }

        /**
         * Derives approximate pinhole intrinsics from Camera2 focal length and physical sensor size,
         * accounting for aspect-ratio cropping when the stream aspect differs from the native sensor.
         */
        fun fromCamera2Sensor(
            focalLengthMm: Float,
            sensorWidthMm: Float,
            sensorHeightMm: Float,
            outputWidth: Int = 1280,
            outputHeight: Int = 960,
        ): CameraIntrinsics? {
            if (outputWidth <= 0 || outputHeight <= 0) return null
            if (!focalLengthMm.isFinite() || !sensorWidthMm.isFinite() || !sensorHeightMm.isFinite()) return null
            if (focalLengthMm <= 0f || sensorWidthMm <= 0f || sensorHeightMm <= 0f) return null
            val sensorAspect = sensorWidthMm / sensorHeightMm
            val outputAspect = outputWidth.toFloat() / outputHeight.toFloat()
            val usedW = if (outputAspect >= sensorAspect) sensorWidthMm else sensorHeightMm * outputAspect
            val usedH = if (outputAspect >= sensorAspect) sensorWidthMm / outputAspect else sensorHeightMm
            val tanX = (usedW * 0.5f / focalLengthMm).coerceIn(MIN_TAN, MAX_TAN)
            val tanY = (usedH * 0.5f / focalLengthMm).coerceIn(MIN_TAN, MAX_TAN)
            return CameraIntrinsics(
                fxNorm = (focalLengthMm / usedW).coerceIn(0.1f, 5f),
                fyNorm = (focalLengthMm / usedH).coerceIn(0.1f, 5f),
                cxNorm = 0.5f,
                cyNorm = 0.5f,
                camTanX = tanX,
                camTanY = tanY,
                imageWidth = outputWidth,
                imageHeight = outputHeight,
                source = CalibrationSource.CAMERA2_SENSOR_GEOMETRY,
            )
        }

        /** Queries static Camera2 metadata for the default back camera without opening the camera. */
        fun probeCamera2(context: Context): CameraIntrinsics {
            return runCatching {
                val manager = context.getSystemService(CameraManager::class.java) ?: return fallbackIntrinsics()
                val backId = manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                } ?: return fallbackIntrinsics()
                val chars = manager.getCameraCharacteristics(backId)
                val active = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                val calib = chars.get(CameraCharacteristics.LENS_INTRINSIC_CALIBRATION)
                if (calib != null && calib.size >= 4 && active != null && calib[0] > 1f && calib[1] > 1f) {
                    val dist = chars.get(CameraCharacteristics.LENS_DISTORTION)?.toList().orEmpty()
                    fromPixelIntrinsics(
                        fx = calib[0],
                        fy = calib[1],
                        cx = calib[2],
                        cy = calib[3],
                        width = active.width(),
                        height = active.height(),
                        source = CalibrationSource.CAMERA2_INTRINSICS,
                        radialDistortion = dist,
                    )?.let { return it }
                }
                val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
                val size = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                if (focal != null && size != null) {
                    val maxW = max(size.width, size.height)
                    val maxH = min(size.width, size.height)
                    fromCamera2Sensor(focal, maxW, maxH, 1280, 960)?.let { return it }
                }
                fallbackIntrinsics()
            }.getOrDefault(fallbackIntrinsics())
        }

        fun createInitial(context: Context, prefs: Prefs, widthPx: Int, heightPx: Int, refreshRateHz: Float): DeviceProfile {
            val metrics = context.resources.displayMetrics
            val xdpi = metrics.xdpi.takeIf { it.isFinite() && it > 1f } ?: 400f
            val ydpi = metrics.ydpi.takeIf { it.isFinite() && it > 1f } ?: 400f
            val nowMs = System.currentTimeMillis()
            val cam = probeCamera2(context)
            return DeviceProfile(
                manufacturer = Build.MANUFACTURER ?: "unknown",
                model = Build.MODEL ?: "unknown",
                androidSdk = Build.VERSION.SDK_INT,
                camera = cam,
                cameraToHead = CameraExtrinsic(source = CalibrationSource.DEFAULT_FALLBACK),
                eye = EyeProfile(prefs.ipdMm, prefs.lensMm, prefs.distortion),
                displayLens = DisplayLensProfile(
                    widthPx = widthPx.coerceAtLeast(1),
                    heightPx = heightPx.coerceAtLeast(1),
                    xdpi = xdpi,
                    ydpi = ydpi,
                    widthMeters = widthPx.coerceAtLeast(1) / xdpi * METERS_PER_INCH,
                    heightMeters = heightPx.coerceAtLeast(1) / ydpi * METERS_PER_INCH,
                    refreshRateHz = refreshRateHz.takeIf { it.isFinite() && it > 0f } ?: 60f,
                ),
                createdAtMs = nowMs,
                updatedAtMs = nowMs,
                cameraIntrinsicsUpdatedAtMs = nowMs,
            )
        }

        fun deserialize(text: String): DeviceProfile? {
            val map = HashMap<String, String>()
            for (line in text.lineSequence()) {
                val idx = line.indexOf('=')
                if (idx <= 0) continue
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
            return runCatching {
                val dist = map["cam.distortion"].orEmpty()
                    .split(',').filter { it.isNotBlank() }.map { it.toFloat() }
                DeviceProfile(
                    manufacturer = map.getValue("manufacturer"),
                    model = map.getValue("model"),
                    androidSdk = map.getValue("androidSdk").toInt(),
                    camera = CameraIntrinsics(
                        fxNorm = map.getValue("cam.fxNorm").toFloat(),
                        fyNorm = map.getValue("cam.fyNorm").toFloat(),
                        cxNorm = map.getValue("cam.cxNorm").toFloat(),
                        cyNorm = map.getValue("cam.cyNorm").toFloat(),
                        camTanX = map.getValue("cam.tanX").toFloat(),
                        camTanY = map.getValue("cam.tanY").toFloat(),
                        imageWidth = map.getValue("cam.width").toInt(),
                        imageHeight = map.getValue("cam.height").toInt(),
                        source = CalibrationSource.valueOf(map.getValue("cam.source")),
                        radialDistortion = dist,
                    ),
                    cameraToHead = CameraExtrinsic(
                        offsetMetersX = map.getValue("ext.tx").toFloat(),
                        offsetMetersY = map.getValue("ext.ty").toFloat(),
                        offsetMetersZ = map.getValue("ext.tz").toFloat(),
                        rotEulerDegX = map.getValue("ext.rx").toFloat(),
                        rotEulerDegY = map.getValue("ext.ry").toFloat(),
                        rotEulerDegZ = map.getValue("ext.rz").toFloat(),
                        source = CalibrationSource.valueOf(map.getValue("ext.source")),
                    ),
                    eye = EyeProfile(
                        ipdMm = map.getValue("eye.ipdMm").toInt(),
                        lensDistanceMm = map.getValue("eye.lensMm").toInt(),
                        distortionPercent = map.getValue("eye.distortionPct").toInt(),
                    ),
                    displayLens = DisplayLensProfile(
                        widthPx = map.getValue("disp.widthPx").toInt(),
                        heightPx = map.getValue("disp.heightPx").toInt(),
                        xdpi = map.getValue("disp.xdpi").toFloat(),
                        ydpi = map.getValue("disp.ydpi").toFloat(),
                        widthMeters = map.getValue("disp.widthM").toFloat(),
                        heightMeters = map.getValue("disp.heightM").toFloat(),
                        refreshRateHz = map.getValue("disp.refreshHz").toFloat(),
                        k1Base = map.getValue("disp.k1").toFloat(),
                        k2Base = map.getValue("disp.k2").toFloat(),
                    ),
                    createdAtMs = map.getValue("ts.createdAtMs").toLong(),
                    updatedAtMs = map.getValue("ts.updatedAtMs").toLong(),
                    cameraIntrinsicsUpdatedAtMs = map.getValue("ts.camUpdatedAtMs").toLong(),
                )
            }.getOrNull()
        }
    }
}
