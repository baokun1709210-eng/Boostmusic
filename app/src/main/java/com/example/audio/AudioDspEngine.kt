package com.example.audio

import com.example.model.DspConstants
import com.example.model.DspState
import com.example.model.SplitMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified Float32 Stereo DSP Engine matching the exact Boost Pro X web audio graph,
 * shared by both Realtime Playback (AudioTrack) and High-Res Offline Export.
 */
class AudioDspEngine(private var sampleRate: Int) {

    // Tone + 10-band EQ + Exciter
    private val bassFilter = StereoBiquad()
    private val midFilter = StereoBiquad()
    private val trebleFilter = StereoBiquad()
    private val eqFilters = Array(10) { StereoBiquad() }
    private val exciterFilter = StereoBiquad()

    // Vocal Boost + De-esser
    private val vocalFilter = StereoBiquad()
    private val deEssFilter = StereoBiquad()

    // Voice Formants + Ring Mod
    private val formant1Filter = StereoBiquad()
    private val formant2Filter = StereoBiquad()
    private var robotPhase = 0.0

    // Tube Preamp filters
    private val preWarmFilter = StereoBiquad()
    private val preBodyFilter = StereoBiquad()
    private val prePresenceFilter = StereoBiquad()
    private val preDeHarshFilter = StereoBiquad()
    private val preAirFilter = StereoBiquad()

    // FX: Chorus
    private var chorusDelayL = MonoDelayLine(0.15f, sampleRate)
    private var chorusDelayR = MonoDelayLine(0.15f, sampleRate)
    private var chorusLfoPhase = 0.0

    // FX: Phaser (4 allpass stages)
    private val phaserStages = Array(4) { StereoBiquad() }
    private var phaserLfoPhase = 0.0

    // FX: Delay
    private var echoDelayL = MonoDelayLine(2.0f, sampleRate)
    private var echoDelayR = MonoDelayLine(2.0f, sampleRate)
    private val echoLowpass = StereoBiquad()

    // Spatial Haas + Rotate
    private var haasDelayL = MonoDelayLine(0.1f, sampleRate)
    private var rotateLfoPhase = 0.0

    // Reverb
    private var reverb = StereoReverb(sampleRate)

    // Dynamics
    private val limiter = StereoCompressor()
    private val compressor = StereoCompressor()
    private val antiDistComp = StereoCompressor()

    // Brightness stage
    private val brightHpf = StereoBiquad()
    private val brightClarity = StereoBiquad()
    private val brightPresence = StereoBiquad()
    private val brightAir = StereoBiquad()

    // Optional Khang crusher for export
    private val khangCrusher = KhangCrusherProcessor()

    fun setSampleRate(newSr: Int) {
        if (newSr == sampleRate) return
        sampleRate = newSr
        chorusDelayL = MonoDelayLine(0.15f, sampleRate)
        chorusDelayR = MonoDelayLine(0.15f, sampleRate)
        echoDelayL = MonoDelayLine(2.0f, sampleRate)
        echoDelayR = MonoDelayLine(2.0f, sampleRate)
        haasDelayL = MonoDelayLine(0.1f, sampleRate)
        reverb = StereoReverb(sampleRate)
        reset()
    }

    fun reset() {
        bassFilter.reset(); midFilter.reset(); trebleFilter.reset()
        eqFilters.forEach { it.reset() }
        exciterFilter.reset()
        vocalFilter.reset(); deEssFilter.reset()
        formant1Filter.reset(); formant2Filter.reset()
        preWarmFilter.reset(); preBodyFilter.reset(); prePresenceFilter.reset()
        preDeHarshFilter.reset(); preAirFilter.reset()
        chorusDelayL.reset(); chorusDelayR.reset()
        phaserStages.forEach { it.reset() }
        echoDelayL.reset(); echoDelayR.reset(); echoLowpass.reset()
        haasDelayL.reset()
        reverb.reset()
        limiter.reset(); compressor.reset(); antiDistComp.reset()
        brightHpf.reset(); brightClarity.reset(); brightPresence.reset(); brightAir.reset()
        robotPhase = 0.0; chorusLfoPhase = 0.0; phaserLfoPhase = 0.0; rotateLfoPhase = 0.0
    }

