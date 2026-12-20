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
        val hasVignette = draft.effects.contains(EditorEffect.VIGNETTE)
        val hasFade = draft.effects.contains(EditorEffect.FADE)
        val hasGrain = draft.effects.contains(EditorEffect.FILM_GRAIN)
        val hasGlow = draft.effects.contains(EditorEffect.GLOW)
        val hasVhs = draft.effects.contains(EditorEffect.VHS)
        val hasBlurRegion = draft.blurMode == BlurMode.SELECTED_REGION
        val hasFullBlur = draft.blurMode == BlurMode.FULL_FRAME

        if (!hasText && !hasSticker && !hasImage && !hasVignette && !hasFade &&
            !hasGrain && !hasGlow && !hasVhs && !hasBlurRegion && !hasFullBlur
        ) {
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

    private fun rememberImportedFontsSafe(context: Context): List<ImportedFontRecord> =
        runCatching { PreferencesRepository(context).loadImportedFonts() }.getOrDefault(emptyList())
}
