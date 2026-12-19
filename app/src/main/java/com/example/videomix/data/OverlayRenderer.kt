package com.example.videomix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.videomix.R
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.OverlayFont
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders text (supporting Arabic RTL & English LTR automatically), vector stickers,
 * vignette, fade, grain, and region blur guide/veil onto an ARGB_8888 Bitmap for Media3 OverlayEffect.
 */
object OverlayRenderer {

    fun createCompositeOverlay(
        context: Context,
        draft: EditorDraft,
        width: Int,
        height: Int
    ): Bitmap? {
        val hasText = draft.overlayText.isNotBlank()
        val hasSticker = draft.stickerKey.isNotBlank()
        val hasVignette = draft.effects.contains(EditorEffect.VIGNETTE)
        val hasFade = draft.effects.contains(EditorEffect.FADE)
        val hasGrain = draft.effects.contains(EditorEffect.FILM_GRAIN)
        val hasGlow = draft.effects.contains(EditorEffect.GLOW)
        val hasVhs = draft.effects.contains(EditorEffect.VHS)
        val hasBlurRegion = draft.blurMode == BlurMode.SELECTED_REGION
        val hasFullBlur = draft.blurMode == BlurMode.FULL_FRAME

        if (!hasText && !hasSticker && !hasVignette && !hasFade && !hasGrain && !hasGlow && !hasVhs && !hasBlurRegion && !hasFullBlur) {
            return null
        }

        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val intensity = draft.effectIntensity.toFloat().coerceIn(0f, 1f)

        // Subtle atmospheric veil for full-frame blur softener
        if (hasFullBlur) {
            val alpha = ((draft.blurStrength.toFloat() / 30f) * 95f).toInt().coerceIn(18, 110)
            canvas.drawColor(Color.argb(alpha, 232, 236, 248))
        }

        // Frosted privacy patch for selected region mode
        if (hasBlurRegion) {
            val rl = draft.regionLeft.toFloat().coerceIn(0f, 0.9f)
            val rt = draft.regionTop.toFloat().coerceIn(0f, 0.9f)
            val rw = draft.regionWidth.toFloat().coerceIn(0.1f, 1f - rl)
            val rh = draft.regionHeight.toFloat().coerceIn(0.1f, 1f - rt)
            val rect = RectF(rl * w, rt * h, (rl + rw) * w, (rt + rh) * h)
            val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    ((draft.blurStrength.toFloat() / 30f) * 165f).toInt().coerceIn(90, 215),
                    24,
                    28,
                    42
                )
            }
            canvas.drawRoundRect(rect, 18f, 18f, blurPaint)
        }

        if (hasGlow) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    maxOf(w, h) * 0.65f,
                    intArrayOf(
                        Color.argb((intensity * 72).toInt(), 255, 244, 214),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)
        }

        if (hasVignette) {
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    maxOf(w, h) * 0.72f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((intensity * 175).toInt().coerceIn(30, 195), 0, 0, 0)
                    ),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vigPaint)
        }

        if (hasFade) {
            canvas.drawColor(Color.argb((intensity * 56).toInt().coerceIn(10, 80), 255, 255, 255))
        }

        if (hasVhs) {
            val scanPaint = Paint().apply {
                color = Color.argb((22 + intensity * 36).toInt(), 0, 0, 0)
                strokeWidth = 1.5f
            }
            var y = 0f
            while (y < h) {
                canvas.drawLine(0f, y, w.toFloat(), y, scanPaint)
                y += 6f
            }
            val barPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    Color.argb(26, 255, 0, 120),
                    Color.argb(26, 0, 220, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), barPaint)
        }

        if (hasGrain) {
            val rand = Random(42)
            val count = (w * h / 950).coerceIn(200, 1400)
            val grainPaint = Paint()
            repeat(count) {
                val shade = if (rand.nextBoolean()) 255 else 0
                grainPaint.color = Color.argb((18 + intensity * 36).toInt(), shade, shade, shade)
                val gx = rand.nextFloat() * w
                val gy = rand.nextFloat() * h
                canvas.drawRect(gx, gy, gx + 2f, gy + 2f, grainPaint)
            }
        }

        val scale = draft.overlayScale.toFloat().coerceIn(0.5f, 2f)
        val anchorX = w * draft.overlayX.toFloat().coerceIn(0.05f, 0.95f)
        val anchorY = h * draft.overlayY.toFloat().coerceIn(0.08f, 0.92f)

        // Draw crisp vector sticker (fixes broken Lucide font glyph dependency from original app)
        if (hasSticker) {
            val stickerSize = (min(w, h) * 0.14f * scale).coerceIn(28f, min(w, h) * 0.45f)
            val yOffset = if (hasText) stickerSize * 0.95f else 0f
            drawSticker(canvas, draft.stickerKey, anchorX, anchorY - yOffset, stickerSize)
        }

        // Draw text respecting script direction (RTL for Arabic, LTR for English)
        if (hasText) {
            val fontRes = when (draft.overlayFont) {
                OverlayFont.TAJAWAL -> R.font.tajawal_extrabold
                OverlayFont.CAIRO -> R.font.cairo_regular
                OverlayFont.AMIRI -> R.font.amiri_bold
            }
            val typeface = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD

            val textSize = (min(w, h) * 0.058f * scale).coerceIn(20f, 96f)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                this.textSize = textSize
                this.typeface = typeface
                setShadowLayer(6f, 0f, 2f, Color.argb(210, 0, 0, 0))
            }

            val maxTextWidth = (w * 0.84f).toInt().coerceAtLeast(100)
            val layout = StaticLayout.Builder
                .obtain(draft.overlayText, 0, draft.overlayText.length, textPaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
                .setMaxLines(3)
                .build()

            val padX = textSize * 0.55f
            val padY = textSize * 0.32f
            val boxW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxTextWidth.toFloat()
            val bgRect = RectF(
                anchorX - boxW / 2f - padX,
                anchorY - layout.height / 2f - padY,
                anchorX + boxW / 2f + padX,
                anchorY + layout.height / 2f + padY
            )
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 12, 14, 24)
            }
            canvas.drawRoundRect(bgRect, textSize * 0.38f, textSize * 0.38f, bgPaint)

            canvas.save()
            canvas.translate(anchorX - layout.width / 2f, anchorY - layout.height / 2f)
            layout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun drawSticker(canvas: Canvas, key: String, cx: Float, cy: Float, size: Float) {
        val r = size / 2f
        val path = Path()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            setShadowLayer(10f, 0f, 3f, Color.argb(180, 0, 0, 0))
            color = when (key) {
                "star" -> Color.parseColor("#FFD166")
                "heart" -> Color.parseColor("#FF5C8A")
                "sparkle" -> Color.parseColor("#A5F3FC")
                "bolt" -> Color.parseColor("#FFE066")
                else -> Color.WHITE
            }
        }
        when (key) {
            "star" -> {
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36.0) - 90.0)
                    val radius = if (i % 2 == 0) r else r * 0.44f
                    val px = cx + (cos(angle) * radius).toFloat()
                    val py = cy + (sin(angle) * radius).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            "heart" -> {
                path.moveTo(cx, cy + r * 0.85f)
                path.cubicTo(cx - r * 1.15f, cy + r * 0.1f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.25f)
                path.cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.1f, cx, cy + r * 0.85f)
                path.close()
            }
            "sparkle" -> {
                val inner = r * 0.28f
                path.moveTo(cx, cy - r)
                path.quadTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + r, cy)
                path.quadTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + r)
                path.quadTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - r, cy)
                path.quadTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - r)
                path.close()
            }
            "bolt" -> {
                path.moveTo(cx + r * 0.15f, cy - r)
                path.lineTo(cx - r * 0.55f, cy + r * 0.08f)
                path.lineTo(cx - r * 0.02f, cy + r * 0.08f)
                path.lineTo(cx - r * 0.2f, cy + r)
                path.lineTo(cx + r * 0.58f, cy - r * 0.12f)
                path.lineTo(cx + r * 0.04f, cy - r * 0.12f)
                path.close()
            }
            else -> return
        }
        canvas.drawPath(path, fillPaint)
    }
}
