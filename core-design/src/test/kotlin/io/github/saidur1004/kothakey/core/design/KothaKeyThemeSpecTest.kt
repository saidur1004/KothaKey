package io.github.saidur1004.kothakey.core.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class KothaKeyThemeSpecTest {

    @Test
    fun allLockedPresets_areRegisteredAndUnique() {
        assertEquals(10, KothaKeyThemes.all.size)
        assertEquals(KothaKeyThemeId.entries.size, KothaKeyThemes.all.map { it.id }.distinct().size)
    }

    @Test
    fun oledTrueBlack_usesPureBlackCanvas() {
        assertEquals(0xFF000000, KothaKeyThemes.OledTrueBlack.keyboardBackground)
    }

    @Test
    fun primaryText_differsFromKeyBackgroundForEveryTheme() {
        KothaKeyThemes.all.forEach { palette ->
            assertNotEquals(
                "Primary text matches key background in ${palette.id}",
                palette.primaryText,
                palette.keyBackground,
            )
        }
    }
}
