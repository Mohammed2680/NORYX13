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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.sp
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
    onDuplicateAsLayer: () -> Unit,
    onAddAudioTrack: (() -> Unit)? = null
) {
    val vmColors = VideoMixTheme.colors

    VmBottomSheet(
        onDismiss = onDismiss,
        containerColor = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("إضافة طبقة أو عنصر", "Add Layer or Element"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DarkInspectorPalette.TextPrimary
            )
            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            Text(
                text = tr(
                    "اختر نوع الطبقة لإضافتها مستقلة فوق أو أسفل الفيديو مع تحكم كامل في التوقيت والحذف.",
                    "Choose an independent layer type with full timing, transform, and delete controls."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = DarkInspectorPalette.TextSecondary
            )
            Spacer(modifier = Modifier.height(VmSpacing.sm))
            HorizontalDivider(color = DarkInspectorPalette.Divider)
            Spacer(modifier = Modifier.height(VmSpacing.sm))

            // Section 1: Visual Media Layers
            Text(
                text = tr("الوسائط والطبقات المرئية", "Media & Visual Layers"),
                color = DarkInspectorPalette.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.VideoLibrary,
                    label = tr("فيديو", "Video"),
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
                    label = tr("صورة", "Image"),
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
                    label = tr("ملصق / GIF", "Sticker"),
                    accent = Color(0xFFF59E0B),
                    testTag = "add_layer_sticker",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddStickerLayer()
                    }
                )
            }

            Spacer(modifier = Modifier.height(VmSpacing.md))

            // Section 2: Text, Effects & Drawing
            Text(
                text = tr("النص والتأثيرات والرسم", "Text, FX & Drawing"),
                color = DarkInspectorPalette.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.Text,
                    label = tr("نص", "Text"),
                    accent = Color(0xFF38BDF8),
                    testTag = "add_layer_text",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddTextLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.MagicFx,
                    label = tr("تأثير FX", "Effect FX"),
                    accent = DarkInspectorPalette.Accent,
                    testTag = "add_layer_effect",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddEffectLayer()
                    }
                )
                AddLayerTile(
                    icon = VmIcons.Brush,
                    label = tr("رسم حر", "Draw"),
                    accent = Color(0xFFF472B6),
                    testTag = "add_layer_drawing",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddDrawingLayer()
                    }
                )
            }

            Spacer(modifier = Modifier.height(VmSpacing.sm))

            // Section 3: Audio, Line & Duplicate Clip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AddLayerTile(
                    icon = VmIcons.Line,
                    label = tr("خط", "Line"),
                    accent = Color(0xFF818CF8),
                    testTag = "add_layer_line",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddLineLayer()
                    }
                )
                if (onAddAudioTrack != null) {
                    AddLayerTile(
                        icon = VmIcons.MusicNote,
                        label = tr("طبقة صوت", "Audio"),
                        accent = Color(0xFF14B8A6),
                        testTag = "add_layer_audio",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onAddAudioTrack()
                        }
                    )
                }
                if (canDuplicateClipAsLayer) {
                    AddLayerTile(
                        icon = VmIcons.Copy,
                        label = tr("تكرار المقطع", "Dup. Clip"),
                        accent = Color(0xFFA78BFA),
                        testTag = "add_layer_duplicate_clip",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onDuplicateAsLayer()
                        }
                    )
                } else if (onAddAudioTrack == null) {
                    Spacer(modifier = Modifier.weight(2f))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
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
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(DarkInspectorPalette.Surface)
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = DarkInspectorPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
