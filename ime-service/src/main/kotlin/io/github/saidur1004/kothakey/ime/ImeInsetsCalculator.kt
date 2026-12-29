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
        val effectiveInsetPx = if (safeVisible > 0) {
            // System explicitly reports real overlap with the visible nav/cutout bar
            if (safeReserved > 0) {
                (safeVisible - safeReserved).coerceAtLeast(0)
            } else {
                safeVisible
            }
        } else if (sdkInt >= 35 && isWindowMeasuredAtScreenBottom) {
            // Android 15–16 edge-to-edge fallback ONLY when window truly overlaps the bottom edge
            val unreservedNav = (safeIgnoring - safeReserved).coerceAtLeast(0)
            val minLandscapeFloor = if (isLandscape && safeIgnoring > 0) {
                (38f * density).toInt()
            } else {
                0
            }
            maxOf(unreservedNav, minLandscapeFloor - safeReserved).coerceAtLeast(0)
        } else {
            // Non-edge-to-edge (Android 8–14, Samsung One UI, or window docked above system nav bar):
            // 0 extra nav inset so we never double-pad above the system's own `v` bar!
            0
        }

        return effectiveInsetPx + extraBottomPx
    }
}
