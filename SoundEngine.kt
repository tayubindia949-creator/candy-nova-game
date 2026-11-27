package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.GameSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var settings = GameSettings()

    @Volatile
    private var musicTrack: AudioTrack? = null

    @Volatile
    private var isAppForeground = true

    private val sampleRate = 22050

    // Pre-synthesized crisp PCM sound clips
    private val swapClip: ShortArray by lazy { synthesizeChime(listOf(440.0, 587.33), 90, 0.28) }
    private val invalidClip: ShortArray by lazy { synthesizeChime(listOf(220.0, 185.0), 140, 0.25) }
    private val clickClip: ShortArray by lazy { synthesizeTone(660.0, 45, 0.22) }
    private val specialClip: ShortArray by lazy {
        synthesizeChime(listOf(523.25, 659.25, 783.99, 1046.5), 240, 0.35)
    }
    private val winClip: ShortArray by lazy {
        synthesizeChime(listOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 420, 0.38)
    }
    private val loseClip: ShortArray by lazy {
        synthesizeChime(listOf(392.0, 349.23, 311.13, 261.63), 380, 0.30)
    }

    private val pentatonicHz = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66)

    fun updateSettings(newSettings: GameSettings) {
        val musicChanged = settings.musicEnabled != newSettings.musicEnabled ||
            settings.musicVolume != newSettings.musicVolume
        settings = newSettings
        if (musicChanged) {
            syncMusicPlayback()
        }
    }

    fun onForegroundChanged(foreground: Boolean) {
        isAppForeground = foreground
        syncMusicPlayback()
    }

    fun playClick() = playClip(clickClip)
    fun playSwap() = playClip(swapClip)
    fun playInvalidSwap() = playClip(invalidClip)
    fun playSpecialBlast() = playClip(specialClip)
    fun playWin() = playClip(winClip)
    fun playGameOver() = playClip(loseClip)

    fun playMatch(comboStep: Int) {
        if (!settings.soundEnabled || settings.soundVolume <= 0.01f) return
        val idx = (comboStep - 1).coerceIn(0, pentatonicHz.lastIndex)
        val root = pentatonicHz[idx]
        val fifth = root * 1.5
        val clip = synthesizeChime(listOf(root, fifth), 150, 0.30)
        playClip(clip)
    }

    private fun playClip(pcm: ShortArray) {
        if (!settings.soundEnabled || settings.soundVolume <= 0.01f) return
        val vol = settings.soundVolume
        scope.launch {
            try {
                val bufferBytes = pcm.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(bufferBytes)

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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume(vol)
                track.play()
                val durationMs = (pcm.size * 1000L / sampleRate) + 80L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Safe no-op in headless/test environments
            }
        }
    }

    private fun syncMusicPlayback() {
        scope.launch {
            try {
                val shouldPlay = isAppForeground && settings.musicEnabled && settings.musicVolume > 0.01f
                if (!shouldPlay) {
                    musicTrack?.let { track ->
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.pause()
                        }
                    }
                    return@launch
                }

                if (musicTrack == null) {
                    val loopSamples = synthesizeAmbientSpaceLoop()
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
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
                        .setBufferSizeInBytes(loopSamples.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(loopSamples, 0, loopSamples.size)
                    track.setLoopPoints(0, loopSamples.size, -1)
                    musicTrack = track
                }

                musicTrack?.let { track ->
                    track.setVolume(settings.musicVolume * 0.45f)
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                }
            } catch (_: Throwable) {
                // Safe fallback if audio hardware unavailable
            }
        }
    }

    fun release() {
        try {
            musicTrack?.stop()
            musicTrack?.release()
            musicTrack = null
        } catch (_: Throwable) {
        }
    }

    private fun synthesizeTone(freqHz: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-5.5 * i / count.toDouble())
            val wave = sin(2.0 * PI * freqHz * t)
            (wave * env * amplitude * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeChime(freqs: List<Double>, totalMs: Int, amplitude: Double): ShortArray {
        val count = (sampleRate * totalMs) / 1000
        val stepLen = count / freqs.size.coerceAtLeast(1)
        return ShortArray(count) { i ->
            val noteIdx = (i / stepLen.coerceAtLeast(1)).coerceIn(0, freqs.lastIndex)
            val localPos = (i - noteIdx * stepLen).toDouble() / stepLen.coerceAtLeast(1)
            val env = (1.0 - (localPos * 0.65)) * sin(PI * localPos.coerceIn(0.0, 1.0)).coerceAtLeast(0.1)
            val t = i.toDouble() / sampleRate
            val f = freqs[noteIdx]
            val wave = 0.78 * sin(2.0 * PI * f * t) + 0.22 * sin(2.0 * PI * (f * 2.0) * t)
            (wave * env * amplitude * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeAmbientSpaceLoop(): ShortArray {
        // 8-second gentle dream-synth progression: Fmaj7 -> G6 -> Em7 -> Am7
        val durationSec = 8
        val totalSamples = sampleRate * durationSec
        val chordRoots = arrayOf(
            doubleArrayOf(174.61, 261.63, 329.63, 440.0), // Fmaj7
            doubleArrayOf(196.00, 293.66, 392.00, 493.88), // G6
            doubleArrayOf(164.81, 246.94, 329.63, 392.00), // Em7
            doubleArrayOf(220.00, 261.63, 329.63, 440.00)  // Am7
        )
        val melody = doubleArrayOf(
            523.25, 659.25, 587.33, 523.25,
            587.33, 783.99, 659.25, 587.33,
            493.88, 659.25, 587.33, 493.88,
            523.25, 659.25, 880.00, 659.25
        )
        val chordSamples = totalSamples / chordRoots.size
        val noteSamples = totalSamples / melody.size

        return ShortArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            val chordIdx = (i / chordSamples).coerceIn(0, chordRoots.lastIndex)
            val chordLocal = (i % chordSamples).toDouble() / chordSamples
            val padEnv = sin(PI * chordLocal).coerceIn(0.0, 1.0)
            var padSum = 0.0
            for (f in chordRoots[chordIdx]) {
                padSum += sin(2.0 * PI * f * t)
            }
            val pad = (padSum / 4.0) * padEnv * 0.14

            val noteIdx = (i / noteSamples).coerceIn(0, melody.lastIndex)
            val noteLocal = (i % noteSamples).toDouble() / noteSamples
            val bellEnv = exp(-4.2 * noteLocal) * sin(PI * noteLocal.coerceAtMost(0.5))
            val bell = sin(2.0 * PI * melody[noteIdx] * t) * bellEnv * 0.12

            ((pad + bell) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
