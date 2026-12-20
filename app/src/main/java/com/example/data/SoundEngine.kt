package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "SoundEngine"
private const val SAMPLE_RATE = 22050

enum class SfxType { TAP, CHECK, STREAK_UP, LEVEL_UP, POPUP, DELETE }

class SoundEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared = false

    @Volatile
    var sfxMuted: Boolean = false

    @Volatile
    var themeMuted: Boolean = false
        set(value) {
            field = value
            applyVolume()
        }

    @Volatile
    var themeVolume: Float = 0.55f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyVolume()
        }

    private val defaultLoopFile: File
        get() = File(context.filesDir, "blue_default_theme.wav")

    fun playSfx(type: SfxType) {
        if (sfxMuted) return
        scope.launch {
            try {
                val pcm = when (type) {
                    SfxType.TAP -> synthesizeNotes(listOf(660.0 to 45, 880.0 to 35), 0.16f)
                    SfxType.CHECK -> synthesizeNotes(listOf(523.25 to 55, 659.25 to 55, 1046.5 to 110), 0.24f)
                    SfxType.STREAK_UP -> synthesizeNotes(
                        listOf(523.25 to 60, 659.25 to 60, 783.99 to 60, 1046.5 to 150),
                        0.26f
                    )
                    SfxType.LEVEL_UP -> synthesizeNotes(
                        listOf(440.0 to 60, 554.37 to 60, 659.25 to 60, 880.0 to 70, 1108.73 to 180),
                        0.26f
                    )
                    SfxType.POPUP -> synthesizeNotes(listOf(784.0 to 50, 587.33 to 70), 0.2f)
                    SfxType.DELETE -> synthesizeNotes(listOf(330.0 to 60, 220.0 to 90), 0.18f)
                }
                playPcm(pcm)
            } catch (e: Exception) {
                Log.w(TAG, "SFX playback error: ${e.message}")
            }
        }
    }

    private fun synthesizeNotes(notes: List<Pair<Double, Int>>, gain: Float): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        val output = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durationMs) in notes) {
            val count = (SAMPLE_RATE * durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-4.5 * i.toDouble() / count.coerceAtLeast(1))
                // Soft blend of sine + square-ish harmonic for cute Y2K blip
                val raw = sin(2.0 * PI * freq * t) * 0.75 + sin(4.0 * PI * freq * t) * 0.25
                output[cursor++] = (raw * env * gain * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return output
    }

    private fun playPcm(samples: ShortArray) {
        val byteCount = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteCount.coerceAtLeast(256))
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 60L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
    }

    suspend fun ensureDefaultThemeLoop(): File = withContext(Dispatchers.IO) {
        if (!defaultLoopFile.exists() || defaultLoopFile.length() < 1024L) {
            generateDreamyY2kLoopWav(defaultLoopFile)
        }
        defaultLoopFile
    }

    suspend fun importCustomThemeAudio(uri: Uri, targetName: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val safeExt = targetName.substringAfterLast('.', "mp3")
                    .lowercase()
                    .takeIf { it in setOf("mp3", "wav", "m4a", "ogg", "mp4", "aac") } ?: "mp3"
                val dest = File(context.filesDir, "custom_theme_song.$safeExt")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Couldn't read that audio file"))
                Result.success(dest)
            } catch (e: Exception) {
                Log.e(TAG, "Import audio failed", e)
                Result.failure(e)
            }
        }

    fun startOrSwitchTheme(audioPath: String?, onPlayingChanged: (Boolean) -> Unit = {}) {
        scope.launch {
            val fileToPlay = if (!audioPath.isNullOrBlank() && File(audioPath).exists()) {
                File(audioPath)
            } else {
                ensureDefaultThemeLoop()
            }
            withContext(Dispatchers.Main) {
                try {
                    releaseThemePlayer()
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(fileToPlay.absolutePath)
                        isLooping = true
                        setOnPreparedListener { mp ->
                            isPrepared = true
                            applyVolume()
                            mp.start()
                            onPlayingChanged(true)
                        }
                        setOnErrorListener { _, what, extra ->
                            Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                            onPlayingChanged(false)
                            true
                        }
                        prepareAsync()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start theme player", e)
                    onPlayingChanged(false)
                }
            }
        }
    }

    fun toggleThemePlayback(audioPath: String?, onPlayingChanged: (Boolean) -> Unit) {
        val player = mediaPlayer
        if (player == null || !isPrepared) {
            startOrSwitchTheme(audioPath, onPlayingChanged)
            return
        }
        try {
            if (player.isPlaying) {
                player.pause()
                onPlayingChanged(false)
            } else {
                applyVolume()
                player.start()
                onPlayingChanged(true)
            }
        } catch (e: Exception) {
            startOrSwitchTheme(audioPath, onPlayingChanged)
        }
    }

    fun applyVolume() {
        val vol = if (themeMuted) 0f else themeVolume
        try {
            mediaPlayer?.setVolume(vol, vol)
        } catch (_: Exception) {
        }
    }

    fun isPlaying(): Boolean = try {
        mediaPlayer?.isPlaying == true
    } catch (_: Exception) {
        false
    }

    fun releaseThemePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        isPrepared = false
    }

    private fun generateDreamyY2kLoopWav(outFile: File) {
        // 8-second dreamy retro cobalt synth-bell chord progression (C5 -> Am -> F -> G)
        val bpm = 112.0
        val beatSec = 60.0 / bpm
        val totalBeats = 16
        val durationSec = totalBeats * beatSec
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = DoubleArray(numSamples)

        val chords = listOf(
            listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
            listOf(220.00, 261.63, 329.63, 392.00), // Am7
            listOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            listOf(196.00, 246.94, 293.66, 392.00)  // G6
        )
        val melody = listOf(
            523.25, 659.25, 783.99, 659.25,
            587.33, 523.25, 440.00, 523.25,
            659.25, 783.99, 880.00, 783.99,
            659.25, 587.33, 523.25, 493.88
        )

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val beatPos = t / beatSec
            val barIdx = ((beatPos / 4.0).toInt()).coerceIn(0, 3)
            val noteIdx = beatPos.toInt().coerceIn(0, melody.lastIndex)
            val beatFrac = beatPos - beatPos.toInt()

            // Soft pad chord
            val padEnv = 0.72 + 0.28 * sin(2.0 * PI * t / (beatSec * 4.0))
            var sample = 0.0
            for (freq in chords[barIdx]) {
                sample += sin(2.0 * PI * freq * t) * 0.075 * padEnv
            }

            // Cute sparkle arpeggio bell
            val bellEnv = exp(-4.8 * beatFrac)
            val mFreq = melody[noteIdx]
            sample += (sin(2.0 * PI * mFreq * t) * 0.14 + sin(4.0 * PI * mFreq * t) * 0.03) * bellEnv

            // Warm sub bass pulse
            val bassFreq = chords[barIdx].first() * 0.5
            sample += sin(2.0 * PI * bassFreq * t) * 0.09 * exp(-2.2 * (beatPos % 2.0))

            buffer[i] = sample.coerceIn(-0.95, 0.95)
        }

        val pcmBytes = ByteArray(numSamples * 2)
        val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in buffer) {
            bb.putShort((s * Short.MAX_VALUE).toInt().toShort())
        }

        val wavOut = ByteArrayOutputStream()
        val byteRate = SAMPLE_RATE * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmBytes.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(pcmBytes.size)
        }.array()
        wavOut.write(header)
        wavOut.write(pcmBytes)
        FileOutputStream(outFile).use { it.write(wavOut.toByteArray()) }
    }
}
