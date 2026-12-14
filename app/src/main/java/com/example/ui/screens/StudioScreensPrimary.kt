package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DspConstants
import com.example.model.DspState
import com.example.ui.components.BrandGradient
import com.example.ui.components.PresetGrid
import com.example.ui.components.SpectrumMeterView
import com.example.ui.components.StageGlowBanner
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioHintText
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.StudioToggleRow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.TextMuted
import com.example.viewmodel.BoostProViewModel
import kotlin.math.roundToInt

fun fmtTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${s.toString().padStart(2, '0')}"
}

fun fmtSizeBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1_048_576L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.2f MB", bytes / 1_048_576.0)
    }
}

private fun snap(value: Float, step: Float): Float {
    return (value / step).roundToInt() * step
}

@Composable
fun PlayTabScreen(
    state: DspState,
    spectrumBars: FloatArray,
    onPickFile: () -> Unit,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "📁 Chọn file") {
        val dropShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dropShape)
                .background(Color.Black.copy(alpha = 0.25f))
                .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.22f)), dropShape)
                .clickable(enabled = !state.isLoadingFile) { onPickFile() }
                .testTag("pick_audio_button")
                .padding(vertical = 22.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.isLoadingFile) {
                    CircularProgressIndicator(
                        color = NeonCrimson,
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Đang giải mã âm thanh...",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = "Chọn file nhạc",
                        tint = NeonCrimson,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Bấm để chọn nhạc từ thiết bị",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Hỗ trợ MP3 · WAV · M4A · FLAC · OGG · AAC",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (state.isLoaded) {
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.32f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(BrandGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.fileName,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${fmtSizeBytes(state.fileSizeBytes)} · ${state.sampleRate / 1000.0}kHz · ${state.mimeType}",
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = fmtTimeMs(state.currentPosMs),
                    color = TextMuted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                Slider(
                    value = if (state.durationMs > 0) (state.currentPosMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f,
                    onValueChange = { frac ->
                        if (state.durationMs > 0) {
                            viewModel.seekToMs((frac * state.durationMs).toLong())
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("seek_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = NeonCrimson,
                        inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
                Text(
                    text = fmtTimeMs(state.durationMs),
                    color = TextMuted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransportButton(
                icon = Icons.Rounded.FastRewind,
                desc = "Tua lùi 5 giây",
                enabled = state.isLoaded,
                isPrimary = false,
                isToggled = false,
                testTag = "btn_rewind",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seekRelativeMs(-5000L) }
            )
            TransportButton(
                icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                desc = if (state.isPlaying) "Tạm dừng" else "Phát nhạc",
                enabled = state.isLoaded,
                isPrimary = true,
                isToggled = false,
                testTag = "btn_play_pause",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.togglePlay() }
            )
            TransportButton(
                icon = Icons.Rounded.FastForward,
                desc = "Tua tới 5 giây",
                enabled = state.isLoaded,
                isPrimary = false,
                isToggled = false,
                testTag = "btn_forward",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seekRelativeMs(5000L) }
            )
            TransportButton(
                icon = Icons.Rounded.Repeat,
                desc = "Lặp lại",
                enabled = true,
                isPrimary = false,
                isToggled = state.loop,
                testTag = "btn_loop",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.toggleLoop() }
            )
            TransportButton(
                icon = Icons.Rounded.Download,
                desc = "Chia sẻ / Lưu file gốc",
                enabled = state.isLoaded,
                isPrimary = false,
                isToggled = false,
                testTag = "btn_download_original",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.downloadOriginalFile() }
            )
        }

        Spacer(Modifier.height(14.dp))
        SpectrumMeterView(bars = spectrumBars)
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    desc: String,
    enabled: Boolean,
    isPrimary: Boolean,
    isToggled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val bgBrush = when {
        isPrimary || isToggled -> BrandGradient
        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.07f)))
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(shape)
            .background(bgBrush)
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun BoostTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🔊 Âm lượng & Boost cực lớn") {
        StudioSliderRow(
            label = "Volume",
            valueText = "${(state.volume * 100f).roundToInt()}%",
            value = state.volume * 100f,
            valueRange = 0f..400f,
            onValueChange = { v -> viewModel.updateState { it.copy(volume = v.roundToInt() / 100f) } },
            testTag = "slider_volume"
        )
        StudioSliderRow(
            label = "Boost (dB)",
            valueText = "${state.boostDb.roundToInt()} dB",
            value = state.boostDb,
            valueRange = 0f..90000f,
            onValueChange = { v -> viewModel.updateState { it.copy(boostDb = snap(v, 100f)) } },
            testTag = "slider_boost_db"
        )
        StudioSliderRow(
            label = "Gain thô (x)",
            valueText = String.format("%.1fx", state.gain),
            value = state.gain,
            valueRange = 1f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(gain = snap(v, 0.5f)) } },
            testTag = "slider_gain"
        )

        StudioSectionHeader("🎚️ Bass / Treble / Freq")

        StudioSliderRow(
            label = "Bass (dB)",
            valueText = "${state.bass.roundToInt()} dB",
            value = state.bass,
            valueRange = 0f..60f,
            onValueChange = { v -> viewModel.updateState { it.copy(bass = v.roundToInt().toFloat()) } },
            testTag = "slider_bass"
        )
        StudioSliderRow(
            label = "Bass Freq (Hz)",
            valueText = "${state.bassFreq.roundToInt()} Hz",
            value = state.bassFreq,
            valueRange = 60f..500f,
            onValueChange = { v -> viewModel.updateState { it.copy(bassFreq = snap(v, 10f)) } },
            testTag = "slider_bass_freq"
        )
        StudioSliderRow(
            label = "Treble (dB)",
            valueText = "${state.treble.roundToInt()} dB",
            value = state.treble,
            valueRange = -20f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(treble = v.roundToInt().toFloat()) } },
            testTag = "slider_treble"
        )
        StudioSliderRow(
            label = "Treble Freq (Hz)",
            valueText = "${state.trebleFreq.roundToInt()} Hz",
            value = state.trebleFreq,
            valueRange = 2000f..12000f,
            onValueChange = { v -> viewModel.updateState { it.copy(trebleFreq = snap(v, 100f)) } },
            testTag = "slider_treble_freq"
        )
        StudioSliderRow(
            label = "Mid (dB)",
            valueText = "${state.mid.roundToInt()} dB",
            value = state.mid,
            valueRange = -20f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(mid = v.roundToInt().toFloat()) } },
            testTag = "slider_mid"
        )
        StudioSliderRow(
            label = "Mid Freq (Hz)",
            valueText = "${state.midFreq.roundToInt()} Hz",
            value = state.midFreq,
            valueRange = 200f..5000f,
            onValueChange = { v -> viewModel.updateState { it.copy(midFreq = snap(v, 50f)) } },
            testTag = "slider_mid_freq"
        )

        StudioSectionHeader("💥 Saturation / Exciter")

        StudioSliderRow(
            label = "Saturation",
            valueText = "${state.sat.roundToInt()}%",
            value = state.sat,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(sat = v.roundToInt().toFloat()) } },
            testTag = "slider_saturation"
        )
        StudioSliderRow(
            label = "Exciter",
            valueText = "${state.exc.roundToInt()} dB",
            value = state.exc,
            valueRange = 0f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(exc = v.roundToInt().toFloat()) } },
            testTag = "slider_exciter"
        )

        StudioSectionHeader("🎛️ Preset")
        PresetGrid(
            items = DspConstants.BOOST_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.boostPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyBoostPreset(it) },
            testTagPrefix = "preset_boost"
        )
    }
}

