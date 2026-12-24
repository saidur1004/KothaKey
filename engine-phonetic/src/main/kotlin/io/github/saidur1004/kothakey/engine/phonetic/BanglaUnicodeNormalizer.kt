package io.github.saidur1004.kothakey.engine.phonetic

import java.text.Normalizer

/**
 * Canonical Unicode normalization and Bangla script constants.
 *
 * Ensures consistent representation of precomposed characters (য়, ড়, ঢ়)
 * and explicit ZWJ/ZWNJ sequences for র‍্য (Ra + ZWJ + Hasanta + Ya) vs র্য (Ref + Ya).
 */
object BanglaUnicodeNormalizer {
    const val ZWJ: Char = '\u200D'
    const val ZWNJ: Char = '\u200C'
    const val HASANTA: Char = '\u09CD'
    const val NUKTA: Char = '\u09BC'
    const val KHANDA_TA: Char = '\u09CE'
    const val DARI: Char = '\u0964'
    const val TAKA_SIGN: Char = '\u09F3'
    const val RA: Char = '\u09B0'
    const val YA: Char = '\u09AF'

    /** র‍্য = Ra + ZWJ + Hasanta + Ya (preserves Ra with Ya-phala instead of forming Ref). */
    const val RA_YA_PHALA: String = "\u09B0\u200D\u09CD\u09AF"

    /** র্য = Ra + Hasanta + Ya (Ref over Ya). */
    const val REF_YA: String = "\u09B0\u09CD\u09AF"

    /**
     * Normalizes Bangla text into Unicode NFC and folds decomposed nukta forms
     * (য+় -> য়, ড+় -> ড়, ঢ+় -> ঢ়) into canonical precomposed code points
     * while preserving explicit ZWJ/ZWNJ joiners.
     */
    fun normalize(input: String): String {
        if (input.isEmpty()) return input
        val nfc = Normalizer.normalize(input, Normalizer.Form.NFC)
        return nfc
            .replace("\u09AF\u09BC", "\u09DF") // য়
            .replace("\u09A1\u09BC", "\u09DC") // ড়
            .replace("\u09A2\u09BC", "\u09DD") // ঢ়
    }

    fun isRaYaPhala(text: String): Boolean = text.contains(RA_YA_PHALA)
}
