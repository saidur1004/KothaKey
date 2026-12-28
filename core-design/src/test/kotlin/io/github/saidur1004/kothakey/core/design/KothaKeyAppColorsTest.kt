package io.github.saidur1004.kothakey.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KothaKeyAppColorsTest {

    @Test
    fun lightAndDarkTokens_neverUseHarshPureWhiteOrPureBlack() {
        val allTokens = listOf(KothaKeyAppColors.Light, KothaKeyAppColors.Dark).flatMap { t ->
            listOf(
                t.background,
                t.surfaceCard,
                t.surfaceMuted,
                t.borderHairline,
                t.primary,
                t.onPrimary,
                t.primaryContainer,
                t.onPrimaryContainer,
                t.textPrimary,
                t.textSecondary,
                t.statusSuccess,
                t.statusSuccessBg,
                t.statusWarning,
                t.statusWarningBg,
                t.danger,
                t.dangerBg,
            )
        }
        allTokens.forEach { color ->
            assertNotEquals("Harsh #FFFFFF disallowed", 0xFFFFFFFFL, color)
            assertNotEquals("Harsh #000000 disallowed", 0xFF000000L, color)
        }
    }

    @Test
    fun lightAndDarkTokens_meetWcagAaContrastOnAllInteractiveAndTextPairs() {
        listOf(KothaKeyAppColors.Light, KothaKeyAppColors.Dark).forEach { t ->
            val mode = if (t.isDark) "Dark" else "Light"
            assertWcagAa("$mode textPrimary on background", t.textPrimary, t.background)
            assertWcagAa("$mode textPrimary on surfaceCard", t.textPrimary, t.surfaceCard)
            assertWcagAa("$mode textSecondary on background", t.textSecondary, t.background)
            assertWcagAa("$mode textSecondary on surfaceCard", t.textSecondary, t.surfaceCard)
            assertWcagAa("$mode onPrimary on primary", t.onPrimary, t.primary)
            assertWcagAa("$mode onPrimaryContainer on primaryContainer", t.onPrimaryContainer, t.primaryContainer)
            assertWcagAa("$mode statusSuccess on statusSuccessBg", t.statusSuccess, t.statusSuccessBg)
            assertWcagAa("$mode statusWarning on statusWarningBg", t.statusWarning, t.statusWarningBg)
            assertWcagAa("$mode danger on dangerBg", t.danger, t.dangerBg)
            assertWcagAa("$mode danger on surfaceCard", t.danger, t.surfaceCard)
        }
    }

    @Test
    fun appThemeMode_storageRoundTripAndCycle() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorage(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorage("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorage("DARK"))

        assertEquals(AppThemeMode.LIGHT, AppThemeMode.SYSTEM.next())
        assertEquals(AppThemeMode.DARK, AppThemeMode.LIGHT.next())
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.DARK.next())

        assertFalse(KothaKeyAppColors.forDarkMode(false).isDark)
        assertTrue(KothaKeyAppColors.forDarkMode(true).isDark)
    }

    private fun assertWcagAa(label: String, fg: Long, bg: Long) {
        val ratio = ThemeContrastHelper.contrastRatio(fg, bg)
        assertTrue("$label contrast $ratio must be >= 4.5:1", ratio >= 4.5)
    }
}
