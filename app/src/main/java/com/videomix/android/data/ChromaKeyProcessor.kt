package com.videomix.android.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.videomix.android.domain.ChromaKeySettings
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Shared YCbCr Chroma Key processor matching GlslEffects.ChromaKeyAndOpacityShaderProgram math.
 * Used for per-video-layer keying in both live Compose preview and final Media3 export so the
 * exported video matches the editing preview. Keeps foreground video untouched and composites
 * an optional separate background image/video underneath.
 */
object ChromaKeyProcessor {

    /**
     * Pure pixel-level YCbCr chroma keying with similarity, tolerance/threshold,
     * edge smoothing, feathering, and spill suppression. Safe to unit test on JVM.
     */
    internal fun applyChromaKeyPixels(
        srcPixels: IntArray,
        outPixels: IntArray,
        settings: ChromaKeySettings
    ) {
        val count = minOf(srcPixels.size, outPixels.size)
        if (!settings.enabled) {
            System.arraycopy(srcPixels, 0, outPixels, 0, count)
            return
        }

        val keyHex = settings.keyColorHex.toInt()
        val keyR = ((keyHex ushr 16) and 0xFF) / 255f
        val keyG = ((keyHex ushr 8) and 0xFF) / 255f
        val keyB = (keyHex and 0xFF) / 255f
        val keyCb = -0.168736f * keyR - 0.331264f * keyG + 0.5f * keyB
        val keyCr = 0.5f * keyR - 0.418688f * keyG - 0.081312f * keyB

        val edge0 = (settings.similarity + settings.tolerance * 0.5f).coerceIn(0.05f, 0.90f)
        val featherSpan = (settings.smoothness + settings.feathering * 0.5f).coerceIn(0.01f, 0.60f)
        val edge1 = (edge0 + featherSpan).coerceAtLeast(edge0 + 0.01f)
        val invSpan = 1f / (edge1 - edge0)
        val spill = settings.spillSuppression.coerceIn(0f, 1f)
        val isGreenDominant = keyG >= keyB
        val detailGamma = 2f.pow((0.5f - settings.detailCurve.coerceIn(0f, 1f)) * 2.2f)
        val showMask = settings.showMask

        for (i in 0 until count) {
            val argb = srcPixels[i]
            val srcA = (argb ushr 24) and 0xFF
            if (srcA == 0) {
                outPixels[i] = if (showMask) (0xFF shl 24) else 0
                continue
            }
            var r = ((argb ushr 16) and 0xFF) / 255f
            var g = ((argb ushr 8) and 0xFF) / 255f
            var b = (argb and 0xFF) / 255f

            val cb = -0.168736f * r - 0.331264f * g + 0.5f * b
            val cr = 0.5f * r - 0.418688f * g - 0.081312f * b
            val dCb = cb - keyCb
            val dCr = cr - keyCr
            val dist = sqrt(dCb * dCb + dCr * dCr)

            // Smoothstep(edge0, edge1, dist) shaped by detailCurve gamma
            val t = ((dist - edge0) * invSpan).coerceIn(0f, 1f)
            val baseMask = t * t * (3f - 2f * t)
            val mask = baseMask.coerceIn(0f, 1f).pow(detailGamma).coerceIn(0f, 1f)

            if (showMask) {
                val m = (mask * 255f).roundToInt().coerceIn(0, 255)
                outPixels[i] = (0xFF shl 24) or (m shl 16) or (m shl 8) or m
                continue
            }

            // Edge spill suppression reduces reflected green/blue tint near transparent boundary
            if (spill > 0.005f && mask < 0.995f) {
                val edgeFactor = (1f - mask) * spill
                if (isGreenDominant) {
                    val maxRb = max(r, b)
                    if (g > maxRb) g += (maxRb - g) * edgeFactor
                } else {
                    val maxRg = max(r, g)
                    if (b > maxRg) b += (maxRg - b) * edgeFactor
                }
            }

            val outA = ((srcA / 255f) * mask * 255f).roundToInt().coerceIn(0, 255)
            val outR = (r * 255f).roundToInt().coerceIn(0, 255)
            val outG = (g * 255f).roundToInt().coerceIn(0, 255)
            val outB = (b * 255f).roundToInt().coerceIn(0, 255)
            outPixels[i] = (outA shl 24) or (outR shl 16) or (outG shl 8) or outB
        }
    }

    /**
     * Produces a keyed Bitmap (with optional separate background Bitmap composited behind it).
     * Safely guards against OOM by returning the original frame on allocation failure.
     */
    fun applyChromaKeyToBitmap(
        foreground: Bitmap,
        background: Bitmap?,
        settings: ChromaKeySettings
    ): Bitmap {
        if (!settings.enabled || foreground.isRecycled) return foreground
        val w = foreground.width
        val h = foreground.height
        if (w <= 0 || h <= 0) return foreground

        return try {
            val total = w * h
            val srcPixels = IntArray(total)
            val outPixels = IntArray(total)
            foreground.getPixels(srcPixels, 0, w, 0, 0, w, h)
            applyChromaKeyPixels(srcPixels, outPixels, settings)

            val keyedFg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            keyedFg.setPixels(outPixels, 0, w, 0, 0, w, h)

            if (background != null && !background.isRecycled) {
                val composited = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(composited)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(background, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
                canvas.drawBitmap(keyedFg, 0f, 0f, paint)
                keyedFg.recycle()
                composited
            } else {
                keyedFg
            }
        } catch (_: OutOfMemoryError) {
            foreground
        } catch (_: Exception) {
            foreground
        }
    }

    fun settingsHash(settings: ChromaKeySettings): Int {
        var h = if (settings.enabled) 1 else 0
        h = 31 * h + settings.keyColorHex.hashCode()
        h = 31 * h + (settings.similarity * 100f).roundToInt()
        h = 31 * h + (settings.tolerance * 100f).roundToInt()
        h = 31 * h + (settings.smoothness * 100f).roundToInt()
        h = 31 * h + (settings.feathering * 100f).roundToInt()
        h = 31 * h + (settings.spillSuppression * 100f).roundToInt()
        h = 31 * h + (settings.detailCurve * 100f).roundToInt()
        h = 31 * h + (if (settings.showMask) 1 else 0)
        h = 31 * h + (settings.backgroundImageUri?.hashCode() ?: 0)
        h = 31 * h + (settings.backgroundVideoUri?.hashCode() ?: 0)
        return h
    }

    fun isGreenKey(hex: Long): Boolean {
        val c = hex.toInt()
        return Color.green(c) >= Color.blue(c)
    }
}
