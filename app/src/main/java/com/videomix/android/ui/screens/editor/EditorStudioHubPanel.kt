package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

/**
 * 100% original VideoMix Studio Hub replacing the legacy circular wheel.
 * Matches the app's Home/Tools Bento card system using Midnight-Slate, Indigo, and Teal tokens.
 * Features zero mimicry of external circular editor menus and scrolls independently.
 */
@Composable
fun EditorStudioHubPanel(
    isPlaying: Boolean,
    hasClip: Boolean,
    screenFlipped: Boolean,
    aspectRatioLabel: String,
    onTogglePlay: () -> Unit,
    onAddMedia: () -> Unit,
    onOpenAddLayer: () -> Unit,
    onAddAudio: () -> Unit,
    onAddText: () -> Unit,
    onAddSticker: () -> Unit,
    onAddEffect: () -> Unit,
    onAddDrawing: () -> Unit,
    onFlipScreen: () -> Unit,
    onOpenProjectSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("studio_hub_panel"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact studio header row: Brand title + Project Aspect Ratio pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = VmSpacing.sm, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(vmColors.accentTeal)
                    )
                    Text(
                        text = tr("أدوات الاستوديو", "Studio Hub"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenProjectSettings)
                        .testTag("hub_project_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VmRadius.pill))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(VmRadius.pill))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = VmIcons.AspectRatio,
                            contentDescription = tr("إعدادات المشروع", "Project Settings"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = aspectRatioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))

            // Independently scrollable Bento quick-add grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                // Primary row: Media (Indigo Hero) & Add Layer (Teal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    StudioHeroTile(
                        label = tr("الوسائط", "Media"),
                        subtitle = tr("فيديو / صورة", "Video / Photo"),
                        icon = VmIcons.VideoLibrary,
                        brush = Brush.linearGradient(
                            listOf(vmColors.heroStart, vmColors.heroMid)
                        ),
                        borderColor = vmColors.heroAccentGlow.copy(alpha = 0.45f),
                        contentColor = Color.White,
                        tag = "hub_media_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddMedia
                    )
                    StudioHeroTile(
                        label = tr("طبقة جديدة", "Add Layer"),
                        subtitle = tr("تراكب متعدد", "Multi-track"),
                        icon = VmIcons.Layers,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF0E473F), Color(0xFF12343B))
                        ),
                        borderColor = vmColors.accentTeal.copy(alpha = 0.45f),
                        contentColor = Color(0xFFD6FAF4),
                        tag = "hub_layer_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAddLayer
                    )
                }

                // 2-column Bento grid matching the rest of VideoMix Tools
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    StudioBentoTile(
                        label = tr("تأثيرات FX", "FX Layer"),
                        icon = VmIcons.MagicFx,
                        accent = MaterialTheme.colorScheme.primary,
                        tag = "hub_fx_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddEffect
                    )
                    StudioBentoTile(
                        label = tr("الصوت", "Audio"),
                        icon = VmIcons.MusicNote,
                        accent = vmColors.accentTeal,
                        tag = "hub_audio_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddAudio
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    StudioBentoTile(
                        label = tr("نص", "Text"),
                        icon = VmIcons.Text,
                        accent = vmColors.accentAmber,
                        tag = "hub_text_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddText
                    )
                    StudioBentoTile(
                        label = tr("ملصقات", "Stickers"),
                        icon = VmIcons.Sticker,
                        accent = Color(0xFFF472B6),
                        tag = "hub_sticker_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddSticker
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    StudioBentoTile(
                        label = tr("رسم حر", "Draw"),
                        icon = VmIcons.Brush,
                        accent = Color(0xFF7DD3FC),
                        tag = "hub_draw_button",
                        modifier = Modifier.weight(1f),
                        onClick = onAddDrawing
                    )
                    StudioBentoTile(
                        label = if (screenFlipped) tr("معكوس ✓", "Mirrored ✓") else tr("قلب الشاشة", "Flip View"),
                        icon = VmIcons.Flip,
                        accent = if (screenFlipped) vmColors.accentTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                        active = screenFlipped,
                        enabled = hasClip,
                        tag = "hub_flip_button",
                        modifier = Modifier.weight(1f),
                        onClick = onFlipScreen
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Fixed Play / Pause footer bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(VmRadius.md))
                        .background(
                            if (hasClip) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .border(
                            width = 1.dp,
                            color = if (hasClip) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(VmRadius.md)
                        )
                        .alpha(if (hasClip) 1f else 0.55f)
                        .clickable(enabled = hasClip, onClick = onTogglePlay)
                        .padding(horizontal = VmSpacing.md)
                        .testTag("hub_center_play_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                        contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play"),
                        tint = if (hasClip) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(VmSpacing.xs))
                    Text(
                        text = if (isPlaying) tr("إيقاف المعاينة", "Pause Preview") else tr("تشغيل المعاينة", "Play Preview"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasClip) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHeroTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    brush: Brush,
    borderColor: Color,
    contentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(brush)
            .border(1.dp, borderColor, RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            fontSize = 10.sp,
            color = contentColor.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioBentoTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg = when {
        active -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val border = when {
        active -> accent.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VmRadius.sm))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(VmRadius.xs))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
