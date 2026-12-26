package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer

/**
 * 100% Pure Kotlin (KMP commonMain-clean) phonetic skeleton normalizer.
 *
 * Bridges casual Bangladeshi Roman typing (no Shift, no symbol pages, optional 'o')
 * to canonical Bangla Unicode dictionary entries:
 * - Folds sh/s/S/Sh -> s, bh/v -> v, ph/f -> f, z/j/jh -> j, c/ch/chh -> c,
 *   t/T/th/Th -> t, d/D/dh/Dh -> d, n/N/ng/Ng/NG -> n, r/R/Rh -> r, k/kh/q -> k, g/gh -> g
 * - Collapses ee/i -> i, oo/u -> u, aa/a -> a, repeated consonants
 * - Produces both a vowel-soft key and a pure consonant skeleton for fast O(1) lookup.
 */
object CasualRomanSkeleton {

    /**
     * Folds casual Roman ASCII input into a compact phonetic skeleton.
     * Example: "bhalobashi" & "valobashi" -> "vlbsi" (consonant+key-vowel form)
     */
    fun romanToPhoneticKey(raw: String): String {
        if (raw.isEmpty()) return ""
        val s = raw.lowercase()
        val sb = StringBuilder(s.length)
        var i = 0
        val n = s.length

        while (i < n) {
            val c = s[i]
            val next = if (i + 1 < n) s[i + 1] else '\u0000'
            val next2 = if (i + 2 < n) s[i + 2] else '\u0000'

            // Skip Avro modifiers/escapes
            if (c == '`' || c == '^' || c == ':' || c == '\'') {
                i++
                continue
            }

            val token: Char = when {
                c == 'r' && next == 'r' && next2 == 'i' -> { i += 3; 'r' }
                c == 'k' && next == 's' && next2 == 'h' -> { i += 3; 'k' }
                c == 'k' && next == 'k' && next2 == 'h' -> { i += 3; 'k' }
                c == 'c' && next == 'c' && next2 == 'h' -> { i += 3; 'c' }
                c == 'c' && next == 'h' && next2 == 'h' -> { i += 3; 'c' }
                c == 'j' && next == 'n' && next2 == 'g' -> { i += 3; 'g' }
                c == 's' && next == 'h' -> { i += 2; 's' }
                c == 'b' && next == 'h' -> { i += 2; 'v' }
                c == 'v' && next == 'h' -> { i += 2; 'v' }
                c == 'p' && next == 'h' -> { i += 2; 'f' }
                c == 'c' && next == 'h' -> { i += 2; 'c' }
                c == 'k' && next == 'h' -> { i += 2; 'k' }
                c == 'g' && next == 'h' -> { i += 2; 'g' }
                c == 'j' && next == 'h' -> { i += 2; 'j' }
                c == 't' && next == 'h' -> { i += 2; 't' }
                c == 'd' && next == 'h' -> { i += 2; 'd' }
                c == 'r' && next == 'h' -> { i += 2; 'r' }
                c == 'n' && next == 'g' -> { i += 2; 'n' }
                c == 'a' && next == 'a' -> { i += 2; 'a' }
                c == 'e' && next == 'e' -> { i += 2; 'i' }
                c == 'o' && next == 'o' -> { i += 2; 'u' }
                c == 'u' && next == 'u' -> { i += 2; 'u' }
                c == 'o' && next == 'i' -> { i += 2; 'i' }
                c == 'o' && next == 'u' -> { i += 2; 'u' }
                c == 'q' -> { i++; 'k' }
                c == 'z' -> { i++; 'j' }
                c == 'w' -> { i++; 'b' }
                c in 'a'..'z' -> { i++; c }
                else -> { i++; '\u0000' }
            }

            if (token != '\u0000') {
                // Drop medial 'o' (inherent vowel in Bangla), keep initial 'o'
                if (token == 'o' && sb.isNotEmpty()) continue
                // Collapse consecutive duplicate folded letters
                if (sb.isEmpty() || sb[sb.length - 1] != token) {
                    sb.append(token)
                }
            }
        }
        return sb.toString()
    }

