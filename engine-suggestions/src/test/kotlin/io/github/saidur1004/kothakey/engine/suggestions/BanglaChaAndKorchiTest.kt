package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.phonetic.KothaKeyPhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaChaAndKorchiTest {

    private val engine = KothaKeySuggestionEngine()

    @Test
    fun shiftCAndCh_produceChhaDirectlyWithShiftHint() {
        assertEquals("ছ", KothaKeyPhoneticEngine.transliterate("C"))
        assertEquals("ছ", KothaKeyPhoneticEngine.transliterate("Ch"))
        assertEquals("ছ", KothaKeyPhoneticEngine.transliterate("chh"))
        assertEquals("ছবি", KothaKeyPhoneticEngine.transliterate("Chobi"))
        assertEquals("চ", KothaKeyPhoneticEngine.transliterate("c"))
        assertEquals("চ", KothaKeyPhoneticEngine.transliterate("ch"))
        assertEquals("ছ", KothaKeyPhoneticEngine.qwertyBanglaShiftedHints["c"])
    }

    @Test
    fun cAndChSuggestions_offerBothChaAndChha() {
        val cItems = engine.suggest("c", InputMode.BANGLA_PHONETIC, limit = 3).map { it.text }
        val chItems = engine.suggest("ch", InputMode.BANGLA_PHONETIC, limit = 3).map { it.text }
        assertTrue("Expected চ & ছ for 'c', got $cItems", cItems.contains("চ") && cItems.contains("ছ"))
        assertTrue("Expected চ & ছ for 'ch', got $chItems", chItems.contains("চ") && chItems.contains("ছ"))
    }

    @Test
    fun casualBanglaVerbs_rankNaturalFormFirstAndAutoCommitWithoutReph() {
        val expectations = mapOf(
            "korchi" to "করছি",
            "korchhi" to "করছি",
            "korsi" to "করছি",
            "kortechi" to "করতেছি",
            "kortechhi" to "করতেছি",
            "kortesi" to "করতেছি",
            "korte" to "করতে",
            "porchi" to "পড়ছি",
            "bolchi" to "বলছি",
            "dekhsi" to "দেখছি",
            "dhorchi" to "ধরছি",
            "shunchi" to "শুনছি",
            "bujhsi" to "বুঝছি",
            "likhchi" to "লিখছি",
            "parchi" to "পারছি",
            "hocche" to "হচ্ছে",
            "jacchi" to "যাচ্ছি",
            "aschi" to "আসছি",
        )
        for ((roman, expected) in expectations) {
            val normalizedExpected = BanglaUnicodeNormalizer.normalize(expected)
            val top = engine.suggest(roman, InputMode.BANGLA_PHONETIC, limit = 3).firstOrNull()?.text
            assertEquals("Top suggestion mismatch for '$roman'", normalizedExpected, top)
            assertEquals("Auto-commit mismatch for '$roman'", normalizedExpected, engine.resolveAutoCommit(roman, InputMode.BANGLA_PHONETIC))
        }
    }

    @Test
    fun canonicalAvroRephWords_neverAutoOverride() {
        listOf("dhormo", "kormo", "sUrzo", "torko", "korta", "kortobyo", "barta", "porbot").forEach { word ->
            assertNull("Expected NO auto-commit override for canonical Avro word '$word'", engine.resolveAutoCommit(word, InputMode.BANGLA_PHONETIC))
        }
        assertEquals("ধর্ম", KothaKeyPhoneticEngine.transliterate("dhormo"))
        assertEquals("কর্ম", KothaKeyPhoneticEngine.transliterate("kormo"))
        assertEquals("সূর্য", KothaKeyPhoneticEngine.transliterate("sUrzo"))
        assertEquals("কর্তব্য", KothaKeyPhoneticEngine.transliterate("kortobyo"))
    }
}
