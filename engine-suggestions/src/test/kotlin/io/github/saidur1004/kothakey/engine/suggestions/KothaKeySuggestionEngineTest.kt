package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KothaKeySuggestionEngineTest {

    private val engine = KothaKeySuggestionEngine()

    @Test
    fun casualRomanBangla_resolvesWithoutShiftOrSymbolPages() {
        val cases = listOf(
            "amra" to "আমরা",
            "hothat" to "হঠাৎ",
            "chad" to "চাঁদ",
            "dukkho" to "দুঃখ",
            "brahmonbaria" to "ব্রাহ্মণবাড়িয়া",
            "biggan" to "বিজ্ঞান",
            "shringkhola" to "শৃঙ্খলা",
            "valobashi" to "ভালোবাসি",
            "bhalobashi" to "ভালোবাসি",
            "swadhinota" to "স্বাধীনতা",
            "boigganik" to "বৈজ্ঞানিক",
            "soundorjo" to "সৌন্দর্য",
            "dhonnobad" to "ধন্যবাদ",
        )
        for ((input, rawExpected) in cases) {
            val expected = BanglaUnicodeNormalizer.normalize(rawExpected)
            val suggestions = engine.suggest(input, InputMode.BANGLA_PHONETIC, limit = 4)
            assertTrue(
                "Expected '$expected' in suggestions for '$input', got ${suggestions.map { it.text }}",
                suggestions.any { it.text == expected },
            )
            assertEquals(
                "Expected '$expected' as top suggestion for '$input', got ${suggestions.map { it.text }}",
                expected,
                suggestions.first().text,
            )
        }
    }

    @Test
    fun ambiguousPairs_surfaceBothAlternatives() {
        val valo = engine.suggest("valo", InputMode.BANGLA_PHONETIC, limit = 4).map { it.text }
        assertTrue(valo.contains("ভালো") && valo.contains("ভাল"))

        val kori = engine.suggest("kori", InputMode.BANGLA_PHONETIC, limit = 4).map { it.text }
        assertTrue(
            kori.contains(BanglaUnicodeNormalizer.normalize("করি")) &&
                kori.contains(BanglaUnicodeNormalizer.normalize("কড়ি"))
        )

        val tar = engine.suggest("tar", InputMode.BANGLA_PHONETIC, limit = 4).map { it.text }
        assertTrue(tar.contains("তার") && tar.contains("তাঁর"))

        val poro = engine.suggest("poro", InputMode.BANGLA_PHONETIC, limit = 4).map { it.text }
        assertTrue(
            poro.contains(BanglaUnicodeNormalizer.normalize("পড়ো")) &&
                poro.contains(BanglaUnicodeNormalizer.normalize("পরো"))
        )
    }

    @Test
    fun instantWordToggle_offersEnglishInBanglaModeAndBanglaInEnglishMode() {
        val enInBangla = engine.suggest("hello", InputMode.BANGLA_PHONETIC, limit = 4)
        assertTrue(enInBangla.any { it.text == "hello" && it.kind == SuggestionKind.LANGUAGE_TOGGLE })

        val pdfInBangla = engine.suggest("pdf", InputMode.BANGLA_PHONETIC, limit = 4)
        assertTrue(pdfInBangla.any { it.text == "pdf" && it.isEnglishToggle })

        val amiInEnglish = engine.suggest("ami", InputMode.ENGLISH_QWERTY, limit = 4)
        assertTrue(amiInEnglish.any { it.text == "আমি" && it.kind == SuggestionKind.LANGUAGE_TOGGLE })
    }

    @Test
    fun personalSpellingMemory_boostsPreferredSpellingToTop() {
        val personalEngine = KothaKeySuggestionEngine()
        // Default for "valo" puts "ভালো" first; after recording "ভাল" repeatedly, "ভাল" rises to #1
        assertEquals("ভালো", personalEngine.suggest("valo", InputMode.BANGLA_PHONETIC, limit = 4).first().text)

        repeat(4) { personalEngine.recordSelection("ভাল", InputMode.BANGLA_PHONETIC) }
        assertEquals("ভাল", personalEngine.suggest("valo", InputMode.BANGLA_PHONETIC, limit = 4).first().text)
    }

    @Test
    fun offlineBigrams_predictBanglaAndEnglishNextWords() {
        assertEquals(
            "আলাইকুম",
            engine.suggestNextWord("আসসালামু", InputMode.BANGLA_PHONETIC).first().text,
        )
        val kemonNext = engine.suggestNextWord("কেমন", InputMode.BANGLA_PHONETIC).map { it.text }
        assertTrue(kemonNext.contains("আছেন") && kemonNext.contains("আছো"))

        val valoNext = engine.suggestNextWord("ভালো", InputMode.BANGLA_PHONETIC).map { it.text }
        assertTrue(valoNext.contains("আছি") && valoNext.contains("লাগে"))

        assertEquals(
            "you",
            engine.suggestNextWord("thank", InputMode.ENGLISH_QWERTY).first().text,
        )
    }

    @Test
    fun smartTokenGuard_detectsUrlsEmailsAndMentions() {
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("https://github.com"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("www.example.com"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("user@gmail.com"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("@saidur"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("kothakey.io"))
        assertFalse(SmartTokenGuard.shouldForceRawEnglish("bangla"))
        assertFalse(SmartTokenGuard.shouldForceRawEnglish("a"))

        val urlSuggestions = engine.suggest("https://kothakey.io", InputMode.BANGLA_PHONETIC)
        assertEquals("https://kothakey.io", urlSuggestions.first().text)
        assertTrue(urlSuggestions.first().isEnglishToggle)
    }

    @Test
    fun inlineCalculator_evaluatesArithmeticAndHandlesErrorsSafely() {
        val res = InlineCalculator.evaluateIfExpression("=250*4+100")
        assertNotNull(res)
        assertEquals("1100", res!!.asciiFormatted)
        assertEquals("১১০০", res.bengaliFormatted)

        val parens = InlineCalculator.evaluateIfExpression("=(120+80)/4")
        assertNotNull(parens)
        assertEquals("50", parens!!.asciiFormatted)

        // Division by zero & incomplete expressions return null safely
        assertNull(InlineCalculator.evaluateIfExpression("=10/0"))
        assertNull(InlineCalculator.evaluateIfExpression("=123"))
        assertNull(InlineCalculator.evaluateIfExpression("=10+"))

        val banglaCalcChips = engine.suggest("=250*4+100", InputMode.BANGLA_PHONETIC, limit = 3)
        assertEquals("১১০০", banglaCalcChips[0].text)
        assertEquals("1100", banglaCalcChips[1].text)
    }

    @Test
    fun offlineDateChip_formatsBanglaAndEnglishDatesWithoutJavaTime() {
        val today = LocalDateSnapshot(year = 2026, month = 12, dayOfMonth = 26)
        assertEquals("26 Dec 2026", OfflineDateChipFormatter.formatEnglish(today))
        assertEquals("২৬ ডিসেম্বর ২০২৬", OfflineDateChipFormatter.formatBangla(today))

        val bnChips = engine.suggest("aj", InputMode.BANGLA_PHONETIC, limit = 4, today = today)
        assertTrue(bnChips.any { it.text == "২৬ ডিসেম্বর ২০২৬" && it.kind == SuggestionKind.DATE_CHIP })

        val enChips = engine.suggest("today", InputMode.ENGLISH_QWERTY, limit = 4, today = today)
        assertTrue(enChips.any { it.text == "26 Dec 2026" && it.kind == SuggestionKind.DATE_CHIP })
    }
}
