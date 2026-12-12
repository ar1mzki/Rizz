package com.example.media

import android.content.Context
import android.net.Uri
import com.example.domain.MusicTrackPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SynthesizedMusicGenerator {

    private const val SAMPLE_RATE = 44100
    private const val CHANNELS = 1

    suspend fun getOrGenerateBgmUri(
        context: Context,
        preset: MusicTrackPreset,
        customAudioUri: Uri?
    ): Uri? = withContext(Dispatchers.IO) {
        when (preset) {
            MusicTrackPreset.NONE -> null
            MusicTrackPreset.CUSTOM_AUDIO -> customAudioUri
            else -> {
                val outFile = File(context.cacheDir, "bgm_${preset.name.lowercase()}.wav")
                if (!outFile.exists() || outFile.length() < 1024L) {
                    writeLoopWav(outFile, preset)
                }
                Uri.fromFile(outFile)
            }
        }
    }

    private fun writeLoopWav(file: File, preset: MusicTrackPreset) {
        val durationSec = 8.0
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val dataBytes = numSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataBytes)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * CHANNELS * 2)
            putShort((CHANNELS * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(dataBytes)
        }.array()

        val bpm = preset.bpm.coerceAtLeast(80)
        val beatDuration = 60.0 / bpm
        val pcmBuffer = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val beatPos = (t % beatDuration) / beatDuration
            val barBeat = ((t / beatDuration).toInt()) % 4

            val sample = when (preset) {
                MusicTrackPreset.PHONK_DRIVE -> {
                    val kickEnv = exp(-beatPos * 9.0)
                    val kick = sin(2.0 * PI * (55.0 + 90.0 * exp(-beatPos * 18.0)) * t) * kickEnv
                    val cowbellFreq = when (barBeat) {
                        0 -> 523.25
                        1 -> 587.33
                        2 -> 659.25
                        else -> 493.88
                    }
                    val cowbell = sin(2.0 * PI * cowbellFreq * t) * exp(-beatPos * 6.0) * 0.35
                    (kick * 0.45 + cowbell) * 0.45
                }
                MusicTrackPreset.MEME_BOUNCE -> {
                    val noteFreq = when ((t / (beatDuration / 2.0)).toInt() % 8) {
                        0 -> 392.0
                        1 -> 440.0
                        2 -> 523.25
                        3 -> 440.0
                        4 -> 587.33
                        5 -> 523.25
                        6 -> 440.0
                        else -> 329.63
                    }
                    val pluckEnv = exp(-((t % (beatDuration / 2.0)) / (beatDuration / 2.0)) * 7.5)
                    val pluck = sin(2.0 * PI * noteFreq * t) * pluckEnv
                    val bass = sin(2.0 * PI * 130.81 * t) * exp(-beatPos * 5.0) * 0.4
                    (pluck * 0.5 + bass) * 0.45
                }
                MusicTrackPreset.CINEMATIC_RISE -> {
                    val chordBase = if (barBeat < 2) 146.83 else 174.61
                    val pad = (sin(2.0 * PI * chordBase * t) +
                        0.6 * sin(2.0 * PI * chordBase * 1.5 * t) +
                        0.4 * sin(2.0 * PI * chordBase * 2.0 * t)) * 0.25
                    val pulse = sin(2.0 * PI * 73.42 * t) * exp(-beatPos * 4.5) * 0.4
                    (pad + pulse) * 0.45
                }
                else -> { // LOFI_CHILL
                    val root = if (barBeat < 2) 220.0 else 196.0
                    val warm = sin(2.0 * PI * root * t) * 0.25 +
                        sin(2.0 * PI * root * 1.25 * t) * 0.18 +
                        sin(2.0 * PI * root * 1.5 * t) * 0.15
                    val softKick = sin(2.0 * PI * 62.0 * t) * exp(-beatPos * 7.0) * 0.25
                    (warm + softKick) * 0.4
                }
            }

            val pcmShort = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            pcmBuffer.putShort(pcmShort)
        }

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
        }
    }
}
