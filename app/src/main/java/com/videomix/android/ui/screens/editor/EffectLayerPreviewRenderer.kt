package com.videomix.android.ui.screens.editor

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EffectLayerBox
import com.videomix.android.domain.EffectLayerSpecs
import com.videomix.android.domain.LayerMaskShape
import com.videomix.android.domain.computeSingleFingerHandleTransform
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.l10n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates a real pixel-processed preview bitmap strictly for the region covered by an FX Layer.
 * Matches the GLSL shader semantics inside LocalizedEffectLayerGlEffect so live preview accurately
 * reflects block size (5..20), blur strength (2..30), color invert, sepia, posterize, etc.
 */
internal fun renderLocalizedEffectBitmap(
    sourceFrame: Bitmap,
    layer: EditorLayer,
    box: EffectLayerBox,
    canvasW: Float,
    canvasH: Float
): Bitmap? {
    val fx = layer.style.visualEffect ?: return null
    if (sourceFrame.isRecycled || sourceFrame.width < 4 || sourceFrame.height < 4) return null
    val safeCW = canvasW.coerceAtLeast(1f)
    val safeCH = canvasH.coerceAtLeast(1f)
    val outW = (box.width * 0.65f).roundToInt().coerceIn(32, 320)
    val outH = (box.height * 0.65f).roundToInt().coerceIn(32, 320)

    return runCatching {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)

        // Extract the exact source frame sub-rectangle corresponding to the FX box
        val halfW = box.width * 0.5f
        val halfH = box.height * 0.5f
        val srcLeftNorm = ((box.centerX - halfW) / safeCW).coerceIn(0f, 0.99f)
        val srcTopNorm = ((box.centerY - halfH) / safeCH).coerceIn(0f, 0.99f)
        val srcRightNorm = ((box.centerX + halfW) / safeCW).coerceIn(srcLeftNorm + 0.01f, 1f)
        val srcBottomNorm = ((box.centerY + halfH) / safeCH).coerceIn(srcTopNorm + 0.01f, 1f)

        val srcRect = AndroidRect(
            (srcLeftNorm * sourceFrame.width).roundToInt().coerceIn(0, sourceFrame.width - 1),
            (srcTopNorm * sourceFrame.height).roundToInt().coerceIn(0, sourceFrame.height - 1),
            (srcRightNorm * sourceFrame.width).roundToInt().coerceIn(1, sourceFrame.width),
            (srcBottomNorm * sourceFrame.height).roundToInt().coerceIn(1, sourceFrame.height)
        )
        if (srcRect.right <= srcRect.left) srcRect.right = (srcRect.left + 1).coerceAtMost(sourceFrame.width)
        if (srcRect.bottom <= srcRect.top) srcRect.bottom = (srcRect.top + 1).coerceAtMost(sourceFrame.height)

        val dstRect = AndroidRect(0, 0, outW, outH)

        when (fx) {
            EditorEffect.PIXELATE -> {
                val blockSize = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLOCK_SIZE, 10f).coerceIn(5f, 20f)
                val cellPx = EffectLayerSpecs.mosaicCellPx(blockSize, safeCW).coerceAtLeast(3f)
                val cols = (box.width / cellPx).roundToInt().coerceIn(3, 64)
                val rows = (box.height / cellPx).roundToInt().coerceIn(3, 64)
                val tiny = Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888)
                AndroidCanvas(tiny).drawBitmap(sourceFrame, srcRect, AndroidRect(0, 0, cols, rows), Paint(Paint.FILTER_BITMAP_FLAG))
                val nearestPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
                c.drawBitmap(tiny, null, dstRect, nearestPaint)
                tiny.recycle()
            }
            EditorEffect.BLUR, EditorEffect.ZOOM_BLUR -> {
                val radius = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLUR_RADIUS, 14f).coerceIn(2f, 30f)
                val downFactor = (1f + (radius / 30f) * 14f).coerceIn(2f, 16f)
                val tinyW = (outW / downFactor).roundToInt().coerceIn(4, 96)
                val tinyH = (outH / downFactor).roundToInt().coerceIn(4, 96)
                val tiny1 = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
                val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                AndroidCanvas(tiny1).drawBitmap(sourceFrame, srcRect, AndroidRect(0, 0, tinyW, tinyH), smooth)
                // Second soft bilinear pass removes grid artifacts for smooth Gaussian look
                val midW = (tinyW * 2).coerceIn(8, 160)
                val midH = (tinyH * 2).coerceIn(8, 160)
                val tiny2 = Bitmap.createScaledBitmap(tiny1, midW, midH, true)
                c.drawBitmap(tiny2, null, dstRect, smooth)
                if (tiny2 !== tiny1) tiny2.recycle()
                tiny1.recycle()
            }
            EditorEffect.COLOR_INVERT -> {
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                -1f, 0f, 0f, 0f, 255f,
                                0f, -1f, 0f, 0f, 255f,
                                0f, 0f, -1f, 0f, 255f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
                c.drawBitmap(sourceFrame, srcRect, dstRect, p)
            }
            EditorEffect.SEPIA -> {
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                0.393f, 0.769f, 0.189f, 0f, 0f,
                                0.349f, 0.686f, 0.168f, 0f, 0f,
                                0.272f, 0.534f, 0.131f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
                c.drawBitmap(sourceFrame, srcRect, dstRect, p)
            }
            EditorEffect.COLOR_ISOLATION, EditorEffect.SKETCH, EditorEffect.EMBOSS -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(cm)
                }
                c.drawBitmap(sourceFrame, srcRect, dstRect, p)
            }
            EditorEffect.POSTERIZE -> {
                val levels = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_LEVELS, 4f).coerceIn(2f, 12f)
                val base = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                AndroidCanvas(base).drawBitmap(sourceFrame, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                val px = IntArray(outW * outH)
                base.getPixels(px, 0, outW, 0, 0, outW, outH)
                val step = 255f / (levels - 1f).coerceAtLeast(1f)
                for (i in px.indices) {
                    val col = px[i]
                    val r = (((AndroidColor.red(col) / step).roundToInt() * step).roundToInt()).coerceIn(0, 255)
                    val g = (((AndroidColor.green(col) / step).roundToInt() * step).roundToInt()).coerceIn(0, 255)
                    val b = (((AndroidColor.blue(col) / step).roundToInt() * step).roundToInt()).coerceIn(0, 255)
                    px[i] = AndroidColor.argb(255, r, g, b)
                }
                out.setPixels(px, 0, outW, 0, 0, outW, outH)
                base.recycle()
            }
            EditorEffect.SOLARIZE -> {
                val thresh = (EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_THRESHOLD, 0.5f).coerceIn(0.1f, 0.9f) * 255f).toInt()
                val base = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                AndroidCanvas(base).drawBitmap(sourceFrame, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                val px = IntArray(outW * outH)
                base.getPixels(px, 0, outW, 0, 0, outW, outH)
                for (i in px.indices) {
                    val col = px[i]
                    val r = AndroidColor.red(col)
                    val g = AndroidColor.green(col)
                    val b = AndroidColor.blue(col)
                    val luma = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
                    px[i] = if (luma > thresh) AndroidColor.argb(255, 255 - r, 255 - g, 255 - b) else col
                }
                out.setPixels(px, 0, outW, 0, 0, outW, outH)
                base.recycle()
            }
            else -> {
                c.drawBitmap(sourceFrame, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        out
    }.getOrNull()
}

