package com.videomix.android.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.videomix.android.data.AudioWaveformExtractor
import com.videomix.android.data.MediaEngine
import com.videomix.android.data.OverlayRenderer
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EditorSelectionMode
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.SpeedRampPreset
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.trimAudioTrackLeft
import com.videomix.android.domain.trimAudioTrackRight
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal fun safeCoerceLong(value: Long, minVal: Long, maxVal: Long): Long {
    return if (minVal <= maxVal) value.coerceIn(minVal, maxVal) else minVal
}

internal fun safeCoerceFloat(value: Float, minVal: Float, maxVal: Float): Float {
    val safeMin = if (minVal.isFinite()) minVal else 0f
    val safeMax = if (maxVal.isFinite()) maxVal else safeMin
    val safeVal = if (value.isFinite()) value else safeMin
    return if (safeMin <= safeMax) safeVal.coerceIn(safeMin, safeMax) else safeMin
}

internal fun snapMsToPlayhead(
    candidateMs: Long,
    playheadMs: Long,
    thresholdMs: Long = 120L
): Pair<Long, Boolean> {
    return if (abs(candidateMs - playheadMs) <= thresholdMs) {
        playheadMs to true
    } else {
        candidateMs to false
    }
}

private data class TrimDragTooltip(
    val durationMs: Long,
    val edgeMs: Long,
    val isStartEdge: Boolean
)

internal fun trimClipLeftOfPlayhead(
    clip: EditorClip,
    playheadMs: Long,
    minDurationMs: Long = 350L
): EditorClip? {
    if (clip.isStillImage) return null
    val start = clip.safeTrimStartMs
    val end = clip.safeTrimEndMs
    if (playheadMs <= start + 50L || playheadMs >= end - minDurationMs) return null
    return clip.copy(trimStartMs = playheadMs)
}

internal fun trimClipRightOfPlayhead(
    clip: EditorClip,
    playheadMs: Long,
    minDurationMs: Long = 350L
): EditorClip? {
    if (clip.isStillImage) return null
    val start = clip.safeTrimStartMs
    val end = clip.safeTrimEndMs
    if (playheadMs >= end - 50L || playheadMs <= start + minDurationMs) return null
    return clip.copy(trimEndMs = playheadMs)
}

internal fun trimLayerLeftOfPlayhead(
    layer: EditorLayer,
    playheadMs: Long,
    totalDurationMs: Long,
    minDurationMs: Long = 350L
): EditorLayer? {
    val safeTotal = totalDurationMs.coerceAtLeast(minDurationMs)
    val start = safeCoerceLong(layer.startMs, 0L, safeTotal)
    val end = safeCoerceLong(layer.endMs, start, safeTotal)
    if (playheadMs <= start + 40L || playheadMs >= end - minDurationMs) return null
    return layer.copy(startMs = playheadMs)
}

internal fun trimLayerRightOfPlayhead(
    layer: EditorLayer,
    playheadMs: Long,
    totalDurationMs: Long,
    minDurationMs: Long = 350L
): EditorLayer? {
    val safeTotal = totalDurationMs.coerceAtLeast(minDurationMs)
    val start = safeCoerceLong(layer.startMs, 0L, safeTotal)
    val end = safeCoerceLong(layer.endMs, start, safeTotal)
    if (playheadMs >= end - 40L || playheadMs <= start + minDurationMs) return null
    return layer.copy(endMs = playheadMs)
}

