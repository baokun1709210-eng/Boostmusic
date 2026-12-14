package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DspConstants
import com.example.model.DspState
import com.example.model.ExportFormat
import com.example.model.SplitMode
import com.example.ui.components.BrandGradient
import com.example.ui.components.PresetGrid
import com.example.ui.components.StudioActionButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioHintText
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.StudioToggleRow
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.TextMuted
import com.example.viewmodel.BoostProViewModel
import kotlin.math.roundToInt

private fun snap(value: Float, step: Float): Float {
    return (value / step).roundToInt() * step
}

@Composable
fun VoiceTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🗣️ Đổi giọng file nhạc") {
        StudioToggleRow(
            title = "Bật đổi giọng",
            subtitle = "Áp dụng realtime khi phát",
            checked = state.voiceOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(voiceOn = on) } },
            testTag = "toggle_voice"
        )
        Spacer(Modifier.height(8.dp))
        PresetGrid(
            items = DspConstants.VOICE_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.voicePreset == k)
            },
            columns = 2,
            onSelect = { viewModel.applyVoicePreset(it) },
            testTagPrefix = "preset_voice"
        )
        Spacer(Modifier.height(8.dp))
        StudioSliderRow(
            label = "Pitch (nửa cung)",
            valueText = "${state.pitch.roundToInt()}",
            value = state.pitch,
            valueRange = -12f..12f,
            onValueChange = { v -> viewModel.updateState { it.copy(pitch = v.roundToInt().toFloat()) } },
            testTag = "slider_pitch"
        )
        StudioSliderRow(
            label = "Tốc độ",
            valueText = String.format("%.2fx", state.rate),
            value = state.rate,
            valueRange = 0.5f..2.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(rate = snap(v, 0.05f)) } },
            testTag = "slider_rate"
        )
        StudioSliderRow(
            label = "Formant",
            valueText = "${state.formant}",
            value = state.formant,
            valueRange = -10f..10f,
            onValueChange = { v -> viewModel.updateState { it.copy(formant = snap(v, 0.5f)) } },
            testTag = "slider_formant"
        )
        StudioSliderRow(
            label = "Robot (ring mod)",
            valueText = "${state.robot.roundToInt()}%",
            value = state.robot,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(robot = v.roundToInt().toFloat()) } },
            testTag = "slider_robot"
        )
    }
}

@Composable
fun FxTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🎛️ Hiệu ứng FX") {
        StudioToggleRow(
            title = "Chorus",
            subtitle = "Làm dày, mở rộng âm thanh",
            checked = state.chorusOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(chorusOn = on) } },
            testTag = "toggle_chorus"
        )
        StudioSliderRow(
            label = "Chorus Rate",
            valueText = String.format("%.1f Hz", state.chorusRate),
            value = state.chorusRate,
            valueRange = 0.1f..8.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(chorusRate = snap(v, 0.1f)) } },
            testTag = "slider_chorus_rate"
        )
        StudioSliderRow(
            label = "Chorus Depth",
            valueText = "${state.chorusDepth.roundToInt()}%",
            value = state.chorusDepth,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(chorusDepth = v.roundToInt().toFloat()) } },
            testTag = "slider_chorus_depth"
        )
        StudioSliderRow(
            label = "Chorus Mix",
            valueText = "${state.chorusMix.roundToInt()}%",
            value = state.chorusMix,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(chorusMix = v.roundToInt().toFloat()) } },
            testTag = "slider_chorus_mix"
        )

        Spacer(Modifier.height(10.dp))
        StudioToggleRow(
            title = "Phaser",
            subtitle = "Hiệu ứng xoáy không gian",
            checked = state.phaserOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(phaserOn = on) } },
            testTag = "toggle_phaser"
        )
        StudioSliderRow(
            label = "Phaser Rate",
            valueText = String.format("%.2f Hz", state.phaserRate),
            value = state.phaserRate,
            valueRange = 0.05f..5.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(phaserRate = snap(v, 0.05f)) } },
            testTag = "slider_phaser_rate"
        )
        StudioSliderRow(
            label = "Phaser Depth",
            valueText = "${state.phaserDepth.roundToInt()}%",
            value = state.phaserDepth,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(phaserDepth = v.roundToInt().toFloat()) } },
            testTag = "slider_phaser_depth"
        )
        StudioSliderRow(
            label = "Phaser Mix",
            valueText = "${state.phaserMix.roundToInt()}%",
            value = state.phaserMix,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(phaserMix = v.roundToInt().toFloat()) } },
            testTag = "slider_phaser_mix"
        )

        Spacer(Modifier.height(10.dp))
        StudioToggleRow(
            title = "Delay (Echo)",
            subtitle = "Tiếng vang lặp lại",
            checked = state.delayOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(delayOn = on) } },
            testTag = "toggle_delay"
        )
        StudioSliderRow(
            label = "Delay Time",
            valueText = String.format("%.2f s", state.delayTime),
            value = state.delayTime,
            valueRange = 0.02f..1.5f,
            onValueChange = { v -> viewModel.updateState { it.copy(delayTime = snap(v, 0.01f)) } },
            testTag = "slider_delay_time"
        )
        StudioSliderRow(
            label = "Feedback",
            valueText = "${state.delayFeedback.roundToInt()}%",
            value = state.delayFeedback,
            valueRange = 0f..90f,
            onValueChange = { v -> viewModel.updateState { it.copy(delayFeedback = v.roundToInt().toFloat()) } },
            testTag = "slider_delay_feedback"
        )
        StudioSliderRow(
            label = "Delay Mix",
            valueText = "${state.delayMix.roundToInt()}%",
            value = state.delayMix,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(delayMix = v.roundToInt().toFloat()) } },
            testTag = "slider_delay_mix"
        )
    }
}

