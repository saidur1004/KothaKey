package io.github.saidur1004.kothakey.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import io.github.saidur1004.kothakey.AppStrings
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.ui.theme.KothaKeyFoundationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KothaKeyDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun confirmDialog_confirmCancelAndLocalizedTrashBadgeWork() {
        var visible by mutableStateOf(true)
        var confirmed = 0
        var dismissed = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                if (visible) {
                    KothaKeyConfirmDialog(
                        title = AppStrings.bn.dialogClearMemoryTitle,
                        body = AppStrings.bn.dialogClearMemoryBody.replace("%s", "২০০"),
                        confirmLabel = AppStrings.bn.btnDelete,
                        cancelLabel = AppStrings.bn.btnCancel,
                        onConfirm = {
                            confirmed++
                            visible = false
                        },
                        onDismiss = {
                            dismissed++
                            visible = false
                        },
                        isDestructive = true,
                        iconKind = KothaKeyDialogIcon.TRASH,
                    )
                }
            }
        }

        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_icon_badge").assertIsDisplayed()
        composeRule.onNodeWithText("সব মনে রাখা শব্দ মুছবেন?").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_cancel").performClick()
        assertEquals(1, dismissed)
        assertEquals(0, confirmed)
        assertFalse(visible)

        // Re-open and test Confirm
        visible = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kothakey_dialog_confirm").performClick()
        assertEquals(1, confirmed)
        assertFalse(visible)
    }

    @Test
    fun quickSnippetDialog_validatesEmptyOverLengthAndPinSubmission() {
        var savedTriple: Triple<String, String, Boolean>? = null

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                KothaKeyQuickSnippetDialog(
                    copy = AppStrings.bn,
                    editing = null,
                    onSave = { l, c, p -> savedTriple = Triple(l, c, p) },
                    onDismiss = {},
                )
            }
        }

        // 1. Submitting empty fields blocks save and shows localized validation errors
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().performClick()
        assertNull(savedTriple)
        composeRule.onNodeWithText(AppStrings.bn.quickMsgErrorLabelRequired).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.bn.quickMsgErrorContentRequired).assertIsDisplayed()

        // 2. Exceeding max length (>40 chars title) shows localized Bangla max-length warning and blocks save
        val tooLongTitle = "a".repeat(MAX_SNIPPET_LABEL_CHARS + 5)
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextInput(tooLongTitle)
        composeRule.onNodeWithTag("saved_snippet_content_input").performTextInput("Hello Bangla")
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().performClick()
        assertNull(savedTriple)
        composeRule.onNodeWithText("শিরোনাম সর্বোচ্চ ৪০ অক্ষরের হতে হবে").assertIsDisplayed()

        // 3. Valid trimmed title + content + Pin toggle succeeds
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextClearance()
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextInput("  Office  ")
        composeRule.onNodeWithTag("saved_snippet_pin_checkbox_row").performScrollTo().performClick()
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().performClick()
        assertEquals(Triple("Office", "Hello Bangla", true), savedTriple)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h360dp")
    fun quickSnippetDialog_compactKeyboardOpenViewportAndFontScale130_keepsButtonsReachable() {
        var dismissed = false

        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.3f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                    KothaKeyQuickSnippetDialog(
                        copy = AppStrings.bn,
                        editing = null,
                        onSave = { _, _, _ -> },
                        onDismiss = { dismissed = true },
                    )
                }
            }
        }

        // Even inside a 360x360dp viewport (simulating open soft keyboard + fontScale 1.3),
        // Save and Cancel buttons scroll cleanly into view and remain interactive.
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_snippet_cancel_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun voicePackHelpDialog_showsCrashFreeFallbackWhenSettingsUnavailable() {
        var shouldSucceed by mutableStateOf(false)
        var dismissed = false

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                KothaKeyVoicePackHelpDialog(
                    copy = AppStrings.bn,
                    onOpenVoiceSettings = { shouldSucceed },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("kothakey_voice_pack_dialog").assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.bn.voicePackStep1Title).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.bn.voicePackStep2Title).assertIsDisplayed()

        // When Settings intent returns false, dialog stays open and shows inline fallback guidance
        composeRule.onNodeWithTag("kothakey_voice_dialog_open_settings").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_voice_fallback_banner").performScrollTo().assertIsDisplayed()
        assertFalse(dismissed)

        // When Settings intent succeeds, dialog dismisses cleanly
        shouldSucceed = true
        composeRule.onNodeWithTag("kothakey_voice_dialog_open_settings").performScrollTo().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun aboutPrivacyDialog_displaysVersionAndAllPrivacyGuarantees() {
        var closed = false

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                KothaKeyAboutPrivacyDialog(
                    copy = AppStrings.en,
                    versionName = "0.4.1-alpha04",
                    onDismiss = { closed = true },
                )
            }
        }

        composeRule.onNodeWithTag("kothakey_about_privacy_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Version 0.4.1-alpha04").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.en.aboutPrivacyPoint1Title).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.en.aboutPrivacyPoint4Title).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_about_dialog_close").performScrollTo().performClick()
        assertTrue(closed)
    }
}
