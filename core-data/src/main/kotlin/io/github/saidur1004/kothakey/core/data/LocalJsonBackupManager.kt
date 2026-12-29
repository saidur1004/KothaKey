package io.github.saidur1004.kothakey.core.data

import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cloud-free, KMP-portable Local JSON Backup & Restore Codec (Android SAF compatible).
 *
 * Privacy-by-Default:
 * - Exports Settings (KeyboardConfig), Personal Spelling Memory, and Quick Snippets.
 * - Intentionally EXCLUDES Clipboard history to protect sensitive/transient copied text.
 * - Strict import guards: max 2 MB file size, version check, NUL strip, config clamping,
 *   and bounded entry counts (<= 5,000 words, <= 200 snippets).
 */
data class KothaKeyBackupPayload(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val exportedAtEpochMs: Long = 0L,
    val config: KeyboardConfig,
    val personalWords: List<UserWordEntity>,
    val snippets: List<SnippetEntity>,
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
    }
}

sealed interface BackupImportResult {
    data class Success(val payload: KothaKeyBackupPayload) : BackupImportResult
    data class Failure(val reason: String) : BackupImportResult
}

object LocalJsonBackupManager {
    const val MAX_IMPORT_BYTES: Int = 2 * 1024 * 1024 // 2 MB hard safety ceiling
    const val MAX_IMPORT_WORDS: Int = 5_000
    const val MAX_IMPORT_SNIPPETS: Int = 200

    fun exportToJson(
        config: KeyboardConfig,
        personalWords: List<UserWordEntity>,
        snippets: List<SnippetEntity>,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): String {
        val norm = config.normalized()
        val root = JSONObject().apply {
            put("app", "KothaKey")
            put("formatVersion", KothaKeyBackupPayload.CURRENT_FORMAT_VERSION)
            put("exportedAtEpochMs", nowEpochMs)
            put("clipboardExcludedByDesign", true)

            put(
                "config",
                JSONObject().apply {
                    put("themeId", norm.themeId.name)
                    put("keyShapeStyle", norm.keyShapeStyle.name)
                    put("heightScale", norm.heightScale.toDouble())
                    put("showNumberRow", norm.showNumberRow)
                    put("showBanglaKeyHints", norm.showBanglaKeyHints)
                    put("hapticEnabled", norm.hapticEnabled)
                    put("hapticDurationMs", norm.hapticDurationMs)
                    put("soundEnabled", norm.soundEnabled)
                    put("keySoundTone", norm.keySoundTone.storageKey)
                    put("showEmojiKey", norm.showEmojiKey)
                    put("continuousVoiceMode", norm.continuousVoiceMode)
                    put("autoCapitalize", norm.autoCapitalize)
                    put("doubleSpacePunctuation", norm.doubleSpacePunctuation)
                    put("clipboardHistoryEnabled", norm.clipboardHistoryEnabled)
                    put("clipboardOtpHeuristicSkip", norm.clipboardOtpHeuristicSkip)
                    put("clipboardAutoExpireHours", norm.clipboardAutoExpireHours)
                    put("bengaliDigitsByDefault", norm.bengaliDigitsByDefault)
                    put("defaultVoiceLocale", norm.defaultVoiceLocale)
                    put("customBgColorArgb", norm.customBgColorArgb)
                    put("customAccentColorArgb", norm.customAccentColorArgb)
                    put("showKeyBorders", norm.showKeyBorders)
                    put("keyOpacity", norm.keyOpacity.toDouble())
                    put("keyGapDp", norm.keyGapDp.toDouble())
                    put("customCornerRadiusDp", norm.customCornerRadiusDp.toDouble())
                    put("banglaFontScaleBalance", norm.banglaFontScaleBalance.toDouble())
                    put("perAppLanguageMemory", norm.perAppLanguageMemory)
                    put("voiceTypingEnabled", norm.voiceTypingEnabled)
                    put("personalLearningEnabled", norm.personalLearningEnabled)
                    put("appUiLanguage", norm.appUiLanguage)
                    put("appThemeMode", norm.appThemeMode.storageKey)
                },
            )

            val wordsArr = JSONArray()
            personalWords.take(MAX_IMPORT_WORDS).forEach { w ->
                wordsArr.put(
                    JSONObject().apply {
                        put("word", w.word)
                        put("languageCode", w.languageCode)
                        put("frequencyBoost", w.frequencyBoost)
                        put("lastUsedEpochMs", w.lastUsedEpochMs)
                    }
                )
            }
            put("personalWords", wordsArr)

            val snippetsArr = JSONArray()
            snippets.take(MAX_IMPORT_SNIPPETS).forEach { s ->
                snippetsArr.put(
                    JSONObject().apply {
                        put("label", s.label)
                        put("content", s.content)
                        put("isPinned", s.isPinned)
                    }
                )
            }
            put("snippets", snippetsArr)
        }
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): BackupImportResult {
        if (rawJson.isBlank()) return BackupImportResult.Failure("Backup file is empty.")
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_IMPORT_BYTES) {
            return BackupImportResult.Failure("Backup file exceeds 2 MB safety limit.")
        }

