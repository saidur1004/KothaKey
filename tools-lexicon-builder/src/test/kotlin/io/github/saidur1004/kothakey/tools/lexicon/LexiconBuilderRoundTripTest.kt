package io.github.saidur1004.kothakey.tools.lexicon

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.suggestions.KothaKeyBinaryLexicon
import io.github.saidur1004.kothakey.engine.suggestions.KothaKeySuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LexiconBuilderRoundTripTest {

    @Test(expected = IllegalArgumentException::class)
    fun validateLicense_rejectsGpl() {
        LexiconBuilderCli.validateLicense("GPL-3.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun validateLicense_rejectsMpl() {
        LexiconBuilderCli.validateLicense("MPL-1.1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun validateLicense_rejectsCcBySa() {
        LexiconBuilderCli.validateLicense("CC-BY-SA")
    }

    @Test
    fun buildAndDecodeRoundTrip_normalizesDeduplicatesAndFeedsEngine() {
        val sampleTsv = sequenceOf(
            "# Seed permissive corpus test",
            "বইমেলা\t950\tbn",
            "বইমেলা\t700\tbn",
            "বাড়\u09BFঘর\t850\tbn", // decomposed ড+় -> canonical ড়
            "কফিহাউস\t800\tbn",
            "typescript\t900\ten",
        )

        val binary = LexiconBuilderCli.buildBinaryFromTsv(sampleTsv, licenseId = "CC0")
        val decoded = KothaKeyBinaryLexicon.decode(binary)

        assertEquals(4, decoded.size)
        assertEquals("বইমেলা", decoded[0].word)
        assertEquals(950, decoded[0].frequency)
        assertTrue(decoded.any { it.word == BanglaUnicodeNormalizer.normalize("বাড়িঘর") })

        // Load directly into KMP-clean KothaKeySuggestionEngine and verify live suggestion!
        val engine = KothaKeySuggestionEngine()
        val loadedCount = engine.loadBinaryLexicon(binary)
        assertEquals(4, loadedCount)

        val bnSuggestions = engine.suggest("boimela", InputMode.BANGLA_PHONETIC, limit = 4)
        assertTrue("Expected 'বইমেলা' in ${bnSuggestions.map { it.text }}", bnSuggestions.any { it.text == "বইমেলা" })

        val enSuggestions = engine.suggest("typescr", InputMode.ENGLISH_QWERTY, limit = 3)
        assertTrue(enSuggestions.any { it.text == "typescript" })
    }
}
