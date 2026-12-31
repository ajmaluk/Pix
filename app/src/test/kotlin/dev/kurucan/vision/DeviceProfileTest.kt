package dev.kurucan.vision

import dev.kurucan.vision.DeviceProfile.CalibrationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileTest {
    @Test fun camera2SensorGeometryComputesAspectCroppedTangents() {
        // 4:3 sensor (6.4 x 4.8 mm), 4.8 mm focal length, 4:3 output -> tanX = 3.2/4.8 = 0.6667, tanY = 2.4/4.8 = 0.5
        val p43 = DeviceProfile.fromCamera2Sensor(4.8f, 6.4f, 4.8f, 1280, 960)!!
        assertEquals(CalibrationSource.CAMERA2_SENSOR_GEOMETRY, p43.source)
        assertEquals(3.2f / 4.8f, p43.camTanX, 1e-4f)
        assertEquals(2.4f / 4.8f, p43.camTanY, 1e-4f)

        // 16:9 crop on same 4:3 sensor keeps full width, crops height to 6.4 / (16/9) = 3.6 mm
        val p169 = DeviceProfile.fromCamera2Sensor(4.8f, 6.4f, 4.8f, 1920, 1080)!!
        assertEquals(3.2f / 4.8f, p169.camTanX, 1e-4f)
        assertEquals(1.8f / 4.8f, p169.camTanY, 1e-4f)
    }

    @Test fun pixelAndArCoreIntrinsicsConvertAndRejectInvalid() {
        val pix = DeviceProfile.fromPixelIntrinsics(1000f, 1000f, 640f, 480f, 1280, 960, CalibrationSource.CAMERA2_INTRINSICS, listOf(0.1f, -0.02f))!!
        assertEquals(1000f / 1280f, pix.fxNorm, 1e-5f)
        assertEquals(0.5f, pix.cxNorm, 1e-5f)
        assertEquals(0.64f, pix.camTanX, 1e-5f)
        assertEquals(0.48f, pix.camTanY, 1e-5f)
        assertEquals(listOf(0.1f, -0.02f), pix.radialDistortion)

        val ar = DeviceProfile.fromArCoreNormalized(0.75f, 1.0f, 0.5f, 0.5f, 1280, 960)!!
        assertEquals(CalibrationSource.ARCORE_INTRINSICS, ar.source)
        assertEquals(0.5f / 0.75f, ar.camTanX, 1e-4f)
        assertEquals(0.5f, ar.camTanY, 1e-4f)

        assertNull(DeviceProfile.fromPixelIntrinsics(0f, 1000f, 640f, 480f, 1280, 960, CalibrationSource.CAMERA2_INTRINSICS))
        assertNull(DeviceProfile.fromPixelIntrinsics(Float.NaN, 1000f, 640f, 480f, 1280, 960, CalibrationSource.CAMERA2_INTRINSICS))
        assertNull(DeviceProfile.fromCamera2Sensor(-1f, 6.4f, 4.8f))
        assertNull(DeviceProfile.fromArCoreNormalized(0f, 1f, 0.5f, 0.5f, 1280, 960))
    }

    @Test fun fallbackIsGenericNotPocoF5Hardcode() {
        val fb = DeviceProfile.fallbackIntrinsics()
        assertEquals(CalibrationSource.DEFAULT_FALLBACK, fb.source)
        assertEquals(DeviceProfile.DEFAULT_FALLBACK_TAN_X, fb.camTanX, 1e-5f)
        assertEquals(DeviceProfile.DEFAULT_FALLBACK_TAN_Y, fb.camTanY, 1e-5f)
        // Explicitly not claiming Poco F5 values
        assertTrue(kotlin.math.abs(fb.camTanX - 0.694f) > 0.001f)
    }

    @Test fun serializationRoundTripPreservesAllProfileFields() {
        val cam = DeviceProfile.fromPixelIntrinsics(950f, 960f, 635f, 482f, 1280, 960, CalibrationSource.CAMERA2_INTRINSICS, listOf(0.05f, -0.01f))!!
        val original = DeviceProfile(
            manufacturer = "samsung",
            model = "SM-A546E",
            androidSdk = 34,
            camera = cam,
            cameraToHead = DeviceProfile.CameraExtrinsic(0.03f, -0.01f, 0.02f, 0f, 1.5f, 0f, CalibrationSource.MEASURED_PROFILE),
            eye = DeviceProfile.EyeProfile(ipdMm = 63, lensDistanceMm = 42, distortionPercent = 100),
            displayLens = DeviceProfile.DisplayLensProfile(2340, 1080, 403f, 403f, 0.147f, 0.068f, 60f),
            createdAtMs = 1000L,
            updatedAtMs = 2000L,
            cameraIntrinsicsUpdatedAtMs = 1500L,
        )
        val restored = DeviceProfile.deserialize(original.serialize())
        assertNotNull(restored)
        assertEquals(original, restored)
        assertTrue(restored!!.summary().contains("SM-A546E"))
        assertTrue(restored.summary().contains("CAMERA2_INTRINSICS"))
    }
}
