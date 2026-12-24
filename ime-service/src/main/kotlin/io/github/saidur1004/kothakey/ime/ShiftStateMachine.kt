package io.github.saidur1004.kothakey.ime

/**
 * Deterministic Shift / Caps Lock state machine supporting:
 * - Single tap -> ONE_SHOT uppercase (auto-resets after next letter)
 * - Double tap within window -> CAPS_LOCK (stays uppercase until tapped again)
 * - Multi-touch Hold Shift + tap letters -> HELD uppercase (returns to OFF on release)
 * - Sentence-start auto-capitalization
 */
enum class ShiftState {
    OFF,
    ONE_SHOT,
    CAPS_LOCK,
    HELD,
}

class ShiftStateMachine(
    private val doubleTapWindowMs: Long = 320L,
) {
    var state: ShiftState = ShiftState.OFF
        private set

    private var lastShiftTapEpochMs: Long = 0L
    private var preHoldState: ShiftState = ShiftState.OFF
    private var typedWhileHeld: Boolean = false

    val isUppercase: Boolean
        get() = state != ShiftState.OFF

    fun onShiftPressDown(nowMs: Long) {
        preHoldState = state
        typedWhileHeld = false
        if (state == ShiftState.OFF) {
            state = ShiftState.HELD
        }
        // Keep timestamp tracking on release for tap detection.
        if (nowMs < 0L) lastShiftTapEpochMs = 0L
    }

    fun onShiftRelease(nowMs: Long) {
        if (typedWhileHeld) {
            // User held Shift and typed letters via multi-touch -> return cleanly to OFF.
            state = ShiftState.OFF
            typedWhileHeld = false
            lastShiftTapEpochMs = 0L
            return
        }

        // Standard tap (single tap or double tap)
        val withinDoubleTap = lastShiftTapEpochMs > 0L && (nowMs - lastShiftTapEpochMs) <= doubleTapWindowMs
        state = when (preHoldState) {
            ShiftState.OFF -> {
                lastShiftTapEpochMs = nowMs
                ShiftState.ONE_SHOT
            }
            ShiftState.ONE_SHOT -> {
                if (withinDoubleTap) {
                    lastShiftTapEpochMs = 0L
                    ShiftState.CAPS_LOCK
                } else {
                    lastShiftTapEpochMs = 0L
                    ShiftState.OFF
                }
            }
            ShiftState.CAPS_LOCK -> {
                lastShiftTapEpochMs = 0L
                ShiftState.OFF
            }
            ShiftState.HELD -> {
                lastShiftTapEpochMs = 0L
                ShiftState.OFF
            }
        }
    }

    fun onLetterTyped() {
        when (state) {
            ShiftState.HELD -> {
                typedWhileHeld = true
            }
            ShiftState.ONE_SHOT -> {
                state = ShiftState.OFF
                lastShiftTapEpochMs = 0L
            }
            ShiftState.CAPS_LOCK, ShiftState.OFF -> Unit
        }
    }

    fun applyAutoCapitalize(shouldCapitalize: Boolean) {
        if (shouldCapitalize && state == ShiftState.OFF) {
            state = ShiftState.ONE_SHOT
        } else if (!shouldCapitalize && state == ShiftState.ONE_SHOT) {
            state = ShiftState.OFF
        }
    }

    fun reset() {
        state = ShiftState.OFF
        preHoldState = ShiftState.OFF
        typedWhileHeld = false
        lastShiftTapEpochMs = 0L
    }
}
