package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mandatory regression tests for Critical Bug #1 (WhatsApp "Ki kori" Send composing resurface).
 */
class ComposingSyncGuardTest {

    @Test
    fun whatsappSend_clearsComposingEvenWhenExpectingOwnUpdate() {
        // User typed "Ki kori" (rawWordBuffer = "kori"), tapped Send immediately before
        // onUpdateSelection settled. WhatsApp clears EditText -> sel=0,0, candidates=-1,-1, text=""
        val invalidate = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = true,
            newSelStart = 0,
            newSelEnd = 0,
            candidatesStart = -1,
            candidatesEnd = -1,
            textBeforeCursorSample = "",
            expectingOwnUpdate = true,
        )
        assertTrue("Host clear-to-empty on Send MUST invalidate stale 'kori' buffer", invalidate)
    }

    @Test
    fun whatsappSend_clearsComposingWhenCandidatesStripped() {
        val invalidate = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = true,
            newSelStart = 0,
            newSelEnd = 0,
            candidatesStart = -1,
            candidatesEnd = -1,
            textBeforeCursorSample = null,
            expectingOwnUpdate = false,
        )
        assertTrue("Stripped composing span MUST invalidate buffer", invalidate)
    }

    @Test
    fun restartInputAfterSend_neverReinjectsOldComposingBuffer() {
        assertTrue(
            "onStartInput/onStartInputView(restarting=true) must always clear buffer",
            ComposingSyncGuard.shouldClearBufferOnInputRestart(),
        )
    }

    @Test
    fun normalTypingSelfCallback_preservesActiveComposing() {
        // KothaKey typed 'i' of "kori": sel=7,7, candidates=3,7, textBefore="kori"
        val invalidate = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = true,
            newSelStart = 7,
            newSelEnd = 7,
            candidatesStart = 3,
            candidatesEnd = 7,
            textBeforeCursorSample = "kori",
            expectingOwnUpdate = true,
        )
        assertFalse("Normal self-update during typing must NOT clear active composing", invalidate)
    }

    @Test
    fun externalCursorJumpOrSelection_invalidatesComposing() {
        val jumpedOutside = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = true,
            newSelStart = 1,
            newSelEnd = 1,
            candidatesStart = 3,
            candidatesEnd = 7,
            textBeforeCursorSample = "K",
            expectingOwnUpdate = false,
        )
        assertTrue("Jumping cursor outside composing span must clear buffer", jumpedOutside)

        val rangeSelected = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = true,
            newSelStart = 3,
            newSelEnd = 7,
            candidatesStart = 3,
            candidatesEnd = 7,
            textBeforeCursorSample = "kori",
            expectingOwnUpdate = false,
        )
        assertTrue("Selecting a range must clear buffer", rangeSelected)
    }
}
