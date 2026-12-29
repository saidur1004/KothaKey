package io.github.saidur1004.kothakey.engine.phonetic

/**
 * Clean-room Avro-compatible Bangla phonetic rule definitions (100% Pure Kotlin, KMP-clean).
 *
 * Authored from first principles of Bengali phonology and standard phonetic typing conventions.
 * Uses deterministic longest-match prefix-bucket indexing with explicit context predicates
 * (no JVM regexes, no external code copied).
 */
internal enum class TokenCategory {
    NONE,
    CONSONANT,
    VOWEL,
    SILENT_O,
    MODIFIER,
    DIGIT,
    PUNCTUATION,
    BREAK,
}

internal enum class ContextScope {
    PREFIX,
    SUFFIX,
}

internal enum class ContextMatcher {
    IS_VOWEL,
    NOT_VOWEL,
    IS_CONSONANT,
    NOT_CONSONANT,
    IS_PUNCT_OR_BOUNDARY,
    NOT_PUNCT_OR_BOUNDARY,
    IS_DIGIT,
    NOT_DIGIT,
    EXACT,
    NOT_EXACT,
}

internal data class ContextRule(
    val scope: ContextScope,
    val matcher: ContextMatcher,
    val exactValue: String = "",
)

internal data class PhoneticRuleBranch(
    val conditions: List<ContextRule>,
    val output: String,
    val category: TokenCategory,
    val joinsPreviousConsonant: Boolean = false,
)

internal data class PhoneticPattern(
    val find: String,
    val defaultOutput: String,
    val defaultCategory: TokenCategory,
    val defaultJoinsPreviousConsonant: Boolean = false,
    val branches: List<PhoneticRuleBranch> = emptyList(),
)

internal object PhoneticCharacterClass {
    private const val CASE_SENSITIVE = "OIUTDNSRZYGC"
    private const val VOWELS = "aeiouAEIOU"
    private const val CONSONANTS = "bcdfghjklmnpqrstvwxyzBCDFGHJKLMNPQRSTVWXYZ"

    fun isAsciiVowel(c: Char): Boolean = c in VOWELS

    fun isAsciiConsonant(c: Char): Boolean = c in CONSONANTS

    fun isAsciiDigit(c: Char): Boolean = c in '0'..'9'

