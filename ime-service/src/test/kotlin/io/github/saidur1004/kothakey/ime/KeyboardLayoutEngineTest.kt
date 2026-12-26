package io.github.saidur1004.kothakey.ime

import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutEngineTest {

    @Test
    fun banglaPhoneticLayout_showsBanglaSpacebarHintsDariAndOptionalBengaliDigits() {
        val rows = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = true,
            enterAction = EnterActionType.NEWLINE,
            inputMode = InputMode.BANGLA_PHONETIC,
            showBanglaKeyHints = true,
            useBengaliDigits = true,
        )
        assertEquals("১", rows[0][0].primaryLabel)
        assertEquals("ক", rows[1][0].hintLabel) // q -> ক
        val tKey = rows[1].first { it.primaryLabel == "t" }
        assertEquals("ত", tKey.effectiveHint(uppercase = false))
        assertEquals("ট", tKey.effectiveHint(uppercase = true))

        val bottomRow = rows.last()
        assertEquals("বাং", bottomRow.first { it.type == KeyType.LANGUAGE_SWITCH }.primaryLabel)
        assertEquals("বাংলা • ফোনেটিক", bottomRow.first { it.type == KeyType.SPACE }.primaryLabel)
        assertEquals("।", bottomRow[4].primaryLabel)
    }

    @Test
    fun autoCapitalize_mustNeverActivateInBanglaPhoneticMode() {
        // Simulates TYPE_TEXT_FLAG_CAP_SENTENCES returning shouldAutoCap = true
        val sm = ShiftStateMachine()
        val mode = InputMode.BANGLA_PHONETIC
        val shouldApplyAutoCap = mode == InputMode.ENGLISH_QWERTY && true
        sm.applyAutoCapitalize(shouldApplyAutoCap)
        assertEquals(ShiftState.OFF, sm.state)
    }

    @Test
    fun alphaQwerty_buildsExpectedRowCountWithAndWithoutNumberRow() {
        val withNum = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = true,
            enterAction = EnterActionType.SEARCH,
        )
        assertEquals(5, withNum.size)
        assertEquals("1", withNum[0][0].primaryLabel)
        assertEquals("Search", withNum.last().last().primaryLabel)

        val withoutNum = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = false,
            enterAction = EnterActionType.NEWLINE,
        )
        assertEquals(4, withoutNum.size)
        assertEquals("q", withoutNum[0][0].primaryLabel)
        assertEquals("1", withoutNum[0][0].hintLabel)
    }

    @Test
    fun symbolLayouts_includeTakaAndDariForBangladeshErgonomics() {
        val sym1Labels = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.SYMBOLS_PRIMARY,
            showNumberRow = true,
            enterAction = EnterActionType.DONE,
        ).flatten().map { it.primaryLabel }
        assertTrue(sym1Labels.contains("৳"))
        assertTrue(sym1Labels.contains("।"))
        assertTrue(sym1Labels.contains("=\\<"))

        val sym2Labels = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.SYMBOLS_SECONDARY,
            showNumberRow = true,
            enterAction = EnterActionType.DONE,
        ).flatten().map { it.primaryLabel }
        assertTrue(sym2Labels.contains("?123"))
        assertTrue(sym2Labels.contains("ABC"))
    }

    @Test
    fun computeKeyRects_fillsWidthWithoutDeadHorizontalGapsAndHitsKeysAccurately() {
        val rows = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = false,
            enterAction = EnterActionType.NEWLINE,
        )
        val keys = KeyboardLayoutEngine.computeKeyRects(
            rows = rows,
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = false,
            leftPx = 0f,
            topPx = 100f,
            widthPx = 1080f,
            heightPx = 600f,
            keyGapHPx = 12f,
            keyGapVPx = 16f,
        )

        // Top-left edge hits 'q'
        val topLeft = KeyboardLayoutEngine.findKeyAt(keys, 2f, 110f)
        assertNotNull(topLeft)
        assertEquals("q", topLeft!!.spec.primaryLabel)

        // Home row left outer margin still hits 'a' (edge hit-box extension)
        val homeLeft = KeyboardLayoutEngine.findKeyAt(keys, 5f, 300f)
        assertNotNull(homeLeft)
        assertEquals("a", homeLeft!!.spec.primaryLabel)

        // Bottom-right corner hits Enter
        val bottomRight = KeyboardLayoutEngine.findKeyAt(keys, 1070f, 680f)
        assertNotNull(bottomRight)
        assertEquals(KeyType.ENTER, bottomRight!!.spec.type)
    }

    @Test
    fun hysteresisCheck_retainsLockedKeyAgainstMicroJitter() {
        val rows = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = false,
            enterAction = EnterActionType.NEWLINE,
        )
        val keys = KeyboardLayoutEngine.computeKeyRects(
            rows = rows,
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = false,
            leftPx = 0f,
            topPx = 0f,
            widthPx = 1000f,
            heightPx = 400f,
            keyGapHPx = 10f,
            keyGapVPx = 10f,
        )
        val keyG = keys.first { it.spec.primaryLabel == "g" }
        // Slightly outside right hit boundary (5px) stays inside 16px hysteresis
        assertTrue(keyG.containsWithHysteresis(keyG.hitRight + 5f, keyG.centerY, 16f))
    }
}
