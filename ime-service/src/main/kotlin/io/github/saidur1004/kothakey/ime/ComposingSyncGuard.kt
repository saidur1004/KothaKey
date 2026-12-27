package io.github.saidur1004.kothakey.ime

/**
 * Pure JVM-testable guard that detects when the host editor (WhatsApp Send, Messenger Send,
 * Compose OutlinedTextField clear, browser navigation, or external cursor jump) has cleared
 * or invalidated the IME's active composing region.
 *
 * Prevents the critical "stale composing re-injection" bug where tapping Send in WhatsApp
 * clears the host EditText and triggers restartInput/onUpdateSelection, and a naive IME
 * re-inserts the previous composing word ("kori") back into the empty message box.
 */
object ComposingSyncGuard {

    /**
     * Evaluates whether [onUpdateSelection] indicates the host editor cleared or moved away
     * from our buffered composing word.
     *
     * @param hasBufferedRaw True if KothaKey currently holds non-empty [rawWordBuffer].
     * @param newSelStart Updated selection start reported by host editor.
     * @param newSelEnd Updated selection end reported by host editor.
     * @param candidatesStart Updated composing start reported by host editor (-1 if none).
     * @param candidatesEnd Updated composing end reported by host editor (-1 if none).
     * @param textBeforeCursorSample Optional short sample from InputConnection.getTextBeforeCursor(4).
     * @param expectingOwnUpdate True when KothaKey itself just called setComposingText/commitText.
     */
    fun shouldInvalidateComposing(
        hasBufferedRaw: Boolean,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
        textBeforeCursorSample: String?,
        expectingOwnUpdate: Boolean,
    ): Boolean {
        if (!hasBufferedRaw) return false

        val hostClearedToEmpty = newSelStart == 0 &&
            newSelEnd == 0 &&
            candidatesStart == -1 &&
            candidatesEnd == -1 &&
            textBeforeCursorSample.isNullOrEmpty()

        // Even if KothaKey just sent a setComposingText callback, an explicit clear-to-empty
        // (e.g. WhatsApp Send button right after typing the last letter) MUST reset our buffer!
        if (hostClearedToEmpty) return true

        if (expectingOwnUpdate) {
            return false
        }

        // User highlighted a text range -> composing is no longer valid
        if (newSelStart != newSelEnd) return true

        // Host app stripped the composing span (Send button / programmatic setText(""))
        if (candidatesStart == -1 && candidatesEnd == -1) return true

        // Cursor jumped outside the active composing span
        if (candidatesStart >= 0 &&
            candidatesEnd >= candidatesStart &&
            (newSelStart < candidatesStart || newSelStart > candidatesEnd)
        ) {
            return true
        }

        // Host editor text before cursor is literally empty while we think we are composing
        if (textBeforeCursorSample != null && textBeforeCursorSample.isEmpty()) {
            return true
        }

        return false
    }

    /**
     * When host calls onStartInput / onStartInputView (including restarting = true after
     * WhatsApp Send clears EditText), we MUST NOT re-inject old rawWordBuffer text.
     */
    fun shouldClearBufferOnInputRestart(): Boolean = true
}
