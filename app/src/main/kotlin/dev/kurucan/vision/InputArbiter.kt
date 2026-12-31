package dev.kurucan.vision

/**
 * Arbitrates exclusive press/drag ownership across competing input sources:
 * hand pointer+pinch, gaze+pinch, controller, volume/headset button, and gaze dwell.
 *
 * Guarantees:
 *   - At most one source owns an active interaction at a time.
 *   - A competing source's down or up cannot steal or release the current owner.
 *   - Safe-cancel releases ownership without triggering release/click.
 *   - Per-source cancel (e.g. hand lost) never cancels an unrelated active owner (e.g. controller).
 */
class InputArbiter {
    enum class Source {
        NONE,
        HAND,
        GAZE_PINCH,
        CONTROLLER,
        VOLUME,
        DWELL,
    }

    var activeOwner: Source = Source.NONE
        private set

    var conflictCount: Long = 0L
        private set

    var lastCancelReason: String = ""
        private set

    /** Attempts to claim exclusive ownership for [source] on press-down. */
    fun acquireDown(source: Source): Boolean {
        if (source == Source.NONE) return false
        if (activeOwner == Source.NONE) {
            activeOwner = source
            return true
        }
        if (activeOwner != source) conflictCount++
        return false
    }

    /** Releases ownership on normal press-up only if [source] is the active owner. */
    fun releaseUp(source: Source): Boolean {
        if (source == Source.NONE) return false
        if (activeOwner == source) {
            activeOwner = Source.NONE
            return true
        }
        if (activeOwner != Source.NONE) conflictCount++
        return false
    }

    /**
     * Cancels [source]'s active interaction without emitting release/click.
     * Returns true only if [source] actually owned the interaction.
     */
    fun cancel(source: Source, reason: String): Boolean {
        if (source == Source.NONE || activeOwner != source) return false
        activeOwner = Source.NONE
        lastCancelReason = reason
        return true
    }

    /** Global cancel (pause, thermal suspend, service disconnect, window closed). */
    fun cancelAll(reason: String): Source {
        val prev = activeOwner
        if (prev != Source.NONE) {
            activeOwner = Source.NONE
            lastCancelReason = reason
        }
        return prev
    }

    /** Gaze dwell may trigger only when no hand is visible and no other source owns an interaction. */
    fun canDwell(handVisible: Boolean): Boolean = activeOwner == Source.NONE && !handVisible

    /** True if hand ray updates are permitted without fighting a non-hand owner. */
    fun allowsHandRay(): Boolean =
        activeOwner == Source.NONE || activeOwner == Source.HAND || activeOwner == Source.GAZE_PINCH

    companion object {
        fun pinchSource(handPointerEnabled: Boolean, stereo: Boolean): Source =
            if (stereo && !handPointerEnabled) Source.GAZE_PINCH else Source.HAND
    }
}