@Composable
fun CompTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🎚️ Compressor / Dynamics") {
        StudioToggleRow(
            title = "Bật Compressor",
            subtitle = "Nén động, làm âm thanh đều và dày hơn",
            checked = state.compOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(compOn = on) } },
            testTag = "toggle_comp"
        )
        StudioSliderRow(
            label = "Threshold (dB)",
            valueText = "${state.compThreshold.roundToInt()} dB",
            value = state.compThreshold,
            valueRange = -60f..0f,
            onValueChange = { v -> viewModel.updateState { it.copy(compThreshold = v.roundToInt().toFloat()) } },
            testTag = "slider_comp_threshold"
        )
        StudioSliderRow(
            label = "Knee (dB)",
            valueText = "${state.compKnee.roundToInt()} dB",
            value = state.compKnee,
            valueRange = 0f..40f,
            onValueChange = { v -> viewModel.updateState { it.copy(compKnee = v.roundToInt().toFloat()) } },
            testTag = "slider_comp_knee"
        )
        StudioSliderRow(
            label = "Ratio",
            valueText = String.format("%.1f:1", state.compRatio),
            value = state.compRatio,
            valueRange = 1f..20f,
            onValueChange = { v -> viewModel.updateState { it.copy(compRatio = snap(v, 0.5f)) } },
            testTag = "slider_comp_ratio"
        )
        StudioSliderRow(
            label = "Attack (s)",
            valueText = String.format("%.3f s", state.compAttack),
            value = state.compAttack,
            valueRange = 0.001f..0.5f,
            onValueChange = { v -> viewModel.updateState { it.copy(compAttack = snap(v, 0.001f)) } },
            testTag = "slider_comp_attack"
        )
        StudioSliderRow(
            label = "Release (s)",
            valueText = String.format("%.2f s", state.compRelease),
            value = state.compRelease,
            valueRange = 0.05f..1.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(compRelease = snap(v, 0.01f)) } },
            testTag = "slider_comp_release"
        )
        StudioSliderRow(
            label = "Makeup Gain (dB)",
            valueText = "${state.compMakeup.roundToInt()} dB",
            value = state.compMakeup,
            valueRange = 0f..24f,
            onValueChange = { v -> viewModel.updateState { it.copy(compMakeup = v.roundToInt().toFloat()) } },
            testTag = "slider_comp_makeup"
        )

        StudioSectionHeader("🎛️ Preset Comp")
        PresetGrid(
            items = DspConstants.COMP_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.compPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applyCompPreset(it) },
            testTagPrefix = "preset_comp"
        )
    }
}

@Composable
fun SpatialTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "🌌 Không gian 3D") {
        StudioSliderRow(
            label = "Panning (L/R)",
            valueText = "${state.spatialPan.roundToInt()}",
            value = state.spatialPan,
            valueRange = -100f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(spatialPan = v.roundToInt().toFloat()) } },
            testTag = "slider_spatial_pan"
        )
        StudioSliderRow(
            label = "Stereo Width",
            valueText = "${state.spatialWidth.roundToInt()}%",
            value = state.spatialWidth,
            valueRange = 0f..200f,
            onValueChange = { v -> viewModel.updateState { it.copy(spatialWidth = v.roundToInt().toFloat()) } },
            testTag = "slider_spatial_width"
        )
        StudioToggleRow(
            title = "Haas Effect",
            subtitle = "Trễ 1 kênh ~15ms tạo không gian rộng",
            checked = state.haasOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(haasOn = on) } },
            testTag = "toggle_haas"
        )
        StudioSliderRow(
            label = "Haas Amount (ms)",
            valueText = "${state.haas.roundToInt()} ms",
            value = state.haas,
            valueRange = 1f..40f,
            onValueChange = { v -> viewModel.updateState { it.copy(haas = v.roundToInt().toFloat()) } },
            testTag = "slider_haas"
        )
        StudioToggleRow(
            title = "Auto Rotate (3D quay)",
            subtitle = "Tự động xoay L/R",
            checked = state.rotateOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(rotateOn = on) } },
            testTag = "toggle_rotate"
        )
        StudioSliderRow(
            label = "Rotate Speed",
            valueText = String.format("%.2f Hz", state.rotateSpeed),
            value = state.rotateSpeed,
            valueRange = 0.05f..3.0f,
            onValueChange = { v -> viewModel.updateState { it.copy(rotateSpeed = snap(v, 0.05f)) } },
            testTag = "slider_rotate_speed"
        )

        StudioSectionHeader("🎛️ Preset không gian")
        PresetGrid(
            items = DspConstants.SPATIAL_PRESETS.map { (k, pair) ->
                Triple(k, pair.first, state.spatialPreset == k)
            },
            columns = 3,
            onSelect = { viewModel.applySpatialPreset(it) },
            testTagPrefix = "preset_spatial"
        )
    }
}

