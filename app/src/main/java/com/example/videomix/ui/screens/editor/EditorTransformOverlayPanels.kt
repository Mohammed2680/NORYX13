package com.example.videomix.ui.screens.editor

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.OverlayFont
import com.example.videomix.domain.OverlayTextStyle
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.AmiriFontFamily
import com.example.videomix.ui.theme.CairoFontFamily
import com.example.videomix.ui.theme.TajawalFontFamily
import com.example.videomix.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

private val CanvasBgPalette = listOf(
    0xFF0E1018L,
    0xFF000000L,
    0xFFFFFFFFL,
    0xFF1E1B4BL,
    0xFF0F172AL,
    0xFF3F1D2EL,
    0xFF0B2E28L
)

private val OverlayTextPalette = listOf(
    0xFFFFFFFFL,
    0xFFFFD166L,
    0xFFFF5C8AL,
    0xFF38BDF8L,
    0xFF4ADE80L,
    0xFFA78BFAL,
    0xFF111827L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransformPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val clip = draft.selectedClip

    if (clip != null) {
        Text(
            text = tr("التدوير والقلب والقص للمقطع المحدد", "Rotation, flip & crop zoom for selected clip"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = tr("تدوير 90°", "Rotate 90°"),
                icon = VmIcons.Rotate,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    val updated = draft.clips.toMutableList()
                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                    updated[idx] = clip.copy(rotationDegrees = (clip.safeRotation + 90) % 360)
                    onDraftChange(draft.copy(clips = updated))
                }
            )
            VmButton(
                label = tr("قلب أفقي", "Flip H"),
                icon = VmIcons.Flip,
                variant = if (clip.flipHorizontal) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    val updated = draft.clips.toMutableList()
                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                    updated[idx] = clip.copy(flipHorizontal = !clip.flipHorizontal)
                    onDraftChange(draft.copy(clips = updated))
                }
            )
            VmButton(
                label = tr("قلب رأسي", "Flip V"),
                icon = VmIcons.Flip,
                variant = if (clip.flipVertical) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    val updated = draft.clips.toMutableList()
                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                    updated[idx] = clip.copy(flipVertical = !clip.flipVertical)
                    onDraftChange(draft.copy(clips = updated))
                }
            )
        }
        VmValueSlider(
            label = tr("تكبير / اقتصاص الإطار", "Crop zoom"),
            value = clip.safeCropZoom,
            valueRange = 1.0f..2.5f,
            valueText = String.format(Locale.US, "%.2f×", clip.safeCropZoom),
            onValueChange = { zoom ->
                val updated = draft.clips.toMutableList()
                val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                updated[idx] = clip.copy(cropZoom = zoom)
                onDraftChange(draft.copy(clips = updated))
            }
        )
    }

    Text(tr("نسبة الإطار", "Aspect ratio"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        CanvasRatio.entries.forEach { ratio ->
            VmChip(
                label = ratio.localizedLabel(isArabic),
                selected = draft.canvasRatio == ratio,
                onClick = { onDraftChange(draft.copy(canvasRatio = ratio)) }
            )
        }
    }

    Text(tr("لون الخلفية", "Canvas background"), style = MaterialTheme.typography.titleSmall)
    Row(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CanvasBgPalette.forEach { hex ->
            val selected = draft.backgroundColorHex == hex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onDraftChange(draft.copy(backgroundColorHex = hex)) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverlaysPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit,
    onPickOverlayImage: () -> Unit,
    onRefreshPreview: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors

    VmTextField(
        value = draft.overlayText,
        onValueChange = { if (it.length <= 80) onDraftChange(draft.copy(overlayText = it)) },
        label = tr("نص يظهر على الفيديو", "Text on video"),
        placeholder = tr("اكتب عنوانًا قصيرًا", "Enter a short title"),
        helperText = "${draft.overlayText.length} / 80",
        leadingIcon = VmIcons.Text
    )

    Text(tr("نمط العرض", "Text style"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        OverlayTextStyle.entries.forEach { style ->
            VmChip(
                label = style.localizedLabel(isArabic),
                selected = draft.overlayTextStyle == style,
                onClick = { onDraftChange(draft.copy(overlayTextStyle = style)) }
            )
        }
    }

    Text(tr("لون النص", "Text color"), style = MaterialTheme.typography.titleSmall)
    Row(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OverlayTextPalette.forEach { hex ->
            val selected = draft.overlayTextColorHex == hex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onDraftChange(draft.copy(overlayTextColorHex = hex)) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                )
            }
        }
    }

    Text(tr("نمط الخط", "Typeface"), style = MaterialTheme.typography.titleSmall)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
        items(OverlayFont.entries) { font ->
            val selected = draft.overlayFont == font
            val family = when (font) {
                OverlayFont.TAJAWAL -> TajawalFontFamily
                OverlayFont.CAIRO -> CairoFontFamily
                OverlayFont.AMIRI -> AmiriFontFamily
            }
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(VmRadius.md))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else vmColors.cardBorderSubtle,
                        shape = RoundedCornerShape(VmRadius.md)
                    )
                    .clickable { onDraftChange(draft.copy(overlayFont = font)) }
                    .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.sm)
            ) {
                Text(
                    text = font.familyName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = tr("عنوان جميل", "Video title"),
                    fontFamily = family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Text(tr("ملصق", "Sticker"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        listOf(
            "" to tr("بدون", "None"),
            "star" to tr("نجمة", "Star"),
            "heart" to tr("قلب", "Heart"),
            "sparkle" to tr("بريق", "Sparkle"),
            "bolt" to tr("برق", "Bolt")
        ).forEach { (key, label) ->
            VmChip(
                label = label,
                selected = draft.stickerKey == key,
                icon = VmIcons.forSticker(key),
                onClick = { onDraftChange(draft.copy(stickerKey = key)) }
            )
        }
    }

    Text(tr("موضع النص", "Text position"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        listOf(
            tr("أعلى", "Top") to 0.2,
            tr("الوسط", "Middle") to 0.5,
            tr("أسفل", "Bottom") to 0.8
        ).forEach { (label, y) ->
            VmChip(
                label = label,
                selected = abs(draft.overlayY - y) < 0.08,
                onClick = { onDraftChange(draft.copy(overlayY = y)) }
            )
        }
    }

    VmValueSlider(
        label = tr("حجم الطبقة", "Overlay size"),
        value = draft.overlayScale.toFloat(),
        valueRange = 0.5f..2.0f,
        valueText = String.format(Locale.US, "%.1f×", draft.overlayScale),
        onValueChange = { onDraftChange(draft.copy(overlayScale = it.toDouble())) }
    )

    // Custom Image / Logo Overlay (PIP) via zero-permission PickVisualMedia
    Text(tr("صورة / شعار فوق الفيديو (PIP)", "Image / logo overlay (PIP)"), style = MaterialTheme.typography.titleSmall)
    VmButton(
        label = if (draft.overlayImageUri.isNullOrBlank()) {
            tr("اختيار صورة من المعرض", "Pick image overlay")
        } else {
            tr("تغيير الصورة", "Change image")
        },
        icon = VmIcons.Image,
        variant = VmButtonVariant.Secondary,
        compact = true,
        onClick = onPickOverlayImage
    )
    if (!draft.overlayImageUri.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xxs, bottom = VmSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(VmIcons.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(VmSpacing.xs))
            Text(
                text = draft.overlayImageName ?: tr("صورة مضافة", "Overlay image"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onDraftChange(draft.copy(overlayImageUri = null, overlayImageName = null)) }) {
                Icon(VmIcons.Close, contentDescription = tr("إزالة الصورة", "Remove image"))
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            listOf(
                0 to tr("أعلى يسار", "Top L"),
                1 to tr("أعلى يمين", "Top R"),
                2 to tr("أسفل يسار", "Bot L"),
                3 to tr("أسفل يمين", "Bot R"),
                4 to tr("وسط", "Center")
            ).forEach { (corner, label) ->
                VmChip(
                    label = label,
                    selected = draft.overlayImageCorner == corner,
                    onClick = { onDraftChange(draft.copy(overlayImageCorner = corner)) }
                )
            }
        }
        VmValueSlider(
            label = tr("حجم الصورة", "Image scale"),
            value = draft.overlayImageScale.toFloat(),
            valueRange = 0.1f..0.6f,
            valueText = "${(draft.overlayImageScale * 100).toInt()}%",
            onValueChange = { onDraftChange(draft.copy(overlayImageScale = it.toDouble())) }
        )
        VmValueSlider(
            label = tr("شفافية الصورة", "Image opacity"),
            value = draft.overlayImageOpacity.toFloat(),
            valueRange = 0.2f..1.0f,
            valueText = "${(draft.overlayImageOpacity * 100).toInt()}%",
            onValueChange = { onDraftChange(draft.copy(overlayImageOpacity = it.toDouble())) }
        )
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        androidx.compose.material3.TextButton(onClick = onRefreshPreview) {
            Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(com.example.videomix.ui.designsystem.VmSizes.iconSm))
            Spacer(Modifier.width(6.dp))
            Text(tr("معاينة من محرك التصدير", "Render engine preview"))
        }
    }
}
