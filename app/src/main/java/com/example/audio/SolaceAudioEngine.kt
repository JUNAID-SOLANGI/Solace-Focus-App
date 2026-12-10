package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.SoundMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes gentle ambient soundscapes (rain, wind, birds) and the
 * 4-note completion chime using Android's AudioTrack, with zero bundled audio files.
 */
class SolaceAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var currentMode: SoundMode = SoundMode.OFF

    fun syncAmbient(shouldPlay: Boolean, mode: SoundMode) {
        val target = if (shouldPlay) mode else SoundMode.OFF
        if (target == currentMode) return
        currentMode = target
        ambientJob?.cancel()
        ambientJob = null
        if (target == SoundMode.OFF) return

        ambientJob = scope.launch {
            runAmbientLoop(target)
        }
    }

    fun playCompletionChime() {
        scope.launch {
            val sampleRate = 22050
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            val noteGapSec = 0.17
            val noteLenSec = 1.25
            val totalSamples = ((noteGapSec * (notes.size - 1) + noteLenSec) * sampleRate).toInt()
            val pcm = ShortArray(totalSamples)

            for ((idx, freq) in notes.withIndex()) {
                val startSample = (idx * noteGapSec * sampleRate).toInt()
                val lenSamples = (noteLenSec * sampleRate).toInt()
                for (i in 0 until lenSamples) {
                    val outIdx = startSample + i
                    if (outIdx >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val attack = (t / 0.02).coerceAtMost(1.0)
                    val decay = exp(-3.8 * t)
                    val env = attack * decay * 0.22
                    val sample = sin(2.0 * PI * freq * t) * env
                    val mixed = pcm[outIdx] + (sample * Short.MAX_VALUE).toInt()
                    pcm[outIdx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .build()
            }.getOrNull() ?: return@launch

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(((totalSamples.toDouble() / sampleRate) * 1000).toLong() + 100)
            } catch (_: Exception) {
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    private fun CoroutineScope.runAmbientLoop(mode: SoundMode) {
        val sampleRate = 22050
        val chunkFrames = 2048
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
        }.getOrNull() ?: return

        try {
            track.play()
            val buffer = ShortArray(chunkFrames)
            var lp = 0.0
            var hpPrevIn = 0.0
            var hpPrevOut = 0.0
            var sampleCounter = 0L

            // Bird chirp state
            var nextChirpAt = (sampleRate * 1.2).toLong()
            var chirpBaseFreq = 2600.0
            var chirpNotesLeft = 0
            var chirpNoteSamples = 0
            var chirpNoteLen = (sampleRate * 0.09).toInt()
            var chirpGapSamples = 0

            while (isActive) {
                for (i in 0 until chunkFrames) {
                    val t = sampleCounter.toDouble() / sampleRate
                    val fadeIn = (t / 0.8).coerceAtMost(1.0)
                    val white = Random.nextDouble(-1.0, 1.0)

                    val signal = when (mode) {
                        SoundMode.RAIN -> {
                            lp += 0.28 * (white - lp)
                            val hp = 0.88 * (hpPrevOut + lp - hpPrevIn)
                            hpPrevIn = lp
                            hpPrevOut = hp
                            hp * 0.22
                        }

                        SoundMode.WIND -> {
                            lp += 0.055 * (white - lp)
                            val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.11 * t)
                            lp * 0.24 * lfo
                        }

                        SoundMode.BIRDS -> {
                            lp += 0.04 * (white - lp)
                            var bird = 0.0
                            if (sampleCounter >= nextChirpAt && chirpNotesLeft == 0 && chirpGapSamples == 0) {
                                chirpBaseFreq = 2300.0 + Random.nextDouble() * 1700.0
                                chirpNotesLeft = 2 + Random.nextInt(3)
                                chirpNoteSamples = 0
                                chirpNoteLen = (sampleRate * (0.075 + Random.nextDouble() * 0.035)).toInt()
                            }
                            if (chirpGapSamples > 0) {
                                chirpGapSamples--
                            } else if (chirpNotesLeft > 0) {
                                val nt = chirpNoteSamples.toDouble() / chirpNoteLen
                                val freq = chirpBaseFreq * (1.0 + 0.35 * nt)
                                val env = sin(PI * nt)
                                bird = sin(2.0 * PI * freq * (chirpNoteSamples.toDouble() / sampleRate)) * env * 0.09
                                chirpNoteSamples++
                                if (chirpNoteSamples >= chirpNoteLen) {
                                    chirpNotesLeft--
                                    chirpNoteSamples = 0
                                    if (chirpNotesLeft > 0) {
                                        chirpGapSamples = (sampleRate * 0.055).toInt()
                                    } else {
                                        nextChirpAt = sampleCounter + (sampleRate * (1.6 + Random.nextDouble() * 2.4)).toLong()
                                    }
                                }
                            }
                            lp * 0.08 + bird
                        }

                        SoundMode.OFF -> 0.0
                    }

                    val clamped = (signal * fadeIn).coerceIn(-0.95, 0.95)
                    buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                    sampleCounter++
                }
                track.write(buffer, 0, buffer.size)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    fun release() {
        ambientJob?.cancel()
        scope.cancel()
    }
}
