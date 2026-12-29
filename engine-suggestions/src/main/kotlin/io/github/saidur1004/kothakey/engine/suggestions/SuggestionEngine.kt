package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.phonetic.KothaKeyPhoneticEngine

enum class SuggestionKind {
    PRIMARY,
    LANGUAGE_TOGGLE,
    BIGRAM_NEXT,
    CALCULATOR,
    DATE_CHIP,
    UNDO,
    VOICE_PASTE,
}

data class SuggestionItem(
    val text: String,
    val score: Int,
    val isEnglishToggle: Boolean = false,
    val kind: SuggestionKind = SuggestionKind.PRIMARY,
    val badgeLabel: String? = null,
)

interface SuggestionEngine {
    fun suggest(
        rawQuery: String,
        mode: InputMode,
        limit: Int = 3,
        today: LocalDateSnapshot? = null,
        includePersonalMemory: Boolean = true,
    ): List<SuggestionItem>

    fun suggestNextWord(
        previousWord: String,
        mode: InputMode,
        limit: Int = 3,
        includePersonalMemory: Boolean = true,
    ): List<SuggestionItem> = emptyList()

    fun recordSelection(word: String, mode: InputMode)

    fun seedPersonalMemory(entries: Map<String, Int>) = Unit

    /**
     * Optional smart auto-commit correction for unambiguous casual Bangla verb/reph traps
     * (e.g., `korchi` -> `করছি`, `kortesi` -> `করতেছি`) when Space/Enter commits a composing word.
     */
    fun resolveAutoCommit(rawQuery: String, mode: InputMode): String? = null
}

/**
 * KothaKey Offline Smart Suggestion Engine (100% Pure Kotlin, KMP commonMain-clean).
 *
 * Combines:
 * - Clean-room Avro transliteration
 * - Casual-Roman phonetic & consonant skeleton index (amra->আমরা, hothat->হঠাৎ, chad->চাঁদ, etc.)
 * - Ambiguity & Personal Spelling Memory ranking
 * - Zero-Regret Instant Word Toggle (Bangla <-> raw English chip)
 * - Offline Bigram next-word prediction
 * - Inline Pure-Kotlin Calculator (=250*4+100 -> 1100 / ১১০০) & Offline Date chip
 * - URL / Email / @mention Auto-English guard
 */
class KothaKeySuggestionEngine : SuggestionEngine {

    private val banglaByPhoneticKey = HashMap<String, MutableList<LexiconEntry>>()
    private val banglaByConsonantSkeleton = HashMap<String, MutableList<LexiconEntry>>()
    private val dynamicEnglishWords = ArrayList<LexiconEntry>(OfflineLexiconData.englishWords)
    private val dynamicEnglishSet = HashSet<String>(OfflineLexiconData.englishWordSet)
    private val personalBoosts = HashMap<String, Int>()

    init {
        for (entry in OfflineLexiconData.banglaWords) {
            indexBanglaEntry(entry)
        }
        sortBanglaIndices()
    }

    /**
     * Loads additional permissive-licensed words from a KMP-clean KKLX binary ByteArray.
     */
    fun loadBinaryLexicon(bytes: ByteArray): Int {
        val decoded = KothaKeyBinaryLexicon.decode(bytes)
        if (decoded.isEmpty()) return 0
        for (item in decoded) {
            if (item.isEnglish) {
                val lower = item.word.lowercase()
                if (dynamicEnglishSet.add(lower)) {
                    dynamicEnglishWords += LexiconEntry(lower, item.frequency)
                }
            } else {
                indexBanglaEntry(LexiconEntry(item.word, item.frequency))
            }
        }
        sortBanglaIndices()
        return decoded.size
    }

