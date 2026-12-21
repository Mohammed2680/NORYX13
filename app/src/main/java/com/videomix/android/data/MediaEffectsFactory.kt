package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix as AndroidMatrix
import android.opengl.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.TextureOverlay
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CaptionAnimation
import com.videomix.android.domain.CaptionItem
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.ImageDisplayMode
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.MotionPreset
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.OverlayAnimation
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.sampleKeyframes
import com.google.common.collect.ImmutableList
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Builds high-compatibility Media3 video/audio effects from an EditorDraft and per-clip transforms,
 * including GPU keyframe animations, 3-band EQ, noise gate, audio ducking, and animated captions.
 */
@OptIn(UnstableApi::class)
object MediaEffectsFactory {

    fun buildVideoEffects(
        context: Context,
        draft: EditorDraft,
        clip: EditorClip?,
        sourceWidth: Int,
        sourceHeight: Int,
        forceHeight: Int? = null,
        clipOffsetMs: Long = 0L
    ): List<Effect> {
        val effects = mutableListOf<Effect>()
        val targetDraft = if (forceHeight != null) draft.copy(outputHeight = forceHeight) else draft
        val (targetW, targetH) = targetDraft.targetCanvasSize(sourceWidth, sourceHeight)

        // Frame rate normalization using Media3 FrameDropEffect
        if (targetDraft.fps in listOf(24, 30, 60)) {
            effects.add(FrameDropEffect.createDefaultFrameDropEffect(targetDraft.fps.toFloat()))
        }

        // Per-clip rotation, flip, and crop zoom combined with global mirror/zoom/shake effects
        val rotation = clip?.safeRotation ?: 0
        val clipFlipH = clip?.flipHorizontal ?: false
        val clipFlipV = clip?.flipVertical ?: false
        val clipZoom = clip?.safeCropZoom ?: 1.0f

        val mirror = targetDraft.effects.contains(EditorEffect.MIRROR)
        val zoom = targetDraft.effects.contains(EditorEffect.ZOOM)
        val shake = targetDraft.effects.contains(EditorEffect.SHAKE)
        val intensity = targetDraft.effectIntensity.toFloat().coerceIn(0f, 1f)
        val effectZoom = when {
            zoom -> 1.05f + intensity * 0.22f
            shake -> 1.04f + intensity * 0.08f
            else -> 1f
        }
        val totalZoom = (clipZoom * effectZoom).coerceIn(1f, 3.5f)
        val finalFlipH = clipFlipH xor mirror
        val scaleX = if (finalFlipH) -totalZoom else totalZoom
        val scaleY = if (clipFlipV) -totalZoom else totalZoom

        if (rotation != 0 || abs(scaleX - 1f) > 0.01f || abs(scaleY - 1f) > 0.01f) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees((-rotation).toFloat())
                    .setScale(scaleX, scaleY)
                    .build()
            )
        }

        // GPU-accelerated keyframe + MotionPreset (Ken Burns / Pan / Bounce / Shake / Spin) + Frame Padding
        val padScale = (1f - targetDraft.imagePaddingFraction.coerceIn(0f, 0.2f) * 2f).coerceIn(0.6f, 1f)
        val hasPan = clip != null && (abs(clip.panX) > 0.002f || abs(clip.panY) > 0.002f)
        if (clip != null && (clip.keyframes.isNotEmpty() || clip.motionPreset != MotionPreset.NONE || padScale < 0.995f || hasPan)) {
            val kfs = clip.keyframes
            val motion = clip.motionPreset
            val basePanX = clip.panX.coerceIn(-0.8f, 0.8f)
            val basePanY = clip.panY.coerceIn(-0.8f, 0.8f)
            val clipDurMs = clip.outputDurationMs.coerceAtLeast(1L)
            effects.add(
                MatrixTransformation { presentationTimeUs ->
                    val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
                    val progress = (timeMs.toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)
                    val sample = sampleKeyframes(kfs, timeMs)
                    var mScale = 1f
                    var mTx = 0f
                    var mTy = 0f
                    var mRot = 0f
                    when (motion) {
                        MotionPreset.NONE -> Unit
                        MotionPreset.KEN_BURNS_IN -> {
                            mScale = 1.0f + 0.20f * progress
                            mTx = 0.03f * progress
                            mTy = 0.02f * progress
                        }
                        MotionPreset.KEN_BURNS_OUT -> {
                            mScale = 1.22f - 0.22f * progress
                            mTx = -0.02f * (1f - progress)
                        }
                        MotionPreset.PAN_LEFT -> {
                            mScale = 1.20f
                            mTx = 0.14f - 0.28f * progress
                        }
                        MotionPreset.PAN_RIGHT -> {
                            mScale = 1.20f
                            mTx = -0.14f + 0.28f * progress
                        }
                        MotionPreset.BOUNCE_POP -> {
                            val t = (timeMs / 650f).coerceIn(0f, 1f)
                            mScale = if (t < 1f) {
                                0.84f + 0.24f * sin(t * Math.PI.toFloat() * 0.82f)
                            } else 1.0f
                        }
                        MotionPreset.CAMERA_SHAKE -> {
                            mScale = 1.07f
                            val sec = timeMs / 1000f
                            mTx = 0.018f * sin(sec * 17f)
                            mTy = 0.015f * sin(sec * 23f + 1.2f)
                        }
                        MotionPreset.SLOW_SPIN -> {
                            mScale = 1.14f
                            mRot = sin(progress * Math.PI.toFloat() * 2f) * 5.5f
                        }
                    }
                    val finalScale = (sample.scale * mScale * padScale).coerceIn(0.35f, 3.5f)
                    AndroidMatrix().apply {
                        postScale(finalScale, finalScale)
                        postRotate(sample.rotation + mRot)
                        postTranslate((basePanX + sample.offsetX + mTx) * 2f, -(basePanY + sample.offsetY + mTy) * 2f)
                    }
                }
            )
        }

        // Canvas aspect ratio framing honoring BlurMode and ImageDisplayMode (AUTO fit vs FILL crop)
        val layoutMode = if (
            targetDraft.blurMode == BlurMode.BLURRED_CANVAS ||
            targetDraft.imageDisplayMode != ImageDisplayMode.FILL
        ) {
            Presentation.LAYOUT_SCALE_TO_FIT
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        }
        effects.add(
            Presentation.createForWidthAndHeight(
                targetW,
                targetH,
                layoutMode
            )
        )

        // Color matrix combining brightness, contrast, saturation, temperature, tint, highlights, shadows
        val hasColor = hasColorAdjustment(targetDraft.color)
        val hasMatrixEffect = targetDraft.effects.any {
            it == EditorEffect.VHS || it == EditorEffect.RGB_SPLIT || it == EditorEffect.GLITCH
        }
        if (hasColor || hasMatrixEffect) {
            effects.add(
                createColorRgbMatrix(
                    color = targetDraft.color,
                    activeEffects = targetDraft.effects,
                    intensity = intensity
                )
            )
        }

        // GPU Chroma Key (green/blue screen) + Opacity keyframe animation + Main Clip Blend Mode shader
        if (clip != null) {
            val chromaOpacityEffect = ChromaKeyAndOpacityEffect(
                chromaKey = clip.chromaKey,
                keyframes = clip.keyframes,
                backgroundColorHex = targetDraft.backgroundColorHex,
                blendMode = clip.blendMode
            )
            if (!chromaOpacityEffect.isNoOp(targetW, targetH)) {
                effects.add(chromaOpacityEffect)
            }
        }

        val overlays = mutableListOf<TextureOverlay>()

        val hasTimedPip = !targetDraft.overlayImageUri.isNullOrBlank() &&
            (targetDraft.overlayImageStartMs > 0L || targetDraft.overlayImageEndMs > 0L)

        val hasAnimatedTitle = targetDraft.overlayText.isNotBlank() &&
            (targetDraft.overlayAnimation != OverlayAnimation.NONE ||
                targetDraft.overlayExitAnimation != com.videomix.android.domain.OverlayExitAnimation.NONE)

        // Static composite overlay: (non-animated) text, sticker, (un-timed) PIP image, vignette, fade, grain, glow, VHS, blur
        val overlayBitmap = OverlayRenderer.createCompositeOverlay(
            context = context,
            draft = targetDraft,
            width = targetW,
            height = targetH,
            includePip = !hasTimedPip,
            includeTitle = !hasAnimatedTitle
        )
        if (overlayBitmap != null) {
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap))
        }

        // Animated title entrance overlay rendered frame-by-frame
        if (hasAnimatedTitle) {
            overlays.add(
                TimedTitleOverlay(
                    context = context,
                    draft = targetDraft,
                    clipOffsetMs = clipOffsetMs,
                    width = targetW,
                    height = targetH
                )
            )
        }

        // Timed PIP image overlay strictly visible inside [overlayImageStartMs, overlayImageEndMs]
        if (hasTimedPip) {
            overlays.add(
                TimedPipOverlay(
                    context = context,
                    draft = targetDraft,
                    clipOffsetMs = clipOffsetMs,
                    width = targetW,
                    height = targetH
                )
            )
        }

        // Timed animated captions overlay mapped to exact timeline presentation timestamps
        val activeCaptions = targetDraft.captions.filter { it.text.isNotBlank() && it.endMs > it.startMs }
        if (activeCaptions.isNotEmpty()) {
            overlays.add(
                TimedCaptionOverlay(
                    context = context,
                    captions = activeCaptions,
                    clipOffsetMs = clipOffsetMs,
                    draft = targetDraft,
                    width = targetW,
                    height = targetH
                )
            )
        }

        // Independent animated layer stack overlay (Text, Image, Sticker, Line, Drawing, Effect)
        // Preserves exact z-order when any layer uses a non-NORMAL GPU blend mode.
        val activeLayers = targetDraft.layers
            .filter { it.visible && it.endMs > it.startMs }
            .sortedBy { it.zIndex }
        if (activeLayers.isNotEmpty()) {
            val importedFonts = runCatching { PreferencesRepository(context).loadImportedFonts() }
                .getOrDefault(emptyList())
            val hasBlendedLayers = activeLayers.any { it.blendMode != LayerBlendMode.NORMAL }
            if (!hasBlendedLayers) {
                overlays.add(
                    TimedLayersOverlay(
                        context = context,
                        layers = activeLayers,
                        importedFonts = importedFonts,
                        clipOffsetMs = clipOffsetMs,
                        width = targetW,
                        height = targetH
                    )
                )
                if (overlays.isNotEmpty()) {
                    effects.add(OverlayEffect(ImmutableList.copyOf(overlays)))
                }
            } else {
                // Flush base overlays (static/title/pip/captions) first so blended layers sample them
                if (overlays.isNotEmpty()) {
                    effects.add(OverlayEffect(ImmutableList.copyOf(overlays)))
                    overlays.clear()
                }
                val normalRun = mutableListOf<com.videomix.android.domain.EditorLayer>()
                fun flushNormalRun() {
                    if (normalRun.isNotEmpty()) {
                        effects.add(
                            OverlayEffect(
                                ImmutableList.of<TextureOverlay>(
                                    TimedLayersOverlay(
                                        context = context,
                                        layers = normalRun.toList(),
                                        importedFonts = importedFonts,
                                        clipOffsetMs = clipOffsetMs,
                                        width = targetW,
                                        height = targetH
                                    )
                                )
                            )
                        )
                        normalRun.clear()
                    }
                }
                for (layer in activeLayers) {
                    if (layer.blendMode == LayerBlendMode.NORMAL) {
                        normalRun.add(layer)
                    } else {
                        flushNormalRun()
                        effects.add(
                            BlendedLayerGlEffect(
                                layer = layer,
                                importedFonts = importedFonts,
                                clipOffsetMs = clipOffsetMs,
                                canvasWidth = targetW,
                                canvasHeight = targetH
                            )
                        )
                    }
                }
                flushNormalRun()
            }
        } else if (overlays.isNotEmpty()) {
            effects.add(OverlayEffect(ImmutableList.copyOf(overlays)))
        }

        return effects
    }

    fun buildAudioProcessors(
        speed: Double,
        volume: Double,
        voiceEffect: VoiceEffect = VoiceEffect.NONE,
        totalDurationMs: Long = 0L,
        fadeInSec: Double = 0.0,
        fadeOutSec: Double = 0.0,
        eq: AudioEqSettings = AudioEqSettings(),
        noiseReduction: Boolean = false,
        noiseReductionMode: NoiseReductionMode = if (noiseReduction) NoiseReductionMode.BASIC_GATE else NoiseReductionMode.OFF,
        duckWindowsMs: List<Pair<Long, Long>> = emptyList(),
        leadingOffsetMs: Long = 0L,
        pitchSemitones: Float = 0f,
        reverbPreset: com.videomix.android.domain.ReverbPreset = com.videomix.android.domain.ReverbPreset.NORMAL
    ): List<AudioProcessor> {
        val processors = mutableListOf<AudioProcessor>()
        // 1) Speed & Pitch (Sonic)
        val safeSpeed = (speed.toFloat() * voiceEffect.speedFactor).coerceIn(0.25f, 4.0f)
        val semitoneFactor = 2.0.pow((pitchSemitones.coerceIn(-12f, 12f) / 12f).toDouble()).toFloat()
        val safePitch = (voiceEffect.pitchFactor * semitoneFactor).coerceIn(0.5f, 2.0f)
        if (abs(safeSpeed - 1.0f) > 0.01f || abs(safePitch - 1.0f) > 0.01f) {
            val sonic = SonicAudioProcessor().apply {
                setSpeed(safeSpeed)
                setPitch(safePitch)
            }
            processors.add(sonic)
        }

        // 2) Noise Reduction (DSP)
        when (noiseReductionMode) {
            NoiseReductionMode.OFF -> Unit
            NoiseReductionMode.BASIC_GATE -> processors.add(SoftNoiseGateAudioProcessor(enabled = true))
            NoiseReductionMode.SPECTRAL_DENOISE -> processors.add(SpectralDenoiseAudioProcessor(enabled = true))
        }

        // 3) Voice Changer Character DSP (ring mod, tremolo, wobble, dual voice, echo, filters, drive)
        if (voiceEffect != VoiceEffect.NONE) {
            processors.add(VoiceEffectDspAudioProcessor(voiceEffect))
        }

        // 4) Five-Band Equalizer (EQ-5)
        if (!eq.isNeutral) {
            processors.add(ThreeBandEqAudioProcessor(eq))
        }

        // 5) Reverb Effect
        if (reverbPreset != com.videomix.android.domain.ReverbPreset.NORMAL) {
            processors.add(ReverbAudioProcessor(reverbPreset))
        }

        // 6) Fade In / Fade Out
        if (fadeInSec > 0.05 || fadeOutSec > 0.05) {
            processors.add(
                FadeAudioProcessor(
                    totalDurationMs = totalDurationMs,
                    fadeInSec = fadeInSec.toFloat(),
                    fadeOutSec = fadeOutSec.toFloat()
                )
            )
        }

        // 7) Insert real leading silence BEFORE ducking so duck windows match global timeline timestamps
        if (leadingOffsetMs > 0L) {
            processors.add(LeadingSilenceAudioProcessor(offsetMs = leadingOffsetMs))
        }

        if (duckWindowsMs.isNotEmpty()) {
            processors.add(AudioDuckingProcessor(duckWindowsMs = duckWindowsMs))
        }

        // 8) Final Gain / Volume
        val safeVolume = volume.toFloat().coerceIn(0f, 2.0f)
        if (abs(safeVolume - 1.0f) > 0.01f) {
            val mixer = ChannelMixingAudioProcessor()
            mixer.putChannelMixingMatrix(
                ChannelMixingMatrix.create(1, 1).scaleBy(safeVolume)
            )
            mixer.putChannelMixingMatrix(
                ChannelMixingMatrix.create(2, 2).scaleBy(safeVolume)
            )
            processors.add(mixer)
        }
        return processors
    }

    private fun hasColorAdjustment(color: ColorAdjustments): Boolean =
        color.brightness != 0.0 ||
            color.contrast != 1.0 ||
            color.saturation != 1.0 ||
            color.exposure != 0.0 ||
            color.temperature != 0.0 ||
            color.tint != 0.0 ||
            color.highlights != 0.0 ||
            color.shadows != 0.0 ||
            color.sharpness > 0.01

    private fun createColorRgbMatrix(
        color: ColorAdjustments,
        activeEffects: Set<EditorEffect>,
        intensity: Float
    ): RgbMatrix {
        val sat = color.saturation.toFloat().coerceIn(0f, 3f) *
            if (activeEffects.contains(EditorEffect.VHS)) (0.85f - intensity * 0.2f).coerceAtLeast(0.3f) else 1f
        val exposureGain = 2.0.pow(color.exposure.coerceIn(-1.5, 1.5)).toFloat()
        val clarityBoost = 1f + color.sharpness.toFloat().coerceIn(0f, 1f) * 0.22f
        val con = color.contrast.toFloat().coerceIn(0f, 2f) * clarityBoost * exposureGain *
            if (activeEffects.contains(EditorEffect.GLITCH)) (1f + intensity * 0.14f) else 1f
        val bright = color.brightness.toFloat().coerceIn(-1f, 1f) +
            color.highlights.toFloat() * 0.12f +
            color.shadows.toFloat() * 0.08f
        val temp = color.temperature.toFloat().coerceIn(-1f, 1f)
        val tint = color.tint.toFloat().coerceIn(-1f, 1f)
        val rgbBoost = if (activeEffects.contains(EditorEffect.RGB_SPLIT)) intensity * 0.12f else 0f

        val rLum = 0.213f * (1f - sat)
        val gLum = 0.715f * (1f - sat)
        val bLum = 0.072f * (1f - sat)

        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)

        m[0] = (rLum + sat) * con * (1f + temp * 0.14f + rgbBoost)
        m[4] = gLum * con
        m[8] = bLum * con

        m[1] = rLum * con
        m[5] = (gLum + sat) * con * (1f + tint * 0.10f)
        m[9] = bLum * con

        m[2] = rLum * con
        m[6] = gLum * con
        m[10] = (bLum + sat) * con * (1f - temp * 0.14f - rgbBoost * 0.5f)

        val offset = bright * 0.5f + 0.5f * (1f - con)
        m[12] = (offset + temp * 0.05f).coerceIn(-1f, 1f)
        m[13] = (offset + tint * 0.04f).coerceIn(-1f, 1f)
        m[14] = (offset - temp * 0.05f).coerceIn(-1f, 1f)

        return RgbMatrix { _, _ -> m }
    }

    private class TimedCaptionOverlay(
        private val context: Context,
        private val captions: List<CaptionItem>,
        private val clipOffsetMs: Long,
        private val draft: EditorDraft,
        private val width: Int,
        private val height: Int
    ) : BitmapOverlay() {

        private var lastKey: String = "__INIT__"
        private var cachedBitmap: Bitmap? = null

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L)
            val active = captions.firstOrNull { timelineMs in it.startMs..it.endMs }
            val step = if (active == null || active.animation == CaptionAnimation.NONE) {
                10
            } else {
                val elapsed = (timelineMs - active.startMs).coerceAtLeast(0L)
                ((elapsed / 35L).toInt()).coerceIn(0, 10)
            }
            val key = "${active?.id ?: "none"}#$step"
            if (key == lastKey && cachedBitmap != null) {
                return cachedBitmap!!
            }
            lastKey = key
            val bitmap = OverlayRenderer.createCaptionBitmap(
                context = context,
                caption = active,
                font = draft.overlayFont,
                textColorHex = draft.overlayTextColorHex,
                style = draft.overlayTextStyle,
                width = width,
                height = height,
                animProgress = step / 10f
            )
            cachedBitmap = bitmap
            return bitmap
        }
    }

    private class TimedPipOverlay(
        private val context: Context,
        private val draft: EditorDraft,
        private val clipOffsetMs: Long,
        private val width: Int,
        private val height: Int
    ) : BitmapOverlay() {

        private var lastVisible: Boolean? = null
        private var cachedBitmap: Bitmap? = null

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L)
            val start = draft.overlayImageStartMs.coerceAtLeast(0L)
            val end = if (draft.overlayImageEndMs > 0L) draft.overlayImageEndMs else Long.MAX_VALUE
            val visible = timelineMs in start..end
            if (visible == lastVisible && cachedBitmap != null) {
                return cachedBitmap!!
            }
            lastVisible = visible
            val bitmap = OverlayRenderer.createPipOverlayBitmap(
                context = context,
                draft = draft,
                width = width,
                height = height,
                visible = visible
            )
            cachedBitmap = bitmap
            return bitmap
        }
    }

    private class TimedTitleOverlay(
        private val context: Context,
        private val draft: EditorDraft,
        private val clipOffsetMs: Long,
        private val width: Int,
        private val height: Int
    ) : BitmapOverlay() {

        private var lastKey: String = ""
        private var cachedBitmap: Bitmap? = null

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L)
            val animDurMs = (draft.overlayAnimDurationSec.coerceIn(0.15f, 3.0f) * 1000f).toLong().coerceAtLeast(100L)
            val totalDurMs = draft.outputDurationMs.coerceAtLeast(animDurMs)
            val enterProgress = if (draft.overlayAnimation == OverlayAnimation.NONE) 1f
            else (timelineMs.toFloat() / animDurMs.toFloat()).coerceIn(0f, 1f)
            val exitProgress = if (draft.overlayExitAnimation == com.videomix.android.domain.OverlayExitAnimation.NONE) 0f
            else {
                val exitStartMs = (totalDurMs - animDurMs).coerceAtLeast(0L)
                ((timelineMs - exitStartMs).toFloat() / animDurMs.toFloat()).coerceIn(0f, 1f)
            }
            val enterStep = (enterProgress * 20f).toInt().coerceIn(0, 20)
            val exitStep = (exitProgress * 20f).toInt().coerceIn(0, 20)
            val key = "$enterStep:$exitStep"
            if (key == lastKey && cachedBitmap != null) {
                return cachedBitmap!!
            }
            lastKey = key
            val bitmap = OverlayRenderer.createAnimatedTitleBitmap(
                context = context,
                draft = draft,
                width = width,
                height = height,
                animProgress = enterStep / 20f,
                exitProgress = exitStep / 20f
            )
            cachedBitmap = bitmap
            return bitmap
        }
    }

    private class TimedLayersOverlay(
        private val context: Context,
        private val layers: List<com.videomix.android.domain.EditorLayer>,
        private val importedFonts: List<ImportedFontRecord>,
        private val clipOffsetMs: Long,
        private val width: Int,
        private val height: Int
    ) : BitmapOverlay() {

        private var lastBucket: Long = Long.MIN_VALUE
        private var cachedBitmap: Bitmap? = null

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            val timelineMs = clipOffsetMs + (presentationTimeUs / 1000L)
            // Quantize to 40ms (~25 FPS) steps to stay smooth while avoiding redundant CPU redraws
            val bucket = timelineMs / 40L
            if (bucket == lastBucket && cachedBitmap != null) {
                return cachedBitmap!!
            }
            lastBucket = bucket
            val bitmap = LayersOverlayRenderer.renderLayersBitmap(
                context = context,
                layers = layers,
                importedFonts = importedFonts,
                timelineMs = timelineMs,
                width = width,
                height = height
            )
            cachedBitmap = bitmap
            return bitmap
        }
    }
}
