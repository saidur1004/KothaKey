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
)

@Entity(tableName = "quick_snippets")
data class SnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val content: String,
    val sortOrder: Int = 0,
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
    fun observeClips(limit: Int = 50): Flow<List<ClipboardClipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ClipboardClipEntity): Long

    @Query("DELETE FROM clipboard_clips WHERE isPinned = 0 AND expiresAtEpochMs IS NOT NULL AND expiresAtEpochMs <= :nowEpochMs")
    suspend fun deleteExpired(nowEpochMs: Long)
}

@Dao
interface SnippetDao {
    @Query("SELECT * FROM quick_snippets ORDER BY sortOrder ASC, id ASC")
    fun observeSnippets(): Flow<List<SnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SnippetEntity): Long
}

@Database(
    entities = [UserWordEntity::class, ClipboardClipEntity::class, SnippetEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class KothaKeyDatabase : RoomDatabase() {
    abstract fun userWordDao(): UserWordDao
    abstract fun clipboardClipDao(): ClipboardClipDao
    abstract fun snippetDao(): SnippetDao

    companion object {
        @Volatile
        private var instance: KothaKeyDatabase? = null

        fun getInstance(context: Context): KothaKeyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KothaKeyDatabase::class.java,
                    "kothakey_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
