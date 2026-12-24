package io.github.saidur1004.kothakey.engine.phonetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaUnicodeNormalizerTest {

    @Test
    fun normalize_foldsDecomposedNuktaCharacters() {
        val decomposed = "\u09AF\u09BC\u09A1\u09BC\u09A2\u09BC"
        val expected = "\u09DF\u09DC\u09DD" // য়ড়ঢ়
        assertEquals(expected, BanglaUnicodeNormalizer.normalize(decomposed))
    }

    @Test
    fun normalize_preservesZwjForRaYaPhala() {
        val word = BanglaUnicodeNormalizer.RA_YA_PHALA + "\u09BE\u09AE" // র‍্যাম
        val normalized = BanglaUnicodeNormalizer.normalize(word)
        assertTrue(BanglaUnicodeNormalizer.isRaYaPhala(normalized))
        assertTrue(normalized.contains(BanglaUnicodeNormalizer.ZWJ))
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
