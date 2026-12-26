package io.github.saidur1004.kothakey.engine.phonetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Loads and validates the shared cross-platform Golden Test Vectors JSON resource.
 * Uses a minimal zero-dependency JSON extractor so the exact same dataset can be
 * verified across Android JVM, Windows (mingwX64), and macOS (macosArm64/macosX64).
 */
class GoldenPhoneticVectorsTest {

    private data class GoldenEntry(val category: String, val input: String, val expected: String)

    private fun loadGoldenVectors(): List<GoldenEntry> {
        val stream = requireNotNull(
            javaClass.classLoader.getResourceAsStream("golden_phonetic_vectors.json")
        ) { "golden_phonetic_vectors.json missing from test resources" }
        val rawJson = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val entryRegex = Regex(
            """\{\s*"c"\s*:\s*"([^"]+)"\s*,\s*"in"\s*:\s*"((?:\\.|[^"\\])*)"\s*,\s*"out"\s*:\s*"((?:\\.|[^"\\])*)"\s*\}"""
        )
        return entryRegex.findAll(rawJson).map { match ->
            GoldenEntry(
                category = unescapeJson(match.groupValues[1]),
                input = unescapeJson(match.groupValues[2]),
                expected = unescapeJson(match.groupValues[3]),
            )
        }.toList()
    }

    private fun unescapeJson(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < s.length) {
                            val code = s.substring(i + 2, i + 6).toInt(16)
                            sb.append(code.toChar())
                            i += 6
                        } else {
                            sb.append(s[i]); i++
                        }
                    }
                    else -> { sb.append(s[i + 1]); i += 2 }
                }
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }

    @Test
    fun goldenDataset_containsAtLeast500Vectors() {
        val vectors = loadGoldenVectors()
        assertTrue(
            "Expected at least 500 golden test vectors, found ${vectors.size}",
            vectors.size >= 500,
        )
    }

    @Test
    fun goldenDataset_allVectorsTransliterateExactly() {
        val vectors = loadGoldenVectors()
        val failures = mutableListOf<String>()

        for (entry in vectors) {
            val actual = KothaKeyPhoneticEngine.transliterate(entry.input)
            val expectedNorm = BanglaUnicodeNormalizer.normalize(entry.expected)
            if (actual != expectedNorm) {
                failures += "[${entry.category}] '${entry.input}' -> expected '$expectedNorm' but got '$actual'"
            }
        }

        if (failures.isNotEmpty()) {
            throw AssertionError(
                "${failures.size} golden vector(s) failed out of ${vectors.size}:\n" +
                    failures.take(30).joinToString("\n")
            )
        }
    }

    @Test
    fun transliterate_respectsConvertDigitsFalseFlag() {
        assertEquals("2026", KothaKeyPhoneticEngine.transliterate("2026", convertDigits = false))
        assertEquals("২০২৬", KothaKeyPhoneticEngine.transliterate("2026", convertDigits = true))
        assertEquals("বাংলা 123", KothaKeyPhoneticEngine.transliterate("bangla 123", convertDigits = false))
    }
}