    fun isAsciiLetter(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z'

    fun isBoundaryOrPunct(c: Char): Boolean = !isAsciiLetter(c) && !isAsciiDigit(c)

    /**
     * Normalizes case strictly for phonetic parsing:
     * preserves case-sensitive Bangla keys (O, I, U, T, D, N, S, R, Z, Y, and G only after N),
     * while folding all other uppercase letters to lowercase.
     */
    fun normalizeAsciiCase(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            val c = input[i]
            if (c in 'A'..'Z') {
                when {
                    c == 'G' -> {
                        val prev = if (i > 0) input[i - 1] else '\u0000'
                        sb.append(if (prev == 'N') 'G' else 'g')
                    }
                    c in CASE_SENSITIVE -> sb.append(c)
                    else -> sb.append(c.lowercaseChar())
                }
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }
}

internal object PhoneticRuleTable {
    const val SPEC_VERSION: String = "kothakey-avro-cleanroom-v1.0"

    /**
     * Primary QWERTY key hints displayed optionally in Bangla Phonetic mode.
     */
    val qwertyBanglaHints: Map<String, String> = mapOf(
        "q" to "ক", "w" to "ও", "e" to "এ", "r" to "র", "t" to "ত",
        "y" to "য়", "u" to "উ", "i" to "ই", "o" to "অ", "p" to "প",
        "a" to "আ", "s" to "স", "d" to "দ", "f" to "ফ", "g" to "গ",
        "h" to "হ", "j" to "জ", "k" to "ক", "l" to "ল",
        "z" to "য", "x" to "ক্স", "c" to "চ", "v" to "ভ", "b" to "ব",
        "n" to "ন", "m" to "ম",
    )

    val qwertyBanglaShiftedHints: Map<String, String> = mapOf(
        "t" to "ট", "d" to "ড", "n" to "ণ", "s" to "ষ", "r" to "ড়",
        "o" to "ও", "i" to "ঈ", "u" to "ঊ", "z" to "্য", "y" to "য়",
        "g" to "ঞ", "c" to "ছ",
    )

    val allPatterns: List<PhoneticPattern> = listOf(
        // --- 4-character rules ---
        PhoneticPattern(
            find = "nchh",
            defaultOutput = "\u099E\u09CD\u099B", // ঞ্ছ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),

        // --- 3-character rules ---
        PhoneticPattern(
            find = "rri",
            defaultOutput = "\u098B", // ঋ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C3", // ৃ
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "kSh",
            defaultOutput = "\u0995\u09CD\u09B7", // ক্ষ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "kkh",
            defaultOutput = "\u0995\u09CD\u09B7", // ক্ষ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "cch",
            defaultOutput = "\u099A\u09CD\u099B", // চ্ছ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "jNG",
            defaultOutput = "\u099C\u09CD\u099E", // জ্ঞ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "chh",
            defaultOutput = "\u099B", // ছ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "nch",
            defaultOutput = "\u099E\u09CD\u099A", // ঞ্চ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "njh",
            defaultOutput = "\u099E\u09CD\u099D", // ঞ্ঝ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "...",
            defaultOutput = "...",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),

        // --- 2-character special sequences & conjuncts ---
        PhoneticPattern(
            find = "rZ",
            defaultOutput = BanglaUnicodeNormalizer.RA_YA_PHALA, // র‍্য (Ra + ZWJ + Hasanta + Ya)
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "t`",
            defaultOutput = "\u09CE", // ৎ (Khanda Ta)
            defaultCategory = TokenCategory.MODIFIER,
            defaultJoinsPreviousConsonant = false,
        ),
        PhoneticPattern(
            find = "aZ",
            defaultOutput = "\u0985\u09CD\u09AF\u09BE", // অ্যা
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09CD\u09AF\u09BE", // ্যা
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "OI",
            defaultOutput = "\u0990", // ঐ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C8", // ৈ
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "OU",
            defaultOutput = "\u0994", // ঔ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09CC", // ৌ
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "aa",
            defaultOutput = "\u0986", // আ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09BE", // া
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "ee",
            defaultOutput = "\u0988", // ঈ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C0", // ী
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "uu",
            defaultOutput = "\u098A", // ঊ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C2", // ূ
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "oo",
            defaultOutput = "\u0989", // উ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C1", // ু
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "NG",
            defaultOutput = "\u099E", // ঞ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Ng",
            defaultOutput = "\u0999", // ঙ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "ng",
            defaultOutput = "\u0982", // ং (Anusvara)
            defaultCategory = TokenCategory.MODIFIER,
            defaultJoinsPreviousConsonant = false,
        ),
        PhoneticPattern(
            find = "nc",
            defaultOutput = "\u099E\u09CD\u099A", // ঞ্চ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "nj",
            defaultOutput = "\u099E\u09CD\u099C", // ঞ্জ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "kh",
            defaultOutput = "\u0996", // খ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "gh",
            defaultOutput = "\u0998", // ঘ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Ch",
            defaultOutput = "\u099B", // ছ (easy Shift+C + h)
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "ch",
            defaultOutput = "\u099A", // চ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "jh",
            defaultOutput = "\u099D", // ঝ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Th",
            defaultOutput = "\u09A0", // ঠ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Dh",
            defaultOutput = "\u09A2", // ঢ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "th",
            defaultOutput = "\u09A5", // থ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "dh",
            defaultOutput = "\u09A7", // ধ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "ph",
            defaultOutput = "\u09AB", // ফ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "bh",
            defaultOutput = "\u09AD", // ভ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "vh",
            defaultOutput = "\u09AD", // ভ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "sh",
            defaultOutput = "\u09B6", // শ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Sh",
            defaultOutput = "\u09B7", // ষ
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "Rh",
            defaultOutput = "\u09DD", // ঢ়
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "rr",
            defaultOutput = "\u09B0\u09CD", // র্ (explicit Ref)
            defaultCategory = TokenCategory.BREAK, // already emitted hasanta, next consonant appends cleanly
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.SUFFIX, ContextMatcher.IS_VOWEL)),
                    output = "\u09B0\u09CD\u09B0", // র্র
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = true,
                ),
            ),
        ),
        PhoneticPattern(
            find = ",,",
            defaultOutput = "\u09CD", // ্ (explicit Hasanta)
            defaultCategory = TokenCategory.BREAK,
        ),
        PhoneticPattern(
            find = "..",
            defaultOutput = ".",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),
        PhoneticPattern(
            find = ".`",
            defaultOutput = ".",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),
        PhoneticPattern(
            find = ":`",
            defaultOutput = ":",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),
        PhoneticPattern(
            find = "^`",
            defaultOutput = "^",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),
        PhoneticPattern(
            find = "``",
            defaultOutput = "`",
            defaultCategory = TokenCategory.PUNCTUATION,
        ),