/**
 * Renders an independent FX Layer strictly inside its transformed bounding box with:
 * - Real localized effect preview (Mosaic blockSize 5..20, Blur strength 2..30, Invert, Sepia, etc.)
 * - Shape mask clipping matching export (Rectangle, Rounded, Circle, Oval, Heart, Star, Diamond, Triangle)
 * - Dashed white bounding box when selected, matching the reference screenshots
 * - Drag-to-move body (disabled if pinned/locked)
 * - Top-right circular Rotate handle (48dp touch target)
 * - Bottom-right circular Resize/Scale handle (48dp touch target)
 */
@Composable
fun LocalizedEffectLayerOverlay(
    layer: EditorLayer,
    box: EffectLayerBox,
    alphaFactor: Float,
    isSelected: Boolean,
    previewFrameBitmap: Bitmap?,
    containerW: Float,
    containerH: Float,
    onSelectLayer: (String) -> Unit,
    onMoveLayer: (id: String, nextX: Float, nextY: Float) -> Unit,
    onTransformLayer: (id: String, nextScale: Float, nextRotation: Float) -> Unit
) {
    val fx = layer.style.visualEffect ?: return
    val density = LocalDensity.current
    val intensity = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_INTENSITY, layer.style.effectIntensity).coerceIn(0.05f, 1f)
    val blockSize = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLOCK_SIZE, 10f).coerceIn(5f, 20f)
    val blurRadius = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_BLUR_RADIUS, 14f).coerceIn(2f, 30f)
    val paramScale = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_SCALE, layer.style.effectScale).coerceIn(0.1f, 1f)
    val levels = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_LEVELS, 4f).coerceIn(2f, 12f)
    val threshold = EffectLayerSpecs.resolveParam(layer, EffectLayerSpecs.PARAM_THRESHOLD, 0.5f).coerceIn(0.1f, 0.9f)
    val accentColor = Color(layer.style.effectColorHex)

    val clipShape = remember(layer.effectShape) {
        GenericShape { size, _ ->
            val rect = Rect(0f, 0f, size.width, size.height)
            if (layer.effectShape == LayerMaskShape.RECTANGLE) {
                addRect(rect)
            } else {
                addPath(buildComposeMaskPath(layer.effectShape, rect))
            }
        }
    }

    val processedBmp = remember(
        previewFrameBitmap,
        fx,
        blockSize.roundToInt(),
        blurRadius.roundToInt(),
        levels.roundToInt(),
        (threshold * 20f).roundToInt(),
        (box.centerX / 6f).roundToInt(),
        (box.centerY / 6f).roundToInt(),
        (box.width / 8f).roundToInt(),
        (box.height / 8f).roundToInt()
    ) {
        val src = previewFrameBitmap
        if (src != null && !src.isRecycled) {
            renderLocalizedEffectBitmap(src, layer, box, containerW, containerH)
        } else null
    }

    val canInteract = !layer.locked && !layer.isPinned
    val latestLayerX by rememberUpdatedState(layer.x)
    val latestLayerY by rememberUpdatedState(layer.y)
    val latestContainerW by rememberUpdatedState(containerW)
    val latestContainerH by rememberUpdatedState(containerH)
    val latestOnSelect by rememberUpdatedState(onSelectLayer)
    val latestOnMove by rememberUpdatedState(onMoveLayer)
    val latestOnTransform by rememberUpdatedState(onTransformLayer)
    val latestScale by rememberUpdatedState(layer.scale)
    val latestRot by rememberUpdatedState(box.rotationDeg)
    val latestCenterX by rememberUpdatedState(box.centerX)
    val latestCenterY by rememberUpdatedState(box.centerY)

    val bodyDragMod = if (canInteract) {
        Modifier.pointerInput(layer.id, canInteract) {
            var dx = 0f
            var dy = 0f
            detectDragGestures(
                onDragStart = {
                    dx = latestLayerX
                    dy = latestLayerY
                    latestOnSelect(layer.id)
                }
            ) { change, drag ->
                change.consume()
                val cw = latestContainerW.coerceAtLeast(1f)
                val ch = latestContainerH.coerceAtLeast(1f)
                dx = (dx + drag.x / cw).coerceIn(0.05f, 0.95f)
                dy = (dy + drag.y / ch).coerceIn(0.05f, 0.95f)
                latestOnMove(layer.id, dx, dy)
            }
        }
    } else {
        Modifier.pointerInput(layer.id) {
            detectDragGestures(onDragStart = { latestOnSelect(layer.id) }) { _, _ -> }
        }
    }

    val boxWDp = with(density) { box.width.toDp() }
    val boxHDp = with(density) { box.height.toDp() }

    // Clipped localized FX region
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (box.centerX - box.width * 0.5f).roundToInt(),
                    (box.centerY - box.height * 0.5f).roundToInt()
                )
            }
            .size(width = boxWDp, height = boxHDp)
            .graphicsLayer {
                rotationZ = box.rotationDeg
                alpha = alphaFactor.coerceIn(0f, 1f)
            }
            .clip(clipShape)
            .then(bodyDragMod)
            .applyComposeBlendMode(layer.blendMode)
            .testTag("fx_layer_box_${layer.id}")
    ) {
        val usesBitmapProcess = fx == EditorEffect.PIXELATE ||
            fx == EditorEffect.BLUR ||
            fx == EditorEffect.ZOOM_BLUR ||
            fx == EditorEffect.COLOR_INVERT ||
            fx == EditorEffect.SEPIA ||
            fx == EditorEffect.COLOR_ISOLATION ||
            fx == EditorEffect.SKETCH ||
            fx == EditorEffect.EMBOSS ||
            fx == EditorEffect.POSTERIZE ||
            fx == EditorEffect.SOLARIZE

        if (usesBitmapProcess && processedBmp != null && !processedBmp.isRecycled) {
            Image(
                bitmap = processedBmp.asImageBitmap(),
                contentDescription = layer.name,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Crisp localized visual indicator when frame bitmap is unavailable or for procedural shaders
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (fx) {
                    EditorEffect.PIXELATE -> {
                        val cell = EffectLayerSpecs.mosaicCellPx(blockSize, containerW).coerceAtLeast(6f)
                        val cols = (size.width / cell).toInt().coerceAtLeast(2)
                        val rows = (size.height / cell).toInt().coerceAtLeast(2)
                        val cw = size.width / cols
                        val ch = size.height / rows
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val shade = if ((r + c) % 2 == 0) Color.White else Color.Black
                                drawRect(
                                    color = shade.copy(alpha = 0.24f),
                                    topLeft = Offset(c * cw, r * ch),
                                    size = Size(cw, ch)
                                )
                            }
                        }
                    }
                    EditorEffect.BLUR, EditorEffect.ZOOM_BLUR -> {
                        drawRect(Color.White.copy(alpha = (0.14f + (blurRadius / 30f) * 0.22f)))
                    }
                    EditorEffect.VIGNETTE, EditorEffect.SHAPE_MASK -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                0f to Color.Transparent,
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.85f * intensity)
                            )
                        )
                    }
                    EditorEffect.LINEAR_MASK -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.8f * intensity),
                                0.3f to Color.Transparent,
                                0.7f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.8f * intensity)
                            )
                        )
                    }
                    EditorEffect.GLOW -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.45f * intensity), Color.Transparent)
                            )
                        )
                    }
                    EditorEffect.VHS, EditorEffect.SLICE -> {
                        var y = 0f
                        val step = (6f + (1f - paramScale) * 10f).coerceIn(4f, 18f)
                        while (y < size.height) {
                            drawLine(Color.Black.copy(alpha = 0.32f * intensity), Offset(0f, y), Offset(size.width, y), 2f)
                            y += step
                        }
                    }
                    EditorEffect.HALFTONE -> {
                        val step = (10f + paramScale * 14f).coerceIn(8f, 26f)
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(accentColor.copy(alpha = 0.4f * intensity), step * 0.26f, Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    EditorEffect.CROSSHATCH -> {
                        val step = (10f + paramScale * 16f).coerceIn(8f, 28f)
                        var d = -size.height
                        while (d < size.width + size.height) {
                            drawLine(Color.White.copy(alpha = 0.35f * intensity), Offset(d, 0f), Offset(d + size.height, size.height), 1.5f)
                            d += step
                        }
                    }
                    EditorEffect.LIGHT_FLASH, EditorEffect.FADE -> {
                        drawRect(Color.White.copy(alpha = 0.32f * intensity))
                    }
                    EditorEffect.GOOD_VIBES -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF00E5FF).copy(alpha = 0.3f * intensity), Color(0xFFFF4081).copy(alpha = 0.3f * intensity))
                            )
                        )
                    }
                    EditorEffect.OUTLINE -> {
                        drawRect(color = accentColor.copy(alpha = 0.85f * intensity), style = Stroke(width = 4f + paramScale * 6f))
                    }
                    EditorEffect.MAGNIFIER -> {
                        drawCircle(Color.White.copy(alpha = 0.14f), radius = size.minDimension * 0.42f)
                        drawCircle(Color.White.copy(alpha = 0.7f), radius = size.minDimension * 0.42f, style = Stroke(3f))
                    }
                    else -> {
                        drawRect(accentColor.copy(alpha = 0.18f * intensity))
                    }
                }
            }
        }
    }

    // Crisp dashed white bounding box + corner Rotate & Resize handles matching screenshots
    if (isSelected) {
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
        Canvas(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (box.centerX - box.width * 0.5f).roundToInt(),
                        (box.centerY - box.height * 0.5f).roundToInt()
                    )
                }
                .size(width = boxWDp, height = boxHDp)
                .graphicsLayer { rotationZ = box.rotationDeg }
        ) {
            drawRect(
                color = Color.White.copy(alpha = if (layer.isPinned) 0.55f else 0.96f),
                style = Stroke(width = 3.5f, pathEffect = dashEffect)
            )
        }

        if (canInteract) {
            val rad = Math.toRadians(box.rotationDeg.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val halfW = box.width * 0.5f
            val halfH = box.height * 0.5f
            val handleTouchPx = with(density) { 48.dp.toPx() }

            // Top-Right corner: Rotate Handle
            val rotCornerX = box.centerX + (halfW * cosR - (-halfH) * sinR)
            val rotCornerY = box.centerY + (halfW * sinR + (-halfH) * cosR)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (rotCornerX - handleTouchPx * 0.5f).roundToInt(),
                            (rotCornerY - handleTouchPx * 0.5f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .pointerInput(layer.id) {
                        var px = 0f
                        var py = 0f
                        var curRot = 0f
                        detectDragGestures(
                            onDragStart = { start ->
                                px = rotCornerX - handleTouchPx * 0.5f + start.x
                                py = rotCornerY - handleTouchPx * 0.5f + start.y
                                curRot = latestRot
                                latestOnSelect(layer.id)
                            }
                        ) { change, drag ->
                            change.consume()
                            val nx = px + drag.x
                            val ny = py + drag.y
                            val next = computeSingleFingerHandleTransform(
                                centerX = latestCenterX,
                                centerY = latestCenterY,
                                prevPointerX = px,
                                prevPointerY = py,
                                nextPointerX = nx,
                                nextPointerY = ny,
                                currentScale = latestScale,
                                currentRotationDeg = curRot,
                                updateScale = false,
                                updateRotation = true
                            )
                            px = nx
                            py = ny
                            curRot = next.rotationDeg
                            latestOnTransform(layer.id, latestScale, curRot)
                        }
                    }
                    .testTag("fx_rotate_handle_${layer.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Rotate,
                        contentDescription = tr("تدوير التأثير", "Rotate effect"),
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Bottom-Right corner: Resize / Scale Handle
            val scaleCornerX = box.centerX + (halfW * cosR - halfH * sinR)
            val scaleCornerY = box.centerY + (halfW * sinR + halfH * cosR)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (scaleCornerX - handleTouchPx * 0.5f).roundToInt(),
                            (scaleCornerY - handleTouchPx * 0.5f).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .pointerInput(layer.id) {
                        var px = 0f
                        var py = 0f
                        var curScale = 1f
                        detectDragGestures(
                            onDragStart = { start ->
                                px = scaleCornerX - handleTouchPx * 0.5f + start.x
                                py = scaleCornerY - handleTouchPx * 0.5f + start.y
                                curScale = latestScale
                                latestOnSelect(layer.id)
                            }
                        ) { change, drag ->
                            change.consume()
                            val nx = px + drag.x
                            val ny = py + drag.y
                            val next = computeSingleFingerHandleTransform(
                                centerX = latestCenterX,
                                centerY = latestCenterY,
                                prevPointerX = px,
                                prevPointerY = py,
                                nextPointerX = nx,
                                nextPointerY = ny,
                                currentScale = curScale,
                                currentRotationDeg = latestRot,
                                updateScale = true,
                                updateRotation = false
                            )
                            px = nx
                            py = ny
                            curScale = next.scale
                            latestOnTransform(layer.id, curScale, latestRot)
                        }
                    }
                    .testTag("fx_resize_handle_${layer.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.ZoomIn,
                        contentDescription = tr("تحجيم التأثير", "Resize effect"),
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else if (layer.isPinned) {
            // Subtle pin badge when pinned
            val pinCornerX = box.centerX + (box.width * 0.5f)
            val pinCornerY = box.centerY - (box.height * 0.5f)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pinCornerX - 14.dp.toPx()).roundToInt(),
                            (pinCornerY - 14.dp.toPx()).roundToInt()
                        )
                    }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = VmIcons.Lock,
                    contentDescription = tr("مثبّت", "Pinned"),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
