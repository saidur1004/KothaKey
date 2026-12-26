package io.github.saidur1004.kothakey.engine.phonetic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneticSessionAndBackspaceTest {

    @Test
    fun avroSession_incrementalTypingAndSmartPhoneticBackspace() {
        val session = AvroPhoneticSession()

        // Type "bhalO" -> "ভালো"
        "bhalO".forEach { session.append(it) }
        assertEquals("bhalO", session.rawBuffer)
        assertEquals("ভালো", session.composedText)
        assertTrue(session.isComposing)

        // Smart phonetic backspace pops 'O' -> "bhal" -> "ভাল"
        val afterBs1 = session.backspace()
        assertEquals("bhal", afterBs1.rawBuffer)
        assertEquals("ভাল", afterBs1.composedText)
        assertTrue(afterBs1.isComposing)

        // Commit stores raw <-> Bangla WordTogglePair for Phase 3 Instant Word Toggle
        val committed = session.commit()
        assertEquals("ভাল", committed.composedText)
        assertFalse(committed.isComposing)
        assertFalse(session.isComposing)
        assertNotNull(session.lastCommittedPair)
        assertEquals("bhal", session.lastCommittedPair!!.rawRoman)
        assertEquals("ভাল", session.lastCommittedPair!!.banglaText)
    }

    @Test
    fun avroSession_smartBackspaceUnwindsRaYaPhalaCleanly() {
        val session = AvroPhoneticSession()
        "rZam".forEach { session.append(it) }
        assertEquals("র\u200D্যাম", session.composedText)

        assertEquals("র\u200D্যা", session.backspace().composedText)
        assertEquals("র\u200D্য", session.backspace().composedText)
        assertEquals("র", session.backspace().composedText)
        val empty = session.backspace()
        assertEquals("", empty.composedText)
        assertFalse(empty.isComposing)
    }

    @Test
    fun graphemeSplitter_deletesCommittedTextWithoutLeavingOrphanJoiners() {
        // র‍্য -> deletes ZWJ + Hasanta + Ya (3 chars), leaving clean র
        val raYaPhala = BanglaUnicodeNormalizer.RA_YA_PHALA
        assertEquals(3, BanglaGraphemeSplitter.lastDeleteUnitLength(raYaPhala))

        // Emoji surrogate pair -> 2 UTF-16 code units
        val emoji = "\uD83D\uDE00"
        assertEquals(2, BanglaGraphemeSplitter.lastDeleteUnitLength("হ্যালো $emoji"))

        // Explicit Hasanta + ZWNJ -> deletes both (2 chars)
        assertEquals(2, BanglaGraphemeSplitter.lastDeleteUnitLength("ক\u09CD\u200C"))

        // Regular vowel kar -> deletes 1 char (ভালো -> ভাল)
        assertEquals(1, BanglaGraphemeSplitter.lastDeleteUnitLength("ভালো"))

        // Empty -> 0
        assertEquals(0, BanglaGraphemeSplitter.lastDeleteUnitLength(""))
    }

    @Test
    fun normalizer_handlesCombiningOrderAndSplitVowelEdgeCases() {
        // Malformed combining order: য + ্ + ় -> য় + ্
        assertEquals("\u09DF\u09CD", BanglaUnicodeNormalizer.normalize("\u09AF\u09CD\u09BC"))
        // Malformed combining order: ড + ্ + ় -> ড় + ্
        assertEquals("\u09DC\u09CD", BanglaUnicodeNormalizer.normalize("\u09A1\u09CD\u09BC"))
        // Reversed split vowel sign: া + ে -> ো and ৗ + ে -> ৌ
        assertEquals("\u0995\u09CB", BanglaUnicodeNormalizer.normalize("\u0995\u09BE\u09C7"))
        assertEquals("\u0995\u09CC", BanglaUnicodeNormalizer.normalize("\u0995\u09D7\u09C7"))
    }
}
