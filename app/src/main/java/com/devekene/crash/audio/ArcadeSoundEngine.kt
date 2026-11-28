package com.devekene.crash.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight zero-asset PCM synthesizer for snappy arcade sound effects.
 */
class ArcadeSoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val steerBuffer: ShortArray by lazy { generateSteerSound() }
    private val nearMissBuffer: ShortArray by lazy { generateNearMissSound() }
    private val crashBuffer: ShortArray by lazy { generateCrashSound() }
    private val startBuffer: ShortArray by lazy { generateStartSound() }

    @Volatile
    var enabled: Boolean = true

    fun playSteer() {
        if (!enabled) return
        playAsync(steerBuffer)
    }

    fun playNearMiss() {
        if (!enabled) return
        playAsync(nearMissBuffer)
    }

    fun playCrash() {
        if (!enabled) return
        playAsync(crashBuffer)
    }

    fun playStart() {
        if (!enabled) return
        playAsync(startBuffer)
    }

    fun release() {
        scope.cancel()
    }

    private fun playAsync(pcm: ShortArray) {
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun generateSteerSound(): ShortArray {
        val count = (sampleRate * 0.065).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = 340.0 + (i.toDouble() / count) * 280.0
            val env = exp(-t * 42.0)
            (sin(2.0 * PI * freq * t) * env * 0.35 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun generateNearMissSound(): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = if (i < count / 2) 740.0 else 1046.5
            val localT = if (i < count / 2) t else t - 0.08
            val env = exp(-localT * 24.0)
            (sin(2.0 * PI * freq * t) * env * 0.42 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun generateCrashSound(): ShortArray {
        val count = (sampleRate * 0.36).toInt()
        val rng = Random(42)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val thump = sin(2.0 * PI * (120.0 * exp(-t * 8.0)) * t)
            val noise = (rng.nextDouble() * 2.0 - 1.0)
            val env = exp(-t * 9.5)
            ((0.55 * thump + 0.45 * noise) * env * 0.65 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateStartSound(): ShortArray {
        val count = (sampleRate * 0.24).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val segment = (i * 3) / count
            val freq = when (segment) {
                0 -> 523.25
                1 -> 659.25
                else -> 783.99
            }
            val env = exp(-((t % 0.08) * 20.0))
            (sin(2.0 * PI * freq * t) * env * 0.4 * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
