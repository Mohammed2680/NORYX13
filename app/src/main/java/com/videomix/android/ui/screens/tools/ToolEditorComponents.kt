package com.videomix.android.ui.screens.tools

import android.graphics.Bitmap
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.videomix.android.data.MediaEngine
import com.videomix.android.data.PublishedMedia
import com.videomix.android.domain.ToolKind
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.readableSize
import com.videomix.android.ui.designsystem.VmBadge
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmCard
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSectionHeader
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.screens.SelectedToolVideo
import com.videomix.android.ui.theme.VideoMixTheme

@Composable
fun ToolEmptyPickerCard(
    title: String,
    icon: ImageVector,
    isMerge: Boolean,
    onPick: () -> Unit
) {
    VmCard(padding = PaddingValues(VmSpacing.xl)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(VmSpacing.md))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(VmSpacing.xs))
            Text(
                text = tr(
                    "اختر ملفًا من جهازك لبدء العملية. لن يتم تعديل الملف الأصلي أبدًا.",
                    "Choose a file from your device to begin. Your original file stays untouched."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(VmSpacing.lg))
            VmButton(
                label = if (isMerge) {
                    tr("اختر مقطعين أو أكثر", "Choose two or more videos")
                } else {
                    tr("اختيار فيديو", "Choose a video")
                },
                icon = VmIcons.VideoLibrary,
                onClick = onPick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_video_button")
            )
        }
    }
}

@Composable
fun ToolVideoPreviewCard(
    player: ExoPlayer,
    isPlaying: Boolean,
    currentPosMs: Long,
    durationMs: Long,
    displayTitle: String,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val vmColors = VideoMixTheme.colors
    VmCard(padding = PaddingValues(VmSpacing.sm)) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(VmRadius.md))
                    .background(vmColors.studioCanvas),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = player
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(vmColors.scrimDark)
                ) {
                    Icon(
                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                        contentDescription = tr("تشغيل", "Play"),
                        tint = Color.White,
                        modifier = Modifier.size(VmSizes.iconXl)
                    )
                }
            }
            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            Slider(
                value = if (durationMs > 0L) currentPosMs.coerceIn(0L, durationMs).toFloat() else 0f,
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                enabled = durationMs > 0L
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatDuration(currentPosMs)} / ${formatDuration(durationMs)}",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(VmSpacing.sm))
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ToolMergeListCard(
    videos: List<SelectedToolVideo>,
    onAddMore: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VmSectionHeader(
                    title = tr("ترتيب المقاطع", "Clip order"),
                    countBadge = videos.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onAddMore) {
                    Icon(
                        imageVector = VmIcons.AddCircle,
                        contentDescription = tr("إضافة مقاطع", "Add clips"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (videos.size < 2) {
                VmStatusBanner(
                    tone = VmStatusTone.Warning,
                    text = tr(
                        "أضف مقطعًا آخر على الأقل لتفعيل الدمج.",
                        "Add at least one more video clip to enable merging."
                    )
                )
            }
            videos.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xs, bottom = VmSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(VmSpacing.xs))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.metadata.displayName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${formatDuration(item.metadata.durationMs)} · ${readableSize(item.metadata.fileSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onMoveUp(idx) }, enabled = idx > 0) {
                        Icon(VmIcons.MoveUp, contentDescription = tr("لأعلى", "Move up"))
                    }
                    IconButton(onClick = { onMoveDown(idx) }, enabled = idx < videos.lastIndex) {
                        Icon(VmIcons.MoveDown, contentDescription = tr("لأسفل", "Move down"))
                    }
                    IconButton(onClick = { onRemove(idx) }, enabled = videos.size > 1) {
                        Icon(VmIcons.Close, contentDescription = tr("حذف", "Remove"))
                    }
                }
            }
        }
    }
}

@Composable
fun ToolFilmstripRow(
    uriString: String,
    durationMs: Long,
    mediaEngine: MediaEngine
) {
    val vmColors = VideoMixTheme.colors
    var frames by remember(uriString) { mutableStateOf<List<Bitmap?>>(emptyList()) }
    LaunchedEffect(uriString, durationMs) {
        val count = 7
        val safeDur = durationMs.coerceAtLeast(1000L)
        frames = (0 until count).map { idx ->
            val time = ((idx + 0.5) * safeDur / count).toLong()
            mediaEngine.getThumbnail(uriString, time, maxWidth = 180)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(vmColors.studioCanvas),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val list = if (frames.isEmpty()) List(7) { null } else frames
        list.forEach { bmp ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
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
}

@Composable
fun ToolResultCard(
    kind: ToolKind,
    outputs: List<PublishedMedia>,
    sourceSizeBytes: Long,
    encoderLabel: String?,
    onShare: (PublishedMedia) -> Unit
) {
    val vmColors = VideoMixTheme.colors
    VmCard(borderColor = vmColors.success.copy(alpha = 0.35f)) {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = VmIcons.Success,
                    contentDescription = null,
                    tint = vmColors.success,
                    modifier = Modifier.size(VmSizes.iconLg)
                )
                Spacer(modifier = Modifier.width(VmSpacing.xs))
                Text(
                    text = tr("اكتملت المعالجة بنجاح", "Processing complete"),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            VmStatusBanner(
                tone = VmStatusTone.Success,
                icon = VmIcons.Folder,
                text = tr(
                    "مكان الحفظ: الملفات > VideMix (Movies للفيديو و Music للصوت)",
                    "Saved in Files > VideMix (Movies for video, Music for audio)"
                )
            )
            if (kind == ToolKind.COMPRESS && sourceSizeBytes > 0L && outputs.isNotEmpty()) {
                val outSz = outputs.first().sizeBytes
                val saved = sourceSizeBytes - outSz
                val pct = if (saved > 0) ((saved * 100.0) / sourceSizeBytes).toInt() else 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    Text(
                        text = "${readableSize(sourceSizeBytes)} → ${readableSize(outSz)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (pct > 0) {
                        VmBadge(
                            text = "-$pct%",
                            containerColor = vmColors.successContainer,
                            contentColor = vmColors.onSuccessContainer
                        )
                    }
                }
            }
            if (!encoderLabel.isNullOrBlank()) {
                Text(
                    text = "${tr("الترميز", "Encoder")}: $encoderLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            outputs.forEach { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xs, bottom = VmSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (file.isAudio) VmIcons.AudioWave else VmIcons.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(VmSizes.iconMd)
                    )
                    Spacer(modifier = Modifier.width(VmSpacing.xs))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.displayName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = readableSize(file.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onShare(file) }) {
                        Icon(VmIcons.Share, contentDescription = tr("مشاركة", "Share"))
                    }
                }
            }
        }
    }
}
