package com.example.videomix.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import com.example.videomix.domain.LayerBlendMode
import com.example.videomix.ui.screens.editor.applyComposeBlendMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.videomix.data.OverlayRenderer
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.ImageDisplayMode
import com.example.videomix.domain.MotionPreset
import com.example.videomix.domain.OverlayFont
import com.example.videomix.domain.OverlayTextStyle
import com.example.videomix.domain.TextAlignMode
import com.example.videomix.domain.formatDuration
import com.example.videomix.ui.designsystem.VmBadge
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.AmiriFontFamily
import com.example.videomix.ui.theme.CairoFontFamily
import com.example.videomix.ui.theme.TajawalFontFamily
import com.example.videomix.ui.theme.VideoMixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

@Composable
fun EditorPreviewCard(
    player: ExoPlayer?,
    hasClip: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    draft: EditorDraft,
    previewBusy: Boolean,
    enginePreviewActive: Boolean,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onStepMs: (Long) -> Unit,
    onRenderPreview: () -> Unit,
    onRegionMoved: (left: Double, top: Double) -> Unit,
    eyedropperActive: Boolean = false,
    onEyedropperTap: ((normX: Float, normY: Float) -> Unit)? = null,
    importedFonts: List<com.example.videomix.data.ImportedFontRecord> = emptyList(),
    drawingModeActive: Boolean = false,
    activeBrushStyle: com.example.videomix.domain.BrushStyle = com.example.videomix.domain.BrushStyle.PEN,
    activeBrushColorHex: Long = 0xFF8B5CF6L,
    activeBrushSize: Float = 0.012f,
    activeBrushOpacity: Float = 1.0f,
    activeEraser: Boolean = false,
    onSelectLayer: (String) -> Unit = {},
    onMoveLayer: (id: String, nextX: Float, nextY: Float) -> Unit = { _, _, _ -> },
    onCommitStroke: (com.example.videomix.domain.LayerDrawingStroke) -> Unit = {},
    onTransformLayer: (id: String, nextScale: Float, nextRotation: Float) -> Unit = { _, _, _ -> },
    onToggleFlipLayer: (id: String) -> Unit = {},
    onFlipScreen: (() -> Unit)? = null,
    onPinchZoom: (centroidX: Float, centroidY: Float, panDx: Float, panDy: Float, zoomFactor: Float) -> Unit = { _, _, _, _, _ -> },
    onPinchZoomEnd: () -> Unit = {},
    onResetTransform: () -> Unit = {},
    stageHeight: Dp = VmSizes.previewHeight + 16.dp
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val density = LocalDensity.current
    val vmColors = VideoMixTheme.colors
    val selectedClip = draft.selectedClip
    val canvasBg = remember(draft.backgroundColorHex) { Color(draft.backgroundColorHex) }
    val canvasAspect = remember(draft.canvasRatio, selectedClip?.width, selectedClip?.height) {
        exactCanvasAspect(draft, selectedClip)
    }

    var pipBitmap by remember(draft.overlayImageUri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(draft.overlayImageUri) {
        val uri = draft.overlayImageUri
        pipBitmap = if (!uri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                OverlayRenderer.decodeScaledBitmap(context, Uri.parse(uri), 420)
            }
        } else {
            null
        }
    }

    var stillBitmap by remember(selectedClip?.uriString, selectedClip?.isStillImage) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(selectedClip?.uriString, selectedClip?.isStillImage) {
        stillBitmap = if (selectedClip != null && selectedClip.isStillImage) {
            withContext(Dispatchers.IO) {
                OverlayRenderer.decodeScaledBitmap(context, Uri.parse(selectedClip.uriString), 1080)
            }
        } else {
            null
        }
    }

    // Approximate timeline timestamp for live caption preview
    val clipTimelineOffsetMs = remember(draft.clips, draft.selectedClipIndex) {
        var acc = 0L
        for (i in 0 until draft.selectedClipIndex.coerceIn(0, draft.clips.size)) {
            acc += draft.clips[i].outputDurationMs
        }
        acc
    }
    val currentTimelineMs = clipTimelineOffsetMs + (positionMs - (selectedClip?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L)
    val activeCaption = remember(draft.captions, currentTimelineMs) {
        draft.captions.firstOrNull { currentTimelineMs in it.startMs..it.endMs }
    }

    val mirror = draft.effects.contains(EditorEffect.MIRROR)
    val clipFlipH = (selectedClip?.flipHorizontal ?: false) xor mirror
    val clipFlipV = selectedClip?.flipVertical ?: false
    val clipRot = (selectedClip?.safeRotation ?: 0).toFloat()
    val clipZoom = selectedClip?.safeCropZoom ?: 1.0f
    val clipPanX = selectedClip?.panX ?: 0f
    val clipPanY = selectedClip?.panY ?: 0f
    val selectedLayer = draft.selectedLayer
    val hasModifiedTransform = (selectedLayer != null && (abs(selectedLayer.scale - 1f) > 0.02f || abs(selectedLayer.x - 0.5f) > 0.02f || abs(selectedLayer.y - 0.5f) > 0.02f || abs(selectedLayer.rotation) > 0.5f)) ||
        (selectedLayer == null && selectedClip != null && (abs(clipZoom - 1f) > 0.02f || abs(clipPanX) > 0.01f || abs(clipPanY) > 0.01f))
    val currentOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val currentOnPinchZoomEnd by rememberUpdatedState(onPinchZoomEnd)
    val kfOffsetMs = (positionMs - (selectedClip?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L)
    val kfSample = remember(selectedClip?.keyframes, kfOffsetMs) {
        if (selectedClip != null && selectedClip.keyframes.isNotEmpty()) {
            com.example.videomix.domain.sampleKeyframes(selectedClip.keyframes, kfOffsetMs)
        } else {
            com.example.videomix.domain.SampledTransform()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .clip(RoundedCornerShape(VmRadius.lg))
                .background(Color(0xFF0A0C12))
                .border(1.dp, vmColors.studioCanvasBorder, RoundedCornerShape(VmRadius.lg))
                .padding(8.dp)
        ) {
            val stageW = maxWidth
            val stageH = maxHeight
            val stageRatio = if (stageH > 0.dp) stageW / stageH else 16f / 9f
            val canvasW = if (stageRatio > canvasAspect) stageH * canvasAspect else stageW
            val canvasH = if (stageRatio > canvasAspect) stageH else stageW / canvasAspect
            val containerW = with(density) { canvasW.toPx() }.coerceAtLeast(1f)
            val containerH = with(density) { canvasH.toPx() }.coerceAtLeast(1f)
            val framePadDp = with(density) {
                (minOf(containerW, containerH) * draft.imagePaddingFraction.coerceIn(0f, 0.2f)).toDp()
            }

            if (!hasClip || (player == null && stillBitmap == null)) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Movie,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(VmSpacing.sm))
                    Text(
                        text = tr("اختر فيديو أو صورة لبدء التحرير", "Add a video or image to start editing"),
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${draft.canvasRatio.localizedLabel(isArabic)} · ${draft.imageDisplayMode.localizedLabel(isArabic)}",
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Centered dynamic aspect-ratio project canvas with real 2-finger pinch-to-zoom & pan
                val pinchModifier = if (!enginePreviewActive && !drawingModeActive && !eyedropperActive) {
                    Modifier.pointerInput(containerW, containerH) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var multiTouchStarted = false
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    multiTouchStarted = true
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)
                                    if (centroid != Offset.Unspecified && (abs(zoom - 1f) > 0.002f || abs(pan.x) > 0.5f || abs(pan.y) > 0.5f)) {
                                        currentOnPinchZoom(
                                            (centroid.x / containerW).coerceIn(0f, 1f),
                                            (centroid.y / containerH).coerceIn(0f, 1f),
                                            pan.x / containerW,
                                            pan.y / containerH,
                                            zoom
                                        )
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            if (multiTouchStarted) {
                                currentOnPinchZoomEnd()
                            }
                        }
                    }
                } else Modifier

                val needsOffscreenBlend = !enginePreviewActive && (
                    (selectedClip?.blendMode != null && selectedClip.blendMode != LayerBlendMode.NORMAL) ||
                        draft.layers.any { it.visible && it.blendMode != LayerBlendMode.NORMAL }
                    )
                Box(
                    modifier = Modifier
                        .size(width = canvasW, height = canvasH)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(VmRadius.xs))
                        .background(canvasBg)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(VmRadius.xs))
                        .then(
                            if (needsOffscreenBlend) {
                                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            } else Modifier
                        )
                        .then(pinchModifier)
                ) {
                val transformModifier = if (!enginePreviewActive) {
                    val clipDur = (selectedClip?.selectedDurationMs ?: 1L).coerceAtLeast(1L).toFloat()
                    val mProg = (kfOffsetMs.toFloat() / clipDur).coerceIn(0f, 1f)
                    val motion = selectedClip?.motionPreset ?: MotionPreset.NONE
                    var mScale = 1f
                    var mTx = 0f
                    var mTy = 0f
                    var mRot = 0f
                    when (motion) {
                        MotionPreset.NONE -> Unit
                        MotionPreset.KEN_BURNS_IN -> {
                            mScale = 1.0f + 0.20f * mProg
                            mTx = 0.03f * mProg
                            mTy = 0.02f * mProg
                        }
                        MotionPreset.KEN_BURNS_OUT -> {
                            mScale = 1.22f - 0.22f * mProg
                            mTx = -0.02f * (1f - mProg)
                        }
                        MotionPreset.PAN_LEFT -> {
                            mScale = 1.20f
                            mTx = 0.14f - 0.28f * mProg
                        }
                        MotionPreset.PAN_RIGHT -> {
                            mScale = 1.20f
                            mTx = -0.14f + 0.28f * mProg
                        }
                        MotionPreset.BOUNCE_POP -> {
                            val t = (kfOffsetMs / 650f).coerceIn(0f, 1f)
                            mScale = if (t < 1f) 0.84f + 0.24f * sin(t * Math.PI.toFloat() * 0.82f) else 1f
                        }
                        MotionPreset.CAMERA_SHAKE -> {
                            mScale = 1.07f
                            val sec = kfOffsetMs / 1000f
                            mTx = 0.018f * sin(sec * 17f)
                            mTy = 0.015f * sin(sec * 23f + 1.2f)
                        }
                        MotionPreset.SLOW_SPIN -> {
                            mScale = 1.14f
                            mRot = sin(mProg * Math.PI.toFloat() * 2f) * 5.5f
                        }
                    }
                    val combinedZoom = (clipZoom * kfSample.scale * mScale).coerceIn(0.4f, 3.5f)
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = clipRot + kfSample.rotation + mRot
                            scaleX = (if (clipFlipH) -combinedZoom else combinedZoom)
                            scaleY = (if (clipFlipV) -combinedZoom else combinedZoom)
                            translationX = (clipPanX + kfSample.offsetX + mTx) * containerW
                            translationY = (clipPanY + kfSample.offsetY + mTy) * containerH
                            alpha = kfSample.opacity.coerceIn(0f, 1f)
                        }
                } else {
                    Modifier.fillMaxSize()
                }

                val mediaContentScale = if (draft.imageDisplayMode == ImageDisplayMode.FILL) {
                    ContentScale.Crop
                } else {
                    ContentScale.Fit
                }
                val playerResizeMode = if (draft.imageDisplayMode == ImageDisplayMode.FILL) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(framePadDp)
                ) {
                    if (selectedClip?.isStillImage == true && !enginePreviewActive && stillBitmap != null) {
                        Image(
                            bitmap = stillBitmap!!.asImageBitmap(),
                            contentDescription = tr("صورة / إطار مجمد", "Image / freeze frame"),
                            contentScale = mediaContentScale,
                            modifier = transformModifier.applyComposeBlendMode(selectedClip.blendMode)
                        )
                    } else if (player != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    this.resizeMode = playerResizeMode
                                    this.player = player
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = {
                                it.player = player
                                it.resizeMode = playerResizeMode
                            },
                            modifier = transformModifier
                        )
                    }
                }

                // Live visual approximations when engine preview isn't active
                if (!enginePreviewActive) {
                    val color = draft.color
                    val combinedLight = color.brightness + color.exposure * 0.45
                    val brightnessAlpha = (abs(combinedLight) * 0.35).toFloat().coerceIn(0f, 0.50f)
                    if (brightnessAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (combinedLight >= 0) Color.White.copy(alpha = brightnessAlpha)
                                    else Color.Black.copy(alpha = brightnessAlpha)
                                )
                        )
                    }
                    if (abs(color.temperature) > 0.05) {
                        val tintColor = if (color.temperature > 0) Color(0xFFFFA726) else Color(0xFF42A5F5)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tintColor.copy(alpha = (abs(color.temperature) * 0.14).toFloat()))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.VIGNETTE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (draft.effectIntensity * 0.58).toFloat())
                                    ),
                                    radius = size.maxDimension * 0.7f
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.FADE)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = (draft.effectIntensity * 0.18).toFloat()))
                        )
                    }
                    if (draft.blurMode == BlurMode.FULL_FRAME) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFE8ECF8).copy(alpha = (draft.blurStrength / 30.0 * 0.25).toFloat()))
                        )
                    }
                }

                // Live custom image / PIP overlay honoring [startMs, endMs]
                val pipStart = draft.overlayImageStartMs.coerceAtLeast(0L)
                val pipEnd = if (draft.overlayImageEndMs > 0L) draft.overlayImageEndMs else Long.MAX_VALUE
                if (!enginePreviewActive && pipBitmap != null && currentTimelineMs in pipStart..pipEnd) {
                    val cornerAlign = when (draft.overlayImageCorner) {
                        0 -> Alignment.TopStart
                        1 -> Alignment.TopEnd
                        2 -> Alignment.BottomStart
                        3 -> Alignment.BottomEnd
                        else -> Alignment.Center
                    }
                    val sizeDp = (containerH / density.density * draft.overlayImageScale.toFloat())
                        .coerceIn(28f, 130f).dp
                    Image(
                        bitmap = pipBitmap!!.asImageBitmap(),
                        contentDescription = tr("صورة فوق الفيديو", "Image overlay"),
                        modifier = Modifier
                            .align(cornerAlign)
                            .padding(VmSpacing.sm)
                            .size(sizeDp)
                            .alpha(draft.overlayImageOpacity.toFloat().coerceIn(0.15f, 1f))
                    )
                }

                // Draggable selected blur region box
                if (draft.blurMode == BlurMode.SELECTED_REGION) {
                    val rw = containerW * draft.regionWidth.toFloat()
                    val rh = containerH * draft.regionHeight.toFloat()
                    val rl = containerW * draft.regionLeft.toFloat()
                    val rt = containerH * draft.regionTop.toFloat()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(rl.roundToInt(), rt.roundToInt()) }
                            .size(
                                width = with(density) { rw.toDp() },
                                height = with(density) { rh.toDp() }
                            )
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            .border(2.dp, Color.White, RoundedCornerShape(VmRadius.sm))
                            .pointerInput(draft.regionWidth, draft.regionHeight, containerW, containerH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextL = ((rl + dragAmount.x) / containerW)
                                        .toDouble()
                                        .coerceIn(0.0, 1.0 - draft.regionWidth)
                                    val nextT = ((rt + dragAmount.y) / containerH)
                                        .toDouble()
                                        .coerceIn(0.0, 1.0 - draft.regionHeight)
                                    onRegionMoved(nextL, nextT)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Drag,
                            contentDescription = tr("سحب منطقة التمويه", "Drag blur region"),
                            tint = Color.White
                        )
                    }
                }

                // Live sticker & styled text overlay approximation
                if (!enginePreviewActive && (draft.stickerKey.isNotBlank() || draft.overlayText.isNotBlank())) {
                    val yAlign = when {
                        draft.overlayY < 0.35 -> Alignment.TopCenter
                        draft.overlayY > 0.65 -> Alignment.BottomCenter
                        else -> Alignment.Center
                    }
                    Column(
                        modifier = Modifier
                            .align(yAlign)
                            .padding(vertical = VmSpacing.lg, horizontal = VmSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (draft.stickerKey.isNotBlank()) {
                            val tint = when (draft.stickerKey) {
                                "star" -> vmColors.stickerStar
                                "heart" -> vmColors.stickerHeart
                                "sparkle" -> vmColors.stickerSparkle
                                "bolt" -> vmColors.stickerBolt
                                else -> Color.White
                            }
                            Icon(
                                imageVector = VmIcons.forSticker(draft.stickerKey),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size((30 * draft.overlayScale).dp)
                            )
                            if (draft.overlayText.isNotBlank()) Spacer(modifier = Modifier.height(VmSpacing.xxs))
                        }
                        if (draft.overlayText.isNotBlank()) {
                            StyledTextPreview(
                                text = draft.overlayText,
                                font = draft.overlayFont,
                                fontRef = draft.overlayFontRef,
                                importedFonts = importedFonts,
                                style = draft.overlayTextStyle,
                                colorHex = draft.overlayTextColorHex,
                                bgColorHex = draft.overlayTextBgColorHex,
                                showShadow = draft.overlayTextShadow,
                                scale = draft.overlayScale,
                                align = draft.overlayTextAlign,
                                letterSpacingSp = draft.overlayLetterSpacing * 4f,
                                lineSpacing = draft.overlayLineSpacing
                            )
                        }
                    }
                }

                // Live timed caption preview
                if (!enginePreviewActive && activeCaption != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = VmSpacing.sm, start = VmSpacing.md, end = VmSpacing.md)
                    ) {
                        StyledTextPreview(
                            text = activeCaption.text,
                            font = draft.overlayFont,
                            style = draft.overlayTextStyle,
                            colorHex = draft.overlayTextColorHex,
                            bgColorHex = draft.overlayTextBgColorHex,
                            showShadow = draft.overlayTextShadow,
                            scale = 0.9,
                            align = draft.overlayTextAlign,
                            letterSpacingSp = 0f
                        )
                    }
                }

                // Live independent layers & interactive Freehand Drawing canvas
                if (!enginePreviewActive && (draft.layers.isNotEmpty() || drawingModeActive)) {
                    com.example.videomix.ui.screens.editor.EditorPreviewLayersOverlay(
                        layers = draft.layers,
                        selectedLayerId = draft.selectedLayerId,
                        importedFonts = importedFonts,
                        currentTimelineMs = currentTimelineMs,
                        containerW = containerW,
                        containerH = containerH,
                        drawingModeActive = drawingModeActive,
                        activeBrushStyle = activeBrushStyle,
                        activeBrushColorHex = activeBrushColorHex,
                        activeBrushSize = activeBrushSize,
                        activeBrushOpacity = activeBrushOpacity,
                        activeEraser = activeEraser,
                        onSelectLayer = onSelectLayer,
                        onMoveLayer = onMoveLayer,
                        onCommitStroke = onCommitStroke,
                        onTransformLayer = onTransformLayer,
                        onToggleFlipLayer = onToggleFlipLayer
                    )
                }

                // Eyedropper tap-to-sample overlay
                if (eyedropperActive && onEyedropperTap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(VmRadius.lg))
                            .pointerInput(containerW, containerH) {
                                detectTapGestures { offset ->
                                    onEyedropperTap(
                                        (offset.x / containerW).coerceIn(0f, 1f),
                                        (offset.y / containerH).coerceIn(0f, 1f)
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VmRadius.pill))
                                .background(vmColors.scrimDark)
                                .padding(horizontal = VmSpacing.sm, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = VmIcons.Eyedropper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr("اضغط لالتقاط لون الكروما", "Tap frame to pick Chroma color"),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                } // end centered dynamic aspect-ratio project canvas

                // Stage corner badges (ratio + mode + speed)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(VmSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VmBadge(
                        text = draft.canvasRatio.localizedLabel(isArabic),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        contentColor = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(vmColors.scrimDark)
                            .padding(horizontal = VmSpacing.xs, vertical = 3.dp)
                    ) {
                        Text(
                            text = when {
                                enginePreviewActive -> tr("معاينة المحرك", "Engine")
                                selectedClip?.isStillImage == true -> tr("صورة", "Image")
                                else -> if (draft.imageDisplayMode == ImageDisplayMode.FILL) tr("ملء", "Fill") else tr("تلقائي", "Fit")
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (selectedClip != null && abs(selectedClip.safeSpeed - 1.0) > 0.01) {
                        VmBadge(
                            text = String.format(Locale.US, "%.2f×", selectedClip.safeSpeed),
                            containerColor = Color(0xFF0F766E).copy(alpha = 0.9f),
                            contentColor = Color.White
                        )
                    }
                }

                // Timer pill on outer stage top-end
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(VmSpacing.xxs)
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(vmColors.scrimDark)
                        .padding(horizontal = VmSpacing.sm, vertical = 3.dp)
                ) {
                    Text(
                        text = "\u2066${formatDuration(positionMs)} / ${formatDuration(durationMs)}\u2069",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                // Quick Reset Transform pill when zoomed/panned via 2-finger pinch or sliders
                if (hasClip && hasModifiedTransform && !enginePreviewActive) {
                    TextButton(
                        onClick = onResetTransform,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(VmSpacing.xxs)
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(vmColors.scrimDark)
                    ) {
                        Icon(
                            imageVector = VmIcons.Replay,
                            contentDescription = tr("إعادة الضبط", "Reset Transform"),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr("إعادة الضبط", "Reset"),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Frame-by-frame transport & scrubber bar
        if (hasClip && selectedClip?.isStillImage != true) {
            val safeDur = durationMs.coerceAtLeast(1L).toFloat()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Slider(
                    value = positionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                    onValueChange = { onSeekTo(it.roundToLong()) },
                    valueRange = 0f..safeDur,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = VmSpacing.xxs)
                )
                TextButton(
                    onClick = onRenderPreview,
                    enabled = hasClip && !previewBusy
                ) {
                    if (previewBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = VmIcons.Layers,
                            contentDescription = null,
                            modifier = Modifier.size(VmSizes.iconSm)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("تجربة", "Render"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val frameStepMs = (1000L / draft.fps.coerceAtLeast(24)).coerceAtLeast(16L)
                IconButton(onClick = { onStepMs(-1000L) }) {
                    Icon(VmIcons.Replay, contentDescription = tr("رجوع ثانية", "Back 1s"), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { onStepMs(-frameStepMs) }) {
                    Icon(VmIcons.StepBack, contentDescription = tr("إطار سابق", "Previous frame"))
                }
                FilledTonalIconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                        contentDescription = tr("تشغيل", "Play")
                    )
                }
                IconButton(onClick = { onStepMs(frameStepMs) }) {
                    Icon(VmIcons.StepForward, contentDescription = tr("إطار تالي", "Next frame"))
                }
                IconButton(onClick = { onStepMs(1000L) }) {
                    Icon(VmIcons.Forward, contentDescription = tr("تقديم ثانية", "Forward 1s"), modifier = Modifier.size(20.dp))
                }
                if (onFlipScreen != null) {
                    IconButton(onClick = onFlipScreen, enabled = hasClip) {
                        Icon(
                            imageVector = VmIcons.Flip,
                            contentDescription = tr("قلب الشاشة (Mirror)", "Flip Screen (Mirror)"),
                            tint = if (clipFlipH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else if (hasClip) {
            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(
                        "استخدم «تجربة» لمعاينة الإطار المجمد بالتأثيرات.",
                        "Use Render to preview the freeze frame with effects."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRenderPreview,
                    enabled = !previewBusy
                ) {
                    if (previewBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(VmIcons.Layers, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("تجربة", "Render"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun exactCanvasAspect(draft: EditorDraft, clip: EditorClip?): Float = when (draft.canvasRatio) {
    CanvasRatio.LANDSCAPE -> 16f / 9f
    CanvasRatio.PORTRAIT -> 9f / 16f
    CanvasRatio.SQUARE -> 1f
    CanvasRatio.CLASSIC -> 4f / 3f
    CanvasRatio.PORTRAIT_THREE_FOUR -> 3f / 4f
    CanvasRatio.PORTRAIT_FOUR_FIVE -> 4f / 5f
    CanvasRatio.CINEMA -> 21f / 9f
    CanvasRatio.CINEMA_WIDE -> 2.25f
    CanvasRatio.ORIGINAL -> {
        val w = clip?.width ?: 16
        val h = clip?.height ?: 9
        if (w > 0 && h > 0) (w.toFloat() / h.toFloat()).coerceIn(0.4f, 2.5f) else 16f / 9f
    }
}

@Composable
private fun StyledTextPreview(
    text: String,
    font: OverlayFont,
    fontRef: String? = null,
    importedFonts: List<com.example.videomix.data.ImportedFontRecord> = emptyList(),
    style: OverlayTextStyle,
    colorHex: Long,
    bgColorHex: Long = 0xB90C0E18L,
    showShadow: Boolean = true,
    scale: Double,
    align: TextAlignMode = TextAlignMode.CENTER,
    letterSpacingSp: Float = 0f,
    lineSpacing: Float = 1.15f
) {
    val context = LocalContext.current
    val effectiveRef = fontRef?.takeIf { it.isNotBlank() } ?: com.example.videomix.data.FontManager.refForLegacy(font)
    val resolvedFont = remember(effectiveRef, importedFonts) {
        com.example.videomix.data.FontManager.resolve(context, effectiveRef, importedFonts)
    }
    val fontFamily = resolvedFont.fontFamily
    val fontWeight = when (font) {
        OverlayFont.TAJAWAL_REGULAR, OverlayFont.CAIRO, OverlayFont.AMIRI_REGULAR -> FontWeight.Normal
        OverlayFont.TAJAWAL_MEDIUM -> FontWeight.Medium
        OverlayFont.TAJAWAL_BOLD, OverlayFont.AMIRI -> FontWeight.Bold
        OverlayFont.TAJAWAL -> FontWeight.ExtraBold
    }
    val textAlign = when (align) {
        TextAlignMode.START -> TextAlign.Start
        TextAlignMode.CENTER -> TextAlign.Center
        TextAlignMode.END -> TextAlign.End
    }
    val textColor = Color(colorHex)
    val bgColor = Color(bgColorHex)
    val fontSize = (15 * scale).coerceIn(11.0, 26.0).sp
    val letterSpacing = letterSpacingSp.coerceIn(-1f, 6f).sp
    val textShadow = if (showShadow) Shadow(color = Color.Black.copy(alpha = 0.72f), offset = Offset(0f, 2f), blurRadius = 6f) else null
    val baseStyle = MaterialTheme.typography.bodyMedium.copy(
        shadow = textShadow,
        lineHeight = (fontSize.value * lineSpacing.coerceIn(0.8f, 2.2f)).sp
    )

    when (style) {
        OverlayTextStyle.PILL -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(bgColor)
                    .padding(horizontal = VmSpacing.sm, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = baseStyle,
                    color = textColor,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    textAlign = textAlign,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OverlayTextStyle.LOWER_THIRD -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(bgColor),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(30.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = text,
                    style = baseStyle,
                    color = textColor,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    textAlign = textAlign,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = VmSpacing.sm, vertical = 5.dp)
                )
            }
        }

        OverlayTextStyle.OUTLINE -> {
            Box {
                Text(
                    text = text,
                    style = baseStyle,
                    color = Color.Black,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    textAlign = textAlign,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(1.dp, 1.dp)
                )
                Text(
                    text = text,
                    style = baseStyle,
                    color = textColor,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    textAlign = textAlign,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OverlayTextStyle.MINIMAL -> {
            Text(
                text = text,
                style = baseStyle,
                color = textColor,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                letterSpacing = letterSpacing,
                textAlign = textAlign,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
