package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

interface ClockFeedback {
    fun playTap(soundEnabled: Boolean, hapticsEnabled: Boolean)
    fun playLowTimeTick(soundEnabled: Boolean)
    fun playFlagFall(soundEnabled: Boolean, hapticsEnabled: Boolean)
    fun release()
}

class ClockAudioEngine(private val context: Context) : ClockFeedback {

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 44_100

    private val tapBuffer: ShortArray by lazy { generateWoodClickPcm() }
    private val lowTickBuffer: ShortArray by lazy { generateSoftTickPcm() }
    private val flagBuffer: ShortArray by lazy { generateFlagChimePcm() }

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    override fun playTap(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            playPcmAsync(tapBuffer)
        }
        if (hapticsEnabled) {
            vibrate(durationMs = 18L, amplitude = 140)
        }
    }

    override fun playLowTimeTick(soundEnabled: Boolean) {
        if (soundEnabled) {
            playPcmAsync(lowTickBuffer)
        }
    }

    override fun playFlagFall(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            playPcmAsync(flagBuffer)
        }
        if (hapticsEnabled) {
            vibrate(durationMs = 260L, amplitude = 255)
        }
    }

    override fun release() {
        runCatching { executor.shutdownNow() }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun playPcmAsync(samples: ShortArray) {
        runCatching {
            executor.execute {
                runCatching {
                    val bufferSizeBytes = samples.size * 2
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
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(bufferSizeBytes)
                        .build()

                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = (samples.size * 1000L / sampleRate) + 40L
                    Thread.sleep(durationMs)
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun generateWoodClickPcm(): ShortArray {
        val durationSec = 0.026
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 170.0)
            val wave = 0.65 * sin(2.0 * PI * 760.0 * t) +
                0.35 * sin(2.0 * PI * 1850.0 * t)
            (wave * env * Short.MAX_VALUE * 0.72).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateSoftTickPcm(): ShortArray {
        val durationSec = 0.014
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 250.0)
            val wave = sin(2.0 * PI * 1240.0 * t)
            (wave * env * Short.MAX_VALUE * 0.28).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateFlagChimePcm(): ShortArray {
        val durationSec = 0.42
        val count = (sampleRate * durationSec).toInt()
        val split = count / 2
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = if (i < split) 880.0 else 659.25
            val localT = if (i < split) t else (i - split).toDouble() / sampleRate
            val env = exp(-localT * 10.5)
            val wave = 0.75 * sin(2.0 * PI * freq * localT) +
                0.25 * sin(2.0 * PI * freq * 2.0 * localT)
            (wave * env * Short.MAX_VALUE * 0.68).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
