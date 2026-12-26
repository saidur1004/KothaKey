package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoStateTrackerTest {

    @Test
    fun selfEditCallbacks_doNotWipePendingUndo() {
        val tracker = UndoStateTracker(ttlMs = 9_000L)
        tracker.recordUndo(insertedLength = 5, restoreText = "ভাল", nowMs = 1000L, selfEditCallbacks = 2)

        assertFalse(tracker.onSelectionUpdated(nowMs = 1050L, cursorMovedExternally = true))
        assertFalse(tracker.onSelectionUpdated(nowMs = 1100L, cursorMovedExternally = true))
        assertTrue(tracker.hasValidUndo(nowMs = 1200L))

        // Third external cursor jump clears Undo
        assertTrue(tracker.onSelectionUpdated(nowMs = 1300L, cursorMovedExternally = true))
        assertFalse(tracker.hasValidUndo(nowMs = 1350L))
    }

    @Test
    fun ttlExpiry_invalidatesPendingUndoAutomatically() {
        val tracker = UndoStateTracker(ttlMs = 8_000L)
        tracker.recordUndo(insertedLength = 2, restoreText = "  ", nowMs = 5000L, selfEditCallbacks = 0)

        assertNotNull(tracker.pendingUndo)
        assertTrue(tracker.hasValidUndo(nowMs = 12_500L))
        assertFalse(tracker.hasValidUndo(nowMs = 13_500L))
        assertNull(tracker.consumeIfValid(nowMs = 13_500L))
    }

    @Test
    fun consumeIfValid_returnsActionOnceThenClears() {
        val tracker = UndoStateTracker(ttlMs = 9_000L)
        tracker.recordUndo(insertedLength = 2, restoreText = "  ", nowMs = 1000L)
        val consumed = tracker.consumeIfValid(nowMs = 2000L)
        assertNotNull(consumed)
        assertEquals("  ", consumed!!.restoreText)
        assertNull(tracker.consumeIfValid(nowMs = 2100L))
    }
}
