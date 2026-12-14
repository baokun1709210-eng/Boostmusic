package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDecoder
import com.example.audio.AudioExporter
import com.example.audio.DecodedAudio
import com.example.audio.RealtimeAudioPlayer
import com.example.model.DspConstants
import com.example.model.DspState
import com.example.model.ExportFormat
import com.example.model.SplitMode
import com.example.model.StudioTab
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BoostProViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(DspState())
    val state: StateFlow<DspState> = _state.asStateFlow()

    private val _activeTab = MutableStateFlow(StudioTab.PLAY)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var decodedAudio: DecodedAudio? = null
    private var sourceUri: Uri? = null

    private val player = RealtimeAudioPlayer(
        getState = { _state.value },
        onPositionChanged = { posMs ->
            _state.update { it.copy(currentPosMs = posMs) }
        },
        onPlaybackCompleted = {
            _state.update { it.copy(isPlaying = false, currentPosMs = 0L) }
        }
    )

    val spectrumBars: StateFlow<FloatArray> = player.spectrumBars

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun showToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    fun loadAudioUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(isLoadingFile = true) }
            try {
                player.stop()
                val audio = AudioDecoder.decodeUri(app, uri)
                decodedAudio = audio
                sourceUri = uri
                player.setAudio(audio)
                _state.update {
                    it.copy(
                        fileName = audio.fileName,
                        fileSizeBytes = audio.fileSizeBytes,
                        mimeType = audio.mimeType,
                        sampleRate = audio.sampleRate,
                        durationMs = audio.durationMs,
                        currentPosMs = 0L,
                        isLoaded = true,
                        isLoadingFile = false,
                        isPlaying = false
                    )
                }
                showToast("✅ Đã tải: ${audio.fileName}")
            } catch (e: Throwable) {
                _state.update { it.copy(isLoadingFile = false) }
                showToast("❌ Không đọc được file: ${e.message ?: "Lỗi định dạng"}")
            }
        }
    }

    fun togglePlay() {
        if (decodedAudio == null) return
        if (_state.value.isPlaying) {
            player.pause()
            _state.update { it.copy(isPlaying = false) }
        } else {
            player.play()
            _state.update { it.copy(isPlaying = true) }
        }
    }

    fun seekToMs(posMs: Long) {
        player.seekToMs(posMs)
    }

    fun seekRelativeMs(deltaMs: Long) {
        player.seekRelativeMs(deltaMs)
    }

    fun toggleLoop() {
        val next = !_state.value.loop
        _state.update { it.copy(loop = next) }
        showToast(if (next) "🔁 Bật lặp" else "🔁 Tắt lặp")
    }

    fun downloadOriginalFile() {
        val uri = sourceUri ?: return
        val app = getApplication<Application>()
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = _state.value.mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "Chia sẻ / Lưu file gốc").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(chooser)
        }.onFailure {
            showToast("❌ Không thể chia sẻ file gốc")
        }
    }

    fun updateState(transform: (DspState) -> DspState) {
        _state.update(transform)
    }

    fun applyBoostPreset(key: String) {
        val entry = DspConstants.BOOST_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🎛️ Preset: ${entry.first}")
    }

    fun applyBrightPreset(key: String) {
        val entry = DspConstants.BRIGHT_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("✨ Brightness: ${entry.first}")
    }

    fun applyVocalPreset(key: String) {
        val entry = DspConstants.VOCAL_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🎤 Vocal: ${entry.first}")
    }

    fun applyPreampPreset(key: String) {
        val entry = DspConstants.PREAMP_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🎙️ Preamp: ${entry.first}")
    }

    fun applyEqPreset(key: String) {
        val entry = DspConstants.EQ_PRESETS[key] ?: return
        val bands = entry.second
        _state.update {
            if (bands != null) it.copy(eqPreset = key, eqBands = bands)
            else it.copy(eqPreset = key)
        }
        showToast("🎚️ EQ: ${entry.first}")
    }

    fun updateEqBand(index: Int, value: Float) {
        _state.update { s ->
            val updated = s.eqBands.toMutableList()
            if (index in updated.indices) updated[index] = value
            s.copy(eqBands = updated, eqPreset = "custom")
        }
    }

    fun applyVoicePreset(key: String) {
        val entry = DspConstants.VOICE_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🗣️ Giọng: ${entry.first}")
    }

    fun applyCompPreset(key: String) {
        val entry = DspConstants.COMP_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🎚️ Comp: ${entry.first}")
    }

    fun applySpatialPreset(key: String) {
        val entry = DspConstants.SPATIAL_PRESETS[key] ?: return
        _state.update(entry.second)
        showToast("🌌 Không gian: ${entry.first}")
    }

    fun setSplitMode(mode: SplitMode) {
        _state.update { it.copy(splitMode = mode) }
        showToast("✂️ ${mode.label}")
    }

    fun resetAll() {
        _state.update { s ->
            DspState(
                fileName = s.fileName,
                fileSizeBytes = s.fileSizeBytes,
                mimeType = s.mimeType,
                sampleRate = s.sampleRate,
                durationMs = s.durationMs,
                currentPosMs = s.currentPosMs,
                isLoaded = s.isLoaded,
                isPlaying = s.isPlaying
            )
        }
        showToast("🔄 Đã reset toàn bộ")
    }

    fun suggestedExportFileName(quickMp3: Boolean = false): String {
        val base = decodedAudio?.fileName?.substringBeforeLast('.')?.ifBlank { "audio" } ?: "audio"
        val ext = if (quickMp3) "mp3" else _state.value.exportFormat.ext
        return "boostedHQ_${base}.${ext}"
    }

    fun exportAudio(targetUri: Uri? = null, quickMp3: Boolean = false) {
        val audio = decodedAudio
        if (audio == null) {
            showToast("❌ Chưa chọn file")
            return
        }
        if (_state.value.isExporting) return

        val app = getApplication<Application>()
        val exportState = if (quickMp3) {
            _state.value.copy(
                exportFormat = ExportFormat.MP3,
                exportBitrate = 320,
                exportSampleRate = 48000
            )
        } else {
            _state.value
        }

        viewModelScope.launch {
            _state.update { it.copy(isExporting = true, exportProgress = 0f) }
            showToast("⏳ Đang render chất lượng cao... vui lòng chờ")
            try {
                val result = AudioExporter.exportToDownloadsOrUri(
                    context = app,
                    decoded = audio,
                    state = exportState,
                    targetUri = targetUri,
                    onProgress = { p ->
                        _state.update { it.copy(exportProgress = p) }
                    }
                )
                val mb = String.format("%.2f", result.sizeBytes / 1_048_576.0)
                val srKhz = exportState.exportSampleRate / 1000.0
                showToast("✅ Đã lưu ${result.fileName} (${result.description} · ${srKhz}kHz · $mb MB)")
            } catch (e: Throwable) {
                showToast("❌ Lỗi xuất file: ${e.message ?: "Không xác định"}")
            } finally {
                _state.update { it.copy(isExporting = false, exportProgress = 0f) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        player.release()
    }
}
