package io.github.saidur1004.kothakey.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.saidur1004.kothakey.AppStrings
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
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
class TypingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allTenSwitches_meet52dpTargetAndToggleConfigCleanly() {
        var config by mutableStateOf(KeyboardConfig())

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TypingScreen(
                        config = config,
                        copy = AppStrings.bn,
                        isExpandedLayout = false,
                        onUpdateConfig = { config = it(config).normalized() },
                        onOpenVoiceSettings = {},
                    )
                }
            }
        }

        val switchTags = listOf(
            "typing_switch_per_app_lang",
            "typing_switch_number_row",
            "typing_switch_bangla_hints",
            "typing_switch_bn_digits",
            "typing_switch_double_space",
            "typing_switch_auto_caps",
            "typing_switch_haptic",
            "typing_switch_sound",
            "typing_switch_clipboard",
            "typing_switch_otp_skip",
        )
        switchTags.forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .performScrollTo()
                .assertHeightIsAtLeast(52.dp)
                .performClick()
        }

        assertFalse(config.perAppLanguageMemory)
        assertFalse(config.showNumberRow)
        assertFalse(config.showBanglaKeyHints)
        assertTrue(config.bengaliDigitsByDefault)
        assertFalse(config.doubleSpacePunctuation)
        assertFalse(config.autoCapitalize)
        assertFalse(config.hapticEnabled)
        assertTrue(config.soundEnabled)
        assertFalse(config.clipboardHistoryEnabled)
        assertFalse(config.clipboardOtpHeuristicSkip)
    }

    @Test
    fun chipGroupsVoicePackHelperAndTrueHeightBoundsWorkCleanly() {
        var config by mutableStateOf(KeyboardConfig(customCornerRadiusDp = 14f, heightScale = 1.0f))
        var voiceSettingsOpened = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TypingScreen(
                        config = config,
                        copy = AppStrings.bn,
                        isExpandedLayout = false,
                        onUpdateConfig = { config = it(config).normalized() },
                        onOpenVoiceSettings = { voiceSettingsOpened++ },
                    )
                }
            }
        }

        // Clipboard Auto-Expire (3 Days = 72h)
        composeRule.onNodeWithTag("typing_expire_72").performScrollTo().performClick()
        assertEquals(72, config.clipboardAutoExpireHours)

        // Voice Language + System Voice Pack helper link
        composeRule.onNodeWithTag("typing_voice_en_US").performScrollTo().performClick()
        assertEquals("en-US", config.defaultVoiceLocale)
        composeRule.onNodeWithTag("typing_voice_pack_settings_link").performScrollTo().performClick()
        assertEquals(1, voiceSettingsOpened)

        // Key Shape Style resets customCornerRadiusDp = -1f
        composeRule.onNodeWithTag("typing_shape_PILL").performScrollTo().performClick()
        assertEquals(KeyShapeStyle.PILL, config.keyShapeStyle)
        assertEquals(-1f, config.customCornerRadiusDp, 0.001f)

        // Locale-aware Bangla digits for 85% / 100% / 150%
        composeRule.onNodeWithText("৮৫%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("১৫০%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("typing_height_value").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun singleLanguageNoSlashes_narrow360dpAndFontScale150_renderChipsWithoutClipping() {
        listOf(AppStrings.en, AppStrings.bn).forEach { copy ->
            assertFalse(copy.typingHeaderTitle.contains("/"))
            assertFalse(copy.typingSectionInput.contains("/"))
            assertFalse(copy.typingSectionFeedback.contains("/"))
            assertFalse(copy.typingSectionClipboard.contains("/"))
            assertFalse(copy.typingSectionVoiceLayout.contains("/"))
        }

        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.5f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                    Box(Modifier.requiredWidth(360.dp)) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            TypingScreen(
                                config = KeyboardConfig(),
                                copy = AppStrings.bn,
                                isExpandedLayout = false,
                                onUpdateConfig = {},
                                onOpenVoiceSettings = {},
                            )
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("গোলাকার").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("পিল").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ক্লাসিক").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("বর্ডারহীন").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("বাংলা (BD)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("বাংলা (IN)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("English").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h1024dp")
    fun tabletExpandedLayout_rendersAllFourGroupedCardsCleanly() {
        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TypingScreen(
                        config = KeyboardConfig(),
                        copy = AppStrings.en,
                        isExpandedLayout = true,
                        onUpdateConfig = {},
                        onOpenVoiceSettings = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("typing_card_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("typing_card_feedback").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("typing_card_clipboard").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("typing_card_voice_layout").performScrollTo().assertIsDisplayed()
    }
}
