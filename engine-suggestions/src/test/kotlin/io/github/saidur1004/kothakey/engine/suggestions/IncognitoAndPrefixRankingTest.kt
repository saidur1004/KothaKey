package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncognitoAndPrefixRankingTest {

    @Test
    fun incognitoSuggestions_excludePersonalLearnedWordsButKeepStaticBanglaAndEnglish() {
        val engine = KothaKeySuggestionEngine()
        engine.seedPersonalMemory(
            mapOf(
                "mySecretProjectAlpha" to 25,
                "ভাল" to 25,
            )
        )

        // Normal mode includes learned personal word
        val normalEn = engine.suggest("mySecret", InputMode.ENGLISH_QWERTY, limit = 3, includePersonalMemory = true)
        assertTrue(normalEn.any { it.text.equals("mySecretProjectAlpha", ignoreCase = true) })

        // Incognito mode strictly excludes learned personal word
        val incogEn = engine.suggest("mySecret", InputMode.ENGLISH_QWERTY, limit = 3, includePersonalMemory = false)
        assertFalse(incogEn.any { it.text.equals("mySecretProjectAlpha", ignoreCase = true) })

        // Incognito Bangla still provides static offline Bangla suggestions
        val incogBn = engine.suggest("amra", InputMode.BANGLA_PHONETIC, limit = 3, includePersonalMemory = false)
        assertTrue("Incognito Bangla must still suggest আমরা", incogBn.any { it.text == "আমরা" })
    }

    @Test
    fun casualBanglaPrefix_completesNaturally() {
        val engine = KothaKeySuggestionEngine()
        val items = engine.suggest("valob", InputMode.BANGLA_PHONETIC, limit = 3)
        assertTrue(
            "Expected prefix completion for 'valob', got ${items.map { it.text }}",
            items.any { it.text.startsWith("ভালোবাস") },
        )
    }
}
