package com.example

import com.example.audio.AudioDspEngine
import com.example.audio.DspMath
import com.example.audio.SpectrumMeter
import com.example.model.DspConstants
import com.example.model.DspState
import com.example.model.SplitMode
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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class AudioDspUnitTest {

    @Test
    fun dspEngineProcessesFullChainWithoutNaN() {
        val sr = 48000
        val len = 4096
        val left = FloatArray(len) { i -> 0.4f * sin(2.0 * PI * 440.0 * i / sr).toFloat() }
        val right = FloatArray(len) { i -> 0.4f * sin(2.0 * PI * 660.0 * i / sr).toFloat() }

        var state = DspState(
            boostDb = 15000f,
            gain = 3f,
            bass = 12f,
            mid = 2f,
            treble = 6f,
            sat = 25f,
            exc = 5f,
            chorusOn = true, chorusMix = 40f,
            phaserOn = true, phaserMix = 35f,
            delayOn = true, delayMix = 25f,
            haasOn = true, rotateOn = true,
            reverbOn = true, rev = 30f,
            compOn = true,
            splitMode = SplitMode.VOCAL
        )
        state = DspConstants.BRIGHT_PRESETS["hifi"]!!.second(state)
        state = DspConstants.PREAMP_PRESETS["tube"]!!.second(state)
        state = DspConstants.VOCAL_PRESETS["strong"]!!.second(state)

        val engine = AudioDspEngine(sr)
        engine.processBlock(left, right, len, state, includeKhang = true)

        assertTrue(left.all { it.isFinite() && it in -1f..1f })
        assertTrue(right.all { it.isFinite() && it in -1f..1f })
        assertTrue(left.any { it != 0f })

        val bars = SpectrumMeter.computeBars(left, right, len, sr)
        assertTrue(bars.size == 24 && bars.all { it in 0f..1f })
        assertTrue(DspMath.dbToBoostGain(90000f) <= 1e6f)
    }

    @Test
    fun jump3rMp3EncoderProducesValidMp3Bytes() {
        val sr = 48000
        val len = 4096
        val left = FloatArray(len) { i -> 0.5f * sin(2.0 * PI * 440.0 * i / sr).toFloat() }
        val right = FloatArray(len) { i -> 0.5f * sin(2.0 * PI * 440.0 * i / sr).toFloat() }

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
        gfp.in_samplerate = sr
        gfp.out_samplerate = sr
        gfp.brate = 320
        gfp.mode = MPEGMode.JOINT_STEREO
        gfp.quality = 2
        gfp.VBR = VbrMode.vbr_off
        gfp.bWriteVbrTag = false
        assertTrue(lame.lame_init_params(gfp) >= 0)

        val intL = IntArray(len) { (left[it] * 2147483647.0).roundToInt() }
        val intR = IntArray(len) { (right[it] * 2147483647.0).roundToInt() }
        val mp3Buf = ByteArray(16384)
        val out = ByteArrayOutputStream()

        val n = lame.lame_encode_buffer_int(gfp, intL, intR, len, mp3Buf, 0, mp3Buf.size)
        if (n > 0) out.write(mp3Buf, 0, n)
        val fl = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
        if (fl > 0) out.write(mp3Buf, 0, fl)
        lame.lame_close(gfp)

        val bytes = out.toByteArray()
        assertTrue("Expected non-empty MP3 output", bytes.size > 500)
    }
}
