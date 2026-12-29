package io.github.saidur1004.kothakey.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.kothaKeyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kothakey_settings"
)

/**
 * Offline-only Preferences DataStore repository with a synchronous @Volatile snapshot
 * cache for zero-latency reads inside InputMethodService, strictly gated behind Direct Boot unlock.
 */
class KeyboardPreferencesRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {

    @Volatile
    var currentSnapshot: KeyboardConfig = KeyboardConfig()
        private set

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val KEY_SHAPE = stringPreferencesKey("key_shape")
        val HEIGHT_SCALE = floatPreferencesKey("height_scale")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SHOW_BANGLA_HINTS = booleanPreferencesKey("show_bangla_hints")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_DURATION_MS = intPreferencesKey("haptic_duration_ms")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEY_SOUND_TONE = stringPreferencesKey("key_sound_tone")
        val SHOW_EMOJI_KEY = booleanPreferencesKey("show_emoji_key")
        val CONTINUOUS_VOICE_MODE = booleanPreferencesKey("continuous_voice_mode")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val DOUBLE_SPACE_PUNCT = booleanPreferencesKey("double_space_punct")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val CLIPBOARD_OTP_SKIP = booleanPreferencesKey("clipboard_otp_skip")
        val CLIPBOARD_EXPIRE_HOURS = intPreferencesKey("clipboard_expire_hours")
        val BENGALI_DIGITS = booleanPreferencesKey("bengali_digits_default")
        val DEFAULT_VOICE_LOCALE = stringPreferencesKey("default_voice_locale")
        // Phase 5 Theme Studio & Product Polish
        val CUSTOM_BG_ARGB = longPreferencesKey("custom_bg_argb")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
        val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val KEY_OPACITY = floatPreferencesKey("key_opacity")
        val KEY_GAP_DP = floatPreferencesKey("key_gap_dp")
        val CUSTOM_CORNER_RADIUS_DP = floatPreferencesKey("custom_corner_radius_dp")
        val BANGLA_FONT_BALANCE = floatPreferencesKey("bangla_font_balance")
        val PER_APP_LANG_MEMORY = booleanPreferencesKey("per_app_lang_memory")
        val VOICE_TYPING_ENABLED = booleanPreferencesKey("voice_typing_enabled")
        val PERSONAL_LEARNING_ENABLED = booleanPreferencesKey("personal_learning_enabled")
        val APP_UI_LANG = stringPreferencesKey("app_ui_lang")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val configFlow: Flow<KeyboardConfig>
        get() {
            if (!isUserUnlockedProvider()) {
                return flowOf(KeyboardConfig())
            }
            return appContext.kothaKeyPrefsDataStore.data
                .catch { e ->
                    if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                    else throw e
                }
                .map { prefs ->
                    val config = prefs.toKeyboardConfig()
                    currentSnapshot = config
                    config
                }
        }

