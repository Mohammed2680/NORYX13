package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.LruCache
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerCropSettings
import com.videomix.android.domain.LayerMaskShape
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.TextAlignMode
import com.videomix.android.domain.sampleLayerAnimation
import com.videomix.android.domain.sliceByTypewriterProgress
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders VideoMix EditorLayer stacks (Text, Image, Sticker, Line, Freehand Drawing, Effect)
 * onto an ARGB_8888 Bitmap for Media3 OverlayEffect export, honoring z-order, timing,
 * custom/local fonts, borders, shadows, glows, size envelope, and In/Overall/Out animations.
 */
object LayersOverlayRenderer {

    private val imageCache = object : LruCache<String, Bitmap>(8) {}
    private val keyedFrameCache = object : LruCache<String, Bitmap>(6) {}
    private val videoSamplers = ConcurrentHashMap<String, VideoFrameSampler>()

    fun clearImageCache() {
        imageCache.evictAll()
        keyedFrameCache.evictAll()
    }

    fun releaseVideoSamplers() {
        videoSamplers.values.forEach { it.release() }
        videoSamplers.clear()
        keyedFrameCache.evictAll()
    }

    fun renderLayersBitmap(
        context: Context,
        layers: List<EditorLayer>,
        importedFonts: List<ImportedFontRecord>,
        timelineMs: Long,
        width: Int,
        height: Int
    ): Bitmap {
        val w = width.coerceIn(64, 1920)
        val h = height.coerceIn(64, 1920)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val active = layers
            .filter { it.visible && timelineMs in it.startMs..it.endMs }
            .sortedBy { it.zIndex }
        if (active.isEmpty()) return bitmap

        val canvas = Canvas(bitmap)
        for (layer in active) {
            val sample = sampleLayerAnimation(layer, timelineMs)
            if (sample.alpha <= 0.01f) continue

            if (layer.type == LayerType.EFFECT) {
                // Rendered directly on GPU by LocalizedEffectLayerGlEffect in MediaEffectsFactory
                continue
            }

            if (layer.type == LayerType.DRAWING) {
                drawDrawingLayer(canvas, layer, sample.alpha, sample.scale, sample.rotation, sample.offsetX, sample.offsetY, w, h)
                continue
            }

            val cx = (layer.x + sample.offsetX).coerceIn(-0.4f, 1.4f) * w
            val cy = (layer.y + sample.offsetY).coerceIn(-0.4f, 1.4f) * h
            val totalScale = (layer.scale * sample.scale).coerceIn(0.08f, 4.0f)
            val totalRot = layer.rotation + sample.rotation

            canvas.save()
            canvas.translate(cx, cy)
            if (kotlin.math.abs(totalRot) > 0.1f) canvas.rotate(totalRot)
            val sx = totalScale * if (layer.flipHorizontal) -1f else 1f
            val sy = totalScale * if (layer.flipVertical) -1f else 1f
            if (kotlin.math.abs(sx - 1f) > 0.005f || kotlin.math.abs(sy - 1f) > 0.005f) {
                canvas.scale(sx, sy)
            }

            when (layer.type) {
                LayerType.TEXT -> drawTextLayer(context, canvas, layer, importedFonts, sample.alpha, sample.typewriterProgress, w, h)
                LayerType.IMAGE -> drawImageLayer(context, canvas, layer, sample.alpha, w, h)
                LayerType.VIDEO -> drawVideoLayer(context, canvas, layer, timelineMs, sample.alpha, w, h)
                LayerType.STICKER -> drawStickerLayer(context, canvas, layer, timelineMs, sample.alpha, w, h)
                LayerType.LINE -> drawLineLayer(canvas, layer, sample.alpha, w, h)
                else -> Unit
            }
            canvas.restore()
        }
        return bitmap
    }

