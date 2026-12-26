package io.github.saidur1004.kothakey.ime

/**
 * Deterministic Undo state & Self-Edit Guard (unit-testable on plain JVM).
 *
 * Ensures our own commitText / deleteSurroundingText callbacks in onUpdateSelection
 * never prematurely wipe the transient Undo chip, while external cursor jumps, new typing,
 * field changes, or TTL expiration (~9s) clear it reliably.
 */
data class UndoAction(
    val insertedLength: Int,
    val restoreText: String,
    val createdAtMs: Long,
)

class UndoStateTracker(
    private val ttlMs: Long = 9_000L,
) {
    var pendingUndo: UndoAction? = null
        private set

    private var expectedSelfEditCallbacks: Int = 0

    fun recordUndo(insertedLength: Int, restoreText: String, nowMs: Long, selfEditCallbacks: Int = 1) {
        pendingUndo = UndoAction(insertedLength, restoreText, nowMs)
        expectedSelfEditCallbacks = selfEditCallbacks.coerceAtLeast(0)
    }

    fun noteSelfEdit(callbacks: Int = 1) {
        expectedSelfEditCallbacks += callbacks.coerceAtLeast(1)
    }

    /**
     * Called on onUpdateSelection. Returns true if pendingUndo was cleared due to an external jump or expiry.
     */
    fun onSelectionUpdated(nowMs: Long, cursorMovedExternally: Boolean): Boolean {
        val current = pendingUndo ?: return false
        if ((nowMs - current.createdAtMs) > ttlMs) {
            clear()
            return true
        }
        if (expectedSelfEditCallbacks > 0) {
            expectedSelfEditCallbacks--
            return false
        }
        if (cursorMovedExternally) {
            clear()
            return true
        }
        return false
    }

    fun consumeIfValid(nowMs: Long): UndoAction? {
        val current = pendingUndo ?: return null
        clear()
        return if ((nowMs - current.createdAtMs) <= ttlMs) current else null
    }

    fun hasValidUndo(nowMs: Long): Boolean {
        val current = pendingUndo ?: return false
        if ((nowMs - current.createdAtMs) > ttlMs) {
            clear()
            return false
        }
        return true
    }

    fun clear() {
        pendingUndo = null
        expectedSelfEditCallbacks = 0
    }
}
