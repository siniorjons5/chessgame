package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class ChessSoundPlayer {

    companion object {
        private const val SAMPLE_RATE = 22050
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val movePcm: ShortArray by lazy { synthesizeWoodTap(durationMs = 75, baseFreq = 260.0, clickFreq = 920.0, gain = 0.65) }
    private val capturePcm: ShortArray by lazy { synthesizeWoodTap(durationMs = 115, baseFreq = 175.0, clickFreq = 680.0, gain = 0.85) }
    private val castlePcm: ShortArray by lazy { synthesizeDoubleTap() }
    private val checkPcm: ShortArray by lazy { synthesizeAlertChord(freqs = doubleArrayOf(587.33, 880.0), durationMs = 220) }
    private val gameOverPcm: ShortArray by lazy { synthesizeVictoryFanfare() }
    private val chatPcm: ShortArray by lazy { synthesizeAlertChord(freqs = doubleArrayOf(784.0, 1046.5), durationMs = 140) }

    fun playMove() = playPcmAsync(movePcm)
    fun playCapture() = playPcmAsync(capturePcm)
    fun playCastle() = playPcmAsync(castlePcm)
    fun playCheck() = playPcmAsync(checkPcm)
    fun playGameOver() = playPcmAsync(gameOverPcm)
    fun playChatPing() = playPcmAsync(chatPcm)

    fun release() {
        scope.cancel()
    }

    private fun playPcmAsync(samples: ShortArray) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val byteSize = samples.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize.coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 60L
                kotlinx.coroutines.delay(durationMs)
            } catch (_: Exception) {
                // Ignore audio playback errors on devices without audio output
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    private fun synthesizeWoodTap(
        durationMs: Int,
        baseFreq: Double,
        clickFreq: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val bodyEnv = exp(-t * 46.0)
            val clickEnv = exp(-t * 150.0)
            val wave = 0.65 * sin(2.0 * PI * baseFreq * t) * bodyEnv +
                0.35 * sin(2.0 * PI * clickFreq * t) * clickEnv +
                0.20 * sin(2.0 * PI * (baseFreq * 2.15) * t) * exp(-t * 80.0)
            val sample = (wave * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeDoubleTap(): ShortArray {
        val tap1 = synthesizeWoodTap(durationMs = 70, baseFreq = 240.0, clickFreq = 860.0, gain = 0.65)
        val gap = ShortArray((SAMPLE_RATE * 55) / 1000)
        val tap2 = synthesizeWoodTap(durationMs = 80, baseFreq = 290.0, clickFreq = 980.0, gain = 0.72)
        return tap1 + gap + tap2
    }

    private fun synthesizeAlertChord(freqs: DoubleArray, durationMs: Int): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val decay = exp(-t * 14.0)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            val wave = (sum / freqs.size) * attack * decay
            out[i] = (wave * 0.55 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeVictoryFanfare(): ShortArray {
        val n1 = synthesizeAlertChord(doubleArrayOf(523.25), 110)
        val n2 = synthesizeAlertChord(doubleArrayOf(659.25), 110)
        val n3 = synthesizeAlertChord(doubleArrayOf(783.99, 1046.50), 260)
        return n1 + n2 + n3
    }
}
