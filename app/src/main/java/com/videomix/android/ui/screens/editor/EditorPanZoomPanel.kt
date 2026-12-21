package com.videomix.android.ui.screens.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.VideoFrameSampler
import com.videomix.android.domain.EditorClip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Screenshot-matched Pan & Zoom panel (`تحريك وزوم`):
 * - Start Position card (active coral border)
 * - Center `=` Link toggle button
 * - End Position card
 * - Live zoom/pan sliders for the active endpoint
 */
@Composable
fun PanZoomPanelContent(
    clip: EditorClip,
    onUpdateClip: (EditorClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accentCoral = VideoMixTheme.colors.accentRose
    var editingEnd by remember(clip.id) { mutableStateOf(false) }

    // Fetch tiny start & end thumbnail frames for realistic preview cards
    var startThumb by remember(clip.id, clip.uriString, clip.safeTrimStartMs) { mutableStateOf<Bitmap?>(null) }
    var endThumb by remember(clip.id, clip.uriString, clip.safeTrimEndMs) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(clip.uriString, clip.safeTrimStartMs, clip.safeTrimEndMs, clip.isStillImage) {
        withContext(Dispatchers.IO) {
            if (clip.isStillImage) {
                val bmp = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(clip.uriString))?.use { stream ->
                        android.graphics.BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
                startThumb = bmp
                endThumb = bmp
            } else {
                val sampler = VideoFrameSampler(context, clip.uriString, maxDimension = 180, cacheCapacity = 2)
                try {
                    startThumb = sampler.frameAt(clip.safeTrimStartMs, loop = false, exactScrub = false)
                    endThumb = sampler.frameAt(clip.safeTrimEndMs, loop = false, exactScrub = false)
                } finally {
                    sampler.release()
                }
            }
        }
    }

    val activeZoom = if (editingEnd && !clip.panZoomLinked) clip.safeEndCropZoom else clip.safeCropZoom
    val activePanX = if (editingEnd && !clip.panZoomLinked) clip.endPanX else clip.panX
    val activePanY = if (editingEnd && !clip.panZoomLinked) clip.endPanY else clip.panY

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pan_zoom_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Header row with Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tr("تحريك وزوم", "Pan & Zoom"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (clip.cropZoom != 1f || clip.endCropZoom != 1f || clip.panX != 0f || clip.panY != 0f || !clip.panZoomLinked) {
                TextButton(
                    onClick = {
                        onUpdateClip(
                            clip.copy(
                                cropZoom = 1f,
                                panX = 0f,
                                panY = 0f,
                                endCropZoom = 1f,
                                endPanX = 0f,
                                endPanY = 0f,
                                panZoomLinked = true
                            )
                        )
                    },
                    modifier = Modifier.testTag("pan_zoom_reset")
                ) {
                    Text(tr("إعادة ضبط", "Reset"))
                }
            }
        }

        // Start card  [ = ]  End card matching screenshot 225312
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            PanZoomSlotCard(
                label = tr("بدء الموضع", "Start Position"),
                bitmap = startThumb,
                zoom = clip.safeCropZoom,
                panX = clip.panX,
                panY = clip.panY,
                selected = !editingEnd || clip.panZoomLinked,
                accentColor = accentCoral,
                onClick = { editingEnd = false },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pan_zoom_start_card")
            )

            // Center `=` Link toggle button
            Surface(
                shape = RoundedCornerShape(VmRadius.sm),
                color = if (clip.panZoomLinked) accentCoral.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .size(width = 52.dp, height = 48.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .border(
                        width = if (clip.panZoomLinked) 1.5.dp else 1.dp,
                        color = if (clip.panZoomLinked) accentCoral
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(VmRadius.sm)
                    )
                    .clickable {
                        val nextLinked = !clip.panZoomLinked
                        onUpdateClip(
                            if (nextLinked) {
                                clip.copy(
                                    panZoomLinked = true,
                                    endCropZoom = clip.safeCropZoom,
                                    endPanX = clip.panX,
                                    endPanY = clip.panY
                                )
                            } else {
                                clip.copy(
                                    panZoomLinked = false,
                                    endCropZoom = if (clip.endCropZoom == clip.safeCropZoom) {
                                        (clip.safeCropZoom + 0.2f).coerceAtMost(3f)
                                    } else clip.safeEndCropZoom
                                )
                            }
                        )
                    }
                    .testTag("pan_zoom_link_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "=",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (clip.panZoomLinked) accentCoral else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            PanZoomSlotCard(
                label = tr("إنهاء الموضع", "End Position"),
                bitmap = endThumb,
                zoom = if (clip.panZoomLinked) clip.safeCropZoom else clip.safeEndCropZoom,
                panX = if (clip.panZoomLinked) clip.panX else clip.endPanX,
                panY = if (clip.panZoomLinked) clip.panY else clip.endPanY,
                selected = editingEnd || clip.panZoomLinked,
                accentColor = accentCoral,
                onClick = { editingEnd = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pan_zoom_end_card")
            )
        }

        Text(
            text = if (clip.panZoomLinked) {
                tr("الموضعان مرتبطان (=). اضغط على = لفصل البداية عن النهاية.", "Positions linked (=). Tap = to animate start to end.")
            } else if (!editingEnd) {
                tr("تعديل إطار البداية", "Editing Start frame")
            } else {
                tr("تعديل إطار النهاية", "Editing End frame")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        VmValueSlider(
            label = tr("التقريب (Zoom)", "Zoom"),
            value = activeZoom,
            valueRange = 1.0f..3.0f,
            valueText = String.format(Locale.US, "%.2f×", activeZoom),
            onValueChange = { z ->
                onUpdateClip(
                    if (clip.panZoomLinked) {
                        clip.copy(cropZoom = z, endCropZoom = z)
                    } else if (!editingEnd) {
                        clip.copy(cropZoom = z)
                    } else {
                        clip.copy(endCropZoom = z)
                    }
                )
            }
        )
        VmValueSlider(
            label = tr("تحريك أفقي (Pan X)", "Pan X"),
            value = activePanX,
            valueRange = -1.0f..1.0f,
            valueText = "${(activePanX * 100).toInt()}%",
            onValueChange = { px ->
                onUpdateClip(
                    if (clip.panZoomLinked) {
                        clip.copy(panX = px, endPanX = px)
                    } else if (!editingEnd) {
                        clip.copy(panX = px)
                    } else {
                        clip.copy(endPanX = px)
                    }
                )
            }
        )
        VmValueSlider(
            label = tr("تحريك عمودي (Pan Y)", "Pan Y"),
            value = activePanY,
            valueRange = -1.0f..1.0f,
            valueText = "${(activePanY * 100).toInt()}%",
            onValueChange = { py ->
                onUpdateClip(
                    if (clip.panZoomLinked) {
                        clip.copy(panY = py, endPanY = py)
                    } else if (!editingEnd) {
                        clip.copy(panY = py)
                    } else {
                        clip.copy(endPanY = py)
                    }
                )
            }
        )
    }
}

@Composable
private fun PanZoomSlotCard(
    label: String,
    bitmap: Bitmap?,
    zoom: Float,
    panX: Float,
    panY: Float,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(Color.Black)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accentColor else Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(VmRadius.sm)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX * size.width * 0.25f
                            translationY = panY * size.height * 0.25f
                        }
                )
            } else {
                Icon(
                    imageVector = VmIcons.AspectRatio,
                    contentDescription = label,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
