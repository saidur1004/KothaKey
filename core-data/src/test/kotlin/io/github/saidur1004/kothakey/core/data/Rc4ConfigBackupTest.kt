package io.github.saidur1004.kothakey.core.data

import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Rc4ConfigBackupTest {

    @Test
    fun backupRoundTrip_preservesNewThemeToneEmojiAndVoiceFields_withSafeFallback() {
        val cfg = KeyboardConfig(
            themeId = KothaKeyThemeId.MIDNIGHT_INDIGO,
            keyShapeStyle = KeyShapeStyle.PILL,
            soundEnabled = true,
            keySoundTone = KeySoundTone.KALIMBA_WHISPER,
            showEmojiKey = true,
            continuousVoiceMode = true,
        )
        val json = LocalJsonBackupManager.exportToJson(cfg, emptyList(), emptyList(), nowEpochMs = 1000L)
        val parsed = LocalJsonBackupManager.importFromJson(json)
        assertTrue(parsed is BackupImportResult.Success)
        val restored = (parsed as BackupImportResult.Success).payload.config
        assertEquals(KothaKeyThemeId.MIDNIGHT_INDIGO, restored.themeId)
        assertEquals(KeyShapeStyle.PILL, restored.keyShapeStyle)
        assertEquals(KeySoundTone.KALIMBA_WHISPER, restored.keySoundTone)
        assertEquals(true, restored.showEmojiKey)
        assertEquals(true, restored.continuousVoiceMode)

        // Unknown tone falls back cleanly to DEFAULT_SOFT
        val corrupted = json.replace("KALIMBA_WHISPER", "UNKNOWN_FUTURE_TONE")
        val fallback = (LocalJsonBackupManager.importFromJson(corrupted) as BackupImportResult.Success).payload.config
        assertEquals(KeySoundTone.DEFAULT_SOFT, fallback.keySoundTone)
    }
}
