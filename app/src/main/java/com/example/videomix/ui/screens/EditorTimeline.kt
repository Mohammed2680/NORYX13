package com.example.videomix.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.videomix.data.MediaEngine
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.formatDuration
import com.example.videomix.ui.designsystem.VmAudioWaveform
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun EditorTimeline(
    draft: EditorDraft,
    mediaEngine: MediaEngine,
    onSelectClip: (Int) -> Unit,
    onTrimChanged: (startMs: Long, endMs: Long) -> Unit,
    onAddVideo: () -> Unit,
    onEditTransition: (Int) -> Unit
) {
    val selected = draft.selectedClip
    val vmColors = VideoMixTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("الخط الزمني", "Timeline"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDuration(draft.outputDurationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(VmSpacing.xs))
            FilledTonalIconButton(onClick = onAddVideo) {
                Icon(VmIcons.Add, contentDescription = tr("إضافة فيديو", "Add video"))
            }
        }

        if (draft.clips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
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
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(draft.clips, key = { _, clip -> clip.id }) { index, clip ->
                    TimelineClipTile(
                        index = index,
                        clip = clip,
                        selected = index == draft.selectedClipIndex,
                        mediaEngine = mediaEngine,
                        onClick = { onSelectClip(index) }
                    )
                    if (index < draft.clips.lastIndex) {
                        val boundarySettings = draft.transitionForBoundary(index)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            FilledTonalIconButton(onClick = { onEditTransition(index) }) {
                                Icon(
                                    imageVector = if (boundarySettings.isEnabled) VmIcons.Swap else VmIcons.Add,
                                    contentDescription = tr("تعديل الانتقال", "Edit transition"),
                                    modifier = Modifier.size(VmSizes.iconSm)
                                )
                            }
                            if (boundarySettings.isEnabled) {
                                Text(
                                    text = String.format(Locale.US, "%.1fs", boundarySettings.durationSeconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selected != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(selected.safeTrimStartMs),
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = tr("قص المقطع المحدد", "Trim selected clip"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDuration(selected.safeTrimEndMs),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TrimFilmstrip(
                clip = selected,
                mediaEngine = mediaEngine,
                onChanged = onTrimChanged
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = VmIcons.AudioWave,
                contentDescription = null,
                tint = vmColors.accentTeal,
                modifier = Modifier.size(VmSizes.iconSm)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = draft.musicName ?: tr(
                    "مسار الصوت الأصلي · موجة توضيحية",
                    "Original audio · illustrative waveform"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!draft.muteOriginal || !draft.musicUri.isNullOrBlank()) {
                Box(modifier = Modifier.width(86.dp)) {
                    VmAudioWaveform(height = 20.dp, color = vmColors.accentTeal)
                }
            }
        }
    }
}

@Composable
private fun TimelineClipTile(
    index: Int,
    clip: EditorClip,
    selected: Boolean,
    mediaEngine: MediaEngine,
    onClick: () -> Unit
) {
    var thumb by remember(clip.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(clip.uriString) {
        thumb = mediaEngine.getThumbnail(clip.uriString, 700L, maxWidth = 220)
    }

    Box(
        modifier = Modifier
            .size(width = 118.dp, height = 80.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(VideoMixTheme.colors.surfaceSunken)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else VideoMixTheme.colors.cardBorderSubtle,
                shape = RoundedCornerShape(VmRadius.sm)
            )
            .clickable(onClick = onClick)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = VmIcons.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(VideoMixTheme.colors.scrimDark)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%.1f×", clip.safeSpeed),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(VideoMixTheme.colors.scrimDark)
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = "${index + 1}. ${clip.name}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TrimFilmstrip(
    clip: EditorClip,
    mediaEngine: MediaEngine,
    onChanged: (startMs: Long, endMs: Long) -> Unit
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
    val minGapMs = if (clip.safeDurationMs <= 500L) clip.safeDurationMs / 2L else 250L

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(VmSizes.trimStripHeight)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(vmColors.studioCanvas)
            .border(1.dp, vmColors.studioCanvasBorder, RoundedCornerShape(VmRadius.sm))
    ) {
        val totalW = with(density) { maxWidth.toPx() }.coerceAtLeast(handleWidthPx * 2)
        val usableW = (totalW - handleWidthPx).coerceAtLeast(1f)
        val startX = startRatio * usableW
        val endX = endRatio * usableW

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
                    if (bmp != null) {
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
        }

        // Start handle (48dp wide accessible touch target over 20dp visual bar)
        Box(
            modifier = Modifier
                .offset { IntOffset((startX + handleWidthPx / 2f - touchHalfWidthPx).roundToInt(), 0) }
                .size(width = VmSizes.minTouchTarget, height = VmSizes.trimStripHeight)
                .pointerInput(clip.id, clip.safeTrimStartMs, clip.safeTrimEndMs, usableW) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val nextRatio = ((startX + dragAmount) / usableW).coerceIn(0f, 1f)
                        val nextStart = (nextRatio * duration).roundToLong()
                            .coerceIn(0L, (clip.safeTrimEndMs - minGapMs).coerceAtLeast(0L))
                        onChanged(nextStart, clip.safeTrimEndMs)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = handleWidthDp, height = VmSizes.trimStripHeight)
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(vmColors.trimHandleSurface)
                    .border(1.dp, vmColors.trimHandleBorder, RoundedCornerShape(VmRadius.xs)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(vmColors.trimRail)
                )
            }
        }

        // End handle (48dp wide accessible touch target over 20dp visual bar)
        Box(
            modifier = Modifier
                .offset { IntOffset((endX + handleWidthPx / 2f - touchHalfWidthPx).roundToInt(), 0) }
                .size(width = VmSizes.minTouchTarget, height = VmSizes.trimStripHeight)
                .pointerInput(clip.id, clip.safeTrimStartMs, clip.safeTrimEndMs, usableW) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val nextRatio = ((endX + dragAmount) / usableW).coerceIn(0f, 1f)
                        val nextEnd = (nextRatio * duration).roundToLong()
                            .coerceIn((clip.safeTrimStartMs + minGapMs).coerceAtMost(clip.safeDurationMs), clip.safeDurationMs)
                        onChanged(clip.safeTrimStartMs, nextEnd)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = handleWidthDp, height = VmSizes.trimStripHeight)
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(vmColors.trimHandleSurface)
                    .border(1.dp, vmColors.trimHandleBorder, RoundedCornerShape(VmRadius.xs)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(vmColors.trimRail)
                )
            }
        }
    }
}
