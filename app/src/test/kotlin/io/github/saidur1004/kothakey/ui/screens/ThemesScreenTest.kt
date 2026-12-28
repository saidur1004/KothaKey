package io.github.saidur1004.kothakey.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import io.github.saidur1004.kothakey.AppStrings
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.ui.theme.KothaKeyFoundationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appAppearanceCard_switchesSystemLightDarkIndependentlyOfKeyboardTheme() {
        var config by mutableStateOf(
            KeyboardConfig(
                themeId = KothaKeyThemeId.OLED_TRUE_BLACK,
                appThemeMode = AppThemeMode.SYSTEM,
            ),
        )

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = config.appThemeMode) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ThemesScreen(
                        config = config,
                        copy = AppStrings.bn,
                        keyboardPalette = KothaKeyThemes.byId(config.themeId),
                        isExpandedLayout = false,
                        onSelectAppThemeMode = { config = config.copy(appThemeMode = it) },
                        onSelectKeyboardTheme = { config = config.copy(themeId = it) },
                        onUpdateConfig = { config = it(config).normalized() },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("themes_app_appearance_card").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_app_mode_LIGHT").performClick()
        assertEquals(AppThemeMode.LIGHT, config.appThemeMode)
        assertEquals(KothaKeyThemeId.OLED_TRUE_BLACK, config.themeId)

        composeRule.onNodeWithTag("themes_app_mode_DARK").performClick()
        assertEquals(AppThemeMode.DARK, config.appThemeMode)
        assertEquals(KothaKeyThemeId.OLED_TRUE_BLACK, config.themeId)

        composeRule.onNodeWithTag("themes_app_mode_SYSTEM").performClick()
        assertEquals(AppThemeMode.SYSTEM, config.appThemeMode)
    }

    @Test
    fun keyBordersSwitch_turningOnFromBorderless_restoresRoundedShape() {
        var config by mutableStateOf(
            KeyboardConfig(
                themeId = KothaKeyThemeId.DARK,
                keyShapeStyle = KeyShapeStyle.BORDERLESS,
                showKeyBorders = false,
            ),
        )

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ThemesScreen(
                        config = config,
                        copy = AppStrings.en,
                        keyboardPalette = KothaKeyThemes.byId(config.themeId),
                        isExpandedLayout = false,
                        onSelectAppThemeMode = {},
                        onSelectKeyboardTheme = {},
                        onUpdateConfig = { config = it(config).normalized() },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("themes_key_borders_switch").performScrollTo().performClick()
        assertTrue(config.showKeyBorders)
        assertEquals(KeyShapeStyle.ROUNDED, config.keyShapeStyle)

        // Turning OFF again sets showKeyBorders = false cleanly
        composeRule.onNodeWithTag("themes_key_borders_switch").performScrollTo().performClick()
        assertFalse(config.showKeyBorders)
    }

    @Test
    fun studioSwatchesAndReset_applyAndRestoreDefaultsCleanly() {
        var config by mutableStateOf(
            KeyboardConfig(
                themeId = KothaKeyThemeId.LIGHT,
                keyShapeStyle = KeyShapeStyle.BORDERLESS,
                showKeyBorders = false,
                keyOpacity = 0.75f,
                keyGapDp = 7.0f,
                customCornerRadiusDp = 16f,
                banglaFontScaleBalance = 1.2f,
            ),
        )

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ThemesScreen(
                        config = config,
                        copy = AppStrings.bn,
                        keyboardPalette = KothaKeyThemes.byId(config.themeId).applyStudioOverrides(
                            config.customBgColorArgb,
                            config.customAccentColorArgb,
                            config.keyOpacity,
                        ),
                        isExpandedLayout = false,
                        onSelectAppThemeMode = {},
                        onSelectKeyboardTheme = { config = config.copy(themeId = it) },
                        onUpdateConfig = { config = it(config).normalized() },
                    )
                }
            }
        }

        // Select preset & swatches
        composeRule.onNodeWithTag("themes_presets_card").performScrollTo()
        composeRule.onNodeWithTag("themes_preset_DARK").performClick()
        assertEquals(KothaKeyThemeId.DARK, config.themeId)

        composeRule.onNodeWithTag("themes_customization_card").performScrollTo()
        composeRule.onNodeWithTag("themes_bg_swatch_Obsidian").performClick()
        assertEquals(0xFF0B0E14L, config.customBgColorArgb)

        composeRule.onNodeWithTag("themes_accent_swatch_Emerald").performClick()
        assertEquals(0xFF10B981L, config.customAccentColorArgb)

        // Reset Studio restores all overrides cleanly
        composeRule.onNodeWithTag("themes_studio_reset_btn").performScrollTo().performClick()
        assertEquals(0L, config.customBgColorArgb)
        assertEquals(0L, config.customAccentColorArgb)
        assertTrue(config.showKeyBorders)
        assertEquals(KeyShapeStyle.ROUNDED, config.keyShapeStyle)
        assertEquals(1.0f, config.keyOpacity, 0.001f)
        assertEquals(5.0f, config.keyGapDp, 0.001f)
        assertEquals(-1f, config.customCornerRadiusDp, 0.001f)
        assertEquals(1.0f, config.banglaFontScaleBalance, 0.001f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h1024dp")
    fun themesScreen_singleLanguageNoSlashes_tabletAndFontScale150RenderCleanly() {
        // Verify zero slashed bilingual headers in either EN or BN
        listOf(AppStrings.en, AppStrings.bn).forEach { copy ->
            assertFalse(copy.appAppearanceTitle.contains("/"))
            assertFalse(copy.studioHeaderTitle.contains("/"))
            assertFalse(copy.studioPresetsTitle.contains("/"))
            assertFalse(copy.studioLivePreviewTitle.contains("/"))
            assertFalse(copy.studioCustomizationTitle.contains("/"))
            assertFalse(copy.studioKeyBordersTitle.contains("/"))
            assertFalse(copy.studioFontBalanceLabel.contains("/"))
        }

        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.5f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        ThemesScreen(
                            config = KeyboardConfig(),
                            copy = AppStrings.bn,
                            keyboardPalette = KothaKeyThemes.Dark,
                            isExpandedLayout = true,
                            onSelectAppThemeMode = {},
                            onSelectKeyboardTheme = {},
                            onUpdateConfig = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("অ্যাপের লুক").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("themes_live_preview_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("themes_slider_opacity").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("themes_slider_spacing").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("themes_slider_radius").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("themes_slider_font_balance").performScrollTo().assertIsDisplayed()
    }
}
