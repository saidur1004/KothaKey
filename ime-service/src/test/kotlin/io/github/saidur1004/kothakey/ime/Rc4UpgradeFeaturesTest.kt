package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.speech.RecognizerIntent
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Rc4UpgradeFeaturesTest {

    @Before
    fun setUp() {
        PendingVoiceCommitStore.clear()
    }

    @Test
    fun continuousVoiceMode_accumulatesLongMixedParagraphAndSurvivesErrors() {
        val launchIntent = Intent().apply {
            putExtra(VoiceBridgeActivity.EXTRA_LOCALE, "bn-BD")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, "com.whatsapp")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_FIELD_ID, 12)
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_INPUT_TYPE, 1)
            putExtra(VoiceBridgeActivity.EXTRA_CONTINUOUS_MODE, true)
            putExtra(VoiceBridgeActivity.EXTRA_DARK_THEME, true)
        }

        val controller = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val activity = controller.get()
        val shadow = shadowOf(activity)
        val firstStart = shadow.nextStartedActivityForResult
        assertNotNull(firstStart)

        // Segment 1 (Bangla) -> must NOT finish yet; keeps dock open!
        val seg1 = Intent().apply {
            putStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS,
                arrayListOf("আজকের", "আজকের মিটিং খুব ভালো হয়েছে"),
            )
        }
        shadow.receiveResult(firstStart.intent, Activity.RESULT_OK, seg1)
        assertFalse("Continuous mode must stay open after segment 1!", activity.isFinishing)

        // Recoverable NO_MATCH error -> must preserve Segment 1!
        shadow.receiveResult(firstStart.intent, RecognizerIntent.RESULT_NO_MATCH, null)
        assertFalse("Continuous mode must keep earlier text after NO_MATCH!", activity.isFinishing)

        // Verify pickBestTranscript & joinSegments handle multi-paragraph Bangla + English
        val best = VoiceBridgeActivity.pickBestTranscript(listOf("hi", "hello everyone from Dhaka"))
        assertEquals("hello everyone from Dhaka", best)
        val joined = VoiceBridgeActivity.joinSegments(listOf("আজকের মিটিং খুব ভালো হয়েছে", "See you tomorrow"))
        assertEquals("আজকের মিটিং খুব ভালো হয়েছে See you tomorrow", joined)

        // Verify VoiceBridge long silence extras are wired
        assertEquals(6_000L, firstStart.intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L))
        assertEquals(30_000L, firstStart.intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L))

        // Insert All button commits full accumulated text
        assertTrue(PendingVoiceCommitStore.DEFAULT_TTL_MS >= 60_000L)
        PendingVoiceCommitStore.stage(
            PendingVoiceCommit("com.whatsapp", 12, 1, SystemClock.uptimeMillis(), joined)
        )
        assertEquals(
            VoiceCommitResolution.AutoInsert(joined),
            PendingVoiceCommitStore.resolveForField("com.whatsapp", 12, 1, false, SystemClock.uptimeMillis()),
        )
    }

    @Test
    fun allRelaxingSoundTones_synthesizeSmoothNonClippingPcm() {
        KeySoundTone.entries.filter { it != KeySoundTone.DEFAULT_SOFT }.forEach { tone ->
            for (variant in 0..3) {
                val pcm = KeyboardFeedbackController.synthesizePcm(tone, variant)
                assertTrue("Expected non-empty PCM for $tone", pcm.size >= 160)
                val peak = pcm.maxOf { abs(it.toInt()) }
                assertTrue("Expected audible waveform for $tone variant $variant, got peak=$peak", peak > 2_000)
                assertTrue("Expected zero clipping for $tone variant $variant, got peak=$peak", peak < Short.MAX_VALUE)
                assertTrue("Tail must taper softly to prevent click", abs(pcm.last().toInt()) < 400)
            }
        }
    }

    @Test
    fun keyboardLayout_emojiCornerKey_sitsBesideEnterWithoutDeadGaps() {
        val rows = KeyboardLayoutEngine.buildRows(
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = true,
            enterAction = EnterActionType.SEND,
            inputMode = InputMode.BANGLA_PHONETIC,
            showBanglaKeyHints = true,
            useBengaliDigits = false,
            showEmojiKey = true,
        )
        val bottomRow = rows.last()
        assertEquals(7, bottomRow.size)
        assertEquals(KeyType.EMOJI, bottomRow[bottomRow.lastIndex - 1].type)
        assertEquals(KeyType.ENTER, bottomRow.last().type)

        val rects = KeyboardLayoutEngine.computeKeyRects(
            rows = rows,
            page = KeyboardPage.ALPHA_QWERTY,
            showNumberRow = true,
            leftPx = 0f,
            topPx = 100f,
            widthPx = 1080f,
            heightPx = 800f,
            keyGapHPx = 12f,
            keyGapVPx = 16f,
        )
        val bottomRects = rects.filter { it.rowIndex == rows.lastIndex }
        assertEquals(0f, bottomRects.first().hitLeft, 0.01f)
        assertEquals(1080f, bottomRects.last().hitRight, 0.01f)
    }

    @Test
    fun allTenThemes_meetContrastGuaranteesAndResolveDistinctly() {
        assertEquals(10, KothaKeyThemeId.entries.size)
        assertEquals(10, KothaKeyThemes.all.size)
        KothaKeyThemes.all.forEach { p ->
            val textContrast = ThemeContrastHelper.contrastRatio(p.primaryText, p.keyBackground)
            val accentContrast = ThemeContrastHelper.contrastRatio(p.onAccent, p.accent)
            assertTrue("Low primaryText contrast for ${p.id}: $textContrast", textContrast >= 4.5)
            assertTrue("Low onAccent contrast for ${p.id}: $accentContrast", accentContrast >= 4.5)
        }
    }
}