    private fun drawEffectLayer(canvas: Canvas, layer: EditorLayer, alphaFactor: Float, w: Int, h: Int) {
        val fx = layer.style.visualEffect ?: return
        val intensity = (layer.style.effectIntensity * alphaFactor).coerceIn(0f, 1f)
        when (fx) {
            EditorEffect.VIGNETTE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, maxOf(w, h) * 0.72f,
                        intArrayOf(Color.TRANSPARENT, Color.argb((intensity * 185).toInt(), 0, 0, 0)),
                        floatArrayOf(0.42f, 1f), Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            EditorEffect.GLOW -> {
                val glowRgb = layer.style.glowColorHex.toInt()
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, maxOf(w, h) * 0.65f,
                        intArrayOf(
                            Color.argb((intensity * 105).toInt(), Color.red(glowRgb), Color.green(glowRgb), Color.blue(glowRgb)),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            EditorEffect.FADE -> {
                canvas.drawColor(Color.argb((intensity * 85).toInt(), 255, 255, 255))
            }
            EditorEffect.VHS -> {
                val scan = Paint().apply {
                    color = Color.argb((24 + intensity * 48).toInt(), 0, 0, 0)
                    strokeWidth = 2f
                }
                var y = 0f
                while (y < h) {
                    canvas.drawLine(0f, y, w.toFloat(), y, scan)
                    y += 7f
                }
            }
            EditorEffect.FILM_GRAIN -> {
                val rand = Random(layer.id.hashCode())
                val count = (w * h / 1100).coerceIn(180, 1200)
                val grainPaint = Paint()
                repeat(count) {
                    val shade = if (rand.nextBoolean()) 255 else 0
                    grainPaint.color = Color.argb((18 + intensity * 42).toInt(), shade, shade, shade)
                    val gx = rand.nextFloat() * w
                    val gy = rand.nextFloat() * h
                    canvas.drawRect(gx, gy, gx + 2f, gy + 2f, grainPaint)
                }
            }
            EditorEffect.BLUR -> {
                canvas.drawColor(Color.argb((intensity * 58).toInt(), 232, 236, 248))
            }
            EditorEffect.PIXELATE -> {
                val cell = (16f + intensity * 28f).coerceAtLeast(12f)
                val p = Paint()
                var y = 0f
                while (y < h) {
                    var x = 0f
                    while (x < w) {
                        val shade = if (((x / cell).toInt() + (y / cell).toInt()) % 2 == 0) 255 else 0
                        p.color = Color.argb((intensity * 26).toInt(), shade, shade, shade)
                        canvas.drawRect(x, y, x + cell, y + cell, p)
                        x += cell
                    }
                    y += cell
                }
            }
            EditorEffect.LIGHT_FLASH -> {
                canvas.drawColor(Color.argb((intensity * 78).toInt(), 255, 255, 255))
            }
            EditorEffect.SHAPE_MASK -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, min(w, h) * 0.56f,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((intensity * 220).toInt(), 0, 0, 0)),
                        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            EditorEffect.LINEAR_MASK -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f, 0f, 0f, h.toFloat(),
                        intArrayOf(
                            Color.argb((intensity * 195).toInt(), 0, 0, 0),
                            Color.TRANSPARENT,
                            Color.TRANSPARENT,
                            Color.argb((intensity * 195).toInt(), 0, 0, 0)
                        ),
                        floatArrayOf(0f, 0.28f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            EditorEffect.GOOD_VIBES -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(
                            Color.argb((intensity * 48).toInt(), 0, 229, 255),
                            Color.argb((intensity * 42).toInt(), 255, 64, 129)
                        ),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
            EditorEffect.COLOR_INVERT -> {
                canvas.drawColor(Color.argb((intensity * 58).toInt(), 156, 39, 176))
            }
            EditorEffect.COLOR_ISOLATION -> {
                canvas.drawColor(Color.argb((intensity * 54).toInt(), 96, 125, 139))
            }
            EditorEffect.SLICE -> {
                val scan = Paint().apply {
                    color = Color.argb((30 + intensity * 60).toInt(), 0, 0, 0)
                    strokeWidth = 4f
                }
                var y = 0f
                while (y < h) {
                    canvas.drawLine(0f, y, w.toFloat(), y, scan)
                    y += 22f
                }
            }
            EditorEffect.OUTLINE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f + intensity * 12f
                    color = Color.argb((intensity * 210).toInt(), 255, 255, 255)
                }
                canvas.drawRect(p.strokeWidth / 2f, p.strokeWidth / 2f, w - p.strokeWidth / 2f, h - p.strokeWidth / 2f, p)
            }
            EditorEffect.MAGNIFIER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    color = Color.argb((intensity * 185).toInt(), 255, 255, 255)
                }
                canvas.drawCircle(w / 2f, h / 2f, min(w, h) * 0.25f, p)
            }
            EditorEffect.RIPPLE, EditorEffect.WAVE_WARP -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = Color.argb((intensity * 90).toInt(), 255, 255, 255)
                }
                canvas.drawCircle(w / 2f, h / 2f, min(w, h) * 0.26f, p)
                canvas.drawCircle(w / 2f, h / 2f, min(w, h) * 0.40f, p)
            }
            EditorEffect.RGB_SPLIT, EditorEffect.GLITCH -> {
                val p = Paint()
                p.color = Color.argb((intensity * 38).toInt(), 255, 23, 68)
                canvas.drawRect(0f, h * 0.30f, w.toFloat(), h * 0.33f, p)
                p.color = Color.argb((intensity * 36).toInt(), 0, 229, 255)
                canvas.drawRect(0f, h * 0.35f, w.toFloat(), h * 0.375f, p)
            }
            else -> Unit
        }
    }

    private fun drawTextLayer(
        context: Context,
        canvas: Canvas,
        layer: EditorLayer,
        importedFonts: List<ImportedFontRecord>,
        alphaFactor: Float,
        typewriterProgress: Float,
        w: Int,
        h: Int
    ) {
        val visibleText = sliceByTypewriterProgress(layer.text, typewriterProgress)
        if (visibleText.isEmpty()) return

        val resolved = FontManager.resolve(context, layer.fontRef, importedFonts)
        val baseTf = if (layer.style.bold) Typeface.create(resolved.typeface, Typeface.BOLD) else resolved.typeface
        val textSize = (min(w, h) * 0.068f).coerceIn(24f, 120f)
        val maxW = (w * 0.86f).toInt().coerceAtLeast(100)
        val baseColor = layer.textColorHex.toInt()
        val finalTextColor = applyAlpha(baseColor, alphaFactor)

        val align = when (layer.textAlign) {
            TextAlignMode.START -> Layout.Alignment.ALIGN_NORMAL
            TextAlignMode.END -> Layout.Alignment.ALIGN_OPPOSITE
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = finalTextColor
            this.textSize = textSize
            this.typeface = baseTf
            if (layer.letterSpacing > 0.004f) this.letterSpacing = layer.letterSpacing.coerceIn(0f, 0.35f)
            if (layer.style.shadowEnabled) {
                val sc = applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                setShadowLayer(layer.style.shadowBlur.coerceAtLeast(1f), 0f, layer.style.shadowDistance, sc)
            }
        }

        val layout = StaticLayout.Builder
            .obtain(visibleText, 0, visibleText.length, textPaint, maxW)
            .setAlignment(align)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setLineSpacing(0f, layer.lineSpacing.coerceIn(0.8f, 2.2f))
            .setMaxLines(4)
            .build()

        val boxW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxW.toFloat()
        val padX = textSize * 0.45f
        val padY = textSize * 0.28f

        // Background pill if non-transparent
        if (Color.alpha(layer.textBgColorHex.toInt()) > 5) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(layer.textBgColorHex.toInt(), alphaFactor)
            }
            val rect = RectF(-boxW / 2f - padX, -layout.height / 2f - padY, boxW / 2f + padX, layout.height / 2f + padY)
            canvas.drawRoundRect(rect, textSize * 0.32f, textSize * 0.32f, bgPaint)
        }

        canvas.save()
        canvas.translate(-layout.width / 2f, -layout.height / 2f)

        // Optional glow halo pass
        if (layer.style.glowEnabled) {
            val glowPaint = TextPaint(textPaint).apply {
                clearShadowLayer()
                color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.NORMAL)
            }
            StaticLayout.Builder
                .obtain(visibleText, 0, visibleText.length, glowPaint, maxW)
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(0f, layer.lineSpacing.coerceIn(0.8f, 2.2f))
                .setMaxLines(4)
                .build()
                .draw(canvas)
        }

        // Optional border / outline stroke pass
        if (layer.style.borderEnabled) {
            val strokePaint = TextPaint(textPaint).apply {
                clearShadowLayer()
                style = Paint.Style.STROKE
                strokeWidth = (layer.style.borderWidthDp * (textSize / 28f)).coerceIn(2f, 22f)
                strokeJoin = Paint.Join.ROUND
                color = applyAlpha(layer.style.borderColorHex.toInt(), alphaFactor)
            }
            StaticLayout.Builder
                .obtain(visibleText, 0, visibleText.length, strokePaint, maxW)
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(0f, layer.lineSpacing.coerceIn(0.8f, 2.2f))
                .setMaxLines(4)
                .build()
                .draw(canvas)
        }

        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawImageLayer(context: Context, canvas: Canvas, layer: EditorLayer, alphaFactor: Float, w: Int, h: Int) {
        val uriStr = layer.mediaUri ?: return
        val maxDim = (min(w, h) * 0.42f).roundToInt().coerceIn(64, 720)
        val cacheKey = "$uriStr@$maxDim"
        val bmp = imageCache.get(cacheKey) ?: OverlayRenderer.decodeScaledBitmap(context, Uri.parse(uriStr), maxDim)?.also {
            imageCache.put(cacheKey, it)
        } ?: return

        val aspect = if (bmp.height > 0) bmp.width.toFloat() / bmp.height else 1f
        val drawW = if (aspect >= 1f) maxDim.toFloat() else (maxDim * aspect).coerceAtLeast(24f)
        val drawH = if (aspect >= 1f) (maxDim / aspect).coerceAtLeast(24f) else maxDim.toFloat()
        val rect = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

        if (layer.style.glowEnabled) {
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.OUTER)
            }
            canvas.drawRoundRect(rect, 12f, 12f, gp)
        }

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (alphaFactor * 255f).roundToInt().coerceIn(0, 255)
            if (layer.style.shadowEnabled) {
                setShadowLayer(
                    layer.style.shadowBlur.coerceAtLeast(1f),
                    0f,
                    layer.style.shadowDistance,
                    applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                )
            }
        }
        drawBitmapWithCropAndMask(canvas, bmp, rect, imgPaint, layer.crop)

        if (layer.style.borderEnabled) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.style.borderWidthDp.coerceIn(1f, 20f) * (min(w, h) / 420f)
                color = applyAlpha(layer.style.borderColorHex.toInt(), alphaFactor)
            }
            canvas.drawRoundRect(rect, 8f, 8f, bp)
        }
    }

    private fun drawVideoLayer(
        context: Context,
        canvas: Canvas,
        layer: EditorLayer,
        timelineMs: Long,
        alphaFactor: Float,
        w: Int,
        h: Int
    ) {
        val uriStr = layer.mediaUri ?: return
        val maxDim = (min(w, h) * 0.48f).roundToInt().coerceIn(96, 640)
        val samplerKey = "${layer.id}@$uriStr@$maxDim"
        val sampler = videoSamplers.getOrPut(samplerKey) {
            VideoFrameSampler(context.applicationContext, uriStr, maxDimension = maxDim, cacheCapacity = 4)
        }
        val sourceTime = layer.videoSourceTimeMs(timelineMs)
        val rawBmp = sampler.frameAt(sourceTime, loop = false, exactScrub = false) ?: return
        if (rawBmp.isRecycled) return

        val bmp = if (layer.chromaKey.enabled) {
            val bucket = sourceTime / 40L
            val ckHash = ChromaKeyProcessor.settingsHash(layer.chromaKey)
            val cacheKey = "${layer.id}@$bucket@$ckHash@$maxDim"
            keyedFrameCache.get(cacheKey)?.takeUnless { it.isRecycled } ?: run {
                val bgBmp: Bitmap? = when {
                    !layer.chromaKey.backgroundVideoUri.isNullOrBlank() -> {
                        val bgUri = layer.chromaKey.backgroundVideoUri!!
                        val bgSamplerKey = "bg_${layer.id}@$bgUri@$maxDim"
                        val bgSampler = videoSamplers.getOrPut(bgSamplerKey) {
                            VideoFrameSampler(context.applicationContext, bgUri, maxDimension = maxDim, cacheCapacity = 4)
                        }
                        bgSampler.frameAt(timelineMs, loop = true, exactScrub = false)
                    }
                    !layer.chromaKey.backgroundImageUri.isNullOrBlank() -> {
                        val imgUri = layer.chromaKey.backgroundImageUri!!
                        imageCache.get(imgUri)?.takeUnless { it.isRecycled }
                            ?: OverlayRenderer.decodeScaledBitmap(context, Uri.parse(imgUri), maxDim)?.also {
                                imageCache.put(imgUri, it)
                            }
                    }
                    else -> null
                }
                ChromaKeyProcessor.applyChromaKeyToBitmap(rawBmp, bgBmp, layer.chromaKey).also {
                    if (it !== rawBmp) keyedFrameCache.put(cacheKey, it)
                }
            }
        } else {
            rawBmp
        }
        if (bmp.isRecycled) return

        val aspect = if (bmp.height > 0) bmp.width.toFloat() / bmp.height else 16f / 9f
        val drawW = if (aspect >= 1f) maxDim.toFloat() else (maxDim * aspect).coerceAtLeast(24f)
        val drawH = if (aspect >= 1f) (maxDim / aspect).coerceAtLeast(24f) else maxDim.toFloat()
        val rect = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

        if (layer.style.glowEnabled) {
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.OUTER)
            }
            canvas.drawRoundRect(rect, 12f, 12f, gp)
        }

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (alphaFactor * 255f).roundToInt().coerceIn(0, 255)
            if (layer.style.shadowEnabled) {
                setShadowLayer(
                    layer.style.shadowBlur.coerceAtLeast(1f),
                    0f,
                    layer.style.shadowDistance,
                    applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                )
            }
        }
        drawBitmapWithCropAndMask(canvas, bmp, rect, imgPaint, layer.crop)

        if (layer.style.borderEnabled) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.style.borderWidthDp.coerceIn(1f, 20f) * (min(w, h) / 420f)
                color = applyAlpha(layer.style.borderColorHex.toInt(), alphaFactor)
            }
            canvas.drawRoundRect(rect, 8f, 8f, bp)
        }
    }

    private fun drawLineLayer(canvas: Canvas, layer: EditorLayer, alphaFactor: Float, w: Int, h: Int) {
        val halfLen = (w * layer.lineLength.coerceIn(0.08f, 1.0f)) / 2f
        val strokeW = (layer.lineThickness * (min(w, h) / 480f)).coerceAtLeast(2f)

        if (layer.style.glowEnabled) {
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW * 1.6f
                strokeCap = Paint.Cap.ROUND
                color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawLine(-halfLen, 0f, halfLen, 0f, gp)
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            color = applyAlpha(layer.lineColorHex.toInt(), alphaFactor)
            if (layer.lineDashed) {
                pathEffect = DashPathEffect(floatArrayOf(strokeW * 3.2f, strokeW * 2.0f), 0f)
            }
            if (layer.style.shadowEnabled) {
                setShadowLayer(
                    layer.style.shadowBlur.coerceAtLeast(1f),
                    0f,
                    layer.style.shadowDistance,
                    applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                )
            }
        }
        canvas.drawLine(-halfLen, 0f, halfLen, 0f, p)
    }

    private fun drawStickerLayer(
        context: Context,
        canvas: Canvas,
        layer: EditorLayer,
        timelineMs: Long,
        alphaFactor: Float,
        w: Int,
        h: Int
    ) {
        // Real animated GIF / Lottie sticker rendering synced to exact layer timeline timestamp
        if (layer.animatedStickerType != AnimatedStickerType.VECTOR && !layer.animatedStickerUri.isNullOrBlank()) {
            val sizePx = (min(w, h) * 0.24f).roundToInt().coerceIn(64, 420)
            val localMs = (timelineMs - layer.startMs).coerceAtLeast(0L)
            val frameBmp = AnimatedStickerStore.renderStickerFrame(
                context = context,
                type = layer.animatedStickerType,
                uriString = layer.animatedStickerUri,
                localMs = localMs,
                loop = layer.animatedStickerLoop,
                speed = layer.animatedStickerSpeed,
                targetSizePx = sizePx
            )
            if (frameBmp != null && !frameBmp.isRecycled) {
                val aspect = if (frameBmp.height > 0) frameBmp.width.toFloat() / frameBmp.height else 1f
                val drawW = if (aspect >= 1f) sizePx.toFloat() else sizePx * aspect
                val drawH = if (aspect >= 1f) sizePx / aspect else sizePx.toFloat()
                val rect = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
                if (layer.style.glowEnabled) {
                    val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                        maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.OUTER)
                    }
                    canvas.drawRoundRect(rect, 12f, 12f, gp)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (alphaFactor * 255f).roundToInt().coerceIn(0, 255)
                    if (layer.style.shadowEnabled) {
                        setShadowLayer(
                            layer.style.shadowBlur.coerceAtLeast(1f),
                            0f,
                            layer.style.shadowDistance,
                            applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                        )
                    }
                }
                drawBitmapWithCropAndMask(canvas, frameBmp, rect, paint, layer.crop)
                if (layer.style.borderEnabled) {
                    val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = layer.style.borderWidthDp.coerceIn(1f, 16f) * (min(w, h) / 480f)
                        this.color = applyAlpha(layer.style.borderColorHex.toInt(), alphaFactor)
                    }
                    canvas.drawRoundRect(rect, 8f, 8f, bp)
                }
                if (layer.animatedStickerType == AnimatedStickerType.LOTTIE) {
                    frameBmp.recycle()
                }
                return
            }
        }

        val emojiGlyph = OpenSourceStickerLibrary.parseEmojiKey(layer.stickerKey)
        if (emojiGlyph != null) {
            val sizePx = (min(w, h) * 0.16f).coerceIn(36f, 220f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = sizePx
                textAlign = Paint.Align.CENTER
                alpha = (alphaFactor * 255f).roundToInt().coerceIn(0, 255)
            }
            val fm = paint.fontMetrics
            canvas.drawText(emojiGlyph, 0f, -(fm.ascent + fm.descent) / 2f, paint)
            return
        }
        val badgeSpec = OpenSourceStickerLibrary.parseBadgeKey(layer.stickerKey)
        if (badgeSpec != null) {
            val (label, bgLong) = badgeSpec
            val unit = (min(w, h) * 0.052f).coerceIn(18f, 76f)
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(Color.WHITE, alphaFactor)
                textSize = unit
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val tw = tp.measureText(label)
            val padH = unit * 0.72f
            val padV = unit * 0.4f
            val rect = RectF(-tw / 2f - padH, -unit * 0.62f - padV, tw / 2f + padH, unit * 0.62f + padV)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(bgLong.toInt(), alphaFactor)
                if (layer.style.shadowEnabled) {
                    setShadowLayer(
                        layer.style.shadowBlur.coerceAtLeast(1f),
                        0f,
                        layer.style.shadowDistance,
                        applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                    )
                }
            }
            canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, bg)
            val fm = tp.fontMetrics
            canvas.drawText(label, 0f, -(fm.ascent + fm.descent) / 2f, tp)
            return
        }

        val r = (min(w, h) * 0.085f).coerceIn(24f, 160f)
        val path = Path()
        val color = when (layer.stickerKey) {
            "star" -> Color.parseColor("#FFD166")
            "heart" -> Color.parseColor("#FF5C8A")
            "sparkle" -> Color.parseColor("#67E8F9")
            "bolt" -> Color.parseColor("#FDE047")
            "crown" -> Color.parseColor("#FBBF24")
            "flame" -> Color.parseColor("#FB923C")
            "arrow" -> Color.parseColor("#38BDF8")
            "badge" -> Color.parseColor("#34D399")
            else -> Color.WHITE
        }
        when (layer.stickerKey) {
            "star" -> {
                for (i in 0 until 10) {
                    val angle = Math.toRadians((i * 36.0) - 90.0)
                    val radius = if (i % 2 == 0) r else r * 0.44f
                    val px = (cos(angle) * radius).toFloat()
                    val py = (sin(angle) * radius).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            "heart" -> {
                path.moveTo(0f, r * 0.85f)
                path.cubicTo(-r * 1.15f, r * 0.1f, -r * 0.95f, -r * 0.85f, 0f, -r * 0.25f)
                path.cubicTo(r * 0.95f, -r * 0.85f, r * 1.15f, r * 0.1f, 0f, r * 0.85f)
                path.close()
            }
            "sparkle" -> {
                val inner = r * 0.28f
                path.moveTo(0f, -r)
                path.quadTo(inner * 0.4f, -inner * 0.4f, r, 0f)
                path.quadTo(inner * 0.4f, inner * 0.4f, 0f, r)
                path.quadTo(-inner * 0.4f, inner * 0.4f, -r, 0f)
                path.quadTo(-inner * 0.4f, -inner * 0.4f, 0f, -r)
                path.close()
            }
            "bolt" -> {
                path.moveTo(r * 0.15f, -r)
                path.lineTo(-r * 0.55f, r * 0.08f)
                path.lineTo(-r * 0.02f, r * 0.08f)
                path.lineTo(-r * 0.2f, r)
                path.lineTo(r * 0.58f, -r * 0.12f)
                path.lineTo(r * 0.04f, -r * 0.12f)
                path.close()
            }
            "crown" -> {
                path.moveTo(-r * 0.85f, r * 0.55f)
                path.lineTo(-r * 0.9f, -r * 0.45f)
                path.lineTo(-r * 0.35f, r * 0.05f)
                path.lineTo(0f, -r * 0.65f)
                path.lineTo(r * 0.35f, r * 0.05f)
                path.lineTo(r * 0.9f, -r * 0.45f)
                path.lineTo(r * 0.85f, r * 0.55f)
                path.close()
            }
            "flame" -> {
                path.moveTo(0f, -r)
                path.cubicTo(r * 0.85f, -r * 0.25f, r * 0.85f, r * 0.75f, 0f, r * 0.9f)
                path.cubicTo(-r * 0.85f, r * 0.75f, -r * 0.85f, -r * 0.25f, 0f, -r)
                path.close()
            }
            "arrow" -> {
                path.moveTo(-r, -r * 0.32f)
                path.lineTo(r * 0.1f, -r * 0.32f)
                path.lineTo(r * 0.1f, -r * 0.78f)
                path.lineTo(r, 0f)
                path.lineTo(r * 0.1f, r * 0.78f)
                path.lineTo(r * 0.1f, r * 0.32f)
                path.lineTo(-r, r * 0.32f)
                path.close()
            }
            else -> {
                path.addCircle(0f, 0f, r * 0.82f, Path.Direction.CW)
            }
        }

        if (layer.style.glowEnabled) {
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = applyAlpha(layer.style.glowColorHex.toInt(), layer.style.glowIntensity * alphaFactor)
                maskFilter = BlurMaskFilter(layer.style.glowRadius.coerceIn(4f, 44f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawPath(path, gp)
        }

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = applyAlpha(color, alphaFactor)
            if (layer.style.shadowEnabled) {
                setShadowLayer(
                    layer.style.shadowBlur.coerceAtLeast(1f),
                    0f,
                    layer.style.shadowDistance,
                    applyAlpha(layer.style.shadowColorHex.toInt(), layer.style.shadowOpacity * alphaFactor)
                )
            }
        }
        canvas.drawPath(path, fill)

        if (layer.style.borderEnabled) {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.style.borderWidthDp.coerceIn(1f, 16f) * (min(w, h) / 480f)
                strokeJoin = Paint.Join.ROUND
                this.color = applyAlpha(layer.style.borderColorHex.toInt(), alphaFactor)
            }
            canvas.drawPath(path, stroke)
        }
    }

    private fun drawDrawingLayer(
        canvas: Canvas,
        layer: EditorLayer,
        alphaFactor: Float,
        scaleFactor: Float,
        rotDeg: Float,
        tx: Float,
        ty: Float,
        w: Int,
        h: Int
    ) {
        if (layer.strokes.isEmpty()) return
        val saveCount = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), null)
        canvas.translate(tx * w, ty * h)
        if (kotlin.math.abs(rotDeg) > 0.1f) canvas.rotate(rotDeg, w / 2f, h / 2f)
        if (kotlin.math.abs(scaleFactor - 1f) > 0.005f) canvas.scale(scaleFactor, scaleFactor, w / 2f, h / 2f)

        val baseDim = min(w, h).toFloat()
        for (stroke in layer.strokes) {
            if (stroke.points.size < 2) continue
            val strokeW = (stroke.sizeFraction * baseDim).coerceAtLeast(3f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeCap = if (stroke.brushStyle == BrushStyle.CALLIGRAPHY) Paint.Cap.SQUARE else Paint.Cap.ROUND
                strokeWidth = when (stroke.brushStyle) {
                    BrushStyle.MARKER -> strokeW * 1.65f
                    BrushStyle.CALLIGRAPHY -> strokeW * 1.35f
                    else -> strokeW
                }
                if (stroke.isEraser) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                } else {
                    val strokeAlpha = when (stroke.brushStyle) {
                        BrushStyle.MARKER -> stroke.opacity * 0.55f * alphaFactor
                        else -> stroke.opacity * alphaFactor
                    }
                    color = applyAlpha(stroke.colorHex.toInt(), strokeAlpha)
                    if (stroke.brushStyle == BrushStyle.NEON || stroke.shape == com.videomix.android.domain.DrawingShape.GLOW) {
                        maskFilter = BlurMaskFilter(strokeW * 0.9f, BlurMaskFilter.Blur.SOLID)
                    }
                }
            }
            val startX = stroke.points.first().x * w
            val startY = stroke.points.first().y * h
            val endX = stroke.points.last().x * w
            val endY = stroke.points.last().y * h
            val shape = if (stroke.isEraser) com.videomix.android.domain.DrawingShape.FREEHAND else stroke.shape

            when (shape) {
                com.videomix.android.domain.DrawingShape.FREEHAND,
                com.videomix.android.domain.DrawingShape.GLOW -> {
                    val path = Path()
                    stroke.points.forEachIndexed { idx, pt ->
                        val px = pt.x * w
                        val py = pt.y * h
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, paint)
                }
                com.videomix.android.domain.DrawingShape.LINE -> {
                    canvas.drawLine(startX, startY, endX, endY, paint)
                }
                com.videomix.android.domain.DrawingShape.ARROW -> {
                    canvas.drawLine(startX, startY, endX, endY, paint)
                    drawArrowHeadCanvas(canvas, endX, endY, startX, startY, strokeW, paint)
                }
                com.videomix.android.domain.DrawingShape.DOUBLE_ARROW -> {
                    canvas.drawLine(startX, startY, endX, endY, paint)
                    drawArrowHeadCanvas(canvas, endX, endY, startX, startY, strokeW, paint)
                    drawArrowHeadCanvas(canvas, startX, startY, endX, endY, strokeW, paint)
                }
                com.videomix.android.domain.DrawingShape.CROSS -> {
                    val left = min(startX, endX)
                    val right = kotlin.math.max(startX, endX)
                    val top = min(startY, endY)
                    val bottom = kotlin.math.max(startY, endY)
                    canvas.drawLine(left, top, right, bottom, paint)
                    canvas.drawLine(right, top, left, bottom, paint)
                }
                com.videomix.android.domain.DrawingShape.RECTANGLE -> {
                    val left = min(startX, endX)
                    val right = kotlin.math.max(startX, endX)
                    val top = min(startY, endY)
                    val bottom = kotlin.math.max(startY, endY)
                    canvas.drawRect(left, top, right, bottom, paint)
                }
            }
        }
        canvas.restoreToCount(saveCount)
    }

    private fun drawArrowHeadCanvas(
        canvas: Canvas,
        tipX: Float,
        tipY: Float,
        tailX: Float,
        tailY: Float,
        strokeW: Float,
        paint: Paint
    ) {
        val angle = kotlin.math.atan2((tipY - tailY).toDouble(), (tipX - tailX).toDouble())
        val headLen = (strokeW * 3.8f).coerceAtLeast(18f)
        val w1x = (tipX - headLen * kotlin.math.cos(angle - 0.5)).toFloat()
        val w1y = (tipY - headLen * kotlin.math.sin(angle - 0.5)).toFloat()
        val w2x = (tipX - headLen * kotlin.math.cos(angle + 0.5)).toFloat()
        val w2y = (tipY - headLen * kotlin.math.sin(angle + 0.5)).toFloat()
        canvas.drawLine(tipX, tipY, w1x, w1y, paint)
        canvas.drawLine(tipX, tipY, w2x, w2y, paint)
    }

    private fun applyAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun drawBitmapWithCropAndMask(
        canvas: Canvas,
        bmp: Bitmap,
        rect: RectF,
        imgPaint: Paint,
        crop: LayerCropSettings
    ) {
        if (!crop.isActive) {
            canvas.drawBitmap(bmp, null, rect, imgPaint)
            return
        }
        val b = crop.safeBounds()
        val cropRect = RectF(
            rect.left + b[0] * rect.width(),
            rect.top + b[1] * rect.height(),
            rect.left + b[2] * rect.width(),
            rect.top + b[3] * rect.height()
        )
        val maskPath = if (crop.maskEnabled) {
            buildAndroidMaskPath(crop.maskShape, cropRect)
        } else {
            Path().apply { addRect(cropRect, Path.Direction.CW) }
        }

        val featherPx = if (crop.maskEnabled && crop.feather > 0.01f) {
            (min(cropRect.width(), cropRect.height()) * 0.22f * crop.feather.coerceIn(0f, 1f)).coerceAtLeast(1f)
        } else 0f

        if (featherPx > 0.5f) {
            val saved = canvas.saveLayer(rect, null)
            canvas.drawBitmap(bmp, null, rect, imgPaint)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                maskFilter = BlurMaskFilter(featherPx, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawPath(maskPath, maskPaint)
            canvas.restoreToCount(saved)
        } else {
            canvas.save()
            canvas.clipPath(maskPath)
            canvas.drawBitmap(bmp, null, rect, imgPaint)
            canvas.restore()
        }
    }

    internal fun buildAndroidMaskPath(shape: LayerMaskShape, bounds: RectF): Path {
        val path = Path()
        val w = bounds.width().coerceAtLeast(1f)
        val h = bounds.height().coerceAtLeast(1f)
        val cx = bounds.left + w / 2f
        val cy = bounds.top + h / 2f
        when (shape) {
            LayerMaskShape.RECTANGLE -> path.addRect(bounds, Path.Direction.CW)
            LayerMaskShape.ROUNDED -> {
                val r = min(w, h) * 0.2f
                path.addRoundRect(bounds, r, r, Path.Direction.CW)
            }
            LayerMaskShape.CIRCLE -> {
                val radius = min(w, h) / 2f
                path.addOval(RectF(cx - radius, cy - radius, cx + radius, cy + radius), Path.Direction.CW)
            }
            LayerMaskShape.OVAL -> path.addOval(bounds, Path.Direction.CW)
            LayerMaskShape.DIAMOND -> {
                path.moveTo(cx, bounds.top)
                path.lineTo(bounds.right, cy)
                path.lineTo(cx, bounds.bottom)
                path.lineTo(bounds.left, cy)
                path.close()
            }
            LayerMaskShape.TRIANGLE -> {
                path.moveTo(cx, bounds.top)
                path.lineTo(bounds.right, bounds.bottom)
                path.lineTo(bounds.left, bounds.bottom)
                path.close()
            }
            LayerMaskShape.HEART -> {
                path.moveTo(cx, bounds.bottom - h * 0.08f)
                path.cubicTo(
                    bounds.left - w * 0.04f, bounds.top + h * 0.56f,
                    bounds.left + w * 0.06f, bounds.top + h * 0.02f,
                    cx, bounds.top + h * 0.30f
                )
                path.cubicTo(
                    bounds.right - w * 0.06f, bounds.top + h * 0.02f,
                    bounds.right + w * 0.04f, bounds.top + h * 0.56f,
                    cx, bounds.bottom - h * 0.08f
                )
                path.close()
            }
            LayerMaskShape.STAR -> {
                val outer = min(w, h) / 2f
                val inner = outer * 0.44f
                for (i in 0 until 10) {
                    val angle = Math.toRadians((-90.0 + i * 36.0))
                    val r = if (i % 2 == 0) outer else inner
                    val px = cx + (cos(angle) * r).toFloat()
                    val py = cy + (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
        }
        return path
    }
}
