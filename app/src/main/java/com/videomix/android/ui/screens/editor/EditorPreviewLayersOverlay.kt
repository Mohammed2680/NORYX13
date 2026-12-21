package com.videomix.android.ui.screens.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.ChromaKeyProcessor
import com.videomix.android.data.FontManager
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.data.OverlayRenderer
import com.videomix.android.data.VideoFrameSampler
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.DrawingShape
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.LayerDrawingStroke
import com.videomix.android.domain.LayerStrokePoint
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.TextAlignMode
import com.videomix.android.domain.computeSingleFingerHandleTransform
import com.videomix.android.domain.sampleLayerAnimation
import com.videomix.android.domain.sliceByTypewriterProgress
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.l10n.tr
import androidx.compose.runtime.rememberUpdatedState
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
    activeDrawingShape: DrawingShape = DrawingShape.FREEHAND,
    onSelectLayer: (String) -> Unit,
    onMoveLayer: (id: String, nextX: Float, nextY: Float) -> Unit,
    onCommitStroke: (LayerDrawingStroke) -> Unit,
    onTransformLayer: (id: String, nextScale: Float, nextRotation: Float) -> Unit = { _, _, _ -> },
    onToggleFlipLayer: (id: String) -> Unit = {}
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
                            brushStyle = if (activeDrawingShape == DrawingShape.GLOW) BrushStyle.NEON else activeBrushStyle,
                            shape = activeDrawingShape,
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
                        .applyComposeBlendMode(layer.blendMode)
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

            val flipX = if (layer.flipHorizontal) -1f else 1f
            val flipY = if (layer.flipVertical) -1f else 1f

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
                        scaleX = totalScale * flipX
                        scaleY = totalScale * flipY
                        rotationZ = totalRot
                    }
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                RoundedCornerShape(6.dp)
                            )
                        } else Modifier
                    )
                    .then(dragModifier)
                    .applyComposeBlendMode(layer.blendMode),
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
                            val bgVideoUri = layer.chromaKey.backgroundVideoUri?.takeIf { layer.chromaKey.enabled && it.isNotBlank() }
                            val bgVideoSampler = remember(layer.id, bgVideoUri) {
                                bgVideoUri?.let { VideoFrameSampler(context, it, maxDimension = 420, cacheCapacity = 4) }
                            }
                            DisposableEffect(bgVideoSampler) {
                                onDispose { bgVideoSampler?.release() }
                            }
                            val bgImageUri = layer.chromaKey.backgroundImageUri?.takeIf { layer.chromaKey.enabled && it.isNotBlank() && bgVideoUri == null }
                            var bgImageBmp by remember(bgImageUri) { mutableStateOf<Bitmap?>(null) }
                            LaunchedEffect(bgImageUri) {
                                bgImageBmp = bgImageUri?.let {
                                    withContext(Dispatchers.IO) {
                                        OverlayRenderer.decodeScaledBitmap(context, Uri.parse(it), 420)
                                    }
                                }
                            }

                            val sourceMs = layer.videoSourceTimeMs(currentTimelineMs)
                            val bucket = sourceMs / 40L
                            val ckHash = remember(layer.chromaKey) { ChromaKeyProcessor.settingsHash(layer.chromaKey) }
                            var frameBmp by remember(layer.id, uriStr) { mutableStateOf<Bitmap?>(null) }
                            DisposableEffect(layer.id, uriStr) {
                                onDispose { frameBmp = null }
                            }
                            LaunchedEffect(sampler, bgVideoSampler, bgImageBmp, bucket, ckHash) {
                                frameBmp = withContext(Dispatchers.IO) {
                                    val raw = sampler.frameAt(sourceMs, loop = false, exactScrub = false)
                                        ?: return@withContext null
                                    if (!layer.chromaKey.enabled) return@withContext raw
                                    val bg = bgVideoSampler?.frameAt(currentTimelineMs, loop = true, exactScrub = false)
                                        ?: bgImageBmp
                                    ChromaKeyProcessor.applyChromaKeyToBitmap(raw, bg, layer.chromaKey)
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

            // Visible single-finger Resize / Rotate / Flip handles positioned around selected unlocked layer
            if (isSelected && !layer.locked) {
                val latestScale by rememberUpdatedState(layer.scale)
                val latestRot by rememberUpdatedState(layer.rotation)
                val boxHalfW = containerW * 0.25f * totalScale
                val boxHalfH = containerH * 0.14f * totalScale
                val rad = Math.toRadians(totalRot.toDouble())
                val cosR = kotlin.math.cos(rad).toFloat()
                val sinR = kotlin.math.sin(rad).toFloat()
                fun cornerPx(lx: Float, ly: Float): Offset = Offset(
                    centerX + lx * cosR - ly * sinR,
                    centerY + lx * sinR + ly * cosR
                )
                val rotCorner = cornerPx(boxHalfW, -boxHalfH)
                val scaleCorner = cornerPx(boxHalfW, boxHalfH)
                val flipCorner = cornerPx(-boxHalfW, boxHalfH)
                val latestRotCorner by rememberUpdatedState(rotCorner)
                val latestScaleCorner by rememberUpdatedState(scaleCorner)
                val handleTouchPx = with(density) { 48.dp.toPx() }

                // Top-End: Single-finger Rotate handle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                (rotCorner.x - handleTouchPx / 2f).roundToInt(),
                                (rotCorner.y - handleTouchPx / 2f).roundToInt()
                            )
                        }
                        .size(48.dp)
                        .pointerInput(layer.id, centerX, centerY) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val prevX = latestRotCorner.x
                                val prevY = latestRotCorner.y
                                val nextDelta = computeSingleFingerHandleTransform(
                                    centerX = centerX,
                                    centerY = centerY,
                                    prevPointerX = prevX,
                                    prevPointerY = prevY,
                                    nextPointerX = prevX + drag.x,
                                    nextPointerY = prevY + drag.y,
                                    currentScale = latestScale,
                                    currentRotationDeg = latestRot,
                                    updateScale = false,
                                    updateRotation = true
                                )
                                onTransformLayer(layer.id, nextDelta.scale, nextDelta.rotationDeg)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            VmIcons.Rotate,
                            contentDescription = tr("تدوير الطبقة", "Rotate layer"),
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Bottom-End: Single-finger Scale / Resize handle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                (scaleCorner.x - handleTouchPx / 2f).roundToInt(),
                                (scaleCorner.y - handleTouchPx / 2f).roundToInt()
                            )
                        }
                        .size(48.dp)
                        .pointerInput(layer.id, centerX, centerY) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val prevX = latestScaleCorner.x
                                val prevY = latestScaleCorner.y
                                val nextDelta = computeSingleFingerHandleTransform(
                                    centerX = centerX,
                                    centerY = centerY,
                                    prevPointerX = prevX,
                                    prevPointerY = prevY,
                                    nextPointerX = prevX + drag.x,
                                    nextPointerY = prevY + drag.y,
                                    currentScale = latestScale,
                                    currentRotationDeg = latestRot,
                                    updateScale = true,
                                    updateRotation = false
                                )
                                onTransformLayer(layer.id, nextDelta.scale, nextDelta.rotationDeg)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            VmIcons.ZoomIn,
                            contentDescription = tr("تحجيم الطبقة", "Resize layer"),
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Bottom-Start: Quick Mirror / Flip horizontal toggle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                (flipCorner.x - handleTouchPx / 2f).roundToInt(),
                                (flipCorner.y - handleTouchPx / 2f).roundToInt()
                            )
                        }
                        .size(48.dp)
                        .clickable { onToggleFlipLayer(layer.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (layer.flipHorizontal) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            VmIcons.Flip,
                            contentDescription = tr("عكس الطبقة أفقيًا", "Flip layer horizontally"),
                            tint = if (layer.flipHorizontal) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp)
                        )
                    }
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
                        containerW, containerH, activeBrushStyle, activeBrushColorHex, activeBrushSize, activeBrushOpacity, activeEraser, activeDrawingShape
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
                                            brushStyle = if (activeDrawingShape == DrawingShape.GLOW) BrushStyle.NEON else activeBrushStyle,
                                            shape = activeDrawingShape,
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
    val blendMod = Modifier.fillMaxSize().applyComposeBlendMode(layer.blendMode)
    when (fx) {
        EditorEffect.VIGNETTE -> Canvas(modifier = blendMod) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = intensity * 0.68f)),
                    radius = size.maxDimension * 0.7f
                )
            )
        }
        EditorEffect.GLOW -> Canvas(modifier = blendMod) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(layer.style.glowColorHex).copy(alpha = intensity * 0.35f), Color.Transparent),
                    radius = size.maxDimension * 0.65f
                )
            )
        }
        EditorEffect.FADE -> Box(
            modifier = blendMod
                .background(Color.White.copy(alpha = intensity * 0.25f))
        )
        EditorEffect.VHS -> Canvas(modifier = blendMod) {
            var y = 0f
            while (y < size.height) {
                drawLine(Color.Black.copy(alpha = 0.14f + intensity * 0.16f), Offset(0f, y), Offset(size.width, y), 1.5f)
                y += 6f
            }
        }
        EditorEffect.FILM_GRAIN -> Box(
            modifier = blendMod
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
            val w = (s.sizeFraction * baseDim).coerceAtLeast(3f)
            val strokeW = when (s.brushStyle) {
                BrushStyle.MARKER -> w * 1.65f
                BrushStyle.CALLIGRAPHY -> w * 1.35f
                else -> w
            }
            val startPt = Offset(s.points.first().x * size.width, s.points.first().y * size.height)
            val endPt = Offset(s.points.last().x * size.width, s.points.last().y * size.height)
            val effectiveShape = if (s.isEraser) DrawingShape.FREEHAND else s.shape

            val strokeColor = if (s.isEraser) Color.Transparent else {
                Color(s.colorHex).copy(
                    alpha = if (s.brushStyle == BrushStyle.MARKER) s.opacity * 0.55f else s.opacity
                )
            }
            val blend = if (s.isEraser) BlendMode.Clear else BlendMode.SrcOver
            val cap = if (s.brushStyle == BrushStyle.CALLIGRAPHY) StrokeCap.Square else StrokeCap.Round
            val strokeStyle = Stroke(width = if (s.isEraser) strokeW * 1.2f else strokeW, cap = cap, join = StrokeJoin.Round)

            when (effectiveShape) {
                DrawingShape.FREEHAND, DrawingShape.GLOW -> {
                    val path = Path().apply {
                        s.points.forEachIndexed { i, pt ->
                            val px = pt.x * size.width
                            val py = pt.y * size.height
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    if (!s.isEraser && (s.brushStyle == BrushStyle.NEON || effectiveShape == DrawingShape.GLOW)) {
                        drawPath(
                            path = path,
                            color = Color(s.colorHex).copy(alpha = s.opacity * 0.35f),
                            style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(path = path, color = strokeColor, style = strokeStyle, blendMode = blend)
                }
                DrawingShape.LINE -> {
                    drawLine(color = strokeColor, start = startPt, end = endPt, strokeWidth = strokeW, cap = cap)
                }
                DrawingShape.ARROW -> {
                    drawLine(color = strokeColor, start = startPt, end = endPt, strokeWidth = strokeW, cap = cap)
                    drawArrowHeadCompose(endPt, startPt, strokeW, strokeColor)
                }
                DrawingShape.DOUBLE_ARROW -> {
                    drawLine(color = strokeColor, start = startPt, end = endPt, strokeWidth = strokeW, cap = cap)
                    drawArrowHeadCompose(endPt, startPt, strokeW, strokeColor)
                    drawArrowHeadCompose(startPt, endPt, strokeW, strokeColor)
                }
                DrawingShape.CROSS -> {
                    val left = min(startPt.x, endPt.x)
                    val right = kotlin.math.max(startPt.x, endPt.x)
                    val top = min(startPt.y, endPt.y)
                    val bottom = kotlin.math.max(startPt.y, endPt.y)
                    drawLine(strokeColor, Offset(left, top), Offset(right, bottom), strokeW, cap)
                    drawLine(strokeColor, Offset(right, top), Offset(left, bottom), strokeW, cap)
                }
                DrawingShape.RECTANGLE -> {
                    val left = min(startPt.x, endPt.x)
                    val top = min(startPt.y, endPt.y)
                    val rectW = kotlin.math.abs(endPt.x - startPt.x)
                    val rectH = kotlin.math.abs(endPt.y - startPt.y)
                    drawRect(
                        color = strokeColor,
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(rectW, rectH),
                        style = Stroke(width = strokeW, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrowHeadCompose(
    tip: Offset,
    tail: Offset,
    strokeW: Float,
    color: Color
) {
    val angle = kotlin.math.atan2((tip.y - tail.y).toDouble(), (tip.x - tail.x).toDouble())
    val headLen = (strokeW * 3.8f).coerceAtLeast(18f)
    val wing1 = Offset(
        (tip.x - headLen * kotlin.math.cos(angle - 0.5)).toFloat(),
        (tip.y - headLen * kotlin.math.sin(angle - 0.5)).toFloat()
    )
    val wing2 = Offset(
        (tip.x - headLen * kotlin.math.cos(angle + 0.5)).toFloat(),
        (tip.y - headLen * kotlin.math.sin(angle + 0.5)).toFloat()
    )
    drawLine(color = color, start = tip, end = wing1, strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = color, start = tip, end = wing2, strokeWidth = strokeW, cap = StrokeCap.Round)
}
