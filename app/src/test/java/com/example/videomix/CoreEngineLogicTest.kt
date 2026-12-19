package com.example.videomix

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.videomix.data.AnimatedGifDecoder
import com.example.videomix.data.AnimatedStickerStore
import com.example.videomix.data.DecodedGifFrame
import com.example.videomix.data.DecodedGifSequence
import com.example.videomix.data.SpectralDenoiseAudioProcessor
import com.example.videomix.domain.AnimatedStickerType
import com.example.videomix.domain.AnimationDirection
import com.example.videomix.domain.AnimationEasing
import com.example.videomix.domain.BrushStyle
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.ChromaKeySettings
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorLayer
import com.example.videomix.domain.LayerDrawingStroke
import com.example.videomix.domain.LayerEffectStyle
import com.example.videomix.domain.LayerInAnimation
import com.example.videomix.domain.LayerOutAnimation
import com.example.videomix.domain.LayerOverallAnimation
import com.example.videomix.domain.LayerStrokePoint
import com.example.videomix.domain.LayerType
import com.example.videomix.domain.NoiseReductionMode
import com.example.videomix.domain.sampleLayerAnimation
import com.example.videomix.domain.sliceByTypewriterProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class CoreEngineLogicTest {

    @Test
    fun targetCanvasSize_allSevenRequiredRatios_evenDimensions() {
        val cases = listOf(
            CanvasRatio.LANDSCAPE to (16.0 / 9.0),
            CanvasRatio.PORTRAIT to (9.0 / 16.0),
            CanvasRatio.SQUARE to 1.0,
            CanvasRatio.CLASSIC to (4.0 / 3.0),
            CanvasRatio.PORTRAIT_THREE_FOUR to (3.0 / 4.0),
            CanvasRatio.PORTRAIT_FOUR_FIVE to (4.0 / 5.0),
            CanvasRatio.CINEMA_WIDE to 2.25
        )
        for ((ratio, expectedAspect) in cases) {
            val draft = EditorDraft(outputHeight = 1080, canvasRatio = ratio)
            val (w, h) = draft.targetCanvasSize(1920, 1080)
            assertEquals("Height should be even 1080 for $ratio", 1080, h)
            assertEquals("Width must be even for $ratio", 0, w % 2)
            val actualAspect = w.toDouble() / h.toDouble()
            assertEquals("Aspect mismatch for $ratio", expectedAspect, actualAspect, 0.01)
        }
    }

    @Test
    fun videoLayer_sourceTimeMapping_honorsTrimSpeedAndClamp() {
        val layer = EditorLayer(
            name = "Overlay",
            type = LayerType.VIDEO,
            startMs = 2000L,
            endMs = 6000L,
            mediaUri = "content://media/video/1",
            sourceStartMs = 1500L,
            sourceEndMs = 5500L,
            sourceDurationMs = 10000L,
            clipSpeed = 2.0f
        )
        assertEquals(1500L, layer.videoSourceTimeMs(1000L)) // before start clamps to sourceStartMs
        assertEquals(1500L, layer.videoSourceTimeMs(2000L)) // exact start
        assertEquals(3500L, layer.videoSourceTimeMs(3000L)) // +1000ms * 2x = +2000ms
        assertEquals(5500L, layer.videoSourceTimeMs(6000L)) // clamped to sourceEndMs
    }

    @Test
    fun sampleLayerAnimation_honorsInOutEnvelopeAndOverallDirection() {
        val layer = EditorLayer(
            name = "Title",
            type = LayerType.TEXT,
            startMs = 0L,
            endMs = 4000L,
            opacity = 1.0f,
            inAnimation = LayerInAnimation.FADE_IN,
            inDurationSec = 1.0f,
            overallAnimation = LayerOverallAnimation.ROTATE,
            animationDirection = AnimationDirection.NORMAL,
            overallSpeed = 1.0f,
            outAnimation = LayerOutAnimation.FADE_OUT,
            outDurationSec = 1.0f,
            easing = AnimationEasing.LINEAR,
            style = LayerEffectStyle(sizeEnvelopeStart = 0.5f, sizeEnvelopeMid = 1.5f, sizeEnvelopeEnd = 0.8f)
        )
        val atStart = sampleLayerAnimation(layer, 0L)
        assertEquals(0f, atStart.alpha, 0.02f)
        assertEquals(0.5f, atStart.scale, 0.02f)

        val atMidNormal = sampleLayerAnimation(layer, 2000L)
        assertEquals(1.0f, atMidNormal.alpha, 0.02f)
        assertEquals(1.5f, atMidNormal.scale, 0.02f)

        val reversedLayer = layer.copy(animationDirection = AnimationDirection.REVERSE)
        val atMidReverse = sampleLayerAnimation(reversedLayer, 2000L)
        assertTrue("Reverse direction should invert rotation sign", atMidNormal.rotation * atMidReverse.rotation <= 0f)

        val alternateLayer = layer.copy(animationDirection = AnimationDirection.ALTERNATE)
        val altQ1 = sampleLayerAnimation(alternateLayer, 1500L)
        val altQ2 = sampleLayerAnimation(alternateLayer, 2500L)
        assertTrue("Alternate sample must stay finite", altQ1.rotation.isFinite() && altQ2.rotation.isFinite())

        val atEnd = sampleLayerAnimation(layer, 4000L)
        assertEquals(0f, atEnd.alpha, 0.02f)
        assertEquals(0.8f, atEnd.scale, 0.02f)
    }

    @Test
    fun sliceByTypewriterProgress_handlesArabicAndEmojiSafely() {
        val text = "مرحبا\uD83C\uDFAC!"
        assertEquals("", sliceByTypewriterProgress(text, 0f))
        assertEquals(text, sliceByTypewriterProgress(text, 1f))
        val half = sliceByTypewriterProgress(text, 0.5f)
        assertTrue("Should produce valid prefix without lone surrogates", half.isNotEmpty() && text.startsWith(half))
    }

    @Test
    fun draftSerialization_roundTripsVideoLayerAnimatedStickersChromaAndDenoise() {
        val draft = EditorDraft(
            name = "Test Studio",
            outputHeight = 1080,
            canvasRatio = CanvasRatio.PORTRAIT,
            noiseReduction = true,
            noiseReductionMode = NoiseReductionMode.SPECTRAL_DENOISE,
            clips = listOf(
                EditorClip(
                    id = "c1",
                    uriString = "content://media/v1",
                    name = "clip1.mp4",
                    durationMs = 8000L,
                    chromaKey = ChromaKeySettings(
                        enabled = true,
                        backgroundVideoUri = "content://media/bg.mp4"
                    )
                )
            ),
            layers = listOf(
                EditorLayer(
                    id = "lv1",
                    name = "PIP Video",
                    type = LayerType.VIDEO,
                    startMs = 500L,
                    endMs = 4500L,
                    mediaUri = "content://media/overlay.mp4",
                    sourceStartMs = 1000L,
                    sourceEndMs = 5000L,
                    sourceDurationMs = 9000L,
                    clipSpeed = 1.5f,
                    muteVideoAudio = false
                ),
                EditorLayer(
                    id = "ls1",
                    name = "Sparkle",
                    type = LayerType.STICKER,
                    startMs = 0L,
                    endMs = 3000L,
                    animatedStickerType = AnimatedStickerType.LOTTIE,
                    animatedStickerUri = "asset://lottie/sparkle_burst.json",
                    animatedStickerLoop = true,
                    animatedStickerSpeed = 1.25f,
                    animationDirection = AnimationDirection.ALTERNATE
                ),
                EditorLayer(
                    id = "ld1",
                    name = "Sketch",
                    type = LayerType.DRAWING,
                    strokes = listOf(
                        LayerDrawingStroke(
                            points = listOf(LayerStrokePoint(0.1f, 0.2f), LayerStrokePoint(0.8f, 0.7f)),
                            brushStyle = BrushStyle.NEON
                        )
                    )
                )
            )
        )

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(draft)
        val decoded = json.decodeFromString<EditorDraft>(encoded)

        assertEquals(NoiseReductionMode.SPECTRAL_DENOISE, decoded.noiseReductionMode)
        assertEquals("content://media/bg.mp4", decoded.clips.first().chromaKey.backgroundVideoUri)
        assertEquals(LayerType.VIDEO, decoded.layers[0].type)
        assertEquals(1.5f, decoded.layers[0].clipSpeed, 0.001f)
        assertFalse("muteVideoAudio=false must persist", decoded.layers[0].muteVideoAudio)
        assertEquals(AnimatedStickerType.LOTTIE, decoded.layers[1].animatedStickerType)
        assertEquals(AnimationDirection.ALTERNATE, decoded.layers[1].animationDirection)
        assertEquals(BrushStyle.NEON, decoded.layers[2].strokes.first().brushStyle)
    }

    @Test
    fun animatedGifDecoder_headerAndFrameTiming() {
        assertTrue(AnimatedGifDecoder.isGifHeader("GIF89a...".toByteArray(Charsets.US_ASCII)))
        assertTrue(AnimatedGifDecoder.isGifHeader("GIF87a...".toByteArray(Charsets.US_ASCII)))
        assertFalse(AnimatedGifDecoder.isGifHeader("PNG89a...".toByteArray(Charsets.US_ASCII)))
        assertFalse(AnimatedGifDecoder.isGifHeader(byteArrayOf(1, 2, 3)))

        val seq = DecodedGifSequence(
            width = 2,
            height = 2,
            frames = listOf(
                DecodedGifFrame(IntArray(4), 100L),
                DecodedGifFrame(IntArray(4), 200L),
                DecodedGifFrame(IntArray(4), 100L)
            ),
            totalDurationMs = 400L
        )
        assertEquals(0, seq.frameIndexAt(0L, loop = true, speed = 1f))
        assertEquals(1, seq.frameIndexAt(150L, loop = true, speed = 1f))
        assertEquals(2, seq.frameIndexAt(350L, loop = true, speed = 1f))
        assertEquals(0, seq.frameIndexAt(420L, loop = true, speed = 1f)) // looped
        assertEquals(2, seq.frameIndexAt(420L, loop = false, speed = 1f)) // clamped
        assertEquals(1, seq.frameIndexAt(100L, loop = true, speed = 2f)) // 2x speed -> 200ms
    }

    @Test
    fun spectralDenoise_fftRoundTripAndPeakBinAccuracy() {
        val n = SpectralDenoiseAudioProcessor.FFT_SIZE
        val targetBin = 16
        val original = FloatArray(n) { i -> sin(2.0 * PI * targetBin * i / n).toFloat() }
        val re = original.copyOf()
        val im = FloatArray(n)

        SpectralDenoiseAudioProcessor.fftInPlace(re, im, inverse = false)

        // Verify energy peaks cleanly at targetBin
        var peakBin = 0
        var peakMag = 0.0
        for (k in 0..n / 2) {
            val mag = hypot(re[k].toDouble(), im[k].toDouble())
            if (mag > peakMag) {
                peakMag = mag
                peakBin = k
            }
        }
        assertEquals("FFT magnitude peak should land on bin $targetBin", targetBin, peakBin)

        // Inverse transform must reconstruct original signal
        SpectralDenoiseAudioProcessor.fftInPlace(re, im, inverse = true)
        var maxErr = 0f
        for (i in 0 until n) {
            maxErr = maxOf(maxErr, abs(re[i] - original[i]))
        }
        assertTrue("IFFT round-trip max error too large: $maxErr", maxErr < 1e-4f)
    }

    @Test
    fun dotLottieExtractor_prefersManifestAndRejectsTraversal() {
        val validZip = buildZipBytes(
            mapOf(
                "manifest.json" to """{"animations":[{"id":"hero"}]}""",
                "animations/other.json" to """{"nm":"other"}""",
                "animations/hero.json" to """{"nm":"hero","v":"5.7.4"}""",
                "../evil.json" to """{"nm":"traversal"}"""
            )
        )
        assertTrue(AnimatedStickerStore.isZipHeader(validZip))
        assertEquals("""{"nm":"hero","v":"5.7.4"}""", AnimatedStickerStore.extractJsonFromDotLottie(validZip))

        val v2Zip = buildZipBytes(
            mapOf(
                "a/bounce.json" to """{"nm":"bounce_v2"}"""
            )
        )
        assertEquals("""{"nm":"bounce_v2"}""", AnimatedStickerStore.extractJsonFromDotLottie(v2Zip))

        val traversalOnlyZip = buildZipBytes(
            mapOf("../evil.json" to """{"nm":"traversal"}""")
        )
        assertEquals(null, AnimatedStickerStore.extractJsonFromDotLottie(traversalOnlyZip))
        assertFalse(AnimatedStickerStore.isZipHeader("not a zip".toByteArray()))
        assertEquals(null, AnimatedStickerStore.extractJsonFromDotLottie("not a zip".toByteArray()))
    }

    @Test
    fun spectralDenoiseProcessor_attenuatesSteadyNoiseFloor() {
        val processor = SpectralDenoiseAudioProcessor(enabled = true, strength = 0.85f)
        val fmt = AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_16BIT)
        val outFmt = processor.configure(fmt)
        assertEquals(C.ENCODING_PCM_16BIT, outFmt.encoding)
        processor.flush()

        val sampleCount = 16_384
        val rng = Random(42)
        val inputSamples = ShortArray(sampleCount) {
            ((rng.nextDouble() * 2.0 - 1.0) * 1800.0).toInt().toShort()
        }
        val inputBuf = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        inputSamples.forEach { inputBuf.putShort(it) }
        inputBuf.flip()

        processor.queueInput(inputBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        val outSamples = ShortArray(outBuf.remaining() / 2)
        for (i in outSamples.indices) {
            outSamples[i] = outBuf.short
        }
        assertTrue("Processor should emit samples", outSamples.size > sampleCount / 2)

        // Compare RMS on the tail half (after noise floor estimator converges)
        val tailStart = outSamples.size / 2
        val inRms = rms(inputSamples, tailStart, outSamples.size)
        val outRms = rms(outSamples, tailStart, outSamples.size)
        assertTrue("Expected spectral denoiser to reduce noise RMS (in=$inRms, out=$outRms)", outRms < inRms)
    }

    private fun rms(samples: ShortArray, from: Int, to: Int): Double {
        var sumSq = 0.0
        val count = (to - from).coerceAtLeast(1)
        for (i in from until to) {
            val v = samples[i].toDouble()
            sumSq += v * v
        }
        return sqrt(sumSq / count)
    }

    private fun buildZipBytes(entries: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
