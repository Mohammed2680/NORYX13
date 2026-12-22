package com.videomix.android.data

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.ReverbPreset
import com.videomix.android.domain.VoiceEffect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure-Kotlin per-channel voice character DSP core used identically by both
 * Media3 Transformer export ([VoiceEffectDspAudioProcessor]) and ExoPlayer live preview ([LiveClipAudioProcessor]).
 */
class VoiceEffectDspCore(
    private var effect: VoiceEffect = VoiceEffect.NONE
) {
    private var sampleRate = 48000
    private var channels = 1
    private var hpAlpha = 0f
    private var lpAlpha = 1f
    private var phaseRing = 0.0
    private var phaseTrem = 0.0
    private var phaseWobble = 0.0
    private var phaseDual = 0.0

    private var hpPrevIn = FloatArray(0)
    private var hpPrevOut = FloatArray(0)
    private var lpPrevOut = FloatArray(0)
    private var echoBuffers = Array(0) { FloatArray(0) }
    private var echoIdx = 0
    private var wobbleBuffers = Array(0) { FloatArray(0) }
    private var wobbleIdx = 0

    fun configure(sampleRate: Int, channels: Int) {
        this.sampleRate = max(8000, sampleRate)
        this.channels = max(1, channels)
        hpPrevIn = FloatArray(this.channels)
        hpPrevOut = FloatArray(this.channels)
        lpPrevOut = FloatArray(this.channels)
        val maxEchoSamples = (this.sampleRate * 0.45f).toInt().coerceAtLeast(1024)
        echoBuffers = Array(this.channels) { FloatArray(maxEchoSamples) }
        val maxWobbleSamples = (this.sampleRate * 0.06f).toInt().coerceAtLeast(256)
        wobbleBuffers = Array(this.channels) { FloatArray(maxWobbleSamples) }
        echoIdx = 0
        wobbleIdx = 0
        recomputeFilterCoeffs()
    }

    fun updateEffect(next: VoiceEffect) {
        if (next != effect) {
            effect = next
            recomputeFilterCoeffs()
            if (next == VoiceEffect.NONE) {
                reset()
            }
        }
    }

    fun reset() {
        hpPrevIn.fill(0f)
        hpPrevOut.fill(0f)
        lpPrevOut.fill(0f)
        echoBuffers.forEach { it.fill(0f) }
        wobbleBuffers.forEach { it.fill(0f) }
        echoIdx = 0
        wobbleIdx = 0
        phaseRing = 0.0
        phaseTrem = 0.0
        phaseWobble = 0.0
        phaseDual = 0.0
    }

    private fun recomputeFilterCoeffs() {
        val sr = sampleRate.toDouble()
        hpAlpha = if (effect.lowCutHz > 1f) {
            (1.0 / (1.0 + (2.0 * PI * effect.lowCutHz / sr))).toFloat()
        } else {
            0f
        }
        lpAlpha = if (effect.highCutHz > 1f) {
            val dt = 1.0 / sr
            val rc = 1.0 / (2.0 * PI * effect.highCutHz)
            (dt / (rc + dt)).toFloat()
        } else {
            1f
        }
    }

    fun hasCharacterDsp(): Boolean =
        effect != VoiceEffect.NONE && (
            effect.ringModMix > 0f ||
                effect.tremoloDepth > 0f ||
                effect.echoMix > 0f ||
                effect.lowCutHz > 1f ||
                effect.highCutHz > 1f ||
                effect.dualVoiceMix > 0f ||
                effect.wobbleDepth > 0f ||
                abs(effect.drive - 1f) > 0.02f
            )

    fun processFrame(samples: FloatArray, frameChannels: Int) {
        if (!hasCharacterDsp() || echoBuffers.isEmpty()) return
        val fx = effect
        val sr = sampleRate.toDouble()
        val chCount = min(frameChannels, channels)

        val ringInc = if (fx.ringModHz > 0f) (2.0 * PI * fx.ringModHz) / sr else 0.0
        val tremInc = if (fx.tremoloHz > 0f) (2.0 * PI * fx.tremoloHz) / sr else 0.0
        val wobbleInc = if (fx.wobbleHz > 0f) (2.0 * PI * fx.wobbleHz) / sr else 0.0
        val dualShiftHz = if (fx.dualVoiceMix > 0f) {
            val ratio = 2.0.pow((fx.dualVoiceSemitones / 12.0))
            (2.0 * PI * abs(1.0 - ratio) * 140.0) / sr
        } else 0.0

        val ringCarrier = if (ringInc > 0.0) sin(phaseRing).toFloat() else 1f
        val tremEnv = if (tremInc > 0.0) {
            val raw = (0.5 + 0.5 * sin(phaseTrem)).toFloat()
            val gate = if (fx.tremoloDepth > 0.7f) (if (raw > 0.42f) 1f else 0.08f) else raw
            1f - fx.tremoloDepth * (1f - gate)
        } else 1f
        val wobbleSin = if (wobbleInc > 0.0) sin(phaseWobble).toFloat() else 0f
        val dualCarrier = if (dualShiftHz > 0.0) sin(phaseDual).toFloat() else 0f

        val echoLen = echoBuffers[0].size
        val echoDelaySamples = ((fx.echoDelayMs / 1000f) * sampleRate).toInt().coerceIn(1, echoLen - 1)
        val echoReadIdx = (echoIdx - echoDelaySamples + echoLen) % echoLen

        val wobbleLen = wobbleBuffers[0].size
        val baseWobbleDelay = (sampleRate * 0.015f).toInt().coerceIn(4, wobbleLen - 4)
        val modWobbleOffset = (wobbleSin * fx.wobbleDepth * (sampleRate * 0.008f)).toInt()
        val wobbleReadIdx = (wobbleIdx - (baseWobbleDelay + modWobbleOffset).coerceIn(1, wobbleLen - 2) + wobbleLen) % wobbleLen

        for (c in 0 until chCount) {
            var x = samples[c]

            if (fx.lowCutHz > 1f) {
                val hp = hpAlpha * (hpPrevOut[c] + x - hpPrevIn[c])
                hpPrevIn[c] = x
                hpPrevOut[c] = hp
                x = hp
            }

            if (fx.highCutHz > 1f) {
                val lp = lpPrevOut[c] + lpAlpha * (x - lpPrevOut[c])
                lpPrevOut[c] = lp
                x = lp
            }

            if (fx.wobbleDepth > 0f) {
                val wb = wobbleBuffers[c]
                wb[wobbleIdx] = x
                val delayed = wb[wobbleReadIdx]
                x = x * (1f - fx.wobbleDepth * 0.45f) + delayed * (fx.wobbleDepth * 0.45f)
            }

            if (fx.dualVoiceMix > 0f) {
                val wb = wobbleBuffers[c]
                if (fx.wobbleDepth <= 0f) wb[wobbleIdx] = x
                val altReadIdx = (wobbleIdx - (sampleRate * 0.022f).toInt().coerceIn(1, wobbleLen - 2) + wobbleLen) % wobbleLen
                val secondVoice = wb[altReadIdx] * (0.65f + 0.35f * dualCarrier)
                x = x * (1f - fx.dualVoiceMix * 0.35f) + secondVoice * fx.dualVoiceMix
            }

            if (fx.ringModMix > 0f) {
                val modded = x * ringCarrier
                x = x * (1f - fx.ringModMix) + modded * fx.ringModMix
            }

            if (fx.tremoloDepth > 0f) {
                x *= tremEnv
            }

            if (abs(fx.drive - 1f) > 0.02f) {
                x = tanh((x * fx.drive).toDouble()).toFloat()
            }

            if (fx.echoMix > 0f) {
                val eb = echoBuffers[c]
                val delayed = eb[echoReadIdx]
                eb[echoIdx] = (x + delayed * fx.echoFeedback.coerceIn(0f, 0.85f)).coerceIn(-1.2f, 1.2f)
                x = x * (1f - fx.echoMix * 0.3f) + delayed * fx.echoMix
            }

            samples[c] = x.coerceIn(-1f, 1f)
        }

        if (echoLen > 0) echoIdx = (echoIdx + 1) % echoLen
        if (wobbleLen > 0) wobbleIdx = (wobbleIdx + 1) % wobbleLen
        if (ringInc > 0.0) phaseRing = (phaseRing + ringInc) % (2.0 * PI)
        if (tremInc > 0.0) phaseTrem = (phaseTrem + tremInc) % (2.0 * PI)
        if (wobbleInc > 0.0) phaseWobble = (phaseWobble + wobbleInc) % (2.0 * PI)
        if (dualShiftHz > 0.0) phaseDual = (phaseDual + dualShiftHz) % (2.0 * PI)
    }
}

