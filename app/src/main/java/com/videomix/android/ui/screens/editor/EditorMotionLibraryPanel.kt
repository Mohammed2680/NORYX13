package com.videomix.android.ui.screens.editor

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.MotionCategory
import com.videomix.android.data.OpenSourceMotionLibrary
import com.videomix.android.data.OpenSourceMotionMeta
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.MotionPreset
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale

/**
 * Searchable, categorized Open-Source Motion Library (`مكتبة الحركات`) with live animated mini-previews
 * driven by the exact same [OpenSourceMotionLibrary.evaluate] math used in preview & Media3 export.
 * Zero star/favorite buttons for a clean, uncluttered UX.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorMotionLibraryPanel(
    clip: EditorClip,
    onUpdateClip: (EditorClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    var selectedCategory by remember { mutableStateOf(MotionCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val itemsToShow = remember(searchQuery, selectedCategory) {
        OpenSourceMotionLibrary.search(searchQuery, selectedCategory)
    }

    val transition = rememberInfiniteTransition(label = "motion_library_preview")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "motion_progress"
    )
    val previewTimeMs = (progress * 2200f).toLong()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("motion_library_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("مكتبة الحركات (${OpenSourceMotionLibrary.entries.size})", "Motion Library (${OpenSourceMotionLibrary.entries.size})"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "MIT",
                style = MaterialTheme.typography.labelSmall,
                color = accentCoral,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(tr("ابحث في الحركات…", "Search motions…"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(VmIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(VmIcons.Close, contentDescription = tr("مسح البحث", "Clear search"), modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("motion_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(MotionCategory.entries, key = { it.name }) { cat ->
                VmChip(
                    label = if (isArabic) cat.labelAr else cat.labelEn,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    maxItemsInEachRow = 2
                ) {
                    itemsToShow.forEach { meta ->
                        val selected = clip.motionPreset == meta.preset
                        MotionPreviewCard(
                            meta = meta,
                            isArabic = isArabic,
                            selected = selected,
                            accentColor = accentCoral,
                            progress = progress,
                            timeMs = previewTimeMs,
                            onClick = { onUpdateClip(clip.copy(motionPreset = meta.preset)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MotionPreviewCard(
    meta: OpenSourceMotionMeta,
    isArabic: Boolean,
    selected: Boolean,
    accentColor: Color,
    progress: Float,
    timeMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sample = OpenSourceMotionLibrary.evaluate(meta.preset, progress, timeMs)
    val gradient = motionGradient(meta.category)

    Column(
        modifier = modifier
            .heightIn(min = 90.dp)
            .clickable(onClick = onClick)
            .testTag("motion_preset_${meta.preset.name.lowercase(Locale.US)}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.48f)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(Brush.linearGradient(gradient))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accentColor else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(VmRadius.sm)
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 28.dp)
                    .graphicsLayer {
                        scaleX = sample.scaleX.coerceIn(0.65f, 1.45f)
                        scaleY = sample.scaleY.coerceIn(0.65f, 1.45f)
                        translationX = sample.tx * 70f
                        translationY = sample.ty * 46f
                        rotationZ = sample.rotationZ
                        rotationY = sample.rotationY
                        cameraDistance = 12f * density.density
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (meta.preset == MotionPreset.NONE) VmIcons.Movie else VmIcons.Sparkle,
                    contentDescription = null,
                    tint = gradient.first(),
                    modifier = Modifier.size(16.dp)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Check,
                        contentDescription = tr("مفعّل", "Active"),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (isArabic) meta.labelAr else meta.labelEn,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${meta.sourceRepo} · ${meta.license}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun motionGradient(category: MotionCategory): List<Color> = when (category) {
    MotionCategory.CINEMATIC -> listOf(Color(0xFF1E3A8A), Color(0xFF38BDF8))
    MotionCategory.KINETIC -> listOf(Color(0xFF9F1239), Color(0xFFFB7185))
    MotionCategory.FLOAT_3D -> listOf(Color(0xFF4C1D95), Color(0xFFA78BFA))
    MotionCategory.REVEAL -> listOf(Color(0xFF0F766E), Color(0xFF2DD4BF))
    MotionCategory.ALL -> listOf(Color(0xFF334155), Color(0xFF64748B))
}
