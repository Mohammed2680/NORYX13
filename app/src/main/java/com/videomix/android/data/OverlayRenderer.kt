package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.videomix.android.R
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CaptionItem
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.OverlayFont
import com.videomix.android.domain.OverlayTextStyle
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders text (RTL/LTR aware) with multiple pro styles, vector stickers, custom image/PIP
 * overlays, timed captions, vignette, fade, grain, glow, VHS scanlines, and blur region/veil
 * onto an ARGB_8888 Bitmap for Media3 OverlayEffect.
 */
object OverlayRenderer {

    fun createCompositeOverlay(
        context: Context,
        draft: EditorDraft,
        width: Int,
        height: Int,
        includePip: Boolean = true,
        includeTitle: Boolean = true
    ): Bitmap? {
        val hasText = includeTitle && draft.overlayText.isNotBlank()
        val hasSticker = draft.stickerKey.isNotBlank()
        val hasImage = includePip && !draft.overlayImageUri.isNullOrBlank()
        val hasFade = draft.effects.contains(EditorEffect.FADE)
        val hasBlurRegion = draft.blurMode == BlurMode.SELECTED_REGION
        // Note: VIGNETTE, GLOW, VHS, FILM_GRAIN, and FULL_FRAME blur are now rendered on GPU by VisualEffectsGlEffect!
        val hasVignette = false
        val hasGlow = false
        val hasVhs = false
        val hasGrain = false
        val hasFullBlur = false

        if (!hasText && !hasSticker && !hasImage && !hasFade && !hasBlurRegion) {
            return null
        }

        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val intensity = draft.effectIntensity.toFloat().coerceIn(0f, 1f)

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

        // Custom image / logo overlay (PIP)
        if (hasImage) {
            drawCustomImageOverlay(
                context = context,
                canvas = canvas,
                uriString = draft.overlayImageUri!!,
                corner = draft.overlayImageCorner,
                scaleFraction = draft.overlayImageScale.toFloat().coerceIn(0.08f, 0.65f),
                opacity = draft.overlayImageOpacity.toFloat().coerceIn(0.15f, 1.0f),
                canvasW = w,
                canvasH = h
            )
        }

        val scale = draft.overlayScale.toFloat().coerceIn(0.5f, 2f)
        val anchorX = w * draft.overlayX.toFloat().coerceIn(0.05f, 0.95f)
        val anchorY = h * draft.overlayY.toFloat().coerceIn(0.08f, 0.92f)

        // Draw crisp vector sticker
        if (hasSticker) {
            val stickerSize = (min(w, h) * 0.14f * scale).coerceIn(28f, min(w, h) * 0.45f)
            val yOffset = if (hasText) stickerSize * 0.95f else 0f
            drawSticker(canvas, draft.stickerKey, anchorX, anchorY - yOffset, stickerSize)
        }

        // Draw styled text respecting script direction
        if (hasText) {
            drawStyledText(
                context = context,
                canvas = canvas,
                text = draft.overlayText,
                font = draft.overlayFont,
                style = draft.overlayTextStyle,
                colorHex = draft.overlayTextColorHex,
                anchorX = anchorX,
                anchorY = anchorY,
                scale = scale,
                canvasW = w,
                canvasH = h,
                alignMode = draft.overlayTextAlign,
                letterSpacing = draft.overlayLetterSpacing,
                lineSpacing = draft.overlayLineSpacing,
                outlineWidthFactor = draft.overlayOutlineWidth,
                bgColorHex = draft.overlayTextBgColorHex,
                showShadow = draft.overlayTextShadow,
                fontRef = draft.overlayFontRef
            )
        }

        return bitmap
    }

    fun createCaptionBitmap(
        context: Context,
        caption: CaptionItem?,
        font: OverlayFont,
        textColorHex: Long,
        style: OverlayTextStyle,
        width: Int,
        height: Int,
        animProgress: Float = 1f
    ): Bitmap {
        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (caption == null || caption.text.isBlank()) return bitmap
        val canvas = Canvas(bitmap)
        val p = animProgress.coerceIn(0f, 1f)
        val (alphaFactor, offsetY, scaleFactor) = when (caption.animation) {
            com.videomix.android.domain.CaptionAnimation.NONE -> Triple(1f, 0f, 1f)
            com.videomix.android.domain.CaptionAnimation.FADE_IN -> Triple(p, 0f, 1f)
            com.videomix.android.domain.CaptionAnimation.SLIDE_UP -> Triple(p, (1f - p) * h * 0.055f, 1f)
            com.videomix.android.domain.CaptionAnimation.POP -> Triple(
                p.coerceIn(0.2f, 1f),
                0f,
                0.76f + p * 0.24f
            )
        }
        val baseColor = textColorHex.toInt()
        val animatedColor = Color.argb(
            (Color.alpha(baseColor) * alphaFactor).roundToInt().coerceIn(0, 255),
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )
        drawStyledText(
            context = context,
            canvas = canvas,
            text = caption.text,
            font = font,
            style = style,
            colorHex = animatedColor.toLong(),
            anchorX = w * 0.5f,
            anchorY = h * 0.85f + offsetY,
            scale = 0.92f * scaleFactor,
            canvasW = w,
            canvasH = h
        )
        return bitmap
    }

