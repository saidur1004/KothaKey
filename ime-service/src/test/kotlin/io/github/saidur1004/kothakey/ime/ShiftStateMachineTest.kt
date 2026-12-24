package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftStateMachineTest {

    @Test
    fun singleTap_activatesOneShotAndResetsAfterLetter() {
        val sm = ShiftStateMachine(doubleTapWindowMs = 300L)
        assertFalse(sm.isUppercase)

        sm.onShiftPressDown(1000L)
        sm.onShiftRelease(1050L)
        assertEquals(ShiftState.ONE_SHOT, sm.state)
        assertTrue(sm.isUppercase)

        sm.onLetterTyped()
        assertEquals(ShiftState.OFF, sm.state)
        assertFalse(sm.isUppercase)
    }

    @Test
    fun doubleTapWithinWindow_locksCapsAndPersistsAcrossLetters() {
        val sm = ShiftStateMachine(doubleTapWindowMs = 320L)

        // First tap
        sm.onShiftPressDown(1000L)
        sm.onShiftRelease(1040L)
        assertEquals(ShiftState.ONE_SHOT, sm.state)

        // Second tap within window
        sm.onShiftPressDown(1180L)
        sm.onShiftRelease(1220L)
        assertEquals(ShiftState.CAPS_LOCK, sm.state)
        assertTrue(sm.isUppercase)

        // Typing letters must keep Caps Lock active
        sm.onLetterTyped()
        sm.onLetterTyped()
        assertEquals(ShiftState.CAPS_LOCK, sm.state)

        // Third tap turns Caps Lock off
        sm.onShiftPressDown(2000L)
        sm.onShiftRelease(2040L)
        assertEquals(ShiftState.OFF, sm.state)
    }

    @Test
    fun multiTouchHoldShiftAndType_returnsToOffOnRelease() {
        val sm = ShiftStateMachine()
        sm.onShiftPressDown(1000L)
        assertEquals(ShiftState.HELD, sm.state)
        assertTrue(sm.isUppercase)

        sm.onLetterTyped()
        assertEquals(ShiftState.HELD, sm.state)
        sm.onLetterTyped()
        assertEquals(ShiftState.HELD, sm.state)

        sm.onShiftRelease(1500L)
        assertEquals(ShiftState.OFF, sm.state)
        assertFalse(sm.isUppercase)
    }

    @Test
    fun autoCapitalize_onlyAffectsOffOrOneShotNeverCapsLock() {
        val sm = ShiftStateMachine()
        sm.applyAutoCapitalize(true)
        assertEquals(ShiftState.ONE_SHOT, sm.state)
        sm.applyAutoCapitalize(false)
        assertEquals(ShiftState.OFF, sm.state)

        // Lock caps and ensure autoCap=false does not clear it
        sm.onShiftPressDown(100L)
        sm.onShiftRelease(120L)
        sm.onShiftPressDown(200L)
        sm.onShiftRelease(220L)
        assertEquals(ShiftState.CAPS_LOCK, sm.state)

        sm.applyAutoCapitalize(false)
        assertEquals(ShiftState.CAPS_LOCK, sm.state)
    }
}
