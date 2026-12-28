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
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import io.github.saidur1004.kothakey.AppStrings
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.core.design.AppThemeMode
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
class SavedScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyState_displaysBanglaZeroDigitsAndNoHardcodedScrollFooter() {
        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SavedScreen(
                        config = KeyboardConfig(),
                        copy = AppStrings.bn,
                        snippets = emptyList(),
                        learnedWords = emptyList(),
                        clipboardCount = 0,
                        recentEmojiCount = 0,
                        backupStatusMessage = null,
                        isExpandedLayout = false,
                        onUpdateConfig = {},
                        onSaveSnippet = { _, _, _, _ -> },
                        onToggleSnippetPin = {},
                        onDeleteSnippet = {},
                        onDeleteLearnedWord = {},
                        onExportBackup = {},
                        onImportBackup = {},
                        onClearData = {},
                        onOpenVoiceSettings = { true },
                    )
                }
            }
        }

        composeRule.onNodeWithText("কুইক মেসেজ (০)").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_quick_msg_empty").assertIsDisplayed()
        composeRule.onNodeWithText("মনে রাখা শব্দ (০)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_learned_empty").performScrollTo().assertIsDisplayed()
        // Zero hardcoded AI scroll captions anywhere in copy
        assertFalse(AppStrings.bn.savedHeaderSubtitle.contains("নিচে স্ক্রল"))
        assertFalse(AppStrings.bn.learnedWordsSubtitle.contains("নিচে স্ক্রল"))
    }

    @Test
    fun quickMessages_addEditPinAndConfirmDeleteFlowsWork() {
        var snippets by mutableStateOf(
            listOf(SnippetEntity(id = 1L, label = "Office", content = "Banani, Dhaka", isPinned = false)),
        )
        var deletedId: Long? = null

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SavedScreen(
                        config = KeyboardConfig(),
                        copy = AppStrings.bn,
                        snippets = snippets,
                        learnedWords = emptyList(),
                        clipboardCount = 0,
                        recentEmojiCount = 0,
                        backupStatusMessage = null,
                        isExpandedLayout = false,
                        onUpdateConfig = {},
                        onSaveSnippet = { id, label, content, isPinned ->
                            snippets = if (id == 0L) {
                                snippets + SnippetEntity(id = 2L, label = label, content = content, isPinned = isPinned)
                            } else {
                                snippets.map { if (it.id == id) it.copy(label = label, content = content) else it }
                            }
                        },
                        onToggleSnippetPin = { s ->
                            snippets = snippets.map { if (it.id == s.id) it.copy(isPinned = !it.isPinned) else it }
                        },
                        onDeleteSnippet = { id ->
                            deletedId = id
                            snippets = snippets.filterNot { it.id == id }
                        },
                        onDeleteLearnedWord = {},
                        onExportBackup = {},
                        onImportBackup = {},
                        onClearData = {},
                        onOpenVoiceSettings = { true },
                    )
                }
            }
        }

        // Pin existing snippet
        composeRule.onNodeWithTag("saved_snippet_pin_1").performScrollTo().performClick()
        assertTrue(snippets.first().isPinned)

        // Edit existing snippet via modal
        composeRule.onNodeWithTag("saved_snippet_edit_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("saved_snippet_editor_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextClearance()
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextInput("HQ")
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().performClick()
        assertEquals("HQ", snippets.first().label)

        // Add new snippet via modal
        composeRule.onNodeWithTag("saved_quick_msg_add_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("saved_snippet_label_input").performTextInput("Email")
        composeRule.onNodeWithTag("saved_snippet_content_input").performTextInput("me@example.com")
        composeRule.onNodeWithTag("saved_snippet_save_btn").performScrollTo().performClick()
        assertEquals(2, snippets.size)

        // Delete snippet routes through KothaKeyConfirmDialog
        composeRule.onNodeWithTag("saved_snippet_delete_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_confirm").performClick()
        assertEquals(1L, deletedId)
    }

    @Test
    fun learnedWords200Plus_usesConsistentLocaleDigitsPaginationAndConfirmDialogs() {
        val words = (1..205).map { idx ->
            UserWordEntity(
                word = "word$idx",
                languageCode = if (idx % 2 == 0) "bn" else "en",
                frequencyBoost = (210 - idx),
                lastUsedEpochMs = 1700000000000L + idx,
            )
        }
        var clearedTarget: SavedClearTarget? = null
        var deletedWord: String? = null
        var config by mutableStateOf(KeyboardConfig())
        var voiceSettingsOpened = 0
        var exportClicked = 0
        var importClicked = 0

        composeRule.setContent {
            KothaKeyFoundationTheme(appThemeMode = AppThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SavedScreen(
                        config = config,
                        copy = AppStrings.bn,
                        snippets = emptyList(),
                        learnedWords = words,
                        clipboardCount = 28,
                        recentEmojiCount = 1,
                        backupStatusMessage = null,
                        isExpandedLayout = false,
                        onUpdateConfig = { config = it(config) },
                        onSaveSnippet = { _, _, _, _ -> },
                        onToggleSnippetPin = {},
                        onDeleteSnippet = {},
                        onDeleteLearnedWord = { deletedWord = it },
                        onExportBackup = { exportClicked++ },
                        onImportBackup = { importClicked++ },
                        onClearData = { clearedTarget = it },
                        onOpenVoiceSettings = {
                            voiceSettingsOpened++
                            true
                        },
                    )
                }
            }
        }

        // Backup export triggers directly; Restore routes through KothaKeyConfirmDialog overwrite guard
        composeRule.onNodeWithTag("saved_backup_export_btn").performScrollTo().performClick()
        assertEquals(1, exportClicked)
        composeRule.onNodeWithTag("saved_backup_import_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_confirm").performClick()
        assertEquals(1, importClicked)

        // Voice & Privacy switches + Voice Pack Guide dialog
        composeRule.onNodeWithTag("saved_switch_voice_typing").performScrollTo().performClick()
        composeRule.onNodeWithTag("saved_switch_personal_learning").performScrollTo().performClick()
        assertFalse(config.voiceTypingEnabled)
        assertFalse(config.personalLearningEnabled)

        composeRule.onNodeWithTag("saved_voice_pack_guide_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_voice_pack_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_voice_dialog_open_settings").performClick()
        assertEquals(1, voiceSettingsOpened)

        // Consistent Bangla digits across 2x2 Clear Data grid (28 -> ২৮, 205 -> ২০৫, 1 -> ১)
        composeRule.onNodeWithText("২৮টি আইটেম").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("২০৫টি শব্দ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("১টি আইটেম").performScrollTo().assertIsDisplayed()

        // 205 learned words paginated cleanly (Show more expands without crash)
        composeRule.onNodeWithText("মনে রাখা শব্দ (২০৫)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_learned_show_more_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("saved_learned_show_less_btn").performScrollTo().assertIsDisplayed()

        // Single word delete routes through KothaKeyConfirmDialog
        composeRule.onNodeWithTag("saved_word_delete_word1").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_confirm").performClick()
        assertEquals("word1", deletedWord)

        // Clear All tile routes through KothaKeyConfirmDialog
        composeRule.onNodeWithTag("saved_clear_all_tile").performScrollTo().performClick()
        composeRule.onNodeWithTag("kothakey_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kothakey_dialog_confirm").performClick()
        assertEquals(SavedClearTarget.ALL, clearedTarget)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h1024dp")
    fun tabletExpandedAndFontScale150_rendersAllFiveCardsCleanly() {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.5f)) {
                KothaKeyFoundationTheme(appThemeMode = AppThemeMode.DARK) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SavedScreen(
                            config = KeyboardConfig(),
                            copy = AppStrings.en,
                            snippets = emptyList(),
                            learnedWords = emptyList(),
                            clipboardCount = 12,
                            recentEmojiCount = 4,
                            backupStatusMessage = "Exported 0 words & 0 snippets (Clipboard excluded).",
                            isExpandedLayout = true,
                            onUpdateConfig = {},
                            onSaveSnippet = { _, _, _, _ -> },
                            onToggleSnippetPin = {},
                            onDeleteSnippet = {},
                            onDeleteLearnedWord = {},
                            onExportBackup = {},
                            onImportBackup = {},
                            onClearData = {},
                            onOpenVoiceSettings = { true },
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("saved_card_quick_messages").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_card_backup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_card_voice_privacy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_card_clear_data").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_card_learned_words").performScrollTo().assertIsDisplayed()
    }
}
