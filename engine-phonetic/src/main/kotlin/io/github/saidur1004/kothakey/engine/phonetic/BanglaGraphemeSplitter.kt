package io.github.saidur1004.kothakey.engine.phonetic

/**
 * 100% Pure Kotlin (KMP commonMain-clean) safe delete-unit calculator for committed Bangla text.
 *
 * Ensures that backspacing committed Bangla text:
 * - Removes UTF-16 surrogate pairs (e.g., emojis) as a single unit.
 * - Never leaves invisible orphan ZWJ/ZWNJ joiners behind (e.g., backspacing র‍্য cleanly
 *   removes the ZWJ + ্ + য tail, leaving র).
 * - Deletes dependent vowel signs (কার) and diacritics (ঁ, ঃ, ং) one step at a time for
 *   predictable editing, while stripping trailing bare joiners cleanly.
 */
object BanglaGraphemeSplitter {

    /**
     * Returns the number of UTF-16 code units to delete from the end of [textBeforeCursor].
     */
    fun lastDeleteUnitLength(textBeforeCursor: CharSequence): Int {
        val len = textBeforeCursor.length
        if (len == 0) return 0
        if (len == 1) return 1

        val last = textBeforeCursor[len - 1]
        val prev = textBeforeCursor[len - 2]

        // 1. Surrogate pair (emoji / supplementary Unicode plane)
        if (last in '\uDC00'..'\uDFFF' && prev in '\uD800'..'\uDBFF') {
            return 2
        }

        // 2. Ra + ZWJ + Hasanta + Ya (র‍্য): remove ZWJ + Hasanta + Ya (3 chars) leaving র
        if (len >= 4 &&
            last == BanglaUnicodeNormalizer.YA &&
            prev == BanglaUnicodeNormalizer.HASANTA &&
            textBeforeCursor[len - 3] == BanglaUnicodeNormalizer.ZWJ &&
            textBeforeCursor[len - 4] == BanglaUnicodeNormalizer.RA
        ) {
            return 3
        }

        // 3. Explicit ZWNJ after Hasanta (e.g. ক্‌): remove Hasanta + ZWNJ together
        if ((last == BanglaUnicodeNormalizer.ZWNJ || last == BanglaUnicodeNormalizer.ZWJ) &&
            prev == BanglaUnicodeNormalizer.HASANTA
        ) {
            return 2
        }

        // 4. Bare trailing ZWJ/ZWNJ after another char: delete joiner + preceding char
        if (last == BanglaUnicodeNormalizer.ZWJ || last == BanglaUnicodeNormalizer.ZWNJ) {
            return 2
        }

        // 5. Decomposed nukta sequence if present in external text
        if (last == BanglaUnicodeNormalizer.NUKTA &&
            (prev == BanglaUnicodeNormalizer.YA || prev == BanglaUnicodeNormalizer.DDA || prev == BanglaUnicodeNormalizer.DDHA)
        ) {
            return 2
        }

        // 6. Default: delete 1 code unit (allows editing vowel signs or individual consonants in conjuncts)
        return 1
    }
}
