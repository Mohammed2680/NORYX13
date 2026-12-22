package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.OpenSourceClipGraphicsLibrary
import com.videomix.android.domain.ClipGraphicPreset
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale

/**
 * Separated `رسومات كليب` (Clip Graphics) browser matching screenshot 225415.
 * Every preset renders a real frame/title graphic overlay in both live preview and Media3 export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipGraphicsPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    val clip = draft.selectedClip ?: return
    val updateClip: (EditorClip) -> Unit = { next ->
        val updated = draft.clips.toMutableList()
        val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
        updated[idx] = next
        onDraftChange(draft.copy(clips = updated))
    }

    val categories = remember(isArabic) {
        val all = trSync(isArabic, "الكل", "All")
        listOf(all) + ClipGraphicPreset.entries
            .filter { it != ClipGraphicPreset.NONE }
            .map { if (isArabic) it.categoryAr else it.categoryEn }
            .distinct()
    }
    var selectedCategory by remember(isArabic) { mutableStateOf(categories.first()) }
    var sortAlpha by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val itemsToShow = remember(selectedCategory, sortAlpha, searchQuery, isArabic, categories) {
        val catParam = if (selectedCategory == categories.first()) null else selectedCategory
        OpenSourceClipGraphicsLibrary.filter(
            category = catParam,
            query = searchQuery,
            isArabic = isArabic,
            sortAlpha = sortAlpha
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clip_graphics_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr(
                    "رسومات كليب (${ClipGraphicPreset.entries.size})",
                    "Clip Graphics (${ClipGraphicPreset.entries.size})"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "MIT",
                style = MaterialTheme.typography.labelSmall,
                color = accentCoral,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = VmSpacing.xs)
            )
            IconButton(
                onClick = { sortAlpha = !sortAlpha },
                modifier = Modifier.testTag("clip_graphics_sort")
            ) {
                Icon(
                    imageVector = VmIcons.Sort,
                    contentDescription = tr("ترتيب", "Sort"),
                    tint = if (sortAlpha) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(tr("ابحث في قوالب رسومات كليب…", "Search clip graphics templates…"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                .testTag("clip_graphics_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(categories) { cat ->
                VmChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        if (clip.clipGraphic != ClipGraphicPreset.NONE) {
            OutlinedTextField(
                value = clip.clipGraphicText,
                onValueChange = { updateClip(clip.copy(clipGraphicText = it)) },
                label = { Text(tr("نص العنوان داخل الإطار", "Graphic Title Text")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clip_graphic_text_input")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    maxItemsInEachRow = 2
                ) {
                    itemsToShow.forEach { preset ->
                        val selected = clip.clipGraphic == preset
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 76.dp)
                                .clickable { updateClip(clip.copy(clipGraphic = preset)) }
                                .testTag("clip_graphic_${preset.name.lowercase(Locale.US)}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.4f)
                                    .clip(RoundedCornerShape(VmRadius.sm))
                                    .background(Brush.linearGradient(clipGraphicColors(preset)))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accentCoral else Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(VmRadius.sm)
                                    )
                            ) {
                                ClipGraphicMiniPreview(preset = preset, modifier = Modifier.fillMaxSize())
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(4.dp)
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(accentCoral),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(VmIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (isArabic) preset.labelAr else preset.labelEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipGraphicMiniPreview(preset: ClipGraphicPreset, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (preset) {
            ClipGraphicPreset.NONE -> Unit
            ClipGraphicPreset.TITLE_CINEMA -> {
                drawRect(Color.Black.copy(alpha = 0.8f), Offset.Zero, Size(w, h * 0.22f))
                drawRect(Color.Black.copy(alpha = 0.8f), Offset(0f, h * 0.78f), Size(w, h * 0.22f))
            }
            ClipGraphicPreset.TITLE_LOWER_THIRD -> {
                drawRect(Color(0xFFE11D48), Offset(w * 0.08f, h * 0.68f), Size(w * 0.62f, h * 0.18f))
            }
            ClipGraphicPreset.FILM_STYLE -> {
                drawRect(Color.Black.copy(alpha = 0.85f), Offset.Zero, Size(w * 0.12f, h))
                drawRect(Color.Black.copy(alpha = 0.85f), Offset(w * 0.88f, 0f), Size(w * 0.12f, h))
            }
            ClipGraphicPreset.POLAROID -> {
                drawRect(Color.White.copy(alpha = 0.9f), Offset.Zero, Size(w, h * 0.08f))
                drawRect(Color.White.copy(alpha = 0.9f), Offset(0f, h * 0.78f), Size(w, h * 0.22f))
                drawRect(Color.White.copy(alpha = 0.9f), Offset.Zero, Size(w * 0.08f, h))
                drawRect(Color.White.copy(alpha = 0.9f), Offset(w * 0.92f, 0f), Size(w * 0.08f, h))
            }
            ClipGraphicPreset.OUTLINE_FRAME, ClipGraphicPreset.ORNATE_FRAME -> {
                drawRect(
                    color = if (preset == ClipGraphicPreset.ORNATE_FRAME) Color(0xFFFBBF24) else Color.White,
                    topLeft = Offset(8f, 8f),
                    size = Size(w - 16f, h - 16f),
                    style = Stroke(width = 3f)
                )
            }
            ClipGraphicPreset.VLOG_STYLE -> {
                drawCircle(Color(0xFFEF4444), radius = 6f, center = Offset(w * 0.16f, h * 0.18f))
                drawRect(Color.White.copy(alpha = 0.7f), Offset(6f, 6f), Size(w - 12f, h - 12f), style = Stroke(1.5f))
            }
            ClipGraphicPreset.MODERN_GRID -> {
                drawLine(Color.White.copy(alpha = 0.45f), Offset(w / 3f, 0f), Offset(w / 3f, h), 1.5f)
                drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), 1.5f)
                drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, h / 2f), Offset(w, h / 2f), 1.5f)
            }
            ClipGraphicPreset.TIMELINE_BAR -> {
                drawRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.1f, h * 0.8f), Size(w * 0.8f, 5f))
                drawRect(Color(0xFFE11D48), Offset(w * 0.1f, h * 0.8f), Size(w * 0.45f, 5f))
            }
            ClipGraphicPreset.BREAKING_NEWS -> {
                drawRect(Color(0xFF0F172A), Offset(0f, h * 0.72f), Size(w, h * 0.24f))
                drawRect(Color(0xFFFACC15), Offset(0f, h * 0.70f), Size(w, 3f))
                drawRect(Color(0xFFDC2626), Offset(w * 0.06f, h * 0.56f), Size(w * 0.30f, h * 0.16f))
            }
            ClipGraphicPreset.CYBERPUNK_HUD -> {
                val cyan = Color(0xFF00E5FF)
                val arm = minOf(w, h) * 0.26f
                drawLine(cyan, Offset(6f, 6f), Offset(6f + arm, 6f), 3f)
                drawLine(cyan, Offset(6f, 6f), Offset(6f, 6f + arm), 3f)
                drawLine(Color(0xFFFF2A85), Offset(w - 6f, h - 6f), Offset(w - 6f - arm, h - 6f), 3f)
                drawLine(Color(0xFFFF2A85), Offset(w - 6f, h - 6f), Offset(w - 6f, h - 6f - arm), 3f)
            }
            ClipGraphicPreset.VHS_CAMCORDER -> {
                drawCircle(Color(0xFFEF4444), 5f, Offset(w * 0.14f, h * 0.18f))
                drawRect(Color.White.copy(alpha = 0.75f), Offset(w * 0.24f, h * 0.14f), Size(w * 0.24f, 5f))
                drawRect(Color.White.copy(alpha = 0.65f), Offset(w * 0.10f, h * 0.80f), Size(w * 0.32f, 5f))
            }
            ClipGraphicPreset.PODCAST_WAVE -> {
                val bars = 10
                val step = (w * 0.76f) / bars
                val hs = floatArrayOf(0.3f, 0.7f, 0.45f, 0.9f, 1f, 0.6f, 0.8f, 0.4f, 0.7f, 0.35f)
                for (i in 0 until bars) {
                    val bh = h * 0.34f * hs[i]
                    drawRect(Color(0xFF22D3EE), Offset(w * 0.12f + i * step, (h - bh) / 2f), Size(step * 0.55f, bh))
                }
            }
            ClipGraphicPreset.MAGAZINE_COVER -> {
                drawRect(Color.White, Offset(5f, 5f), Size(w - 10f, h - 10f), style = Stroke(4f))
                drawRect(Color.White.copy(alpha = 0.85f), Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, 7f))
            }
            ClipGraphicPreset.SOCIAL_STORY -> {
                repeat(4) { i ->
                    drawRect(if (i < 2) Color.White else Color.White.copy(alpha = 0.4f), Offset(w * 0.08f + i * (w * 0.22f), h * 0.12f), Size(w * 0.18f, 3.5f))
                }
                drawRect(Color.White.copy(alpha = 0.9f), Offset(w * 0.20f, h * 0.76f), Size(w * 0.60f, h * 0.14f))
            }
            ClipGraphicPreset.NEON_CORNERS -> {
                val brush = Brush.linearGradient(listOf(Color(0xFFFF0080), Color(0xFF00DFD8)))
                drawRect(brush = brush, topLeft = Offset(7f, 7f), size = Size(w - 14f, h - 14f), style = Stroke(3.5f))
            }
            ClipGraphicPreset.COMIC_POP -> {
                drawRect(Color.Black, Offset(4f, 4f), Size(w - 8f, h - 8f), style = Stroke(3.5f))
                drawRect(Color(0xFFFACC15), Offset(w * 0.16f, h * 0.64f), Size(w * 0.68f, h * 0.24f))
                drawRect(Color.Black, Offset(w * 0.16f, h * 0.64f), Size(w * 0.68f, h * 0.24f), style = Stroke(2f))
            }
            ClipGraphicPreset.GOLD_WEDDING -> {
                drawRect(Color(0xFFEAB308), Offset(6f, 6f), Size(w - 12f, h - 12f), style = Stroke(2.5f))
                drawRect(Color(0xFFFDE68A).copy(alpha = 0.75f), Offset(11f, 11f), Size(w - 22f, h - 22f), style = Stroke(1.2f))
            }
            ClipGraphicPreset.TRAVEL_STAMP -> {
                drawCircle(Color(0xFFF43F5E), minOf(w, h) * 0.22f, Offset(w * 0.76f, h * 0.30f), style = Stroke(2.5f))
                drawRect(Color(0xFF0C4A6E), Offset(w * 0.08f, h * 0.70f), Size(w * 0.56f, h * 0.18f))
            }
            ClipGraphicPreset.QUOTE_CARD -> {
                drawRect(Color(0xCC0F172A), Offset(w * 0.10f, h * 0.58f), Size(w * 0.80f, h * 0.30f))
                drawRect(Color(0xFF8B5CF6), Offset(w * 0.14f, h * 0.64f), Size(4f, h * 0.18f))
            }
            ClipGraphicPreset.SPORTS_SCORE -> {
                drawRect(Color(0xFF0F172A), Offset(w * 0.08f, h * 0.14f), Size(w * 0.64f, h * 0.20f))
                drawRect(Color(0xFF2563EB), Offset(w * 0.08f, h * 0.14f), Size(w * 0.10f, h * 0.20f))
                drawRect(Color(0xFFDC2626), Offset(w * 0.62f, h * 0.14f), Size(w * 0.10f, h * 0.20f))
            }
            else -> {
                drawRect(Color.White.copy(alpha = 0.6f), Offset(w * 0.15f, h * 0.7f), Size(w * 0.7f, 6f))
            }
        }
    }
}

private fun clipGraphicColors(preset: ClipGraphicPreset): List<Color> = when (preset) {
    ClipGraphicPreset.NONE -> listOf(Color(0xFF32343D), Color(0xFF4B4E5B))
    ClipGraphicPreset.HEART_TUNNEL, ClipGraphicPreset.LOVE_STORY -> listOf(Color(0xFF9D174D), Color(0xFFF472B6))
    ClipGraphicPreset.POWERFUL, ClipGraphicPreset.PROMO_BADGE -> listOf(Color(0xFFDC2626), Color(0xFFF59E0B))
    ClipGraphicPreset.TRAVEL, ClipGraphicPreset.VLOG_STYLE, ClipGraphicPreset.TRAVEL_STAMP -> listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
    ClipGraphicPreset.ORNATE_FRAME, ClipGraphicPreset.FILM_STYLE, ClipGraphicPreset.GOLD_WEDDING -> listOf(Color(0xFF27272A), Color(0xFF92400E))
    ClipGraphicPreset.EMOTIONAL, ClipGraphicPreset.CUTE_NOTES, ClipGraphicPreset.QUOTE_CARD -> listOf(Color(0xFF6D28D9), Color(0xFFC4B5FD))
    ClipGraphicPreset.BREAKING_NEWS, ClipGraphicPreset.SPORTS_SCORE -> listOf(Color(0xFF1E293B), Color(0xFFDC2626))
    ClipGraphicPreset.CYBERPUNK_HUD, ClipGraphicPreset.NEON_CORNERS -> listOf(Color(0xFF0F172A), Color(0xFF7928CA))
    ClipGraphicPreset.VHS_CAMCORDER -> listOf(Color(0xFF3F3F46), Color(0xFF71717A))
    ClipGraphicPreset.PODCAST_WAVE -> listOf(Color(0xFF0E7490), Color(0xFF111827))
    ClipGraphicPreset.MAGAZINE_COVER -> listOf(Color(0xFF18181B), Color(0xFF52525B))
    ClipGraphicPreset.SOCIAL_STORY -> listOf(Color(0xFFDB2777), Color(0xFFF97316))
    ClipGraphicPreset.COMIC_POP -> listOf(Color(0xFF2563EB), Color(0xFFFACC15))
    else -> listOf(Color(0xFF334155), Color(0xFF64748B))
}

/**
 * Separated `معلومات` (Clip Info) panel displaying real technical metadata for the selected clip.
 */
