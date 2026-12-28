package io.github.saidur1004.kothakey.core.data

import android.content.Context
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase5FeaturesTest {

    @Test
    fun themeStudioConfig_clampsBoundsAndGuaranteesContrast() {
        val raw = KeyboardConfig(
            themeId = KothaKeyThemeId.MATERIAL_YOU,
            keyOpacity = 0.1f,
            keyGapDp = 99f,
            customCornerRadiusDp = 50f,
            banglaFontScaleBalance = 3.0f,
            appUiLanguage = "fr",
        ).normalized()

        assertEquals(0.65f, raw.keyOpacity, 0.001f)
        assertEquals(8.0f, raw.keyGapDp, 0.001f)
        assertEquals(22f, raw.customCornerRadiusDp, 0.001f)
        assertEquals(1.25f, raw.banglaFontScaleBalance, 0.001f)
        assertEquals("en", raw.appUiLanguage)

        val customDark = KothaKeyThemes.Dark.applyStudioOverrides(
            customBgArgb = 0xFF0B0E14,
            customAccentArgb = 0xFFF59E0B,
            keyOpacity = 0.85f,
        )
        assertTrue(customDark.resolvedIsDark)
        // Bright amber accent -> dark onAccent text for WCAG contrast
        assertEquals(0xFF06201EL, customDark.onAccent)
    }

    @Test
    fun perAppLanguageRepository_remembersPerPackage_blocksSensitive_andHonorsDirectBoot() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val um = context.getSystemService(UserManager::class.java)
        shadowOf(um).setUserUnlocked(true)

        val repo = PerAppLanguageRepository(context)
        repo.clearAll()

        repo.rememberLanguage("com.whatsapp", PerAppLanguageRepository.LANG_BN, isSensitiveField = false)
        repo.rememberLanguage("com.android.chrome", PerAppLanguageRepository.LANG_EN, isSensitiveField = false)
        // Must NOT record inside Password/Sensitive field
        repo.rememberLanguage("com.bank.app", PerAppLanguageRepository.LANG_BN, isSensitiveField = true)

        val map = repo.observeMap().first()
        assertEquals(PerAppLanguageRepository.LANG_BN, map["com.whatsapp"])
        assertEquals(PerAppLanguageRepository.LANG_EN, map["com.android.chrome"])
        assertNull(map["com.bank.app"])

        // Direct Boot locked returns empty safely
        shadowOf(um).setUserUnlocked(false)
        assertTrue(repo.observeMap().first().isEmpty())
        shadowOf(um).setUserUnlocked(true)
        repo.clearAll()
    }

    @Test
    fun localJsonBackupManager_roundTrips_excludesClipboard_andRejectsInvalidFiles() {
        val cfg = KeyboardConfig(
            themeId = KothaKeyThemeId.HERITAGE_MINIMAL,
            keyOpacity = 0.9f,
            keyGapDp = 6.0f,
            banglaFontScaleBalance = 1.1f,
            perAppLanguageMemory = true,
            appUiLanguage = "bn",
            appThemeMode = AppThemeMode.LIGHT,
        )
        val words = listOf(UserWordEntity("কথাকী", "bn", 5, 1700000000000L))
        val snippets = listOf(SnippetEntity(label = "Home", content = "Dhaka, Bangladesh", isPinned = true))

        val json = LocalJsonBackupManager.exportToJson(cfg, words, snippets, nowEpochMs = 1700000005000L)
        assertTrue(json.contains("\"clipboardExcludedByDesign\": true"))
        assertFalse(json.contains("clipboard_clips"))

        val imported = LocalJsonBackupManager.importFromJson(json)
        assertTrue(imported is BackupImportResult.Success)
        val payload = (imported as BackupImportResult.Success).payload
        assertEquals(KothaKeyThemeId.HERITAGE_MINIMAL, payload.config.themeId)
        assertEquals(1.1f, payload.config.banglaFontScaleBalance, 0.001f)
        assertEquals("bn", payload.config.appUiLanguage)
        assertEquals(AppThemeMode.LIGHT, payload.config.appThemeMode)
        assertEquals(1, payload.personalWords.size)
        assertEquals("কথাকী", payload.personalWords[0].word)
        assertEquals(1, payload.snippets.size)
        assertTrue(payload.snippets[0].isPinned)

        // Guard checks: empty, malformed, wrong app, unsupported version, >2MB
        assertTrue(LocalJsonBackupManager.importFromJson("") is BackupImportResult.Failure)
        assertTrue(LocalJsonBackupManager.importFromJson("{not-valid-json") is BackupImportResult.Failure)
        assertTrue(LocalJsonBackupManager.importFromJson("{\"app\":\"Other\",\"formatVersion\":1}") is BackupImportResult.Failure)
        assertTrue(LocalJsonBackupManager.importFromJson("{\"app\":\"KothaKey\",\"formatVersion\":99}") is BackupImportResult.Failure)
        val huge = "x".repeat(LocalJsonBackupManager.MAX_IMPORT_BYTES + 16)
        assertTrue(LocalJsonBackupManager.importFromJson(huge) is BackupImportResult.Failure)

        // Legacy v1 JSON without appThemeMode safely defaults to SYSTEM
        val legacyJson = """{"app":"KothaKey","formatVersion":1,"config":{"themeId":"DARK","appUiLanguage":"bn"}}"""
        val legacyParsed = LocalJsonBackupManager.importFromJson(legacyJson)
        assertTrue(legacyParsed is BackupImportResult.Success)
        val legacyCfg = (legacyParsed as BackupImportResult.Success).payload.config
        assertEquals(AppThemeMode.SYSTEM, legacyCfg.appThemeMode)
        assertTrue(legacyCfg.voiceTypingEnabled)
        assertTrue(legacyCfg.personalLearningEnabled)

        // Corrupted/unknown appThemeMode, unknown themeId, extra unknown fields, & missing fields -> crash-free safe fallback
        val corruptedEnumJson = """{
            "app":"KothaKey",
            "formatVersion":1,
            "unknownTopLevelField": 12345,
            "config":{
                "themeId":"CORRUPTED_THEME_999",
                "keyShapeStyle":"INVALID_SHAPE",
                "appThemeMode":"NEON_HYPER_DARK",
                "voiceTypingEnabled":false,
                "personalLearningEnabled":false,
                "extraFutureKey":"ignored"
            }
        }"""
        val corruptedParsed = LocalJsonBackupManager.importFromJson(corruptedEnumJson)
        assertTrue(corruptedParsed is BackupImportResult.Success)
        val safeCfg = (corruptedParsed as BackupImportResult.Success).payload.config
        assertEquals(AppThemeMode.SYSTEM, safeCfg.appThemeMode)
        assertEquals(KothaKeyThemeId.DARK, safeCfg.themeId)
        assertEquals(KeyShapeStyle.ROUNDED, safeCfg.keyShapeStyle)
        assertFalse(safeCfg.voiceTypingEnabled)
        assertFalse(safeCfg.personalLearningEnabled)
    }

    @Test
    fun keyboardPreferencesRepository_persistsAppThemeMode_andGuardsDirectBoot() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val um = context.getSystemService(UserManager::class.java)

        // Direct Boot locked: reads safe default SYSTEM, writes ignored safely
        shadowOf(um).setUserUnlocked(false)
        val repo = KeyboardPreferencesRepository(context)
        repo.setAppThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.SYSTEM, repo.configFlow.first().appThemeMode)

        // Unlocked: persists LIGHT and DARK cleanly
        shadowOf(um).setUserUnlocked(true)
        repo.setAppThemeMode(AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, repo.configFlow.first().appThemeMode)
        assertEquals(AppThemeMode.LIGHT, repo.currentSnapshot.appThemeMode)

        repo.setAppThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, repo.configFlow.first().appThemeMode)

        // Reset back to SYSTEM
        repo.setAppThemeMode(AppThemeMode.SYSTEM)
        assertEquals(AppThemeMode.SYSTEM, repo.configFlow.first().appThemeMode)
    }

    @Test
    fun keyboardPreferencesRepository_persistsTypingSettingsAndClampsHeightBounds() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val um = context.getSystemService(UserManager::class.java)
        shadowOf(um).setUserUnlocked(true)

        val repo = KeyboardPreferencesRepository(context)
        repo.updateConfig {
            it.copy(
                showNumberRow = false,
                bengaliDigitsByDefault = true,
                clipboardAutoExpireHours = 72,
                defaultVoiceLocale = "en-US",
                keyShapeStyle = KeyShapeStyle.PILL,
                heightScale = 2.5f, // should clamp to 1.50f
            )
        }

        val saved = repo.configFlow.first()
        assertFalse(saved.showNumberRow)
        assertTrue(saved.bengaliDigitsByDefault)
        assertEquals(72, saved.clipboardAutoExpireHours)
        assertEquals("en-US", saved.defaultVoiceLocale)
        assertEquals(KeyShapeStyle.PILL, saved.keyShapeStyle)
        assertEquals(1.50f, saved.heightScale, 0.001f)

        // Lower bound clamp check (0.85f)
        repo.updateConfig { it.copy(heightScale = 0.2f) }
        assertEquals(0.85f, repo.configFlow.first().heightScale, 0.001f)

        // Restore clean defaults
        repo.updateConfig { KeyboardConfig() }
    }
}
