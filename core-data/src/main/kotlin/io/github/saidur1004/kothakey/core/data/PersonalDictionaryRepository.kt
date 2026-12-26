package io.github.saidur1004.kothakey.core.data

import android.content.Context
import io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase
import io.github.saidur1004.kothakey.core.data.db.UserWordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Offline, Direct-Boot-safe Personal Spelling Memory repository backed by Room.
 *
 * Maintains a @Volatile in-memory map snapshot so IME suggestion ranking never blocks
 * on SQLite reads, and skips all DB reads/writes before Direct Boot unlock.
 */
class PersonalDictionaryRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {

    @Volatile
    var currentBoostSnapshot: Map<String, Int> = emptyMap()
        private set

    fun observeLearnedWords(limit: Int = 200): Flow<List<UserWordEntity>> {
        if (!isUserUnlockedProvider()) {
            return flowOf(emptyList())
        }
        return KothaKeyDatabase.getInstance(appContext)
            .userWordDao()
            .observeAllWords(limit)
            .map { list ->
                currentBoostSnapshot = list.associate { it.word to it.frequencyBoost }
                list
            }
    }

    suspend fun recordWordUsage(word: String, languageCode: String, nowEpochMs: Long) {
        if (!isUserUnlockedProvider()) return
        val trimmed = word.trim()
        if (trimmed.length < 2 || trimmed.length > 48) return
        val dao = KothaKeyDatabase.getInstance(appContext).userWordDao()
        val existing = dao.findByWord(trimmed)
        val nextBoost = (existing?.frequencyBoost ?: 0) + 1
        dao.upsert(
            UserWordEntity(
                word = trimmed,
                languageCode = languageCode,
                frequencyBoost = nextBoost,
                lastUsedEpochMs = nowEpochMs,
            )
        )
        currentBoostSnapshot = currentBoostSnapshot + (trimmed to nextBoost)
    }

    suspend fun deleteWord(word: String) {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).userWordDao().deleteWord(word)
        currentBoostSnapshot = currentBoostSnapshot - word
    }

    suspend fun clearAll() {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).userWordDao().clearAll()
        currentBoostSnapshot = emptyMap()
    }
}
