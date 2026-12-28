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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.saidur1004.kothakey.AppStrings
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.ui.components.KothaKeySegmentedTabBar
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
class TryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupCard_notEnabled_smartCtaGuardRoutesToSettingsInsteadOfEmptyPicker() {
        var settingsOpened = 0
        var pickerOpened = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                TryScreen(
                    copy = AppStrings.bn,
                    isImeEnabled = false,
                    isImeSelected = false,
                    selectedThemeId = KothaKeyThemeId.LIGHT,
                    tryText = "",
                    tryStatusMessage = null,
                    isExpandedLayout = false,
                    onTryTextChange = {},
                    onClearTryText = {},
                    onTryActionFeedback = {},
                    onLaunchInAppVoice = {},
                    onOpenInputSettings = { settingsOpened++ },
                    onShowInputMethodPicker = { pickerOpened++ },
                    onSelectKeyboardTheme = {},
                    onSeeAllThemes = {},
                )
            }
        }

        composeRule.onNodeWithTag("try_setup_stepper_card").assertIsDisplayed()
        composeRule.onNodeWithText("বাকি আছে").assertIsDisplayed()
        composeRule.onNodeWithTag("try_select_kothakey_btn").performClick()

        assertEquals(1, settingsOpened)
        assertEquals(0, pickerOpened)
        composeRule.onNodeWithTag("try_setup_guard_notice").assertIsDisplayed()
    }

    @Test
    fun setupCard_enabledNotSelected_selectOpensPickerDirectly() {
        var settingsOpened = 0
        var pickerOpened = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                TryScreen(
                    copy = AppStrings.en,
                    isImeEnabled = true,
                    isImeSelected = false,
                    selectedThemeId = KothaKeyThemeId.DARK,
                    tryText = "",
                    tryStatusMessage = null,
                    isExpandedLayout = false,
                    onTryTextChange = {},
                    onClearTryText = {},
                    onTryActionFeedback = {},
                    onLaunchInAppVoice = {},
                    onOpenInputSettings = { settingsOpened++ },
                    onShowInputMethodPicker = { pickerOpened++ },
                    onSelectKeyboardTheme = {},
                    onSeeAllThemes = {},
                )
            }
        }

        composeRule.onNodeWithText("Done").assertIsDisplayed()
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        composeRule.onNodeWithTag("try_select_kothakey_btn").performClick()
        assertEquals(0, settingsOpened)
        assertEquals(1, pickerOpened)
    }

    @Test
    fun setupCard_enabledAndSelected_collapsesToSingleLineActiveBanner() {
        var pickerOpened = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                TryScreen(
                    copy = AppStrings.bn,
                    isImeEnabled = true,
                    isImeSelected = true,
                    selectedThemeId = KothaKeyThemeId.LIGHT,
                    tryText = "",
                    tryStatusMessage = null,
                    isExpandedLayout = false,
                    onTryTextChange = {},
                    onClearTryText = {},
                    onTryActionFeedback = {},
                    onLaunchInAppVoice = {},
                    onOpenInputSettings = {},
                    onShowInputMethodPicker = { pickerOpened++ },
                    onSelectKeyboardTheme = {},
                    onSeeAllThemes = {},
                )
            }
        }

        composeRule.onNodeWithTag("try_setup_collapsed_banner").assertIsDisplayed()
        composeRule.onNodeWithText("KothaKey চালু আছে").assertIsDisplayed()
        composeRule.onNodeWithTag("try_banner_switch_btn").performClick()
        assertEquals(1, pickerOpened)
    }

    @Test
    fun tryTypingCard_quickTryModesMicClearAndThemesCarouselWork() {
        var text by mutableStateOf("")
        var status by mutableStateOf<String?>(null)
        var micClicks = 0
        var seeAllClicks = 0
        var chosenTheme: KothaKeyThemeId? = null

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TryScreen(
                        copy = AppStrings.bn,
                        isImeEnabled = true,
                        isImeSelected = true,
                        selectedThemeId = KothaKeyThemeId.LIGHT,
                        tryText = text,
                        tryStatusMessage = status,
                        isExpandedLayout = false,
                        onTryTextChange = { text = it },
                        onClearTryText = {
                            text = ""
                            status = null
                        },
                        onTryActionFeedback = { status = it },
                        onLaunchInAppVoice = {
                            micClicks++
                            status = AppStrings.bn.tryVoiceUnavailable
                        },
                        onOpenInputSettings = {},
                        onShowInputMethodPicker = {},
                        onSelectKeyboardTheme = { chosenTheme = it },
                        onSeeAllThemes = { seeAllClicks++ },
                    )
                }
            }
        }

        // Quick try chip populates text & status hint
        composeRule.onNodeWithTag("try_quick_amra").performScrollTo().performClick()
        assertEquals("আমরা", text)
        assertTrue(status?.contains("amra → আমরা") == true)

        // In-app Mic triggers isolated callback without crashing
        composeRule.onNodeWithTag("try_mic_btn").performScrollTo().performClick()
        assertEquals(1, micClicks)
        composeRule.onNodeWithText(AppStrings.bn.tryVoiceUnavailable).performScrollTo().assertIsDisplayed()

        // Clear X clears text cleanly
        composeRule.onNodeWithTag("try_clear_btn").performScrollTo().performClick()
        assertEquals("", text)

        // Password mode chip displays auto-incognito hint and hides mic
        composeRule.onNodeWithTag("try_mode_password").performScrollTo().performClick()
        composeRule.onNodeWithText(AppStrings.bn.tryPasswordHint).performScrollTo().assertIsDisplayed()

        // Search & Message mode chips switch cleanly
        composeRule.onNodeWithTag("try_mode_search").performScrollTo().performClick()
        composeRule.onNodeWithTag("try_mode_message").performScrollTo().performClick()

        // Keyboard theme carousel "See all" & theme card click
        composeRule.onNodeWithTag("try_theme_carousel_card").performScrollTo()
        composeRule.onNodeWithTag("try_see_all_themes_btn").performClick()
        assertEquals(1, seeAllClicks)
        composeRule.onNodeWithTag("try_theme_card_DARK").performClick()
        assertEquals(KothaKeyThemeId.DARK, chosenTheme)
    }

    @Test
    fun banglaTabBar_at360dpAndFontScale150_displaysSavedTabWithoutClipping() {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.5f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                    Box(Modifier.requiredWidth(360.dp)) {
                        KothaKeySegmentedTabBar(
                            tabs = listOf(AppStrings.bn.tabTry, AppStrings.bn.tabThemes, AppStrings.bn.tabTyping, AppStrings.bn.tabSaved),
                            selectedIndex = 0,
                            onSelectTab = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("টাইপ").assertIsDisplayed()
        composeRule.onNodeWithText("থিম").assertIsDisplayed()
        composeRule.onNodeWithText("সেটিংস").assertIsDisplayed()
        composeRule.onNodeWithText("সেভ করা").assertIsDisplayed()
        assertFalse(AppStrings.bn.tabSaved.contains("/"))
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h1024dp")
    fun tryScreen_expandedTabletLayoutRendersAllThreeCardsCleanly() {
        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TryScreen(
                        copy = AppStrings.en,
                        isImeEnabled = false,
                        isImeSelected = false,
                        selectedThemeId = KothaKeyThemeId.OLED_TRUE_BLACK,
                        tryText = "",
                        tryStatusMessage = null,
                        isExpandedLayout = true,
                        onTryTextChange = {},
                        onClearTryText = {},
                        onTryActionFeedback = {},
                        onLaunchInAppVoice = {},
                        onOpenInputSettings = {},
                        onShowInputMethodPicker = {},
                        onSelectKeyboardTheme = {},
                        onSeeAllThemes = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("try_setup_stepper_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("try_typing_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("try_theme_carousel_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tryScreen_fontScale130And150_rendersAndSwitchesModesWithoutCrash() {
        var scale by mutableStateOf(1.0f)

        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = scale)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        TryScreen(
                            copy = AppStrings.bn,
                            isImeEnabled = true,
                            isImeSelected = true,
                            selectedThemeId = KothaKeyThemeId.DARK,
                            tryText = "আমরা",
                            tryStatusMessage = null,
                            isExpandedLayout = false,
                            onTryTextChange = {},
                            onClearTryText = {},
                            onTryActionFeedback = {},
                            onLaunchInAppVoice = {},
                            onOpenInputSettings = {},
                            onShowInputMethodPicker = {},
                            onSelectKeyboardTheme = {},
                            onSeeAllThemes = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("try_mode_password").performScrollTo().performClick()
        scale = 1.3f
        composeRule.waitForIdle()
        scale = 1.5f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("try_typing_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tryScreen_stateRestorationAfterPasswordMode_doesNotThrowScrollerMismatch() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TryScreen(
                        copy = AppStrings.bn,
                        isImeEnabled = true,
                        isImeSelected = true,
                        selectedThemeId = KothaKeyThemeId.DARK,
                        tryText = "আমরা",
                        tryStatusMessage = null,
                        isExpandedLayout = false,
                        onTryTextChange = {},
                        onClearTryText = {},
                        onTryActionFeedback = {},
                        onLaunchInAppVoice = {},
                        onOpenInputSettings = {},
                        onShowInputMethodPicker = {},
                        onSelectKeyboardTheme = {},
                        onSeeAllThemes = {},
                    )
                }
            }
        }

        // Switch from MESSAGE (vertical) -> PASSWORD (horizontal) -> simulate Activity recreation
        composeRule.onNodeWithTag("try_mode_password").performScrollTo().performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag("try_typing_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("try_mode_message").performScrollTo().performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag("try_typing_input").performScrollTo().assertIsDisplayed()
    }
}
