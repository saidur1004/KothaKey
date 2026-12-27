package io.github.saidur1004.kothakey.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardConfigTest {

    @Test
    fun normalized_clampsHeightAndHapticDuration() {
        val extremeLow = KeyboardConfig(heightScale = 0.2f, hapticDurationMs = -5).normalized()
        assertEquals(0.85f, extremeLow.heightScale, 0.0001f)
        assertEquals(0, extremeLow.hapticDurationMs)

        val extremeHigh = KeyboardConfig(heightScale = 3.0f, hapticDurationMs = 500).normalized()
        assertEquals(1.50f, extremeHigh.heightScale, 0.0001f)
        assertEquals(60, extremeHigh.hapticDurationMs)
    }
}
