package com.videomix.android.data

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin on-device Spectral Subtraction Audio Denoiser (DSP, NOT a neural ML model).
 *
 * Pipeline per channel:
 *  1) 80 Hz single-pole high-pass rumble filter.
 *  2) 50% overlap-add Hann-windowed 512-point radix-2 FFT.
 *  3) Adaptive minimum-tracking noise-floor estimator per frequency bin.
 *  4) Over-subtracted Wiener-style spectral gain with musical-noise flooring to preserve speech clarity.
 */
@UnstableApi
class SpectralDenoiseAudioProcessor(
    private val enabled: Boolean,
    private val strength: Float = 0.72f
) : BaseAudioProcessor() {

    private var channels = 1
    private var sampleRate = 48000
    private var states: Array<ChannelState> = emptyArray()

    private class ChannelState {
        val window = FloatArray(FFT_SIZE) { i ->
            (0.5 - 0.5 * cos(2.0 * PI * i / FFT_SIZE)).toFloat()
        }
        val inputRing = FloatArray(FFT_SIZE)
        val outputAccum = FloatArray(FFT_SIZE)
        val fftRe = FloatArray(FFT_SIZE)
        val fftIm = FloatArray(FFT_SIZE)
        val noiseFloor = FloatArray(FFT_SIZE / 2 + 1) { 0.0025f }
        val prevGain = FloatArray(FFT_SIZE / 2 + 1) { 1f }
        var hopPos = 0
        var framesSeen = 0
        var hpPrevIn = 0f
        var hpPrevOut = 0f

        fun reset() {
            inputRing.fill(0f)
            outputAccum.fill(0f)
            noiseFloor.fill(0.0025f)
            prevGain.fill(1f)
            hopPos = 0
            framesSeen = 0
            hpPrevIn = 0f
            hpPrevOut = 0f
        }
    }

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (!enabled || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        channels = max(1, inputAudioFormat.channelCount)
        sampleRate = max(8000, inputAudioFormat.sampleRate)
        states = Array(channels) { ChannelState() }
        return inputAudioFormat
    }

    override fun onFlush() {
        states.forEach { it.reset() }
    }

    override fun onReset() {
        states = emptyArray()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)
        val inputLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val frameCount = remaining / (channels * 2)
        val hpAlpha = (1.0 / (1.0 + (2.0 * PI * 80.0 / sampleRate))).toFloat()
        val safeStrength = strength.coerceIn(0.2f, 1.0f)

        for (i in 0 until frameCount) {
            for (c in 0 until channels) {
                val raw = inputLe.short / 32768f
                val st = states[c]

                // 1) High-pass filter removes low rumble / wind thumps
                val hp = hpAlpha * (st.hpPrevOut + raw - st.hpPrevIn)
                st.hpPrevIn = raw
                st.hpPrevOut = hp

                // Shift sample into analysis frame
                st.inputRing[HOP_SIZE + st.hopPos] = hp
                val processed = st.outputAccum[st.hopPos]
                st.outputAccum[st.hopPos] = st.outputAccum[HOP_SIZE + st.hopPos]
                st.outputAccum[HOP_SIZE + st.hopPos] = 0f

                st.hopPos++
                if (st.hopPos == HOP_SIZE) {
                    processHop(st, safeStrength)
                    // Slide analysis window forward by one hop
                    System.arraycopy(st.inputRing, HOP_SIZE, st.inputRing, 0, HOP_SIZE)
                    st.hopPos = 0
                }

                val outSample = (processed * 32768f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(outSample.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        out.flip()
    }

    private fun processHop(st: ChannelState, strength: Float) {
        st.framesSeen++
        for (k in 0 until FFT_SIZE) {
            st.fftRe[k] = st.inputRing[k] * st.window[k]
            st.fftIm[k] = 0f
        }
        fftInPlace(st.fftRe, st.fftIm, inverse = false)

        val alphaSub = 1.1f + strength * 1.4f
        val gainFloor = (0.32f - strength * 0.22f).coerceIn(0.08f, 0.35f)
        val half = FFT_SIZE / 2

        for (k in 0..half) {
            val re = st.fftRe[k]
            val im = st.fftIm[k]
            val mag = sqrt(re * re + im * im)

            // Adaptive minimum-tracking noise floor estimation
            if (st.framesSeen <= 12) {
                st.noiseFloor[k] = st.noiseFloor[k] * 0.8f + mag * 0.2f
            } else if (mag < st.noiseFloor[k]) {
                st.noiseFloor[k] = st.noiseFloor[k] * 0.86f + mag * 0.14f
            } else {
                // Slow upward drift prevents getting permanently stuck at zero
                st.noiseFloor[k] = st.noiseFloor[k] * 0.996f + mag * 0.004f
            }

            val noiseEst = st.noiseFloor[k]
            val rawGain = if (mag > 1e-6f) {
                ((mag - alphaSub * noiseEst) / mag).coerceIn(gainFloor, 1.0f)
            } else {
                gainFloor
            }
            // Temporal smoothing avoids "musical noise" chirping artifacts
            val smoothGain = st.prevGain[k] * 0.45f + rawGain * 0.55f
            st.prevGain[k] = smoothGain

            st.fftRe[k] = re * smoothGain
            st.fftIm[k] = im * smoothGain
            if (k in 1 until half) {
                val mirror = FFT_SIZE - k
                st.fftRe[mirror] *= smoothGain
                st.fftIm[mirror] *= smoothGain
            }
        }

        fftInPlace(st.fftRe, st.fftIm, inverse = true)
        for (k in 0 until FFT_SIZE) {
            st.outputAccum[k] += st.fftRe[k] * st.window[k]
        }
    }

    companion object {
        const val FFT_SIZE = 512
        const val HOP_SIZE = FFT_SIZE / 2

        /**
         * Iterative Cooley-Tukey radix-2 FFT / IFFT (power-of-two array length).
         * Exposed internally for unit-testing signal fidelity and attenuation accuracy.
         */
        internal fun fftInPlace(re: FloatArray, im: FloatArray, inverse: Boolean) {
            val n = re.size
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while ((j and bit) != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                if (i < j) {
                    val tr = re[i]; re[i] = re[j]; re[j] = tr
                    val ti = im[i]; im[i] = im[j]; im[j] = ti
                }
            }

            var len = 2
            val sign = if (inverse) 2.0 * PI else -2.0 * PI
            while (len <= n) {
                val ang = sign / len
                val wlenRe = cos(ang).toFloat()
                val wlenIm = sin(ang).toFloat()
                val halfLen = len shr 1
                var i = 0
                while (i < n) {
                    var wRe = 1f
                    var wIm = 0f
                    for (k in 0 until halfLen) {
                        val uRe = re[i + k]
                        val uIm = im[i + k]
                        val vRe = re[i + k + halfLen] * wRe - im[i + k + halfLen] * wIm
                        val vIm = re[i + k + halfLen] * wIm + im[i + k + halfLen] * wRe
                        re[i + k] = uRe + vRe
                        im[i + k] = uIm + vIm
                        re[i + k + halfLen] = uRe - vRe
                        im[i + k + halfLen] = uIm - vIm
                        val nextWRe = wRe * wlenRe - wIm * wlenIm
                        wIm = wRe * wlenIm + wIm * wlenRe
                        wRe = nextWRe
                    }
                    i += len
                }
                len = len shl 1
            }

            if (inverse) {
                val invN = 1f / n
                for (i in 0 until n) {
                    re[i] *= invN
                    im[i] *= invN
                }
            }
        }
    }
}
