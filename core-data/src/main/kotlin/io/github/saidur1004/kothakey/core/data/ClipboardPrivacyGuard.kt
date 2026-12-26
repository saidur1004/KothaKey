package io.github.saidur1004.kothakey.core.data

/**
 * Pure-logic Clipboard privacy & safety guard (100% unit-testable on JVM).
 *
 * Enforces:
 * - \u0000 null-char stripping
 * - UTF-16 surrogate-pair-safe 8 KB (8192 UTF-8 byte) truncation (never corrupts emojis)
 * - OTP / PIN / Token / Payment Card heuristic skip for Android 8–12 (alongside Android 13+ EXTRA_IS_SENSITIVE)
 * - Content type detection (PHONE, LINK, EMAIL, TEXT)
 * - 1-tap Bengali (০–৯) <-> ASCII (0–9) digit converter
 */
enum class ClipContentType(val badge: String) {
    PHONE("Phone"),
    LINK("Link"),
    EMAIL("Email"),
    TEXT("Text"),
}

object ClipboardPrivacyGuard {
    const val MAX_CLIP_UTF8_BYTES: Int = 8_192
    const val MAX_CLIP_CAP: Int = 60

    private const val BENGALI_ZERO_CODE = 0x09E6

    /**
     * Strips NUL characters and truncates safely to [maxUtf8Bytes] without EVER splitting
     * a UTF-16 surrogate pair or producing broken emojis.
     */
    fun sanitizeAndTruncateUtf8(raw: CharSequence, maxUtf8Bytes: Int = MAX_CLIP_UTF8_BYTES): String {
        val cleaned = buildString(raw.length.coerceAtMost(maxUtf8Bytes)) {
            for (i in raw.indices) {
                val c = raw[i]
                if (c != '\u0000') append(c)
            }
        }.trim()

        if (cleaned.isEmpty()) return ""
        val sb = StringBuilder(cleaned.length.coerceAtMost(maxUtf8Bytes))
        var usedBytes = 0
        var i = 0
        val n = cleaned.length
        while (i < n) {
            val c = cleaned[i]
            val isSurrogatePair = c in '\uD800'..'\uDBFF' &&
                (i + 1) < n &&
                cleaned[i + 1] in '\uDC00'..'\uDFFF'
            val charUtf8Bytes = when {
                isSurrogatePair -> 4
                c.code <= 0x7F -> 1
                c.code <= 0x7FF -> 2
                else -> 3
            }
            if (usedBytes + charUtf8Bytes > maxUtf8Bytes) break
            sb.append(c)
            if (isSurrogatePair) {
                sb.append(cleaned[i + 1])
                i += 2
            } else {
                i += 1
            }
            usedBytes += charUtf8Bytes
        }
        return sb.toString()
    }

    /**
     * Heuristic detector for OTPs, PINs, bearer/JWT/API tokens, and payment card numbers.
     * Used alongside Android 13+ ClipDescription.EXTRA_IS_SENSITIVE.
     */
    fun looksLikeSensitiveOtpOrSecret(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false

        // 1. Standalone 4–8 digit OTP / PIN (ASCII or Bengali digits)
        val asciiDigits = normalizeDigitsToAscii(trimmed)
        if (asciiDigits.length in 4..8 && asciiDigits.all { it in '0'..'9' }) {
            return true
        }

        // 2. Payment card number (13–19 digits with optional spaces/dashes)
        val strippedCard = asciiDigits.replace(" ", "").replace("-", "")
        if (strippedCard.length in 13..19 && strippedCard.all { it in '0'..'9' } && !trimmed.startsWith("+")) {
            return true
        }

        val lower = trimmed.lowercase()
        // 3. Explicit OTP / verification code / PIN messages with digits
        val hasSensitiveKeyword = lower.contains("otp") ||
            lower.contains("verification code") ||
            lower.contains("security code") ||
            lower.contains("passcode") ||
            lower.contains("pin is") ||
            lower.contains("পিন") ||
            lower.contains("ওটিপি")
        if (hasSensitiveKeyword && asciiDigits.count { it in '0'..'9' } >= 4) {
            return true
        }

        // 4. API keys / JWT / Bearer tokens
        if (lower.startsWith("bearer ") ||
            trimmed.startsWith("eyJ") && trimmed.count { it == '.' } == 2 ||
            trimmed.startsWith("ghp_") ||
            trimmed.startsWith("sk-") ||
            trimmed.startsWith("AIza")
        ) {
            return true
        }

        return false
    }

    fun detectContentType(text: String): ClipContentType {
        val t = text.trim()
        val lower = t.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) {
            return ClipContentType.LINK
        }
        if (t.contains('@') && t.contains('.') && !t.contains(' ') && t.length <= 120) {
            return ClipContentType.EMAIL
        }
        val ascii = normalizeDigitsToAscii(t).replace(" ", "").replace("-", "")
        val phoneCore = ascii.removePrefix("+")
        if (phoneCore.length in 10..15 && phoneCore.all { it in '0'..'9' }) {
            return ClipContentType.PHONE
        }
        return ClipContentType.TEXT
    }

    fun hasAnyDigits(text: String): Boolean =
        text.any { it in '0'..'9' || it in '\u09E6'..'\u09EF' }

    /**
     * Converts ASCII digits -> Bengali digits if ASCII digits dominate, otherwise Bengali -> ASCII.
     */
    fun toggleDigitsBengaliAscii(text: String): String {
        val asciiCount = text.count { it in '0'..'9' }
        val banglaCount = text.count { it in '\u09E6'..'\u09EF' }
        if (asciiCount == 0 && banglaCount == 0) return text
        val toBengali = asciiCount >= banglaCount
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (toBengali && ch in '0'..'9') {
                sb.append((BENGALI_ZERO_CODE + (ch - '0')).toChar())
            } else if (!toBengali && ch in '\u09E6'..'\u09EF') {
                sb.append(('0'.code + (ch.code - BENGALI_ZERO_CODE)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeDigitsToAscii(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '\u09E6'..'\u09EF') {
                sb.append(('0'.code + (ch.code - BENGALI_ZERO_CODE)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
