package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.model.AudioSourceType
import com.example.model.SynthStyle
import com.example.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Dual-mode audio engine:
 *  1. Plays remote authorized HTTPS streams (Deezer 30s MP3, iTunes 30s AAC, Audius full MP3)
 *  2. Generates & plays warm original local stereo PCM WAV compositions for SONIQ demo tracks
 */
class SoniqAudioEngine(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var preparedTrackId: String? = null
    private var onCompletionListener: (() -> Unit)? = null

    private val cacheDir: File by lazy {
        File(context.cacheDir, "soniq_audio_v1").apply { mkdirs() }
    }

    private val synthesisLocks = ConcurrentHashMap<String, Mutex>()

    fun setOnCompletionListener(listener: () -> Unit) {
        onCompletionListener = listener
    }

    suspend fun prepareAndPlay(
        track: Track,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true
    ): Result<Long> {
        return try {
            if (track.sourceType == AudioSourceType.METADATA_ONLY) {
                throw IllegalStateException("Track has no authorized playable audio stream.")
            }

            val remoteUrl = track.audioStreamUrl?.takeIf { it.isNotBlank() }
            val duration = if (remoteUrl != null) {
                prepareRemoteStream(track.id, remoteUrl, startPositionMs, autoPlay)
            } else {
                val wavFile = ensureWavFile(track)
                withContext(Dispatchers.Main) {
                    ensureActive()
                    releasePlayer()
                    val player = MediaPlayer()
                    try {
                        player.setAudioAttributes(buildAudioAttributes())
                        player.setDataSource(wavFile.absolutePath)
                        player.prepare()
                        if (!isActive) {
                            player.release()
                            throw CancellationException("Playback cancelled after prepare")
                        }
                        if (startPositionMs > 0L) {
                            player.seekTo(startPositionMs.toInt().coerceIn(0, player.duration))
                        }
                        player.setOnCompletionListener {
                            onCompletionListener?.invoke()
                        }
                        if (autoPlay) {
                            player.start()
                        }
                        mediaPlayer = player
                        preparedTrackId = track.id
                        player.duration.toLong()
                    } catch (t: Throwable) {
                        runCatching { player.release() }
                        throw t
                    }
                }
            }
            Result.success(duration)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Log.e("SoniqAudioEngine", "Playback preparation failed for ${track.id}", err)
            Result.failure(err)
        }
    }

    private suspend fun prepareRemoteStream(
        trackId: String,
        url: String,
        startPositionMs: Long,
        autoPlay: Boolean
    ): Long = withContext(Dispatchers.Main) {
        releasePlayer()
        suspendCancellableCoroutine { cont ->
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(buildAudioAttributes())
                player.setDataSource(url)
                player.setOnPreparedListener { mp ->
                    if (!cont.isActive) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    mediaPlayer = mp
                    preparedTrackId = trackId
                    if (startPositionMs > 0L && mp.duration > 0) {
                        mp.seekTo(startPositionMs.toInt().coerceIn(0, mp.duration))
                    }
                    if (autoPlay) {
                        mp.start()
                    }
                    cont.resume(mp.duration.toLong().coerceAtLeast(1L))
                }
                player.setOnCompletionListener {
                    onCompletionListener?.invoke()
                }
                player.setOnErrorListener { mp, what, extra ->
                    Log.e("SoniqAudioEngine", "Remote MediaPlayer error what=$what extra=$extra for $trackId")
                    if (cont.isActive) {
                        runCatching { mp.release() }
                        cont.resumeWithException(IllegalStateException("Stream error $what/$extra"))
                    }
                    true
                }
                player.prepareAsync()
            } catch (e: Exception) {
                runCatching { player.release() }
                if (cont.isActive) {
                    cont.resumeWithException(e)
                }
            }

            cont.invokeOnCancellation {
                runCatching {
                    player.setOnPreparedListener(null)
                    player.setOnErrorListener(null)
                    player.setOnCompletionListener(null)
                    player.release()
                }
                if (mediaPlayer === player) {
                    mediaPlayer = null
                    preparedTrackId = null
                }
            }
        }
    }

    private fun buildAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    fun play() {
        runCatching {
            mediaPlayer?.takeIf { !it.isPlaying }?.start()
        }
    }

    fun pause() {
        runCatching {
            mediaPlayer?.takeIf { it.isPlaying }?.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching {
            mediaPlayer?.let { player ->
                val clamped = positionMs.toInt().coerceIn(0, player.duration.coerceAtLeast(0))
                player.seekTo(clamped)
            }
        }
    }

    fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    fun currentPositionMs(): Long = runCatching {
        mediaPlayer?.currentPosition?.toLong() ?: 0L
    }.getOrDefault(0L)

    fun durationMs(): Long = runCatching {
        mediaPlayer?.duration?.toLong() ?: 0L
    }.getOrDefault(0L)

    fun isPrepared(trackId: String): Boolean = preparedTrackId == trackId && mediaPlayer != null

    fun releasePlayer() {
        runCatching {
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        preparedTrackId = null
    }

    private suspend fun ensureWavFile(track: Track): File = withContext(Dispatchers.IO) {
        val target = File(cacheDir, "${track.id}.wav")
        if (target.exists() && target.length() > 44_000L) {
            return@withContext target
        }
        val lock = synthesisLocks.getOrPut(track.id) { Mutex() }
        lock.withLock {
            if (target.exists() && target.length() > 44_000L) {
                return@withLock target
            }
            val tmp = File(cacheDir, "${track.id}.${System.nanoTime()}.tmp")
            try {
                synthesizeTrackToWav(track, tmp)
                ensureActive()
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                target
            } catch (t: Throwable) {
                runCatching { if (tmp.exists()) tmp.delete() }
                throw t
            }
        }
    }

    private suspend fun synthesizeTrackToWav(track: Track, outputFile: File) {
        val sampleRate = 22050
        val channels = 2
        val bitsPerSample = 16
        val durationSec = track.durationMs / 1000.0
        val totalSamples = (sampleRate * durationSec).toInt()
        val beatsPerSec = track.bpm / 60.0
        val beatDurationSec = 1.0 / beatsPerSec
        val barDurationSec = beatDurationSec * 4.0
        val chordCount = track.chordProgression.size.coerceAtLeast(1)

        val delaySamples = (sampleRate * 0.32).toInt()
        val delayL = FloatArray(delaySamples)
        val delayR = FloatArray(delaySamples)
        var delayIdx = 0

        var lpL = 0.0
        var lpR = 0.0
        val lpAlpha = when (track.synthStyle) {
            SynthStyle.LOFI_WARM -> 0.22
            SynthStyle.AMBIENT_PAD, SynthStyle.DEEP_AURORA -> 0.28
            SynthStyle.PIANO_DREAM -> 0.36
            SynthStyle.CHILLWAVE -> 0.34
            SynthStyle.SYNTH_NOCTURNE -> 0.38
        }

        val rng = Random(track.id.hashCode())
        val dataByteCount = totalSamples * channels * (bitsPerSample / 8)
        val ctx = currentCoroutineContext()

        BufferedOutputStream(FileOutputStream(outputFile), 65_536).use { out ->
            out.write(buildWavHeader(dataByteCount, sampleRate, channels, bitsPerSample))

            val pcmBuffer = ByteArray(4096)
            val byteBuf = ByteBuffer.wrap(pcmBuffer).order(ByteOrder.LITTLE_ENDIAN)

            for (i in 0 until totalSamples) {
                if ((i and 0x7FF) == 0) {
                    ctx.ensureActive()
                }
                val t = i.toDouble() / sampleRate
                val barIndex = (t / barDurationSec).toInt()
                val chord = track.chordProgression[barIndex % chordCount]
                val barPosSec = t - (barIndex * barDurationSec)
                val barProgress = barPosSec / barDurationSec
                val beatPosSec = t % beatDurationSec
                val beatIndexInBar = ((t % barDurationSec) / beatDurationSec).toInt()
                val eighthPosSec = t % (beatDurationSec * 0.5)
                val eighthStep = ((t % barDurationSec) / (beatDurationSec * 0.5)).toInt()

                val masterEnv = when {
                    t < 1.2 -> t / 1.2
                    t > durationSec - 2.4 -> ((durationSec - t) / 2.4).coerceAtLeast(0.0)
                    else -> 1.0
                }

                val padEnv = when {
                    barProgress < 0.14 -> barProgress / 0.14
                    barProgress > 0.86 -> (1.0 - barProgress) / 0.14
                    else -> 1.0
                }

                var padL = 0.0
                var padR = 0.0
                for (c in chord.indices) {
                    val freq = chord[c]
                    val detune = if (c % 2 == 0) 0.997 else 1.003
                    val shimmer = sin(2.0 * PI * 0.35 * t + c * 1.1) * 0.12
                    val osc1 = sin(2.0 * PI * freq * t)
                    val osc2 = sin(2.0 * PI * freq * detune * t + c * 0.7)
                    val harmonic = sin(2.0 * PI * freq * 2.0 * t) * 0.14
                    val voice = (osc1 * 0.55 + osc2 * 0.35 + harmonic) * padEnv
                    val pan = (c.toDouble() / (chord.size - 1).coerceAtLeast(1)).coerceIn(0.0, 1.0)
                    padL += voice * (1.0 - pan * 0.55 + shimmer * 0.25)
                    padR += voice * (0.45 + pan * 0.55 - shimmer * 0.25)
                }
                padL *= 0.11
                padR *= 0.11

                val rootFreq = chord.first() * 0.5
                val bassPulse = when (track.synthStyle) {
                    SynthStyle.SYNTH_NOCTURNE, SynthStyle.CHILLWAVE ->
                        0.55 + 0.45 * exp(-beatPosSec * 5.0)
                    else ->
                        0.72 + 0.28 * exp(-barPosSec * 1.4)
                }
                val bass = (sin(2.0 * PI * rootFreq * t) +
                    0.22 * sin(2.0 * PI * rootFreq * 2.0 * t)) * bassPulse * 0.22

                val arpPattern = intArrayOf(0, 2, 1, 3, 2, 3, 1, 0)
                val noteIdx = arpPattern[eighthStep % arpPattern.size] % chord.size
                val octaveMul = when {
                    track.synthStyle == SynthStyle.PIANO_DREAM && eighthStep % 4 == 3 -> 2.0
                    track.synthStyle == SynthStyle.SYNTH_NOCTURNE && eighthStep % 2 == 1 -> 2.0
                    else -> 1.0
                }
                val arpFreq = chord[noteIdx] * octaveMul
                val decayRate = when (track.synthStyle) {
                    SynthStyle.PIANO_DREAM -> 4.2
                    SynthStyle.LOFI_WARM -> 5.0
                    SynthStyle.AMBIENT_PAD, SynthStyle.DEEP_AURORA -> 2.6
                    SynthStyle.SYNTH_NOCTURNE -> 6.5
                    SynthStyle.CHILLWAVE -> 5.2
                }
                val arpEnv = if (track.synthStyle == SynthStyle.AMBIENT_PAD && eighthStep % 2 == 1) {
                    0.0
                } else {
                    (1.0 - exp(-eighthPosSec * 140.0)) * exp(-eighthPosSec * decayRate)
                }
                val arpTone = (sin(2.0 * PI * arpFreq * t) +
                    0.28 * sin(2.0 * PI * arpFreq * 2.0 * t) * exp(-eighthPosSec * 8.0) +
                    0.10 * sin(2.0 * PI * arpFreq * 3.0 * t) * exp(-eighthPosSec * 14.0)) * arpEnv
                val arpGain = when (track.synthStyle) {
                    SynthStyle.AMBIENT_PAD, SynthStyle.DEEP_AURORA -> 0.14
                    else -> 0.19
                }
                val arpPan = if (eighthStep % 2 == 0) 0.35 else 0.65
                val arpL = arpTone * arpGain * (1.0 - arpPan * 0.4)
                val arpR = arpTone * arpGain * (0.6 + arpPan * 0.4)

                var kick = 0.0
                var hat = 0.0
                if (track.synthStyle != SynthStyle.AMBIENT_PAD &&
                    track.synthStyle != SynthStyle.DEEP_AURORA
                ) {
                    val kickActive = beatIndexInBar == 0 || beatIndexInBar == 2 ||
                        (track.synthStyle == SynthStyle.SYNTH_NOCTURNE && beatIndexInBar == 3)
                    if (kickActive && beatPosSec < 0.22) {
                        val kickFreq = 46.0 + 95.0 * exp(-beatPosSec * 28.0)
                        kick = sin(2.0 * PI * kickFreq * beatPosSec) * exp(-beatPosSec * 14.0) * 0.24
                    }
                    if (track.synthStyle == SynthStyle.LOFI_WARM ||
                        track.synthStyle == SynthStyle.SYNTH_NOCTURNE ||
                        track.synthStyle == SynthStyle.CHILLWAVE
                    ) {
                        if (eighthStep % 2 == 1 && eighthPosSec < 0.045) {
                            val noise = rng.nextDouble(-1.0, 1.0)
                            hat = noise * exp(-eighthPosSec * 70.0) * 0.045
                        }
                    }
                }

                val vinylCrackle = if (track.synthStyle == SynthStyle.LOFI_WARM) {
                    if (rng.nextInt(900) == 0) rng.nextDouble(-0.04, 0.04) else rng.nextDouble(-0.004, 0.004)
                } else {
                    0.0
                }

                val dryL = (padL + bass + arpL + kick + hat * 0.8 + vinylCrackle) * masterEnv
                val dryR = (padR + bass + arpR + kick + hat * 1.1 + vinylCrackle) * masterEnv

                val delayedL = delayL[delayIdx].toDouble()
                val delayedR = delayR[delayIdx].toDouble()
                delayL[delayIdx] = ((dryL + delayedR * 0.34)).toFloat()
                delayR[delayIdx] = ((dryR + delayedL * 0.34)).toFloat()
                delayIdx = (delayIdx + 1) % delaySamples

                val wetL = dryL + delayedL * 0.28
                val wetR = dryR + delayedR * 0.28

                lpL += lpAlpha * (wetL - lpL)
                lpR += lpAlpha * (wetR - lpR)

                val outL = tanh(lpL * 1.15).coerceIn(-0.98, 0.98)
                val outR = tanh(lpR * 1.15).coerceIn(-0.98, 0.98)

                byteBuf.putShort((outL * Short.MAX_VALUE).toInt().toShort())
                byteBuf.putShort((outR * Short.MAX_VALUE).toInt().toShort())

                if (byteBuf.remaining() == 0) {
                    out.write(pcmBuffer, 0, byteBuf.position())
                    byteBuf.clear()
                }
            }
            if (byteBuf.position() > 0) {
                out.write(pcmBuffer, 0, byteBuf.position())
            }
        }
    }

    private fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val totalSize = dataSize + 36
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }.array()
    }
}
