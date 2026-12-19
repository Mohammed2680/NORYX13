package com.example.videomix.ui.screens.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videomix.data.AnimatedStickerStore
import com.example.videomix.data.FontManager
import com.example.videomix.data.ImportedFontRecord
import com.example.videomix.data.OverlayRenderer
import com.example.videomix.data.VideoFrameSampler
import com.example.videomix.domain.AnimatedStickerType
import com.example.videomix.domain.BrushStyle
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorLayer
import com.example.videomix.domain.LayerDrawingStroke
import com.example.videomix.domain.LayerStrokePoint
import com.example.videomix.domain.LayerType
import com.example.videomix.domain.TextAlignMode
import com.example.videomix.domain.sampleLayerAnimation
import com.example.videomix.domain.sliceByTypewriterProgress
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.l10n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EditorPreviewLayersOverlay(
    layers: List<EditorLayer>,
    selectedLayerId: String?,
    importedFonts: List<ImportedFontRecord>,
    currentTimelineMs: Long,
    containerW: Float,
    containerH: Float,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    onSelectLayer: (String) -> Unit,
    onMoveLayer: (id: String, nextX: Float, nextY: Float) -> Unit,
    onCommitStroke: (LayerDrawingStroke) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activeLayers = remember(layers, currentTimelineMs) {
        layers
            .filter { it.visible && currentTimelineMs in it.startMs..it.endMs }
            .sortedBy { it.zIndex }
    }

    val liveStrokePoints = remember { mutableStateListOf<LayerStrokePoint>() }

    Box(modifier = Modifier.fillMaxSize()) {
        for (layer in activeLayers) {
            val sample = sampleLayerAnimation(layer, currentTimelineMs)
            if (sample.alpha <= 0.01f) continue

            if (layer.type == LayerType.EFFECT) {
                EffectLayerPreview(layer, sample.alpha)
                continue
            }

            if (layer.type == LayerType.DRAWING) {
                DrawingLayerPreview(
                    strokes = layer.strokes,
                    liveStroke = if (drawingModeActive && layer.id == selectedLayerId && liveStrokePoints.size >= 2) {
                        LayerDrawingStroke(
                            points = liveStrokePoints.toList(),
                            colorHex = activeBrushColorHex,
                            sizeFraction = activeBrushSize,
                            opacity = activeBrushOpacity,
                            brushStyle = activeBrushStyle,
                            isEraser = activeEraser
                        )
                    } else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = sample.alpha
                            translationX = sample.offsetX * containerW
                            translationY = sample.offsetY * containerH
                            scaleX = sample.scale
                            scaleY = sample.scale
                            rotationZ = sample.rotation
                        }
                )
                continue
            }

            val isSelected = layer.id == selectedLayerId && !drawingModeActive
            val centerX = (layer.x + sample.offsetX) * containerW
            val centerY = (layer.y + sample.offsetY) * containerH
            val totalScale = (layer.scale * sample.scale).coerceIn(0.08f, 4.0f)
            val totalRot = layer.rotation + sample.rotation

            val dragModifier = if (!layer.locked && !drawingModeActive) {
                Modifier.pointerInput(layer.id, layer.x, layer.y, containerW, containerH) {
                    detectDragGestures(
                        onDragStart = { onSelectLayer(layer.id) }
                    ) { change, drag ->
                        change.consume()
                        val nx = (layer.x + drag.x / containerW).coerceIn(0.05f, 0.95f)
                        val ny = (layer.y + drag.y / containerH).coerceIn(0.05f, 0.95f)
                        onMoveLayer(layer.id, nx, ny)
                    }
                }
            } else Modifier

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            (centerX - containerW * 0.25f).roundToInt(),
                            (centerY - containerH * 0.14f).roundToInt()
                        )
                    }
                    .size(
                        width = with(density) { (containerW * 0.5f).toDp() },
                        height = with(density) { (containerH * 0.28f).toDp() }
                    )
                    .graphicsLayer {
                        alpha = sample.alpha
                        scaleX = totalScale
                        scaleY = totalScale
                        rotationZ = totalRot
                    }
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                RoundedCornerShape(6.dp)
                            )
                        } else Modifier
                    )
                    .then(dragModifier),
                contentAlignment = Alignment.Center
            ) {
                when (layer.type) {
                    LayerType.TEXT -> {
                        val resolved = remember(layer.fontRef, importedFonts) {
                            FontManager.resolve(context, layer.fontRef, importedFonts)
                        }
                        val shownText = sliceByTypewriterProgress(layer.text, sample.typewriterProgress)
                        val align = when (layer.textAlign) {
                            TextAlignMode.START -> TextAlign.Start
                            TextAlignMode.END -> TextAlign.End
                            TextAlignMode.CENTER -> TextAlign.Center
                        }
                        val shadow = if (layer.style.shadowEnabled) {
                            Shadow(
                                color = Color(layer.style.shadowColorHex).copy(alpha = layer.style.shadowOpacity),
                                offset = Offset(0f, layer.style.shadowDistance * 0.5f),
                                blurRadius = layer.style.shadowBlur.coerceAtLeast(1f)
                            )
                        } else if (layer.style.glowEnabled) {
                            Shadow(
                                color = Color(layer.style.glowColorHex).copy(alpha = layer.style.glowIntensity),
                                offset = Offset.Zero,
                                blurRadius = layer.style.glowRadius.coerceAtLeast(4f)
                            )
                        } else null
                        val bg = Color(layer.textBgColorHex)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .then(
                                    if (layer.style.borderEnabled) {
                                        Modifier.border(
                                            (layer.style.borderWidthDp * 0.5f).coerceIn(1f, 5f).dp,
                                            Color(layer.style.borderColorHex),
                                            RoundedCornerShape(6.dp)
                                        )
                                    } else Modifier
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = shownText,
                                fontFamily = resolved.fontFamily,
                                fontWeight = if (layer.style.bold) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 16.sp,
                                lineHeight = (16f * layer.lineSpacing.coerceIn(0.8f, 2.2f)).sp,
                                letterSpacing = (layer.letterSpacing * 6f).sp,
                                color = Color(layer.textColorHex),
                                textAlign = align,
                                style = MaterialTheme.typography.bodyMedium.copy(shadow = shadow),
                                maxLines = 3
                            )
                        }
                    }

                    LayerType.IMAGE -> {
                        var bmp by remember(layer.mediaUri) { mutableStateOf<Bitmap?>(null) }
                        LaunchedEffect(layer.mediaUri) {
                            bmp = layer.mediaUri?.let { uriStr ->
                                withContext(Dispatchers.IO) {
                                    OverlayRenderer.decodeScaledBitmap(context, Uri.parse(uriStr), 420)
                                }
                            }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp!!.asImageBitmap(),
                                contentDescription = layer.name,
                                modifier = Modifier
                                    .size(with(density) { (min(containerW, containerH) * 0.36f).toDp() })
                                    .then(
                                        if (layer.style.borderEnabled) {
                                            Modifier.border(
                                                (layer.style.borderWidthDp * 0.5f).dp,
                                                Color(layer.style.borderColorHex),
                                                RoundedCornerShape(4.dp)
                                            )
                                        } else Modifier
                                    )
                            )
                        }
                    }

                    LayerType.VIDEO -> {
                        val uriStr = layer.mediaUri
                        if (!uriStr.isNullOrBlank()) {
                            val sampler = remember(layer.id, uriStr) {
                                VideoFrameSampler(context, uriStr, maxDimension = 420, cacheCapacity = 4)
                            }
                            DisposableEffect(sampler) {
                                onDispose { sampler.release() }
                            }
                            val sourceMs = layer.videoSourceTimeMs(currentTimelineMs)
                            val bucket = sourceMs / 40L
                            var frameBmp by remember(layer.id, uriStr) { mutableStateOf<Bitmap?>(null) }
                            LaunchedEffect(sampler, bucket) {
                                frameBmp = withContext(Dispatchers.IO) {
                                    sampler.frameAt(sourceMs, loop = false, exactScrub = false)
                                }
                            }
                            if (frameBmp != null && !frameBmp!!.isRecycled) {
                                Image(
                                    bitmap = frameBmp!!.asImageBitmap(),
                                    contentDescription = layer.name,
                                    modifier = Modifier
                                        .size(with(density) { (min(containerW, containerH) * 0.42f).toDp() })
                                        .then(
                                            if (layer.style.borderEnabled) {
                                                Modifier.border(
                                                    (layer.style.borderWidthDp * 0.5f).dp,
                                                    Color(layer.style.borderColorHex),
                                                    RoundedCornerShape(4.dp)
                                                )
                                            } else Modifier
                                        )
                                )
                            }
                        }
                    }

                    LayerType.STICKER -> {
                        val animUri = layer.animatedStickerUri
                        if (layer.animatedStickerType != AnimatedStickerType.VECTOR && !animUri.isNullOrBlank()) {
                            val localMs = (currentTimelineMs - layer.startMs).coerceAtLeast(0L)
                            val bucket = localMs / 40L
                            var stickerBmp by remember(layer.id, layer.animatedStickerType, animUri) { mutableStateOf<Bitmap?>(null) }
                            DisposableEffect(layer.id, layer.animatedStickerType, animUri) {
                                onDispose {
                                    if (layer.animatedStickerType == AnimatedStickerType.LOTTIE) {
                                        stickerBmp?.let { if (!it.isRecycled) it.recycle() }
                                    }
                                    stickerBmp = null
                                }
                            }
                            LaunchedEffect(layer.animatedStickerType, animUri, bucket, layer.animatedStickerLoop, layer.animatedStickerSpeed) {
                                val next = withContext(Dispatchers.IO) {
                                    AnimatedStickerStore.renderStickerFrame(
                                        context = context,
                                        type = layer.animatedStickerType,
                                        uriString = animUri,
                                        localMs = localMs,
                                        loop = layer.animatedStickerLoop,
                                        speed = layer.animatedStickerSpeed,
                                        targetSizePx = 240
                                    )
                                }
                                val old = stickerBmp
                                stickerBmp = next
                                if (layer.animatedStickerType == AnimatedStickerType.LOTTIE && old != null && old !== next && !old.isRecycled) {
                                    old.recycle()
                                }
                            }
                            if (stickerBmp != null && !stickerBmp!!.isRecycled) {
                                Image(
                                    bitmap = stickerBmp!!.asImageBitmap(),
                                    contentDescription = layer.name,
                                    modifier = Modifier.size(with(density) { (min(containerW, containerH) * 0.30f).toDp() })
                                )
                            }
                        } else {
                            val tint = when (layer.stickerKey) {
                                "star" -> Color(0xFFFFD166)
                                "heart" -> Color(0xFFFF5C8A)
                                "sparkle" -> Color(0xFF67E8F9)
                                "bolt" -> Color(0xFFFDE047)
                                "crown" -> Color(0xFFFBBF24)
                                "flame" -> Color(0xFFFB923C)
                                "arrow" -> Color(0xFF38BDF8)
                                "badge" -> Color(0xFF34D399)
                                else -> Color.White
                            }
                            Icon(
                                imageVector = VmIcons.forSticker(layer.stickerKey),
                                contentDescription = layer.name,
                                tint = tint,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    LayerType.LINE -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val halfLen = (containerW * layer.lineLength.coerceIn(0.1f, 1f)) / 2f
                            val strokeW = (layer.lineThickness * 0.55f).coerceAtLeast(2f)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawLine(
                                color = Color(layer.lineColorHex),
                                start = Offset(cx - halfLen, cy),
                                end = Offset(cx + halfLen, cy),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round,
                                pathEffect = if (layer.lineDashed) {
                                    PathEffect.dashPathEffect(floatArrayOf(strokeW * 3f, strokeW * 2f), 0f)
                                } else null
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }

        // Interactive Freehand Drawing Surface when drawingModeActive is true
        if (drawingModeActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(VmRadius.xs))
                    .pointerInput(
                        containerW, containerH, activeBrushStyle, activeBrushColorHex, activeBrushSize, activeBrushOpacity, activeEraser
                    ) {
                        detectDragGestures(
                            onDragStart = { start ->
                                liveStrokePoints.clear()
                                liveStrokePoints.add(
                                    LayerStrokePoint(
                                        (start.x / containerW).coerceIn(0f, 1f),
                                        (start.y / containerH).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDragEnd = {
                                if (liveStrokePoints.size >= 2) {
                                    onCommitStroke(
                                        LayerDrawingStroke(
                                            points = liveStrokePoints.toList(),
                                            colorHex = activeBrushColorHex,
                                            sizeFraction = activeBrushSize,
                                            opacity = activeBrushOpacity,
                                            brushStyle = activeBrushStyle,
                                            isEraser = activeEraser
                                        )
                                    )
                                }
                                liveStrokePoints.clear()
                            },
                            onDragCancel = {
                                liveStrokePoints.clear()
                            }
                        ) { change, _ ->
                            change.consume()
                            val pt = change.position
                            liveStrokePoints.add(
                                LayerStrokePoint(
                                    (pt.x / containerW).coerceIn(0f, 1f),
                                    (pt.y / containerH).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
            ) {
                Text(
                    text = if (activeEraser) tr("وضع الممحاة — اسحب للمسح", "Eraser mode — drag to erase")
                    else tr("ارسم بإصبعك فوق الفيديو", "Draw with your finger on preview"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun EffectLayerPreview(layer: EditorLayer, alphaFactor: Float) {
    val fx = layer.style.visualEffect ?: return
    val intensity = (layer.style.effectIntensity * alphaFactor).coerceIn(0f, 1f)
    when (fx) {
        EditorEffect.VIGNETTE -> Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = intensity * 0.68f)),
                    radius = size.maxDimension * 0.7f
                )
            )
        }
        EditorEffect.GLOW -> Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(layer.style.glowColorHex).copy(alpha = intensity * 0.35f), Color.Transparent),
                    radius = size.maxDimension * 0.65f
                )
            )
        }
        EditorEffect.FADE -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = intensity * 0.25f))
        )
        EditorEffect.VHS -> Canvas(modifier = Modifier.fillMaxSize()) {
            var y = 0f
            while (y < size.height) {
                drawLine(Color.Black.copy(alpha = 0.14f + intensity * 0.16f), Offset(0f, y), Offset(size.width, y), 1.5f)
                y += 6f
            }
        }
        EditorEffect.FILM_GRAIN -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = intensity * 0.06f))
        )
        else -> Unit
    }
}