@Composable
fun SplitTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "✂️ Tách nhạc nền / giọng hát") {
        PresetGrid(
            items = SplitMode.entries.map { mode ->
                Triple(mode.name, mode.label, state.splitMode == mode)
            },
            columns = 3,
            onSelect = { name -> viewModel.setSplitMode(SplitMode.valueOf(name)) },
            testTagPrefix = "preset_split"
        )
        Spacer(Modifier.height(10.dp))
        StudioSliderRow(
            label = "Độ mạnh tách",
            valueText = "${state.splitAmt.roundToInt()}%",
            value = state.splitAmt,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(splitAmt = v.roundToInt().toFloat()) } },
            testTag = "slider_split_amt"
        )
        StudioSliderRow(
            label = "Width stereo",
            valueText = "${state.width.roundToInt()}%",
            value = state.width,
            valueRange = 0f..200f,
            onValueChange = { v -> viewModel.updateState { it.copy(width = v.roundToInt().toFloat()) } },
            testTag = "slider_split_width"
        )
        StudioHintText("⚠️ Karaoke-style center-channel removal. Tốt nhất với nhạc stereo chuẩn.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportTabScreen(
    state: DspState,
    onExportToUriPicker: () -> Unit,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "💾 Xuất chất lượng cao") {
        StudioHintText(
            "Xuất file với chất lượng vượt trội — hỗ trợ WAV lossless 24/32-bit, MP3 bitrate tùy chỉnh tới 320 kbps, sample rate tới 96 kHz."
        )

        StudioSectionHeader("🎵 Định dạng")
        PresetGrid(
            items = ExportFormat.entries.map { fmt ->
                Triple(fmt.name, fmt.label, state.exportFormat == fmt)
            },
            columns = 2,
            onSelect = { name ->
                viewModel.updateState { it.copy(exportFormat = ExportFormat.valueOf(name)) }
            },
            testTagPrefix = "export_format"
        )

        StudioSectionHeader("📊 MP3 Bitrate")
        StudioSliderRow(
            label = "Bitrate",
            valueText = "${state.exportBitrate} kbps",
            value = state.exportBitrate.toFloat(),
            valueRange = 128f..320f,
            onValueChange = { v ->
                val snapped = (snap(v, 32f)).roundToInt().coerceIn(128, 320)
                viewModel.updateState { it.copy(exportBitrate = snapped) }
            },
            testTag = "slider_export_bitrate"
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(128, 160, 192, 224, 256, 320).forEach { br ->
                val active = state.exportBitrate == br
                val label = if (br == 320) "320 (cao nhất)" else "$br"
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) BrandGradient
                            else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.05f)))
                        )
                        .border(
                            BorderStroke(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.1f)),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.updateState { it.copy(exportBitrate = br) } }
                        .testTag("chip_bitrate_$br")
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        StudioSectionHeader("🎚️ Sample Rate")
        PresetGrid(
            items = listOf(
                Triple("44100", "44.1k", state.exportSampleRate == 44100),
                Triple("48000", "48k", state.exportSampleRate == 48000),
                Triple("88200", "88.2k", state.exportSampleRate == 88200),
                Triple("96000", "96k", state.exportSampleRate == 96000)
            ),
            columns = 4,
            onSelect = { srStr -> viewModel.updateState { it.copy(exportSampleRate = srStr.toInt()) } },
            testTagPrefix = "export_sr"
        )

        Spacer(Modifier.height(8.dp))
        StudioToggleRow(
            title = "Khang APO Crusher (Export)",
            subtitle = "Chế độ nén cực đại đặc trưng khi render offline",
            checked = state.useKhangCrusherOnExport,
            onCheckedChange = { on -> viewModel.updateState { it.copy(useKhangCrusherOnExport = on) } },
            testTag = "toggle_khang_export"
        )

        StudioHintText("💡 WAV 24-bit @ 96kHz ≈ 3–5 MB mỗi phút nhạc. MP3 320 kbps ≈ 2.4 MB mỗi phút.")

        if (state.isExporting) {
            Spacer(Modifier.height(10.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { state.exportProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = NeonCrimson,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Đang render ${(state.exportProgress * 100).roundToInt()}%...",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        StudioActionButton(
            text = if (state.isExporting) "⏳ Đang render..." else "📥 Lưu vào Downloads/BoostProX",
            enabled = state.isLoaded && !state.isExporting,
            isSuccess = true,
            testTag = "btn_export_downloads",
            onClick = { viewModel.exportAudio(targetUri = null, quickMp3 = false) }
        )
        Spacer(Modifier.height(8.dp))
        StudioActionButton(
            text = "📂 Chọn thư mục lưu tùy chỉnh",
            enabled = state.isLoaded && !state.isExporting,
            testTag = "btn_export_choose_folder",
            onClick = onExportToUriPicker
        )
    }
}

@Composable
fun MoreTabScreen(
    state: DspState,
    viewModel: BoostProViewModel
) {
    StudioCard(title = "⚙️ Khác") {
        StudioToggleRow(
            title = "Reverb",
            subtitle = "Thêm không gian",
            checked = state.reverbOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(reverbOn = on) } },
            testTag = "toggle_reverb"
        )
        StudioSliderRow(
            label = "Reverb amount",
            valueText = "${state.rev.roundToInt()}%",
            value = state.rev,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(rev = v.roundToInt().toFloat()) } },
            testTag = "slider_reverb"
        )
        StudioToggleRow(
            title = "Limiter bảo vệ",
            subtitle = "Chặn đỉnh cứng",
            checked = state.limiterOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(limiterOn = on) } },
            testTag = "toggle_limiter"
        )
        StudioToggleRow(
            title = "Soft Clip",
            subtitle = "Giảm vỡ tiếng khi boost cao",
            checked = state.softClipOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(softClipOn = on) } },
            testTag = "toggle_soft_clip"
        )

        StudioSectionHeader("🛡️ Anti-Distortion")
        StudioHintText(
            "Tự động nén méo tiếng khi chỉnh boost quá lố. Bật lên thì dù boost rất to vẫn nghe lớn mà không bị tạp/rè."
        )
        Spacer(Modifier.height(4.dp))
        StudioToggleRow(
            title = "Bật Anti-Distortion",
            subtitle = "Tự nén khi tín hiệu vượt ngưỡng an toàn",
            checked = state.antiDistOn,
            onCheckedChange = { on -> viewModel.updateState { it.copy(antiDistOn = on) } },
            testTag = "toggle_anti_dist"
        )
        StudioSliderRow(
            label = "Độ mạnh nén méo",
            valueText = "${state.antiDistAmt.roundToInt()}%",
            value = state.antiDistAmt,
            valueRange = 0f..100f,
            onValueChange = { v -> viewModel.updateState { it.copy(antiDistAmt = v.roundToInt().toFloat()) } },
            testTag = "slider_anti_dist_amt"
        )
        StudioSliderRow(
            label = "Ngưỡng kích hoạt (dB)",
            valueText = "${state.antiDistThr.roundToInt()} dB",
            value = state.antiDistThr,
            valueRange = -24f..0f,
            onValueChange = { v -> viewModel.updateState { it.copy(antiDistThr = v.roundToInt().toFloat()) } },
            testTag = "slider_anti_dist_thr"
        )
        StudioSliderRow(
            label = "Tốc độ phản hồi (ms)",
            valueText = "${state.antiDistSpeed.roundToInt()} ms",
            value = state.antiDistSpeed,
            valueRange = 5f..200f,
            onValueChange = { v -> viewModel.updateState { it.copy(antiDistSpeed = snap(v, 5f)) } },
            testTag = "slider_anti_dist_speed"
        )
        StudioHintText(
            "💡 Bật cái này thì cứ mạnh dạn kéo Boost/Gain/Vocal max — app sẽ tự hãm lại khi vượt ngưỡng."
        )

        Spacer(Modifier.height(12.dp))
        StudioActionButton(
            text = "🔄 Reset toàn bộ",
            isDanger = true,
            testTag = "btn_reset_all",
            onClick = { viewModel.resetAll() }
        )
        Spacer(Modifier.height(8.dp))
        StudioActionButton(
            text = if (state.isExporting) "⏳ Đang xuất..." else "📥 Xuất MP3 320kbps Stereo (nhanh)",
            enabled = state.isLoaded && !state.isExporting,
            testTag = "btn_quick_export_mp3",
            onClick = { viewModel.exportAudio(targetUri = null, quickMp3 = true) }
        )
    }
}
