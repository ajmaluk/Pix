package dev.kurucan.vision

import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeCancelTest {
    private class RecordingSink : PinchDetector.Sink {
        val events = StringBuilder()
        override fun onHand(tips: FloatArray, closeness: Float, depth: Float, palm: Float) = Unit
        override fun onPinchDown() { events.append('D') }
        override fun onPinchUp() { events.append('U') }
        override fun onPinchCancel() { events.append('C') }
        override fun onHandLost() { events.append('L') }
    }

    @Test fun trackingLossWhilePinchedCancelsNeverClicks() {
        val sink = RecordingSink()
        val p = PinchDetector(sink)
        val tips = FloatArray(10)
        p.update(tips, 0.2f, 0.4f)
        p.update(tips, 0.2f, 0.4f)
        assertTrue(p.isDown)
        repeat(PinchDetector.LOSS_TOLERANCE_DOWN - 1) { p.lost() }
        assertEquals("D", sink.events.toString())
        p.lost()
        assertFalse(p.isDown)
        assertEquals("DCL", sink.events.toString())
        assertFalse(sink.events.contains('U'))
    }

    @Test fun repeatedLossAndReappearClosedDoesNotSpuriouslyReclick() {
        val sink = RecordingSink()
        val p = PinchDetector(sink)
        val tips = FloatArray(10)
        repeat(2) { p.update(tips, 0.2f, 0.4f) }
        repeat(PinchDetector.LOSS_TOLERANCE_DOWN) { p.lost() }
        // Reappearing already pinched must wait for an open frame first.
        repeat(4) { p.update(tips, 0.2f, 0.4f) }
        repeat(PinchDetector.LOSS_TOLERANCE_UP) { p.lost() }
        assertEquals("DCLL", sink.events.toString())

        // After seeing an open hand, normal pinching works again.
        p.update(tips, 0.8f, 0.4f)
        repeat(2) { p.update(tips, 0.2f, 0.4f) }
        repeat(2) { p.update(tips, 0.8f, 0.4f) }
        assertEquals("DCLLDU", sink.events.toString())
    }

    @Test fun lowConfidenceWhilePinchedCancelsAndNeverClicks() {
        val sink = RecordingSink()
        val p = PinchDetector(sink)
        val tips = FloatArray(10)
        repeat(2) { p.update(tips, 0.2f, 0.4f, confidence = 0.9f) }
        p.update(tips, 0.8f, 0.4f, confidence = 0.2f) // even open gap with low confidence cancels, not up!
        assertEquals("DC", sink.events.toString())
        assertFalse(p.isDown)
    }

    @Test fun rapidPinchAndCancelPathsStayConsistent() {
        val sink = RecordingSink()
        val p = PinchDetector(sink)
        val tips = FloatArray(10)
        // Rapid valid pinches
        repeat(3) {
            p.update(tips, 0.2f, 0.4f)
            p.update(tips, 0.2f, 0.4f)
            p.update(tips, 0.8f, 0.4f)
            p.update(tips, 0.8f, 0.4f)
        }
        assertEquals("DUDUDU", sink.events.toString())

        // Pause / thermal suspend / service disconnect / conflicting source cancel
        repeat(2) { p.update(tips, 0.2f, 0.4f) }
        p.cancel()
        p.cancel() // idempotent
        p.reset() // still no duplicate cancel or up
        assertEquals("DUDUDUDCL", sink.events.toString())
    }

    @Test fun touchForwarderSendsActionCancelOnCancelAndWindowDestruction() {
        val sent = mutableListOf<Triple<Int, Float, Float>>()
        val f = TouchForwarder { action, x, y, _ -> sent += Triple(action, x, y) }

        f.down(100f, 100f, nowMs = 10L, deadZonePx = 20f)
        f.move(105f, 105f) // inside dead zone
        f.move(150f, 120f) // triggers drag
        f.cancel()
        f.cancel() // idempotent
        f.up() // ignored after cancel
        assertEquals(
            listOf(
                Triple(MotionEvent.ACTION_DOWN, 100f, 100f),
                Triple(MotionEvent.ACTION_MOVE, 150f, 120f),
                Triple(MotionEvent.ACTION_CANCEL, 150f, 120f),
            ),
            sent,
        )

        // Window destroyed mid-touch cancels and rejects subsequent events
        sent.clear()
        f.down(50f, 60f, nowMs = 20L, deadZonePx = 20f)
        f.markClosed()
        f.down(10f, 10f, nowMs = 30L, deadZonePx = 20f)
        f.move(80f, 80f)
        f.up()
        assertEquals(
            listOf(
                Triple(MotionEvent.ACTION_DOWN, 50f, 60f),
                Triple(MotionEvent.ACTION_CANCEL, 50f, 60f),
            ),
            sent,
        )
    }

    @Test fun touchForwarderCancelsPreviousGestureBeforeConflictingDown() {
        val actions = mutableListOf<Int>()
        val f = TouchForwarder { action, _, _, _ -> actions += action }
        f.down(10f, 10f, nowMs = 1L, deadZonePx = 10f)
        f.down(90f, 90f, nowMs = 2L, deadZonePx = 10f)
        f.up()
        assertEquals(
            listOf(
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_CANCEL,
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_UP,
            ),
            actions,
        )
    }
}
