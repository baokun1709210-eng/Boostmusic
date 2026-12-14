package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

object DspMath {
    fun dbToBoostGain(db: Float): Float {
        if (!db.isFinite() || db <= 0f) return 1f
        val safe = db.coerceAtMost(90000f)
        return 10f.pow(safe / 20000f).coerceAtMost(1e6f)
    }

    fun dbToLinear(db: Float): Float {
        if (!db.isFinite()) return 1f
        return 10f.pow(db / 20f)
    }

    fun linearToDb(amp: Float): Float {
        val safe = amp.coerceAtLeast(1e-8f)
        return 20f * (ln(safe) / ln(10f))
    }

    fun saturateSample(x: Float, amountPct: Float): Float {
        val k = amountPct * 100f
        if (k < 0.001f) return x
        val clamped = x.coerceIn(-1f, 1f)
        return (((PI.toFloat() + k) * clamped) / (PI.toFloat() + k * abs(clamped))).coerceIn(-1f, 1f)
    }

    fun softClipSample(x: Float): Float {
        return tanh(x * 1.5f)
    }

    fun tubeShapeSample(x: Float, amountPct: Float): Float {
        if (amountPct <= 0.01f) return x.coerceIn(-1f, 1f)
        val drive = 1f + amountPct * 0.08f
        val bias = amountPct * 0.04f
        val clamped = x.coerceIn(-1f, 1f)
        val y = tanh((clamped + bias) * drive) - tanh(bias * drive)
        return y * (0.7f + 0.3f * (1f - amountPct / 100f))
    }

    fun brightExciterSample(x: Float, amountPct: Float): Float {
        if (amountPct <= 0.01f) return x.coerceIn(-1f, 1f)
        val k = amountPct / 100f
        val clamped = x.coerceIn(-1f, 1f)
        val y = tanh(clamped * (1f + k * 3f)) + 0.15f * k * clamped * clamped * sign(clamped)
        return (y * (0.85f + 0.15f * (1f - k))).coerceIn(-1f, 1f)
    }
}

class StereoCompressor {
    private var env = 0f

    fun reset() {
        env = 0f
    }

    fun process(
        left: Float,
        right: Float,
        sampleRate: Int,
        thresholdDb: Float,
        kneeDb: Float,
        ratio: Float,
        attackSec: Float,
        releaseSec: Float,
        makeupLinear: Float = 1f
    ): Pair<Float, Float> {
        if (ratio <= 1.01f && abs(makeupLinear - 1f) < 1e-4f) return left to right
        val peak = max(abs(left), abs(right))
        val attCoeff = exp(-1.0 / (max(0.0005f, attackSec) * sampleRate)).toFloat()
        val relCoeff = exp(-1.0 / (max(0.01f, releaseSec) * sampleRate)).toFloat()
        env = if (peak > env) {
            attCoeff * env + (1f - attCoeff) * peak
        } else {
            relCoeff * env + (1f - relCoeff) * peak
        }

        val inputDb = DspMath.linearToDb(env)
        val halfKnee = kneeDb * 0.5f
        val gainDb = if (ratio <= 1.01f) {
            0f
        } else if (kneeDb > 0f && inputDb > (thresholdDb - halfKnee) && inputDb < (thresholdDb + halfKnee)) {
            val diff = inputDb - thresholdDb + halfKnee
            val slope = (1f / ratio - 1f)
            slope * (diff * diff) / (2f * kneeDb)
        } else if (inputDb > thresholdDb) {
            (thresholdDb - inputDb) * (1f - 1f / ratio)
        } else {
            0f
        }

        val g = DspMath.dbToLinear(gainDb) * makeupLinear
        return (left * g) to (right * g)
    }
}

class MonoDelayLine(maxSeconds: Float, sampleRate: Int) {
    private val size = max(64, (maxSeconds * sampleRate).toInt() + 8)
    private val buffer = FloatArray(size)
    private var writePos = 0

    fun reset() {
        buffer.fill(0f)
        writePos = 0
    }

    fun push(sample: Float) {
        buffer[writePos] = sample
        writePos = (writePos + 1) % size
    }

    fun read(delaySamples: Float): Float {
        val d = delaySamples.coerceIn(0f, (size - 3).toFloat())
        val readPos = writePos - 1 - d
        val i0 = ((readPos.toInt() % size) + size) % size
        val i1 = (i0 + 1) % size
        val frac = readPos - kotlin.math.floor(readPos)
        return buffer[i0] * (1f - frac) + buffer[i1] * frac
    }
}

/**
 * Lightweight Stereo Algorithmic Reverb (4 parallel combs + 2 allpass per channel).
 */
class StereoReverb(sampleRate: Int) {
    private class Comb(size: Int, private val damp: Float = 0.25f) {
        private val buf = FloatArray(size)
        private var idx = 0
        private var filterStore = 0f

        fun reset() { buf.fill(0f); idx = 0; filterStore = 0f }

        fun process(input: Float, feedback: Float): Float {
            val output = buf[idx]
            filterStore = output * (1f - damp) + filterStore * damp
            buf[idx] = input + filterStore * feedback
            idx = (idx + 1) % buf.size
            return output
        }
    }

    private class Allpass(size: Int) {
        private val buf = FloatArray(size)
        private var idx = 0

