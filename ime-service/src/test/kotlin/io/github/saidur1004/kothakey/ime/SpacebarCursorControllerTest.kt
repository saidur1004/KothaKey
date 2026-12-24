package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacebarCursorControllerTest {

    @Test
    fun tapWithoutExceedingSlop_commitsSpace() {
        val controller = SpacebarCursorController(touchSlopPx = 24f, stepDistancePx = 28f)
        controller.onDown(200f)
        assertEquals(0, controller.onMove(210f))
        assertEquals(0, controller.onMove(195f))
        assertFalse(controller.isScrubbing)
        assertTrue(controller.onUp())
    }

    @Test
    fun horizontalSwipePastSlop_movesCursorAndCancelsSpaceCommit() {
        val controller = SpacebarCursorController(touchSlopPx = 20f, stepDistancePx = 25f)
        controller.onDown(200f)

        // Cross touch slop to the right -> immediate +1 step and enters scrubbing
        assertEquals(1, controller.onMove(225f))
        assertTrue(controller.isScrubbing)

        // Drag another 50px right -> +2 steps
        assertEquals(2, controller.onMove(275f))

        // Drag 25px left -> -1 step
        assertEquals(-1, controller.onMove(250f))

        // Lifting must NOT commit a space
        assertFalse(controller.onUp())
        assertFalse(controller.isScrubbing)
    }

    @Test
    fun cancel_resetsStateSafely() {
        val controller = SpacebarCursorController(touchSlopPx = 20f, stepDistancePx = 25f)
        controller.onDown(100f)
        controller.onMove(140f)
        assertTrue(controller.isScrubbing)

        controller.cancel()
        assertFalse(controller.isActive)
        assertFalse(controller.isScrubbing)
        assertFalse(controller.onUp())
    }
}
