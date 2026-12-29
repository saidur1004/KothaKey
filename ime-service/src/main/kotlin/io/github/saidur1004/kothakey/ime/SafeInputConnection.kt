package io.github.saidur1004.kothakey.ime

import android.text.TextUtils
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import io.github.saidur1004.kothakey.engine.phonetic.BanglaGraphemeSplitter

/**
 * Null-safe, conservative wrapper around Android's [InputConnection].
 *
 * Mitigates known browser (Chrome/Firefox), chat (WhatsApp/Messenger), and
 * Jetpack Compose TextField bugs:
 * - Avoids aggressive batch mutations while composing regions are active.
 * - Syncs cursor/selection offsets from onUpdateSelection.
 * - Uses KEYCODE_DEL when a non-empty text selection is active so selected ranges
 *   delete cleanly in both Compose BasicTextField/OutlinedTextField and classic EditText.
 * - Uses BanglaGraphemeSplitter on committed text so deleting র‍্য or ্‌ never strands
 *   invisible orphan ZWJ/ZWNJ joiners.
 * - Uses DPAD_LEFT/DPAD_RIGHT key events for Spacebar cursor scrubbing so Compose's
 *   internal EditingBuffer never desyncs.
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

    fun resetTracking() {
        selectionStart = -1
        selectionEnd = -1
        composingStart = -1
        composingEnd = -1
    }

    fun hasActiveComposing(): Boolean = composingStart >= 0 && composingEnd > composingStart

    fun hasActiveSelection(): Boolean =
        selectionStart >= 0 && selectionEnd >= 0 && selectionStart != selectionEnd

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

    fun getTextBeforeCursor(maxChars: Int): String? {
        if (maxChars <= 0) return ""
        val ic = provider() ?: return null
        return runCatching { ic.getTextBeforeCursor(maxChars, 0)?.toString() }.getOrNull()
    }

    fun selectAll(): Boolean = performContextAction(android.R.id.selectAll)

    fun cut(): Boolean = performContextAction(android.R.id.cut)

    fun copy(): Boolean = performContextAction(android.R.id.copy)

    fun paste(): Boolean = performContextAction(android.R.id.paste)

    private fun performContextAction(actionId: Int): Boolean {
        val ic = provider() ?: return false
        return runCatching {
            if (hasActiveComposing()) {
                ic.finishComposingText()
            }
            ic.performContextMenuAction(actionId)
        }.getOrDefault(false)
    }

    fun deleteExactCharsBeforeCursor(count: Int): Boolean {
        if (count <= 0) return false
        val ic = provider() ?: return false
        return runCatching { ic.deleteSurroundingText(count, 0) }.getOrDefault(false)
    }

    /**
     * Deletes one safe unit backward on committed text (handles active selections,
     * UTF-16 surrogate pairs, and Bangla ZWJ/ZWNJ joiner tails safely).
     */
    fun deleteBackward(): Boolean {
        val ic = provider() ?: return false
        return runCatching {
            val selectedText = ic.getSelectedText(0)
            if (!selectedText.isNullOrEmpty() || hasActiveSelection()) {
                sendKeyClick(ic, KeyEvent.KEYCODE_DEL)
                return@runCatching true
            }

            val before = ic.getTextBeforeCursor(6, 0)
            if (!before.isNullOrEmpty()) {
                val deleteUnits = BanglaGraphemeSplitter.lastDeleteUnitLength(before)
                if (deleteUnits > 1) {
                    val deleted = ic.deleteSurroundingText(deleteUnits, 0)
                    if (deleted) return@runCatching true
                }
            }

            val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
            if (!deleted) {
                sendKeyClick(ic, KeyEvent.KEYCODE_DEL)
            }
            true
        }.getOrDefault(false)
    }

    fun moveCursorBy(steps: Int): Boolean {
        if (steps == 0) return false
        val ic = provider() ?: return false
        val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val count = kotlin.math.abs(steps).coerceAtMost(24)
        return runCatching {
            if (hasActiveComposing()) {
                ic.finishComposingText()
            }
            repeat(count) {
                sendKeyClick(ic, keyCode)
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Dispatches directional navigation / Home / End key events with optional Shift-selection
     * (`META_SHIFT_ON`) so users can select text precisely even when native long-press handles fail.
     */
    fun navigateKey(keyCode: Int, extendSelection: Boolean = false): Boolean {
        val ic = provider() ?: return false
        val metaState = if (extendSelection) {
            KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        } else {
            0
        }
        return runCatching {
            if (hasActiveComposing()) {
                ic.finishComposingText()
            }
            val now = android.os.SystemClock.uptimeMillis()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
            true
        }.getOrDefault(false)
    }

    fun performEnterAction(actionType: EnterActionType): Boolean {
        val ic = provider() ?: return false
        return runCatching {
            if (hasActiveComposing()) {
                ic.finishComposingText()
            }
            if (actionType == EnterActionType.NEWLINE) {
                if (!ic.commitText("\n", 1)) {
                    sendKeyClick(ic, KeyEvent.KEYCODE_ENTER)
                }
                true
            } else {
                val handled = ic.performEditorAction(actionType.imeActionId)
                if (!handled) {
                    sendKeyClick(ic, KeyEvent.KEYCODE_ENTER)
                }
                true
            }
        }.getOrDefault(false)
    }

    fun shouldAutoCapitalizeSentence(): Boolean {
        val ic = provider() ?: return false
        return runCatching {
            val capsMode = ic.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES)
            capsMode != 0
        }.getOrDefault(false)
    }

    private fun sendKeyClick(ic: InputConnection, keyCode: Int) {
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
