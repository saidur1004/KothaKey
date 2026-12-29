package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeInsetsCalculatorTest {

    @Test
    fun samsungS20OneUiAndroid13_doesNotDoublePadBlankChinAboveHideBar() {
        // Samsung Galaxy S20 5G (Android 13 / One UI 5.1, ~2.625 density):
        // System docks IME window ABOVE its own 48dp (~126px) nav/v bar -> visible=0, ignoringVis=126, reservedBelow=126.
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 33,
            isLandscape = false,
            density = 2.625f,
            visibleNavBottomPx = 0,
            ignoringVisNavBottomPx = 126,
            reservedBelowWindowPx = 126,
            isWindowMeasuredAtScreenBottom = false,
        )
        assertEquals((4f * 2.625f).toInt(), bottomPad)
        assertTrue("Expected compact <= 12px breathing margin, got $bottomPad", bottomPad <= 12)
    }

    @Test
    fun samsungS20Android14_beforeFirstLayout_doesNotInflateIgnoringVisNav() {
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 34,
            isLandscape = false,
            density = 3.0f,
            visibleNavBottomPx = 0,
            ignoringVisNavBottomPx = 144,
            reservedBelowWindowPx = 0,
            isWindowMeasuredAtScreenBottom = false,
        )
        assertEquals(12, bottomPad)
    }

    @Test
    fun pixelAndroid16EdgeToEdgePortrait_reservesFullVisibleNavInset() {
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 36,
            isLandscape = false,
            density = 2.625f,
            visibleNavBottomPx = 63,
            ignoringVisNavBottomPx = 63,
            reservedBelowWindowPx = 0,
            isWindowMeasuredAtScreenBottom = true,
        )
        // Must clear the full ~46dp system IME `v` + globe bar (120px) + 4dp margin (10px) = 130px
        val expectedFloor = (46f * 2.625f).toInt() + (4f * 2.625f).toInt()
        assertEquals(expectedFloor, bottomPad)
    }

    @Test
    fun android16EdgeToEdgeLandscapeAfterThemeToggle_appliesIgnoringVisFloor() {
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 36,
            isLandscape = true,
            density = 2.0f,
            visibleNavBottomPx = 0,
            ignoringVisNavBottomPx = 76,
            reservedBelowWindowPx = 0,
            isWindowMeasuredAtScreenBottom = true,
        )
        assertEquals(76 + 8, bottomPad)
    }

    @Test
    fun android16WindowDockedAboveSystemBar_subtractsAlreadyReservedSpace() {
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 36,
            isLandscape = false,
            density = 3.0f,
            visibleNavBottomPx = 0,
            ignoringVisNavBottomPx = 120,
            reservedBelowWindowPx = 120,
            isWindowMeasuredAtScreenBottom = false,
        )
        assertEquals(12, bottomPad)
    }

    @Test
    fun gestureNavHiddenHints_returnsCompactMarginOnly() {
        val bottomPad = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = 35,
            isLandscape = false,
            density = 2.75f,
            visibleNavBottomPx = 0,
            ignoringVisNavBottomPx = 0,
            reservedBelowWindowPx = 0,
            isWindowMeasuredAtScreenBottom = true,
        )
        assertEquals((4f * 2.75f).toInt(), bottomPad)
    }
}
