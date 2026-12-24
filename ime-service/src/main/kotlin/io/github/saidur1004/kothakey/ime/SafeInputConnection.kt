package io.github.saidur1004.kothakey.ime

import android.view.inputmethod.InputConnection

/**
 * Null-safe, conservative wrapper around Android's [InputConnection].
 *
 * Mitigates known browser (Chrome/Firefox), chat (WhatsApp/Messenger), and
 * Jetpack Compose TextField bugs by avoiding aggressive batch edits while
 * composing regions are active and always syncing against onUpdateSelection.
 */
class SafeInputConnection(private val provider: () -> InputConnection?) {

    @Volatile
    var selectionStart: Int = -1
        private set

    @Volatile
    var selectionEnd: Int = -1
        private set

    @Volatile
    var composingStart: Int = -1
        private set

    @Volatile
    var composingEnd: Int = -1
        private set

    fun onSelectionUpdated(
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        selectionStart = newSelStart
        selectionEnd = newSelEnd
        composingStart = candidatesStart
        composingEnd = candidatesEnd
    }

    fun hasActiveComposing(): Boolean = composingStart >= 0 && composingEnd > composingStart

    fun setComposingText(text: CharSequence, newCursorPosition: Int = 1): Boolean {
        val ic = provider() ?: return false
        return runCatching { ic.setComposingText(text, newCursorPosition) }.getOrDefault(false)
    }

    fun commitText(text: CharSequence, newCursorPosition: Int = 1): Boolean {
        val ic = provider() ?: return false
        return runCatching { ic.commitText(text, newCursorPosition) }.getOrDefault(false)
    }

    fun finishComposingText(): Boolean {
        val ic = provider() ?: return false
        return runCatching { ic.finishComposingText() }.getOrDefault(false)
    }

    fun deleteBeforeCursorInCodePoints(count: Int = 1): Boolean {
        val ic = provider() ?: return false
        return runCatching {
            ic.deleteSurroundingTextInCodePoints(count.coerceAtLeast(1), 0)
        }.getOrDefault(false)
    }
}