    private fun indexBanglaEntry(entry: LexiconEntry) {
        val pk = CasualRomanSkeleton.banglaToPhoneticKey(entry.word)
        if (pk.isNotEmpty()) {
            val list = banglaByPhoneticKey.getOrPut(pk) { mutableListOf() }
            if (list.none { it.word == entry.word }) list.add(entry)
        }
        val cs = CasualRomanSkeleton.banglaToConsonantSkeleton(entry.word)
        if (cs.isNotEmpty()) {
            val list = banglaByConsonantSkeleton.getOrPut(cs) { mutableListOf() }
            if (list.none { it.word == entry.word }) list.add(entry)
        }
    }

    private fun sortBanglaIndices() {
        banglaByPhoneticKey.values.forEach { it.sortByDescending { e -> e.baseFrequency } }
        banglaByConsonantSkeleton.values.forEach { it.sortByDescending { e -> e.baseFrequency } }
    }

    override fun seedPersonalMemory(entries: Map<String, Int>) {
        personalBoosts.clear()
        for ((word, boost) in entries) {
            personalBoosts[BanglaUnicodeNormalizer.normalize(word)] = boost
        }
    }

    override fun recordSelection(word: String, mode: InputMode) {
        val norm = BanglaUnicodeNormalizer.normalize(word.trim())
        if (norm.isEmpty()) return
        personalBoosts[norm] = (personalBoosts[norm] ?: 0) + 1
    }

    override fun resolveAutoCommit(rawQuery: String, mode: InputMode): String? {
        if (mode != InputMode.BANGLA_PHONETIC || rawQuery.isEmpty()) return null
        val usedExplicitCaseOrEscape = rawQuery.any { it in "OIUTDNSRZYGC" } ||
            rawQuery.contains('^') || rawQuery.contains('`') || rawQuery.contains(':')
        if (usedExplicitCaseOrEscape) return null
        return OfflineLexiconData.autoCommitBanglaAliases[rawQuery.lowercase()]
    }

    override fun suggestNextWord(
        previousWord: String,
        mode: InputMode,
        limit: Int,
        includePersonalMemory: Boolean,
    ): List<SuggestionItem> {
        val clean = previousWord.trim()
        if (clean.isEmpty()) return emptyList()

        val candidates = when (mode) {
            InputMode.BANGLA_PHONETIC -> {
                val norm = BanglaUnicodeNormalizer.normalize(clean)
                OfflineLexiconData.banglaBigrams[norm].orEmpty()
            }
            InputMode.ENGLISH_QWERTY -> {
                OfflineLexiconData.englishBigrams[clean.lowercase()].orEmpty()
            }
            InputMode.NUMERIC_SYMBOL -> emptyList()
        }

        return candidates.take(limit).mapIndexed { idx, word ->
            val personal = if (includePersonalMemory) (personalBoosts[word] ?: 0) * 40 else 0
            SuggestionItem(
                text = word,
                score = 900 - (idx * 20) + personal,
                kind = SuggestionKind.BIGRAM_NEXT,
            )
        }.sortedByDescending { it.score }
    }

    override fun suggest(
        rawQuery: String,
        mode: InputMode,
        limit: Int,
        today: LocalDateSnapshot?,
        includePersonalMemory: Boolean,
    ): List<SuggestionItem> {
        if (rawQuery.isEmpty()) return emptyList()

        // 1. Inline Calculator (=250*4+100 -> 1100 / ১১০০)
        val calc = InlineCalculator.evaluateIfExpression(rawQuery)
        if (calc != null) {
            val items = mutableListOf<SuggestionItem>()
            if (mode == InputMode.BANGLA_PHONETIC) {
                items += SuggestionItem(
                    text = calc.bengaliFormatted,
                    score = 5000,
                    kind = SuggestionKind.CALCULATOR,
                    badgeLabel = "=",
                )
                items += SuggestionItem(
                    text = calc.asciiFormatted,
                    score = 4900,
                    kind = SuggestionKind.CALCULATOR,
                    badgeLabel = "=EN",
                )
            } else {
                items += SuggestionItem(
                    text = calc.asciiFormatted,
                    score = 5000,
                    kind = SuggestionKind.CALCULATOR,
                    badgeLabel = "=",
                )
            }
            return items.take(limit)
        }

        // 2. URL / Email / @mention Auto-English Guard
        if (SmartTokenGuard.shouldForceRawEnglish(rawQuery)) {
            return listOf(
                SuggestionItem(
                    text = rawQuery,
                    score = 5000,
                    isEnglishToggle = true,
                    kind = SuggestionKind.LANGUAGE_TOGGLE,
                    badgeLabel = "URL/EN",
                )
            )
        }

        return when (mode) {
            InputMode.BANGLA_PHONETIC -> suggestBangla(rawQuery, limit, today, includePersonalMemory)
            InputMode.ENGLISH_QWERTY -> suggestEnglish(rawQuery, limit, today, includePersonalMemory)
            InputMode.NUMERIC_SYMBOL -> emptyList()
        }
    }

