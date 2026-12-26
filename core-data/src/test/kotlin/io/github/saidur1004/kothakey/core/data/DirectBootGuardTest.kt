package io.github.saidur1004.kothakey.core.data

import android.content.Context
import android.content.ContextWrapper
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verifies Direct Boot locked state (isUserUnlocked == false) NEVER accesses
 * Credential-Encrypted Room or DataStore files.
 */
class DirectBootGuardTest {

    private class LockedThrowingContext : ContextWrapper(null) {
        override fun getApplicationContext(): Context =
            throw AssertionError("getApplicationContext() must NOT be called while device is locked!")

        override fun getFilesDir(): File =
            throw AssertionError("getFilesDir() must NOT be called while device is locked!")

        override fun getDatabasePath(name: String?): File =
            throw AssertionError("getDatabasePath() must NOT be called while device is locked!")
    }

    @Test
    fun preferencesRepository_lockedDeviceReturnsDefaultWithoutTouchingDataStore() = runTest {
        val repo = KeyboardPreferencesRepository(
            appContext = LockedThrowingContext(),
            isUserUnlockedProvider = { false },
        )
        assertEquals(KeyboardConfig(), repo.configFlow.first())
        repo.setTheme(KothaKeyThemeId.OLED_TRUE_BLACK)
        repo.updateConfig { it.copy(showNumberRow = false) }
        assertEquals(KeyboardConfig(), repo.currentSnapshot)
    }

    @Test
    fun personalDictionaryRepository_lockedDeviceNeverOpensRoomDatabase() = runTest {
        val repo = PersonalDictionaryRepository(
            appContext = LockedThrowingContext(),
            isUserUnlockedProvider = { false },
        )
        assertTrue(repo.observeLearnedWords().first().isEmpty())
        repo.recordWordUsage("বাংলা", "bn", 1000L)
        repo.deleteWord("বাংলা")
        repo.clearAll()
        assertTrue(repo.currentBoostSnapshot.isEmpty())
    }
}
