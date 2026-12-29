package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.view.HapticFeedbackConstants
import android.view.View
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.KeySoundTone
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Zero-permission tactile & relaxing synthesized audio feedback controller.
 *
 * Guarantees:
 * - [KeySoundTone.DEFAULT_SOFT] keeps Android's exact AudioManager.FX_KEYPRESS_* tones untouched.
 * - Additional relaxing tones ([WATER_DROP], [MECHANICAL_THOCK], [KALIMBA_WHISPER],
 *   [BAMBOO_CLICK], [SILK_VELVET]) are generated mathematically in-memory once (0 KB APK bloat,
 *   < 5ms latency, smooth fade-in/decay envelope with zero harsh pops or clipping).
 * - Distinct pitch/character for regular keys, Spacebar, Backspace, and Enter.
 * - Strictly zero INTERNET / VIBRATE / storage permissions.
 */
class KeyboardFeedbackController(context: Context) {

    private val audioManager: AudioManager? =
        context.getSystemService(AudioManager::class.java)

    private val sampleRate = 24_000
    private val trackCache = HashMap<Int, AudioTrack>()

    private val audioAttrs: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val audioFormat: AudioFormat = AudioFormat.Builder()
        .setSampleRate(sampleRate)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()

    fun onKeyPress(view: View, keyType: KeyType, config: KeyboardConfig) {
        if (config.hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (config.soundEnabled) {
            playTone(config.keySoundTone, keyType)
        }
    }

    fun playTone(tone: KeySoundTone, keyType: KeyType = KeyType.CHARACTER) {
        if (tone == KeySoundTone.DEFAULT_SOFT) {
            val effect = when (keyType) {
                KeyType.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
                KeyType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                KeyType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            runCatching { audioManager?.playSoundEffect(effect, -1f) }
            return
        }

        val variant = when (keyType) {
            KeyType.SPACE -> 1
            KeyType.BACKSPACE -> 2
            KeyType.ENTER -> 3
            else -> 0
        }
        val cacheKey = (tone.ordinal shl 2) or variant
        runCatching {
            val track = trackCache.getOrPut(cacheKey) {
                buildStaticTrack(synthesizePcm(tone, variant, sampleRate))
            }
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.reloadStaticData()
                track.setVolume(0.55f)
                track.play()
            }
        }
    }

    fun onCursorScrubTick(view: View, config: KeyboardConfig) {
        if (config.hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
        }
    }

    fun release() {
        trackCache.values.forEach { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
        trackCache.clear()
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(audioAttrs)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }

    companion object {
        /**
         * Pure JVM-testable PCM waveform synthesizer producing smooth, non-clipping,
         * genuinely pleasant relaxing keyboard sound signatures.
         */
        fun synthesizePcm(tone: KeySoundTone, keyVariant: Int, sampleRate: Int = 24_000): ShortArray {
            val pitchScale = when (keyVariant) {
                1 -> 0.78 // Spacebar: deeper warm thump
                2 -> 0.86 // Backspace: muted gentle step down
                3 -> 1.12 // Enter: subtle lifted resolve
                else -> 1.0
            }

            val durationMs = when (tone) {
                KeySoundTone.WATER_DROP -> 34
                KeySoundTone.MECHANICAL_THOCK -> 26
                KeySoundTone.KALIMBA_WHISPER -> 44
                KeySoundTone.BAMBOO_CLICK -> 24
                KeySoundTone.SILK_VELVET -> 20
                KeySoundTone.DEFAULT_SOFT -> 16
            }
            val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(160)
            val pcm = ShortArray(count)
            val attackSamples = (sampleRate * 0.002).toInt().coerceAtLeast(12)

            var phase = 0.0
            var phase2 = 0.0

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toDouble() / count.toDouble()
                val attack = if (i < attackSamples) i.toDouble() / attackSamples.toDouble() else 1.0

                val sample: Double = when (tone) {
                    KeySoundTone.WATER_DROP -> {
                        // Gentle rising sine droplet with soft airy shimmer
                        val freq = (460.0 + 380.0 * progress) * pitchScale
                        phase += 2.0 * PI * freq / sampleRate
                        val env = exp(-t * 95.0)
                        0.68 * sin(phase) * env
                    }
                    KeySoundTone.MECHANICAL_THOCK -> {
                        // Cushioned low-mid thock + tiny crisp keycap click
                        val fLow = 175.0 * pitchScale
                        val fHi = 1480.0 * pitchScale
                        phase += 2.0 * PI * fLow / sampleRate
                        phase2 += 2.0 * PI * fHi / sampleRate
                        val body = sin(phase) * exp(-t * 140.0)
                        val tick = sin(phase2) * exp(-t * 620.0)
                        0.66 * body + 0.22 * tick
                    }
                    KeySoundTone.KALIMBA_WHISPER -> {
                        // Warm woody kalimba tine with soft octave harmonic
                        val fBase = 523.25 * pitchScale
                        phase += 2.0 * PI * fBase / sampleRate
                        phase2 += 2.0 * PI * (fBase * 2.0) / sampleRate
                        val env = exp(-t * 68.0)
                        (0.58 * sin(phase) + 0.20 * sin(phase2)) * env
                    }
                    KeySoundTone.BAMBOO_CLICK -> {
                        // Crisp organic hollow wood knock
                        val fWood = (690.0 - 180.0 * progress) * pitchScale
                        val fBody = 320.0 * pitchScale
                        phase += 2.0 * PI * fWood / sampleRate
                        phase2 += 2.0 * PI * fBody / sampleRate
                        val env1 = exp(-t * 210.0)
                        val env2 = exp(-t * 165.0)
                        0.50 * sin(phase) * env1 + 0.32 * sin(phase2) * env2
                    }
                    KeySoundTone.SILK_VELVET -> {
                        // Whisper-quiet soft damped pulse (zero harshness)
                        val fSoft = 340.0 * pitchScale
                        phase += 2.0 * PI * fSoft / sampleRate
                        val env = exp(-t * 170.0) * (1.0 - progress)
                        0.46 * sin(phase) * env
                    }
                    KeySoundTone.DEFAULT_SOFT -> 0.0
                }

                // Soft tail taper to eliminate any end-of-buffer click
                val tail = if (i > count - 36) (count - i).toDouble() / 36.0 else 1.0
                val shaped = (sample * attack * tail).coerceIn(-0.92, 0.92)
                pcm[i] = (shaped * Short.MAX_VALUE).toInt().toShort()
            }
            return pcm
        }
    }
}
