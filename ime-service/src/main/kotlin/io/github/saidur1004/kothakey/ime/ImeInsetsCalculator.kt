package io.github.saidur1004.kothakey.ime

/**
 * Pure, device-independent IME bottom-inset calculator (100% JVM unit-testable).
 *
 * Fixes the two opposing OEM/Android bugs simultaneously:
 * - Samsung One UI (e.g., Galaxy S20 5G on Android 13–14): the system docks the IME window
 *   *above* its own navigation/`v` hide-keyboard bar, so `visibleNavBottom == 0` while
 *   `ignoringVisNavBottom` still reports the full ~48dp nav bar height. Blindly taking
 *   `maxOf(visible, ignoringVis)` created a massive ~58dp blank white chin above the `v` bar.
 * - Android 15–16 Edge-to-Edge (e.g., Pixel & AVD): after a Dark<->Light config change,
 *   `visibleNavBottom` can briefly drop to 0 even though the IME window *still* reaches the
 *   bottom of the screen (`reservedBelowPx == 0`).
 */
object ImeInsetsCalculator {

    fun computeBottomPaddingPx(
        sdkInt: Int,
        isLandscape: Boolean,
        density: Float,
        visibleNavBottomPx: Int,
        ignoringVisNavBottomPx: Int,
        reservedBelowWindowPx: Int,
        isWindowMeasuredAtScreenBottom: Boolean,
    ): Int {
        val safeVisible = visibleNavBottomPx.coerceAtLeast(0)
        val safeIgnoring = ignoringVisNavBottomPx.coerceAtLeast(0)
        val safeReserved = reservedBelowWindowPx.coerceAtLeast(0)

        // Small breathing margin under the bottom key row (never a huge chin)
        val extraBottomPx = ((if (isLandscape) 4f else 4f) * density).toInt().coerceAtLeast(0)

        // Only apply ignoring-visibility nav height for the portion NOT already reserved below our window.
        val effectiveInsetPx = if (sdkInt >= 35 && isWindowMeasuredAtScreenBottom) {
            // Android 15–17 edge-to-edge: visible.bottom can report just the gesture pill (24dp)
            // or transiently drop to 0 while the system still draws the `v` & globe bar (~48dp).
            val fullNavOrCutout = maxOf(safeVisible, safeIgnoring)
            val unreservedNav = (fullNavOrCutout - safeReserved).coerceAtLeast(0)
            val minImeBarFloor = if (fullNavOrCutout > 0) {
                ((if (isLandscape) 38f else 46f) * density).toInt()
            } else {
                0
            }
            maxOf(unreservedNav, minImeBarFloor - safeReserved).coerceAtLeast(0)
        } else if (safeVisible > 0) {
            // Non-edge-to-edge / API 26–34: trust explicit visible overlap minus reserved space
            if (safeReserved > 0) {
                (safeVisible - safeReserved).coerceAtLeast(0)
            } else {
                safeVisible
            }
        } else {
            // Samsung One UI (Galaxy S20 5G, Android 13–14) or window docked above system nav bar:
            // 0 extra nav inset so we never double-pad above the system's own `v` bar!
            0
        }

        return effectiveInsetPx + extraBottomPx
    }
}
