package dev.kurucan.vision

import dev.kurucan.vision.InputArbiter.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputArbiterTest {
    @Test fun exclusiveOwnershipBlocksCompetingDownAndUp() {
        val arbiter = InputArbiter()
        assertTrue(arbiter.acquireDown(Source.HAND))
        assertEquals(Source.HAND, arbiter.activeOwner)

        // Competing sources cannot steal ownership or release HAND's press
        assertFalse(arbiter.acquireDown(Source.CONTROLLER))
        assertFalse(arbiter.acquireDown(Source.VOLUME))
        assertFalse(arbiter.acquireDown(Source.GAZE_PINCH))
        assertFalse(arbiter.releaseUp(Source.CONTROLLER))
        assertFalse(arbiter.releaseUp(Source.VOLUME))
        assertEquals(Source.HAND, arbiter.activeOwner)
        assertEquals(5L, arbiter.conflictCount)

        // Only HAND can release normally
        assertTrue(arbiter.releaseUp(Source.HAND))
        assertEquals(Source.NONE, arbiter.activeOwner)
    }

    @Test fun sourceCancelNeverCancelsUnrelatedOwner() {
        val arbiter = InputArbiter()
        assertTrue(arbiter.acquireDown(Source.CONTROLLER))
        // Hand tracking loss while holding controller button must not abort controller drag
        assertFalse(arbiter.cancel(Source.HAND, "hand_lost"))
        assertEquals(Source.CONTROLLER, arbiter.activeOwner)

        // Matching owner cancel clears ownership cleanly
        assertTrue(arbiter.cancel(Source.CONTROLLER, "controller_disconnected"))
        assertEquals(Source.NONE, arbiter.activeOwner)
        assertEquals("controller_disconnected", arbiter.lastCancelReason)
        // Subsequent up after cancel must not fire
        assertFalse(arbiter.releaseUp(Source.CONTROLLER))
    }

    @Test fun globalCancelAllClearsAnyOwnerForSafeCancelPaths() {
        val arbiter = InputArbiter()
        assertTrue(arbiter.acquireDown(Source.VOLUME))
        assertEquals(Source.VOLUME, arbiter.cancelAll("thermal_suspend"))
        assertEquals(Source.NONE, arbiter.activeOwner)
        assertEquals("thermal_suspend", arbiter.lastCancelReason)
        assertEquals(Source.NONE, arbiter.cancelAll("pause"))
    }

    @Test fun dwellAndHandRayPolicyRespectActiveOwner() {
        val arbiter = InputArbiter()
        assertTrue(arbiter.canDwell(handVisible = false))
        assertFalse(arbiter.canDwell(handVisible = true))
        assertTrue(arbiter.allowsHandRay())

        assertTrue(arbiter.acquireDown(Source.VOLUME))
        assertFalse(arbiter.canDwell(handVisible = false))
        assertFalse(arbiter.allowsHandRay())
        assertTrue(arbiter.releaseUp(Source.VOLUME))

        assertTrue(arbiter.acquireDown(Source.GAZE_PINCH))
        assertTrue(arbiter.allowsHandRay())
        assertTrue(arbiter.cancel(Source.GAZE_PINCH, "tracking_lost"))
        assertTrue(arbiter.canDwell(handVisible = false))
    }

    @Test fun pinchSourceSelectionAndRapidTransitions() {
        assertEquals(Source.HAND, InputArbiter.pinchSource(handPointerEnabled = true, stereo = true))
        assertEquals(Source.GAZE_PINCH, InputArbiter.pinchSource(handPointerEnabled = false, stereo = true))
        assertEquals(Source.HAND, InputArbiter.pinchSource(handPointerEnabled = false, stereo = false))

        val arbiter = InputArbiter()
        assertTrue(arbiter.acquireDown(Source.HAND))
        assertTrue(arbiter.releaseUp(Source.HAND))
        assertTrue(arbiter.acquireDown(Source.GAZE_PINCH))
        assertTrue(arbiter.cancel(Source.GAZE_PINCH, "mode_switch"))
        assertTrue(arbiter.acquireDown(Source.VOLUME))
        assertTrue(arbiter.releaseUp(Source.VOLUME))
        assertEquals(0L, arbiter.conflictCount)
    }
}
