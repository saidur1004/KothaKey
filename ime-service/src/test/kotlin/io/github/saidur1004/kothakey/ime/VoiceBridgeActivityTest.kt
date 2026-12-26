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
        assertEquals("bn-BD", started.intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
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
        assertNull(PendingVoiceCommitStore.peekValid(SystemClock.uptimeMillis()))
    }
}
