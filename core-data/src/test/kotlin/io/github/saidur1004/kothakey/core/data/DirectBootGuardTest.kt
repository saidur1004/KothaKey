package io.github.saidur1004.kothakey.core.data

import android.content.Context
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * Real Android/Robolectric Direct Boot test using ShadowUserManager.setUserUnlocked(false/true).
 *
 * Verifies:
 * 1. While device is locked (`isUserUnlocked == false`), DirectBootStorageHelper returns false and
 *    ALL 5 repositories (Preferences, PersonalDictionary, Clipboard, Snippets, RecentEmojis) return
 *    safe defaults without ever creating or touching Credential-Encrypted SQLite/DataStore files.
 * 2. After unlock (`isUserUnlocked == true`), repositories recover cleanly and persist real data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DirectBootGuardTest {

    private lateinit var appContext: Context
    private lateinit var userManager: UserManager

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        userManager = appContext.getSystemService(UserManager::class.java)
        appContext.deleteDatabase("kothakey_local.db")
    }

    @Test
    fun lockedDevice_blocksAllCeStorageCreation_andUnlockRecoversCleanly() = runTest {
        shadowOf(userManager).setUserUnlocked(false)
        assertFalse(DirectBootStorageHelper.isUserUnlocked(appContext))

        val prefsRepo = KeyboardPreferencesRepository(appContext)
        val dictRepo = PersonalDictionaryRepository(appContext)
        val clipRepo = ClipboardRepository(appContext)
        val snippetRepo = SnippetRepository(appContext)
        val emojiRepo = RecentEmojiRepository(appContext)

        // While locked: safe defaults, zero writes, zero Room DB file created
        assertEquals(KeyboardConfig(), prefsRepo.configFlow.first())
        prefsRepo.setTheme(KothaKeyThemeId.OLED_TRUE_BLACK)
        assertEquals(KeyboardConfig(), prefsRepo.currentSnapshot)

        assertTrue(dictRepo.observeLearnedWords().first().isEmpty())
        dictRepo.recordWordUsage("বাংলা", "bn", 1000L)

        assertTrue(clipRepo.observeClips().first().isEmpty())
        assertFalse(clipRepo.saveClip("Dhaka", isSystemMarkedSensitive = false, otpHeuristicEnabled = true, autoExpireHours = 24))

        assertTrue(snippetRepo.observeSnippets().first().isEmpty())
        snippetRepo.saveSnippet(label = "Office", content = "Dhaka")

        assertTrue(emojiRepo.observeRecent().first().isEmpty())
        emojiRepo.recordEmoji("🇧🇩", 1000L)

        assertFalse(
            "Room CE database must NOT be created while Direct Boot is locked!",
            appContext.getDatabasePath("kothakey_local.db").exists(),
        )

        // Simulate device unlock (ACTION_USER_UNLOCKED transition) -> recovery works cleanly
        shadowOf(userManager).setUserUnlocked(true)
        assertTrue(DirectBootStorageHelper.isUserUnlocked(appContext))

        assertTrue(
            clipRepo.saveClip(
                rawText = "Hello KothaKey",
                isSystemMarkedSensitive = false,
                otpHeuristicEnabled = true,
                autoExpireHours = 24,
                nowEpochMs = 2_000L,
            )
        )
        val clipsAfterUnlock = clipRepo.observeClips().first()
        assertEquals(1, clipsAfterUnlock.size)
        assertEquals("Hello KothaKey", clipsAfterUnlock.first().text)

        snippetRepo.saveSnippet(label = "Greeting", content = "আসসালামু আলাইকুম")
        val snippetsAfterUnlock = snippetRepo.observeSnippets().first()
        assertEquals(1, snippetsAfterUnlock.size)
        assertEquals("Greeting", snippetsAfterUnlock.first().label)
    }
}
