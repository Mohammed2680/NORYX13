package com.videomix.android.data

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.videomix.android.domain.AudioEqSettings
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real 3-band biquad PCM 16-bit parametric equalizer (120 Hz low shelf, 1 kHz peak, 8 kHz high shelf).
 */
@UnstableApi
class ThreeBandEqAudioProcessor(
    private val eq: AudioEqSettings
) : BaseAudioProcessor() {

    private class Biquad {
        var b0 = 1.0
        var b1 = 0.0
        var b2 = 0.0
        var a1 = 0.0
        var a2 = 0.0
        var z1 = 0.0
        var z2 = 0.0

        fun reset() {
            z1 = 0.0
            z2 = 0.0
        }

        fun process(x: Double): Double {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun configureLowShelf(sampleRate: Double, freq: Double, gainDb: Double) {
            if (abs(gainDb) < 0.25) {
                b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq.coerceIn(20.0, sampleRate * 0.45) / sampleRate
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2.0 * sqrt(2.0)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1) + (a - 1) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1) - (a - 1) * cosW + twoSqrtAAlpha)) / a0
            b1 = (2 * a * ((a - 1) - (a + 1) * cosW)) / a0
            b2 = (a * ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha)) / a0
            a1 = (-2 * ((a - 1) + (a + 1) * cosW)) / a0
            a2 = ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha) / a0
        }

        fun configurePeak(sampleRate: Double, freq: Double, gainDb: Double, q: Double = 1.0) {
            if (abs(gainDb) < 0.25) {
                b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return
            }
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
            if (abs(gainDb) < 0.25) {
                b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0; return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freq.coerceIn(20.0, sampleRate * 0.45) / sampleRate
            val cosW = cos(w0)
            val sinW = sin(w0)
            val alpha = sinW / 2.0 * sqrt(2.0)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1) - (a - 1) * cosW + twoSqrtAAlpha
            b0 = (a * ((a + 1) + (a - 1) * cosW + twoSqrtAAlpha)) / a0
            b1 = (-2 * a * ((a - 1) + (a + 1) * cosW)) / a0
            b2 = (a * ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha)) / a0
            a1 = (2 * ((a - 1) - (a + 1) * cosW)) / a0
            a2 = ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha) / a0
        }
    }

    private var b60Filters: Array<Biquad> = emptyArray()
    private var b230Filters: Array<Biquad> = emptyArray()
    private var b910Filters: Array<Biquad> = emptyArray()
    private var b3600Filters: Array<Biquad> = emptyArray()
    private var b14kFilters: Array<Biquad> = emptyArray()

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (eq.isNeutral || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val sr = max(8000, inputAudioFormat.sampleRate).toDouble()
        val ch = max(1, inputAudioFormat.channelCount)
        b60Filters = Array(ch) { Biquad().apply { configureLowShelf(sr, 60.0, eq.band60Db.toDouble()) } }
        b230Filters = Array(ch) { Biquad().apply { configurePeak(sr, 230.0, eq.lowGainDb.toDouble(), 1.0) } }
        b910Filters = Array(ch) { Biquad().apply { configurePeak(sr, 910.0, eq.midGainDb.toDouble(), 1.0) } }
        b3600Filters = Array(ch) { Biquad().apply { configurePeak(sr, 3600.0, eq.highGainDb.toDouble(), 1.0) } }
        b14kFilters = Array(ch) { Biquad().apply { configureHighShelf(sr, 14000.0, eq.band14kDb.toDouble()) } }
        return inputAudioFormat
    }

    override fun onFlush() {
        b60Filters.forEach { it.reset() }
        b230Filters.forEach { it.reset() }
        b910Filters.forEach { it.reset() }
        b3600Filters.forEach { it.reset() }
        b14kFilters.forEach { it.reset() }
    }

    override fun onReset() {
        b60Filters = emptyArray()
        b230Filters = emptyArray()
        b910Filters = emptyArray()
        b3600Filters = emptyArray()
        b14kFilters = emptyArray()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val inputLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val ch = max(1, inputAudioFormat.channelCount)
        val frameCount = remaining / (ch * 2)
        for (i in 0 until frameCount) {
            for (c in 0 until ch) {
                var s = inputLe.short.toDouble()
                s = b60Filters[c].process(s)
                s = b230Filters[c].process(s)
                s = b910Filters[c].process(s)
                s = b3600Filters[c].process(s)
                s = b14kFilters[c].process(s)
                val out = s.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(out.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }
}

/**
 * Gentle soft-knee PCM noise gate / background hiss reducer for voice clarity.
 */
@UnstableApi
class SoftNoiseGateAudioProcessor(
    private val enabled: Boolean,
    private val thresholdNormalized: Float = 0.018f,
    private val attenuationGain: Float = 0.22f
) : BaseAudioProcessor() {

    private var envelope = 0f
    private var smoothGain = 1f

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (!enabled || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        envelope = 0f
        smoothGain = 1f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val inputLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val ch = max(1, inputAudioFormat.channelCount)
        val frameCount = remaining / (ch * 2)
        for (i in 0 until frameCount) {
            val basePos = inputLe.position()
            var peak = 0f
            for (c in 0 until ch) {
                val sampleAbs = abs(inputLe.getShort(basePos + c * 2).toInt()) / 32768f
                if (sampleAbs > peak) peak = sampleAbs
            }
            val envCoeff = if (peak > envelope) 0.15f else 0.002f
            envelope += (peak - envelope) * envCoeff
            val targetGain = if (envelope < thresholdNormalized) attenuationGain else 1f
            val gainCoeff = if (targetGain > smoothGain) 0.02f else 0.004f
            smoothGain += (targetGain - smoothGain) * gainCoeff

            for (c in 0 until ch) {
                val sample = inputLe.short
                val out = (sample * smoothGain).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(out.toShort())
            }
        }
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }
}

/**
 * Lowers background music volume smoothly during specified voiceover time windows (audio ducking).
 */
@UnstableApi
class AudioDuckingProcessor(
    private val duckWindowsMs: List<Pair<Long, Long>>,
    private val duckGain: Float = 0.28f
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L
    private var currentGain: Float = 1f

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (duckWindowsMs.isEmpty() || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
        currentGain = 1f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val inputLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val ch = max(1, inputAudioFormat.channelCount)
        val sr = max(1, inputAudioFormat.sampleRate).toLong()
        val frameCount = remaining / (ch * 2)

        for (i in 0 until frameCount) {
            val timeMs = ((processedFrames + i) * 1000L) / sr
            val inVoiceover = duckWindowsMs.any { (start, end) -> timeMs in start..end }
            val target = if (inVoiceover) duckGain else 1f
            currentGain += (target - currentGain) * 0.004f
            for (c in 0 until ch) {
                val sample = inputLe.short
                val out = (sample * currentGain).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(out.toShort())
            }
        }
        processedFrames += frameCount
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }
}

/**
 * Inserts real zero-filled PCM 16-bit silence before an audio track begins so mid-timeline
 * offsets play at their exact timestamp in the exported MP4.
 */
@UnstableApi
class LeadingSilenceAudioProcessor(
    private val offsetMs: Long
) : BaseAudioProcessor() {

    private var remainingSilenceBytes: Long = 0L
    private var bytesPerFrame: Int = 4

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (offsetMs <= 0L || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val ch = max(1, inputAudioFormat.channelCount)
        val sr = max(1, inputAudioFormat.sampleRate).toLong()
        bytesPerFrame = ch * 2
        val silenceFrames = (offsetMs * sr) / 1000L
        remainingSilenceBytes = silenceFrames * bytesPerFrame
        return inputAudioFormat
    }

    override fun onFlush() {
        if (offsetMs > 0L && inputAudioFormat != AudioProcessor.AudioFormat.NOT_SET) {
            val ch = max(1, inputAudioFormat.channelCount)
            val sr = max(1, inputAudioFormat.sampleRate).toLong()
            bytesPerFrame = ch * 2
            remainingSilenceBytes = ((offsetMs * sr) / 1000L) * bytesPerFrame
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val inputRemaining = inputBuffer.remaining()
        if (inputRemaining == 0 && remainingSilenceBytes <= 0L) return

        // Emit up to one chunk of leading silence before draining real audio bytes
        if (remainingSilenceBytes > 0L) {
            val maxChunk = (bytesPerFrame * 4096).toLong()
            val silenceChunk = remainingSilenceBytes.coerceAtMost(maxChunk).toInt()
            val out = replaceOutputBuffer(silenceChunk)
            out.clear()
            for (i in 0 until silenceChunk) {
                out.put(0)
            }
            out.flip()
            remainingSilenceBytes -= silenceChunk
            return
        }

        val out = replaceOutputBuffer(inputRemaining)
        out.put(inputBuffer)
        out.flip()
    }
}

