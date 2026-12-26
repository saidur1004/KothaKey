package io.github.saidur1004.kothakey.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase
import io.github.saidur1004.kothakey.core.data.db.RecentEmojiEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File

/**
 * Real SQLite + Robolectric Room Migration Test (v1 -> v2).
 *
 * Creates an actual SQLite v1 database file matching exported `1.json`, inserts real rows
 * into `user_words`, `clipboard_clips`, and `quick_snippets`, opens Room with explicit
 * `MIGRATION_1_2` (zero destructive fallback), and validates every single migrated row,
 * new column default, and new `recent_emojis` table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class KothaKeyDatabaseMigrationTest {

    @Test
    fun realSqliteMigration_v1ToV2_preservesAllRowsAndValidatesRoomSchema() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "kothakey_real_migration_test.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // 1. Create authentic v1 SQLite database using exact DDL from exported 1.json
        context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null).use { sqlite ->
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `user_words` (" +
                    "`word` TEXT NOT NULL, " +
                    "`languageCode` TEXT NOT NULL, " +
                    "`frequencyBoost` INTEGER NOT NULL, " +
                    "`lastUsedEpochMs` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`word`))"
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `clipboard_clips` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`text` TEXT NOT NULL, " +
                    "`isPinned` INTEGER NOT NULL, " +
                    "`createdAtEpochMs` INTEGER NOT NULL, " +
                    "`expiresAtEpochMs` INTEGER)"
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `quick_snippets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`label` TEXT NOT NULL, " +
                    "`content` TEXT NOT NULL, " +
                    "`sortOrder` INTEGER NOT NULL)"
            )
            // Seed realistic v1 user data
            sqlite.execSQL(
                "INSERT INTO user_words (word, languageCode, frequencyBoost, lastUsedEpochMs) " +
                    "VALUES ('বাংলাদেশ', 'bn', 7, 1700000000000)"
            )
            sqlite.execSQL(
                "INSERT INTO clipboard_clips (text, isPinned, createdAtEpochMs, expiresAtEpochMs) " +
                    "VALUES ('01712-345678', 1, 1700000001000, NULL)"
            )
            sqlite.execSQL(
                "INSERT INTO quick_snippets (label, content, sortOrder) " +
                    "VALUES ('Address', 'Dhaka, Bangladesh', 0)"
            )
            sqlite.version = 1
        }

        // 2. Open with Room v2 + explicit MIGRATION_1_2 (Room runs full schema integrity check!)
        val migratedDb = Room.databaseBuilder(context, KothaKeyDatabase::class.java, dbName)
            .addMigrations(KothaKeyDatabase.MIGRATION_1_2)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .allowMainThreadQueries()
            .build()

        try {
            // Verify v1 user_words preserved
            val words = migratedDb.userWordDao().observeAllWords().first()
            assertEquals(1, words.size)
            assertEquals("বাংলাদেশ", words[0].word)
            assertEquals(7, words[0].frequencyBoost)

            // Verify v1 clipboard_clips preserved with v2 default contentType = 'TEXT'
            val clips = migratedDb.clipboardClipDao().observeClips().first()
            assertEquals(1, clips.size)
            assertEquals("01712-345678", clips[0].text)
            assertTrue(clips[0].isPinned)
            assertEquals("TEXT", clips[0].contentType)

            // Verify v1 quick_snippets preserved with v2 default isPinned = false
            val snippets = migratedDb.snippetDao().observeSnippets().first()
            assertEquals(1, snippets.size)
            assertEquals("Address", snippets[0].label)
            assertEquals("Dhaka, Bangladesh", snippets[0].content)
            assertFalse(snippets[0].isPinned)

            // Verify new v2 recent_emojis table works end-to-end
            migratedDb.recentEmojiDao().upsert(RecentEmojiEntity("🇧🇩", 3, 1700000002000L))
            val emojis = migratedDb.recentEmojiDao().observeRecent().first()
            assertEquals(1, emojis.size)
            assertEquals("🇧🇩", emojis[0].emoji)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun exportedSchemas_v1AndV2_existWithDistinctIdentityHashes() {
        val schemaDir = File("schemas/io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase")
        val v1File = File(schemaDir, "1.json")
        val v2File = File(schemaDir, "2.json")
        assertTrue("Expected Room schema v1 JSON", v1File.exists())
        assertTrue("Expected Room schema v2 JSON", v2File.exists())

        val v1Text = v1File.readText()
        val v2Text = v2File.readText()
        val hashRegex = Regex("\"identityHash\"\\s*:\\s*\"([^\"]+)\"")
        val h1 = hashRegex.find(v1Text)?.groupValues?.get(1)
        val h2 = hashRegex.find(v2Text)?.groupValues?.get(1)
        assertTrue(!h1.isNullOrBlank() && !h2.isNullOrBlank() && h1 != h2)
    }
}
