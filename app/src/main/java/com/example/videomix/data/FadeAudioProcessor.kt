package com.example.videomix.data

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * PCM 16-bit audio processor that applies smooth linear fade-in and fade-out ramps.
 */
@UnstableApi
class FadeAudioProcessor(
    private val totalDurationMs: Long,
    private val fadeInSec: Float,
    private val fadeOutSec: Float,
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        if (fadeInSec <= 0f && fadeOutSec <= 0f) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedFrames = 0L
    }

    override fun onReset() {
        processedFrames = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val inputLe = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)

        val channelCount = max(1, inputAudioFormat.channelCount)
        val sampleRate = max(1, inputAudioFormat.sampleRate)
        val bytesPerFrame = channelCount * 2
        val frameCount = remaining / bytesPerFrame

        val fadeInFrames = (fadeInSec.coerceAtLeast(0f) * sampleRate).toLong()
        val fadeOutFrames = (fadeOutSec.coerceAtLeast(0f) * sampleRate).toLong()
        val totalFrames = if (totalDurationMs > 0L) {
            (totalDurationMs * sampleRate) / 1000L
        } else {
            -1L
        }

        for (i in 0 until frameCount) {
            val frameIndex = processedFrames + i
            var gain = 1f

            if (fadeInFrames > 0L && frameIndex < fadeInFrames) {
                gain = min(gain, frameIndex.toFloat() / fadeInFrames.toFloat())
            }
            if (fadeOutFrames > 0L && totalFrames > 0L) {
                val fadeOutStart = (totalFrames - fadeOutFrames).coerceAtLeast(0L)
                if (frameIndex >= fadeOutStart) {
                    val remainingFrames = (totalFrames - frameIndex).coerceAtLeast(0L)
                    gain = min(gain, remainingFrames.toFloat() / fadeOutFrames.toFloat())
                }
            }
            gain = gain.coerceIn(0f, 1f)

            for (ch in 0 until channelCount) {
                val sample = inputLe.short
                val scaled = (sample * gain).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outputBuffer.putShort(scaled.toShort())
            }
        }

        processedFrames += frameCount
        inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }
}
