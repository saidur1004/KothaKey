package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    @Test
    fun noOpSuggestionEngine_returnsEmptyList() {
        val engine = NoOpSuggestionEngine()
        assertTrue(engine.suggest("ami", InputMode.BANGLA_PHONETIC).isEmpty())
    }
}