@Composable
private fun DrawingLayerPreview(
    strokes: List<LayerDrawingStroke>,
    liveStroke: LayerDrawingStroke?,
    modifier: Modifier = Modifier
) {
    val all = if (liveStroke != null) strokes + liveStroke else strokes
    Canvas(
        modifier = modifier.graphicsLayer {
            // Offscreen buffer enables BlendMode.Clear eraser strokes to erase only this layer!
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val baseDim = min(size.width, size.height)
        for (s in all) {
            if (s.points.size < 2) continue
            val path = Path().apply {
                s.points.forEachIndexed { i, pt ->
                    val px = pt.x * size.width
                    val py = pt.y * size.height
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            val w = (s.sizeFraction * baseDim).coerceAtLeast(3f)
            val strokeW = when (s.brushStyle) {
                BrushStyle.MARKER -> w * 1.65f
                BrushStyle.CALLIGRAPHY -> w * 1.35f
                else -> w
            }
            if (s.isEraser) {
                drawPath(
                    path = path,
                    color = Color.Transparent,
                    style = Stroke(width = strokeW * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    blendMode = BlendMode.Clear
                )
            } else {
                val baseColor = Color(s.colorHex)
                if (s.brushStyle == BrushStyle.NEON) {
                    drawPath(
                        path = path,
                        color = baseColor.copy(alpha = s.opacity * 0.35f),
                        style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawPath(
                    path = path,
                    color = baseColor.copy(
                        alpha = if (s.brushStyle == BrushStyle.MARKER) s.opacity * 0.55f else s.opacity
                    ),
                    style = Stroke(
                        width = strokeW,
                        cap = if (s.brushStyle == BrushStyle.CALLIGRAPHY) StrokeCap.Square else StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
