package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Real Robolectric tests for VoiceBridgeActivity:
 * - Launches RecognizerIntent with requested locale (bn-BD / en-US)
 * - Rotation (onSaveInstanceState -> recreated) does NOT double-launch speech
 * - RESULT_OK stages transcript into PendingVoiceCommitStore -> verified field-match / mismatch / Password block
 * - RESULT_CANCELED or empty results finish cleanly without staging
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VoiceBridgeActivityTest {

    @Before
    fun setUp() {
        PendingVoiceCommitStore.clear()
    }

    @Test
    fun launch_stagesTranscriptOnResultOk_andHonorsRotationGuard() {
        val launchIntent = Intent().apply {
            putExtra(VoiceBridgeActivity.EXTRA_LOCALE, "bn-BD")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, "com.whatsapp")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_FIELD_ID, 42)
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_INPUT_TYPE, 1)
        }

        val controller = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val activity = controller.get()
        val shadow = shadowOf(activity)

        val started = shadow.nextStartedActivityForResult
        assertNotNull("Expected RecognizerIntent to be launched", started)
        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, started.intent.action)
        assertEquals(RecognizerIntent.LANGUAGE_MODEL_FREE_FORM, started.intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL))
        assertEquals("bn-BD", started.intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        assertEquals("bn-BD", started.intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE))
        assertEquals(false, started.intent.getBooleanExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true))
        assertEquals(5, started.intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1))
        assertEquals(
            VoiceBridgeActivity.COMPLETE_SILENCE_MS,
            started.intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 0L),
        )
        assertEquals(VoiceBridgeActivity.REQ_VOICE, started.requestCode)

        // Simulate configuration recreation with savedInstanceState -> MUST NOT launch a second time
        val savedState = Bundle()
        controller.saveInstanceState(savedState)
        val recreated = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent)
            .create(savedState)
            .get()
        assertNull(
            "Recreated VoiceBridgeActivity must NOT double-launch speech!",
            shadowOf(recreated).nextStartedActivityForResult,
        )

        // Deliver RESULT_OK with Bangla transcript
        val resultData = Intent().apply {
            putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf("আমার সোনার বাংলা"))
        }
        shadow.receiveResult(started.intent, Activity.RESULT_OK, resultData)
        assertTrue(activity.isFinishing)

        // Verify exact match auto-inserts, password field blocks
        val nowMs = SystemClock.uptimeMillis()
        assertEquals(
            VoiceCommitResolution.BlockedSensitive,
            PendingVoiceCommitStore.resolveForField("com.whatsapp", 42, 129, isSensitiveField = true, nowMs = nowMs),
        )
        assertEquals(
            VoiceCommitResolution.AutoInsert("আমার সোনার বাংলা"),
            PendingVoiceCommitStore.resolveForField("com.whatsapp", 42, 1, isSensitiveField = false, nowMs = nowMs),
        )
    }

    @Test
    fun canceledOrEmptyResult_stagesNothingAndFinishesCleanly() {
        val launchIntent = Intent().apply {
            putExtra(VoiceBridgeActivity.EXTRA_LOCALE, "en-US")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, "com.example.notes")
        }
        val controller = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val activity = controller.get()
        val shadow = shadowOf(activity)
        val started = shadow.nextStartedActivityForResult
        assertNotNull(started)

        shadow.receiveResult(started.intent, Activity.RESULT_CANCELED, null)
        assertTrue(activity.isFinishing)
        val nowMs = SystemClock.uptimeMillis()
        assertNull(PendingVoiceCommitStore.peekValid(nowMs))
        val status = PendingVoiceCommitStore.consumeStatus(nowMs)
        assertNotNull(status)
        assertEquals(VoiceBridgeFailureReason.CANCELLED, status?.reason)
    }

    @Test
    fun whitespaceResultAndSpeechErrors_stageCleanStatusWithoutBlankCommit() {
        // 1. Whitespace-only RESULT_OK -> EMPTY_RESULT status, zero blank transcript
        val launchIntent = Intent().apply {
            putExtra(VoiceBridgeActivity.EXTRA_LOCALE, "bn-IN")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, "com.whatsapp")
        }
        val c1 = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val s1 = shadowOf(c1.get())
        val started1 = s1.nextStartedActivityForResult
        val blankData = Intent().apply {
            putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf("   "))
        }
        s1.receiveResult(started1.intent, Activity.RESULT_OK, blankData)
        assertTrue(c1.get().isFinishing)
        assertNull(PendingVoiceCommitStore.peekValid(SystemClock.uptimeMillis()))
        assertEquals(
            VoiceBridgeFailureReason.EMPTY_RESULT,
            PendingVoiceCommitStore.consumeStatus(SystemClock.uptimeMillis())?.reason,
        )

        // 2. Network / offline speech error -> NETWORK_OR_OFFLINE_ERROR
        val c2 = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val s2 = shadowOf(c2.get())
        s2.receiveResult(s2.nextStartedActivityForResult.intent, RecognizerIntent.RESULT_NETWORK_ERROR, null)
        assertTrue(c2.get().isFinishing)
        assertEquals(
            VoiceBridgeFailureReason.NETWORK_OR_OFFLINE_ERROR,
            PendingVoiceCommitStore.consumeStatus(SystemClock.uptimeMillis())?.reason,
        )

        // 3. No match -> NO_MATCH
        val c3 = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val s3 = shadowOf(c3.get())
        s3.receiveResult(s3.nextStartedActivityForResult.intent, RecognizerIntent.RESULT_NO_MATCH, null)
        assertTrue(c3.get().isFinishing)
        assertEquals(
            VoiceBridgeFailureReason.NO_MATCH,
            PendingVoiceCommitStore.consumeStatus(SystemClock.uptimeMillis())?.reason,
        )
    }

    @Test
    fun thirdPartyAppMismatchAndRecreatedField_fallBackToPasteChipAndNeverLeakToWrongApp() {
        val launchIntent = Intent().apply {
            putExtra(VoiceBridgeActivity.EXTRA_LOCALE, "bn-BD")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, "com.whatsapp")
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_FIELD_ID, 77)
            putExtra(VoiceBridgeActivity.EXTRA_TARGET_INPUT_TYPE, 1)
        }
        val controller = Robolectric.buildActivity(VoiceBridgeActivity::class.java, launchIntent).create()
        val shadow = shadowOf(controller.get())
        val data = Intent().apply {
            putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, arrayListOf("কথা কি ভয়েস"))
        }
        shadow.receiveResult(shadow.nextStartedActivityForResult.intent, Activity.RESULT_OK, data)

        val nowMs = SystemClock.uptimeMillis()
        // Host recreated field with a different fieldId -> shows Paste chip instead of blind insert
        assertEquals(
            VoiceCommitResolution.ShowPasteChip("কথা কি ভয়েস"),
            PendingVoiceCommitStore.resolveForField("com.whatsapp", fieldId = 88, inputType = 1, isSensitiveField = false, nowMs = nowMs),
        )
        // Switching to Messenger / Companion App -> still shows Paste chip, never blind auto-inserts
        assertEquals(
            VoiceCommitResolution.ShowPasteChip("কথা কি ভয়েস"),
            PendingVoiceCommitStore.resolveForField("io.github.saidur1004.kothakey", fieldId = 77, inputType = 1, isSensitiveField = false, nowMs = nowMs),
        )
        // Explicit 1-tap paste chip consumes transcript cleanly
        assertEquals("কথা কি ভয়েস", PendingVoiceCommitStore.consumePasteChip(nowMs))
        assertNull(PendingVoiceCommitStore.peekValid(nowMs))
    }

    @Test
    fun vectorIconPainter_drawsAll27IconsWithoutException() {
        val bitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val painter = ImeVectorIconPainter()
        ImeVectorIcon.entries.forEach { icon ->
            painter.draw(canvas, icon, cx = 32f, cy = 32f, sizePx = 28f, color = 0xFFFFFFFF.toInt())
        }
        bitmap.recycle()
    }
}
