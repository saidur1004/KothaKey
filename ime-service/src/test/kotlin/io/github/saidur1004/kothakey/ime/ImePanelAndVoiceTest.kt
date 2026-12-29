package io.github.saidur1004.kothakey.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ImePanelAndVoiceTest {

    @Before
    fun setUp() {
        PendingVoiceCommitStore.clear()
    }

    @Test
    fun panelStateMachine_transitionsBackHandlingAndSensitiveBlocks() {
        val sm = ImePanelStateMachine()
        assertEquals(ImePanel.KEYBOARD, sm.activePanel)

        assertEquals(ImePanel.JUKTAKKHOR, sm.togglePanel(ImePanel.JUKTAKKHOR, isSensitiveField = false))
        assertEquals(ImePanel.EMOJI, sm.togglePanel(ImePanel.EMOJI, isSensitiveField = false))
        assertTrue(sm.onBackPressed())
        assertEquals(ImePanel.KEYBOARD, sm.activePanel)
        assertFalse(sm.onBackPressed())

        // Sensitive/Incognito fields block Clipboard and Snippets, allow Juktakkhor, Emoji, Tools & Help
        assertEquals(ImePanel.KEYBOARD, sm.togglePanel(ImePanel.CLIPBOARD, isSensitiveField = true))
        assertEquals(ImePanel.KEYBOARD, sm.togglePanel(ImePanel.SNIPPETS, isSensitiveField = true))
        assertEquals(ImePanel.JUKTAKKHOR, sm.togglePanel(ImePanel.JUKTAKKHOR, isSensitiveField = true))
        assertEquals(ImePanel.TOOLS, sm.togglePanel(ImePanel.TOOLS, isSensitiveField = true))
        assertEquals(ImePanel.HELP, sm.togglePanel(ImePanel.HELP, isSensitiveField = true))
        assertTrue(sm.onBackPressed())
        assertEquals(ImePanel.KEYBOARD, sm.activePanel)
        sm.resetToKeyboard()
        assertEquals(ImePanel.KEYBOARD, sm.activePanel)
    }

    @Test
    fun juktakkhorCatalog_containsKeyBanglaConjunctsWithPhoneticHints() {
        assertEquals(4, JuktakkhorCatalog.categories.size)
        JuktakkhorCatalog.categories.forEach { cat ->
            assertTrue(JuktakkhorCatalog.tilesFor(cat).isNotEmpty())
        }
        val glyphs = JuktakkhorCatalog.allTiles.map { it.glyph }.toSet()
        listOf("ক্ষ", "জ্ঞ", "র‍্য", "হ্ম", "ঞ্জ", "ত্ত্ব", "ৎ", "ঃ", "ঁ").forEach { required ->
            assertTrue("Missing juktakkhor: $required", glyphs.contains(required))
        }
        assertTrue(JuktakkhorCatalog.allTiles.all { it.phoneticHint.isNotBlank() })
    }

    @Test
    fun pendingVoiceCommitStore_autoInsertsOnExactMatchShowsChipOnMismatchBlocksSensitiveAndExpires() {
        PendingVoiceCommitStore.stage(
            PendingVoiceCommit(
                targetPackageName = "com.example.chat",
                targetFieldId = 101,
                targetInputType = 1,
                createdAtMs = 1_000L,
                text = "আসসালামু আলাইকুম",
            )
        )

        // Password / Sensitive field MUST block and NOT leak
        val blocked = PendingVoiceCommitStore.resolveForField(
            packageName = "com.example.chat",
            fieldId = 101,
            inputType = 129,
            isSensitiveField = true,
            nowMs = 2_000L,
        )
        assertEquals(VoiceCommitResolution.BlockedSensitive, blocked)

        // Different app -> shows 1-tap paste chip instead of blind auto-insert
        val mismatch = PendingVoiceCommitStore.resolveForField(
            packageName = "com.other.app",
            fieldId = 999,
            inputType = 1,
            isSensitiveField = false,
            nowMs = 3_000L,
        )
        assertEquals(VoiceCommitResolution.ShowPasteChip("আসসালামু আলাইকুম"), mismatch)

        // Same app + same field -> auto-inserts and consumes store
        val exact = PendingVoiceCommitStore.resolveForField(
            packageName = "com.example.chat",
            fieldId = 101,
            inputType = 1,
            isSensitiveField = false,
            nowMs = 4_000L,
        )
        assertEquals(VoiceCommitResolution.AutoInsert("আসসালামু আলাইকুম"), exact)
        assertNull(PendingVoiceCommitStore.peekValid(4_100L))

        // TTL expiry (60s)
        PendingVoiceCommitStore.stage(
            PendingVoiceCommit(
                targetPackageName = "com.example.chat",
                targetFieldId = 101,
                targetInputType = 1,
                createdAtMs = 10_000L,
                text = "বাংলাদেশ",
            )
        )
        assertEquals(
            VoiceCommitResolution.None,
            PendingVoiceCommitStore.resolveForField("com.example.chat", 101, 1, false, nowMs = 71_000L),
        )
    }
}
