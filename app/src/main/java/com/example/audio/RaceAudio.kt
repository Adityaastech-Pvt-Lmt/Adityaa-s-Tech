package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.RaceEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural PCM sound effects synthesized off the main thread.
 * Zero external audio files required, safe across emulators and devices.
 */
class RaceAudio {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    fun play(event: RaceEvent) {
        if (!enabled) return
        scope.launch {
            runCatching {
                when (event) {
                    RaceEvent.COUNTDOWN_TICK -> playTone(520f, 520f, 95, 0.22f)
                    RaceEvent.COUNTDOWN_GO -> playTone(880f, 1180f, 220, 0.28f)
                    RaceEvent.COIN -> playTone(980f, 1480f, 95, 0.22f)
                    RaceEvent.NITRO_PICKUP -> playTone(440f, 980f, 180, 0.24f)
                    RaceEvent.SHIELD_PICKUP -> playTone(580f, 1080f, 200, 0.24f)
                    RaceEvent.SHIELD_BREAK -> playTone(660f, 220f, 190, 0.26f)
                    RaceEvent.BOOST_PAD -> playTone(320f, 1200f, 210, 0.26f)
                    RaceEvent.NITRO_ENGAGE -> playWhoosh(240, 0.20f)
                    RaceEvent.NEAR_MISS -> playTone(740f, 1120f, 120, 0.20f)
                    RaceEvent.CHECKPOINT -> {
                        playTone(659f, 880f, 110, 0.22f)
                        playTone(880f, 1318f, 170, 0.24f)
                    }
                    RaceEvent.CRASH -> playCrash(240, 0.32f)
                    RaceEvent.GAME_OVER -> playTone(340f, 130f, 380, 0.26f)
                }
            }
        }
    }

    private fun playTone(startFreq: Float, endFreq: Float, durationMs: Int, gain: Float) {
        val sampleCount = (sampleRate * durationMs) / 1000
        if (sampleCount <= 0) return
        val pcm = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val t = i.toFloat() / sampleCount
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - t) * (1f - (1f - t) * 0.25f)
            val s = sin(phase).toFloat() * env * gain
            pcm[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writeBuffer(pcm)
    }

    private fun playCrash(durationMs: Int, gain: Float) {
        val sampleCount = (sampleRate * durationMs) / 1000
        if (sampleCount <= 0) return
        val pcm = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val t = i.toFloat() / sampleCount
            val env = (1f - t) * (1f - t)
            phase += 2.0 * PI * (120.0 - 75.0 * t) / sampleRate
            val rumble = sin(phase).toFloat() * 0.6f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.65f
            val s = (rumble + noise) * env * gain
            pcm[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writeBuffer(pcm)
    }

    private fun playWhoosh(durationMs: Int, gain: Float) {
        val sampleCount = (sampleRate * durationMs) / 1000
        if (sampleCount <= 0) return
        val pcm = ShortArray(sampleCount)
        var last = 0f
        for (i in 0 until sampleCount) {
            val t = i.toFloat() / sampleCount
            val env = sin(t * PI).toFloat()
            val white = Random.nextFloat() * 2f - 1f
            last = last * 0.72f + white * 0.28f
            val s = last * env * gain
            pcm[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        writeBuffer(pcm)
    }

    private fun writeBuffer(pcm: ShortArray) {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteSize.coerceAtLeast(AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }
}
