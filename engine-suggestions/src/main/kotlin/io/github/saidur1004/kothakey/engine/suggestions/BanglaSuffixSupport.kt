package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer

/**
 * 100% Pure Kotlin (KMP commonMain-clean) Bangla inflection/suffix attachment support.
 *
 * Handles frequent Bangladeshi inflections (-গুলো, -রা, -এর, -তে, -কে, -এ, -টা, -টি, -ও, -ই)
 * on casual Roman queries so e.g. "boigulo" -> "বইগুলো", "manushra" -> "মানুষরা",
 * "desher" -> "দেশের", "dhakate" -> "ঢাকাতে", "kothata" -> "কথাটা", "bhaloi" -> "ভালোই".
 */
object BanglaSuffixSupport {

    private data class SuffixRule(
        val romanSuffix: String,
        val banglaSuffix: String,
        val needsKarIfConsonantStem: Boolean = false,
        val karForm: String = "",
    )

    private val suffixRules = listOf(
        SuffixRule("gulo", "গুলো"),
        SuffixRule("gulO", "গুলো"),
        SuffixRule("gula", "গুলা"),
        SuffixRule("er", "এর", needsKarIfConsonantStem = true, karForm = "ের"),
        SuffixRule("te", "তে"),
        SuffixRule("ke", "কে"),
        SuffixRule("ta", "টা"),
        SuffixRule("ti", "টি"),
        SuffixRule("ra", "রা"),
        SuffixRule("e", "এ", needsKarIfConsonantStem = true, karForm = "ে"),
        SuffixRule("o", "ও"),
        SuffixRule("i", "ই"),
    )

    fun expandInflectedCandidates(
        rawLower: String,
        resolveStem: (String) -> List<String>,
    ): List<String> {
        if (rawLower.length < 4) return emptyList()
        val out = LinkedHashSet<String>()

        for (rule in suffixRules) {
            if (rawLower.length <= rule.romanSuffix.length + 1) continue
            if (!rawLower.endsWith(rule.romanSuffix)) continue
            val stemRoman = rawLower.substring(0, rawLower.length - rule.romanSuffix.length)
            if (stemRoman.length < 2) continue

            val stems = resolveStem(stemRoman)
            for (stemBangla in stems.take(2)) {
                if (stemBangla.isEmpty()) continue
                val attached = attachSuffix(stemBangla, rule)
                out += BanglaUnicodeNormalizer.normalize(attached)
            }
        }
        return out.toList()
    }

    private fun attachSuffix(stem: String, rule: SuffixRule): String {
        val last = stem.last()
        val endsInVowelSignOrIndependentVowel =
            last in '\u09BE'..'\u09CC' || last in '\u0985'..'\u0994' || last == '\u09DF'
        return if (rule.needsKarIfConsonantStem && !endsInVowelSignOrIndependentVowel) {
            stem + rule.karForm
        } else {
            stem + rule.banglaSuffix
        }
    }
}