/**
 * Pure-Kotlin Schroeder/Moorer stereo reverb DSP core shared identically by
 * export ([ReverbAudioProcessor]) and real-time preview ([LiveClipAudioProcessor]).
 */
class ReverbDspCore(
    private var preset: ReverbPreset = ReverbPreset.NORMAL
) {
    private var sampleRate = 48000
    private var channels = 1

    private var preDelayBufs = Array(0) { FloatArray(0) }
    private var preDelayIdx = 0
    private var preDelayLen = 1

    // 4 parallel damped comb filters per channel
    private var combBufs = Array(0) { Array(4) { FloatArray(0) } }
    private var combIdx = Array(0) { IntArray(4) }
    private var combLp = Array(0) { FloatArray(4) }

    // 2 series all-pass diffusers per channel
    private var apBufs = Array(0) { Array(2) { FloatArray(0) } }
    private var apIdx = Array(0) { IntArray(2) }

    private var springPhase = 0.0

    fun configure(sampleRate: Int, channels: Int) {
        this.sampleRate = max(8000, sampleRate)
        this.channels = max(1, channels)
        allocateBuffers()
    }

    fun updatePreset(next: ReverbPreset) {
        if (next != preset) {
            preset = next
            if (next == ReverbPreset.NORMAL) {
                reset()
            } else if (combBufs.isNotEmpty()) {
                allocateBuffers()
            }
        }
    }

    private fun allocateBuffers() {
        val sr = sampleRate
        val maxPre = (sr * 0.14f).toInt().coerceAtLeast(64)
        preDelayBufs = Array(channels) { FloatArray(maxPre) }
        preDelayLen = ((preset.preDelayMs / 1000f) * sr).toInt().coerceIn(1, maxPre - 1)
        preDelayIdx = 0

        val baseSpread = preset.delaySpreadMs.coerceAtLeast(18f)
        val combRatios = floatArrayOf(1.0f, 1.13f, 1.29f, 1.47f)
        val apMs = floatArrayOf(5.1f, 1.7f)

        combBufs = Array(channels) { ch ->
            val stereoOffset = if (ch == 1) 1.045f else 1.0f
            Array(4) { i ->
                val ms = baseSpread * combRatios[i] * stereoOffset
                val len = ((ms / 1000f) * sr).toInt().coerceIn(64, (sr * 0.35f).toInt())
                FloatArray(len)
            }
        }
        combIdx = Array(channels) { IntArray(4) }
        combLp = Array(channels) { FloatArray(4) }

        apBufs = Array(channels) { ch ->
            val stereoOffset = if (ch == 1) 1.08f else 1.0f
            Array(2) { i ->
                val len = (((apMs[i] * stereoOffset) / 1000f) * sr).toInt().coerceIn(24, (sr * 0.04f).toInt())
                FloatArray(len)
            }
        }
        apIdx = Array(channels) { IntArray(2) }
        springPhase = 0.0
    }

    fun reset() {
        preDelayBufs.forEach { it.fill(0f) }
        combBufs.forEach { ch -> ch.forEach { it.fill(0f) } }
        combLp.forEach { it.fill(0f) }
        apBufs.forEach { ch -> ch.forEach { it.fill(0f) } }
        combIdx.forEach { it.fill(0) }
        apIdx.forEach { it.fill(0) }
        preDelayIdx = 0
        springPhase = 0.0
    }

    fun processFrame(samples: FloatArray, frameChannels: Int) {
        if (preset == ReverbPreset.NORMAL || combBufs.isEmpty()) return
        val wet = preset.wetMix.coerceIn(0f, 0.85f)
        val dry = (1f - wet * 0.45f).coerceIn(0.35f, 1f)
        val damp = preset.damping.coerceIn(0.05f, 0.85f)
        val dampInv = 1f - damp
        val fb = preset.feedback.coerceIn(0.1f, 0.90f)
        val chCount = min(frameChannels, channels)
        val preLen = preDelayBufs[0].size
        val preRead = (preDelayIdx - preDelayLen + preLen) % preLen
        val springMod = if (preset == ReverbPreset.SPRING_REVERB) {
            val s = sin(springPhase).toFloat() * 0.06f
            springPhase = (springPhase + (2.0 * PI * 6.5) / sampleRate) % (2.0 * PI)
            s
        } else 0f

        for (c in 0 until chCount) {
            val input = samples[c]
            val pBuf = preDelayBufs[c]
            pBuf[preDelayIdx] = input
            val delayedIn = if (preset.preDelayMs > 1f) pBuf[preRead] else input

            var combSum = 0f
            val cBufs = combBufs[c]
            val cIdxs = combIdx[c]
            val cLps = combLp[c]
            for (i in 0 until 4) {
                val buf = cBufs[i]
                val idx = cIdxs[i]
                val y = buf[idx]
                val filtered = y * dampInv + cLps[i] * damp
                cLps[i] = filtered
                val effFb = (fb + springMod * if (i % 2 == 0) 1f else -1f).coerceIn(0.1f, 0.91f)
                buf[idx] = (delayedIn + filtered * effFb).coerceIn(-1.5f, 1.5f)
                cIdxs[i] = if (idx + 1 >= buf.size) 0 else idx + 1
                combSum += y
            }
            var out = combSum * 0.25f

            val aBufs = apBufs[c]
            val aIdxs = apIdx[c]
            for (i in 0 until 2) {
                val buf = aBufs[i]
                val idx = aIdxs[i]
                val bufOut = buf[idx]
                val apGain = 0.5f
                buf[idx] = (out + bufOut * apGain).coerceIn(-1.5f, 1.5f)
                out = -out * apGain + bufOut
                aIdxs[i] = if (idx + 1 >= buf.size) 0 else idx + 1
            }

            samples[c] = (input * dry + out * wet).coerceIn(-1f, 1f)
        }
        preDelayIdx = if (preDelayIdx + 1 >= preLen) 0 else preDelayIdx + 1
    }
}