    fun processBlock(
        left: FloatArray,
        right: FloatArray,
        length: Int,
        state: DspState,
        includeKhang: Boolean = false
    ) {
        // 1. Configure static-per-block filter coefficients
        bassFilter.configure(StereoBiquad.Type.LOW_SHELF, sampleRate, state.bassFreq, 0.707f, state.bass)
        midFilter.configure(StereoBiquad.Type.PEAKING, sampleRate, state.midFreq, 1.0f, state.mid)
        trebleFilter.configure(StereoBiquad.Type.HIGH_SHELF, sampleRate, state.trebleFreq, 0.707f, state.treble)

        for (i in 0 until 10) {
            val type = when (i) {
                0 -> StereoBiquad.Type.LOW_SHELF
                9 -> StereoBiquad.Type.HIGH_SHELF
                else -> StereoBiquad.Type.PEAKING
            }
            eqFilters[i].configure(type, sampleRate, DspConstants.EQ_FREQS[i], 1.0f, state.eqBands.getOrElse(i) { 0f })
        }

        exciterFilter.configure(StereoBiquad.Type.HIGH_SHELF, sampleRate, 8000f, 0.707f, state.exc)

        val vPct = state.vocalBoost
        val vGain = if (state.vocalOn) (vPct / 100f).coerceAtLeast(0f) else 1f
        val vFilterDb = if (state.vocalOn && vPct > 100f) min(20f, log10(vPct / 100f) * 10f) else 0f
        vocalFilter.configure(StereoBiquad.Type.PEAKING, sampleRate, state.vocalFreq, state.vocalQ, vFilterDb)
        deEssFilter.configure(StereoBiquad.Type.HIGH_SHELF, sampleRate, 6000f, 0.707f, -state.deEss)

        formant1Filter.configure(StereoBiquad.Type.PEAKING, sampleRate, 500f, 3f, state.formant * 1.2f)
        formant2Filter.configure(StereoBiquad.Type.PEAKING, sampleRate, 1500f, 3f, state.formant * 1.0f)

        if (state.preampOn) {
            preWarmFilter.configure(StereoBiquad.Type.LOW_SHELF, sampleRate, 250f, 0.707f, state.preWarmth * 0.08f)
            preBodyFilter.configure(StereoBiquad.Type.PEAKING, sampleRate, 250f, 0.9f, state.preBody)
            prePresenceFilter.configure(StereoBiquad.Type.PEAKING, sampleRate, 3000f, 1.2f, state.prePresence)
            preDeHarshFilter.configure(StereoBiquad.Type.PEAKING, sampleRate, 3200f, 1.0f, -state.preDeHarsh)
            preAirFilter.configure(StereoBiquad.Type.HIGH_SHELF, sampleRate, 12000f, 0.707f, state.preAir)
        }

        echoLowpass.configure(StereoBiquad.Type.LOW_PASS, sampleRate, 4000f, 0.707f, 0f)

        if (state.brightOn) {
            brightHpf.configure(StereoBiquad.Type.HIGH_PASS, sampleRate, 1800f, 0.7f, 0f)
            brightClarity.configure(StereoBiquad.Type.PEAKING, sampleRate, 2500f, 1.0f, state.brightClarity)
            brightPresence.configure(StereoBiquad.Type.PEAKING, sampleRate, 4500f, 1.1f, state.brightPresence)
            brightAir.configure(StereoBiquad.Type.HIGH_SHELF, sampleRate, 12000f, 0.707f, state.brightAir)
        }

        // Precomputed scalars
        val robotNorm = (state.robot / 100f).coerceIn(0f, 1f)
        val robotInc = (2.0 * PI * (50.0 + state.robot * 200.0)) / sampleRate
        val preOutGain = DspMath.dbToLinear(state.preOut)
        val totalBoostGain = state.volume * state.gain * DspMath.dbToBoostGain(state.boostDb)

        val chorusMix = if (state.chorusOn) state.chorusMix / 100f else 0f
        val chorusInc = (2.0 * PI * state.chorusRate) / sampleRate
        val chorusDepthSamples = 0.003f * (state.chorusDepth / 100f) * sampleRate

        val phaserMix = if (state.phaserOn) state.phaserMix / 100f else 0f
        val phaserInc = (2.0 * PI * state.phaserRate) / sampleRate
        val phaserDepthHz = 1000f * (state.phaserDepth / 100f)

        val delayMix = if (state.delayOn) state.delayMix / 100f else 0f
        val delaySamples = (state.delayTime * sampleRate).coerceAtLeast(1f)
        val delayFb = (state.delayFeedback / 100f).coerceIn(0f, 0.92f)

        val rotateInc = (2.0 * PI * state.rotateSpeed) / sampleRate
        val spatialWidthFactor = state.spatialWidth / 100f
        val haasSamples = if (state.haasOn) (state.haas / 1000f) * sampleRate else 0f

        val splitAmt = state.splitAmt / 100f
        val stereoWidth = state.width / 100f

        val compMakeupLin = DspMath.dbToLinear(if (state.compOn) state.compMakeup else 0f)
        val brightMakeupLin = if (state.brightOn) DspMath.dbToLinear(state.brightAmount) else 1f
        val brightWetGain = if (state.brightOn) (state.brightHarm / 100f) * 0.6f else 0f

        val antiAmt = state.antiDistAmt / 100f
        val antiAttackSec = (state.antiDistSpeed / 3000f).coerceAtLeast(0.001f)
        val antiReleaseSec = 0.1f + antiAmt * 0.2f
        val antiMakeupLin = if (state.antiDistOn) (1f + antiAmt * 0.6f) else 1f

        for (i in 0 until length) {
            var l = left[i]
            var r = right[i]

            // Tone (Bass, Mid, Treble)
            if (state.bass != 0f) {
                l = bassFilter.processLeft(l)
                r = bassFilter.processRight(r)
            }
            if (state.mid != 0f) {
                l = midFilter.processLeft(l)
                r = midFilter.processRight(r)
            }
            if (state.treble != 0f) {
                l = trebleFilter.processLeft(l)
                r = trebleFilter.processRight(r)
            }

            // 10-band EQ
            for (b in 0 until 10) {
                if (state.eqBands[b] != 0f) {
                    l = eqFilters[b].processLeft(l)
                    r = eqFilters[b].processRight(r)
                }
            }

            // Exciter + Saturation
            if (state.exc != 0f) {
                l = exciterFilter.processLeft(l)
                r = exciterFilter.processRight(r)
            }
            if (state.sat > 0f) {
                l = DspMath.saturateSample(l, state.sat)
                r = DspMath.saturateSample(r, state.sat)
            }

            // Vocal Boost + De-Esser
            if (state.vocalOn) {
                l = vocalFilter.processLeft(l) * vGain
                r = vocalFilter.processRight(r) * vGain
            }
            if (state.deEss > 0f) {
                l = deEssFilter.processLeft(l)
                r = deEssFilter.processRight(r)
            }

            // Voice Formants + Robot Ring Mod
            if (state.formant != 0f) {
                l = formant1Filter.processLeft(l)
                r = formant1Filter.processRight(r)
                l = formant2Filter.processLeft(l)
                r = formant2Filter.processRight(r)
            }
            if (state.voiceOn && robotNorm > 0f) {
                // Sawtooth oscillator in [-1, 1]
                val saw = ((robotPhase / PI) - 1.0).toFloat()
                val modGain = (1f - robotNorm * 0.6f) + robotNorm * saw
                l *= modGain
                r *= modGain
                robotPhase = (robotPhase + robotInc) % (2.0 * PI)
            }

            // Tube Preamp Stage
            if (state.preampOn) {
                l = DspMath.tubeShapeSample(l, state.preDrive)
                r = DspMath.tubeShapeSample(r, state.preDrive)
                l = preWarmFilter.processLeft(l)
                r = preWarmFilter.processRight(r)
                l = preBodyFilter.processLeft(l)
                r = preBodyFilter.processRight(r)
                l = prePresenceFilter.processLeft(l)
                r = prePresenceFilter.processRight(r)
                l = preDeHarshFilter.processLeft(l)
                r = preDeHarshFilter.processRight(r)
                l = preAirFilter.processLeft(l)
                r = preAirFilter.processRight(r)
                l *= preOutGain
                r *= preOutGain
            }

            // Volume * Gain * Extreme Boost
            l *= totalBoostGain
            r *= totalBoostGain

            // Chorus
            if (chorusMix > 0f) {
                val lfo = sin(chorusLfoPhase).toFloat()
                val delaySmp = (0.02f * sampleRate) + lfo * chorusDepthSamples
                chorusDelayL.push(l)
                chorusDelayR.push(r)
                val wetL = chorusDelayL.read(delaySmp)
                val wetR = chorusDelayR.read(delaySmp)
                val dry = 1f - chorusMix * 0.7f
                l = l * dry + wetL * chorusMix
                r = r * dry + wetR * chorusMix
                chorusLfoPhase = (chorusLfoPhase + chorusInc) % (2.0 * PI)
            }

            // Phaser (4 allpass stages)
            if (phaserMix > 0f) {
                val lfo = sin(phaserLfoPhase).toFloat()
                var apL = l
                var apR = r
                for (s in 0 until 4) {
                    val baseFreq = 200f + s * 300f
                    val modFreq = (baseFreq + lfo * phaserDepthHz).coerceIn(60f, 12000f)
                    phaserStages[s].configure(StereoBiquad.Type.ALL_PASS, sampleRate, modFreq, 0.7f, 0f)
                    apL = phaserStages[s].processLeft(apL)
                    apR = phaserStages[s].processRight(apR)
                }
                val dry = 1f - phaserMix * 0.5f
                l = l * dry + apL * phaserMix
                r = r * dry + apR * phaserMix
                phaserLfoPhase = (phaserLfoPhase + phaserInc) % (2.0 * PI)
            }

            // Delay (Echo)
            if (delayMix > 0f) {
                val tapL = echoDelayL.read(delaySamples)
                val tapR = echoDelayR.read(delaySamples)
                val filtL = echoLowpass.processLeft(tapL)
                val filtR = echoLowpass.processRight(tapR)
                echoDelayL.push(l + filtL * delayFb)
                echoDelayR.push(r + filtR * delayFb)
                l += filtL * delayMix
                r += filtR * delayMix
            }

            // Spatial 3D: Panning / Auto-Rotate + Width + Haas
            val pan = if (state.rotateOn) {
                val amp = min(1f, state.spatialPan / 100f + 0.9f)
                val p = (sin(rotateLfoPhase).toFloat() * amp).coerceIn(-1f, 1f)
                rotateLfoPhase = (rotateLfoPhase + rotateInc) % (2.0 * PI)
                p
            } else {
                (state.spatialPan / 100f).coerceIn(-1f, 1f)
            }
            if (pan != 0f) {
                val panNorm = (pan + 1f) * 0.5f
                val gainL = cos(panNorm * PI * 0.5).toFloat()
                val gainR = sin(panNorm * PI * 0.5).toFloat()
                l *= gainL * 1.414f
                r *= gainR * 1.414f
            }

            if (spatialWidthFactor != 1f) {
                val midS = (l + r) * 0.5f
                val sideS = (l - r) * 0.5f * spatialWidthFactor
                l = midS + sideS
                r = midS - sideS
            }

            if (haasSamples > 0f) {
                haasDelayL.push(l)
                l = haasDelayL.read(haasSamples)
            }

            // Vocal / Instrumental Mid-Side Split + Width
            if (state.splitMode != SplitMode.OFF || stereoWidth != 1f) {
                val midS = (l + r) * 0.5f
                val sideS = (l - r) * 0.5f
                when (state.splitMode) {
                    SplitMode.VOCAL -> {
                        val sGain = (1f - splitAmt) * stereoWidth
                        l = midS + sideS * sGain
                        r = midS - sideS * sGain
                    }
                    SplitMode.INSTRUMENTAL -> {
                        val mGain = 1f - splitAmt
                        l = midS * mGain + sideS * stereoWidth
                        r = midS * mGain - sideS * stereoWidth
                    }
                    SplitMode.OFF -> {
                        l = midS + sideS * stereoWidth
                        r = midS - sideS * stereoWidth
                    }
                }
            }

            // Reverb
            if (state.reverbOn && state.rev > 0f) {
                val (revL, revR) = reverb.process(l, r, state.rev)
                l = revL
                r = revR
            }

            // Protective Limiter
            if (state.limiterOn) {
                val (limL, limR) = limiter.process(
                    left = l,
                    right = r,
                    sampleRate = sampleRate,
                    thresholdDb = -1f,
                    kneeDb = 0f,
                    ratio = 20f,
                    attackSec = 0.003f,
                    releaseSec = 0.1f
                )
                l = limL
                r = limR
            }

            // Main Dynamics Compressor
            if (state.compOn) {
                val (cL, cR) = compressor.process(
                    left = l,
                    right = r,
                    sampleRate = sampleRate,
                    thresholdDb = state.compThreshold,
                    kneeDb = state.compKnee,
                    ratio = state.compRatio,
                    attackSec = state.compAttack,
                    releaseSec = state.compRelease,
                    makeupLinear = compMakeupLin
                )
                l = cL
                r = cR
            }

            // Harmonic Brightness Stage
            if (state.brightOn) {
                val hpL = brightHpf.processLeft(l)
                val hpR = brightHpf.processRight(r)
                val excL = DspMath.brightExciterSample(hpL, state.brightHarm) * brightWetGain
                val excR = DspMath.brightExciterSample(hpR, state.brightHarm) * brightWetGain
                l += excL
                r += excR
                l = brightClarity.processLeft(l)
                r = brightClarity.processRight(r)
                l = brightPresence.processLeft(l)
                r = brightPresence.processRight(r)
                l = brightAir.processLeft(l)
                r = brightAir.processRight(r)
                l *= brightMakeupLin
                r *= brightMakeupLin
            }

            // Anti-Distortion Stage
            if (state.antiDistOn) {
                val (aL, aR) = antiDistComp.process(
                    left = l,
                    right = r,
                    sampleRate = sampleRate,
                    thresholdDb = state.antiDistThr,
                    kneeDb = 4f + antiAmt * 8f,
                    ratio = 4f + antiAmt * 16f,
                    attackSec = antiAttackSec,
                    releaseSec = antiReleaseSec,
                    makeupLinear = antiMakeupLin
                )
                l = aL
                r = aR
            }

            // Soft Clip
            if (state.softClipOn) {
                l = DspMath.softClipSample(l)
                r = DspMath.softClipSample(r)
            } else {
                l = l.coerceIn(-1f, 1f)
                r = r.coerceIn(-1f, 1f)
            }

            left[i] = if (l.isFinite()) l else 0f
            right[i] = if (r.isFinite()) r else 0f
        }

        if (includeKhang) {
            khangCrusher.processBlock(left, right, length)
        }
    }
}
