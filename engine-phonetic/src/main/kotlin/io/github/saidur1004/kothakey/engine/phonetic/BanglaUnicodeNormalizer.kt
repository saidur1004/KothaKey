package io.github.saidur1004.kothakey.engine.phonetic

/**
 * 100% Pure Kotlin (KMP commonMain-clean) canonical Bangla Unicode normalizer.
 *
 * Intentionally avoids `java.text.Normalizer` or any JVM/Android-exclusive APIs
 * so the exact same normalization logic compiles cleanly across Android,
 * Windows (mingwX64), and macOS (macosArm64/macosX64).
 *
 * Canonical rules enforced:
 * 1. Decomposed Bangla nukta forms -> precomposed NFC code points:
 *    - য (U+09AF) + ় (U+09BC) -> য় (U+09DF)
 *    - ড (U+09A1) + ় (U+09BC) -> ড় (U+09DC)
 *    - ঢ (U+09A2) + ় (U+09BC) -> ঢ় (U+09DD)
 * 2. Split two-part Bangla dependent vowel signs -> canonical single code points:
 *    - ে (U+09C7) + া (U+09BE) -> ো (U+09CB)
 *    - ে (U+09C7) + ৗ (U+09D7) -> ৌ (U+09CC)
 * 3. Explicit ZWJ (U+200D) and ZWNJ (U+200C) joiners are preserved verbatim so
 *    র‍্য (Ra + ZWJ + Hasanta + Ya) stays distinct from র্য (Ref + Ya).
 */
object BanglaUnicodeNormalizer {
    const val ZWJ: Char = '\u200D'
    const val ZWNJ: Char = '\u200C'
    const val HASANTA: Char = '\u09CD'
    const val NUKTA: Char = '\u09BC'
    const val KHANDA_TA: Char = '\u09CE'
    const val CHANDRABINDU: Char = '\u0981'
    const val ANUSVARA: Char = '\u0982'
    const val VISARGA: Char = '\u0983'
    const val DARI: Char = '\u0964'
    const val DOUBLE_DARI: Char = '\u0965'
    const val TAKA_SIGN: Char = '\u09F3'
    const val RA: Char = '\u09B0'
    const val YA: Char = '\u09AF'
    const val DDA: Char = '\u09A1'
    const val DDHA: Char = '\u09A2'
    const val YYA: Char = '\u09DF'
    const val RRA: Char = '\u09DC'
    const val RHA: Char = '\u09DD'
    const val E_KAR: Char = '\u09C7'
    const val AA_KAR: Char = '\u09BE'
    const val AU_LENGTH_MARK: Char = '\u09D7'
    const val O_KAR: Char = '\u09CB'
    const val AU_KAR: Char = '\u09CC'

    /** র‍্য = Ra + ZWJ + Hasanta + Ya (preserves Ra with Ya-phala instead of forming Ref). */
    const val RA_YA_PHALA: String = "\u09B0\u200D\u09CD\u09AF"

    /** র্য = Ra + Hasanta + Ya (Ref over Ya). */
    const val REF_YA: String = "\u09B0\u09CD\u09AF"

    /**
     * Single-pass O(n) Pure Kotlin canonical normalizer with zero regex allocations.
     */
    fun normalize(input: String): String {
        if (input.length < 2) return input

        val out = StringBuilder(input.length)
        var i = 0
        val n = input.length
        while (i < n) {
            val c = input[i]
            val next = if (i + 1 < n) input[i + 1] else '\u0000'

            when {
                // Canonical nukta composition
                c == YA && next == NUKTA -> {
                    out.append(YYA)
                    i += 2
                }
                c == DDA && next == NUKTA -> {
                    out.append(RRA)
                    i += 2
                }
                c == DDHA && next == NUKTA -> {
                    out.append(RHA)
                    i += 2
                }
                // Canonical split two-part vowel sign composition
                c == E_KAR && next == AA_KAR -> {
                    out.append(O_KAR)
                    i += 2
                }
                c == E_KAR && next == AU_LENGTH_MARK -> {
                    out.append(AU_KAR)
                    i += 2
                }
                else -> {
                    out.append(c)
                    i += 1
                }
            }
        }
        return out.toString()
    }

    fun isRaYaPhala(text: String): Boolean = text.contains(RA_YA_PHALA)
}
