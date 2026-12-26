package io.github.saidur1004.kothakey.core.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_words")
data class UserWordEntity(
    @PrimaryKey val word: String,
    val languageCode: String,
    val frequencyBoost: Int = 1,
    val lastUsedEpochMs: Long = 0L,
)

@Entity(tableName = "clipboard_clips")
data class ClipboardClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val isPinned: Boolean = false,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long?,
    val contentType: String = "TEXT",
)

@Entity(tableName = "quick_snippets")
data class SnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val content: String,
    val sortOrder: Int = 0,
    val isPinned: Boolean = false,
)

@Entity(tableName = "recent_emojis")
data class RecentEmojiEntity(
    @PrimaryKey val emoji: String,
    val useCount: Int = 1,
    val lastUsedEpochMs: Long = 0L,
)

@Dao
interface UserWordDao {
    @Query("SELECT * FROM user_words ORDER BY frequencyBoost DESC, lastUsedEpochMs DESC LIMIT :limit")
    fun observeAllWords(limit: Int = 200): Flow<List<UserWordEntity>>

    @Query("SELECT * FROM user_words WHERE languageCode = :lang ORDER BY frequencyBoost DESC, lastUsedEpochMs DESC LIMIT :limit")
    suspend fun topWords(lang: String, limit: Int = 50): List<UserWordEntity>

    @Query("SELECT * FROM user_words WHERE word = :word LIMIT 1")
    suspend fun findByWord(word: String): UserWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserWordEntity)

    @Query("DELETE FROM user_words WHERE word = :word")
    suspend fun deleteWord(word: String)

    @Query("DELETE FROM user_words")
    suspend fun clearAll()
}

@Dao
interface ClipboardClipDao {
    @Query("SELECT * FROM clipboard_clips ORDER BY isPinned DESC, createdAtEpochMs DESC LIMIT :limit")
    fun observeClips(limit: Int = 60): Flow<List<ClipboardClipEntity>>

    @Query("SELECT * FROM clipboard_clips WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): ClipboardClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ClipboardClipEntity): Long

    @Query("UPDATE clipboard_clips SET isPinned = :pinned, expiresAtEpochMs = :expiresAtEpochMs WHERE id = :id")
    suspend fun updatePin(id: Long, pinned: Boolean, expiresAtEpochMs: Long?)

    @Query("DELETE FROM clipboard_clips WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_clips WHERE isPinned = 0 AND expiresAtEpochMs IS NOT NULL AND expiresAtEpochMs <= :nowEpochMs")
    suspend fun deleteExpired(nowEpochMs: Long)

    @Query(
        "DELETE FROM clipboard_clips WHERE isPinned = 0 AND id NOT IN (" +
            "SELECT id FROM clipboard_clips ORDER BY isPinned DESC, createdAtEpochMs DESC LIMIT :maxCap)"
    )
    suspend fun trimUnpinnedToCap(maxCap: Int = 60)

    @Query("DELETE FROM clipboard_clips")
    suspend fun clearAll()
}

@Dao
interface SnippetDao {
    @Query("SELECT * FROM quick_snippets ORDER BY isPinned DESC, sortOrder ASC, id ASC")
    fun observeSnippets(): Flow<List<SnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SnippetEntity): Long

    @Query("UPDATE quick_snippets SET isPinned = :pinned WHERE id = :id")
    suspend fun updatePin(id: Long, pinned: Boolean)

    @Query("DELETE FROM quick_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quick_snippets")
    suspend fun clearAll()
}

@Dao
interface RecentEmojiDao {
    @Query("SELECT * FROM recent_emojis ORDER BY lastUsedEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 24): Flow<List<RecentEmojiEntity>>

    @Query("SELECT * FROM recent_emojis WHERE emoji = :emoji LIMIT 1")
    suspend fun find(emoji: String): RecentEmojiEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentEmojiEntity)

    @Query("DELETE FROM recent_emojis")
    suspend fun clearAll()
}

@Database(
    entities = [
        UserWordEntity::class,
        ClipboardClipEntity::class,
        SnippetEntity::class,
        RecentEmojiEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class KothaKeyDatabase : RoomDatabase() {
    abstract fun userWordDao(): UserWordDao
    abstract fun clipboardClipDao(): ClipboardClipDao
    abstract fun snippetDao(): SnippetDao
    abstract fun recentEmojiDao(): RecentEmojiDao

    companion object {
        /**
         * Explicit non-destructive migration v1 -> v2.
         * Preserves all existing user_words, clipboard_clips, and quick_snippets rows.
         * fallbackToDestructiveMigration() is strictly prohibited in KothaKey.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE clipboard_clips ADD COLUMN contentType TEXT NOT NULL DEFAULT 'TEXT'"
                )
                db.execSQL(
                    "ALTER TABLE quick_snippets ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recent_emojis` (" +
                        "`emoji` TEXT NOT NULL, " +
                        "`useCount` INTEGER NOT NULL, " +
                        "`lastUsedEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`emoji`))"
                )
            }
        }

        @Volatile
        private var instance: KothaKeyDatabase? = null

        fun getInstance(context: Context): KothaKeyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KothaKeyDatabase::class.java,
                    "kothakey_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
