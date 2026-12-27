package io.github.saidur1004.kothakey.core.design

import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastHelperTest {

    @Test
    fun allSixPresets_meetWcagAAForSuggestionAndToggleChips() {
        KothaKeyThemes.all.forEach { palette ->
            assertPaletteChipContrast(palette, palette.id.name)
        }
    }

    @Test
    fun allStudioBackgroundAndAccentSwatches_meetWcagAAForBanglaToggleChip() {
        for ((bgName, bgArgb) in KothaKeyThemes.studioBackgroundSwatches) {
            for ((accentName, accentArgb) in KothaKeyThemes.studioAccentSwatches) {
                val customized = KothaKeyThemes.Dark.applyStudioOverrides(
                    customBgArgb = bgArgb,
                    customAccentArgb = accentArgb,
                    keyOpacity = 1.0f,
                )
                assertPaletteChipContrast(customized, "Dark[$bgName/$accentName]")
            }
        }
    }

    @Test
    fun darkAccentOnDarkChip_isAutoLiftedToReadableContrast() {
        // Reproduces unreadable dark teal/blue "বাং করি" text on dark Soft Slate chip
        val darkChipBg = 0xFF1F2D3D
        val lowContrastDarkTeal = 0xFF0F766E
        val resolved = ThemeContrastHelper.ensureReadableTextColor(lowContrastDarkTeal, darkChipBg)
        val ratio = ThemeContrastHelper.contrastRatio(resolved, darkChipBg)
        assertTrue("Expected contrast >= 4.5:1, got $ratio", ratio >= ThemeContrastHelper.WCAG_AA_NORMAL)
    }

    private fun assertPaletteChipContrast(palette: KothaKeyColorPalette, label: String) {
        val primaryChipBg = ThemeContrastHelper.blendOverOpaque(
            (palette.accent and 0x00FFFFFFL) or 0x2B000000L,
            palette.surfaceElevated,
        )
        val secondaryChipBg = ThemeContrastHelper.blendOverOpaque(
            palette.keyBackground,
            palette.surfaceElevated,
        )

        val accentChipText = ThemeContrastHelper.ensureReadableTextColor(palette.accent, primaryChipBg)
        val normalChipText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, secondaryChipBg)
        val banglaKeyText = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.specialKeyBackground)

        val accentRatio = ThemeContrastHelper.contrastRatio(accentChipText, primaryChipBg)
        val normalRatio = ThemeContrastHelper.contrastRatio(normalChipText, secondaryChipBg)
        val banglaKeyRatio = ThemeContrastHelper.contrastRatio(banglaKeyText, palette.specialKeyBackground)

        assertTrue("$label accent toggle chip contrast $accentRatio < 4.5", accentRatio >= 4.5)
        assertTrue("$label normal suggestion chip contrast $normalRatio < 4.5", normalRatio >= 4.5)
        assertTrue("$label বাং key contrast $banglaKeyRatio < 4.5", banglaKeyRatio >= 4.5)
    }
}
