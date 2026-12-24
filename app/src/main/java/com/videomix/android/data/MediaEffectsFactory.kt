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
        val (targetW, targetH) = targetDraft.targetCanvasSize(sourceWidth, sourceHeight, clip?.safeRotation ?: 0)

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
        val zoom = targetDraft.effects.contains(EditorEffect.ZOOM) || targetDraft.effects.contains(EditorEffect.MAGNIFIER)
        val shake = targetDraft.effects.contains(EditorEffect.SHAKE)
        val horrorShake = targetDraft.effects.contains(EditorEffect.HORROR_SHAKE)
        val swing = targetDraft.effects.contains(EditorEffect.SWING)
        val popOut = targetDraft.effects.contains(EditorEffect.POP_OUT)
        val overallAnim = targetDraft.effects.contains(EditorEffect.OVERALL_ANIMATION) || targetDraft.effects.contains(EditorEffect.MOVING_LAYOUT)
        val intensity = targetDraft.effectIntensity.toFloat().coerceIn(0f, 1f)
        val effectZoom = when {
            zoom -> 1.06f + intensity * 0.22f
            horrorShake -> 1.07f + intensity * 0.08f
            shake || swing -> 1.04f + intensity * 0.07f
            else -> 1f
        }
        val baseZoomForStatic = if (clip != null && !clip.panZoomLinked) 1f else clipZoom
        val totalZoom = (baseZoomForStatic * effectZoom).coerceIn(1f, 3.5f)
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

        // GPU-accelerated keyframe + MotionPreset + Pan & Zoom Start->End interpolation + Effect motion + Frame Padding
        val useBlurredCanvasBg = targetDraft.blurMode == BlurMode.BLURRED_CANVAS && targetDraft.imageDisplayMode != ImageDisplayMode.FILL
        val padScale = if (useBlurredCanvasBg) 1f else (1f - targetDraft.imagePaddingFraction.coerceIn(0f, 0.2f) * 2f).coerceIn(0.6f, 1f)
        val hasPan = clip != null && (abs(clip.panX) > 0.002f || abs(clip.panY) > 0.002f)
        val hasAnimatedPanZoom = clip != null && !clip.panZoomLinked
        val hasAnimatedEffect = shake || horrorShake || swing || popOut || overallAnim
        if (clip != null && (clip.keyframes.isNotEmpty() || clip.motionPreset != MotionPreset.NONE || padScale < 0.995f || hasPan || hasAnimatedPanZoom || hasAnimatedEffect)) {
            val kfs = clip.keyframes
            val motion = clip.motionPreset
            val startZ = clip.safeCropZoom
            val endZ = clip.safeEndCropZoom
            val startPx = clip.panX.coerceIn(-0.8f, 0.8f)
            val endPx = clip.endPanX.coerceIn(-0.8f, 0.8f)
            val startPy = clip.panY.coerceIn(-0.8f, 0.8f)
            val endPy = clip.endPanY.coerceIn(-0.8f, 0.8f)
            val clipDurMs = clip.outputDurationMs.coerceAtLeast(1L)
            effects.add(
                MatrixTransformation { presentationTimeUs ->
                    val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
                    val progress = (timeMs.toFloat() / clipDurMs.toFloat()).coerceIn(0f, 1f)
                    val sample = sampleKeyframes(kfs, timeMs)
                    val sec = timeMs / 1000f
                    val pzScale = if (hasAnimatedPanZoom) startZ + (endZ - startZ) * progress else 1f
                    val basePanX = if (hasAnimatedPanZoom) startPx + (endPx - startPx) * progress else startPx
                    val basePanY = if (hasAnimatedPanZoom) startPy + (endPy - startPy) * progress else startPy
                    val ms = OpenSourceMotionLibrary.evaluate(motion, progress, timeMs)
                    var mScaleX = ms.scaleX
                    var mScaleY = ms.scaleY
                    var mTx = ms.tx
                    var mTy = ms.ty
                    var mRot = ms.rotationZ
                    if (shake) {
                        mTx += 0.014f * intensity * sin(sec * 19f)
                        mTy += 0.012f * intensity * sin(sec * 25f + 0.9f)
                    }
                    if (horrorShake) {
                        mTx += 0.024f * intensity * sin(sec * 33f)
                        mTy += 0.020f * intensity * sin(sec * 41f + 1.5f)
                        mRot += 2.2f * intensity * sin(sec * 29f)
                    }
                    if (swing) {
                        mRot += 4.5f * intensity * sin(sec * 3.1f)
                    }
                    if (popOut) {
                        val pMul = 1.0f + 0.08f * intensity * (0.5f + 0.5f * sin(sec * 5.2f))
                        mScaleX *= pMul
                        mScaleY *= pMul
                    }
                    if (overallAnim) {
                        mTx += 0.022f * intensity * sin(sec * 2.1f)
                        mTy += 0.014f * intensity * kotlin.math.cos(sec * 1.7f)
                    }
                    val finalScaleX = (pzScale * sample.scale * mScaleX * padScale).coerceIn(0.35f, 3.5f)
                    val finalScaleY = (pzScale * sample.scale * mScaleY * padScale).coerceIn(0.35f, 3.5f)
                    AndroidMatrix().apply {
                        postScale(finalScaleX, finalScaleY)
                        postRotate(sample.rotation + mRot)
                        postTranslate((basePanX + sample.offsetX + mTx) * 2f, -(basePanY + sample.offsetY + mTy) * 2f)
                    }
                }
            )
        }

        // Canvas aspect ratio framing: Fit over frame-synced blurred same-video background OR Crop to Fill OR Fit
        if (targetDraft.blurMode == BlurMode.BLURRED_CANVAS && targetDraft.imageDisplayMode != ImageDisplayMode.FILL) {
            effects.add(
                BlurredCanvasBackgroundEffect(
                    targetWidth = targetW,
                    targetHeight = targetH,
                    blurStrength = targetDraft.blurStrength.toFloat(),
                    paddingFraction = targetDraft.imagePaddingFraction
                )
            )
        } else {
            val layoutMode = if (targetDraft.imageDisplayMode == ImageDisplayMode.FILL) {
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            } else {
                Presentation.LAYOUT_SCALE_TO_FIT
            }
            effects.add(
                Presentation.createForWidthAndHeight(
                    targetW,
                    targetH,
                    layoutMode
                )
            )
        }

        // Combine manual Adjust sliders with selected ColorFilterCatalog preset * intensity
        val effectiveColor = com.videomix.android.domain.ColorFilterCatalog.combineWithAdjustments(
            base = targetDraft.color,
            filterId = targetDraft.filterPresetId,
            intensity = targetDraft.filterIntensity
        )
        val hasColor = hasColorAdjustment(effectiveColor)
        val hasMatrixEffect = targetDraft.effects.any {
            it == EditorEffect.COLOR_INVERT || it == EditorEffect.AUTO_HDR ||
                it == EditorEffect.COLOR_ISOLATION || it == EditorEffect.GOOD_VIBES
        }
        if (hasColor || hasMatrixEffect) {
            effects.add(
                createColorRgbMatrix(
                    color = effectiveColor,
                    activeEffects = targetDraft.effects,
                    intensity = intensity
                )
            )
        }

        // REAL OpenGL ES 2.0 visual effects shader (Blur, Pixelate, RGB Split, Glitch, VHS, Wave/Ripple, Fisheye,
        // Mirror Warp, Slice, Magnifier, Sobel Outline, 5-tap Sharpen, Film Grain, Glow, Vignette, Masks, Flash)
        val fullFrameBlur = if (targetDraft.blurMode == BlurMode.FULL_FRAME) targetDraft.blurStrength.toFloat() else 0f
        val gpuFx = VisualEffectsGlEffect(
            activeEffects = targetDraft.effects,
            intensity = intensity,
            blockScale = targetDraft.effectBlockSize,
            speed = targetDraft.effectSpeed,
            accentColorHex = targetDraft.effectAccentColorHex,
            fullFrameBlurStrength = fullFrameBlur,
            vignetteEnabled = targetDraft.vignetteEnabled,
            vignetteIntensity = targetDraft.vignetteIntensity
        )
        if (!gpuFx.isNoOp(targetW, targetH)) {
            effects.add(gpuFx)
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

        // Clip Graphics frame/title overlay (19 presets)
        if (clip != null && clip.clipGraphic != com.videomix.android.domain.ClipGraphicPreset.NONE) {
            val gfxBmp = OverlayRenderer.createClipGraphicBitmap(
                context = context,
                preset = clip.clipGraphic,
                text = clip.clipGraphicText,
                width = targetW,
                height = targetH
            )
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(gfxBmp))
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
        // Routes LayerType.EFFECT through real OpenGL ES 2.0 LocalizedEffectLayerGlEffect shader nodes
        // and preserves exact z-order relative to overlays & blended layers.
        val activeLayers = targetDraft.layers
            .filter { it.visible && it.endMs > it.startMs }
            .sortedBy { it.zIndex }
        if (activeLayers.isNotEmpty()) {
            val importedFonts = runCatching { PreferencesRepository(context).loadImportedFonts() }
                .getOrDefault(emptyList())
            val needsPerLayerOrder = activeLayers.any {
                it.blendMode != LayerBlendMode.NORMAL || it.type == com.videomix.android.domain.LayerType.EFFECT
            }
            if (!needsPerLayerOrder) {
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
                // Flush base overlays (static/title/pip/captions) first so shader/blended layers sample them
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
                    if (layer.type == com.videomix.android.domain.LayerType.EFFECT) {
                        flushNormalRun()
                        val fxNode = LocalizedEffectLayerGlEffect(
                            layer = layer,
                            clipOffsetMs = clipOffsetMs
                        )
                        if (!fxNode.isNoOp(targetW, targetH)) {
                            effects.add(fxNode)
                        }
                    } else if (layer.blendMode == LayerBlendMode.NORMAL) {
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
        reverbPreset: com.videomix.android.domain.ReverbPreset = com.videomix.android.domain.ReverbPreset.NORMAL,
        volumeEnvelope: List<com.videomix.android.domain.VolumeEnvelopePoint> = emptyList(),
        leftVolume: Float = 1.0f,
        rightVolume: Float = 1.0f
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

        // 6b) Keyframed Volume Envelope (0%..200%)
        if (volumeEnvelope.isNotEmpty() && totalDurationMs > 0L) {
            processors.add(
                VolumeEnvelopeAudioProcessor(
                    points = volumeEnvelope,
                    clipDurationMs = totalDurationMs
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

        // 8) Final Gain / Volume + Stereo L/R Balance
        val safeVolume = volume.toFloat().coerceIn(0f, 2.0f)
        val safeL = leftVolume.coerceIn(0f, 1.0f)
        val safeR = rightVolume.coerceIn(0f, 1.0f)
        if (abs(safeVolume - 1.0f) > 0.01f || abs(safeL - 1.0f) > 0.01f || abs(safeR - 1.0f) > 0.01f) {
            val leftGain = (safeVolume * safeL).coerceIn(0f, 2.0f)
            val rightGain = (safeVolume * safeR).coerceIn(0f, 2.0f)
            val monoGain = ((leftGain + rightGain) * 0.5f).coerceIn(0f, 2.0f)
            val mixer = ChannelMixingAudioProcessor()
            mixer.putChannelMixingMatrix(
                ChannelMixingMatrix.create(1, 1).scaleBy(monoGain)
            )
            mixer.putChannelMixingMatrix(
                ChannelMixingMatrix(2, 2, floatArrayOf(leftGain, 0f, 0f, rightGain))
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
            color.sharpness > 0.01 ||
            abs(color.vibrance) > 0.005 ||
            abs(color.gain) > 0.005 ||
            abs(color.gamma) > 0.005 ||
            abs(color.lift) > 0.005 ||
            abs(color.hue) > 0.5

    private fun createColorRgbMatrix(
        color: ColorAdjustments,
        activeEffects: Set<EditorEffect>,
        intensity: Float
    ): RgbMatrix {
        val satBoost = when {
            activeEffects.contains(EditorEffect.COLOR_ISOLATION) -> (1f - intensity * 0.85f).coerceAtLeast(0.08f)
            activeEffects.contains(EditorEffect.AUTO_HDR) -> 1f + intensity * 0.28f
            activeEffects.contains(EditorEffect.GOOD_VIBES) -> 1f + intensity * 0.22f
            else -> 1f
        }
        val vibranceBoost = (1f + color.vibrance.toFloat().coerceIn(-1f, 1f) * 0.55f).coerceIn(0.2f, 2f)
        val sat = (color.saturation.toFloat().coerceIn(0f, 3f) * vibranceBoost * satBoost).coerceIn(0f, 3.5f)
        val exposureGain = 2.0.pow(color.exposure.coerceIn(-1.5, 1.5)).toFloat()
        val gainMult = (1f + color.gain.toFloat().coerceIn(-1f, 1f) * 0.45f).coerceIn(0.3f, 2f)
        val clarityBoost = 1f + color.sharpness.toFloat().coerceIn(0f, 1f) * 0.22f
        val con = color.contrast.toFloat().coerceIn(0f, 2.5f) * clarityBoost * exposureGain * gainMult *
            if (activeEffects.contains(EditorEffect.AUTO_HDR)) (1f + intensity * 0.18f) else 1f
        val bright = color.brightness.toFloat().coerceIn(-1f, 1f) +
            color.highlights.toFloat() * 0.14f +
            color.shadows.toFloat() * 0.10f +
            color.gamma.toFloat() * 0.16f
        val liftOff = color.lift.toFloat().coerceIn(-1f, 1f) * 0.18f
        val temp = color.temperature.toFloat().coerceIn(-1f, 1f) +
            if (activeEffects.contains(EditorEffect.GOOD_VIBES)) -0.18f * intensity else 0f
        val tint = color.tint.toFloat().coerceIn(-1f, 1f) +
            if (activeEffects.contains(EditorEffect.GOOD_VIBES)) 0.14f * intensity else 0f

        val rLum = 0.213f * (1f - sat)
        val gLum = 0.715f * (1f - sat)
        val bLum = 0.072f * (1f - sat)

        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        val invertSign = if (activeEffects.contains(EditorEffect.COLOR_INVERT)) (1f - 2f * intensity) else 1f
        val invertOffset = if (activeEffects.contains(EditorEffect.COLOR_INVERT)) intensity else 0f

        base[0] = (rLum + sat) * con * (1f + temp * 0.14f) * invertSign
        base[4] = gLum * con * invertSign
        base[8] = bLum * con * invertSign

        base[1] = rLum * con * invertSign
        base[5] = (gLum + sat) * con * (1f + tint * 0.10f) * invertSign
        base[9] = bLum * con * invertSign

        base[2] = rLum * con * invertSign
        base[6] = gLum * con * invertSign
        base[10] = (bLum + sat) * con * (1f - temp * 0.14f) * invertSign

        val offset = bright * 0.5f + liftOff + 0.5f * (1f - con) + invertOffset
        base[12] = (offset + temp * 0.05f).coerceIn(-1f, 1f)
        base[13] = (offset + tint * 0.04f).coerceIn(-1f, 1f)
        base[14] = (offset - temp * 0.05f).coerceIn(-1f, 1f)

        // Optional RGB hue rotation around neutral (1,1,1) diagonal
        val hueDeg = color.hue.toFloat().coerceIn(-180f, 180f)
        val out = if (abs(hueDeg) > 0.5f) {
            val hueMat = FloatArray(16)
            val rad = Math.toRadians(hueDeg.toDouble())
            val cosA = kotlin.math.cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            Matrix.setIdentityM(hueMat, 0)
            val lR = 0.213f
            val lG = 0.715f
            val lB = 0.072f
            hueMat[0] = lR + cosA * (1 - lR) + sinA * (-lR)
            hueMat[4] = lG + cosA * (-lG) + sinA * (-lG)
            hueMat[8] = lB + cosA * (-lB) + sinA * (1 - lB)
            hueMat[1] = lR + cosA * (-lR) + sinA * 0.143f
            hueMat[5] = lG + cosA * (1 - lG) + sinA * 0.140f
            hueMat[9] = lB + cosA * (-lB) + sinA * (-0.283f)
            hueMat[2] = lR + cosA * (-lR) + sinA * (-(1 - lR))
            hueMat[6] = lG + cosA * (-lG) + sinA * lG
            hueMat[10] = lB + cosA * (1 - lB) + sinA * lB
            val mult = FloatArray(16)
            Matrix.multiplyMM(mult, 0, hueMat, 0, base, 0)
            mult
        } else {
            base
        }

        return RgbMatrix { _, _ -> out }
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