    fun createPipOverlayBitmap(
        context: Context,
        draft: EditorDraft,
        width: Int,
        height: Int,
        visible: Boolean
    ): Bitmap {
        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val uri = draft.overlayImageUri
        if (!visible || uri.isNullOrBlank()) return bitmap
        val canvas = Canvas(bitmap)
        drawCustomImageOverlay(
            context = context,
            canvas = canvas,
            uriString = uri,
            corner = draft.overlayImageCorner,
            scaleFraction = draft.overlayImageScale.toFloat().coerceIn(0.08f, 0.65f),
            opacity = draft.overlayImageOpacity.toFloat().coerceIn(0.15f, 1.0f),
            canvasW = w,
            canvasH = h
        )
        return bitmap
    }

    fun createAnimatedTitleBitmap(
        context: Context,
        draft: EditorDraft,
        width: Int,
        height: Int,
        animProgress: Float,
        exitProgress: Float = 0f
    ): Bitmap {
        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val fullText = draft.overlayText
        if (fullText.isBlank()) return bitmap
        val p = animProgress.coerceIn(0f, 1f)
        val eased = when (draft.overlayEasing) {
            com.videomix.android.domain.AnimationEasing.LINEAR -> p
            com.videomix.android.domain.AnimationEasing.EASE_IN_OUT -> p * p * (3f - 2f * p)
            com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                val t = p - 1f
                1f + c3 * t * t * t + c1 * t * t
            }
        }
        val easeClamped = eased.coerceIn(0f, 1.25f)
        val ex = exitProgress.coerceIn(0f, 1f)
        val exitEase = ex * ex

        val (alphaFactor, offsetY, scaleFactor, rotDeg, visibleText) = when (draft.overlayAnimation) {
            com.videomix.android.domain.OverlayAnimation.NONE ->
                arrayOf<Any>(1f, 0f, 1f, 0f, fullText)
            com.videomix.android.domain.OverlayAnimation.FADE_IN ->
                arrayOf<Any>(easeClamped.coerceIn(0f, 1f), 0f, 1f, 0f, fullText)
            com.videomix.android.domain.OverlayAnimation.SLIDE_UP ->
                arrayOf<Any>(easeClamped.coerceIn(0f, 1f), (1f - easeClamped) * h * 0.08f, 1f, 0f, fullText)
            com.videomix.android.domain.OverlayAnimation.ZOOM_IN ->
                arrayOf<Any>(easeClamped.coerceIn(0.1f, 1f), 0f, 0.55f + 0.45f * easeClamped, 0f, fullText)
            com.videomix.android.domain.OverlayAnimation.BOUNCE -> {
                val overshoot = 1f + sin(p * Math.PI).toFloat() * 0.16f * (1f - p)
                arrayOf<Any>(p.coerceIn(0.2f, 1f), (1f - easeClamped) * -h * 0.05f, overshoot, 0f, fullText)
            }
            com.videomix.android.domain.OverlayAnimation.TYPEWRITER -> {
                val cpCount = fullText.codePointCount(0, fullText.length)
                val targetCp = (cpCount * p).roundToInt().coerceIn(1, cpCount.coerceAtLeast(1))
                val endIdx = fullText.offsetByCodePoints(0, targetCp.coerceAtMost(cpCount))
                arrayOf<Any>(1f, 0f, 1f, 0f, fullText.substring(0, endIdx))
            }
            com.videomix.android.domain.OverlayAnimation.SPIN_IN ->
                arrayOf<Any>(easeClamped.coerceIn(0f, 1f), 0f, 0.65f + 0.35f * easeClamped, (1f - easeClamped) * -18f, fullText)
        }

