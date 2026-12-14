package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.DspState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.pow

/**
 * Streams decoded stereo Float32 audio through AudioDspEngine to Android AudioTrack
 * in real time, supporting pitch/rate resampling, seeking, loop, and live 24-bar metering.
 */
class RealtimeAudioPlayer(
    private val getState: () -> DspState,
    private val onPositionChanged: (Long) -> Unit,
    private val onPlaybackCompleted: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var decoded: DecodedAudio? = null
    private var dspEngine: AudioDspEngine? = null

    @Volatile
    private var playPositionSamples: Double = 0.0

    @Volatile
    private var isPlayingFlag: Boolean = false

    private val _spectrumBars = MutableStateFlow(FloatArray(24) { 0.08f })
    val spectrumBars: StateFlow<FloatArray> = _spectrumBars.asStateFlow()

    fun setAudio(audio: DecodedAudio) {
        stop()
        decoded = audio
        playPositionSamples = 0.0
        dspEngine = AudioDspEngine(audio.sampleRate)
        _spectrumBars.value = FloatArray(24) { 0.08f }
    }

    fun play() {
        val audio = decoded ?: return
        if (isPlayingFlag) return
        if (playPositionSamples >= audio.left.size - 1) {
            playPositionSamples = 0.0
        }
        isPlayingFlag = true
        startPlaybackLoop(audio)
    }

    fun pause() {
        isPlayingFlag = false
        playJob?.cancel()
        playJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
        }
        _spectrumBars.value = FloatArray(24) { 0.08f }
    }

    fun stop() {
        isPlayingFlag = false
        playJob?.cancel()
        playJob = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        playPositionSamples = 0.0
        _spectrumBars.value = FloatArray(24) { 0.08f }
    }

    fun seekToMs(positionMs: Long) {
        val audio = decoded ?: return
        val maxSamples = (audio.left.size - 1).coerceAtLeast(0).toDouble()
        val targetSample = ((positionMs / 1000.0) * audio.sampleRate).coerceIn(0.0, maxSamples)
        playPositionSamples = targetSample
        onPositionChanged(positionMs.coerceIn(0L, audio.durationMs))
    }

    fun seekRelativeMs(deltaMs: Long) {
        val audio = decoded ?: return
        val currentMs = ((playPositionSamples / audio.sampleRate) * 1000.0).toLong()
        seekToMs((currentMs + deltaMs).coerceIn(0L, audio.durationMs))
    }

    private fun ensureAudioTrack(sampleRate: Int): AudioTrack {
        val existing = audioTrack
        if (existing != null && existing.sampleRate == sampleRate && existing.state == AudioTrack.STATE_INITIALIZED) {
            return existing
        }
        runCatching { existing?.release() }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_FLOAT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        return track
    }

    private fun startPlaybackLoop(audio: DecodedAudio) {
        playJob?.cancel()
        val track = ensureAudioTrack(audio.sampleRate)
        val engine = dspEngine ?: AudioDspEngine(audio.sampleRate).also { dspEngine = it }
        engine.setSampleRate(audio.sampleRate)

        track.play()

        playJob = scope.launch {
            val blockSize = 1024
            val blockL = FloatArray(blockSize)
            val blockR = FloatArray(blockSize)
            val interleaved = FloatArray(blockSize * 2)
            val totalSamples = audio.left.size
            var lastUiUpdateMs = 0L

            while (isActive && isPlayingFlag) {
                val state = getState()
                val speed = (state.rate * 2f.pow(state.pitch / 12f)).toDouble().coerceIn(0.25, 4.0)

                if (playPositionSamples >= totalSamples) {
                    if (state.loop) {
                        playPositionSamples = 0.0
                        engine.reset()
                    } else {
                        isPlayingFlag = false
                        playPositionSamples = 0.0
                        onPositionChanged(0L)
                        onPlaybackCompleted()
                        break
                    }
                }

                var framesWritten = 0
                for (i in 0 until blockSize) {
                    val idx = playPositionSamples.toInt()
                    if (idx >= totalSamples) break
                    val idxNext = min(idx + 1, totalSamples - 1)
                    val frac = (playPositionSamples - idx).toFloat()
                    blockL[i] = audio.left[idx] * (1f - frac) + audio.left[idxNext] * frac
                    blockR[i] = audio.right[idx] * (1f - frac) + audio.right[idxNext] * frac
                    playPositionSamples += speed
                    framesWritten++
                }

                if (framesWritten == 0) continue

                engine.processBlock(blockL, blockR, framesWritten, state, includeKhang = false)

                // Interleave stereo float PCM
                for (i in 0 until framesWritten) {
                    interleaved[i * 2] = blockL[i]
                    interleaved[i * 2 + 1] = blockR[i]
                }

                // Update 24-band spectrum meter
                _spectrumBars.value = SpectrumMeter.computeBars(blockL, blockR, framesWritten, audio.sampleRate)

                // Write to AudioTrack (blocking write paces the loop naturally)
                val written = track.write(interleaved, 0, framesWritten * 2, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    delay(10)
                }

                val now = System.currentTimeMillis()
                if (now - lastUiUpdateMs >= 80L) {
                    lastUiUpdateMs = now
                    val posMs = ((playPositionSamples / audio.sampleRate) * 1000.0).toLong()
                        .coerceIn(0L, audio.durationMs)
                    onPositionChanged(posMs)
                }
            }
        }
    }

    fun release() {
        stop()
    }
}
