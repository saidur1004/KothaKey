package io.github.saidur1004.kothakey.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.perAppLangDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kothakey_per_app_lang"
)

/**
 * Lightweight, Direct-Boot-safe Per-App Language Memory repository.
 * Remembers last used language ("bn" / "en") per host app package name (capped at 60 entries),
 * mirrored into a synchronous @Volatile map for zero-latency lookup in onStartInputView.
 * Strictly disabled in Password/Incognito fields.
 */
class PerAppLanguageRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {
    @Volatile
    var currentMapSnapshot: Map<String, String> = emptyMap()
        private set

    fun observeMap(): Flow<Map<String, String>> {
        if (!isUserUnlockedProvider()) return flowOf(emptyMap())
        return appContext.perAppLangDataStore.data
            .catch { e ->
                if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                else throw e
            }
            .map { prefs ->
                val result = LinkedHashMap<String, String>()
                prefs.asMap().forEach { (k, v) ->
                    val s = v as? String
                    if (s == LANG_BN || s == LANG_EN) {
                        result[k.name] = s
                    }
                }
                currentMapSnapshot = result
                result
            }
    }

    fun getRememberedLanguage(packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return currentMapSnapshot[packageName]
    }

    suspend fun rememberLanguage(packageName: String?, languageCode: String, isSensitiveField: Boolean) {
        if (isSensitiveField || !isUserUnlockedProvider()) return
        if (packageName.isNullOrBlank()) return
        val normalizedLang = if (languageCode == LANG_EN) LANG_EN else LANG_BN

        appContext.perAppLangDataStore.edit { prefs ->
            val key = stringPreferencesKey(packageName)
            if (prefs.asMap().size >= MAX_PACKAGES && !prefs.contains(key)) {
                val oldestKey = prefs.asMap().keys.firstOrNull()
                if (oldestKey != null) prefs.remove(oldestKey)
            }
            prefs[key] = normalizedLang
        }
        val copy = HashMap(currentMapSnapshot)
        copy[packageName] = normalizedLang
        currentMapSnapshot = copy
    }

    suspend fun clearAll() {
        if (!isUserUnlockedProvider()) return
        appContext.perAppLangDataStore.edit { it.clear() }
        currentMapSnapshot = emptyMap()
    }

    companion object {
        const val LANG_BN = "bn"
        const val LANG_EN = "en"
        const val MAX_PACKAGES = 60
    }
}