/**
 * Pure-Kotlin 5-band biquad EQ helper shared by export and live preview.
 */
class FiveBandEqCore {
    private class Biquad {
        var b0 = 1.0
        var b1 = 0.0
        var b2 = 0.0
        var a1 = 0.0
        var a2 = 0.0
        var z1 = 0.0
        var z2 = 0.0

        fun reset() { z1 = 0.0; z2 = 0.0 }

        fun process(x: Double): Double {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun configureLowShelf(sampleRate: Double, freq: Double, gainDb: Double) {
            if (abs(gainDb) < 0.25) { b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq.coerceIn(20.0, sampleRate * 0.45) / sampleRate
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2.0 * kotlin.math.sqrt(2.0)
            val twoSqrtAAlpha = 2.0 * kotlin.math.sqrt(a) * alpha
            val a0 = (a + 1) + (a - 1) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1) - (a - 1) * cosW + twoSqrtAAlpha)) / a0
            b1 = (2 * a * ((a - 1) - (a + 1) * cosW)) / a0
            b2 = (a * ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha)) / a0
            a1 = (-2 * ((a - 1) + (a + 1) * cosW)) / a0
            a2 = ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha) / a0
        }

        fun configurePeak(sampleRate: Double, freq: Double, gainDb: Double, q: Double = 1.0) {
            if (abs(gainDb) < 0.25) { b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq.coerceIn(20.0, sampleRate * 0.45) / sampleRate
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / (2.0 * q)
            val a0 = 1.0 + alpha / a
            b0 = (1.0 + alpha * a) / a0
            b1 = (-2.0 * cosW) / a0
            b2 = (1.0 - alpha * a) / a0
            a1 = (-2.0 * cosW) / a0
            a2 = (1.0 - alpha / a) / a0
        }

        fun configureHighShelf(sampleRate: Double, freq: Double, gainDb: Double) {
            if (abs(gainDb) < 0.25) { b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq.coerceIn(20.0, sampleRate * 0.45) / sampleRate
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2.0 * kotlin.math.sqrt(2.0)
            val twoSqrtAAlpha = 2.0 * kotlin.math.sqrt(a) * alpha
            val a0 = (a + 1) - (a - 1) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1) + (a - 1) * cosW + twoSqrtAAlpha)) / a0
            b1 = (-2 * a * ((a - 1) + (a + 1) * cosW)) / a0
            b2 = (a * ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha)) / a0
            a1 = (2 * ((a - 1) - (a + 1) * cosW)) / a0
            a2 = ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha) / a0
        }
    }

    private var eq = AudioEqSettings()
    private var sampleRate = 48000
    private var channels = 1
    private var b60 = emptyArray<Biquad>()
    private var b230 = emptyArray<Biquad>()
    private var b910 = emptyArray<Biquad>()
    private var b3600 = emptyArray<Biquad>()
    private var b14k = emptyArray<Biquad>()

    fun configure(sampleRate: Int, channels: Int, nextEq: AudioEqSettings) {
        this.sampleRate = max(8000, sampleRate)
        this.channels = max(1, channels)
        this.eq = nextEq
        b60 = Array(this.channels) { Biquad() }
        b230 = Array(this.channels) { Biquad() }
        b910 = Array(this.channels) { Biquad() }
        b3600 = Array(this.channels) { Biquad() }
        b14k = Array(this.channels) { Biquad() }
        applyCoefficients()
    }

    fun updateEq(nextEq: AudioEqSettings) {
        if (nextEq != eq) {
            eq = nextEq
            if (b60.isNotEmpty()) applyCoefficients()
        }
    }

    private fun applyCoefficients() {
        val sr = sampleRate.toDouble()
        for (c in b60.indices) {
            b60[c].configureLowShelf(sr, 60.0, eq.band60Db.toDouble())
            b230[c].configurePeak(sr, 230.0, eq.lowGainDb.toDouble(), 1.0)
            b910[c].configurePeak(sr, 910.0, eq.midGainDb.toDouble(), 1.0)
            b3600[c].configurePeak(sr, 3600.0, eq.highGainDb.toDouble(), 1.0)
            b14k[c].configureHighShelf(sr, 14000.0, eq.band14kDb.toDouble())
        }
    }

    fun reset() {
        b60.forEach { it.reset() }
        b230.forEach { it.reset() }
        b910.forEach { it.reset() }
        b3600.forEach { it.reset() }
        b14k.forEach { it.reset() }
    }

    fun processFrame(samples: FloatArray, frameChannels: Int) {
        if (eq.isNeutral || b60.isEmpty()) return
        val chCount = min(frameChannels, channels)
        for (c in 0 until chCount) {
            var s = samples[c].toDouble()
            s = b60[c].process(s)
            s = b230[c].process(s)
            s = b910[c].process(s)
            s = b3600[c].process(s)
            s = b14k[c].process(s)
            samples[c] = s.toFloat().coerceIn(-1f, 1f)
        }
    }
}

