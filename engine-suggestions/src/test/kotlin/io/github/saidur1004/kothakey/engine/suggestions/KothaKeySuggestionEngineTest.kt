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
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("example.com/path"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("a.b@c.com"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("localhost:8080"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("192.168.1.1"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("#hashtag"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("file.pdf"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("10:30"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("https://kothakey.io।"))
        assertTrue(SmartTokenGuard.shouldForceRawEnglish("@saidur"))
        assertFalse(SmartTokenGuard.shouldForceRawEnglish("bangla"))
        assertFalse(SmartTokenGuard.shouldForceRawEnglish("a"))

        val urlSuggestions = engine.suggest("https://kothakey.io", InputMode.BANGLA_PHONETIC)
        assertEquals("https://kothakey.io", urlSuggestions.first().text)
        assertTrue(urlSuggestions.first().isEnglishToggle)
    }

    @Test
    fun doubleSpacePolicy_handlesBanglaEnglishUrlSensitiveAndLineStart() {
        // Bangla word -> । 
        assertEquals(
            "। ",
            SmartTokenGuard.resolveDoubleSpacePunctuation(
                enabled = true,
                isSensitiveOrNumericOrUrlField = false,
                activeMode = InputMode.BANGLA_PHONETIC,
                lastCommittedToken = "ভালো",
                lastTokenWasEnglishOrUrlOrDigit = false,
            )
        )
        // Toggled English word in Bangla mode (hello  ) -> . 
        assertEquals(
            ". ",
            SmartTokenGuard.resolveDoubleSpacePunctuation(
                enabled = true,
                isSensitiveOrNumericOrUrlField = false,
                activeMode = InputMode.BANGLA_PHONETIC,
                lastCommittedToken = "hello",
                lastTokenWasEnglishOrUrlOrDigit = true,
            )
        )
        // Disabled on Password / URL / Number fields, after punctuation, after newline, or when toggled off
        assertNull(
            SmartTokenGuard.resolveDoubleSpacePunctuation(true, true, InputMode.BANGLA_PHONETIC, "hello", true)
        )
        assertNull(
            SmartTokenGuard.resolveDoubleSpacePunctuation(false, false, InputMode.BANGLA_PHONETIC, "ভালো", false)
        )
        assertNull(
            SmartTokenGuard.resolveDoubleSpacePunctuation(true, false, InputMode.BANGLA_PHONETIC, "", false)
        )
        assertNull(
            SmartTokenGuard.resolveDoubleSpacePunctuation(true, false, InputMode.BANGLA_PHONETIC, "ভালো।", false)
        )
    }

    @Test
    fun inlineCalculator_evaluatesArithmeticBengaliDigitsAndHandlesErrorsSafely() {
        val res = InlineCalculator.evaluateIfExpression("=250*4+100")
        assertNotNull(res)
        assertEquals("1100", res!!.asciiFormatted)
        assertEquals("১১০০", res.bengaliFormatted)

        // Bengali digits input (=২৫০*৪+১০০ -> 1100 / ১১০০)
        val bnExpr = InlineCalculator.evaluateIfExpression("=২৫০*৪+১০০")
        assertNotNull(bnExpr)
        assertEquals("1100", bnExpr!!.asciiFormatted)
        assertEquals("১১০০", bnExpr.bengaliFormatted)

        // Accurate decimal formatting without 0.30000000000000004
        assertEquals("0.3", InlineCalculator.evaluateIfExpression("=0.1+0.2")!!.asciiFormatted)
        assertEquals("21", InlineCalculator.evaluateIfExpression("=10.5*2")!!.asciiFormatted)
        assertEquals("-2", InlineCalculator.evaluateIfExpression("=-5+3")!!.asciiFormatted)
        assertEquals("2", InlineCalculator.evaluateIfExpression("=100%7")!!.asciiFormatted)
        assertEquals("50", InlineCalculator.evaluateIfExpression("=(120+80)/4")!!.asciiFormatted)

        // Edge / error / overflow / incomplete expressions return null safely
        assertNull(InlineCalculator.evaluateIfExpression("=5/0"))
        assertNull(InlineCalculator.evaluateIfExpression("=2++2"))
        assertNull(InlineCalculator.evaluateIfExpression("=(1+2"))
        assertNull(InlineCalculator.evaluateIfExpression("=123"))
        assertNull(InlineCalculator.evaluateIfExpression("=10+"))
        assertNull(InlineCalculator.evaluateIfExpression("=999999999999999*999999999"))
        assertNull(InlineCalculator.evaluateIfExpression("=" + "1+".repeat(40) + "1"))

        val banglaCalcChips = engine.suggest("=250*4+100", InputMode.BANGLA_PHONETIC, limit = 3)
        assertEquals("১১০০", banglaCalcChips[0].text)
        assertEquals("1100", banglaCalcChips[1].text)
    }

    @Test
    fun offlineDateChip_formatsTodayYesterdayTomorrowAcrossMonthAndLeapYear() {
        val today = LocalDateSnapshot(year = 2026, month = 12, dayOfMonth = 26)
        assertEquals("26 Dec 2026", OfflineDateChipFormatter.formatEnglish(today))
        assertEquals("২৬ ডিসেম্বর ২০২৬", OfflineDateChipFormatter.formatBangla(today))

        // Leap year rollover check: 2024-02-28 + 1 = 2024-02-29, + 2 = 2024-03-01
        val leap = LocalDateSnapshot(2024, 2, 28)
        assertEquals(LocalDateSnapshot(2024, 2, 29), leap.addDays(1))
        assertEquals(LocalDateSnapshot(2024, 3, 1), leap.addDays(2))
        // Year boundary rollback: 2026-01-01 - 1 = 2025-12-31
        assertEquals(LocalDateSnapshot(2025, 12, 31), LocalDateSnapshot(2026, 1, 1).addDays(-1))

        val bnToday = engine.suggest("aj", InputMode.BANGLA_PHONETIC, limit = 4, today = today)
        assertTrue(bnToday.any { it.text == "২৬ ডিসেম্বর ২০২৬" && it.kind == SuggestionKind.DATE_CHIP })

        val bnYesterday = engine.suggest("gotokal", InputMode.BANGLA_PHONETIC, limit = 4, today = today)
        assertTrue(bnYesterday.any { it.text == "২৫ ডিসেম্বর ২০২৬" && it.kind == SuggestionKind.DATE_CHIP })

        val bnTomorrow = engine.suggest("agamikal", InputMode.BANGLA_PHONETIC, limit = 4, today = today)
        assertTrue(bnTomorrow.any { it.text == "২৭ ডিসেম্বর ২০২৬" && it.kind == SuggestionKind.DATE_CHIP })

        val enYesterday = engine.suggest("yesterday", InputMode.ENGLISH_QWERTY, limit = 4, today = today)
        assertTrue(enYesterday.any { it.text == "25 Dec 2026" && it.kind == SuggestionKind.DATE_CHIP })

        val enTomorrow = engine.suggest("tomorrow", InputMode.ENGLISH_QWERTY, limit = 4, today = today)
        assertTrue(enTomorrow.any { it.text == "27 Dec 2026" && it.kind == SuggestionKind.DATE_CHIP })
    }
}