    private fun suggestBangla(
        rawQuery: String,
        limit: Int,
        today: LocalDateSnapshot?,
        includePersonalMemory: Boolean,
    ): List<SuggestionItem> {
        val lower = rawQuery.lowercase()
        val exactBangla = KothaKeyPhoneticEngine.transliterate(rawQuery, convertDigits = false)
        val scored = LinkedHashMap<String, SuggestionItem>()

        fun putCandidate(word: String, baseScore: Int, kind: SuggestionKind = SuggestionKind.PRIMARY, badge: String? = null) {
            val norm = BanglaUnicodeNormalizer.normalize(word)
            val personalBonus = if (includePersonalMemory) (personalBoosts[norm] ?: 0) * 60 else 0
            val total = baseScore + personalBonus
            val existing = scored[norm]
            if (existing == null || total > existing.score) {
                scored[norm] = SuggestionItem(
                    text = norm,
                    score = total,
                    isEnglishToggle = kind == SuggestionKind.LANGUAGE_TOGGLE,
                    kind = kind,
                    badgeLabel = badge,
                )
            }
        }

        // A. Direct casual-Roman alias matches (highest priority for natural mobile typing!)
        val aliases = OfflineLexiconData.casualBanglaAliases[lower]
        if (aliases != null) {
            aliases.forEachIndexed { idx, w ->
                putCandidate(w, 2400 - (idx * 35))
            }
        } else if (lower.length >= 3) {
            // Prefix completion over casual Bangla aliases (e.g. "valob" -> "ভালোবাসা"/"ভালোবাসি")
            var aliasPrefixHits = 0
            for ((aliasKey, words) in OfflineLexiconData.casualBanglaAliases) {
                if (aliasKey.length > lower.length && aliasKey.startsWith(lower)) {
                    val top = words.firstOrNull() ?: continue
                    val lengthPenalty = (aliasKey.length - lower.length) * 35
                    putCandidate(top, 1650 - lengthPenalty)
                    aliasPrefixHits++
                    if (aliasPrefixHits >= 6) break
                }
            }
        }

        // B. Exact Avro rule output (always available, boosted if user used explicit Shift/Avro syntax)
        val usedExplicitCase = rawQuery.any { it in "OIUTDNSRZYGC" } ||
            rawQuery.contains('^') || rawQuery.contains('`') || rawQuery.contains(':')
        if (exactBangla.isNotEmpty()) {
            putCandidate(exactBangla, if (usedExplicitCase) 2450 else 1950)
        }

        // C. Casual-Roman Phonetic Key lookup
        val pKey = CasualRomanSkeleton.romanToPhoneticKey(rawQuery)
        if (pKey.isNotEmpty()) {
            banglaByPhoneticKey[pKey]?.forEach { entry ->
                putCandidate(entry.word, 1600 + entry.baseFrequency / 2)
            }
            // Prefix autocomplete for 3+ char casual inputs
            if (pKey.length >= 3) {
                for ((k, list) in banglaByPhoneticKey) {
                    if (k.length > pKey.length && k.startsWith(pKey)) {
                        val top = list.firstOrNull() ?: continue
                        putCandidate(top.word, 1100 + top.baseFrequency / 3 - (k.length - pKey.length) * 15)
                    }
                }
            }
        }

        // D. Consonant skeleton forgiving match (e.g. brahmanbaria / srinkhola)
        val cSkel = CasualRomanSkeleton.romanToConsonantSkeleton(rawQuery)
        if (cSkel.length >= 3) {
            banglaByConsonantSkeleton[cSkel]?.forEach { entry ->
                putCandidate(entry.word, 1450 + entry.baseFrequency / 3)
            }
        }

        // D2. Bangla suffix / inflection expansion (-গুলো, -রা, -এর, -তে, -কে, -এ, -টা, -টি, -ও, -ই)
        val inflected = BanglaSuffixSupport.expandInflectedCandidates(lower) { stemRoman ->
            val fromAlias = OfflineLexiconData.casualBanglaAliases[stemRoman].orEmpty()
            if (fromAlias.isNotEmpty()) {
                fromAlias
            } else {
                val spk = CasualRomanSkeleton.romanToPhoneticKey(stemRoman)
                banglaByPhoneticKey[spk]?.map { it.word }.orEmpty()
            }
        }
        inflected.forEachIndexed { idx, word ->
            putCandidate(word, 2050 - (idx * 30))
        }

        // E. Offline Date Chip for today / yesterday / tomorrow (আজ / গতকাল / আগামীকাল)
        val dateChip = if (today != null) {
            val targetDate = when {
                lower == "aj" || lower == "ajke" || exactBangla == "আজ" -> today
                lower == "gotokal" || exactBangla == "গতকাল" -> today.addDays(-1)
                lower == "agamikal" || exactBangla == "আগামীকাল" -> today.addDays(1)
                else -> null
            }
            targetDate?.let {
                SuggestionItem(
                    text = OfflineDateChipFormatter.formatBangla(it),
                    score = 1800,
                    kind = SuggestionKind.DATE_CHIP,
                    badgeLabel = "📅",
                )
            }
        } else {
            null
        }

        // F. Zero-Regret Instant English Toggle Chip (always offer raw Roman when >= 2 ASCII letters)
        val isKnownEnglish = dynamicEnglishSet.contains(lower)
        val personalEnCount = if (includePersonalMemory) (personalBoosts[rawQuery] ?: 0) else 0
        val englishToggleChip = if (rawQuery.length >= 2 && rawQuery.all { it in 'a'..'z' || it in 'A'..'Z' || it == '\'' || it == '-' }) {
            val personalEn = personalEnCount * 80
            SuggestionItem(
                text = rawQuery,
                score = (if (isKnownEnglish) 2050 else 1200) + personalEn,
                isEnglishToggle = true,
                kind = SuggestionKind.LANGUAGE_TOGGLE,
                badgeLabel = "EN",
            )
        } else {
            null
        }

        // Compose final bar: up to (limit - 1) top Bangla candidates + Instant Toggle / Date chip
        val banglaRanked = scored.values.sortedByDescending { it.score }
        val result = mutableListOf<SuggestionItem>()

        val reserveForToggle = if (englishToggleChip != null && limit >= 3) 1 else 0
        val reserveForDate = if (dateChip != null && limit >= 3) 1 else 0
        val banglaSlots = (limit - reserveForToggle - reserveForDate).coerceAtLeast(1)

        result.addAll(banglaRanked.take(banglaSlots))
        if (dateChip != null && result.size < limit) {
            result.add(dateChip)
        }
        if (englishToggleChip != null && result.size < limit) {
            // If it's a known English word with strong personal preference, place prominently
            if (isKnownEnglish && personalEnCount >= 2 && result.isNotEmpty()) {
                result.add(0, englishToggleChip)
                if (result.size > limit) result.removeAt(result.lastIndex)
            } else {
                result.add(englishToggleChip)
            }
        }
        return result.take(limit)
    }

