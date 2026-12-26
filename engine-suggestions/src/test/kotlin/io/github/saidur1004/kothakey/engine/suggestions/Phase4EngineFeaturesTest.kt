package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4EngineFeaturesTest {

    @Test
    fun binaryLexicon_roundTripEncodeDecodePreservesWordsAndRanks() {
        val entries = listOf(
            BinaryLexiconWord("কথাকী", 999, isEnglish = false),
            BinaryLexiconWord("বাংলাদেশ", 980, isEnglish = false),
            BinaryLexiconWord("ব্রাহ্মণবাড়িয়া", 920, isEnglish = false),
            BinaryLexiconWord("kothakey", 995, isEnglish = true),
            BinaryLexiconWord("keyboard", 940, isEnglish = true),
        )

        val encoded = KothaKeyBinaryLexicon.encode(entries)
        val decoded = KothaKeyBinaryLexicon.decode(encoded)
        assertEquals(5, decoded.size)
        assertEquals(BanglaUnicodeNormalizer.normalize("ব্রাহ্মণবাড়িয়া"), decoded[2].word)
        assertEquals(999, decoded[0].frequency)
        assertFalse(decoded[0].isEnglish)
        assertEquals("kothakey", decoded[3].word)
        assertTrue(decoded[3].isEnglish)
    }

    @Test
    fun binaryLexicon_corruptOrTruncatedBytesReturnEmptySafely() {
        assertTrue(KothaKeyBinaryLexicon.decode(byteArrayOf()).isEmpty())
        assertTrue(KothaKeyBinaryLexicon.decode("BAD!".encodeToByteArray()).isEmpty())
        assertTrue(
            KothaKeyBinaryLexicon.decode(
                byteArrayOf('K'.code.toByte(), 'K'.code.toByte(), 'L'.code.toByte(), 'X'.code.toByte(), 99)
            ).isEmpty()
        )
    }

    @Test
    fun suggestionEngine_loadsBinaryLexiconWordsLive() {
        val engine = KothaKeySuggestionEngine()
        val payload = KothaKeyBinaryLexicon.encode(
            listOf(
                BinaryLexiconWord("মুক্তিযুদ্ধ", 995, isEnglish = false),
                BinaryLexiconWord("antigravity", 990, isEnglish = true),
            )
        )
        val loadedCount = engine.loadBinaryLexicon(payload)
        assertEquals(2, loadedCount)

        val bnSuggestions = engine.suggest("muktijuddho", InputMode.BANGLA_PHONETIC, limit = 3)
        assertTrue(bnSuggestions.any { it.text == BanglaUnicodeNormalizer.normalize("মুক্তিযুদ্ধ") })

        val enSuggestions = engine.suggest("antigrav", InputMode.ENGLISH_QWERTY, limit = 3)
        assertTrue(enSuggestions.any { it.text == "antigravity" })
    }

    @Test
    fun banglaSuffixSupport_expandsCommonInflections() {
        val engine = KothaKeySuggestionEngine()
        val cases = listOf(
            "boigulo" to "বইগুলো",
            "manushra" to "মানুষরা",
            "desher" to "দেশের",
            "dhakate" to "ঢাকাতে",
            "kothata" to "কথাটা",
            "bhaloi" to "ভালোই",
        )
        for ((roman, expectedBangla) in cases) {
            val suggestions = engine.suggest(roman, InputMode.BANGLA_PHONETIC, limit = 3)
            val normExpected = BanglaUnicodeNormalizer.normalize(expectedBangla)
            assertTrue(
                "Expected '$normExpected' for '$roman', got ${suggestions.map { it.text }}",
                suggestions.any { it.text == normExpected },
            )
        }
    }

    @Test
    fun offlineEmojiCatalog_supportsBilingualSearchAndGlyphFilter() {
        val smileBangla = OfflineEmojiCatalog.search("হাসি")
        val smileRoman = OfflineEmojiCatalog.search("hashi")
        val smileEnglish = OfflineEmojiCatalog.search("smile")
        assertTrue(smileBangla.contains("😀"))
        assertTrue(smileRoman.contains("😀"))
        assertTrue(smileEnglish.contains("😀"))

        val loveBangla = OfflineEmojiCatalog.search("ভালোবাসা")
        assertTrue(loveBangla.contains("❤️"))

        val bd = OfflineEmojiCatalog.search("দেশ")
        assertTrue(bd.contains("🇧🇩"))

        // Anti-tofu Paint.hasGlyph() filter hook
        val filtered = OfflineEmojiCatalog.search("হাসি", isGlyphSupported = { it != "😀" })
        assertFalse(filtered.contains("😀"))
        assertTrue(filtered.isNotEmpty())

        val recent = OfflineEmojiCatalog.byCategory(EmojiCategory.RECENT, recentGlyphs = listOf("🔥", "🇧🇩"))
        assertEquals(listOf("🔥", "🇧🇩"), recent)
        assertTrue("Expected 500+ curated emojis, got ${OfflineEmojiCatalog.all.size}", OfflineEmojiCatalog.all.size >= 500)
    }
}
