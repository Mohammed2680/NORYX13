package com.example.videomix.data

import android.content.Context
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
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.ColorAdjustments
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.google.common.collect.ImmutableList

/**
 * Builds high-compatibility Media3 video/audio effects from an EditorDraft.
 * Uses built-in RgbMatrix, Presentation, FrameDropEffect, ScaleAndRotateTransformation,
 * BitmapOverlay, SonicAudioProcessor, and ChannelMixingAudioProcessor so rendering works
 * reliably across Android hardware encoders and software emulators.
 */
@OptIn(UnstableApi::class)
object MediaEffectsFactory {

    fun buildVideoEffects(
        context: Context,
        draft: EditorDraft,
        sourceWidth: Int,
        sourceHeight: Int,
        forceHeight: Int? = null
    ): List<Effect> {
        val effects = mutableListOf<Effect>()
        val targetDraft = if (forceHeight != null) draft.copy(outputHeight = forceHeight) else draft
        val (targetW, targetH) = targetDraft.targetCanvasSize(sourceWidth, sourceHeight)

        // Frame rate normalization using Media3 FrameDropEffect
        if (targetDraft.fps in listOf(24, 30, 60)) {
            effects.add(FrameDropEffect.createDefaultFrameDropEffect(targetDraft.fps.toFloat()))
        }

        // Canvas aspect ratio framing (fit cleanly inside canvas when using blurred canvas mode)
        val layoutMode = if (targetDraft.blurMode == BlurMode.BLURRED_CANVAS) {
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
            effects.add(createColorRgbMatrix(targetDraft.color, targetDraft.effects, targetDraft.effectIntensity.toFloat()))
        }

        // Geometric transforms (Mirror, Zoom, Shake micro-zoom)
        val mirror = targetDraft.effects.contains(EditorEffect.MIRROR)
        val zoom = targetDraft.effects.contains(EditorEffect.ZOOM)
        val shake = targetDraft.effects.contains(EditorEffect.SHAKE)
        if (mirror || zoom || shake) {
            val intensity = targetDraft.effectIntensity.toFloat().coerceIn(0f, 1f)
            val zoomFactor = when {
                zoom -> 1.05f + intensity * 0.22f
                shake -> 1.04f + intensity * 0.08f
                else -> 1f
            }
            val scaleX = if (mirror) -zoomFactor else zoomFactor
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setScale(scaleX, zoomFactor)
                    .build()
            )
        }

        // Text, vector stickers, vignette, fade, grain, glow, VHS scanlines, blur veil/region
        val overlayBitmap = OverlayRenderer.createCompositeOverlay(
            context = context,
            draft = targetDraft,
            width = targetW,
            height = targetH
        )
        if (overlayBitmap != null) {
            val bitmapOverlay: androidx.media3.effect.TextureOverlay =
                BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
            effects.add(OverlayEffect(ImmutableList.of(bitmapOverlay)))
        }

        return effects
    }

    fun buildAudioProcessors(speed: Double, volume: Double): List<AudioProcessor> {
        val processors = mutableListOf<AudioProcessor>()
        val safeSpeed = speed.toFloat().coerceIn(0.5f, 2.0f)
        if (kotlin.math.abs(safeSpeed - 1.0f) > 0.01f) {
            val sonic = SonicAudioProcessor().apply {
                setSpeed(safeSpeed)
                setPitch(1.0f)
            }
            processors.add(sonic)
        }
        val safeVolume = volume.toFloat().coerceIn(0f, 2.0f)
        if (kotlin.math.abs(safeVolume - 1.0f) > 0.01f) {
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
            color.temperature != 0.0 ||
            color.tint != 0.0 ||
            color.highlights != 0.0 ||
            color.shadows != 0.0

    private fun createColorRgbMatrix(
        color: ColorAdjustments,
        activeEffects: Set<EditorEffect>,
        intensity: Float
    ): RgbMatrix {
        val sat = color.saturation.toFloat().coerceIn(0f, 3f) *
            if (activeEffects.contains(EditorEffect.VHS)) (0.85f - intensity * 0.2f).coerceAtLeast(0.3f) else 1f
        val con = color.contrast.toFloat().coerceIn(0f, 2f) *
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

        // OpenGL column-major 4x4 matrix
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

        // Translate (brightness offset)
        val offset = bright * 0.5f + 0.5f * (1f - con)
        m[12] = (offset + temp * 0.05f).coerceIn(-1f, 1f)
        m[13] = (offset + tint * 0.04f).coerceIn(-1f, 1f)
        m[14] = (offset - temp * 0.05f).coerceIn(-1f, 1f)

        return RgbMatrix { _, _ -> m }
    }
}