    private fun suggestEnglish(
        rawQuery: String,
        limit: Int,
        today: LocalDateSnapshot?,
        includePersonalMemory: Boolean,
    ): List<SuggestionItem> {
        val lower = rawQuery.lowercase()
        val isCapitalized = rawQuery.firstOrNull()?.isUpperCase() == true
        val scored = LinkedHashMap<String, SuggestionItem>()

        fun applyCase(word: String): String =
            if (isCapitalized && word.isNotEmpty()) word[0].uppercaseChar() + word.substring(1) else word

        // 1. Exact & prefix English matches
        for (entry in dynamicEnglishWords) {
            if (entry.word == lower) {
                val cased = applyCase(entry.word)
                val bonus = if (includePersonalMemory) (personalBoosts[entry.word] ?: 0) * 60 else 0
                scored[cased] = SuggestionItem(cased, 2300 + entry.baseFrequency + bonus)
            } else if (entry.word.startsWith(lower)) {
                val cased = applyCase(entry.word)
                val bonus = if (includePersonalMemory) (personalBoosts[entry.word] ?: 0) * 60 else 0
                val penalty = (entry.word.length - lower.length) * 18
                scored[cased] = SuggestionItem(cased, 1620 + entry.baseFrequency - penalty + bonus)
            }
        }

        // Also match personal learned English words (strictly skipped in Incognito)
        if (includePersonalMemory) {
            for ((learned, count) in personalBoosts) {
                if (learned.all { it in 'a'..'z' || it in 'A'..'Z' } && learned.lowercase().startsWith(lower)) {
                    val cased = applyCase(learned)
                    val score = 1750 + count * 80 - (learned.length - lower.length) * 15
                    val prev = scored[cased]
                    if (prev == null || score > prev.score) {
                        scored[cased] = SuggestionItem(cased, score)
                    }
                }
            }
        }

        val ranked = scored.values.sortedByDescending { it.score }.toMutableList()
        val hasExact = ranked.any { it.text.equals(rawQuery, ignoreCase = true) }
        if (!hasExact) {
            // Keep raw typed token visible so user is never forced into an unwanted completion,
            // while letting high-confidence completions appear immediately beside it.
            ranked.add(0, SuggestionItem(rawQuery, 1900))
        }

        // 2. Offline Date chip for today / yesterday / tomorrow
        val dateChip = if (today != null) {
            val targetDate = when (lower) {
                "today" -> today
                "yesterday" -> today.addDays(-1)
                "tomorrow" -> today.addDays(1)
                else -> null
            }
            targetDate?.let {
                SuggestionItem(
                    text = OfflineDateChipFormatter.formatEnglish(it),
                    score = 2100,
                    kind = SuggestionKind.DATE_CHIP,
                    badgeLabel = "📅",
                )
            }
        } else {
            null
        }

        // 3. Optional Bangla Instant Toggle chip when typing a common Bangla casual word in English mode
        val banglaQuick = OfflineLexiconData.casualBanglaAliases[lower]?.firstOrNull()
        val banglaChip = if (banglaQuick != null && !dynamicEnglishSet.contains(lower)) {
            SuggestionItem(
                text = banglaQuick,
                score = 1600,
                isEnglishToggle = false,
                kind = SuggestionKind.LANGUAGE_TOGGLE,
                badgeLabel = "বাং",
            )
        } else {
            null
        }

        val finalItems = mutableListOf<SuggestionItem>()
        val extraCount = (if (dateChip != null) 1 else 0) + (if (banglaChip != null) 1 else 0)
        finalItems.addAll(ranked.take((limit - extraCount).coerceAtLeast(1)))
        if (dateChip != null && finalItems.size < limit) finalItems.add(dateChip)
        if (banglaChip != null && finalItems.size < limit) finalItems.add(banglaChip)
        return finalItems.take(limit)
    }
}

/**
 * Baseline offline stub retained for compatibility tests.
 */
class NoOpSuggestionEngine : SuggestionEngine {
    override fun suggest(
        rawQuery: String,
        mode: InputMode,
        limit: Int,
        today: LocalDateSnapshot?,
        includePersonalMemory: Boolean,
    ): List<SuggestionItem> = emptyList()

    override fun recordSelection(word: String, mode: InputMode) = Unit
}
