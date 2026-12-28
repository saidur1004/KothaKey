package io.github.saidur1004.kothakey.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class KothaKeyDigitFormatterTest {

    @Test
    fun formatDigits_convertsCleanlyBetweenEnglishAndBangla() {
        assertEquals("২৮টি আইটেম", KothaKeyDigitFormatter.formatDigits("28টি আইটেম", isBangla = true))
        assertEquals("২০০", KothaKeyDigitFormatter.formatCount(200, isBangla = true))
        assertEquals("১০০%", KothaKeyDigitFormatter.formatPercent(100, isBangla = true))
        assertEquals("০১", KothaKeyDigitFormatter.formatStepNumber(1, isBangla = true))
        assertEquals("১২", KothaKeyDigitFormatter.formatStepNumber(12, isBangla = true))

        assertEquals("28 items", KothaKeyDigitFormatter.formatDigits("২৮ items", isBangla = false))
        assertEquals("200", KothaKeyDigitFormatter.formatCount(200, isBangla = false))
        assertEquals("85%", KothaKeyDigitFormatter.formatPercent(85, isBangla = false))
        assertEquals("03", KothaKeyDigitFormatter.formatStepNumber(3, isBangla = false))
    }
}
