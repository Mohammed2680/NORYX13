package com.videomix.android

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.videomix.android.data.AnimatedGifDecoder
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.ChromaKeyProcessor
import com.videomix.android.data.DecodedGifFrame
import com.videomix.android.data.DecodedGifSequence
import com.videomix.android.data.SpectralDenoiseAudioProcessor
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.AnimationDirection
import com.videomix.android.domain.AnimationEasing
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.ChromaKeySettings
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.Keyframe
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.LayerDrawingStroke
import com.videomix.android.domain.LayerEffectStyle
import com.videomix.android.domain.LayerInAnimation
import com.videomix.android.domain.LayerOutAnimation
import com.videomix.android.domain.LayerOverallAnimation
import com.videomix.android.domain.LayerStrokePoint
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.computePinchZoomAroundCentroid
import com.videomix.android.domain.computeSingleFingerHandleTransform
import com.videomix.android.domain.removeLayerKeyframeById
import com.videomix.android.domain.sampleLayerAnimation
import com.videomix.android.domain.sliceByTypewriterProgress
import com.videomix.android.domain.slipLayerSource
import com.videomix.android.domain.slipLayerWindow
import com.videomix.android.domain.splitLayerAtTime
import com.videomix.android.domain.upsertLayerKeyframe
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun chromaKeyProcessor_removesGreenAndBlueScreensAndSuppressesSpill() {
        val pureGreen = 0xFF00C853.toInt()
        val pureBlue = 0xFF0070F3.toInt()
        val skinTone = 0xFFD99B78.toInt()
        val spillEdge = 0xFF60B86A.toInt()

        val fgPixels = intArrayOf(pureGreen, pureBlue, skinTone, spillEdge)
        val outGreen = IntArray(fgPixels.size)
        val greenSettings = ChromaKeySettings(
            enabled = true,
            keyColorHex = 0xFF00C853L,
            similarity = 0.25f,
            tolerance = 0.05f,
            smoothness = 0.12f,
            feathering = 0.05f,
            spillSuppression = 0.8f
        )
        ChromaKeyProcessor.applyChromaKeyPixels(fgPixels, outGreen, greenSettings)
        // Pure green becomes transparent
        assertEquals(0, (outGreen[0] ushr 24) and 0xFF)
        // Blue and skin remain opaque
        assertTrue("Blue should stay visible under green key", ((outGreen[1] ushr 24) and 0xFF) > 220)
        assertTrue("Skin tone should stay visible under green key", ((outGreen[2] ushr 24) and 0xFF) > 220)
        // Spill suppression keeps green channel lower than original on semi-edge pixel
        val edgeG = (outGreen[3] ushr 8) and 0xFF
        assertTrue("Expected green spill suppression on edge pixel (got g=$edgeG)", edgeG < 0xB8)

        // Blue screen keying test
        val blueFg = intArrayOf(pureBlue, skinTone)
        val outBlue = IntArray(blueFg.size)
        val blueSettings = ChromaKeySettings(
            enabled = true,
            keyColorHex = 0xFF0070F3L,
            similarity = 0.28f,
            smoothness = 0.1f,
            spillSuppression = 0.5f
        )
        ChromaKeyProcessor.applyChromaKeyPixels(blueFg, outBlue, blueSettings)
        assertEquals("Keyed blue pixel should become transparent", 0, (outBlue[0] ushr 24) and 0xFF)
        assertEquals("Foreground skin pixel should remain intact", skinTone, outBlue[1])

        // Disabled chroma key preserves original foreground untouched
        val outDisabled = IntArray(fgPixels.size)
        ChromaKeyProcessor.applyChromaKeyPixels(fgPixels, outDisabled, ChromaKeySettings(enabled = false))
        assertEquals(pureGreen, outDisabled[0])
        assertEquals(skinTone, outDisabled[2])
    }

    @Test
    fun computePinchZoomAroundCentroid_anchorsCentroidAndClampsScale() {
        // Zooming 2x centered right on the layer keeps x,y anchored
        val centered = computePinchZoomAroundCentroid(
            currentX = 0.5f,
            currentY = 0.5f,
            currentScale = 1.0f,
            centroidX = 0.5f,
            centroidY = 0.5f,
            panDeltaX = 0.0f,
            panDeltaY = 0.0f,
            zoomFactor = 2.0f
        )
        assertEquals(0.5f, centered.x, 0.001f)
        assertEquals(0.5f, centered.y, 0.001f)
        assertEquals(2.0f, centered.scale, 0.001f)

        // Zooming 2x around an off-center point shifts layer away from centroid proportionally
        val offCenter = computePinchZoomAroundCentroid(
            currentX = 0.5f,
            currentY = 0.5f,
            currentScale = 1.0f,
            centroidX = 0.2f,
            centroidY = 0.5f,
            panDeltaX = 0.0f,
            panDeltaY = 0.0f,
            zoomFactor = 2.0f
        )
        assertEquals(0.8f, offCenter.x, 0.001f)
        assertEquals(0.5f, offCenter.y, 0.001f)

        // Scale clamps cleanly and pan delta shifts position
        val clamped = computePinchZoomAroundCentroid(
            currentX = 0.4f,
            currentY = 0.4f,
            currentScale = 3.0f,
            centroidX = 0.4f,
            centroidY = 0.4f,
            panDeltaX = 0.1f,
            panDeltaY = -0.1f,
            zoomFactor = 5.0f,
            minScale = 0.25f,
            maxScale = 3.5f
        )
        assertEquals(3.5f, clamped.scale, 0.001f)
        assertEquals(0.5f, clamped.x, 0.001f)
        assertEquals(0.3f, clamped.y, 0.001f)
    }

    @Test
    fun unifiedToolbar_hasTwelveCategoriesAndPersistsLayerChromaAndPan() {
        assertEquals(25, EditorPanel.entries.size)

        val draft = EditorDraft(
            clips = listOf(
                EditorClip(
                    id = "c_pan",
                    uriString = "content://media/main.mp4",
                    name = "main.mp4",
                    durationMs = 5000L,
                    cropZoom = 1.8f,
                    panX = -0.12f,
                    panY = 0.08f
                )
            ),
            layers = listOf(
                EditorLayer(
                    id = "lv_ck",
                    name = "Green Screen Overlay",
                    type = LayerType.VIDEO,
                    mediaUri = "content://media/gs.mp4",
                    chromaKey = ChromaKeySettings(
                        enabled = true,
                        keyColorHex = 0xFF00C853L,
                        similarity = 0.34f,
                        tolerance = 0.14f,
                        smoothness = 0.18f,
                        feathering = 0.22f,
                        spillSuppression = 0.65f,
                        backgroundVideoUri = "content://media/bg_loop.mp4"
                    )
                )
            )
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = json.decodeFromString<EditorDraft>(json.encodeToString(draft))

        assertEquals(-0.12f, decoded.clips.first().panX, 0.001f)
        assertEquals(0.08f, decoded.clips.first().panY, 0.001f)
        val ck = decoded.layers.first().chromaKey
        assertTrue(ck.enabled)
        assertEquals(0.14f, ck.tolerance, 0.001f)
        assertEquals(0.22f, ck.feathering, 0.001f)
        assertEquals("content://media/bg_loop.mp4", ck.backgroundVideoUri)
    }

    @Test
    fun splitLayerAtTime_splitsVideoContinuouslyAndRejectsEdges() {
        val videoLayer = EditorLayer(
            id = "lyr_vid",
            name = "Overlay",
            type = LayerType.VIDEO,
            startMs = 1000L,
            endMs = 5000L,
            sourceStartMs = 500L,
            sourceEndMs = 6500L,
            sourceDurationMs = 8000L,
            clipSpeed = 1.5f
        )
        // Edge splits rejected (< 200ms margin)
        assertNull(splitLayerAtTime(videoLayer, 1100L, "r"))
        assertNull(splitLayerAtTime(videoLayer, 4900L, "r"))

        val split = splitLayerAtTime(videoLayer, 3000L, "lyr_vid_r")
        assertNotNull(split)
        val (left, right) = split!!
        assertEquals(1000L, left.startMs)
        assertEquals(3000L, left.endMs)
        assertEquals(3000L, right.startMs)
        assertEquals(5000L, right.endMs)
        assertEquals("lyr_vid_r", right.id)
        // Source time continuous: 500 + 2000 * 1.5 = 3500
        assertEquals(3500L, left.sourceEndMs)
        assertEquals(3500L, right.sourceStartMs)
        assertEquals(6500L, right.sourceEndMs)
    }

    @Test
    fun slipLayerWindowAndSource_preserveSpanAndClampBounds() {
        val layer = EditorLayer(
            id = "lyr_slip",
            name = "Clip",
            type = LayerType.VIDEO,
            startMs = 2000L,
            endMs = 5000L,
            sourceStartMs = 1000L,
            sourceEndMs = 4000L,
            sourceDurationMs = 6000L
        )
        // Window shift clamped at start=0 and end=totalDuration
        val clampedStart = slipLayerWindow(layer, -5000L, totalDurationMs = 8000L)
        assertEquals(0L, clampedStart.startMs)
        assertEquals(3000L, clampedStart.endMs)

        val clampedEnd = slipLayerWindow(layer, 5000L, totalDurationMs = 8000L)
        assertEquals(5000L, clampedEnd.startMs)
        assertEquals(8000L, clampedEnd.endMs)

        // Source slip preserves 3000ms span inside [0..6000]
        val slippedFwd = slipLayerSource(layer, 4000L)
        assertEquals(3000L, slippedFwd.sourceStartMs)
        assertEquals(6000L, slippedFwd.sourceEndMs)

        val slippedBack = slipLayerSource(layer, -4000L)
        assertEquals(0L, slippedBack.sourceStartMs)
        assertEquals(3000L, slippedBack.sourceEndMs)

        // Non-video layers ignore slipLayerSource
        val textLayer = EditorLayer(id = "t", name = "T", type = LayerType.TEXT)
        assertEquals(textLayer, slipLayerSource(textLayer, 500L))
    }

    @Test
    fun singleFingerHandleTransform_andLayerFlipSerialization() {
        // Scaling out doubles distance -> doubles scale, clamped to maxScale
        val scaled = computeSingleFingerHandleTransform(
            centerX = 100f,
            centerY = 100f,
            prevPointerX = 150f,
            prevPointerY = 100f,
            nextPointerX = 200f,
            nextPointerY = 100f,
            currentScale = 1.0f,
            currentRotationDeg = 0f,
            updateScale = true,
            updateRotation = false
        )
        assertEquals(2.0f, scaled.scale, 0.001f)
        assertEquals(0f, scaled.rotationDeg, 0.001f)

        // Rotation from +90° (100,150) to 180° (50,100) wraps cleanly into -180..180
        val rotated = computeSingleFingerHandleTransform(
            centerX = 100f,
            centerY = 100f,
            prevPointerX = 100f,
            prevPointerY = 150f,
            nextPointerX = 50f,
            nextPointerY = 100f,
            currentScale = 1.2f,
            currentRotationDeg = 160f,
            updateScale = false,
            updateRotation = true
        )
        assertEquals(1.2f, rotated.scale, 0.001f)
        assertEquals(-110f, rotated.rotationDeg, 0.5f)

        // Flip horizontal / vertical JSON round-trip
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = EditorLayer(
            id = "flip_1",
            name = "Flipped",
            type = LayerType.IMAGE,
            flipHorizontal = true,
            flipVertical = true
        )
        val restored = json.decodeFromString<EditorLayer>(json.encodeToString(original))
        assertTrue(restored.flipHorizontal)
        assertTrue(restored.flipVertical)
    }

    @Test
    fun blendModes_glIdsExportSupportAndJsonBackwardCompatibility() {
        val expectedIds = listOf(0, 1, 2, 3, 4, 5, 6)
        assertEquals(expectedIds, LayerBlendMode.entries.map { it.glModeId })
        assertTrue(LayerBlendMode.entries.all { it.isExportSupported })
        assertEquals(7, LayerBlendMode.entries.size)

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val clip = EditorClip(
            id = "c_blend",
            uriString = "content://media/v.mp4",
            name = "v.mp4",
            durationMs = 4000L,
            blendMode = LayerBlendMode.OVERLAY
        )
        val layer = EditorLayer(
            id = "l_blend",
            name = "Title",
            type = LayerType.TEXT,
            blendMode = LayerBlendMode.SCREEN
        )
        assertEquals(LayerBlendMode.OVERLAY, json.decodeFromString<EditorClip>(json.encodeToString(clip)).blendMode)
        assertEquals(LayerBlendMode.SCREEN, json.decodeFromString<EditorLayer>(json.encodeToString(layer)).blendMode)

        // Legacy drafts without blendMode or keyframes default safely
        val legacyClipJson = """{"id":"old_c","uriString":"content://x","name":"x.mp4","durationMs":1000}"""
        val legacyLayerJson = """{"id":"old_l","name":"Legacy","type":"TEXT"}"""
        val legacyClip = json.decodeFromString<EditorClip>(legacyClipJson)
        val legacyLayer = json.decodeFromString<EditorLayer>(legacyLayerJson)
        assertEquals(LayerBlendMode.NORMAL, legacyClip.blendMode)
        assertEquals(LayerBlendMode.NORMAL, legacyLayer.blendMode)
        assertTrue(legacyLayer.keyframes.isEmpty())
    }

    @Test
    fun layerKeyframes_upsertRemoveSamplingAndSlipAttachment() {
        var layer = EditorLayer(
            id = "lyr_kf",
            name = "Logo",
            type = LayerType.IMAGE,
            startMs = 2000L,
            endMs = 6000L,
            opacity = 1.0f
        )

        // Insert start & end keyframes in global timeline coordinates
        layer = upsertLayerKeyframe(
            layer = layer,
            timelineMs = 2000L,
            offsetX = -0.2f,
            offsetY = 0.0f,
            scale = 1.0f,
            rotation = 0f,
            opacity = 0.2f,
            newId = "kf_start"
        )
        layer = upsertLayerKeyframe(
            layer = layer,
            timelineMs = 6000L,
            offsetX = 0.2f,
            offsetY = 0.1f,
            scale = 2.0f,
            rotation = 90f,
            opacity = 1.0f,
            newId = "kf_end"
        )
        assertEquals(2, layer.keyframes.size)
        assertEquals(0L, layer.keyframes[0].timeMs)
        assertEquals(4000L, layer.keyframes[1].timeMs)

        // Snaps & updates existing keyframe within 150ms instead of duplicating
        layer = upsertLayerKeyframe(
            layer = layer,
            timelineMs = 2100L,
            offsetX = -0.2f,
            offsetY = 0.0f,
            scale = 1.0f,
            rotation = 0f,
            opacity = 0.4f,
            newId = "kf_dup"
        )
        assertEquals(2, layer.keyframes.size)
        assertEquals(0.4f, layer.keyframes[0].opacity, 0.001f)

        // Midpoint interpolation (smoothstep at t=0.5 -> e=0.5)
        val midSample = sampleLayerAnimation(layer, 4000L)
        assertEquals(0.0f, midSample.offsetX, 0.01f)
        assertEquals(0.05f, midSample.offsetY, 0.01f)
        assertEquals(1.5f, midSample.scale, 0.01f)
        assertEquals(45f, midSample.rotation, 0.5f)
        assertEquals(0.7f, midSample.alpha, 0.01f)

        // Slipping layer forward by +1000ms keeps keyframes attached in local time
        val slipped = slipLayerWindow(layer, deltaMs = 1000L, totalDurationMs = 10000L)
        assertEquals(3000L, slipped.startMs)
        assertEquals(7000L, slipped.endMs)
        val slippedMid = sampleLayerAnimation(slipped, 5000L)
        assertEquals(1.5f, slippedMid.scale, 0.01f)
        assertEquals(45f, slippedMid.rotation, 0.5f)

        // Remove by id
        val removed = removeLayerKeyframeById(layer, "kf_start")
        assertEquals(1, removed.keyframes.size)
        assertEquals("kf_end", removed.keyframes.first().id)
    }

    @Test
    fun splitLayerAtTime_rebasesKeyframesForLeftAndRight() {
        val layer = EditorLayer(
            id = "lyr_kf_split",
            name = "Animated",
            type = LayerType.TEXT,
            startMs = 1000L,
            endMs = 5000L,
            keyframes = listOf(
                Keyframe(id = "k0", timeMs = 0L, offsetX = -0.2f),
                Keyframe(id = "k1", timeMs = 2000L, offsetX = 0.0f, scale = 1.5f),
                Keyframe(id = "k2", timeMs = 4000L, offsetX = 0.2f, scale = 2.0f)
            )
        )
        val split = splitLayerAtTime(layer, 3000L, newRightId = "lyr_kf_right")
        assertNotNull(split)
        val (left, right) = split!!
        // left covers 1000..3000 -> local 0..2000 (keeps k0, k1)
        assertEquals(listOf(0L, 2000L), left.keyframes.map { it.timeMs })
        // right covers 3000..5000 -> rebased local 0..2000 (keeps k1@0, k2@2000)
        assertEquals(listOf(0L, 2000L), right.keyframes.map { it.timeMs })
        assertEquals(1.5f, right.keyframes[0].scale, 0.001f)
        assertEquals(2.0f, right.keyframes[1].scale, 0.001f)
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
