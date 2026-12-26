package io.github.saidur1004.kothakey.core.data

import android.content.Context
import io.github.saidur1004.kothakey.core.data.db.ClipboardClipEntity
import io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase
import io.github.saidur1004.kothakey.core.data.db.RecentEmojiEntity
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Direct-Boot-safe offline Clipboard repository with cap=60, auto-expire, UTF-8 8KB truncation,
 * and OTP heuristic / EXTRA_IS_SENSITIVE guard.
 */
class ClipboardRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {
    @Volatile
    var currentClipsSnapshot: List<ClipboardClipEntity> = emptyList()
        private set

    fun observeClips(limit: Int = ClipboardPrivacyGuard.MAX_CLIP_CAP): Flow<List<ClipboardClipEntity>> {
        if (!isUserUnlockedProvider()) return flowOf(emptyList())
        return KothaKeyDatabase.getInstance(appContext)
            .clipboardClipDao()
            .observeClips(limit)
            .map { list ->
                currentClipsSnapshot = list
                list
            }
    }

    suspend fun saveClip(
        rawText: CharSequence,
        isSystemMarkedSensitive: Boolean,
        otpHeuristicEnabled: Boolean,
        autoExpireHours: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!isUserUnlockedProvider()) return false
        if (isSystemMarkedSensitive) return false

        val clean = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(rawText)
        if (clean.isEmpty()) return false
        if (otpHeuristicEnabled && ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret(clean)) {
            return false
        }

        val dao = KothaKeyDatabase.getInstance(appContext).clipboardClipDao()
        dao.deleteExpired(nowEpochMs)
        val existing = dao.findByText(clean)
        val contentType = ClipboardPrivacyGuard.detectContentType(clean).name
        val ttlMs = autoExpireHours.coerceIn(1, 168) * 3_600_000L

        if (existing != null) {
            dao.insert(
                existing.copy(
                    createdAtEpochMs = nowEpochMs,
                    expiresAtEpochMs = if (existing.isPinned) null else nowEpochMs + ttlMs,
                    contentType = contentType,
                )
            )
        } else {
            dao.insert(
                ClipboardClipEntity(
                    text = clean,
                    isPinned = false,
                    createdAtEpochMs = nowEpochMs,
                    expiresAtEpochMs = nowEpochMs + ttlMs,
                    contentType = contentType,
                )
            )
        }
        dao.trimUnpinnedToCap(ClipboardPrivacyGuard.MAX_CLIP_CAP)
        return true
    }

    suspend fun togglePin(clip: ClipboardClipEntity, autoExpireHours: Int, nowEpochMs: Long = System.currentTimeMillis()) {
        if (!isUserUnlockedProvider()) return
        val newPinned = !clip.isPinned
        val newExpiry = if (newPinned) null else nowEpochMs + autoExpireHours.coerceIn(1, 168) * 3_600_000L
        KothaKeyDatabase.getInstance(appContext).clipboardClipDao().updatePin(clip.id, newPinned, newExpiry)
    }

    suspend fun deleteClip(id: Long) {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).clipboardClipDao().deleteById(id)
    }

    suspend fun purgeExpired(nowEpochMs: Long = System.currentTimeMillis()) {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).clipboardClipDao().deleteExpired(nowEpochMs)
    }

    suspend fun clearAll() {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).clipboardClipDao().clearAll()
        currentClipsSnapshot = emptyList()
    }
}

/**
 * Direct-Boot-safe offline Quick Snippets Vault repository.
 */
class SnippetRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {
    @Volatile
    var currentSnippetsSnapshot: List<SnippetEntity> = emptyList()
        private set

    fun observeSnippets(): Flow<List<SnippetEntity>> {
        if (!isUserUnlockedProvider()) return flowOf(emptyList())
        return KothaKeyDatabase.getInstance(appContext)
            .snippetDao()
            .observeSnippets()
            .map { list ->
                currentSnippetsSnapshot = list
                list
            }
    }

    suspend fun saveSnippet(id: Long = 0L, label: String, content: String, isPinned: Boolean = false) {
        if (!isUserUnlockedProvider()) return
        val cleanLabel = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(label, 128)
        val cleanContent = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(content, 4096)
        if (cleanLabel.isEmpty() || cleanContent.isEmpty()) return
        KothaKeyDatabase.getInstance(appContext).snippetDao().upsert(
            SnippetEntity(id = id, label = cleanLabel, content = cleanContent, isPinned = isPinned)
        )
    }

    suspend fun togglePin(snippet: SnippetEntity) {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).snippetDao().updatePin(snippet.id, !snippet.isPinned)
    }

    suspend fun deleteSnippet(id: Long) {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).snippetDao().deleteById(id)
    }

    suspend fun clearAll() {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).snippetDao().clearAll()
        currentSnippetsSnapshot = emptyList()
    }
}

/**
 * Direct-Boot-safe offline Recent Emojis repository (disabled in Password/Incognito fields).
 */
class RecentEmojiRepository(
    private val appContext: Context,
    private val isUserUnlockedProvider: () -> Boolean = { DirectBootStorageHelper.isUserUnlocked(appContext) },
) {
    @Volatile
    var currentRecentSnapshot: List<String> = emptyList()
        private set

    fun observeRecent(limit: Int = 24): Flow<List<String>> {
        if (!isUserUnlockedProvider()) return flowOf(emptyList())
        return KothaKeyDatabase.getInstance(appContext)
            .recentEmojiDao()
            .observeRecent(limit)
            .map { list ->
                val glyphs = list.map { it.emoji }
                currentRecentSnapshot = glyphs
                glyphs
            }
    }

    suspend fun recordEmoji(emoji: String, nowEpochMs: Long = System.currentTimeMillis()) {
        if (!isUserUnlockedProvider() || emoji.isEmpty()) return
        val dao = KothaKeyDatabase.getInstance(appContext).recentEmojiDao()
        val prev = dao.find(emoji)
        dao.upsert(
            RecentEmojiEntity(
                emoji = emoji,
                useCount = (prev?.useCount ?: 0) + 1,
                lastUsedEpochMs = nowEpochMs,
            )
        )
    }

    suspend fun clearAll() {
        if (!isUserUnlockedProvider()) return
        KothaKeyDatabase.getInstance(appContext).recentEmojiDao().clearAll()
        currentRecentSnapshot = emptyList()
    }
}
