package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.DspState
import com.example.model.ExportFormat
import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.VbrMode
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class ExportResult(
    val fileName: String,
    val sizeBytes: Long,
    val description: String,
    val savedUri: Uri
)

object AudioExporter {

    suspend fun exportToDownloadsOrUri(
        context: Context,
        decoded: DecodedAudio,
        state: DspState,
        targetUri: Uri? = null,
        onProgress: (Float) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        val sr = state.exportSampleRate
        val rateFactor = (state.rate * 2f.pow(state.pitch / 12f)).toDouble().coerceIn(0.25, 4.0)
        val srcStep = rateFactor * (decoded.sampleRate.toDouble() / sr.toDouble())
        val mainFrames = (decoded.left.size / srcStep).toInt().coerceAtLeast(1)
        val tailFrames = sr * 2 // 2s tail for reverb/delay decay
        val totalOutFrames = mainFrames + tailFrames

        val outL = FloatArray(totalOutFrames)
        val outR = FloatArray(totalOutFrames)

        // Resample source into target sample rate buffer
        val srcLen = decoded.left.size
        for (i in 0 until mainFrames) {
            val pos = i * srcStep
            val idx = pos.toInt()
            if (idx >= srcLen) break
            val next = min(idx + 1, srcLen - 1)
            val frac = (pos - idx).toFloat()
            outL[i] = decoded.left[idx] * (1f - frac) + decoded.left[next] * frac
            outR[i] = decoded.right[idx] * (1f - frac) + decoded.right[next] * frac
        }

        // Process through unified DSP engine in blocks
        val engine = AudioDspEngine(sr)
        val blockSize = 4096
        val tmpL = FloatArray(blockSize)
        val tmpR = FloatArray(blockSize)
        var offset = 0
        while (offset < totalOutFrames) {
            val count = min(blockSize, totalOutFrames - offset)
            System.arraycopy(outL, offset, tmpL, 0, count)
            System.arraycopy(outR, offset, tmpR, 0, count)
            engine.processBlock(tmpL, tmpR, count, state, includeKhang = state.useKhangCrusherOnExport)
            System.arraycopy(tmpL, 0, outL, offset, count)
            System.arraycopy(tmpR, 0, outR, offset, count)
            offset += count
            onProgress(0.6f * (offset.toFloat() / totalOutFrames))
        }

        val baseName = decoded.fileName.substringBeforeLast('.').ifBlank { "audio" }
        val outFileName = "boostedHQ_${baseName}.${state.exportFormat.ext}"
        val mimeType = if (state.exportFormat == ExportFormat.MP3) "audio/mpeg" else "audio/wav"

        val finalUri: Uri
        val writtenBytes: Long

        if (targetUri != null) {
            finalUri = targetUri
            context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                writtenBytes = writeEncoded(outL, outR, sr, state, stream) { p ->
                    onProgress(0.6f + p * 0.4f)
                }
            } ?: throw IllegalStateException("Không thể mở file để ghi!")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, outFileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/BoostProX")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val inserted = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Không thể tạo file trong Downloads!")
            finalUri = inserted
            try {
                resolver.openOutputStream(inserted)?.use { stream ->
                    writtenBytes = writeEncoded(outL, outR, sr, state, stream) { p ->
                        onProgress(0.6f + p * 0.4f)
                    }
                } ?: throw IllegalStateException("Không thể ghi dữ liệu!")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(inserted, doneValues, null, null)
            } catch (e: Throwable) {
                runCatching { resolver.delete(inserted, null, null) }
                throw e
            }
        } else {
            throw IllegalStateException("Vui lòng chọn vị trí lưu file!")
        }

        val desc = when (state.exportFormat) {
            ExportFormat.MP3 -> "MP3 ${state.exportBitrate}kbps"
            ExportFormat.WAV_16 -> "WAV 16-bit"
            ExportFormat.WAV_24 -> "WAV 24-bit"
            ExportFormat.WAV_32 -> "WAV 32-bit Float"
        }
        onProgress(1f)
        ExportResult(
            fileName = outFileName,
            sizeBytes = writtenBytes,
            description = desc,
            savedUri = finalUri
        )
    }

    private fun writeEncoded(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        state: DspState,
        out: OutputStream,
        onEncodeProgress: (Float) -> Unit
    ): Long {
        return when (state.exportFormat) {
            ExportFormat.MP3 -> encodeMp3(left, right, sampleRate, state.exportBitrate, out, onEncodeProgress)
            ExportFormat.WAV_16 -> encodeWav(left, right, sampleRate, 16, out, onEncodeProgress)
            ExportFormat.WAV_24 -> encodeWav(left, right, sampleRate, 24, out, onEncodeProgress)
            ExportFormat.WAV_32 -> encodeWav(left, right, sampleRate, 32, out, onEncodeProgress)
        }
    }

    private fun encodeWav(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        bitDepth: Int,
        out: OutputStream,
        onProgress: (Float) -> Unit
    ): Long {
        val channels = 2
        val len = left.size
        val bytesPerSample = bitDepth / 8
        val blockAlign = channels * bytesPerSample
        val dataSize = len.toLong() * blockAlign

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt((36L + dataSize).coerceAtMost(0xFFFFFFFFL).toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(if (bitDepth == 32) 3.toShort() else 1.toShort())
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(sampleRate * blockAlign)
        header.putShort(blockAlign.toShort())
        header.putShort(bitDepth.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize.coerceAtMost(0xFFFFFFFFL).toInt())
        out.write(header.array())

        val chunkSamples = 4096
        val buf = ByteBuffer.allocate(chunkSamples * blockAlign).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 0
        while (offset < len) {
            val count = min(chunkSamples, len - offset)
            buf.clear()
            for (i in 0 until count) {
                val l = left[offset + i].coerceIn(-1f, 1f)
                val r = right[offset + i].coerceIn(-1f, 1f)
                when (bitDepth) {
                    16 -> {
                        val sl = (if (l < 0f) l * 32768f else l * 32767f).roundToInt().coerceIn(-32768, 32767)
                        val sr = (if (r < 0f) r * 32768f else r * 32767f).roundToInt().coerceIn(-32768, 32767)
                        buf.putShort(sl.toShort())
                        buf.putShort(sr.toShort())
                    }
                    24 -> {
                        val vl = (if (l < 0f) l * 8388608f else l * 8388607f).roundToInt().coerceIn(-8388608, 8388607)
                        val vr = (if (r < 0f) r * 8388608f else r * 8388607f).roundToInt().coerceIn(-8388608, 8388607)
                        buf.put((vl and 0xFF).toByte())
                        buf.put(((vl shr 8) and 0xFF).toByte())
                        buf.put(((vl shr 16) and 0xFF).toByte())
                        buf.put((vr and 0xFF).toByte())
                        buf.put(((vr shr 8) and 0xFF).toByte())
                        buf.put(((vr shr 16) and 0xFF).toByte())
                    }
                    else -> {
                        buf.putFloat(l)
                        buf.putFloat(r)
                    }
                }
            }
            out.write(buf.array(), 0, count * blockAlign)
            offset += count
            onProgress(offset.toFloat() / len)
        }
        out.flush()
        return 44L + dataSize
    }

    private fun encodeMp3(
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        bitrateKbps: Int,
        out: OutputStream,
        onProgress: (Float) -> Unit
    ): Long {
        // Initialize pure-Java LAME modules cleanly (without javax.sound.sampled)
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val p = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()

        lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        p.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        mpg.setModules(intf, common)
        intf.setModules(vbr, common)

        val gfp = lame.lame_init()
        id3.id3tag_init(gfp)
        gfp.write_id3tag_automatic = false
        gfp.num_channels = 2
        gfp.in_samplerate = sampleRate
        // MPEG-1 Layer III supports up to 48kHz
        gfp.out_samplerate = if (sampleRate > 48000) 48000 else sampleRate
        gfp.brate = bitrateKbps
        gfp.mode = MPEGMode.JOINT_STEREO
        gfp.quality = 2
        gfp.VBR = VbrMode.vbr_off
        gfp.bWriteVbrTag = false

        val rc = lame.lame_init_params(gfp)
        if (rc < 0) {
            throw IllegalStateException("Không khởi tạo được MP3 encoder (code $rc)")
        }

        val len = left.size
        val chunkSize = 4096
        val intL = IntArray(chunkSize)
        val intR = IntArray(chunkSize)
        val mp3Buf = ByteArray((chunkSize * 1.25 + 7200).toInt())
        var totalWritten = 0L

        var offset = 0
        while (offset < len) {
            val count = min(chunkSize, len - offset)
            for (i in 0 until count) {
                val sl = left[offset + i].coerceIn(-1f, 1f)
                val sr = right[offset + i].coerceIn(-1f, 1f)
                // jump3r lame_encode_buffer_int multiplies int samples by 1/65536f to reach [-32768..32768]
                intL[i] = (sl * 2147483647.0).roundToInt()
                intR[i] = (sr * 2147483647.0).roundToInt()
            }
            val encoded = lame.lame_encode_buffer_int(gfp, intL, intR, count, mp3Buf, 0, mp3Buf.size)
            if (encoded > 0) {
                out.write(mp3Buf, 0, encoded)
                totalWritten += encoded
            }
            offset += count
            onProgress(offset.toFloat() / len)
        }

        val flushed = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
        if (flushed > 0) {
            out.write(mp3Buf, 0, flushed)
            totalWritten += flushed
        }
        lame.lame_close(gfp)
        out.flush()
        return totalWritten
    }
}