@Composable
fun EditorTimeline(
    draft: EditorDraft,
    selectionMode: EditorSelectionMode,
    playheadMs: Long,
    mediaEngine: MediaEngine,
    onSelectClip: (Int) -> Unit,
    onSeekTimeline: (Long) -> Unit,
    onTrimChanged: (startMs: Long, endMs: Long) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onAudioTrackOffsetChange: (trackId: String, offsetMs: Long) -> Unit,
    onAudioTrackWindowChange: (trackId: String, offsetMs: Long, durationMs: Long, trimStartMs: Long) -> Unit = { id, off, _, _ ->
        onAudioTrackOffsetChange(id, off)
    },
    onToggleAudioTrackMute: (trackId: String) -> Unit,
    onSelectAudioTrack: (trackId: String) -> Unit = {},
    onDeleteAudioTrack: (trackId: String) -> Unit = {},
    onAddVideo: () -> Unit,
    onEditTransition: (Int) -> Unit,
    onSelectLayer: (String) -> Unit = {},
    onDeselectAll: () -> Unit = {},
    onStepMs: (Long) -> Unit = {},
    compactLandscape: Boolean = false,
    showLandscapeRail: Boolean = true,
    showInlineTrim: Boolean = false,
    onToggleInlineTrim: () -> Unit = {},
    kineMasterMode: Boolean = false,
    isTimelineExpanded: Boolean = false,
    onToggleExpandTimeline: (() -> Unit)? = null,
    onJumpPrevClip: () -> Unit = {},
    onJumpNextClip: () -> Unit = {},
    onMoveLayerWindow: (layerId: String, nextStartMs: Long, nextEndMs: Long) -> Unit = { _, _, _ -> },
    maxTracksHeight: Dp? = null
) {
    val selected = draft.selectedClip
    val isMainClipSelected = selectionMode is EditorSelectionMode.MainClip
    val selectedLayerId = (selectionMode as? EditorSelectionMode.Layer)?.layerId
    val selectedAudioTrackId = (selectionMode as? EditorSelectionMode.AudioTrack)?.trackId
    val vmColors = VideoMixTheme.colors
    val zoom = draft.timelineZoom.coerceIn(0.6f, 3.0f)
    val totalMs = draft.outputDurationMs.coerceAtLeast(1000L)
    val pixelsPerSecDp = (52f * zoom).dp
    val density = LocalDensity.current
    val pixelsPerSecPx = with(density) { pixelsPerSecDp.toPx() }.coerceAtLeast(1f)
    val totalWidthDp = ((totalMs / 1000f) * pixelsPerSecDp.value).coerceAtLeast(180f).dp
    val scrollState = rememberScrollState()
    val verticalTracksScroll = rememberScrollState()

    val clipTimelineOffsetMs = remember(draft.clips, draft.selectedClipIndex) {
        var acc = 0L
        for (i in 0 until draft.selectedClipIndex.coerceIn(0, draft.clips.size)) {
            acc += draft.clips[i].outputDurationMs
        }
        acc
    }
    val globalPlayheadMs = (clipTimelineOffsetMs + (playheadMs - (selected?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L))
        .coerceIn(0L, totalMs)

    val audioTracks = draft.effectiveAudioTracks
    var previousAudioTrackCount by remember { mutableIntStateOf(audioTracks.size) }
    LaunchedEffect(audioTracks.size) {
        if (audioTracks.size > previousAudioTrackCount) {
            delay(60L)
            if (verticalTracksScroll.maxValue > 0) {
                verticalTracksScroll.animateScrollTo(verticalTracksScroll.maxValue)
            }
        }
        previousAudioTrackCount = audioTracks.size
    }
    val currentOnSeek by rememberUpdatedState(onSeekTimeline)
    val currentTotalMs by rememberUpdatedState(totalMs)
    val currentPxPerSec by rememberUpdatedState(pixelsPerSecPx)

    // Bidirectional sync: manual scroll scrubs playhead without fighting programmatic playback scroll
    var programmaticScrolling by remember { mutableStateOf(false) }
    LaunchedEffect(scrollState) {
        var lastSeekMs = -1L
        snapshotFlow { scrollState.value to scrollState.isScrollInProgress }
            .filter { (_, scrolling) -> scrolling && !programmaticScrolling }
            .distinctUntilChanged()
            .conflate()
            .collect { (scrollX, _) ->
                val pps = currentPxPerSec.takeIf { it.isFinite() && it > 0f } ?: 1f
                val rawMs = (scrollX.toFloat() / pps) * 1000f
                if (!rawMs.isFinite()) return@collect
                val totalCap = currentTotalMs.coerceAtLeast(0L)
                val targetMs = safeCoerceLong(rawMs.roundToLong(), 0L, totalCap)
                if (targetMs == lastSeekMs) return@collect
                val atEdge = targetMs == 0L || targetMs == totalCap
                if (!atEdge && lastSeekMs >= 0L && abs(targetMs - lastSeekMs) < 33L) return@collect
                lastSeekMs = targetMs
                currentOnSeek(targetMs)
                if (!atEdge) delay(24L)
            }
    }

    LaunchedEffect(globalPlayheadMs, pixelsPerSecPx) {
        if (!scrollState.isScrollInProgress) {
            val rawPx = (globalPlayheadMs / 1000f) * pixelsPerSecPx
            val maxScroll = scrollState.maxValue.coerceAtLeast(0)
            if (!rawPx.isFinite()) return@LaunchedEffect
            val targetPx = rawPx.roundToInt().coerceIn(0, maxScroll)
            if (abs(scrollState.value - targetPx) > 4) {
                programmaticScrolling = true
                try {
                    scrollState.scrollTo(targetPx)
                } finally {
                    programmaticScrolling = false
                }
            }
        }
    }

    val playheadAccent = Color(0xFF818CF8)
    val selectedClipYellow = Color(0xFF5EEAD4)
    var snapGuideActive by remember { mutableStateOf(false) }
    var activeTrimTooltip by remember { mutableStateOf<TrimDragTooltip?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compactLandscape || kineMasterMode) 4.dp else VmSpacing.xs)
    ) {
        // Compact Timeline Header: hidden in clean KineMaster mode for maximum preview/track space
        if (!kineMasterMode) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactLandscape) 38.dp else 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactLandscape) 2.dp else 0.dp)
        ) {
            Text(
                text = formatExactTimecode(globalPlayheadMs),
                style = if (compactLandscape) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = " / ${formatDuration(draft.outputDurationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!compactLandscape) {
                IconButton(
                    onClick = { onStepMs(-100L) },
                    modifier = Modifier.testTag("timeline_step_back")
                ) {
                    Icon(VmIcons.StepBack, contentDescription = tr("إطار للخلف", "Previous frame"), modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { onStepMs(100L) },
                    modifier = Modifier.testTag("timeline_step_forward")
                ) {
                    Icon(VmIcons.StepForward, contentDescription = tr("إطار للأمام", "Next frame"), modifier = Modifier.size(18.dp))
                }
            } else if (isMainClipSelected && selected != null && !selected.isStillImage) {
                IconButton(
                    onClick = onToggleInlineTrim,
                    modifier = Modifier.testTag("timeline_inline_trim_toggle")
                ) {
                    Icon(
                        imageVector = VmIcons.Cut,
                        contentDescription = tr("قص دقيق", "Fine trim"),
                        tint = if (showInlineTrim) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (compactLandscape) {
                // Single compact merged zoom pill for Landscape
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, vmColors.cardBorderSubtle, RoundedCornerShape(VmRadius.pill)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onZoomChanged((zoom - 0.35f).coerceAtLeast(0.6f)) },
                        enabled = zoom > 0.61f
                    ) {
                        Icon(VmIcons.ZoomOut, contentDescription = tr("تصغير المسار", "Zoom out"), modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f×", zoom),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { onZoomChanged((zoom + 0.35f).coerceAtMost(3.0f)) },
                        enabled = zoom < 2.99f
                    ) {
                        Icon(VmIcons.ZoomIn, contentDescription = tr("تكبير المسار", "Zoom in"), modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                IconButton(
                    onClick = { onZoomChanged((zoom - 0.35f).coerceAtLeast(0.6f)) },
                    enabled = zoom > 0.61f
                ) {
                    Icon(VmIcons.ZoomOut, contentDescription = tr("تصغير المسار", "Zoom out"), modifier = Modifier.size(18.dp))
                }
                Text(
                    text = String.format(Locale.US, "%.1f×", zoom),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = { onZoomChanged((zoom + 0.35f).coerceAtMost(3.0f)) },
                    enabled = zoom < 2.99f
                ) {
                    Icon(VmIcons.ZoomIn, contentDescription = tr("تكبير المسار", "Zoom in"), modifier = Modifier.size(18.dp))
                }
            }
            FilledTonalIconButton(onClick = onAddVideo) {
                Icon(VmIcons.Add, contentDescription = tr("إضافة فيديو", "Add video"))
            }
        }
        }

        if (draft.clips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(vmColors.surfaceSunken)
                    .border(1.dp, vmColors.cardBorderSubtle, RoundedCornerShape(VmRadius.sm))
                    .clickable(onClick = onAddVideo),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    Icon(
                        imageVector = VmIcons.AddCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = tr("أضف مقطع فيديو إلى المسار", "Add a video clip to the timeline"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val containerShape = if (kineMasterMode) RoundedCornerShape(VmRadius.lg) else RoundedCornerShape(VmRadius.sm)
            val containerBg = if (kineMasterMode) Color(0xFF0F121D) else vmColors.surfaceSunken
            val containerBorder = if (kineMasterMode) Color(0xFF262A3C) else vmColors.cardBorderSubtle
            // Enforce strict LTR progression across ruler, tracks, playhead, and trim/expand handles even in Arabic RTL UI.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (maxTracksHeight != null) Modifier.heightIn(max = maxTracksHeight)
                        else Modifier
                    )
                    .clip(containerShape)
                    .clipToBounds()
                    .background(containerBg)
                    .border(1.dp, containerBorder, containerShape),
                verticalAlignment = Alignment.Top
            ) {
                // Slim left control rail in Landscape KineMaster mode (↕, |<, >|) when docked inline
                if (kineMasterMode && compactLandscape && showLandscapeRail) {
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (onToggleExpandTimeline != null) {
                            IconButton(
                                onClick = onToggleExpandTimeline,
                                modifier = Modifier.testTag("timeline_expand_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isTimelineExpanded) VmIcons.CollapseTimeline else VmIcons.ExpandTimeline,
                                    contentDescription = if (isTimelineExpanded) tr("تصغير المسار", "Collapse timeline") else tr("توسيع المسار", "Expand timeline"),
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onJumpPrevClip,
                            modifier = Modifier.testTag("timeline_jump_prev")
                        ) {
                            Icon(
                                imageVector = VmIcons.StepBack,
                                contentDescription = tr("المقطع السابق", "Previous clip"),
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onJumpNextClip,
                            modifier = Modifier.testTag("timeline_jump_next")
                        ) {
                            Icon(
                                imageVector = VmIcons.StepForward,
                                contentDescription = tr("المقطع التالي", "Next clip"),
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(104.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                }

                // Fixed-center-playhead synchronized multi-track timeline (pinned ruler + vertically scrollable tracks)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                ) {
                    val viewportWidthDp = maxWidth
                    val halfViewportDp = viewportWidthDp / 2f
                    val viewportWidthPx = with(density) { viewportWidthDp.toPx() }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Pinned time ruler synchronized to scrollState.value (always visible during vertical track scrolling)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (kineMasterMode) 4.dp else 4.dp)
                                .clipToBounds()
                        ) {
                            Box(
                                modifier = Modifier
                                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                    .offset { IntOffset(-scrollState.value, 0) }
                                    .padding(horizontal = halfViewportDp)
                            ) {
                                Box(modifier = Modifier.width(totalWidthDp)) {
                                    CanvasTimelineRuler(
                                        totalMs = totalMs,
                                        pixelsPerSecDp = pixelsPerSecDp,
                                        scrollXPx = scrollState.value.toFloat(),
                                        viewportWidthPx = viewportWidthPx,
                                        kineMasterMode = kineMasterMode,
                                        onSeekMs = onSeekTimeline
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (maxTracksHeight != null) {
                                        Modifier.heightIn(max = (maxTracksHeight - 28.dp).coerceAtLeast(64.dp))
                                    } else Modifier
                                )
                                .verticalScroll(verticalTracksScroll)
                                .horizontalScroll(scrollState)
                                .pointerInput(Unit) {
                                    detectTapGestures {
                                        // Tapping empty space returns cleanly to Global Hub
                                        onDeselectAll()
                                    }
                                }
                                .padding(
                                    horizontal = halfViewportDp,
                                    vertical = if (kineMasterMode) 4.dp else VmSpacing.xs
                                )
                        ) {
                            Column(
                                modifier = Modifier.width(totalWidthDp),
                                verticalArrangement = Arrangement.spacedBy(if (kineMasterMode) 5.dp else 6.dp)
                            ) {

                            // Track 1: Main Sequential Video / Image Clips
                            val clipTileHeight = when {
                                kineMasterMode && isTimelineExpanded -> 68.dp
                                kineMasterMode && compactLandscape -> 52.dp
                                kineMasterMode -> 58.dp
                                compactLandscape -> 50.dp
                                else -> 64.dp
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(clipTileHeight)
                            ) {
                                draft.clips.forEachIndexed { index, clip ->
                                    val tileW = ((clip.outputDurationMs / 1000f) * pixelsPerSecDp.value)
                                        .coerceAtLeast(56f).dp
                                    TimelineClipTile(
                                        index = index,
                                        clip = clip,
                                        width = tileW,
                                        height = clipTileHeight,
                                        selected = isMainClipSelected && index == draft.selectedClipIndex,
                                        kineMasterMode = kineMasterMode,
                                        selectedAccent = selectedClipYellow,
                                        pixelsPerSecPx = pixelsPerSecPx,
                                        playheadSourceMs = playheadMs,
                                        mediaEngine = mediaEngine,
                                        onClick = { onSelectClip(index) },
                                        onTrimChanged = onTrimChanged,
                                        onSnapGuideChanged = { snapGuideActive = it },
                                        onTrimTooltipChanged = { activeTrimTooltip = it }
                                    )
                                if (index < draft.clips.lastIndex) {
                                    val boundarySettings = draft.transitionForBoundary(index)
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (boundarySettings.isEnabled) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            .clickable { onEditTransition(index) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (boundarySettings.isEnabled) VmIcons.Swap else VmIcons.Add,
                                            contentDescription = tr("تعديل الانتقال", "Edit transition"),
                                            tint = if (boundarySettings.isEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Track 2: Text & Timed Captions
                        if (draft.captions.isNotEmpty() || draft.overlayText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f))
                            ) {
                                if (draft.overlayText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 2.dp, vertical = 2.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = "T  ${draft.overlayText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                    }
                                }
                                draft.captions.forEach { cap ->
                                    val startDp = ((cap.startMs / 1000f) * pixelsPerSecDp.value).dp
                                    val wDp = (((cap.endMs - cap.startMs).coerceAtLeast(350L) / 1000f) * pixelsPerSecDp.value).dp
                                    Box(
                                        modifier = Modifier
                                            .offset(x = startDp)
                                            .width(wDp)
                                            .fillMaxHeight()
                                            .padding(vertical = 2.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f))
                                            .clickable { onSeekTimeline(cap.startMs) }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = cap.text,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Track 3: Legacy Image Overlay (PIP)
                        if (!draft.overlayImageUri.isNullOrBlank()) {
                            val ovStart = draft.overlayImageStartMs.coerceIn(0L, totalMs)
                            val ovEnd = if (draft.overlayImageEndMs > ovStart) {
                                draft.overlayImageEndMs.coerceAtMost(totalMs)
                            } else totalMs
                            val startDp = ((ovStart / 1000f) * pixelsPerSecDp.value).dp
                            val wDp = (((ovEnd - ovStart).coerceAtLeast(500L) / 1000f) * pixelsPerSecDp.value).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = startDp)
                                        .width(wDp)
                                        .fillMaxHeight()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "PIP · ${draft.overlayImageName ?: "Image"}",
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Track 3b+: Independent Layer Tracks
                        draft.layers.sortedByDescending { it.zIndex }.forEach { layer ->
                            val maxLayerStart = (totalMs - 100L).coerceAtLeast(0L)
                            val lStart = safeCoerceLong(layer.startMs, 0L, maxLayerStart)
                            val lEnd = safeCoerceLong(layer.endMs, lStart + 100L, totalMs.coerceAtLeast(lStart + 100L))
                            val startDp = ((lStart / 1000f) * pixelsPerSecDp.value).dp
                            val wDp = (((lEnd - lStart).coerceAtLeast(350L) / 1000f) * pixelsPerSecDp.value).dp
                            val isSelected = layer.id == selectedLayerId
                            val accent = when (layer.type) {
                                LayerType.TEXT -> Color(0xFF38BDF8)
                                LayerType.IMAGE -> vmColors.accentTeal
                                LayerType.VIDEO -> Color(0xFF6366F1)
                                LayerType.STICKER -> Color(0xFFFFB703)
                                LayerType.LINE -> vmColors.accentPrimary
                                LayerType.DRAWING -> vmColors.accentRose
                                LayerType.EFFECT -> Color(0xFF0284C7)
                            }
                            val layerIcon = when (layer.type) {
                                LayerType.TEXT -> VmIcons.Text
                                LayerType.IMAGE -> VmIcons.Image
                                LayerType.VIDEO -> VmIcons.VideoLibrary
                                LayerType.STICKER -> VmIcons.forSticker(layer.stickerKey)
                                LayerType.LINE -> VmIcons.Line
                                LayerType.DRAWING -> VmIcons.Brush
                                LayerType.EFFECT -> VmIcons.MagicFx
                            }
                            val layerTrackHeight = if (isSelected) 36.dp else 30.dp
                            val layerHandleWidth = 14.dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(layerTrackHeight)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.08f))
                            ) {
                                val latestLayerStart by rememberUpdatedState(lStart)
                                val latestLayerEnd by rememberUpdatedState(lEnd)
                                val latestTotalMs by rememberUpdatedState(totalMs)
                                val latestPxPerSec by rememberUpdatedState(pixelsPerSecPx)
                                val latestPlayheadMs by rememberUpdatedState(globalPlayheadMs)
                                val latestOnSelectLayer by rememberUpdatedState(onSelectLayer)
                                val latestOnMoveLayerWindow by rememberUpdatedState(onMoveLayerWindow)
                                val latestOnSnapChanged by rememberUpdatedState<(Boolean) -> Unit>({ active -> snapGuideActive = active })

                                val frameColor = if (isSelected) selectedClipYellow else Color.Transparent
                                val barModifier = Modifier
                                    .offset(x = startDp)
                                    .width(wDp)
                                    .fillMaxHeight()
                                    .padding(vertical = if (isSelected) 1.dp else 2.dp)
                                    .clip(RoundedCornerShape(if (isSelected) 6.dp else 5.dp))
                                    .background(accent.copy(alpha = if (layer.visible) (if (isSelected) 0.98f else 0.62f) else 0.22f))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 0.dp,
                                        color = frameColor,
                                        shape = RoundedCornerShape(if (isSelected) 6.dp else 5.dp)
                                    )
                                    .clickable {
                                        onSelectLayer(layer.id)
                                    }
                                    .then(
                                        if (!layer.locked) {
                                            Modifier.pointerInput(layer.id) {
                                                var accumStartMs = 0f
                                                var durMs = 500L
                                                detectHorizontalDragGestures(
                                                    onDragStart = {
                                                        accumStartMs = latestLayerStart.toFloat()
                                                        durMs = (latestLayerEnd - latestLayerStart).coerceAtLeast(350L)
                                                        latestOnSelectLayer(layer.id)
                                                        latestOnSnapChanged(false)
                                                    },
                                                    onDragEnd = { latestOnSnapChanged(false) },
                                                    onDragCancel = { latestOnSnapChanged(false) }
                                                ) { change, dragAmount ->
                                                    change.consume()
                                                    if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                                                    val pps = latestPxPerSec.takeIf { it.isFinite() && it > 0f } ?: 1f
                                                    val maxStartLong = (latestTotalMs - durMs).coerceAtLeast(0L)
                                                    val maxStart = maxStartLong.toFloat()
                                                    accumStartMs = safeCoerceFloat(accumStartMs + (dragAmount / pps) * 1000f, 0f, maxStart)
                                                    val rawStart = accumStartMs.roundToLong()
                                                    val (snapStart, startSnapped) = snapMsToPlayhead(rawStart, latestPlayheadMs)
                                                    val (snapEnd, endSnapped) = snapMsToPlayhead(rawStart + durMs, latestPlayheadMs)
                                                    val finalStart = when {
                                                        startSnapped -> safeCoerceLong(snapStart, 0L, maxStartLong)
                                                        endSnapped -> safeCoerceLong(snapEnd - durMs, 0L, maxStartLong)
                                                        else -> safeCoerceLong(rawStart, 0L, maxStartLong)
                                                    }
                                                    latestOnSnapChanged(startSnapped || endSnapped)
                                                    latestOnMoveLayerWindow(layer.id, finalStart, (finalStart + durMs).coerceAtMost(latestTotalMs.coerceAtLeast(finalStart + 1L)))
                                                }
                                            }
                                        } else Modifier
                                    )
                                    .testTag("timeline_layer_${layer.id}")

                                Row(
                                    modifier = barModifier
                                        .padding(
                                            start = if (isSelected) layerHandleWidth + 10.dp else 6.dp,
                                            end = if (isSelected) layerHandleWidth + 6.dp else 6.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if ((layer.type == LayerType.IMAGE || layer.type == LayerType.VIDEO) && !layer.mediaUri.isNullOrBlank()) {
                                        val layerCtx = LocalContext.current
                                        var layerThumb by remember(layer.mediaUri, layer.type) { mutableStateOf<Bitmap?>(null) }
                                        LaunchedEffect(layer.mediaUri, layer.type) {
                                            layerThumb = if (layer.type == LayerType.IMAGE) {
                                                withContext(Dispatchers.IO) {
                                                    OverlayRenderer.decodeScaledBitmap(layerCtx, Uri.parse(layer.mediaUri), 96)
                                                }
                                            } else {
                                                mediaEngine.getThumbnail(layer.mediaUri, 300L, maxWidth = 96)
                                            }
                                        }
                                        if (layerThumb != null && !layerThumb!!.isRecycled) {
                                            Image(
                                                bitmap = layerThumb!!.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                        } else {
                                            Icon(layerIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    } else if (layer.type == LayerType.EFFECT) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color.White.copy(alpha = 0.24f))
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "FX",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    } else {
                                        Icon(layerIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = layer.name,
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (layer.type == LayerType.VIDEO && layer.muteVideoAudio) {
                                        Icon(VmIcons.VolumeOff, contentDescription = tr("مكتوم", "Muted"), tint = Color.White, modifier = Modifier.size(11.dp))
                                    }
                                    if (layer.locked || layer.isPinned) {
                                        Icon(VmIcons.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                    if (!layer.visible) {
                                        Icon(VmIcons.Hidden, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                }

                                // Live tappable keyframe diamond markers rendered directly along animated layer bars (LTR)
                                if (layer.keyframes.isNotEmpty()) {
                                    val layerDurMs = (lEnd - lStart).coerceAtLeast(1L).toFloat()
                                    val horizontalPad = if (isSelected) layerHandleWidth + 4.dp else 4.dp
                                    val usableWidthDp = (wDp - horizontalPad * 2).coerceAtLeast(1.dp)
                                    Canvas(
                                        modifier = Modifier
                                            .offset(x = startDp)
                                            .width(wDp)
                                            .fillMaxHeight()
                                            .padding(horizontal = horizontalPad)
                                    ) {
                                        val cy = size.height - 7.dp.toPx()
                                        val r = 4.5.dp.toPx()
                                        layer.keyframes.forEach { kf ->
                                            val frac = (kf.timeMs.toFloat() / layerDurMs).coerceIn(0f, 1f)
                                            val cx = frac * size.width
                                            val isKfActive = abs((lStart + kf.timeMs) - globalPlayheadMs) <= 150L
                                            val p = Path().apply {
                                                moveTo(cx, cy - r)
                                                lineTo(cx + r, cy)
                                                lineTo(cx, cy + r)
                                                lineTo(cx - r, cy)
                                                close()
                                            }
                                            drawPath(
                                                p,
                                                color = if (isKfActive) vmColors.accentTeal else vmColors.warning
                                            )
                                            if (isKfActive) {
                                                drawPath(
                                                    p,
                                                    color = Color.White,
                                                    style = Stroke(width = 1.2.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                    layer.keyframes.forEach { kf ->
                                        val frac = (kf.timeMs.toFloat() / layerDurMs).coerceIn(0f, 1f)
                                        val hitWidth = 22.dp
                                        val kfOffsetX = (startDp + horizontalPad + usableWidthDp * frac - hitWidth / 2)
                                            .coerceAtLeast(0.dp)
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .offset(x = kfOffsetX)
                                                .size(width = hitWidth, height = 18.dp)
                                                .zIndex(2f)
                                                .clickable {
                                                    onSelectLayer(layer.id)
                                                    onSeekTimeline(lStart + kf.timeMs)
                                                }
                                                .testTag("timeline_layer_kf_${layer.id}_${kf.id}")
                                        )
                                    }
                                }

                                // Selected Layer: Teal grip trim handles (left & right) + white start chevron
                                if (isSelected) {
                                    Row(
                                        modifier = Modifier
                                            .offset(x = startDp)
                                            .fillMaxHeight()
                                            .padding(vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(layerHandleWidth)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                                                .background(selectedClipYellow),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF26262A))
                                            )
                                        }
                                        Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp).padding(start = 1.dp)) {
                                            val p = Path().apply {
                                                moveTo(0f, 0f)
                                                lineTo(size.width, size.height / 2f)
                                                lineTo(0f, size.height)
                                                close()
                                            }
                                            drawPath(p, color = Color.White)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .offset(x = startDp + wDp - layerHandleWidth)
                                            .width(layerHandleWidth)
                                            .fillMaxHeight()
                                            .padding(vertical = 1.dp)
                                            .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                            .background(selectedClipYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF26262A))
                                        )
                                    }

                                    if (!layer.locked) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = startDp - 16.dp)
                                                .width(40.dp)
                                                .fillMaxHeight()
                                                .zIndex(3f)
                                                .pointerInput(layer.id, "left_trim") {
                                                    var accumStartMs = 0f
                                                    detectHorizontalDragGestures(
                                                        onDragStart = {
                                                            accumStartMs = latestLayerStart.toFloat()
                                                            latestOnSelectLayer(layer.id)
                                                            latestOnSnapChanged(false)
                                                        },
                                                        onDragEnd = {
                                                            latestOnSnapChanged(false)
                                                            activeTrimTooltip = null
                                                        },
                                                        onDragCancel = {
                                                            latestOnSnapChanged(false)
                                                            activeTrimTooltip = null
                                                        }
                                                    ) { change, dragAmount ->
                                                        change.consume()
                                                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                                                        val pps = latestPxPerSec.takeIf { it.isFinite() && it > 0f } ?: 1f
                                                        val maxStartLong = (latestLayerEnd - 350L).coerceAtLeast(0L)
                                                        accumStartMs = safeCoerceFloat(accumStartMs + (dragAmount / pps) * 1000f, 0f, maxStartLong.toFloat())
                                                        val (snapped, didSnap) = snapMsToPlayhead(accumStartMs.roundToLong(), latestPlayheadMs)
                                                        val finalStart = safeCoerceLong(snapped, 0L, maxStartLong)
                                                        val nextEnd = latestLayerEnd.coerceAtLeast(finalStart + 1L)
                                                        latestOnSnapChanged(didSnap)
                                                        activeTrimTooltip = TrimDragTooltip(
                                                            durationMs = (nextEnd - finalStart).coerceAtLeast(0L),
                                                            edgeMs = finalStart,
                                                            isStartEdge = true
                                                        )
                                                        latestOnMoveLayerWindow(layer.id, finalStart, nextEnd)
                                                    }
                                                }
                                                .testTag("timeline_layer_trim_left_${layer.id}")
                                        )
                                        Box(
                                            modifier = Modifier
                                                .offset(x = startDp + wDp - 24.dp)
                                                .width(40.dp)
                                                .fillMaxHeight()
                                                .zIndex(3f)
                                                .pointerInput(layer.id, "right_trim") {
                                                    var accumEndMs = 0f
                                                    detectHorizontalDragGestures(
                                                        onDragStart = {
                                                            accumEndMs = latestLayerEnd.toFloat()
                                                            latestOnSelectLayer(layer.id)
                                                            latestOnSnapChanged(false)
                                                        },
                                                        onDragEnd = {
                                                            latestOnSnapChanged(false)
                                                            activeTrimTooltip = null
                                                        },
                                                        onDragCancel = {
                                                            latestOnSnapChanged(false)
                                                            activeTrimTooltip = null
                                                        }
                                                    ) { change, dragAmount ->
                                                        change.consume()
                                                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                                                        val pps = latestPxPerSec.takeIf { it.isFinite() && it > 0f } ?: 1f
                                                        val safeTotal = latestTotalMs.coerceAtLeast(1L)
                                                        val minEndLong = (latestLayerStart + 350L).coerceAtMost(safeTotal)
                                                        accumEndMs = safeCoerceFloat(accumEndMs + (dragAmount / pps) * 1000f, minEndLong.toFloat(), safeTotal.toFloat())
                                                        val (snapped, didSnap) = snapMsToPlayhead(accumEndMs.roundToLong(), latestPlayheadMs)
                                                        val finalEnd = safeCoerceLong(snapped, minEndLong, safeTotal)
                                                        latestOnSnapChanged(didSnap)
                                                        activeTrimTooltip = TrimDragTooltip(
                                                            durationMs = (finalEnd - latestLayerStart).coerceAtLeast(0L),
                                                            edgeMs = finalEnd,
                                                            isStartEdge = false
                                                        )
                                                        latestOnMoveLayerWindow(layer.id, latestLayerStart, finalEnd)
                                                    }
                                                }
                                                .testTag("timeline_layer_trim_right_${layer.id}")
                                        )
                                    }
                                }
                            }
                        }

                        // Track 4+: Independent Audio Tracks with Waveform Visualization & LTR Trim/Expand Handles
                        audioTracks.forEach { track ->
                            DraggableAudioTrackBar(
                                track = track,
                                totalMs = totalMs,
                                playheadMs = globalPlayheadMs,
                                pixelsPerSecDp = pixelsPerSecDp,
                                pixelsPerSecPx = pixelsPerSecPx,
                                accent = if (track.isVoiceover) MaterialTheme.colorScheme.secondary else vmColors.accentTeal,
                                selected = track.id == selectedAudioTrackId,
                                kineMasterMode = kineMasterMode,
                                onSelect = { onSelectAudioTrack(track.id) },
                                onOffsetChange = { nextOffset -> onAudioTrackOffsetChange(track.id, nextOffset) },
                                onWindowChange = { nextOff, nextDur, nextTrimStart ->
                                    onAudioTrackWindowChange(track.id, nextOff, nextDur, nextTrimStart)
                                },
                                onSnapGuideChanged = { snapGuideActive = it },
                                onTrimTooltipChanged = { activeTrimTooltip = it },
                                onToggleMute = { onToggleAudioTrackMute(track.id) },
                                onDelete = { onDeleteAudioTrack(track.id) }
                            )
                        }
                    }
                    }
                }

                // Fixed Center Vertical Playhead Indicator (pinned over scrolling tracks)
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (kineMasterMode) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VmRadius.pill))
                                    .background(playheadAccent)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = formatMsTimecode(globalPlayheadMs),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(playheadAccent)
                                )
                                if (snapGuideActive) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawLine(
                                            color = selectedClipYellow,
                                            start = Offset(size.width / 2f, 0f),
                                            end = Offset(size.width / 2f, size.height),
                                            strokeWidth = 2.6.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = 10.dp, height = 6.dp)
                                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(if (snapGuideActive) selectedClipYellow else MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .weight(1f)
                                    .background(Color.White)
                            ) {
                                if (snapGuideActive) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawLine(
                                            color = selectedClipYellow,
                                            start = Offset(size.width / 2f, 0f),
                                            end = Offset(size.width / 2f, size.height),
                                            strokeWidth = 2.6.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-track count summary pill pinned at top-start (strictly non-cluttered)
                if (kineMasterMode && (draft.layers.isNotEmpty() || audioTracks.isNotEmpty())) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 2.dp, start = 6.dp)
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(Color(0xFF141827).copy(alpha = 0.88f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(VmRadius.pill))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("timeline_track_summary_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(vmColors.accentPrimary))
                        Text("${draft.clips.size}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        if (draft.layers.isNotEmpty()) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(vmColors.warning))
                            Text("${draft.layers.size}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        if (audioTracks.isNotEmpty()) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(vmColors.accentTeal))
                            Text("${audioTracks.size}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                // Total Duration white pill badge pinned at top-end (shown cleanly in every layout)
                if (kineMasterMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 6.dp)
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(Color.White.copy(alpha = 0.94f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatMsTimecode(totalMs),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF141418),
                            maxLines = 1
                        )
                    }
                }

                // Live floating trim/expand tooltip pill shown while dragging any clip, layer, or audio handle
                activeTrimTooltip?.let { tip ->
                    val edgeLabel = if (tip.isStartEdge) {
                        tr("بداية القص", "Trim Start")
                    } else {
                        tr("انتهاء القص", "Trim End")
                    }
                    val durLabel = tr("المدة", "Duration")
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .zIndex(8f)
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(Color(0xF5FFFFFF))
                            .border(1.dp, selectedClipYellow, RoundedCornerShape(VmRadius.pill))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("timeline_live_trim_tooltip")
                    ) {
                        Text(
                            text = "$durLabel: ${formatMsTimecode(tip.durationMs)}  ·  $edgeLabel: ${formatMsTimecode(tip.edgeMs)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF141826),
                            maxLines = 1
                        )
                    }
                }
            }
            }
            }
        }

        // Precision Trim Filmstrip: in KineMaster mode only shown when explicitly toggled for a calm UI
        val shouldShowTrim = isMainClipSelected && selected != null && !selected.isStillImage &&
            if (kineMasterMode || compactLandscape) showInlineTrim else true
        if (shouldShowTrim) {
            if (compactLandscape || kineMasterMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    Text(
                        text = formatDuration(selected.safeTrimStartMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        TrimFilmstrip(
                            clip = selected,
                            playheadMs = playheadMs,
                            mediaEngine = mediaEngine,
                            onChanged = onTrimChanged,
                            stripHeight = 36.dp
                        )
                    }
                    Text(
                        text = formatDuration(selected.safeTrimEndMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onToggleInlineTrim) {
                        Icon(
                            imageVector = VmIcons.Close,
                            contentDescription = tr("إغلاق القص", "Close trim"),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDuration(selected.safeTrimStartMs), style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = tr("قص دقيق للمقطع الأساسي", "Precision trim main clip"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(formatDuration(selected.safeTrimEndMs), style = MaterialTheme.typography.labelSmall)
                }
                TrimFilmstrip(
                    clip = selected,
                    playheadMs = playheadMs,
                    mediaEngine = mediaEngine,
                    onChanged = onTrimChanged
                )
            }
        }
    }
}

private fun formatExactTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    val tenth = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", m, s, tenth)
}

private fun formatMsTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    val millis = safe % 1000L
    return String.format(Locale.US, "%02d:%02d.%03d", m, s, millis)
}

/**
 * High-performance Canvas-rendered timeline ruler. Draws both ticks/dots and timecode labels
 * directly onto nativeCanvas, culling offscreen labels outside the visible scroll window.
 */
@Composable
private fun CanvasTimelineRuler(
    totalMs: Long,
    pixelsPerSecDp: Dp,
    scrollXPx: Float,
    viewportWidthPx: Float,
    kineMasterMode: Boolean = false,
    onSeekMs: (Long) -> Unit
) {
    val totalSec = ceil(totalMs / 1000.0).toInt().coerceAtLeast(1)
    val tickStep = if (pixelsPerSecDp >= 80.dp) 1 else if (pixelsPerSecDp >= 45.dp) 2 else 5
    val density = LocalDensity.current
    val pxPerSec = with(density) { pixelsPerSecDp.toPx() }.coerceAtLeast(1f)
    val tickColor = if (kineMasterMode) Color.White.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val textColorArgb = if (kineMasterMode) Color.White.copy(alpha = 0.72f).toArgb() else MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val textSizePx = with(density) { if (kineMasterMode) 9.sp.toPx() else 9.5.sp.toPx() }
    val textPaint = remember(textColorArgb, textSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = textSizePx
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (kineMasterMode) 18.dp else 22.dp)
            .pointerInput(totalMs, pxPerSec) {
                detectTapGestures { offset ->
                    val targetMs = ((offset.x / pxPerSec) * 1000f).roundToLong().coerceIn(0L, totalMs)
                    onSeekMs(targetMs)
                }
            }
    ) {
        // Cull drawing strictly to visible horizontal range (plus generous half-viewport margin)
        val marginPx = viewportWidthPx.coerceAtLeast(240f)
        val visStartSec = floor(((scrollXPx - marginPx) / pxPerSec).toDouble()).toInt().coerceAtLeast(0)
        val visEndSec = ceil(((scrollXPx + marginPx) / pxPerSec).toDouble()).toInt().coerceAtMost(totalSec)

        for (s in visStartSec..visEndSec) {
            val x = s * pxPerSec
            val major = s % tickStep == 0
            if (kineMasterMode) {
                if (major) {
                    val label = String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        x - textPaint.measureText(label) / 2f,
                        size.height * 0.72f,
                        textPaint
                    )
                } else {
                    drawCircle(
                        color = tickColor,
                        radius = 1.6.dp.toPx(),
                        center = Offset(x, size.height * 0.56f)
                    )
                }
            } else {
                drawLine(
                    color = tickColor,
                    start = Offset(x, if (major) 2f else size.height * 0.55f),
                    end = Offset(x, size.height),
                    strokeWidth = if (major) 2f else 1f
                )
                if (major) {
                    drawContext.canvas.nativeCanvas.drawText(
                        if (s >= 60) String.format(Locale.US, "%d:%02d", s / 60, s % 60) else "${s}s",
                        x + 5f,
                        textSizePx + 1f,
                        textPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun DraggableAudioTrackBar(
    track: AudioTrackItem,
    totalMs: Long,
    playheadMs: Long = 0L,
    pixelsPerSecDp: Dp,
    pixelsPerSecPx: Float,
    accent: Color,
    selected: Boolean = false,
    kineMasterMode: Boolean = false,
    onSelect: () -> Unit = {},
    onOffsetChange: (Long) -> Unit,
    onWindowChange: (offsetMs: Long, durationMs: Long, trimStartMs: Long) -> Unit = { off, _, _ -> onOffsetChange(off) },
    onSnapGuideChanged: (Boolean) -> Unit = {},
    onTrimTooltipChanged: (TrimDragTooltip?) -> Unit = {},
    onToggleMute: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val context = LocalContext.current
    var peaks by remember(track.uriString) { mutableStateOf<List<Float>>(emptyList()) }
    LaunchedEffect(track.uriString) {
        peaks = AudioWaveformExtractor.extractPeaks(context, track.uriString, barCount = 56)
    }

    val safeOffsetMs = track.offsetMs.coerceIn(0L, (totalMs - 350L).coerceAtLeast(0L))
    val maxTimelineDur = (totalMs - safeOffsetMs).coerceAtLeast(350L)
    val durMs = if (track.durationMs > 0L) track.durationMs.coerceIn(350L, maxTimelineDur) else maxTimelineDur
    val offsetDp = ((safeOffsetMs / 1000f) * pixelsPerSecDp.value).dp
    val minVisualWidthDp = if (selected) 68f else 48f
    val barWidthDp = ((durMs / 1000f) * pixelsPerSecDp.value).coerceAtLeast(minVisualWidthDp).dp
    val handleWidth = 12.dp
    val kmTeal = Color(0xFF14B8A6)
    val selectedAccent = Color(0xFF5EEAD4)
    val baseAccent = if (kineMasterMode && !track.isVoiceover) kmTeal else accent
    val barColor = if (track.muted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f) else baseAccent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (selected) 36.dp else if (kineMasterMode) 32.dp else 36.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (kineMasterMode) Color.Transparent else baseAccent.copy(alpha = 0.08f))
    ) {
        val latestTrack by rememberUpdatedState(track)
        val latestTrackOffsetMs by rememberUpdatedState(safeOffsetMs)
        val latestTrackDurMs by rememberUpdatedState(durMs)
        val latestTotalMsAudio by rememberUpdatedState(totalMs)
        val latestPlayheadMs by rememberUpdatedState(playheadMs)
        val latestPxPerSecAudio by rememberUpdatedState(pixelsPerSecPx)
        val latestOnSelect by rememberUpdatedState(onSelect)
        val latestOnOffsetChange by rememberUpdatedState(onOffsetChange)
        val latestOnWindowChange by rememberUpdatedState(onWindowChange)
        val latestOnSnapChanged by rememberUpdatedState(onSnapGuideChanged)
        val latestOnTooltipChanged by rememberUpdatedState(onTrimTooltipChanged)

        Box(
            modifier = Modifier
                .offset(x = offsetDp)
                .width(barWidthDp)
                .fillMaxHeight()
                .padding(vertical = 1.dp)
                .clip(RoundedCornerShape(if (kineMasterMode) 5.dp else 6.dp))
                .background(if (kineMasterMode) barColor.copy(alpha = 0.88f) else barColor.copy(alpha = 0.28f))
                .border(
                    width = when {
                        selected -> 2.dp
                        kineMasterMode -> 0.5.dp
                        else -> 1.dp
                    },
                    color = when {
                        selected -> selectedAccent
                        kineMasterMode -> Color.White.copy(alpha = 0.25f)
                        else -> barColor.copy(alpha = 0.7f)
                    },
                    shape = RoundedCornerShape(if (kineMasterMode) 5.dp else 6.dp)
                )
                .clickable(onClick = onSelect)
                .pointerInput(track.id, "audio_move") {
                    var accumMs = 0f
                    var dragDurMs = 500L
                    detectHorizontalDragGestures(
                        onDragStart = {
                            accumMs = latestTrackOffsetMs.toFloat()
                            dragDurMs = latestTrackDurMs
                            latestOnSelect()
                            latestOnSnapChanged(false)
                        },
                        onDragEnd = { latestOnSnapChanged(false) },
                        onDragCancel = { latestOnSnapChanged(false) }
                    ) { change, dragAmount ->
                        change.consume()
                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                        val pps = latestPxPerSecAudio.takeIf { it.isFinite() && it > 0f } ?: 1f
                        val maxOffLong = (latestTotalMsAudio - dragDurMs).coerceAtLeast(0L)
                        accumMs = safeCoerceFloat(accumMs + (dragAmount / pps) * 1000f, 0f, maxOffLong.toFloat())
                        val rawStart = accumMs.roundToLong()
                        val (snapStart, startSnapped) = snapMsToPlayhead(rawStart, latestPlayheadMs)
                        val (snapEnd, endSnapped) = snapMsToPlayhead(rawStart + dragDurMs, latestPlayheadMs)
                        val finalStart = when {
                            startSnapped -> safeCoerceLong(snapStart, 0L, maxOffLong)
                            endSnapped -> safeCoerceLong(snapEnd - dragDurMs, 0L, maxOffLong)
                            else -> safeCoerceLong(rawStart, 0L, maxOffLong)
                        }
                        latestOnSnapChanged(startSnapped || endSnapped)
                        latestOnOffsetChange(finalStart)
                    }
                }
                .testTag("timeline_audio_track_${track.id}")
        ) {
            if (peaks.isNotEmpty()) {
                val srcDur = (if (track.sourceDurationMs > 0L) track.sourceDurationMs else durMs).coerceAtLeast(1L)
                val startFrac = (track.trimStartMs.coerceAtLeast(0L).toFloat() / srcDur.toFloat()).coerceIn(0f, 0.99f)
                val endFrac = ((track.trimStartMs.coerceAtLeast(0L) + durMs).toFloat() / srcDur.toFloat()).coerceIn(startFrac + 0.01f, 1f)
                val firstIdx = (startFrac * peaks.size).toInt().coerceIn(0, peaks.lastIndex)
                val lastIdx = ceil(endFrac * peaks.size).toInt().coerceIn(firstIdx + 1, peaks.size)
                val visiblePeaks = peaks.subList(firstIdx, lastIdx)
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
                    val step = size.width / visiblePeaks.size.coerceAtLeast(1)
                    val barW = (step * 0.58f).coerceAtLeast(1.5f)
                    visiblePeaks.forEachIndexed { idx, amp ->
                        val h = (amp * size.height).coerceAtLeast(2.5f)
                        drawRoundRect(
                            color = if (kineMasterMode) Color.White.copy(alpha = 0.44f) else barColor.copy(alpha = 0.65f),
                            topLeft = Offset(idx * step, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(1.5f, 1.5f)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (selected) handleWidth + 4.dp else 5.dp,
                        end = if (selected) handleWidth + 4.dp else 5.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (track.muted) VmIcons.VolumeOff else if (track.isVoiceover) VmIcons.Mic else VmIcons.MusicNote,
                    contentDescription = if (track.muted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onToggleMute() }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (kineMasterMode) track.name else "${track.name} (${(track.volume * 100).toInt()}%)",
                    fontSize = 10.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE11D48))
                            .clickable { onDelete() }
                            .testTag("timeline_audio_delete_${track.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Delete,
                            contentDescription = "Delete audio track",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Selected Audio Track: Teal grip trim/expand handles (LTR: right->left trims, left->right expands)
        if (selected) {
            Box(
                modifier = Modifier
                    .offset(x = offsetDp)
                    .width(handleWidth)
                    .fillMaxHeight()
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                    .background(selectedAccent),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0F121D))
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = offsetDp + barWidthDp - handleWidth)
                    .width(handleWidth)
                    .fillMaxHeight()
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                    .background(selectedAccent),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0F121D))
                )
            }

            // Left handle touch target (straddles outer left edge to avoid stealing taps from mute button)
            Box(
                modifier = Modifier
                    .offset(x = offsetDp - 20.dp)
                    .width(32.dp)
                    .fillMaxHeight()
                    .zIndex(3f)
                    .pointerInput(track.id, "audio_left_trim") {
                        var startTrack = latestTrack
                        var accumDeltaPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startTrack = latestTrack
                                accumDeltaPx = 0f
                                latestOnSelect()
                                latestOnSnapChanged(false)
                            },
                            onDragEnd = {
                                latestOnSnapChanged(false)
                                latestOnTooltipChanged(null)
                            },
                            onDragCancel = {
                                latestOnSnapChanged(false)
                                latestOnTooltipChanged(null)
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                            val pps = latestPxPerSecAudio.takeIf { it.isFinite() && it > 0f } ?: 1f
                            accumDeltaPx += dragAmount
                            val rawDeltaMs = ((accumDeltaPx / pps) * 1000f).roundToLong()
                            val candidate = trimAudioTrackLeft(startTrack, rawDeltaMs, latestTotalMsAudio)
                            val (snappedOffset, didSnap) = snapMsToPlayhead(candidate.offsetMs, latestPlayheadMs)
                            val finalTrack = if (didSnap) {
                                trimAudioTrackLeft(startTrack, snappedOffset - startTrack.offsetMs, latestTotalMsAudio)
                            } else candidate
                            latestOnSnapChanged(didSnap)
                            latestOnTooltipChanged(
                                TrimDragTooltip(
                                    durationMs = finalTrack.durationMs,
                                    edgeMs = finalTrack.offsetMs,
                                    isStartEdge = true
                                )
                            )
                            latestOnWindowChange(finalTrack.offsetMs, finalTrack.durationMs, finalTrack.trimStartMs)
                        }
                    }
                    .testTag("timeline_audio_trim_left_${track.id}")
            )

            // Right handle touch target (straddles outer right edge to avoid stealing taps from delete button)
            Box(
                modifier = Modifier
                    .offset(x = offsetDp + barWidthDp - 12.dp)
                    .width(32.dp)
                    .fillMaxHeight()
                    .zIndex(3f)
                    .pointerInput(track.id, "audio_right_trim") {
                        var startTrack = latestTrack
                        var accumDeltaPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startTrack = latestTrack
                                accumDeltaPx = 0f
                                latestOnSelect()
                                latestOnSnapChanged(false)
                            },
                            onDragEnd = {
                                latestOnSnapChanged(false)
                                latestOnTooltipChanged(null)
                            },
                            onDragCancel = {
                                latestOnSnapChanged(false)
                                latestOnTooltipChanged(null)
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                            val pps = latestPxPerSecAudio.takeIf { it.isFinite() && it > 0f } ?: 1f
                            accumDeltaPx += dragAmount
                            val rawDeltaMs = ((accumDeltaPx / pps) * 1000f).roundToLong()
                            val candidate = trimAudioTrackRight(startTrack, rawDeltaMs, latestTotalMsAudio)
                            val candEnd = candidate.offsetMs + candidate.durationMs
                            val (snappedEnd, didSnap) = snapMsToPlayhead(candEnd, latestPlayheadMs)
                            val baseDur = if (startTrack.durationMs > 0L) startTrack.durationMs else (latestTotalMsAudio - startTrack.offsetMs).coerceAtLeast(350L)
                            val finalTrack = if (didSnap) {
                                trimAudioTrackRight(startTrack, (snappedEnd - startTrack.offsetMs) - baseDur, latestTotalMsAudio)
                            } else candidate
                            latestOnSnapChanged(didSnap)
                            latestOnTooltipChanged(
                                TrimDragTooltip(
                                    durationMs = finalTrack.durationMs,
                                    edgeMs = finalTrack.offsetMs + finalTrack.durationMs,
                                    isStartEdge = false
                                )
                            )
                            latestOnWindowChange(finalTrack.offsetMs, finalTrack.durationMs, finalTrack.trimStartMs)
                        }
                    }
                    .testTag("timeline_audio_trim_right_${track.id}")
            )
        }
    }
}

@Composable
private fun TimelineClipTile(
    index: Int,
    clip: EditorClip,
    width: Dp,
    height: Dp = 64.dp,
    selected: Boolean,
    kineMasterMode: Boolean = false,
    selectedAccent: Color = Color(0xFF5EEAD4),
    pixelsPerSecPx: Float = 52f,
    playheadSourceMs: Long = 0L,
    mediaEngine: MediaEngine,
    onClick: () -> Unit,
    onTrimChanged: (startMs: Long, endMs: Long) -> Unit = { _, _ -> },
    onSnapGuideChanged: (Boolean) -> Unit = {},
    onTrimTooltipChanged: (TrimDragTooltip?) -> Unit = {}
) {
    val context = LocalContext.current
    val frameCount = if (kineMasterMode) (width.value / 56f).toInt().coerceIn(1, 6) else 1
    var thumbs by remember(clip.uriString, clip.isStillImage, frameCount) {
        mutableStateOf<List<Bitmap?>>(emptyList())
    }
    val trimStartBucket = clip.safeTrimStartMs / 500L
    val trimEndBucket = clip.safeTrimEndMs / 500L
    LaunchedEffect(clip.uriString, clip.isStillImage, frameCount, trimStartBucket, trimEndBucket) {
        if (thumbs.isNotEmpty()) {
            delay(220L)
        }
        thumbs = if (clip.isStillImage) {
            val single = withContext(Dispatchers.IO) {
                OverlayRenderer.decodeScaledBitmap(context, Uri.parse(clip.uriString), 220)
            }
            List(frameCount) { single }
        } else {
            val start = clip.safeTrimStartMs
            val span = (clip.safeTrimEndMs - start).coerceAtLeast(100L)
            (0 until frameCount).map { i ->
                val ratio = if (frameCount == 1) 0.2f else (i + 0.5f) / frameCount
                val tMs = safeCoerceLong(start + (span * ratio).toLong(), 0L, (clip.safeDurationMs - 80L).coerceAtLeast(0L))
                mediaEngine.getThumbnail(clip.uriString, tMs, maxWidth = 180)
            }
        }
    }

    val borderColor = when {
        selected && kineMasterMode -> selectedAccent
        selected -> MaterialTheme.colorScheme.primary
        else -> VideoMixTheme.colors.cardBorderSubtle
    }
    val shape = RoundedCornerShape(if (kineMasterMode) 4.dp else VmRadius.xs)

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(if (kineMasterMode) Color(0xFF0A0A0D) else VideoMixTheme.colors.surfaceSunken)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("timeline_clip_$index")
    ) {
        val loadedAny = thumbs.any { it != null }
        if (loadedAny) {
            Row(modifier = Modifier.fillMaxSize()) {
                thumbs.forEach { bmp ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        } else {
            Icon(
                imageVector = if (clip.isStillImage) VmIcons.Image else VmIcons.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (clip.keyframes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val clipDur = clip.outputDurationMs.coerceAtLeast(1L).toFloat()
                clip.keyframes.forEach { kf ->
                    val ratio = (kf.timeMs / clipDur).coerceIn(0.05f, 0.95f)
                    val cx = ratio * size.width
                    val cy = size.height * 0.48f
                    val r = 5.5f
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r, cy)
                        close()
                    }
                    drawPath(path, color = Color(0xFFFFD166))
                }
            }
        }

        // Teal grip trim/expand handles + live trim tooltip in both portrait and landscape modes
        if (selected) {
            val latestClipTrim by rememberUpdatedState(clip)
            val latestPxPerSecClip by rememberUpdatedState(pixelsPerSecPx)
            val latestPlayheadClip by rememberUpdatedState(playheadSourceMs)
            val latestOnTrimClip by rememberUpdatedState(onTrimChanged)
            val latestOnSnapClip by rememberUpdatedState(onSnapGuideChanged)
            val latestOnTooltipClip by rememberUpdatedState(onTrimTooltipChanged)
            val clipHandleW = 14.dp
            val minGapMs = if (clip.safeDurationMs <= 500L) clip.safeDurationMs / 2L else 350L

            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(clipHandleW)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .background(selectedAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141826))
                    )
                }
                Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp).padding(start = 1.dp)) {
                    val p = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(p, color = Color.White)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(clipHandleW)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(selectedAccent),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141826))
                )
            }

            if (!clip.isStillImage) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(28.dp)
                        .fillMaxHeight()
                        .zIndex(3f)
                        .pointerInput(clip.id, "clip_left_trim") {
                            var accumStartMs = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    accumStartMs = latestClipTrim.safeTrimStartMs.toFloat()
                                    latestOnSnapClip(false)
                                },
                                onDragEnd = {
                                    latestOnSnapClip(false)
                                    latestOnTooltipClip(null)
                                },
                                onDragCancel = {
                                    latestOnSnapClip(false)
                                    latestOnTooltipClip(null)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                                val pps = latestPxPerSecClip.takeIf { it.isFinite() && it > 0f } ?: 1f
                                val speed = latestClipTrim.safeSpeed.toFloat().takeIf { it.isFinite() && it >= 0.1f } ?: 1f
                                val maxStartLong = (latestClipTrim.safeTrimEndMs - minGapMs).coerceAtLeast(0L)
                                accumStartMs = safeCoerceFloat(accumStartMs + (dragAmount / pps) * 1000f * speed, 0f, maxStartLong.toFloat())
                                val (snapped, didSnap) = snapMsToPlayhead(accumStartMs.roundToLong(), latestPlayheadClip)
                                val nextStart = safeCoerceLong(snapped, 0L, maxStartLong)
                                latestOnSnapClip(didSnap)
                                latestOnTooltipClip(
                                    TrimDragTooltip(
                                        durationMs = ((latestClipTrim.safeTrimEndMs - nextStart) / speed).roundToLong().coerceAtLeast(0L),
                                        edgeMs = nextStart,
                                        isStartEdge = true
                                    )
                                )
                                latestOnTrimClip(nextStart, latestClipTrim.safeTrimEndMs)
                            }
                        }
                        .testTag("timeline_clip_trim_left_$index")
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .fillMaxHeight()
                        .zIndex(3f)
                        .pointerInput(clip.id, "clip_right_trim") {
                            var accumEndMs = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    accumEndMs = latestClipTrim.safeTrimEndMs.toFloat()
                                    latestOnSnapClip(false)
                                },
                                onDragEnd = {
                                    latestOnSnapClip(false)
                                    latestOnTooltipClip(null)
                                },
                                onDragCancel = {
                                    latestOnSnapClip(false)
                                    latestOnTooltipClip(null)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                                val pps = latestPxPerSecClip.takeIf { it.isFinite() && it > 0f } ?: 1f
                                val speed = latestClipTrim.safeSpeed.toFloat().takeIf { it.isFinite() && it >= 0.1f } ?: 1f
                                val safeDur = latestClipTrim.safeDurationMs.coerceAtLeast(1L)
                                val minEndLong = (latestClipTrim.safeTrimStartMs + minGapMs).coerceAtMost(safeDur)
                                accumEndMs = safeCoerceFloat(accumEndMs + (dragAmount / pps) * 1000f * speed, minEndLong.toFloat(), safeDur.toFloat())
                                val (snapped, didSnap) = snapMsToPlayhead(accumEndMs.roundToLong(), latestPlayheadClip)
                                val nextEnd = safeCoerceLong(snapped, minEndLong, safeDur)
                                latestOnSnapClip(didSnap)
                                latestOnTooltipClip(
                                    TrimDragTooltip(
                                        durationMs = ((nextEnd - latestClipTrim.safeTrimStartMs) / speed).roundToLong().coerceAtLeast(0L),
                                        edgeMs = nextEnd,
                                        isStartEdge = false
                                    )
                                )
                                latestOnTrimClip(latestClipTrim.safeTrimStartMs, nextEnd)
                            }
                        }
                        .testTag("timeline_clip_trim_right_$index")
                )
            }
        }

        val isClipMuted = clip.audioSettings.muted || clip.audioSettings.effectiveVolume <= 0.01f
        if (kineMasterMode) {
            // Subtle top-start mute icon + clip name label
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (isClipMuted) {
                    Icon(
                        imageVector = VmIcons.VolumeOff,
                        contentDescription = tr("مكتوم", "Muted"),
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = clip.name.substringBeforeLast('.').take(22),
                    fontSize = 9.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            if (isClipMuted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = if (selected) 16.dp else 4.dp, top = 3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = VmIcons.VolumeOff,
                        contentDescription = tr("مكتوم", "Muted"),
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (selected) 16.dp else 3.dp, top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (clip.isStillImage) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Icon(VmIcons.Freeze, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                    }
                }
                if (clip.speedRamp != SpeedRampPreset.UNIFORM) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("RAMP", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else if (!clip.isStillImage && abs(clip.safeSpeed - 1.0) > 0.01) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(VideoMixTheme.colors.scrimDark)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(String.format(Locale.US, "%.1f×", clip.safeSpeed), fontSize = 9.sp, color = Color.White)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(VideoMixTheme.colors.scrimDark)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${index + 1}. ${formatDuration(clip.outputDurationMs)}",
                    fontSize = 9.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TrimFilmstrip(
    clip: EditorClip,
    playheadMs: Long,
    mediaEngine: MediaEngine,
    onChanged: (startMs: Long, endMs: Long) -> Unit,
    stripHeight: Dp = VmSizes.trimStripHeight
) {
    val vmColors = VideoMixTheme.colors
    val frameCount = 9
    var frames by remember(clip.id, clip.uriString) { mutableStateOf<List<Bitmap?>>(emptyList()) }
    LaunchedEffect(clip.id, clip.uriString, clip.safeDurationMs) {
        frames = (0 until frameCount).map { idx ->
            val t = ((idx + 0.5) * clip.safeDurationMs / frameCount).toLong()
            mediaEngine.getThumbnail(clip.uriString, t, maxWidth = 140)
        }
    }

    val density = LocalDensity.current
    val handleWidthDp = VmSizes.trimHandleVisualWidth
    val handleWidthPx = with(density) { handleWidthDp.toPx() }
    val touchHalfWidthPx = with(density) { 24.dp.toPx() }
    val duration = clip.safeDurationMs.toFloat()
    val startRatio = (clip.safeTrimStartMs / duration).coerceIn(0f, 1f)
    val endRatio = (clip.safeTrimEndMs / duration).coerceIn(0f, 1f)
    val playheadRatio = (playheadMs / duration).coerceIn(0f, 1f)
    val minGapMs = if (clip.safeDurationMs <= 500L) clip.safeDurationMs / 2L else 250L

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(stripHeight)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(vmColors.studioCanvas)
            .border(1.dp, vmColors.studioCanvasBorder, RoundedCornerShape(VmRadius.sm))
    ) {
        val totalW = with(density) { maxWidth.toPx() }.coerceAtLeast(handleWidthPx * 2)
        val usableW = (totalW - handleWidthPx).coerceAtLeast(1f)
        val startX = startRatio * usableW
        val endX = endRatio * usableW
        val playheadX = playheadRatio * totalW

        Row(modifier = Modifier.fillMaxSize()) {
            val list = if (frames.isEmpty()) List(frameCount) { null } else frames
            list.forEach { bmp ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 0.5.dp)
                        .background(vmColors.studioFramePlaceholder)
                ) {
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(vmColors.trimShade, Offset.Zero, Size(startX + handleWidthPx / 2f, size.height))
            drawRect(vmColors.trimShade, Offset(endX + handleWidthPx / 2f, 0f), Size(size.width, size.height))
            val railW = (endX - startX).coerceAtLeast(0f)
            drawRect(vmColors.trimRail, Offset(startX + handleWidthPx / 2f, 4f), Size(railW, 7f))
            drawRect(vmColors.trimRail, Offset(startX + handleWidthPx / 2f, size.height - 11f), Size(railW, 7f))
            drawLine(color = Color.White, start = Offset(playheadX, 0f), end = Offset(playheadX, size.height), strokeWidth = 3f)
        }

        val latestStartX by rememberUpdatedState(startX)
        val latestEndX by rememberUpdatedState(endX)
        val latestUsableW by rememberUpdatedState(usableW)
        val latestClip by rememberUpdatedState(clip)
        val latestOnTrimChanged by rememberUpdatedState(onChanged)
        val latestDurationMs by rememberUpdatedState(duration)

        Box(
            modifier = Modifier
                .offset { IntOffset((startX + handleWidthPx / 2f - touchHalfWidthPx).roundToInt(), 0) }
                .size(width = VmSizes.minTouchTarget, height = stripHeight)
                .pointerInput(clip.id) {
                    var dragPx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragPx = latestStartX }
                    ) { change, dragAmount ->
                        change.consume()
                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                        val uw = latestUsableW.takeIf { it.isFinite() && it > 0f } ?: 1f
                        dragPx = safeCoerceFloat(dragPx + dragAmount, 0f, uw)
                        val rawMs = (dragPx / uw) * latestDurationMs
                        if (!rawMs.isFinite()) return@detectHorizontalDragGestures
                        val nextStart = safeCoerceLong(rawMs.roundToLong(), 0L, (latestClip.safeTrimEndMs - minGapMs).coerceAtLeast(0L))
                        latestOnTrimChanged(nextStart, latestClip.safeTrimEndMs)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = handleWidthDp, height = stripHeight)
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(vmColors.trimHandleSurface)
                    .border(1.dp, vmColors.trimHandleBorder, RoundedCornerShape(VmRadius.xs)),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(width = 4.dp, height = (stripHeight * 0.56f)).clip(CircleShape).background(vmColors.trimRail))
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((endX + handleWidthPx / 2f - touchHalfWidthPx).roundToInt(), 0) }
                .size(width = VmSizes.minTouchTarget, height = stripHeight)
                .pointerInput(clip.id) {
                    var dragPx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragPx = latestEndX }
                    ) { change, dragAmount ->
                        change.consume()
                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                        val uw = latestUsableW.takeIf { it.isFinite() && it > 0f } ?: 1f
                        dragPx = safeCoerceFloat(dragPx + dragAmount, 0f, uw)
                        val rawMs = (dragPx / uw) * latestDurationMs
                        if (!rawMs.isFinite()) return@detectHorizontalDragGestures
                        val safeDur = latestClip.safeDurationMs.coerceAtLeast(1L)
                        val minEndLong = (latestClip.safeTrimStartMs + minGapMs).coerceAtMost(safeDur)
                        val nextEnd = safeCoerceLong(rawMs.roundToLong(), minEndLong, safeDur)
                        latestOnTrimChanged(latestClip.safeTrimStartMs, nextEnd)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = handleWidthDp, height = stripHeight)
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(vmColors.trimHandleSurface)
                    .border(1.dp, vmColors.trimHandleBorder, RoundedCornerShape(VmRadius.xs)),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(width = 4.dp, height = (stripHeight * 0.56f)).clip(CircleShape).background(vmColors.trimRail))
            }
        }
    }
    }
}
