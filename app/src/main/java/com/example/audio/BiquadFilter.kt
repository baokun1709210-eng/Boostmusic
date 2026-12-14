package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stereo Biquad IIR filter following the Web Audio API / RBJ Audio EQ Cookbook equations.
 */
class StereoBiquad {
    enum class Type { LOW_SHELF, HIGH_SHELF, PEAKING, HIGH_PASS, LOW_PASS, ALL_PASS }

    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    // State per channel (Direct Form II Transposed for numerical stability)
    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    private var lastType: Type? = null
    private var lastFreq = -1f
    private var lastQ = -1f
    private var lastGainDb = Float.NaN
    private var lastSr = -1

    fun reset() {
        z1L = 0.0; z2L = 0.0
        z1R = 0.0; z2R = 0.0
    }

    fun configure(type: Type, sampleRate: Int, freqHz: Float, q: Float = 0.707f, gainDb: Float = 0f) {
        if (type == lastType && freqHz == lastFreq && q == lastQ && gainDb == lastGainDb && sampleRate == lastSr) {
            return
        }
        lastType = type
        lastFreq = freqHz
        lastQ = q
        lastGainDb = gainDb
        lastSr = sampleRate

        val sr = sampleRate.toDouble().coerceAtLeast(8000.0)
        val f = freqHz.toDouble().coerceIn(10.0, sr * 0.45)
        val w0 = 2.0 * PI * f / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val safeQ = q.toDouble().coerceAtLeast(0.05)

        val a0: Double
        val nb0: Double
        val nb1: Double
        val nb2: Double
        val na1: Double
        val na2: Double

        when (type) {
            Type.PEAKING -> {
                val amp = 10.0.pow(gainDb / 40.0)
                val alpha = sinW0 / (2.0 * safeQ)
                nb0 = 1.0 + alpha * amp
                nb1 = -2.0 * cosW0
                nb2 = 1.0 - alpha * amp
                a0 = 1.0 + alpha / amp
                na1 = -2.0 * cosW0
                na2 = 1.0 - alpha / amp
            }
            Type.LOW_SHELF -> {
                val amp = 10.0.pow(gainDb / 40.0)
                val alpha = sinW0 / 2.0 * sqrt((amp + 1.0 / amp) * (1.0 / 1.0 - 1.0) + 2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(amp) * alpha
                nb0 = amp * ((amp + 1.0) - (amp - 1.0) * cosW0 + twoSqrtAAlpha)
                nb1 = 2.0 * amp * ((amp - 1.0) - (amp + 1.0) * cosW0)
                nb2 = amp * ((amp + 1.0) - (amp - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (amp + 1.0) + (amp - 1.0) * cosW0 + twoSqrtAAlpha
                na1 = -2.0 * ((amp - 1.0) + (amp + 1.0) * cosW0)
                na2 = (amp + 1.0) + (amp - 1.0) * cosW0 - twoSqrtAAlpha
            }
            Type.HIGH_SHELF -> {
                val amp = 10.0.pow(gainDb / 40.0)
                val alpha = sinW0 / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(amp) * alpha
                nb0 = amp * ((amp + 1.0) + (amp - 1.0) * cosW0 + twoSqrtAAlpha)
                nb1 = -2.0 * amp * ((amp - 1.0) + (amp + 1.0) * cosW0)
                nb2 = amp * ((amp + 1.0) + (amp - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (amp + 1.0) - (amp - 1.0) * cosW0 + twoSqrtAAlpha
                na1 = 2.0 * ((amp - 1.0) - (amp + 1.0) * cosW0)
                na2 = (amp + 1.0) - (amp - 1.0) * cosW0 - twoSqrtAAlpha
            }
            Type.HIGH_PASS -> {
                val alpha = sinW0 / (2.0 * safeQ)
                nb0 = (1.0 + cosW0) / 2.0
                nb1 = -(1.0 + cosW0)
                nb2 = (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                na1 = -2.0 * cosW0
                na2 = 1.0 - alpha
            }
            Type.LOW_PASS -> {
                val alpha = sinW0 / (2.0 * safeQ)
                nb0 = (1.0 - cosW0) / 2.0
                nb1 = 1.0 - cosW0
                nb2 = (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                na1 = -2.0 * cosW0
                na2 = 1.0 - alpha
            }
            Type.ALL_PASS -> {
                val alpha = sinW0 / (2.0 * safeQ)
                nb0 = 1.0 - alpha
                nb1 = -2.0 * cosW0
                nb2 = 1.0 + alpha
                a0 = 1.0 + alpha
                na1 = -2.0 * cosW0
                na2 = 1.0 - alpha
            }
        }

        b0 = nb0 / a0
        b1 = nb1 / a0
        b2 = nb2 / a0
        a1 = na1 / a0
        a2 = na2 / a0
    }

    fun processLeft(x: Float): Float {
        val xd = x.toDouble()
        val y = b0 * xd + z1L
        z1L = b1 * xd - a1 * y + z2L
        z2L = b2 * xd - a2 * y
        return if (y.isFinite()) y.toFloat() else 0f
    }

    fun processRight(x: Float): Float {
        val xd = x.toDouble()
        val y = b0 * xd + z1R
        z1R = b1 * xd - a1 * y + z2R
        z2R = b2 * xd - a2 * y
        return if (y.isFinite()) y.toFloat() else 0f
    }
}
