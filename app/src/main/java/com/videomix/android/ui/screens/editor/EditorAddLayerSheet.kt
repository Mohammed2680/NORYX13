package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.videomix.android.ui.designsystem.VmBottomSheet
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

@Composable
fun EditorAddLayerSheet(
    canDuplicateClipAsLayer: Boolean,
    onDismiss: () -> Unit,
    onAddTextLayer: () -> Unit,
    onAddLineLayer: () -> Unit,
    onAddImageLayer: () -> Unit,
    onAddVideoLayer: () -> Unit,
    onAddEffectLayer: () -> Unit,
    onAddDrawingLayer: () -> Unit,
    onAddStickerLayer: () -> Unit,
    onDuplicateAsLayer: () -> Unit
) {
    val vmColors = VideoMixTheme.colors

    VmBottomSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("إضافة طبقة جديدة", "Add New Layer"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            Text(
                text = tr(
                    "أضف طبقة مستقلة فوق الفيديو مع تحكم كامل في التوقيت والتأثيرات والحركة.",
                    "Add an independent layer above the video with its own timing, effects, and animations."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(VmSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.VideoLibrary,
                    label = tr("طبقة فيديو", "Add Video"),
                    accent = Color(0xFF6366F1),
                    testTag = "add_layer_video",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddVideoLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.Image,
                    label = tr("إضافة صورة", "Add Image"),
                    accent = vmColors.accentTeal,
                    testTag = "add_layer_image",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddImageLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.Sticker,
                    label = tr("ملصق/GIF", "Sticker / GIF"),
                    accent = Color(0xFFFFB703),
                    testTag = "add_layer_sticker",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddStickerLayer()
                    }
                )
            }

            Spacer(modifier = Modifier.height(VmSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.Text,
                    label = tr("طبقة نص", "Text Layer"),
                    accent = Color(0xFF38BDF8),
                    testTag = "add_layer_text",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddTextLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.Brush,
                    label = tr("رسم حر", "Handwriting"),
                    accent = vmColors.accentRose,
                    testTag = "add_layer_drawing",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddDrawingLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.Line,
                    label = tr("إضافة خط", "Add Line"),
                    accent = vmColors.accentPrimary,
                    testTag = "add_layer_line",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddLineLayer()
                    }
                )
            }

            Spacer(modifier = Modifier.height(VmSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.MagicFx,
                    label = tr("إضافة تأثير", "Add Effect"),
                    accent = vmColors.accentAmber,
                    testTag = "add_layer_effect",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddEffectLayer()
                    }
                )
                if (canDuplicateClipAsLayer) {
                    Row(
                        modifier = Modifier
                            .weight(2f)
                            .heightIn(min = 88.dp)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(VmRadius.md))
                            .clickable {
                                onDismiss()
                                onDuplicateAsLayer()
                            }
                            .padding(horizontal = VmSpacing.md, vertical = VmSpacing.sm)
                            .testTag("add_layer_duplicate_clip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Copy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(VmSpacing.xs))
                        Text(
                            text = tr("تكرار المقطع كطبقة فيديو مستقلة", "Duplicate clip as video layer"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(VmSpacing.md))
        }
    }
}

@Composable
private fun AddLayerTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onClick)
            .padding(VmSpacing.sm)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