@Composable
fun BrightTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "✨ Brightness — Làm nổi trội & sáng hơn", badge = "MỚI") {
        StageGlowBanner(
            title = "✨ Harmonic Brightness Stage",
            isActive = state.brightOn,
            isAmber = false
        )
        StudioHintText(
            "Làm giọng hát & nhạc cụ nổi trội, sáng bóng, rõ chi tiết kiểu phòng thu. Chuỗi 3 filter tần số cao (Clarity 2.5kHz · Presence 4.5kHz · Air 12kHz) cộng thêm Harmonic Exciter."
        )
        Spacer(Modifier.height(6.dp))
        StudioToggleRow(
            title = "Bật Brightness",
            subtitle = "Kích hoạt tầng làm sáng & nổi trội",
            checked = state.brightOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(brightOn = on) } },
            testTag = "toggle_brightness"
        )
        StudioSliderRow(
            label = "Độ sáng tổng (dB)",
            valueText = "${state.brightAmount} dB",
            value = state.brightAmount,
            valueRange = 0f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(brightAmount = snap(v, 0.5f)) } },
            testTag = "slider_bright_amount"
        )
        StudioSliderRow(
            label = "Air — không khí cao 12kHz",
            valueText = "${state.brightAir} dB",
            value = state.brightAir,
            valueRange = 0f..15f,
            onValueChange = { v -> viewModel.updateState { it.copy(brightAir = snap(v, 0.5f)) } },
            testTag = "slider_bright_air"
        )
        StudioSliderRow(
            label = "Presence — nổi bật 4.5kHz",
            valueText = "${state.brightPresence} dB",
            value = state.brightPresence,
            valueRange = 0f..15f,
            onValueChange = { v -> viewModel.updateState { it.copy(brightPresence = snap(v, 0.5f)) } },
            testTag = "slider_bright_presence"
        )
        StudioSliderRow(
            label = "Clarity — rõ tiếng 2.5kHz",
            valueText = "${state.brightClarity} dB",
            value = state.brightClarity,
            valueRange = 0f..15f,
            onValueChange = { v -> viewModel.updateState { it.copy(brightClarity = snap(v, 0.5f)) } },
            testTag = "slider_bright_clarity"
        )
        StudioSliderRow(
            label = "Harmonic Exciter — hài âm cao",
            valueText = "${state.brightHarm.roundToInt()}%",
            value = state.brightHarm,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(brightHarm = v.roundToInt().toFloat()) } },
            testTag = "slider_bright_harm"
        )

        StudioSectionHeader("🎛️ Preset Brightness")
        PresetGrid(
            items = DspConstants.BRIGHT_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.brightPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyBrightPreset(it) },
            testTagPrefix = "preset_bright"
        )
        StudioHintText(
            "💡 Mẹo: Bật HiFi hoặc Studio + Preamp Soft → giọng hát nổi bật, sáng bóng, rõ chữ mà không bị chói."
        )
    }
}

