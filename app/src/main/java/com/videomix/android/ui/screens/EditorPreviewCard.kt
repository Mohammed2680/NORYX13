package com.videomix.android.ui.screens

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.ui.screens.editor.applyComposeBlendMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.videomix.android.data.OpenSourceMotionLibrary
import com.videomix.android.data.OpenSourceStickerLibrary
import com.videomix.android.data.OverlayRenderer
import com.videomix.android.data.VideoFrameSampler
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.ClipGraphicPreset
import com.videomix.android.domain.ColorFilterCatalog
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.ImageDisplayMode
import com.videomix.android.domain.MotionPreset
import com.videomix.android.domain.OverlayFont
import com.videomix.android.domain.OverlayTextStyle
import com.videomix.android.domain.TextAlignMode
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmBadge
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.AmiriFontFamily
import com.videomix.android.ui.theme.CairoFontFamily
import com.videomix.android.ui.theme.TajawalFontFamily
import com.videomix.android.ui.theme.VideoMixTheme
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
    importedFonts: List<com.videomix.android.data.ImportedFontRecord> = emptyList(),
    drawingModeActive: Boolean = false,
    activeBrushStyle: com.videomix.android.domain.BrushStyle = com.videomix.android.domain.BrushStyle.PEN,
    activeBrushColorHex: Long = 0xFF8B5CF6L,
    activeBrushSize: Float = 0.012f,
    activeBrushOpacity: Float = 1.0f,
    activeEraser: Boolean = false,
    activeDrawingShape: com.videomix.android.domain.DrawingShape = com.videomix.android.domain.DrawingShape.FREEHAND,
    onSelectLayer: (String) -> Unit = {},
    onMoveLayer: (id: String, nextX: Float, nextY: Float) -> Unit = { _, _, _ -> },
    onCommitStroke: (com.videomix.android.domain.LayerDrawingStroke) -> Unit = {},
    onTransformLayer: (id: String, nextScale: Float, nextRotation: Float) -> Unit = { _, _, _ -> },
    onToggleFlipLayer: (id: String) -> Unit = {},
    onFlipScreen: (() -> Unit)? = null,
    onPinchZoom: (centroidX: Float, centroidY: Float, panDx: Float, panDy: Float, zoomFactor: Float) -> Unit = { _, _, _, _, _ -> },
    onPinchZoomEnd: () -> Unit = {},
    onResetTransform: () -> Unit = {},
    stageHeight: Dp = VmSizes.previewHeight + 16.dp,
    isExpandedPreview: Boolean = false,
    fillAvailableHeight: Boolean = false,
    minimalOverlay: Boolean = false,
    onToggleExpandPreview: (() -> Unit)? = null,
    showTransportBar: Boolean = true
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val density = LocalDensity.current
    val vmColors = VideoMixTheme.colors
    val selectedClip = draft.selectedClip
    val canvasBg = remember(draft.backgroundColorHex) { Color(draft.backgroundColorHex) }
    val canvasAspect = remember(draft.canvasRatio, selectedClip?.width, selectedClip?.height, selectedClip?.safeRotation) {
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
    val clipPanProgress = if (selectedClip != null && selectedClip.selectedDurationMs > 0L) {
        ((positionMs - selectedClip.safeTrimStartMs).toFloat() / selectedClip.selectedDurationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val clipZoom = if (selectedClip != null && !selectedClip.panZoomLinked) {
        selectedClip.safeCropZoom + (selectedClip.safeEndCropZoom - selectedClip.safeCropZoom) * clipPanProgress
    } else {
        selectedClip?.safeCropZoom ?: 1.0f
    }
    val clipPanX = if (selectedClip != null && !selectedClip.panZoomLinked) {
        selectedClip.panX + (selectedClip.endPanX - selectedClip.panX) * clipPanProgress
    } else {
        selectedClip?.panX ?: 0f
    }
    val clipPanY = if (selectedClip != null && !selectedClip.panZoomLinked) {
        selectedClip.panY + (selectedClip.endPanY - selectedClip.panY) * clipPanProgress
    } else {
        selectedClip?.panY ?: 0f
    }
    val selectedLayer = draft.selectedLayer
    val hasModifiedTransform = (selectedLayer != null && (abs(selectedLayer.scale - 1f) > 0.02f || abs(selectedLayer.x - 0.5f) > 0.02f || abs(selectedLayer.y - 0.5f) > 0.02f || abs(selectedLayer.rotation) > 0.5f)) ||
        (selectedLayer == null && selectedClip != null && (abs(clipZoom - 1f) > 0.02f || abs(clipPanX) > 0.01f || abs(clipPanY) > 0.01f))
    val currentOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val currentOnPinchZoomEnd by rememberUpdatedState(onPinchZoomEnd)
    val kfOffsetMs = (positionMs - (selectedClip?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L)
    val kfSample = remember(selectedClip?.keyframes, kfOffsetMs) {
        if (selectedClip != null && selectedClip.keyframes.isNotEmpty()) {
            com.videomix.android.domain.sampleKeyframes(selectedClip.keyframes, kfOffsetMs)
        } else {
            com.videomix.android.domain.SampledTransform()
        }
    }

    Column(
        modifier = if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = (if (fillAvailableHeight) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(stageHeight)
            })
                .clip(RoundedCornerShape(if (isExpandedPreview) 0.dp else VmRadius.md))
                .clipToBounds()
                .zIndex(0f)
                .background(Color(0xFF0A0C12)),
            contentAlignment = Alignment.Center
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
                        .clipToBounds()
                        .background(canvasBg)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(VmRadius.xs))
                        .then(
                            if (needsOffscreenBlend) {
                                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            } else Modifier
                        )
                        .then(pinchModifier)
                ) {
                // Transparent background checkerboard when enabled
                if (!enginePreviewActive && draft.backgroundTransparent) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = 18.dp.toPx().coerceAtLeast(10f)
                        val cols = (size.width / cell).toInt() + 1
                        val rows = (size.height / cell).toInt() + 1
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                drawRect(
                                    color = if ((r + c) % 2 == 0) Color(0xFFCCCCCC) else Color(0xFF888888),
                                    topLeft = Offset(c * cell, r * cell),
                                    size = androidx.compose.ui.geometry.Size(cell, cell)
                                )
                            }
                        }
                    }
                }
                val transformModifier = if (!enginePreviewActive) {
                    val clipDur = (selectedClip?.selectedDurationMs ?: 1L).coerceAtLeast(1L).toFloat()
                    val mProg = (kfOffsetMs.toFloat() / clipDur).coerceIn(0f, 1f)
                    val motion = selectedClip?.motionPreset ?: MotionPreset.NONE
                    val motionSample = OpenSourceMotionLibrary.evaluate(motion, mProg, kfOffsetMs)
                    var mScaleX = motionSample.scaleX
                    var mScaleY = motionSample.scaleY
                    var mTx = motionSample.tx
                    var mTy = motionSample.ty
                    var mRot = motionSample.rotationZ
                    var mRotY = motionSample.rotationY
                    // Active motion visual effects preview
                    val fxInt = draft.effectIntensity.toFloat().coerceIn(0f, 1f)
                    val secFx = currentTimelineMs / 1000f
                    if (draft.effects.contains(EditorEffect.ZOOM) || draft.effects.contains(EditorEffect.MAGNIFIER)) {
                        val z = 1.06f + fxInt * 0.22f
                        mScaleX *= z
                        mScaleY *= z
                    }
                    if (draft.effects.contains(EditorEffect.SHAKE)) {
                        val z = 1.04f + fxInt * 0.06f
                        mScaleX *= z; mScaleY *= z
                        mTx += 0.014f * fxInt * sin(secFx * 19f)
                        mTy += 0.012f * fxInt * sin(secFx * 25f + 0.9f)
                    }
                    if (draft.effects.contains(EditorEffect.HORROR_SHAKE)) {
                        val z = 1.07f + fxInt * 0.08f
                        mScaleX *= z; mScaleY *= z
                        mTx += 0.024f * fxInt * sin(secFx * 33f)
                        mTy += 0.020f * fxInt * sin(secFx * 41f + 1.5f)
                        mRot += 2.2f * fxInt * sin(secFx * 29f)
                    }
                    if (draft.effects.contains(EditorEffect.SWING)) {
                        mScaleX *= 1.05f; mScaleY *= 1.05f
                        mRot += 4.5f * fxInt * sin(secFx * 3.1f)
                    }
                    if (draft.effects.contains(EditorEffect.POP_OUT)) {
                        val z = 1.0f + 0.08f * fxInt * (0.5f + 0.5f * sin(secFx * 5.2f))
                        mScaleX *= z; mScaleY *= z
                    }
                    if (draft.effects.contains(EditorEffect.OVERALL_ANIMATION) || draft.effects.contains(EditorEffect.MOVING_LAYOUT)) {
                        mScaleX *= 1.06f; mScaleY *= 1.06f
                        mTx += 0.022f * fxInt * sin(secFx * 2.1f)
                        mTy += 0.014f * fxInt * kotlin.math.cos(secFx * 1.7f)
                    }
                    if (draft.effects.contains(EditorEffect.CUBE_3D)) {
                        mRotY += 14f * fxInt * sin(secFx * 2.0f)
                    }
                    val combinedZoomX = (clipZoom * kfSample.scale * mScaleX).coerceIn(0.4f, 3.5f)
                    val combinedZoomY = (clipZoom * kfSample.scale * mScaleY).coerceIn(0.4f, 3.5f)
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = clipRot + kfSample.rotation + mRot
                            rotationY = mRotY
                            cameraDistance = 12f * density.density
                            scaleX = (if (clipFlipH) -combinedZoomX else combinedZoomX)
                            scaleY = (if (clipFlipV) -combinedZoomY else combinedZoomY)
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

                val showBlurredSameVideoBg = !enginePreviewActive &&
                    draft.blurMode == BlurMode.BLURRED_CANVAS &&
                    draft.imageDisplayMode != ImageDisplayMode.FILL &&
                    selectedClip != null

                val hasActiveFxLayer = !enginePreviewActive &&
                    selectedClip != null &&
                    draft.layers.any { it.type == com.videomix.android.domain.LayerType.EFFECT && it.visible && currentTimelineMs in it.startMs..it.endMs }
                val needFrameSample = (showBlurredSameVideoBg || hasActiveFxLayer) && selectedClip?.isStillImage == false

                // Lightweight frame-synced video frame sampler shared by blurred same-video bg & localized FX layers
                var bgVideoFrame by remember(selectedClip?.uriString, needFrameSample) { mutableStateOf<Bitmap?>(null) }
                selectedClip?.takeIf { needFrameSample }?.let { clipRef ->
                    val bgSampler = remember(clipRef.uriString) {
                        VideoFrameSampler(context.applicationContext, clipRef.uriString, maxDimension = 320, cacheCapacity = 4)
                    }
                    DisposableEffect(bgSampler) {
                        onDispose { bgSampler.release() }
                    }
                    val frameBucketMs = (positionMs / 180L) * 180L
                    LaunchedEffect(bgSampler, frameBucketMs) {
                        if (bgVideoFrame != null) kotlinx.coroutines.delay(60L)
                        val sampled = withContext(Dispatchers.IO) {
                            bgSampler.frameAt(frameBucketMs, loop = false, exactScrub = false)
                        }
                        if (sampled != null && !sampled.isRecycled) bgVideoFrame = sampled
                    }
                }
                val fxPreviewFrame = if (selectedClip?.isStillImage == true) stillBitmap else bgVideoFrame

                if (showBlurredSameVideoBg) {
                    val bgBmp = if (selectedClip?.isStillImage == true) stillBitmap else bgVideoFrame
                    val bgBlurDp = (draft.blurStrength.toFloat().coerceIn(1f, 30f) * 0.85f).dp
                    if (bgBmp != null && !bgBmp.isRecycled) {
                        Image(
                            bitmap = bgBmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = clipRot
                                    scaleX = if (clipFlipH) -1.08f else 1.08f
                                    scaleY = if (clipFlipV) -1.08f else 1.08f
                                }
                                .blur(bgBlurDp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.14f))
                        )
                    }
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
                    val color = remember(draft.color, draft.filterPresetId, draft.filterIntensity) {
                        ColorFilterCatalog.combineWithAdjustments(
                            base = draft.color,
                            filterId = draft.filterPresetId,
                            intensity = draft.filterIntensity
                        )
                    }
                    val combinedLight = color.brightness + color.exposure * 0.45 + (color.gain + color.lift) * 0.25 + (color.gamma * 0.2)
                    val brightnessAlpha = (abs(combinedLight) * 0.35).toFloat().coerceIn(0f, 0.55f)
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
                    if (abs(color.contrast - 1.0) > 0.05) {
                        val cAlpha = ((abs(color.contrast - 1.0) * 0.14).toFloat()).coerceIn(0f, 0.22f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (color.contrast > 1.0) Color.Black.copy(alpha = cAlpha) else Color.Gray.copy(alpha = cAlpha))
                        )
                    }
                    if (color.saturation <= 0.05) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF808080).copy(alpha = 0.42f))
                        )
                    } else if (color.vibrance > 0.1 || color.saturation > 1.25) {
                        val vAlpha = (((color.vibrance.coerceAtLeast(0.0) + (color.saturation - 1.0).coerceAtLeast(0.0)) * 0.08).toFloat()).coerceIn(0f, 0.22f)
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFF6E40).copy(alpha = vAlpha)))
                    }
                    if (abs(color.temperature) > 0.05) {
                        val tintColor = if (color.temperature > 0) Color(0xFFFFA726) else Color(0xFF42A5F5)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tintColor.copy(alpha = (abs(color.temperature) * 0.16).toFloat()))
                        )
                    }
                    if (abs(color.tint) > 0.05) {
                        val tintCol = if (color.tint > 0) Color(0xFFE040FB) else Color(0xFF69F0AE)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tintCol.copy(alpha = (abs(color.tint) * 0.14).toFloat()))
                        )
                    }
                    if (abs(color.hue) > 0.05) {
                        val hueCol = if (color.hue > 0) Color(0xFF26C6DA) else Color(0xFFFFB74D)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(hueCol.copy(alpha = (abs(color.hue) * 0.16).toFloat()))
                        )
                    }
                    val activeVignette = if (draft.vignetteEnabled) {
                        draft.vignetteIntensity.coerceIn(0f, 1f)
                    } else if (draft.effects.contains(EditorEffect.VIGNETTE)) {
                        draft.effectIntensity.toFloat().coerceIn(0f, 1f)
                    } else 0f
                    if (activeVignette > 0.01f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (activeVignette * 0.68f).coerceIn(0f, 0.85f))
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
                    val fxBlockScale = draft.effectBlockSize.coerceIn(0.25f, 2.5f)
                    val fxSpeedScale = draft.effectSpeed.coerceIn(0.25f, 3.0f)
                    val fxAccent = Color(draft.effectAccentColorHex)
                    if (draft.blurMode == BlurMode.FULL_FRAME || draft.effects.contains(EditorEffect.BLUR)) {
                        val bAlpha = if (draft.blurMode == BlurMode.FULL_FRAME) {
                            (draft.blurStrength / 30.0 * 0.28).toFloat()
                        } else {
                            (draft.effectIntensity * 0.26 * (0.65f + 0.35f * fxBlockScale)).toFloat()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(fxAccent.copy(alpha = bAlpha.coerceIn(0.05f, 0.42f)))
                        )
                    }
                    val fxAlpha = draft.effectIntensity.toFloat().coerceIn(0f, 1f)
                    val secFx = (currentTimelineMs / 1000f) * fxSpeedScale
                    if (draft.effects.contains(EditorEffect.PIXELATE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cell = ((10f + fxAlpha * 18f) * fxBlockScale).coerceIn(8f, 64f)
                            val cols = (size.width / cell).toInt().coerceAtLeast(1)
                            val rows = (size.height / cell).toInt().coerceAtLeast(1)
                            val cw = size.width / cols
                            val ch = size.height / rows
                            for (r in 0 until rows step 2) {
                                for (c in 0 until cols step 2) {
                                    drawRect(
                                        color = fxAccent.copy(alpha = 0.08f * fxAlpha),
                                        topLeft = Offset(c * cw, r * ch),
                                        size = androidx.compose.ui.geometry.Size(cw, ch)
                                    )
                                }
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.GLOW)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val glowCol = if (draft.effectAccentColorHex != 0xFFFFFFFFL) fxAccent else Color(0xFFFFF59D)
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(glowCol.copy(alpha = 0.28f * fxAlpha), Color.Transparent),
                                    radius = size.maxDimension * (0.60f * fxBlockScale).coerceIn(0.3f, 1.2f)
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.LIGHT_FLASH)) {
                        val pulse = (0.5f + 0.5f * sin(secFx * 12f)) * fxAlpha * 0.32f
                        Box(modifier = Modifier.fillMaxSize().background(fxAccent.copy(alpha = pulse)))
                    }
                    if (draft.effects.contains(EditorEffect.COLOR_INVERT)) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF9C27B0).copy(alpha = 0.22f * fxAlpha)))
                    }
                    if (draft.effects.contains(EditorEffect.COLOR_ISOLATION)) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF607D8B).copy(alpha = 0.22f * fxAlpha)))
                    }
                    if (draft.effects.contains(EditorEffect.AUTO_HDR)) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE8F5E9).copy(alpha = 0.12f * fxAlpha)))
                    }
                    if (draft.effects.contains(EditorEffect.GOOD_VIBES)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color(0xFF00E5FF).copy(alpha = 0.16f * fxAlpha),
                                        Color(0xFFFF4081).copy(alpha = 0.14f * fxAlpha)
                                    )
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.SHAPE_MASK)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.85f * fxAlpha)),
                                    radius = size.minDimension * (0.54f * fxBlockScale).coerceIn(0.25f, 0.9f)
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.LINEAR_MASK)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.72f * fxAlpha),
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f * fxAlpha)
                                    )
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.VHS) || draft.effects.contains(EditorEffect.SLICE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var y = 0f
                            val step = ((if (draft.effects.contains(EditorEffect.SLICE)) 18f else 7f) * fxBlockScale).coerceIn(4f, 40f)
                            while (y < size.height) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.14f + fxAlpha * 0.18f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = if (draft.effects.contains(EditorEffect.SLICE)) 3f else 1.5f
                                )
                                y += step
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.RGB_SPLIT) || draft.effects.contains(EditorEffect.GLITCH)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barH = 10f * fxBlockScale
                            val yOff = ((secFx * 120f) % size.height.coerceAtLeast(1f))
                            drawRect(
                                color = Color(0xFFFF1744).copy(alpha = 0.14f * fxAlpha),
                                topLeft = Offset(0f, yOff),
                                size = androidx.compose.ui.geometry.Size(size.width, barH)
                            )
                            drawRect(
                                color = Color(0xFF00E5FF).copy(alpha = 0.12f * fxAlpha),
                                topLeft = Offset(0f, (yOff + 14f) % size.height.coerceAtLeast(1f)),
                                size = androidx.compose.ui.geometry.Size(size.width, barH * 0.7f)
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.RIPPLE) || draft.effects.contains(EditorEffect.WAVE_WARP)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val baseR = size.minDimension * ((0.18f + (secFx * 0.35f) % 0.45f)) * fxBlockScale.coerceIn(0.6f, 1.5f)
                            drawCircle(
                                color = fxAccent.copy(alpha = 0.18f * fxAlpha),
                                radius = baseR,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.OUTLINE)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border((2.dp + (fxAlpha * 4 * fxBlockScale).dp), fxAccent.copy(alpha = 0.85f))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.MAGNIFIER)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = (size.minDimension * 0.24f * fxBlockScale).coerceIn(size.minDimension * 0.1f, size.minDimension * 0.46f)
                            drawCircle(
                                color = fxAccent.copy(alpha = 0.72f * fxAlpha),
                                radius = r,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.FILM_GRAIN)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = 0.05f * fxAlpha))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.SEPIA)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF8D6E48).copy(alpha = 0.28f * fxAlpha))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.HALFTONE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = (14f * fxBlockScale).coerceIn(8f, 28f)
                            val dotR = step * 0.22f * (0.4f + fxAlpha * 0.6f)
                            var y = step / 2f
                            while (y < size.height) {
                                var x = step / 2f
                                while (x < size.width) {
                                    drawCircle(
                                        color = fxAccent.copy(alpha = 0.14f * fxAlpha),
                                        radius = dotR,
                                        center = Offset(x, y)
                                    )
                                    x += step
                                }
                                y += step
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.CROSSHATCH)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = (16f * fxBlockScale).coerceIn(8f, 34f)
                            var d = -size.height
                            while (d < size.width + size.height) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.16f * fxAlpha),
                                    start = Offset(d, 0f),
                                    end = Offset(d + size.height, size.height),
                                    strokeWidth = 1.2f
                                )
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.12f * fxAlpha),
                                    start = Offset(d, size.height),
                                    end = Offset(d + size.height, 0f),
                                    strokeWidth = 1.0f
                                )
                                d += step
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.SWIRL)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxR = size.minDimension * 0.45f * fxBlockScale.coerceIn(0.6f, 1.4f)
                            for (i in 1..4) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.14f * fxAlpha),
                                    radius = maxR * (i / 4f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                                )
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.KALEIDOSCOPE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val rad = size.maxDimension * 0.6f
                            for (i in 0 until 6) {
                                val a = (i * 60.0 + secFx * 18.0) * Math.PI / 180.0
                                drawLine(
                                    color = Color.White.copy(alpha = 0.2f * fxAlpha),
                                    start = c,
                                    end = Offset(c.x + (kotlin.math.cos(a) * rad).toFloat(), c.y + (sin(a) * rad).toFloat()),
                                    strokeWidth = 1.8f
                                )
                            }
                        }
                    }
                    if (draft.effects.contains(EditorEffect.EMBOSS)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF94A3B8).copy(alpha = 0.20f * fxAlpha))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.SKETCH)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF1F5F9).copy(alpha = 0.24f * fxAlpha))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.POSTERIZE)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF3B82F6).copy(alpha = 0.12f * fxAlpha),
                                            Color(0xFFF59E0B).copy(alpha = 0.12f * fxAlpha)
                                        )
                                    )
                                )
                        )
                    }
                    if (draft.effects.contains(EditorEffect.SOLARIZE)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFE879F9).copy(alpha = 0.18f * fxAlpha))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.ZOOM_BLUR)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f * fxAlpha)),
                                    radius = size.maxDimension * (0.58f * fxBlockScale).coerceIn(0.35f, 1.1f)
                                )
                            )
                        }
                    }
                    // Live Clip Graphics overlay matching OverlayRenderer.createClipGraphicBitmap
                    val activeGraphic = selectedClip?.clipGraphic ?: ClipGraphicPreset.NONE
                    if (activeGraphic != ClipGraphicPreset.NONE) {
                        val gLabel = selectedClip?.clipGraphicText?.ifBlank { activeGraphic.labelAr } ?: activeGraphic.labelAr
                        ClipGraphicLiveOverlay(preset = activeGraphic, label = gLabel)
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
                    val latestRegionLeft by rememberUpdatedState(draft.regionLeft)
                    val latestRegionTop by rememberUpdatedState(draft.regionTop)
                    val latestRegionW by rememberUpdatedState(draft.regionWidth)
                    val latestRegionH by rememberUpdatedState(draft.regionHeight)
                    val latestContW by rememberUpdatedState(containerW)
                    val latestContH by rememberUpdatedState(containerH)
                    val latestOnRegionMoved by rememberUpdatedState(onRegionMoved)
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
                            .pointerInput(Unit) {
                                var dragL = 0.0
                                var dragT = 0.0
                                detectDragGestures(
                                    onDragStart = {
                                        dragL = latestRegionLeft
                                        dragT = latestRegionTop
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val w = latestContW.coerceAtLeast(1f)
                                    val h = latestContH.coerceAtLeast(1f)
                                    dragL = (dragL + dragAmount.x / w).coerceIn(0.0, (1.0 - latestRegionW).coerceAtLeast(0.0))
                                    dragT = (dragT + dragAmount.y / h).coerceIn(0.0, (1.0 - latestRegionH).coerceAtLeast(0.0))
                                    latestOnRegionMoved(dragL, dragT)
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
                            val emojiGlyph = OpenSourceStickerLibrary.parseEmojiKey(draft.stickerKey)
                            val badgePair = OpenSourceStickerLibrary.parseBadgeKey(draft.stickerKey)
                            when {
                                emojiGlyph != null -> {
                                    Text(
                                        text = emojiGlyph,
                                        fontSize = (28 * draft.overlayScale).sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                badgePair != null -> {
                                    val (badgeText, badgeBg) = badgePair
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(VmRadius.pill))
                                            .background(Color(badgeBg))
                                            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(VmRadius.pill))
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = Color.White,
                                            fontSize = (13 * draft.overlayScale).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                else -> {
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
                                }
                            }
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

                // Live transition playback & scrub overlay across clip boundaries
                if (!enginePreviewActive) {
                    val activeTransition = remember(draft.clips, draft.transition, draft.transitionSeconds, draft.defaultTransitionDurationSec, draft.transitionOverrides, currentTimelineMs) {
                        com.videomix.android.ui.screens.editor.resolveActiveTransition(draft, currentTimelineMs)
                    }
                    if (activeTransition != null) {
                        com.videomix.android.ui.screens.editor.TimelineTransitionOverlay(
                            sample = activeTransition,
                            modifier = Modifier.fillMaxSize()
                        )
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
                    com.videomix.android.ui.screens.editor.EditorPreviewLayersOverlay(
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
                        activeDrawingShape = activeDrawingShape,
                        onSelectLayer = onSelectLayer,
                        onMoveLayer = onMoveLayer,
                        onCommitStroke = onCommitStroke,
                        onTransformLayer = onTransformLayer,
                        onToggleFlipLayer = onToggleFlipLayer,
                        previewFrameBitmap = fxPreviewFrame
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

                // Stage corner badges (hidden in minimal KineMaster-style reference view)
                if (!minimalOverlay) {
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
                                    draft.imageDisplayMode == ImageDisplayMode.FILL -> tr("ملء", "Fill")
                                    draft.imageDisplayMode == ImageDisplayMode.FIT -> tr("توافق", "Fit")
                                    else -> tr("تلقائي", "Auto")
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
                }

                // Expand / Collapse Preview toggle button (matches reference screenshots)
                if (onToggleExpandPreview != null) {
                    IconButton(
                        onClick = onToggleExpandPreview,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(VmSpacing.xxs)
                            .testTag("preview_expand_toggle")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xB8141418))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpandedPreview) VmIcons.CollapsePreview else VmIcons.ExpandPreview,
                                contentDescription = if (isExpandedPreview) {
                                    tr("تصغير المعاينة", "Collapse preview")
                                } else {
                                    tr("تكبير المعاينة", "Expand preview")
                                },
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Clean minimal transport bar (duplicate scrub Slider and "تجربة" / Render button removed)
        if (showTransportBar && hasClip) {
            val frameStepMs = (1000L / draft.fps.coerceAtLeast(24)).coerceAtLeast(16L)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = VmSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = { onStepMs(-frameStepMs) },
                    modifier = Modifier.testTag("transport_step_back")
                ) {
                    Icon(VmIcons.StepBack, contentDescription = tr("إطار سابق", "Previous frame"))
                }
                Spacer(modifier = Modifier.width(VmSpacing.xs))
                FilledTonalIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("transport_play_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                        contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play")
                    )
                }
                Spacer(modifier = Modifier.width(VmSpacing.xs))
                IconButton(
                    onClick = { onStepMs(frameStepMs) },
                    modifier = Modifier.testTag("transport_step_forward")
                ) {
                    Icon(VmIcons.StepForward, contentDescription = tr("إطار تالي", "Next frame"))
                }
                if (onFlipScreen != null) {
                    Spacer(modifier = Modifier.width(VmSpacing.sm))
                    IconButton(
                        onClick = onFlipScreen,
                        enabled = hasClip,
                        modifier = Modifier.testTag("transport_flip_screen")
                    ) {
                        Icon(
                            imageVector = VmIcons.Flip,
                            contentDescription = tr("قلب الشاشة (Mirror)", "Flip Screen (Mirror)"),
                            tint = if (clipFlipH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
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
        val swap = ((clip?.safeRotation ?: 0) % 360 + 360) % 360 in listOf(90, 270)
        val rawW = if (swap) clip?.height ?: 9 else clip?.width ?: 16
        val rawH = if (swap) clip?.width ?: 16 else clip?.height ?: 9
        if (rawW > 0 && rawH > 0) (rawW.toFloat() / rawH.toFloat()).coerceIn(0.4f, 2.5f) else 16f / 9f
    }
}

@Composable
private fun StyledTextPreview(
    text: String,
    font: OverlayFont,
    fontRef: String? = null,
    importedFonts: List<com.videomix.android.data.ImportedFontRecord> = emptyList(),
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
    val effectiveRef = fontRef?.takeIf { it.isNotBlank() } ?: com.videomix.android.data.FontManager.refForLegacy(font)
    val resolvedFont = remember(effectiveRef, importedFonts) {
        com.videomix.android.data.FontManager.resolve(context, effectiveRef, importedFonts)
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

@Composable
private fun ClipGraphicLiveOverlay(
    preset: ClipGraphicPreset,
    label: String
) {
    val labelShadow = Shadow(color = Color.Black.copy(alpha = 0.72f), offset = Offset(0f, 2f), blurRadius = 6f)
    Box(modifier = Modifier.fillMaxSize()) {
        when (preset) {
            ClipGraphicPreset.NONE -> Unit
            ClipGraphicPreset.TITLE_CINEMA -> {
                Box(modifier = Modifier.fillMaxWidth().height(26.dp).align(Alignment.TopCenter).background(Color.Black.copy(alpha = 0.85f)))
                Box(
                    modifier = Modifier.fillMaxWidth().height(34.dp).align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.TITLE_LOWER_THIRD -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE11D48))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.FILM_STYLE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = size.width * 0.06f
                    drawRect(Color.Black.copy(alpha = 0.85f), Offset.Zero, androidx.compose.ui.geometry.Size(side, size.height))
                    drawRect(Color.Black.copy(alpha = 0.85f), Offset(size.width - side, 0f), androidx.compose.ui.geometry.Size(side, size.height))
                    var y = size.height * 0.04f
                    while (y < size.height * 0.95f) {
                        val hHole = size.height * 0.05f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.78f),
                            topLeft = Offset(side * 0.25f, y),
                            size = androidx.compose.ui.geometry.Size(side * 0.5f, hHole),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.78f),
                            topLeft = Offset(size.width - side * 0.75f, y),
                            size = androidx.compose.ui.geometry.Size(side * 0.5f, hHole),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
                        )
                        y += size.height * 0.095f
                    }
                }
            }
            ClipGraphicPreset.POLAROID -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(width = 10.dp, color = Color.White)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Color(0xFF1E293B), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.OUTLINE_FRAME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .border(3.dp, Color.White, RoundedCornerShape(2.dp))
                )
            }
            ClipGraphicPreset.ORNATE_FRAME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(9.dp)
                        .border(2.5.dp, Color(0xFFFBBF24))
                        .padding(5.dp)
                        .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.85f))
                )
            }
            ClipGraphicPreset.VLOG_STYLE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f))
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Text(
                        text = "REC  $label",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(shadow = labelShadow),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ClipGraphicPreset.MODERN_GRID -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val col = Color.White.copy(alpha = 0.5f)
                    drawLine(col, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(col, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                    drawLine(col, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.5f)
                }
            }
            ClipGraphicPreset.TIMELINE_BAR -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(shadow = labelShadow),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.42f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE11D48))
                        )
                    }
                }
            }
            ClipGraphicPreset.HEART_TUNNEL, ClipGraphicPreset.LOVE_STORY -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.45f to Color.Transparent,
                            1f to Color(0xFFDB2777).copy(alpha = 0.55f),
                            radius = size.maxDimension * 0.65f
                        )
                    )
                }
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(shadow = labelShadow),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ClipGraphicPreset.BREAKING_NEWS -> {
                Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(Color(0xFFDC2626))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("LIVE • عاجل", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xE60F172A))
                            .border(width = 1.dp, color = Color(0xFFFACC15))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            ClipGraphicPreset.CYBERPUNK_HUD -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val m = 10.dp.toPx()
                    val arm = 22.dp.toPx()
                    val cyan = Color(0xFF00E5FF)
                    val mag = Color(0xFFFF2A85)
                    drawLine(cyan, Offset(m, m), Offset(m + arm, m), 3f); drawLine(cyan, Offset(m, m), Offset(m, m + arm), 3f)
                    drawLine(cyan, Offset(size.width - m, m), Offset(size.width - m - arm, m), 3f); drawLine(cyan, Offset(size.width - m, m), Offset(size.width - m, m + arm), 3f)
                    drawLine(mag, Offset(m, size.height - m), Offset(m + arm, size.height - m), 3f); drawLine(mag, Offset(m, size.height - m), Offset(m, size.height - m - arm), 3f)
                    drawLine(mag, Offset(size.width - m, size.height - m), Offset(size.width - m - arm, size.height - m), 3f); drawLine(mag, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - arm), 3f)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA050F23))
                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(label, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.VHS_CAMCORDER -> {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Text("PLAY ► REC", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow))
                }
                Text("SP 1998", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow), modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
                Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ClipGraphicPreset.PODCAST_WAVE -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.86f)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD8111827))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                        val bars = 16
                        val step = size.width / bars
                        val hs = floatArrayOf(0.3f, 0.7f, 0.45f, 0.9f, 0.6f, 0.35f, 0.8f, 1.0f, 0.55f, 0.75f, 0.4f, 0.85f, 0.5f, 0.65f, 0.9f, 0.45f)
                        for (i in 0 until bars) {
                            val bh = size.height * hs[i % hs.size]
                            drawRoundRect(
                                color = Color(0xFF22D3EE),
                                topLeft = Offset(i * step + step * 0.2f, (size.height - bh) / 2f),
                                size = androidx.compose.ui.geometry.Size(step * 0.55f, bh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.MAGAZINE_COVER -> {
                Box(modifier = Modifier.fillMaxSize().padding(8.dp).border(4.dp, Color.White))
                Column(modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label.uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(modifier = Modifier.fillMaxWidth(0.7f).height(1.dp).background(Color.White))
                }
                Text("SPECIAL EDITION • 2026", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
            }
            ClipGraphicPreset.SOCIAL_STORY -> {
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (idx < 2) Color.White else Color.White.copy(alpha = 0.42f))
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(label, color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.NEON_CORNERS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val m = 8.dp.toPx()
                    val arm = 26.dp.toPx()
                    val brush = Brush.linearGradient(listOf(Color(0xFFFF0080), Color(0xFF7928CA), Color(0xFF00DFD8)))
                    drawLine(brush, Offset(m, m), Offset(m + arm, m), 5f); drawLine(brush, Offset(m, m), Offset(m, m + arm), 5f)
                    drawLine(brush, Offset(size.width - m, m), Offset(size.width - m - arm, m), 5f); drawLine(brush, Offset(size.width - m, m), Offset(size.width - m, m + arm), 5f)
                    drawLine(brush, Offset(m, size.height - m), Offset(m + arm, size.height - m), 5f); drawLine(brush, Offset(m, size.height - m), Offset(m, size.height - m - arm), 5f)
                    drawLine(brush, Offset(size.width - m, size.height - m), Offset(size.width - m - arm, size.height - m), 5f); drawLine(brush, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - arm), 5f)
                }
                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(shadow = labelShadow), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ClipGraphicPreset.COMIC_POP -> {
                Box(modifier = Modifier.fillMaxSize().padding(6.dp).border(3.5.dp, Color.Black))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFACC15))
                        .border(2.5.dp, Color.Black, RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(label, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.GOLD_WEDDING -> {
                Box(modifier = Modifier.fillMaxSize().padding(10.dp).border(2.dp, Color(0xFFEAB308)).padding(4.dp).border(1.dp, Color(0xFFEAB308).copy(alpha = 0.8f)))
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x99140E06))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(label, color = Color(0xFFFDE68A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.TRAVEL_STAMP -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .graphicsLayer { rotationZ = -12f }
                        .size(46.dp)
                        .border(2.dp, Color(0xFFF43F5E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("TRIP", color = Color(0xFFF43F5E), fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xB80C4A6E))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.QUOTE_CARD -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.86f)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0F172A))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.width(3.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF8B5CF6)))
                    Text("“ $label ”", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            ClipGraphicPreset.SPORTS_SCORE -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xEB0F172A)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(width = 8.dp, height = 22.dp).background(Color(0xFF2563EB)))
                    Text(" 2 - 1 • $label ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
                    Box(modifier = Modifier.size(width = 8.dp, height = 22.dp).background(Color(0xFFDC2626)))
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.72f))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

