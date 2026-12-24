package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.InputMode

data class SuggestionItem(
    val text: String,
    val score: Int,
    val isEnglishToggle: Boolean = false,
)

interface SuggestionEngine {
    fun suggest(rawQuery: String, mode: InputMode, limit: Int = 3): List<SuggestionItem>
    fun recordSelection(word: String, mode: InputMode)
}

/**
 * Baseline offline stub until compressed binary trie dictionaries are integrated.
 */
class NoOpSuggestionEngine : SuggestionEngine {
    override fun suggest(rawQuery: String, mode: InputMode, limit: Int): List<SuggestionItem> =
        emptyList()

    override fun recordSelection(word: String, mode: InputMode) = Unit
}