    suspend fun setTheme(themeId: KothaKeyThemeId) {
        if (!isUserUnlockedProvider()) return
        appContext.kothaKeyPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId.name
            prefs[Keys.CUSTOM_BG_ARGB] = 0L
            prefs[Keys.CUSTOM_ACCENT_ARGB] = 0L
        }
        currentSnapshot = currentSnapshot.copy(
            themeId = themeId,
            customBgColorArgb = 0L,
            customAccentColorArgb = 0L,
        )
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        if (!isUserUnlockedProvider()) return
        appContext.kothaKeyPrefsDataStore.edit { prefs ->
            prefs[Keys.APP_THEME_MODE] = mode.storageKey
        }
        currentSnapshot = currentSnapshot.copy(appThemeMode = mode)
    }

    suspend fun updateConfig(transform: (KeyboardConfig) -> KeyboardConfig) {
        if (!isUserUnlockedProvider()) return
        appContext.kothaKeyPrefsDataStore.edit { prefs ->
            val updated = transform(prefs.toKeyboardConfig()).normalized()
            prefs[Keys.THEME_ID] = updated.themeId.name
            prefs[Keys.KEY_SHAPE] = updated.keyShapeStyle.name
            prefs[Keys.HEIGHT_SCALE] = updated.heightScale
            prefs[Keys.SHOW_NUMBER_ROW] = updated.showNumberRow
            prefs[Keys.SHOW_BANGLA_HINTS] = updated.showBanglaKeyHints
            prefs[Keys.HAPTIC_ENABLED] = updated.hapticEnabled
            prefs[Keys.HAPTIC_DURATION_MS] = updated.hapticDurationMs
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.KEY_SOUND_TONE] = updated.keySoundTone.storageKey
            prefs[Keys.SHOW_EMOJI_KEY] = updated.showEmojiKey
            prefs[Keys.CONTINUOUS_VOICE_MODE] = updated.continuousVoiceMode
            prefs[Keys.AUTO_CAPITALIZE] = updated.autoCapitalize
            prefs[Keys.DOUBLE_SPACE_PUNCT] = updated.doubleSpacePunctuation
            prefs[Keys.CLIPBOARD_ENABLED] = updated.clipboardHistoryEnabled
            prefs[Keys.CLIPBOARD_OTP_SKIP] = updated.clipboardOtpHeuristicSkip
            prefs[Keys.CLIPBOARD_EXPIRE_HOURS] = updated.clipboardAutoExpireHours
            prefs[Keys.BENGALI_DIGITS] = updated.bengaliDigitsByDefault
            prefs[Keys.DEFAULT_VOICE_LOCALE] = updated.defaultVoiceLocale
            prefs[Keys.CUSTOM_BG_ARGB] = updated.customBgColorArgb
            prefs[Keys.CUSTOM_ACCENT_ARGB] = updated.customAccentColorArgb
            prefs[Keys.SHOW_KEY_BORDERS] = updated.showKeyBorders
            prefs[Keys.KEY_OPACITY] = updated.keyOpacity
            prefs[Keys.KEY_GAP_DP] = updated.keyGapDp
            prefs[Keys.CUSTOM_CORNER_RADIUS_DP] = updated.customCornerRadiusDp
            prefs[Keys.BANGLA_FONT_BALANCE] = updated.banglaFontScaleBalance
            prefs[Keys.PER_APP_LANG_MEMORY] = updated.perAppLanguageMemory
            prefs[Keys.VOICE_TYPING_ENABLED] = updated.voiceTypingEnabled
            prefs[Keys.PERSONAL_LEARNING_ENABLED] = updated.personalLearningEnabled
            prefs[Keys.APP_UI_LANG] = updated.appUiLanguage
            prefs[Keys.APP_THEME_MODE] = updated.appThemeMode.storageKey
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            currentSnapshot = updated
        }
    }

    private fun Preferences.toKeyboardConfig(): KeyboardConfig {
        val theme = this[Keys.THEME_ID]
            ?.let { raw -> runCatching { KothaKeyThemeId.valueOf(raw) }.getOrNull() }
            ?: KothaKeyThemeId.DARK
        val shape = this[Keys.KEY_SHAPE]
            ?.let { raw -> runCatching { KeyShapeStyle.valueOf(raw) }.getOrNull() }
            ?: KeyShapeStyle.ROUNDED

        return KeyboardConfig(
            themeId = theme,
            keyShapeStyle = shape,
            heightScale = this[Keys.HEIGHT_SCALE] ?: 1.0f,
            showNumberRow = this[Keys.SHOW_NUMBER_ROW] ?: true,
            showBanglaKeyHints = this[Keys.SHOW_BANGLA_HINTS] ?: true,
            hapticEnabled = this[Keys.HAPTIC_ENABLED] ?: true,
            hapticDurationMs = this[Keys.HAPTIC_DURATION_MS] ?: 18,
            soundEnabled = this[Keys.SOUND_ENABLED] ?: false,
            keySoundTone = KeySoundTone.fromStorage(this[Keys.KEY_SOUND_TONE]),
            showEmojiKey = this[Keys.SHOW_EMOJI_KEY] ?: true,
            continuousVoiceMode = this[Keys.CONTINUOUS_VOICE_MODE] ?: true,
            autoCapitalize = this[Keys.AUTO_CAPITALIZE] ?: true,
            doubleSpacePunctuation = this[Keys.DOUBLE_SPACE_PUNCT] ?: true,
            clipboardHistoryEnabled = this[Keys.CLIPBOARD_ENABLED] ?: true,
            clipboardOtpHeuristicSkip = this[Keys.CLIPBOARD_OTP_SKIP] ?: true,
            clipboardAutoExpireHours = this[Keys.CLIPBOARD_EXPIRE_HOURS] ?: 24,
            bengaliDigitsByDefault = this[Keys.BENGALI_DIGITS] ?: false,
            defaultVoiceLocale = this[Keys.DEFAULT_VOICE_LOCALE] ?: "bn-BD",
            customBgColorArgb = this[Keys.CUSTOM_BG_ARGB] ?: 0L,
            customAccentColorArgb = this[Keys.CUSTOM_ACCENT_ARGB] ?: 0L,
            showKeyBorders = this[Keys.SHOW_KEY_BORDERS] ?: true,
            keyOpacity = this[Keys.KEY_OPACITY] ?: 1.0f,
            keyGapDp = this[Keys.KEY_GAP_DP] ?: 5.0f,
            customCornerRadiusDp = this[Keys.CUSTOM_CORNER_RADIUS_DP] ?: -1f,
            banglaFontScaleBalance = this[Keys.BANGLA_FONT_BALANCE] ?: 1.0f,
            perAppLanguageMemory = this[Keys.PER_APP_LANG_MEMORY] ?: true,
            voiceTypingEnabled = this[Keys.VOICE_TYPING_ENABLED] ?: true,
            personalLearningEnabled = this[Keys.PERSONAL_LEARNING_ENABLED] ?: true,
            appUiLanguage = this[Keys.APP_UI_LANG] ?: "en",
            appThemeMode = AppThemeMode.fromStorage(this[Keys.APP_THEME_MODE]),
            onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
        ).normalized()
    }
}
