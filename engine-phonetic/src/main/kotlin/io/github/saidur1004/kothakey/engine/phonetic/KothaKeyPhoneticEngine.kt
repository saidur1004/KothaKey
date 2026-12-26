package io.github.saidur1004.kothakey.engine.phonetic

/**
 * Clean-room Avro-compatible Bangla Phonetic Engine (100% Pure Kotlin, KMP commonMain-clean).
 *
 * Features:
 * - Zero JVM/Android-exclusive APIs and zero regex allocations.
 * - O(1) first-char bucket dispatch + deterministic longest-match rule selection.
 * - Prefix & suffix context evaluation (vowel, consonant, digit, boundary/punctuation, exact).
 * - Automatic consonant-consonant hasanta (্) joining, inherent 'o' separation,
 *   rZ -> র‍্য (Ra+ZWJ+Hasanta+Ya) vs rz/ry -> র্য (Ref+Ya), and canonical NFC output.
 */
object KothaKeyPhoneticEngine {

    private const val BENGALI_ZERO_CODE: Int = 0x09E6

    const val SPEC_VERSION: String = PhoneticRuleTable.SPEC_VERSION

    val qwertyBanglaHints: Map<String, String>
        get() = PhoneticRuleTable.qwertyBanglaHints

    val qwertyBanglaShiftedHints: Map<String, String>
        get() = PhoneticRuleTable.qwertyBanglaShiftedHints

    /**
     * Transliterates an ASCII phonetic string into normalized Bangla Unicode text.
     *
     * @param rawInput ASCII phonetic string (e.g., "ami banglay gan gai").
     * @param convertDigits When true, converts ASCII digits '0'..'9' to Bengali digits '০'..'৯'.
     */
    fun transliterate(rawInput: String, convertDigits: Boolean = true): String {
        if (rawInput.isEmpty()) return ""

        val text = PhoneticCharacterClass.normalizeAsciiCase(rawInput)
        val n = text.length
        val out = StringBuilder(n * 2)

        var idx = 0
        var prevCategory = TokenCategory.NONE
        var prevRawChar: Char? = null

        while (idx < n) {
            val ch = text[idx]

            // Fast path: digits
            if (PhoneticCharacterClass.isAsciiDigit(ch)) {
                if (convertDigits) {
                    out.append((BENGALI_ZERO_CODE + (ch - '0')).toChar())
                } else {
                    out.append(ch)
                }
                prevCategory = TokenCategory.DIGIT
                prevRawChar = ch
                idx++
                continue
            }

            // Fast path: non-ASCII characters (already Bangla / emoji / symbols) pass through
            val code = ch.code
            if (code >= 128) {
                out.append(ch)
                prevCategory = TokenCategory.PUNCTUATION
                prevRawChar = ch
                idx++
                continue
            }

            // Lookup longest matching pattern from pre-indexed bucket
            val bucket = PhoneticRuleTable.bucketsByFirstChar[code]
            var matched: PhoneticPattern? = null
            for (b in bucket.indices) {
                val candidate = bucket[b]
                if (matchesAt(text, idx, candidate.find)) {
                    matched = candidate
                    break
                }
            }

            if (matched == null) {
                out.append(ch)
                prevCategory = TokenCategory.PUNCTUATION
                prevRawChar = ch
                idx++
                continue
            }

            val endIdx = idx + matched.find.length
            val nextRawChar: Char? = if (endIdx < n) text[endIdx] else null

            // Evaluate context branches in declaration order
            var resolvedOutput = matched.defaultOutput
            var resolvedCategory = matched.defaultCategory
            var joinsPrevConsonant = matched.defaultJoinsPreviousConsonant

            for (b in matched.branches.indices) {
                val branch = matched.branches[b]
                if (matchesAllConditions(branch.conditions, prevCategory, prevRawChar, nextRawChar, text, idx, endIdx)) {
                    resolvedOutput = branch.output
                    resolvedCategory = branch.category
                    joinsPrevConsonant = branch.joinsPreviousConsonant
                    break
                }
            }

            // Insert hasanta (্) automatically when joining two adjacent consonants
            if (prevCategory == TokenCategory.CONSONANT &&
                resolvedCategory == TokenCategory.CONSONANT &&
                joinsPrevConsonant
            ) {
                out.append(BanglaUnicodeNormalizer.HASANTA)
            }

            out.append(resolvedOutput)
            prevCategory = resolvedCategory
            prevRawChar = text[endIdx - 1]
            idx = endIdx
        }

        return BanglaUnicodeNormalizer.normalize(out.toString())
    }