@Composable
fun ClipInfoPanelContent(clip: EditorClip) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clip_info_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr("معلومات المقطع", "Clip Info"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        InfoRow(tr("الاسم", "Name"), clip.name)
        InfoRow(tr("النوع", "Type"), if (clip.isStillImage) tr("صورة ثابتة", "Still Image") else tr("فيديو", "Video"))
        InfoRow(tr("الأبعاد", "Resolution"), "${clip.width} × ${clip.height}")
        InfoRow(tr("المدة الأصلية", "Source Duration"), formatDuration(clip.safeDurationMs))
        InfoRow(tr("المدة بعد القص والسرعة", "Output Duration"), formatDuration(clip.outputDurationMs))
        InfoRow(tr("التدوير", "Rotation"), "${clip.safeRotation}°")
        InfoRow(tr("السرعة", "Speed"), String.format(Locale.US, "%.2f×", clip.safeSpeed))
        InfoRow(tr("الصوت", "Audio"), if (clip.hasAudio) tr("متوفر", "Available") else tr("غير متوفر", "None"))
        if (clip.reversed) {
            InfoRow(tr("الاتجاه", "Direction"), tr("معكوس", "Reversed"))
        }
        if (clip.clipGraphic != ClipGraphicPreset.NONE) {
            InfoRow(tr("رسومات كليب", "Clip Graphic"), if (isArabic) clip.clipGraphic.labelAr else clip.clipGraphic.labelEn)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}

private fun trSync(isArabic: Boolean, ar: String, en: String): String = if (isArabic) ar else en
