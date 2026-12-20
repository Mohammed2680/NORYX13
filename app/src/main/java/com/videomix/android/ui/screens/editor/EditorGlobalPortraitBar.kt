package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr

private data class PortraitHubAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Boolean = false,
    val active: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Clean, organized docked bottom toolbar for GLOBAL_HUB mode in PORTRAIT orientation.
 * Replaces the radial wheel completely on vertical screens and omits duplicate Undo/Redo/Export
 * controls (which live exclusively in the top app bar).
 * Enforces 48.dp+ touch targets and sits cleanly inside Scaffold's WindowInsets.safeDrawing.
 */
@Composable
fun EditorGlobalPortraitBar(
    hasClip: Boolean,
    screenFlipped: Boolean,
    aspectRatioLabel: String,
    onAddMedia: () -> Unit,
    onOpenAddLayer: () -> Unit,
    onAddText: () -> Unit,
    onAddSticker: () -> Unit,
    onAddEffect: () -> Unit,
    onAddDrawing: () -> Unit,
    onAddAudio: () -> Unit,
    onFlipScreen: () -> Unit,
    onOpenProjectSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = listOf(
        PortraitHubAction("media", tr("الوسائط", "Media"), VmIcons.VideoLibrary, accent = true, onClick = onAddMedia),
        PortraitHubAction("layer", tr("طبقة", "Layer"), VmIcons.Layers, accent = true, onClick = onOpenAddLayer),
        PortraitHubAction("text", tr("نص", "Text"), VmIcons.Text, onClick = onAddText),
        PortraitHubAction("sticker", tr("ملصقات", "Stickers"), VmIcons.Sticker, onClick = onAddSticker),
        PortraitHubAction("fx", tr("تأثيرات", "FX"), VmIcons.MagicFx, onClick = onAddEffect),
        PortraitHubAction("draw", tr("رسم", "Draw"), VmIcons.Brush, onClick = onAddDrawing),
        PortraitHubAction("audio", tr("الصوت", "Audio"), VmIcons.MusicNote, onClick = onAddAudio),
        PortraitHubAction(
            id = "flip_screen",
            label = tr("قلب الشاشة", "Flip"),
            icon = VmIcons.Flip,
            active = screenFlipped,
            enabled = hasClip,
            onClick = onFlipScreen
        ),
        PortraitHubAction(
            id = "ratio",
            label = aspectRatioLabel,
            icon = VmIcons.AspectRatio,
            onClick = onOpenProjectSettings
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_portrait_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(bottom = 12.dp)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            if (screenFlipped) {
                Text(
                    text = tr(
                        "الشاشة معكوسة أفقيًا (Mirror) — مختلف عن عكس التشغيل داخل المقطع",
                        "Screen mirrored (Flip) — separate from Reverse Playback"
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VmSpacing.sm, vertical = 4.dp)
                )
            }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = VmSpacing.xs),
                contentPadding = PaddingValues(horizontal = VmSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(actions, key = { it.id }) { item ->
                    val bgColor = when {
                        item.active -> MaterialTheme.colorScheme.primary
                        item.accent -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val borderColor = when {
                        item.active -> MaterialTheme.colorScheme.primary
                        item.accent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    }
                    val contentColor = when {
                        !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f)
                        item.active -> MaterialTheme.colorScheme.onPrimary
                        item.accent -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(min = 60.dp)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(VmRadius.md))
                            .clickable(enabled = item.enabled, onClick = item.onClick)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("portrait_hub_${item.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = if (item.active || item.accent) FontWeight.Bold else FontWeight.Medium,
                            color = if (item.enabled) contentColor else contentColor.copy(alpha = 0.7f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