    /**
     * Consonant-only skeleton (drops vowels a/e/i/o/u/y except leading vowel) for forgiving
     * fuzzy matching like "brahmonbaria" / "brahmanbaria" / "shringkhola" / "srinkhola".
     */
    fun romanToConsonantSkeleton(raw: String): String {
        val key = romanToPhoneticKey(raw)
        if (key.length <= 2) return key
        val sb = StringBuilder(key.length)
        for (i in key.indices) {
            val c = key[i]
            val isVowel = c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u'
            if (i == 0 || !isVowel) {
                if (sb.isEmpty() || sb[sb.length - 1] != c) {
                    sb.append(c)
                }
            }
        }
        return sb.toString()
    }

    /**
     * Projects any normalized Bangla Unicode word into the exact same phonetic key space.
     */
    fun banglaToPhoneticKey(bangla: String): String {
        val norm = BanglaUnicodeNormalizer.normalize(bangla)
        val sb = StringBuilder(norm.length)
        var i = 0
        val n = norm.length

        while (i < n) {
            val c = norm[i]
            val next = if (i + 1 < n) norm[i + 1] else '\u0000'
            val next2 = if (i + 2 < n) norm[i + 2] else '\u0000'

            // Special conjuncts: ক্ষ -> k, জ্ঞ -> g
            if (c == '\u0995' && next == '\u09CD' && next2 == '\u09B7') {
                appendDedup(sb, 'k')
                i += 3
                continue
            }
            if (c == '\u099C' && next == '\u09CD' && next2 == '\u099E') {
                appendDedup(sb, 'g')
                i += 3
                continue
            }

            val mapped: Char = when (c) {
                '\u0985' -> if (sb.isEmpty()) 'o' else '\u0000' // অ
                '\u0986', '\u09BE' -> 'a' // আ, া
                '\u0987', '\u0988', '\u09BF', '\u09C0', '\u0990', '\u09C8' -> 'i' // ই, ঈ, ি, ী, ঐ, ৈ
                '\u0989', '\u098A', '\u09C1', '\u09C2', '\u0994', '\u09CC' -> 'u' // উ, ঊ, ু, ূ, ঔ, ৌ
                '\u098F', '\u09C7' -> 'e' // এ, ে
                '\u0993', '\u09CB' -> if (sb.isEmpty()) 'o' else '\u0000' // ও, ো (optional in casual typing)
                '\u098B', '\u09C3' -> 'r' // ঋ, ৃ
                '\u0995', '\u0996' -> 'k' // ক, খ
                '\u0997', '\u0998' -> 'g' // গ, ঘ
                '\u0999', '\u099E', '\u09A3', '\u09A8', '\u0982' -> 'n' // ঙ, ঞ, ণ, ন, ং
                '\u099A', '\u099B' -> 'c' // চ, ছ
                '\u099C', '\u099D', '\u09AF' -> 'j' // জ, ঝ, য
                '\u099F', '\u09A0', '\u09A4', '\u09A5', '\u09CE' -> 't' // ট, ঠ, ত, থ, ৎ
                '\u09A1', '\u09A2', '\u09A6', '\u09A7' -> 'd' // ড, ঢ, দ, ধ
                '\u09AA' -> 'p' // প
                '\u09AB' -> 'f' // ফ
                '\u09AC' -> 'b' // ব
                '\u09AD' -> 'v' // ভ
                '\u09AE' -> 'm' // ম
                '\u09B0', '\u09DC', '\u09DD' -> 'r' // র, ড়, ঢ়
                '\u09B2' -> 'l' // ল
                '\u09B6', '\u09B7', '\u09B8' -> 's' // শ, ষ, স
                '\u09B9' -> 'h' // হ
                '\u09DF' -> 'y' // য়
                else -> '\u0000' // skip hasanta, ZWJ, ZWNJ, chandrabindu, visarga
            }
            if (mapped != '\u0000') {
                appendDedup(sb, mapped)
            }
            i++
        }
        return sb.toString()
    }

    fun banglaToConsonantSkeleton(bangla: String): String {
        val key = banglaToPhoneticKey(bangla)
        if (key.length <= 2) return key
        val sb = StringBuilder(key.length)
        for (i in key.indices) {
            val c = key[i]
            val isVowel = c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u'
            if (i == 0 || !isVowel) {
                appendDedup(sb, c)
            }
        }
        return sb.toString()
    }

    private fun appendDedup(sb: StringBuilder, ch: Char) {
        if (sb.isEmpty() || sb[sb.length - 1] != ch) {
            sb.append(ch)
        }
    }
}
