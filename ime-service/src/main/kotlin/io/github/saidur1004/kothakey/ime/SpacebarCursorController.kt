package io.github.saidur1004.kothakey.ime

import kotlin.math.abs

/**
 * Pure-logic controller for Spacebar horizontal swipe cursor control.
 *
 * Once horizontal drag exceeds [touchSlopPx], enters cursor scrubbing mode,
 * cancels the pending space commit, and emits discrete cursor step deltas
 * every [stepDistancePx].
 */
class SpacebarCursorController(
    private val touchSlopPx: Float,
    private val stepDistancePx: Float,
) {
    var isActive: Boolean = false
        private set

    var isScrubbing: Boolean = false
        private set

    private var downX: Float = 0f
    private var lastStepX: Float = 0f

    fun onDown(x: Float) {
        isActive = true
        isScrubbing = false
        downX = x
        lastStepX = x
    }

    /**
     * Returns cursor step delta (negative = left, positive = right, 0 = no step yet).
     */
    fun onMove(x: Float): Int {
        if (!isActive) return 0

        if (!isScrubbing) {
            if (abs(x - downX) < touchSlopPx) {
                return 0
            }
            isScrubbing = true
            lastStepX = x
            return if (x > downX) 1 else -1
        }

        val delta = x - lastStepX
        val safeStep = stepDistancePx.coerceAtLeast(1f)
        val steps = (delta / safeStep).toInt()
        if (steps != 0) {
            lastStepX += steps * safeStep
        }
        return steps
    }

    /**
     * Ends tracking and returns true ONLY if a normal space should be committed.
     */
    fun onUp(): Boolean {
        val shouldCommitSpace = isActive && !isScrubbing
        cancel()
        return shouldCommitSpace
    }

    fun cancel() {
        isActive = false
        isScrubbing = false
        downX = 0f
        lastStepX = 0f
    }
}
