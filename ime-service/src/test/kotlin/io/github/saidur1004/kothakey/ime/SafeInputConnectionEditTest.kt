package io.github.saidur1004.kothakey.ime

import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SafeInputConnectionEditTest {

    private class RecordingInputConnection(
        var textBefore: String = "Ki kori",
    ) : InputConnectionWrapper(null, true) {
        val performedActions = mutableListOf<Int>()
        val dispatchedKeys = mutableListOf<KeyEvent>()
        var finishComposingCount = 0

        override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence =
            textBefore.takeLast(n)

        override fun finishComposingText(): Boolean {
            finishComposingCount++
            return true
        }

        override fun performContextMenuAction(id: Int): Boolean {
            performedActions += id
            return true
        }

        override fun sendKeyEvent(event: KeyEvent): Boolean {
            dispatchedKeys += event
            return true
        }
    }

    @Test
    fun contextMenuActions_finishComposingAndForwardSafely() {
        val fakeIc = RecordingInputConnection("hello world")
        val safe = SafeInputConnection { fakeIc }
        safe.onSelectionUpdated(5, 5, 0, 5)

        assertEquals("orld", safe.getTextBeforeCursor(4))
        assertTrue(safe.selectAll())
        assertTrue(safe.copy())
        assertTrue(safe.cut())
        assertTrue(safe.paste())

        assertEquals(
            listOf(android.R.id.selectAll, android.R.id.copy, android.R.id.cut, android.R.id.paste),
            fakeIc.performedActions,
        )
        assertTrue("Expected finishComposingText before context action", fakeIc.finishComposingCount >= 1)
    }

    @Test
    fun nullInputConnection_neverThrows() {
        val safe = SafeInputConnection { null as InputConnection? }
        assertNull(safe.getTextBeforeCursor(4))
        assertFalse(safe.selectAll())
        assertFalse(safe.copy())
        assertFalse(safe.cut())
        assertFalse(safe.paste())
        assertFalse(safe.navigateKey(KeyEvent.KEYCODE_DPAD_LEFT, extendSelection = true))
    }

    @Test
    fun navigateKey_dispatchesDirectionalAndShiftSelectionEvents() {
        val fakeIc = RecordingInputConnection("bangla")
        val safe = SafeInputConnection { fakeIc }

        assertTrue(safe.navigateKey(KeyEvent.KEYCODE_DPAD_LEFT, extendSelection = false))
        assertTrue(safe.navigateKey(KeyEvent.KEYCODE_DPAD_RIGHT, extendSelection = true))
        assertTrue(safe.navigateKey(KeyEvent.KEYCODE_MOVE_END, extendSelection = true))

        assertEquals(6, fakeIc.dispatchedKeys.size)
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, fakeIc.dispatchedKeys[0].keyCode)
        assertFalse(fakeIc.dispatchedKeys[0].isShiftPressed)
        assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, fakeIc.dispatchedKeys[2].keyCode)
        assertTrue(fakeIc.dispatchedKeys[2].isShiftPressed)
        assertEquals(KeyEvent.KEYCODE_MOVE_END, fakeIc.dispatchedKeys[4].keyCode)
        assertTrue(fakeIc.dispatchedKeys[4].isShiftPressed)
    }
}