        // --- 1-character Vowels ---
        PhoneticPattern(
            find = "a",
            defaultOutput = "\u0986", // আ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09BE", // া
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "i",
            defaultOutput = "\u0987", // ই
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09BF", // ি
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "I",
            defaultOutput = "\u0988", // ঈ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C0", // ী
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "u",
            defaultOutput = "\u0989", // উ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C1", // ু
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "U",
            defaultOutput = "\u098A", // ঊ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C2", // ূ
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "e",
            defaultOutput = "\u098F", // এ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09C7", // ে
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "O",
            defaultOutput = "\u0993", // ও
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09CB", // ো
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),
        PhoneticPattern(
            find = "o",
            defaultOutput = "\u0985", // অ
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                // After a consonant: inherent vowel 'অ' -> outputs nothing & breaks cluster
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "",
                    category = TokenCategory.SILENT_O,
                ),
                // After another vowel (jao -> যাও, khao -> খাও, deo -> দেও): outputs ও
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_VOWEL)),
                    output = "\u0993", // ও
                    category = TokenCategory.VOWEL,
                ),
            ),
        ),

        // --- 1-character Consonants ---
        PhoneticPattern("k", "\u0995", TokenCategory.CONSONANT, true), // ক
        PhoneticPattern("q", "\u0995", TokenCategory.CONSONANT, true), // ক
        PhoneticPattern("g", "\u0997", TokenCategory.CONSONANT, true), // গ
        PhoneticPattern("C", "\u099B", TokenCategory.CONSONANT, true), // ছ (easy Shift+C)
        PhoneticPattern("c", "\u099A", TokenCategory.CONSONANT, true), // চ
        PhoneticPattern("j", "\u099C", TokenCategory.CONSONANT, true), // জ
        PhoneticPattern("T", "\u099F", TokenCategory.CONSONANT, true), // ট
        PhoneticPattern("D", "\u09A1", TokenCategory.CONSONANT, true), // ড
        PhoneticPattern("N", "\u09A3", TokenCategory.CONSONANT, true), // ণ
        PhoneticPattern("t", "\u09A4", TokenCategory.CONSONANT, true), // ত
        PhoneticPattern("d", "\u09A6", TokenCategory.CONSONANT, true), // দ
        PhoneticPattern("n", "\u09A8", TokenCategory.CONSONANT, true), // ন
        PhoneticPattern("p", "\u09AA", TokenCategory.CONSONANT, true), // প
        PhoneticPattern("f", "\u09AB", TokenCategory.CONSONANT, true), // ফ
        PhoneticPattern("b", "\u09AC", TokenCategory.CONSONANT, true), // ব
        PhoneticPattern("v", "\u09AD", TokenCategory.CONSONANT, true), // ভ
        PhoneticPattern("m", "\u09AE", TokenCategory.CONSONANT, true), // ম
        PhoneticPattern("z", "\u09AF", TokenCategory.CONSONANT, true), // য
        PhoneticPattern("r", "\u09B0", TokenCategory.CONSONANT, true), // র
        PhoneticPattern("l", "\u09B2", TokenCategory.CONSONANT, true), // ল
        PhoneticPattern("S", "\u09B7", TokenCategory.CONSONANT, true), // ষ
        PhoneticPattern("s", "\u09B8", TokenCategory.CONSONANT, true), // স
        PhoneticPattern("h", "\u09B9", TokenCategory.CONSONANT, true), // হ
        PhoneticPattern("R", "\u09DC", TokenCategory.CONSONANT, true), // ড়
        PhoneticPattern("Y", "\u09DF", TokenCategory.CONSONANT, false), // য়

        // Contextual consonants: w (ব-ফলা / ও / ওয়), y (য-ফলা / য় / ইয়), Z (য-ফলা / য), x (ক্স / এক্স)
        PhoneticPattern(
            find = "w",
            defaultOutput = "\u0993", // ও
            defaultCategory = TokenCategory.VOWEL,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09AC", // ব (joined via hasanta -> ব-ফলা)
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = true,
                ),
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.SUFFIX, ContextMatcher.IS_VOWEL)),
                    output = "\u0993\u09DF", // ওয় (hawa -> হাওয়া, dewa -> দেওয়া)
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = false,
                ),
            ),
        ),
        PhoneticPattern(
            find = "y",
            defaultOutput = "\u09DF", // য়
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = false,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_CONSONANT)),
                    output = "\u09AF", // য (joined via hasanta -> য-ফলা, e.g., protyek, uddeshyo, sUryo)
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = true,
                ),
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_PUNCT_OR_BOUNDARY)),
                    output = "\u0987\u09DF", // ইয়
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = false,
                ),
            ),
        ),
        PhoneticPattern(
            find = "Z",
            defaultOutput = "\u09AF", // য
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
        ),
        PhoneticPattern(
            find = "x",
            defaultOutput = "\u0995\u09CD\u09B8", // ক্স
            defaultCategory = TokenCategory.CONSONANT,
            defaultJoinsPreviousConsonant = true,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(ContextRule(ContextScope.PREFIX, ContextMatcher.IS_PUNCT_OR_BOUNDARY)),
                    output = "\u098F\u0995\u09CD\u09B8", // এক্স
                    category = TokenCategory.CONSONANT,
                    joinsPreviousConsonant = false,
                ),
            ),
        ),

        // --- Special Modifiers & Bangla Punctuation ---
        PhoneticPattern(
            find = "^",
            defaultOutput = "\u0981", // ঁ (Chandrabindu)
            defaultCategory = TokenCategory.MODIFIER,
        ),
        PhoneticPattern(
            find = ":",
            defaultOutput = ":",
            defaultCategory = TokenCategory.PUNCTUATION,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(
                        ContextRule(ContextScope.PREFIX, ContextMatcher.NOT_PUNCT_OR_BOUNDARY),
                        ContextRule(ContextScope.PREFIX, ContextMatcher.NOT_DIGIT),
                    ),
                    output = "\u0983", // ঃ (Visarga after Bangla letters; keeps 10:30 as ১০:৩০)
                    category = TokenCategory.MODIFIER,
                ),
            ),
        ),
        PhoneticPattern(
            find = ".",
            defaultOutput = "\u0964", // । (Dari)
            defaultCategory = TokenCategory.PUNCTUATION,
            branches = listOf(
                PhoneticRuleBranch(
                    conditions = listOf(
                        ContextRule(ContextScope.PREFIX, ContextMatcher.IS_DIGIT),
                        ContextRule(ContextScope.SUFFIX, ContextMatcher.IS_DIGIT),
                    ),
                    output = ".", // decimal point inside numbers (e.g. 3.14 -> ৩.১৪)
                    category = TokenCategory.PUNCTUATION,
                ),
            ),
        ),
        PhoneticPattern(
            find = "$",
            defaultOutput = "\u09F3", // ৳ (Taka)
            defaultCategory = TokenCategory.PUNCTUATION,
        ),
        PhoneticPattern(
            find = "`",
            defaultOutput = "", // silent join-breaker / escape
            defaultCategory = TokenCategory.BREAK,
        ),
    )

    /**
     * Pre-indexed ASCII dispatch table (0..127), each bucket sorted strictly longest-first.
     * Guarantees O(1) bucket selection and <0.05ms average per-keystroke parsing.
     */
    val bucketsByFirstChar: Array<List<PhoneticPattern>> = Array(128) { code ->
        val ch = code.toChar()
        allPatterns
            .filter { it.find.isNotEmpty() && it.find[0] == ch }
            .sortedByDescending { it.find.length }
    }
}
