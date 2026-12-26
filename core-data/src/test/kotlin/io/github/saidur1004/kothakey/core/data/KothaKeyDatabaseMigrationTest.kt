package io.github.saidur1004.kothakey.core.data

import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

/**
 * Verifies Room schema exports (1.json -> 2.json), explicit non-destructive MIGRATION_1_2 SQL,
 * and enforces that fallbackToDestructiveMigration() is NEVER used in KothaKeyDatabase.
 */
class KothaKeyDatabaseMigrationTest {

    @Test
    fun migration1To2_executesNonDestructiveAlterAndCreateStatements() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql += args[0].toString()
            }
            null
        } as SupportSQLiteDatabase

        assertEquals(1, KothaKeyDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, KothaKeyDatabase.MIGRATION_1_2.endVersion)

        KothaKeyDatabase.MIGRATION_1_2.migrate(fakeDb)

        assertEquals(3, executedSql.size)
        assertTrue(executedSql[0].contains("ALTER TABLE clipboard_clips ADD COLUMN contentType"))
        assertTrue(executedSql[1].contains("ALTER TABLE quick_snippets ADD COLUMN isPinned"))
        assertTrue(executedSql[2].contains("CREATE TABLE IF NOT EXISTS `recent_emojis`"))
        assertFalse(executedSql.any { it.uppercase().contains("DROP TABLE") })
    }

    @Test
    fun exportedSchemasAndNoDestructiveFallback_verified() {
        val schemaDir = File("schemas/io.github.saidur1004.kothakey.core.data.db.KothaKeyDatabase")
        assertTrue("Expected Room schema v1 JSON at ${schemaDir.absolutePath}", File(schemaDir, "1.json").exists())
        assertTrue("Expected Room schema v2 JSON at ${schemaDir.absolutePath}", File(schemaDir, "2.json").exists())

        val v2Json = File(schemaDir, "2.json").readText()
        assertTrue(v2Json.contains("\"tableName\": \"user_words\""))
        assertTrue(v2Json.contains("\"tableName\": \"clipboard_clips\""))
        assertTrue(v2Json.contains("\"columnName\": \"contentType\""))
        assertTrue(v2Json.contains("\"tableName\": \"quick_snippets\""))
        assertTrue(v2Json.contains("\"columnName\": \"isPinned\""))
        assertTrue(v2Json.contains("\"tableName\": \"recent_emojis\""))

        val dbCodeLines = File("src/main/kotlin/io/github/saidur1004/kothakey/core/data/db/KothaKeyDatabase.kt")
            .readLines()
            .filterNot { line ->
                val trimmed = line.trim()
                trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")
            }
        assertFalse(
            "fallbackToDestructiveMigration must NEVER be called in KothaKeyDatabase!",
            dbCodeLines.any { it.contains("fallbackToDestructiveMigration") },
        )
    }
}