/**
 * Export-pipeline Media3 processor applying character DSP for all 25 VoiceEffect presets.
 */
@UnstableApi
class VoiceEffectDspAudioProcessor(
    private val effect: VoiceEffect
) : BaseAudioProcessor() {
    private val core = VoiceEffectDspCore(effect)
    private var frameScratch = FloatArray(2)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!core.hasCharacterDsp() || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val ch = max(1, inputAudioFormat.channelCount)
        if (frameScratch.size < ch) frameScratch = FloatArray(ch)
        core.configure(inputAudioFormat.sampleRate, ch)
        return inputAudioFormat
    }

    override fun onFlush() { core.reset() }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)
        val inLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val ch = max(1, inputAudioFormat.channelCount)
        val frameCount = remaining / (ch * 2)
        for (i in 0 until frameCount) {
            for (c in 0 until ch) {
                frameScratch[c] = inLe.short / 32768f
            }
            core.processFrame(frameScratch, ch)
            for (c in 0 until ch) {
                val pcm = (frameScratch[c] * 32768f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(pcm.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }
}

/**
 * Export-pipeline Media3 processor applying Schroeder/Moorer stereo reverb presets.
 */
@UnstableApi
class ReverbAudioProcessor(
    private val preset: ReverbPreset
) : BaseAudioProcessor() {
    private val core = ReverbDspCore(preset)
    private var frameScratch = FloatArray(2)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (preset == ReverbPreset.NORMAL || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val ch = max(1, inputAudioFormat.channelCount)
        if (frameScratch.size < ch) frameScratch = FloatArray(ch)
        core.configure(inputAudioFormat.sampleRate, ch)
        return inputAudioFormat
    }

    override fun onFlush() { core.reset() }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)
        val inLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val ch = max(1, inputAudioFormat.channelCount)
        val frameCount = remaining / (ch * 2)
        for (i in 0 until frameCount) {
            for (c in 0 until ch) {
                frameScratch[c] = inLe.short / 32768f
            }
            core.processFrame(frameScratch, ch)
            for (c in 0 until ch) {
                val pcm = (frameScratch[c] * 32768f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(pcm.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }
}

/**
 * Dynamic, single-pass real-time AudioProcessor attached to ExoPlayer's AudioSink.
 * Applies the selected clip's EXACT DSP chain during live timeline preview:
 *   Noise Reduction -> Voice Character DSP -> 5-Band EQ -> Reverb -> Fade In/Out -> Volume/Mute
 * Pitch & speed are applied once via ExoPlayer PlaybackParameters (never duplicated here).
 */
@UnstableApi
class LiveClipAudioProcessor : BaseAudioProcessor() {

    data class LiveConfig(
        val settings: ClipAudioSettings = ClipAudioSettings(),
        val clipDurationMs: Long = 0L,
        val clipTrimStartMs: Long = 0L,
        val clipPlaybackSpeed: Float = 1.0f,
        val bypass: Boolean = false
    )

    @Volatile
    private var config = LiveConfig()

    @Volatile
    private var currentPlayerPosMs: Long = 0L

    private val voiceCore = VoiceEffectDspCore()
    private val eqCore = FiveBandEqCore()
    private val reverbCore = ReverbDspCore()
    private var frameScratch = FloatArray(2)

    // Simple soft noise gate state
    private var gateEnv = 0f
    private var gateGain = 1f
    // Simple high-pass + spectral-lite attenuation state for low-latency real-time spectral mode
    private var specHpPrevIn = FloatArray(2)
    private var specHpPrevOut = FloatArray(2)
    private var specFloor = 0.008f
    private var smoothVol = 1f

    fun updateConfig(
        settings: ClipAudioSettings,
        clipDurationMs: Long,
        clipTrimStartMs: Long,
        clipPlaybackSpeed: Float,
        bypass: Boolean = false
    ) {
        config = LiveConfig(
            settings = settings,
            clipDurationMs = clipDurationMs.coerceAtLeast(0L),
            clipTrimStartMs = clipTrimStartMs.coerceAtLeast(0L),
            clipPlaybackSpeed = clipPlaybackSpeed.coerceIn(0.25f, 4.0f),
            bypass = bypass
        )
    }

    fun updatePlayerPositionMs(posMs: Long) {
        currentPlayerPosMs = posMs.coerceAtLeast(0L)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val ch = max(1, inputAudioFormat.channelCount)
        val sr = max(8000, inputAudioFormat.sampleRate)
        if (frameScratch.size < ch) frameScratch = FloatArray(ch)
        specHpPrevIn = FloatArray(ch)
        specHpPrevOut = FloatArray(ch)
        voiceCore.configure(sr, ch)
        eqCore.configure(sr, ch, config.settings.eq)
        reverbCore.configure(sr, ch)
        return inputAudioFormat
    }

    override fun onFlush() {
        voiceCore.reset()
        eqCore.reset()
        reverbCore.reset()
        gateEnv = 0f
        gateGain = 1f
        specHpPrevIn.fill(0f)
        specHpPrevOut.fill(0f)
        specFloor = 0.008f
        smoothVol = config.settings.effectiveVolume
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val snap = config
        if (snap.bypass || snap.settings.isDefault) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val fx = snap.settings
        voiceCore.updateEffect(fx.voiceEffect)
        eqCore.updateEq(fx.eq)
        reverbCore.updatePreset(fx.reverbPreset)

        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)
        val inLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val ch = max(1, inputAudioFormat.channelCount)
        val sr = max(8000, inputAudioFormat.sampleRate)
        val frameCount = remaining / (ch * 2)
        val targetVol = fx.effectiveVolume
        val hpAlpha = (1.0 / (1.0 + (2.0 * PI * 80.0 / sr))).toFloat()

        // Compute fade envelope relative to the clip's own selected window
        val clipOffsetMs = (currentPlayerPosMs - snap.clipTrimStartMs).coerceAtLeast(0L)
        val effClipDurMs = if (snap.clipDurationMs > 0L) {
            (snap.clipDurationMs / snap.clipPlaybackSpeed).toLong().coerceAtLeast(1L)
        } else 0L
        val fadeInMs = (fx.fadeInSec.coerceAtLeast(0f) * 1000f)
        val fadeOutMs = (fx.fadeOutSec.coerceAtLeast(0f) * 1000f)

        for (i in 0 until frameCount) {
            val posMs = (clipOffsetMs + (i * 1000L) / sr)
            var fadeGain = 1f
            if (fadeInMs > 1f && posMs < fadeInMs) {
                fadeGain = min(fadeGain, posMs / fadeInMs)
            }
            if (fadeOutMs > 1f && effClipDurMs > 0L) {
                val startOut = (effClipDurMs - fadeOutMs).coerceAtLeast(0f)
                if (posMs >= startOut) {
                    fadeGain = min(fadeGain, (effClipDurMs - posMs).coerceAtLeast(0L).toFloat() / fadeOutMs)
                }
            }
            fadeGain = fadeGain.coerceIn(0f, 1f)

            var peak = 0f
            for (c in 0 until ch) {
                val sample = inLe.short / 32768f
                frameScratch[c] = sample
                val a = abs(sample)
                if (a > peak) peak = a
            }

            // 1) Noise Reduction DSP
            when (fx.noiseReductionMode) {
                NoiseReductionMode.OFF -> Unit
                NoiseReductionMode.BASIC_GATE -> {
                    val envCoeff = if (peak > gateEnv) 0.15f else 0.002f
                    gateEnv += (peak - gateEnv) * envCoeff
                    val targetGate = if (gateEnv < 0.018f) 0.22f else 1f
                    val gainCoeff = if (targetGate > gateGain) 0.02f else 0.004f
                    gateGain += (targetGate - gateGain) * gainCoeff
                    for (c in 0 until ch) frameScratch[c] *= gateGain
                }
                NoiseReductionMode.SPECTRAL_DENOISE -> {
                    // Low-latency rumble high-pass + adaptive broadband floor suppressor
                    specFloor = if (peak < specFloor) specFloor * 0.92f + peak * 0.08f
                    else specFloor * 0.9992f + peak * 0.0008f
                    val snrGain = if (peak > 1e-5f) {
                        ((peak - specFloor * 1.9f) / peak).coerceIn(0.16f, 1f)
                    } else 0.16f
                    for (c in 0 until ch) {
                        val raw = frameScratch[c]
                        val hp = hpAlpha * (specHpPrevOut[c] + raw - specHpPrevIn[c])
                        specHpPrevIn[c] = raw
                        specHpPrevOut[c] = hp
                        frameScratch[c] = hp * snrGain
                    }
                }
            }

            // 2) Voice Changer Character DSP
            voiceCore.processFrame(frameScratch, ch)

            // 3) Five-Band Equalizer
            eqCore.processFrame(frameScratch, ch)

            // 4) Stereo Reverb
            reverbCore.processFrame(frameScratch, ch)

            // 5) Fade In/Out + Volume Envelope + 6) Per-clip Volume & Mute (smoothed to prevent clicks)
            val envGain = if (fx.volumeEnvelope.isNotEmpty() && effClipDurMs > 0L) {
                com.videomix.android.domain.sampleVolumeEnvelope(
                    fx.volumeEnvelope,
                    (posMs.toFloat() / effClipDurMs.toFloat()).coerceIn(0f, 1f)
                )
            } else 1f
            smoothVol += (targetVol - smoothVol) * 0.02f
            val finalGain = smoothVol * fadeGain * envGain

            for (c in 0 until ch) {
                val pcm = (frameScratch[c] * finalGain * 32768f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(pcm.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }
}

/**
 * Media3 Transformer AudioProcessor applying keyframed Volume Envelope points [0..200%]
 * smoothly across a clip's exported duration.
 */
@UnstableApi
class VolumeEnvelopeAudioProcessor(
    private val points: List<com.videomix.android.domain.VolumeEnvelopePoint>,
    private val clipDurationMs: Long
) : BaseAudioProcessor() {

    private var framesProcessed: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && points.isNotEmpty() && clipDurationMs > 0L) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun onFlush() {
        framesProcessed = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)
        val inLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val ch = max(1, inputAudioFormat.channelCount)
        val sr = max(8000, inputAudioFormat.sampleRate)
        val frameCount = remaining / (ch * 2)
        val safeDur = max(1L, clipDurationMs)

        for (i in 0 until frameCount) {
            val posMs = (framesProcessed * 1000L) / sr
            val progress = (posMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
            val gain = com.videomix.android.domain.sampleVolumeEnvelope(points, progress)
            for (c in 0 until ch) {
                val pcm = (inLe.short * gain).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(pcm.toShort())
            }
            framesProcessed++
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }
}