        return runCatching {
            val root = JSONObject(rawJson)
            val appName = root.optString("app", "")
            if (appName != "KothaKey") {
                return BackupImportResult.Failure("Not a valid KothaKey backup file.")
            }
            val version = root.optInt("formatVersion", -1)
            if (version !in 1..KothaKeyBackupPayload.CURRENT_FORMAT_VERSION) {
                return BackupImportResult.Failure("Unsupported backup format version: $version")
            }

            val cfgObj = root.optJSONObject("config") ?: JSONObject()
            val themeId = runCatching {
                KothaKeyThemeId.valueOf(cfgObj.optString("themeId", KothaKeyThemeId.DARK.name))
            }.getOrDefault(KothaKeyThemeId.DARK)
            val keyShape = runCatching {
                KeyShapeStyle.valueOf(cfgObj.optString("keyShapeStyle", KeyShapeStyle.ROUNDED.name))
            }.getOrDefault(KeyShapeStyle.ROUNDED)

            val config = KeyboardConfig(
                themeId = themeId,
                keyShapeStyle = keyShape,
                heightScale = cfgObj.optDouble("heightScale", 1.0).toFloat(),
                showNumberRow = cfgObj.optBoolean("showNumberRow", true),
                showBanglaKeyHints = cfgObj.optBoolean("showBanglaKeyHints", true),
                hapticEnabled = cfgObj.optBoolean("hapticEnabled", true),
                hapticDurationMs = cfgObj.optInt("hapticDurationMs", 18),
                soundEnabled = cfgObj.optBoolean("soundEnabled", false),
                keySoundTone = KeySoundTone.fromStorage(cfgObj.optString("keySoundTone", KeySoundTone.DEFAULT_SOFT.storageKey)),
                showEmojiKey = cfgObj.optBoolean("showEmojiKey", true),
                continuousVoiceMode = cfgObj.optBoolean("continuousVoiceMode", true),
                autoCapitalize = cfgObj.optBoolean("autoCapitalize", true),
                doubleSpacePunctuation = cfgObj.optBoolean("doubleSpacePunctuation", true),
                clipboardHistoryEnabled = cfgObj.optBoolean("clipboardHistoryEnabled", true),
                clipboardOtpHeuristicSkip = cfgObj.optBoolean("clipboardOtpHeuristicSkip", true),
                clipboardAutoExpireHours = cfgObj.optInt("clipboardAutoExpireHours", 24),
                bengaliDigitsByDefault = cfgObj.optBoolean("bengaliDigitsByDefault", false),
                defaultVoiceLocale = cfgObj.optString("defaultVoiceLocale", "bn-BD"),
                customBgColorArgb = cfgObj.optLong("customBgColorArgb", 0L),
                customAccentColorArgb = cfgObj.optLong("customAccentColorArgb", 0L),
                showKeyBorders = cfgObj.optBoolean("showKeyBorders", true),
                keyOpacity = cfgObj.optDouble("keyOpacity", 1.0).toFloat(),
                keyGapDp = cfgObj.optDouble("keyGapDp", 5.0).toFloat(),
                customCornerRadiusDp = cfgObj.optDouble("customCornerRadiusDp", -1.0).toFloat(),
                banglaFontScaleBalance = cfgObj.optDouble("banglaFontScaleBalance", 1.0).toFloat(),
                perAppLanguageMemory = cfgObj.optBoolean("perAppLanguageMemory", true),
                voiceTypingEnabled = cfgObj.optBoolean("voiceTypingEnabled", true),
                personalLearningEnabled = cfgObj.optBoolean("personalLearningEnabled", true),
                appUiLanguage = cfgObj.optString("appUiLanguage", "en"),
                appThemeMode = AppThemeMode.fromStorage(cfgObj.optString("appThemeMode", AppThemeMode.SYSTEM.storageKey)),
                onboardingCompleted = true,
            ).normalized()

            val words = mutableListOf<UserWordEntity>()
            val wordsArr = root.optJSONArray("personalWords")
            if (wordsArr != null) {
                val limit = wordsArr.length().coerceAtMost(MAX_IMPORT_WORDS)
                for (i in 0 until limit) {
                    val obj = wordsArr.optJSONObject(i) ?: continue
                    val word = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(obj.optString("word", ""), 128)
                    if (word.isEmpty()) continue
                    val lang = if (obj.optString("languageCode") == "en") "en" else "bn"
                    val boost = obj.optInt("frequencyBoost", 1).coerceIn(1, 10_000)
                    val lastUsed = obj.optLong("lastUsedEpochMs", 0L).coerceAtLeast(0L)
                    words += UserWordEntity(word, lang, boost, lastUsed)
                }
            }

            val snippets = mutableListOf<SnippetEntity>()
            val snippetsArr = root.optJSONArray("snippets")
            if (snippetsArr != null) {
                val limit = snippetsArr.length().coerceAtMost(MAX_IMPORT_SNIPPETS)
                for (i in 0 until limit) {
                    val obj = snippetsArr.optJSONObject(i) ?: continue
                    val label = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(obj.optString("label", ""), 128)
                    val content = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(obj.optString("content", ""), 4096)
                    if (label.isEmpty() || content.isEmpty()) continue
                    snippets += SnippetEntity(
                        label = label,
                        content = content,
                        isPinned = obj.optBoolean("isPinned", false),
                    )
                }
            }

            BackupImportResult.Success(
                KothaKeyBackupPayload(
                    formatVersion = version,
                    exportedAtEpochMs = root.optLong("exportedAtEpochMs", 0L),
                    config = config,
                    personalWords = words,
                    snippets = snippets,
                )
            )
        }.getOrElse { ex ->
            BackupImportResult.Failure("Malformed JSON backup: ${ex.message ?: "parse error"}")
        }
    }
}
