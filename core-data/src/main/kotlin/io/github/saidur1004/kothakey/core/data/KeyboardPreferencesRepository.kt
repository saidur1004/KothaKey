package io.github.saidur1004.kothakey.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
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
 * cache for zero-latency reads inside InputMethodService.
 */
class KeyboardPreferencesRepository(private val appContext: Context) {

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
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val BENGALI_DIGITS = booleanPreferencesKey("bengali_digits_default")
    }

    val configFlow: Flow<KeyboardConfig>
        get() {
            if (!DirectBootStorageHelper.isUserUnlocked(appContext)) {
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
        if (!DirectBootStorageHelper.isUserUnlocked(appContext)) return
        appContext.kothaKeyPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId.name
        }
        currentSnapshot = currentSnapshot.copy(themeId = themeId)
    }

    suspend fun updateConfig(transform: (KeyboardConfig) -> KeyboardConfig) {
        if (!DirectBootStorageHelper.isUserUnlocked(appContext)) return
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
            prefs[Keys.AUTO_CAPITALIZE] = updated.autoCapitalize
            prefs[Keys.CLIPBOARD_ENABLED] = updated.clipboardHistoryEnabled
            prefs[Keys.BENGALI_DIGITS] = updated.bengaliDigitsByDefault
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
            autoCapitalize = this[Keys.AUTO_CAPITALIZE] ?: true,
            clipboardHistoryEnabled = this[Keys.CLIPBOARD_ENABLED] ?: true,
            bengaliDigitsByDefault = this[Keys.BENGALI_DIGITS] ?: false,
        ).normalized()
    }
}