@Composable
fun VocalTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🎤 Vocal Boost", badge = "MỚI") {
        StudioHintText(
            "Khuếch đại riêng vùng giọng hát (300Hz–3kHz) mà không làm to nhạc nền. Dải boost lên tới 10000% (100x)."
        )
        Spacer(Modifier.height(6.dp))
        StudioToggleRow(
            title = "Bật Vocal Boost",
            subtitle = "Khuếch đại vùng tần số giọng hát",
            checked = state.vocalOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(vocalOn = on) } },
            testTag = "toggle_vocal"
        )
        StudioSliderRow(
            label = "Vocal Boost (%)",
            valueText = "${state.vocalBoost.roundToInt()}%",
            value = state.vocalBoost,
            valueRange = 0f..10000f,
            onValueChange = { v -> viewModel.updateState { it.copy(vocalBoost = snap(v, 10f)) } },
            testTag = "slider_vocal_boost"
        )
        StudioSliderRow(
            label = "Vocal Freq trung tâm (Hz)",
            valueText = "${state.vocalFreq.roundToInt()} Hz",
            value = state.vocalFreq,
            valueRange = 300f..3000f,
            onValueChange = { v -> viewModel.updateState { it.copy(vocalFreq = snap(v, 50f)) } },
            testTag = "slider_vocal_freq"
        )
        StudioSliderRow(
            label = "Q (độ hẹp)",
            valueText = String.format("%.1f", state.vocalQ),
            value = state.vocalQ,
            valueRange = 0.3f..5.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(vocalQ = snap(v, 0.1f)) } },
            testTag = "slider_vocal_q"
        )
        StudioSliderRow(
            label = "De-esser (giảm S)",
            valueText = "${state.deEss.roundToInt()} dB",
            value = state.deEss,
            valueRange = 0f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(deEss = v.roundToInt().toFloat()) } },
            testTag = "slider_de_ess"
        )

        StudioSectionHeader("🎛️ Preset Vocal")
        PresetGrid(
            items = DspConstants.VOCAL_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.vocalPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyVocalPreset(it) },
            testTagPrefix = "preset_vocal"
        )
        StudioHintText(
            "⚠️ Boost cao có thể gây méo tiếng. Nên bật Limiter ở tab Khác và kết hợp De-esser để giảm tiếng xì."
        )
    }
}