        var alpha = alphaFactor as Float
        var dy = offsetY as Float
        var sc = scaleFactor as Float
        val deg = rotDeg as Float
        val textToDraw = visibleText as String

        if (ex > 0.01f) {
            when (draft.overlayExitAnimation) {
                com.videomix.android.domain.OverlayExitAnimation.NONE -> Unit
                com.videomix.android.domain.OverlayExitAnimation.FADE_OUT -> alpha *= (1f - exitEase)
                com.videomix.android.domain.OverlayExitAnimation.SLIDE_DOWN -> {
                    alpha *= (1f - exitEase)
                    dy += exitEase * h * 0.08f
                }
                com.videomix.android.domain.OverlayExitAnimation.ZOOM_OUT -> {
                    alpha *= (1f - exitEase)
                    sc *= (1f - exitEase * 0.45f)
                }
            }
        }

        val baseColor = draft.overlayTextColorHex.toInt()
        val animatedColor = Color.argb(
            (Color.alpha(baseColor) * alpha.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255),
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )
        val anchorX = w * draft.overlayX.toFloat().coerceIn(0.05f, 0.95f)
        val anchorY = h * draft.overlayY.toFloat().coerceIn(0.08f, 0.92f) + dy
        val canvas = Canvas(bitmap)
        if (kotlin.math.abs(deg) > 0.2f) {
            canvas.save()
            canvas.rotate(deg, anchorX, anchorY)
        }
        drawStyledText(
            context = context,
            canvas = canvas,
            text = textToDraw,
            font = draft.overlayFont,
            style = draft.overlayTextStyle,
            colorHex = animatedColor.toLong(),
            anchorX = anchorX,
            anchorY = anchorY,
            scale = (draft.overlayScale.toFloat() * sc).coerceIn(0.4f, 2.4f),
            canvasW = w,
            canvasH = h,
            alignMode = draft.overlayTextAlign,
            letterSpacing = draft.overlayLetterSpacing,
            lineSpacing = draft.overlayLineSpacing,
            outlineWidthFactor = draft.overlayOutlineWidth,
            bgColorHex = draft.overlayTextBgColorHex,
            showShadow = draft.overlayTextShadow,
            fontRef = draft.overlayFontRef
        )
        if (kotlin.math.abs(deg) > 0.2f) canvas.restore()
        return bitmap
    }

    private fun drawStyledText(
        context: Context,
        canvas: Canvas,
        text: String,
        font: OverlayFont,
        style: OverlayTextStyle,
        colorHex: Long,
        anchorX: Float,
        anchorY: Float,
        scale: Float,
        canvasW: Int,
        canvasH: Int,
        alignMode: com.videomix.android.domain.TextAlignMode = com.videomix.android.domain.TextAlignMode.CENTER,
        letterSpacing: Float = 0f,
        lineSpacing: Float = 1.15f,
        outlineWidthFactor: Float = 1.0f,
        bgColorHex: Long = 0xB90C0E18L,
        showShadow: Boolean = true,
        fontRef: String? = null
    ) {
        val importedFonts = rememberImportedFontsSafe(context)
        val effectiveRef = fontRef?.takeIf { it.isNotBlank() } ?: FontManager.refForLegacy(font)
        val typeface = FontManager.resolve(context, effectiveRef, importedFonts).typeface
        val textColor = colorHex.toInt()
        val textSize = (min(canvasW, canvasH) * 0.056f * scale).coerceIn(20f, 108f)
        val maxTextWidth = (canvasW * 0.86f).toInt().coerceAtLeast(100)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            this.typeface = typeface
            if (letterSpacing > 0.005f) this.letterSpacing = letterSpacing.coerceIn(0f, 0.35f)
            if (showShadow) {
                setShadowLayer(8f, 0f, 3f, Color.argb(220, 0, 0, 0))
            }
        }

        val alignment = when {
            style == OverlayTextStyle.LOWER_THIRD -> Layout.Alignment.ALIGN_NORMAL
            alignMode == com.videomix.android.domain.TextAlignMode.START -> Layout.Alignment.ALIGN_NORMAL
            alignMode == com.videomix.android.domain.TextAlignMode.END -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxTextWidth)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setLineSpacing(0f, lineSpacing.coerceIn(0.8f, 2.2f))
            .setMaxLines(3)
            .build()

        val padX = textSize * 0.55f
        val padY = textSize * 0.30f
        val boxW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxTextWidth.toFloat()

        when (style) {
            OverlayTextStyle.PILL -> {
                val bgRect = RectF(
                    anchorX - boxW / 2f - padX,
                    anchorY - layout.height / 2f - padY,
                    anchorX + boxW / 2f + padX,
                    anchorY + layout.height / 2f + padY
                )
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColorHex.toInt()
                }
                canvas.drawRoundRect(bgRect, textSize * 0.42f, textSize * 0.42f, bgPaint)
                canvas.save()
                canvas.translate(anchorX - layout.width / 2f, anchorY - layout.height / 2f)
                layout.draw(canvas)
                canvas.restore()
            }

            OverlayTextStyle.LOWER_THIRD -> {
                val left = (canvasW * 0.06f)
                val top = anchorY - layout.height / 2f - padY
                val bgRect = RectF(
                    left,
                    top,
                    (left + boxW + padX * 2.2f).coerceAtMost(canvasW * 0.94f),
                    anchorY + layout.height / 2f + padY
                )
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColorHex.toInt()
                }
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#8B5CF6")
                }
                canvas.drawRoundRect(bgRect, textSize * 0.25f, textSize * 0.25f, bgPaint)
                val bar = RectF(bgRect.left, bgRect.top, bgRect.left + textSize * 0.2f, bgRect.bottom)
                canvas.drawRoundRect(bar, textSize * 0.1f, textSize * 0.1f, accentPaint)
                canvas.save()
                canvas.translate(bgRect.left + textSize * 0.52f, anchorY - layout.height / 2f)
                layout.draw(canvas)
                canvas.restore()
            }

            OverlayTextStyle.OUTLINE -> {
                val strokePaint = TextPaint(textPaint).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = (textSize * 0.14f * outlineWidthFactor.coerceIn(0.4f, 2.5f)).coerceAtLeast(2f)
                    strokeJoin = Paint.Join.ROUND
                    color = Color.BLACK
                }
                val strokeLayout = StaticLayout.Builder
                    .obtain(text, 0, text.length, strokePaint, maxTextWidth)
                    .setAlignment(alignment)
                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                    .setMaxLines(3)
                    .build()
                canvas.save()
                canvas.translate(anchorX - layout.width / 2f, anchorY - layout.height / 2f)
                strokeLayout.draw(canvas)
                layout.draw(canvas)
                canvas.restore()
            }

            OverlayTextStyle.MINIMAL -> {
                canvas.save()
                canvas.translate(anchorX - layout.width / 2f, anchorY - layout.height / 2f)
                layout.draw(canvas)
                canvas.restore()
            }
        }
    }

    private fun drawCustomImageOverlay(
        context: Context,
        canvas: Canvas,
        uriString: String,
        corner: Int,
        scaleFraction: Float,
        opacity: Float,
        canvasW: Int,
        canvasH: Int
    ) {
        val targetMax = (min(canvasW, canvasH) * scaleFraction).roundToInt().coerceIn(32, 960)
        val bitmap = decodeScaledBitmap(context, Uri.parse(uriString), targetMax) ?: return
        try {
            val aspect = if (bitmap.height > 0) bitmap.width.toFloat() / bitmap.height else 1f
            val drawW: Float
            val drawH: Float
            if (aspect >= 1f) {
                drawW = targetMax.toFloat()
                drawH = (targetMax / aspect).coerceAtLeast(16f)
            } else {
                drawH = targetMax.toFloat()
                drawW = (targetMax * aspect).coerceAtLeast(16f)
            }
            val margin = min(canvasW, canvasH) * 0.04f
            val left = when (corner) {
                0, 2 -> margin
                1, 3 -> canvasW - drawW - margin
                else -> (canvasW - drawW) / 2f
            }
            val top = when (corner) {
                0, 1 -> margin
                2, 3 -> canvasH - drawH - margin
                else -> (canvasH - drawH) / 2f
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (opacity * 255f).roundToInt().coerceIn(30, 255)
            }
            canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
        } finally {
            bitmap.recycle()
        }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val rawMax = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (rawMax / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }.getOrNull()

    private fun drawSticker(canvas: Canvas, key: String, cx: Float, cy: Float, size: Float) {
        val emoji = OpenSourceStickerLibrary.parseEmojiKey(key)
        if (emoji != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size * 0.92f
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(emoji, cx, baseline, paint)
            return
        }
        val badge = OpenSourceStickerLibrary.parseBadgeKey(key)
        if (badge != null) {
            val (label, bgLong) = badge
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = size * 0.34f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val tw = paint.measureText(label)
            val padH = size * 0.24f
            val padV = size * 0.14f
            val rect = RectF(cx - tw / 2f - padH, cy - size * 0.22f - padV, cx + tw / 2f + padH, cy + size * 0.22f + padV)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgLong.toInt()
                setShadowLayer(8f, 0f, 3f, Color.argb(140, 0, 0, 0))
            }
            canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, bg)
            val fm = paint.fontMetrics
            canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
            return
        }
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

    /**
     * Renders any of the 31 Clip Graphics presets identically for export.
     */
    fun createClipGraphicBitmap(
        context: Context,
        preset: com.videomix.android.domain.ClipGraphicPreset,
        text: String,
        width: Int,
        height: Int
    ): Bitmap {
        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (preset == com.videomix.android.domain.ClipGraphicPreset.NONE) return bmp
        val canvas = Canvas(bmp)
        val label = text.ifBlank { preset.labelAr }

        val blackBar = Paint().apply { color = Color.argb(215, 0, 0, 0) }
        val whiteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = (min(w, h) * 0.012f).coerceAtLeast(3f)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (min(w, h) * 0.068f).coerceAtLeast(22f)
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 3f, Color.argb(180, 0, 0, 0))
        }

        when (preset) {
            com.videomix.android.domain.ClipGraphicPreset.NONE -> Unit
            com.videomix.android.domain.ClipGraphicPreset.TITLE_CINEMA -> {
                canvas.drawRect(0f, 0f, w.toFloat(), h * 0.14f, blackBar)
                canvas.drawRect(0f, h * 0.86f, w.toFloat(), h.toFloat(), blackBar)
                canvas.drawText(label, w / 2f, h * 0.94f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.TITLE_LOWER_THIRD -> {
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E11D48") }
                canvas.drawRoundRect(RectF(w * 0.06f, h * 0.78f, w * 0.62f, h * 0.89f), 14f, 14f, bar)
                titlePaint.textSize *= 0.8f
                canvas.drawText(label, w * 0.34f, h * 0.855f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.FILM_STYLE -> {
                val side = w * 0.06f
                canvas.drawRect(0f, 0f, side, h.toFloat(), blackBar)
                canvas.drawRect(w - side, 0f, w.toFloat(), h.toFloat(), blackBar)
                val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 255, 255, 255) }
                var y = h * 0.04f
                while (y < h * 0.95f) {
                    canvas.drawRoundRect(RectF(side * 0.25f, y, side * 0.75f, y + h * 0.05f), 4f, 4f, hole)
                    canvas.drawRoundRect(RectF(w - side * 0.75f, y, w - side * 0.25f, y + h * 0.05f), 4f, 4f, hole)
                    y += h * 0.095f
                }
            }
            com.videomix.android.domain.ClipGraphicPreset.POLAROID -> {
                val white = Paint().apply { color = Color.WHITE }
                val m = min(w, h) * 0.05f
                canvas.drawRect(0f, 0f, w.toFloat(), m, white)
                canvas.drawRect(0f, 0f, m, h.toFloat(), white)
                canvas.drawRect(w - m, 0f, w.toFloat(), h.toFloat(), white)
                canvas.drawRect(0f, h - m * 2.8f, w.toFloat(), h.toFloat(), white)
                titlePaint.color = Color.parseColor("#1E293B")
                titlePaint.clearShadowLayer()
                canvas.drawText(label, w / 2f, h - m * 0.95f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.OUTLINE_FRAME -> {
                val m = min(w, h) * 0.04f
                canvas.drawRect(m, m, w - m, h - m, whiteStroke)
            }
            com.videomix.android.domain.ClipGraphicPreset.ORNATE_FRAME -> {
                val m = min(w, h) * 0.045f
                whiteStroke.color = Color.parseColor("#FBBF24")
                canvas.drawRect(m, m, w - m, h - m, whiteStroke)
                canvas.drawRect(m * 1.45f, m * 1.45f, w - m * 1.45f, h - m * 1.45f, whiteStroke.apply { strokeWidth *= 0.45f })
            }
            com.videomix.android.domain.ClipGraphicPreset.VLOG_STYLE -> {
                val m = min(w, h) * 0.05f
                canvas.drawRect(m, m, w - m, h - m, whiteStroke.apply { strokeWidth *= 0.55f })
                val rec = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
                canvas.drawCircle(m * 1.9f, m * 1.9f, min(w, h) * 0.02f, rec)
                val recPaint = TextPaint(titlePaint).apply {
                    textAlign = Paint.Align.LEFT
                    textSize = min(w, h) * 0.04f
                }
                canvas.drawText("REC  $label", m * 2.6f, m * 2.1f, recPaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.MODERN_GRID -> {
                val grid = Paint().apply {
                    color = Color.argb(120, 255, 255, 255)
                    strokeWidth = 2.5f
                }
                canvas.drawLine(w / 3f, 0f, w / 3f, h.toFloat(), grid)
                canvas.drawLine(w * 2f / 3f, 0f, w * 2f / 3f, h.toFloat(), grid)
                canvas.drawLine(0f, h / 2f, w.toFloat(), h / 2f, grid)
            }
            com.videomix.android.domain.ClipGraphicPreset.TIMELINE_BAR -> {
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 255, 255, 255) }
                val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E11D48") }
                canvas.drawRoundRect(RectF(w * 0.08f, h * 0.88f, w * 0.92f, h * 0.905f), 8f, 8f, bg)
                canvas.drawRoundRect(RectF(w * 0.08f, h * 0.88f, w * 0.56f, h * 0.905f), 8f, 8f, fg)
                canvas.drawText(label, w / 2f, h * 0.855f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.HEART_TUNNEL,
            com.videomix.android.domain.ClipGraphicPreset.LOVE_STORY -> {
                val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, maxOf(w, h) * 0.65f,
                        intArrayOf(Color.TRANSPARENT, Color.argb(135, 219, 39, 119)),
                        floatArrayOf(0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vig)
                canvas.drawText(label, w / 2f, h * 0.86f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.BREAKING_NEWS -> {
                val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DC2626") }
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 15, 23, 42) }
                val goldLine = Paint().apply { color = Color.parseColor("#FACC15"); strokeWidth = (h * 0.008f).coerceAtLeast(3f) }
                canvas.drawRect(0f, h * 0.80f, w.toFloat(), h * 0.92f, darkPaint)
                canvas.drawRect(0f, h * 0.80f, w.toFloat(), h * 0.808f, goldLine)
                canvas.drawRoundRect(RectF(w * 0.04f, h * 0.74f, w * 0.28f, h * 0.81f), 8f, 8f, redPaint)
                val badgePaint = TextPaint(titlePaint).apply { textSize = min(w, h) * 0.036f; clearShadowLayer() }
                canvas.drawText("LIVE • عاجل", w * 0.16f, h * 0.787f, badgePaint)
                titlePaint.textSize = min(w, h) * 0.056f
                canvas.drawText(label, w * 0.50f, h * 0.88f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.CYBERPUNK_HUD -> {
                val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#00E5FF")
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.009f).coerceAtLeast(3f)
                }
                val mag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FF2A85")
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.006f).coerceAtLeast(2f)
                }
                val m = min(w, h) * 0.05f
                val arm = min(w, h) * 0.12f
                // Four neon HUD corner brackets
                canvas.drawLine(m, m, m + arm, m, cyan); canvas.drawLine(m, m, m, m + arm, cyan)
                canvas.drawLine(w - m, m, w - m - arm, m, cyan); canvas.drawLine(w - m, m, w - m, m + arm, cyan)
                canvas.drawLine(m, h - m, m + arm, h - m, mag); canvas.drawLine(m, h - m, m, h - m - arm, mag)
                canvas.drawLine(w - m, h - m, w - m - arm, h - m, mag); canvas.drawLine(w - m, h - m, w - m, h - m - arm, mag)
                val hudPill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(170, 5, 15, 35) }
                canvas.drawRoundRect(RectF(w * 0.16f, h * 0.84f, w * 0.84f, h * 0.92f), 12f, 12f, hudPill)
                titlePaint.color = Color.parseColor("#00E5FF")
                titlePaint.textSize = min(w, h) * 0.048f
                canvas.drawText(label, w / 2f, h * 0.895f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.VHS_CAMCORDER -> {
                val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = min(w, h) * 0.042f
                    typeface = Typeface.MONOSPACE
                    isFakeBoldText = true
                    setShadowLayer(4f, 2f, 2f, Color.BLACK)
                }
                val m = min(w, h) * 0.06f
                val recDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
                canvas.drawCircle(m, m * 0.95f, min(w, h) * 0.018f, recDot)
                canvas.drawText("PLAY  ►  REC", m * 1.45f, m * 1.1f, monoPaint)
                monoPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("SP  1998", w - m, m * 1.1f, monoPaint)
                monoPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("BATTERY ████", m, h - m * 0.7f, monoPaint)
                monoPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(label, w / 2f, h - m * 1.6f, monoPaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.PODCAST_WAVE -> {
                val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 17, 24, 39) }
                canvas.drawRoundRect(RectF(w * 0.08f, h * 0.74f, w * 0.92f, h * 0.91f), 28f, 28f, pill)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }
                val barCount = 18
                val startX = w * 0.14f
                val spanW = w * 0.72f
                val step = spanW / barCount
                val heights = floatArrayOf(0.3f, 0.7f, 0.45f, 0.9f, 0.6f, 0.35f, 0.8f, 1.0f, 0.55f, 0.75f, 0.4f, 0.85f, 0.5f, 0.65f, 0.9f, 0.45f, 0.7f, 0.35f)
                for (i in 0 until barCount) {
                    val bh = h * 0.055f * heights[i % heights.size]
                    val bx = startX + i * step
                    val by = h * 0.80f
                    canvas.drawRoundRect(RectF(bx, by - bh / 2f, bx + step * 0.55f, by + bh / 2f), 6f, 6f, barPaint)
                }
                titlePaint.textSize = min(w, h) * 0.048f
                canvas.drawText(label, w / 2f, h * 0.885f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.MAGAZINE_COVER -> {
                val whiteFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.WHITE
                    strokeWidth = (min(w, h) * 0.018f).coerceAtLeast(6f)
                }
                val m = min(w, h) * 0.035f
                canvas.drawRect(m, m, w - m, h - m, whiteFrame)
                val mastPaint = TextPaint(titlePaint).apply {
                    textSize = min(w, h) * 0.105f
                    typeface = Typeface.SERIF
                    isFakeBoldText = true
                }
                canvas.drawText(label.uppercase(), w / 2f, h * 0.16f, mastPaint)
                val line = Paint().apply { color = Color.WHITE; strokeWidth = 2.5f }
                canvas.drawLine(w * 0.14f, h * 0.19f, w * 0.86f, h * 0.19f, line)
                val subPaint = TextPaint(titlePaint).apply {
                    textSize = min(w, h) * 0.034f
                    clearShadowLayer()
                }
                canvas.drawText("SPECIAL EDITION  •  2026", w / 2f, h * 0.92f, subPaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.SOCIAL_STORY -> {
                val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 255, 255, 255) }
                val barFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val segs = 4
                val pad = w * 0.04f
                val gap = w * 0.015f
                val segW = (w - pad * 2f - gap * (segs - 1)) / segs
                for (i in 0 until segs) {
                    val left = pad + i * (segW + gap)
                    canvas.drawRoundRect(RectF(left, h * 0.035f, left + segW, h * 0.048f), 6f, 6f, if (i < 2) barFg else barBg)
                }
                val chip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 255, 255, 255) }
                canvas.drawRoundRect(RectF(w * 0.18f, h * 0.83f, w * 0.82f, h * 0.92f), 40f, 40f, chip)
                titlePaint.color = Color.parseColor("#0F172A")
                titlePaint.textSize = min(w, h) * 0.05f
                titlePaint.clearShadowLayer()
                canvas.drawText(label, w / 2f, h * 0.892f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.NEON_CORNERS -> {
                val neon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.015f).coerceAtLeast(4f)
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(Color.parseColor("#FF0080"), Color.parseColor("#7928CA"), Color.parseColor("#00DFD8")),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                val m = min(w, h) * 0.04f
                val arm = min(w, h) * 0.18f
                canvas.drawLine(m, m, m + arm, m, neon); canvas.drawLine(m, m, m, m + arm, neon)
                canvas.drawLine(w - m, m, w - m - arm, m, neon); canvas.drawLine(w - m, m, w - m, m + arm, neon)
                canvas.drawLine(m, h - m, m + arm, h - m, neon); canvas.drawLine(m, h - m, m, h - m - arm, neon)
                canvas.drawLine(w - m, h - m, w - m - arm, h - m, neon); canvas.drawLine(w - m, h - m, w - m, h - m - arm, neon)
                canvas.drawText(label, w / 2f, h * 0.89f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.COMIC_POP -> {
                val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") }
                val blackBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = (min(w, h) * 0.014f).coerceAtLeast(5f)
                }
                val m = min(w, h) * 0.03f
                canvas.drawRect(m, m, w - m, h - m, blackBorder)
                val burst = RectF(w * 0.14f, h * 0.75f, w * 0.86f, h * 0.91f)
                canvas.drawRoundRect(burst, 24f, 24f, yellow)
                canvas.drawRoundRect(burst, 24f, 24f, blackBorder)
                titlePaint.color = Color.BLACK
                titlePaint.clearShadowLayer()
                titlePaint.textSize = min(w, h) * 0.062f
                canvas.drawText(label, w / 2f, h * 0.855f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.GOLD_WEDDING -> {
                val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.parseColor("#EAB308")
                    strokeWidth = (min(w, h) * 0.009f).coerceAtLeast(3f)
                }
                val m = min(w, h) * 0.05f
                canvas.drawRect(m, m, w - m, h - m, gold)
                canvas.drawRect(m * 1.4f, m * 1.4f, w - m * 1.4f, h - m * 1.4f, gold.apply { strokeWidth *= 0.5f })
                val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 20, 14, 6) }
                canvas.drawRoundRect(RectF(w * 0.18f, h * 0.78f, w * 0.82f, h * 0.90f), 16f, 16f, veil)
                titlePaint.color = Color.parseColor("#FDE68A")
                titlePaint.typeface = Typeface.SERIF
                canvas.drawText(label, w / 2f, h * 0.86f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.TRAVEL_STAMP -> {
                val r = min(w, h) * 0.11f
                val cx = w * 0.82f
                val cy = h * 0.18f
                val stampStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.parseColor("#F43F5E")
                    strokeWidth = (min(w, h) * 0.008f).coerceAtLeast(3f)
                }
                canvas.save()
                canvas.rotate(-12f, cx, cy)
                canvas.drawCircle(cx, cy, r, stampStroke)
                canvas.drawCircle(cx, cy, r * 0.78f, stampStroke.apply { strokeWidth *= 0.5f })
                val stText = TextPaint(titlePaint).apply {
                    color = Color.parseColor("#F43F5E")
                    textSize = r * 0.34f
                    clearShadowLayer()
                }
                canvas.drawText("PASSPORT", cx, cy + r * 0.12f, stText)
                canvas.restore()
                val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 12, 74, 110) }
                canvas.drawRoundRect(RectF(w * 0.08f, h * 0.80f, w * 0.70f, h * 0.90f), 14f, 14f, pill)
                titlePaint.textSize = min(w, h) * 0.048f
                canvas.drawText(label, w * 0.39f, h * 0.868f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.QUOTE_CARD -> {
                val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(195, 15, 23, 42) }
                val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8B5CF6") }
                canvas.drawRoundRect(RectF(w * 0.08f, h * 0.70f, w * 0.92f, h * 0.91f), 22f, 22f, card)
                canvas.drawRoundRect(RectF(w * 0.10f, h * 0.73f, w * 0.116f, h * 0.88f), 8f, 8f, accent)
                val qMark = TextPaint(titlePaint).apply {
                    color = Color.parseColor("#A78BFA")
                    textSize = min(w, h) * 0.09f
                    clearShadowLayer()
                    textAlign = Paint.Align.LEFT
                }
                canvas.drawText("“", w * 0.14f, h * 0.79f, qMark)
                titlePaint.textSize = min(w, h) * 0.05f
                canvas.drawText(label, w * 0.52f, h * 0.84f, titlePaint)
            }
            com.videomix.android.domain.ClipGraphicPreset.SPORTS_SCORE -> {
                val darkBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 15, 23, 42) }
                val homeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") }
                val awayBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DC2626") }
                val board = RectF(w * 0.05f, h * 0.05f, w * 0.58f, h * 0.14f)
                canvas.drawRoundRect(board, 14f, 14f, darkBg)
                canvas.drawRoundRect(RectF(board.left, board.top, board.left + board.width() * 0.16f, board.bottom), 14f, 14f, homeBg)
                canvas.drawRoundRect(RectF(board.right - board.width() * 0.16f, board.top, board.right, board.bottom), 14f, 14f, awayBg)
                val scPaint = TextPaint(titlePaint).apply {
                    textSize = min(w, h) * 0.042f
                    clearShadowLayer()
                }
                canvas.drawText("2 - 1  •  $label", board.centerX(), board.centerY() + scPaint.textSize * 0.35f, scPaint)
            }
            else -> {
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 15, 23, 42) }
                canvas.drawRoundRect(RectF(w * 0.14f, h * 0.78f, w * 0.86f, h * 0.90f), 16f, 16f, bar)
                canvas.drawText(label, w / 2f, h * 0.855f, titlePaint)
            }
        }
        return bmp
    }

    private fun rememberImportedFontsSafe(context: Context): List<ImportedFontRecord> =
        runCatching { PreferencesRepository(context).loadImportedFonts() }.getOrDefault(emptyList())
}
