package io.github.saidur1004.kothakey.engine.phonetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cross-platform Golden Test Vectors for KMP-clean Bangla Unicode normalization.
 * These vectors are pure Kotlin data (no JVM/Android APIs) so Android, Windows,
 * and macOS targets produce identical Unicode output.
 */
class BanglaUnicodeNormalizerTest {

    private data class GoldenVector(val name: String, val input: String, val expected: String)

    private val goldenVectors = listOf(
        GoldenVector("decomposed_yya", "\u09AF\u09BC", "\u09DF"),
        GoldenVector("decomposed_rra", "\u09A1\u09BC", "\u09DC"),
        GoldenVector("decomposed_rha", "\u09A2\u09BC", "\u09DD"),
        GoldenVector("split_o_kar", "\u0995\u09C7\u09BE", "\u0995\u09CB"),
        GoldenVector("split_au_kar", "\u0995\u09C7\u09D7", "\u0995\u09CC"),
        GoldenVector("preserve_ra_ya_phala_zwj", "\u09B0\u200D\u09CD\u09AF\u09BE\u09AE", "\u09B0\u200D\u09CD\u09AF\u09BE\u09AE"),
        GoldenVector("preserve_ref_ya", "\u0995\u09BE\u09B0\u09CD\u09AF", "\u0995\u09BE\u09B0\u09CD\u09AF"),
        GoldenVector("preserve_zwnj_explicit_hasanta", "\u0995\u09CD\u200C\u09B7", "\u0995\u09CD\u200C\u09B7"),
        GoldenVector("khanda_ta_visarga_chandrabindu", "\u0989\u09CE\u09B8\u09AC \u09A6\u09C1\u0983\u0996 \u099A\u09BE\u0981\u09A6", "\u0989\u09CE\u09B8\u09AC \u09A6\u09C1\u0983\u0996 \u099A\u09BE\u0981\u09A6"),
        GoldenVector("empty_and_single", "", ""),
    )

    @Test
    fun normalize_matchesAllGoldenVectors() {
        goldenVectors.forEach { v ->
            assertEquals("Failed vector: ${v.name}", v.expected, BanglaUnicodeNormalizer.normalize(v.input))
        }
    }

    @Test
    fun normalize_foldsDecomposedNuktaCharactersInWord() {
        val decomposed = "\u09AC\u09BE\u0982\u09B2\u09BE\u09AF\u09BC \u09AC\u09A1\u09BC \u0997\u09BE\u09A2\u09BC"
        val expected = "\u09AC\u09BE\u0982\u09B2\u09BE\u09DF \u09AC\u09DC \u0997\u09BE\u09DD" // বাংলায় বড় গাঢ়
        assertEquals(expected, BanglaUnicodeNormalizer.normalize(decomposed))
    }

    @Test
    fun normalize_distinguishesRefYaFromRaYaPhala() {
        assertFalse(BanglaUnicodeNormalizer.isRaYaPhala(BanglaUnicodeNormalizer.REF_YA))
        assertTrue(BanglaUnicodeNormalizer.isRaYaPhala(BanglaUnicodeNormalizer.RA_YA_PHALA))
    }

    @Test
    fun passthroughSession_appendBackspaceAndCommit() {
        val session = PassthroughPhoneticSession()
        assertEquals("ab", session.append('a').let { session.append('b') }.rawBuffer)
        assertEquals("a", session.backspace().rawBuffer)
        val committed = session.commit()
        assertEquals("a", committed.composedText)
        assertFalse(committed.isComposing)
        assertEquals("", session.rawBuffer)
    }
}