    /**
     * Returns true if [ch] can participate inside a Bangla phonetic composing word.
     */
    fun isPhoneticWordChar(ch: Char): Boolean {
        return PhoneticCharacterClass.isAsciiLetter(ch) ||
            ch == '^' ||
            ch == '`' ||
            ch == ':'
    }

    private fun matchesAt(text: String, offset: Int, pattern: String): Boolean {
        val pLen = pattern.length
        if (offset + pLen > text.length) return false
        for (i in 0 until pLen) {
            if (text[offset + i] != pattern[i]) return false
        }
        return true
    }

    private fun matchesAllConditions(
        conditions: List<ContextRule>,
        prevCategory: TokenCategory,
        prevRawChar: Char?,
        nextRawChar: Char?,
        text: String,
        startIdx: Int,
        endIdx: Int,
    ): Boolean {
        for (i in conditions.indices) {
            if (!matchesCondition(conditions[i], prevCategory, prevRawChar, nextRawChar, text, startIdx, endIdx)) {
                return false
            }
        }
        return true
    }

    private fun matchesCondition(
        rule: ContextRule,
        prevCategory: TokenCategory,
        prevRawChar: Char?,
        nextRawChar: Char?,
        text: String,
        startIdx: Int,
        endIdx: Int,
    ): Boolean {
        return when (rule.scope) {
            ContextScope.PREFIX -> when (rule.matcher) {
                ContextMatcher.IS_CONSONANT -> prevCategory == TokenCategory.CONSONANT
                ContextMatcher.NOT_CONSONANT -> prevCategory != TokenCategory.CONSONANT
                ContextMatcher.IS_VOWEL -> prevCategory == TokenCategory.VOWEL
                ContextMatcher.NOT_VOWEL -> prevCategory != TokenCategory.VOWEL
                ContextMatcher.IS_DIGIT -> prevCategory == TokenCategory.DIGIT
                ContextMatcher.NOT_DIGIT -> prevCategory != TokenCategory.DIGIT
                ContextMatcher.IS_PUNCT_OR_BOUNDARY ->
                    prevCategory == TokenCategory.NONE ||
                        prevCategory == TokenCategory.PUNCTUATION ||
                        prevCategory == TokenCategory.BREAK
                ContextMatcher.NOT_PUNCT_OR_BOUNDARY ->
                    prevCategory != TokenCategory.NONE &&
                        prevCategory != TokenCategory.PUNCTUATION &&
                        prevCategory != TokenCategory.BREAK
                ContextMatcher.EXACT -> {
                    val v = rule.exactValue
                    val s = startIdx - v.length
                    s >= 0 && matchesAt(text, s, v)
                }
                ContextMatcher.NOT_EXACT -> {
                    val v = rule.exactValue
                    val s = startIdx - v.length
                    !(s >= 0 && matchesAt(text, s, v))
                }
            }

            ContextScope.SUFFIX -> when (rule.matcher) {
                ContextMatcher.IS_VOWEL -> nextRawChar != null && PhoneticCharacterClass.isAsciiVowel(nextRawChar)
                ContextMatcher.NOT_VOWEL -> nextRawChar == null || !PhoneticCharacterClass.isAsciiVowel(nextRawChar)
                ContextMatcher.IS_CONSONANT -> nextRawChar != null && PhoneticCharacterClass.isAsciiConsonant(nextRawChar)
                ContextMatcher.NOT_CONSONANT -> nextRawChar == null || !PhoneticCharacterClass.isAsciiConsonant(nextRawChar)
                ContextMatcher.IS_DIGIT -> nextRawChar != null && PhoneticCharacterClass.isAsciiDigit(nextRawChar)
                ContextMatcher.NOT_DIGIT -> nextRawChar == null || !PhoneticCharacterClass.isAsciiDigit(nextRawChar)
                ContextMatcher.IS_PUNCT_OR_BOUNDARY ->
                    nextRawChar == null || PhoneticCharacterClass.isBoundaryOrPunct(nextRawChar)
                ContextMatcher.NOT_PUNCT_OR_BOUNDARY ->
                    nextRawChar != null && !PhoneticCharacterClass.isBoundaryOrPunct(nextRawChar)
                ContextMatcher.EXACT -> matchesAt(text, endIdx, rule.exactValue)
                ContextMatcher.NOT_EXACT -> !matchesAt(text, endIdx, rule.exactValue)
            }
        }
    }
}