@Composable
fun PreampTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🎙️ Preamp — Làm mềm giọng", badge = "MỚI") {
        StudioHintText(
            "Mô phỏng preamp ống (tube) thật: thêm hơi ấm, làm mềm giọng, giảm gắt, tạo cảm giác phòng thu."
        )
        Spacer(Modifier.height(10.dp))
        StageGlowBanner(
            title = "🎙️ Tube Preamp Stage",
            isActive = state.preampOn,
            isAmber = true
        )
        Spacer(Modifier.height(6.dp))
        StudioToggleRow(
            title = "Bật Preamp",
            subtitle = "Kích hoạt tầng khuếch đại ống",
            checked = state.preampOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(preampOn = on) } },
            testTag = "toggle_preamp"
        )
        StudioSliderRow(
            label = "Drive (độ ấm)",
            valueText = "${state.preDrive.roundToInt()}%",
            value = state.preDrive,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(preDrive = v.roundToInt().toFloat()) } },
            testTag = "slider_pre_drive"
        )
        StudioSliderRow(
            label = "Warmth (làm mềm)",
            valueText = "${state.preWarmth.roundToInt()}%",
            value = state.preWarmth,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(preWarmth = v.roundToInt().toFloat()) } },
            testTag = "slider_pre_warmth"
        )
        StudioSliderRow(
            label = "Air (hơi cao)",
            valueText = "${state.preAir} dB",
            value = state.preAir,
            valueRange = 0f..12f,
            onValueChange = { v -> viewModel.updateState { it.copy(preAir = snap(v, 0.5f)) } },
            testTag = "slider_pre_air"
        )
        StudioSliderRow(
            label = "Body (thân giọng)",
            valueText = "${state.preBody} dB",
            value = state.preBody,
            valueRange = 0f..12f,
            onValueChange = { v -> viewModel.updateState { it.copy(preBody = snap(v, 0.5f)) } },
            testTag = "slider_pre_body"
        )
        StudioSliderRow(
            label = "Presence (rõ chữ)",
            valueText = "${state.prePresence} dB",
            value = state.prePresence,
            valueRange = 0f..10f,
            onValueChange = { v -> viewModel.updateState { it.copy(prePresence = snap(v, 0.5f)) } },
            testTag = "slider_pre_presence"
        )
        StudioSliderRow(
            label = "De-harsh (giảm gắt 3kHz)",
            valueText = "${state.preDeHarsh} dB",
            value = state.preDeHarsh,
            valueRange = 0f..12f,
            onValueChange = { v -> viewModel.updateState { it.copy(preDeHarsh = snap(v, 0.5f)) } },
            testTag = "slider_pre_deharsh"
        )
        StudioSliderRow(
            label = "Out Gain (bù âm lượng)",
            valueText = "${state.preOut} dB",
            value = state.preOut,
            valueRange = -12f..12f,
            onValueChange = { v -> viewModel.updateState { it.copy(preOut = snap(v, 0.5f)) } },
            testTag = "slider_pre_out"
        )

        StudioSectionHeader("🎛️ Preset Preamp")
        PresetGrid(
            items = DspConstants.PREAMP_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.preampPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyPreampPreset(it) },
            testTagPrefix = "preset_preamp"
        )
        StudioHintText(
            "💡 Mẹo: Bật Preamp Soft + Vocal Boost Nhẹ + Comp Gentle → giọng mềm, ấm, rõ chữ, không bị gắt."
        )
    }
}

@Composable
fun EqTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🎚️ EQ 10 băng") {
        DspConstants.EQ_LABELS.forEachIndexed { idx, freqLabel ->
            val bandVal = state.eqBands.getOrElse(idx) { 0f }
            StudioSliderRow(
                label = "$freqLabel Hz",
                valueText = "${bandVal} dB",
                value = bandVal,
                valueRange = -20f..20f,
                onValueChange = { v -> viewModel.updateEqBand(idx, snap(v, 0.5f)) },
                testTag = "slider_eq_$idx"
            )
        }

        StudioSectionHeader("🎚️ Preset EQ")
        PresetGrid(
            items = DspConstants.EQ_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.eqPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyEqPreset(it) },
            testTagPrefix = "preset_eq"
        )
    }
}