        fun reset() { buf.fill(0f); idx = 0 }

        fun process(input: Float): Float {
            val bufOut = buf[idx]
            val output = -input + bufOut
            buf[idx] = input + bufOut * 0.5f
            idx = (idx + 1) % buf.size
            return output
        }
    }

    private val scale = sampleRate / 44100.0
    private val combsL = listOf(
        Comb(max(16, (1116 * scale).toInt())),
        Comb(max(16, (1188 * scale).toInt())),
        Comb(max(16, (1277 * scale).toInt())),
        Comb(max(16, (1356 * scale).toInt()))
    )
    private val combsR = listOf(
        Comb(max(16, (1139 * scale).toInt())),
        Comb(max(16, (1211 * scale).toInt())),
        Comb(max(16, (1300 * scale).toInt())),
        Comb(max(16, (1379 * scale).toInt()))
    )
    private val apL = listOf(
        Allpass(max(8, (556 * scale).toInt())),
        Allpass(max(8, (441 * scale).toInt()))
    )
    private val apR = listOf(
        Allpass(max(8, (579 * scale).toInt())),
        Allpass(max(8, (464 * scale).toInt()))
    )

    fun reset() {
        combsL.forEach { it.reset() }
        combsR.forEach { it.reset() }
        apL.forEach { it.reset() }
        apR.forEach { it.reset() }
    }

    fun process(left: Float, right: Float, amountPct: Float): Pair<Float, Float> {
        val wetMix = (amountPct / 100f).coerceIn(0f, 1f)
        val dryMix = 1f - wetMix * 0.5f
        val inMono = (left + right) * 0.015f
        val fb = 0.82f

        var outL = 0f
        var outR = 0f
        for (c in combsL) outL += c.process(inMono, fb)
        for (c in combsR) outR += c.process(inMono, fb)
        for (a in apL) outL = a.process(outL)
        for (a in apR) outR = a.process(outR)

        return (left * dryMix + outL * wetMix) to (right * dryMix + outR * wetMix)
    }
}

/**
 * Native Kotlin port of the KhangEngine APO Crusher for high-intensity Export mode.
 */
class KhangCrusherProcessor(
    private val preGain: Float = 800f,
    private val postGain: Float = 8f,
    private val drive: Float = 0.72f,
    private val crush: Float = 0.62f,
    private val noise: Float = 0.05f,
    private val width: Float = 0f
) {
    private fun softShape(x: Float, k: Float): Float {
        if (k < 0.001f) return x
        val d = k * 20f
        return atan(x * d) / atan(d)
    }

    private fun hardClip(x: Float, thresh: Float): Float {
        return x.coerceIn(-thresh, thresh)
    }

    fun processBlock(left: FloatArray, right: FloatArray, length: Int) {
        val th = max(0.001f, 1f - crush * 0.98f)
        for (i in 0 until length) {
            var l = left[i] * preGain
            var r = right[i] * preGain
            if (noise > 0f) {
                val n = (Random.nextFloat() - 0.5f) * 2f * 0.5f
                l += n * noise
                r += n * noise + (Random.nextFloat() - 0.5f) * noise * 0.06f
            }
            l = softShape(l, drive)
            r = softShape(r, drive)
            if (crush > 0f) {
                l = softShape(hardClip(l, th) / th, 0.78f)
                r = softShape(hardClip(r, th) / th, 0.78f)
            }
            if (width > 0f) {
                val m = (l + r) * 0.5f
                val s = (l - r) * 0.5f * (1f + width * 2f)
                l = m + s
                r = m - s
            }
            l *= postGain
            r *= postGain
            left[i] = if (l.isFinite()) l.coerceIn(-1f, 1f) else 0f
            right[i] = if (r.isFinite()) r.coerceIn(-1f, 1f) else 0f
        }
    }
}

/**
 * 24-band logarithmic frequency spectrum analyzer for the live LED bar meter.
 */
object SpectrumMeter {
    private val BAND_FREQS = FloatArray(24) { idx ->
        (45.0 * 2.0.pow(idx * 8.2 / 23.0)).toFloat()
    }

    fun computeBars(left: FloatArray, right: FloatArray, length: Int, sampleRate: Int): FloatArray {
        val bars = FloatArray(24)
        if (length <= 0) return bars
        val n = min(length, 512)
        for (b in 0 until 24) {
            val freq = BAND_FREQS[b]
            if (freq >= sampleRate * 0.48f) continue
            val k = (0.5 + (n * freq / sampleRate)).toInt()
            val omega = (2.0 * PI * k) / n
            val coeff = 2.0 * cos(omega)
            var q0 = 0.0
            var q1 = 0.0
            var q2 = 0.0
            for (i in 0 until n) {
                val sample = ((left[i] + right[i]) * 0.5f).toDouble()
                q0 = coeff * q1 - q2 + sample
                q2 = q1
                q1 = q0
            }
            val magSq = q1 * q1 + q2 * q2 - q1 * q2 * coeff
            val mag = sqrt(max(0.0, magSq)) / (n * 0.35)
            val db = 20.0 * kotlin.math.log10(max(1e-5, mag))
            val norm = ((db + 52.0) / 52.0).toFloat().coerceIn(0.06f, 1f)
            bars[b] = norm
        }
        return bars
    }
}
