package io.github.saidur1004.kothakey.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardPrivacyGuardTest {

    @Test
    fun sanitizeAndTruncateUtf8_stripsNullsAndNeverSplitsSurrogatePairs() {
        val withNulls = "Hello\u0000 World\u0000"
        assertEquals("Hello World", ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(withNulls))

        // Each 😀 is 4 bytes UTF-8 (2 UTF-16 code units). With maxUtf8Bytes = 6, only 1 emoji (4 bytes) fits!
        val emojis = "😀😀😀"
        val truncated = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(emojis, maxUtf8Bytes = 6)
        assertEquals("😀", truncated)
        assertFalse(Character.isHighSurrogate(truncated.last()))

        // 8 KB hard cap
        val huge = "A".repeat(12_000)
        val capped = ClipboardPrivacyGuard.sanitizeAndTruncateUtf8(huge)
        assertEquals(ClipboardPrivacyGuard.MAX_CLIP_UTF8_BYTES, capped.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun otpAndSecretHeuristic_skipsOtpsPinsCardsAndTokensButAllowsNormalText() {
        // Must skip
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("482910"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("১২৩৪৫৬"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("Your OTP is 784512"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("আপনার ওটিপি ৪৫৬৭৮৯"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("4532 1234 5678 9010"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("Bearer eyJhbGciOiJIUzI1NiJ9.abc.def"))
        assertTrue(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("ghp_1234567890abcdef"))

        // Must allow normal clips
        assertFalse(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("আমি বাংলায় গান গাই"))
        assertFalse(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("+8801712345678"))
        assertFalse(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("https://github.com/saidur1004/KothaKey"))
        assertFalse(ClipboardPrivacyGuard.looksLikeSensitiveOtpOrSecret("hello@kothakey.io"))
    }

    @Test
    fun detectContentType_classifiesPhoneLinkEmailText() {
        assertEquals(ClipContentType.PHONE, ClipboardPrivacyGuard.detectContentType("+8801712345678"))
        assertEquals(ClipContentType.PHONE, ClipboardPrivacyGuard.detectContentType("০১৭১২-৩৪৫৬৭৮"))
        assertEquals(ClipContentType.LINK, ClipboardPrivacyGuard.detectContentType("https://kothakey.io/docs"))
        assertEquals(ClipContentType.EMAIL, ClipboardPrivacyGuard.detectContentType("user.name@example.com"))
        assertEquals(ClipContentType.TEXT, ClipboardPrivacyGuard.detectContentType("ঢাকা, বাংলাদেশ"))
    }

    @Test
    fun toggleDigitsBengaliAscii_convertsBothDirections() {
        assertEquals("০১৭১২-৩৪৫৬৭৮", ClipboardPrivacyGuard.toggleDigitsBengaliAscii("01712-345678"))
        assertEquals("01712-345678", ClipboardPrivacyGuard.toggleDigitsBengaliAscii("০১৭১২-৩৪৫৬৭৮"))
        assertEquals("টাকা ২৫০", ClipboardPrivacyGuard.toggleDigitsBengaliAscii("টাকা 250"))
        assertEquals("No digits", ClipboardPrivacyGuard.toggleDigitsBengaliAscii("No digits"))
    }
}
