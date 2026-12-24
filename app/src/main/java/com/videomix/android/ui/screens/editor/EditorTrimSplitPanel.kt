package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

enum class TrimSplitActionMode {
    TRIM_LEFT,
    TRIM_RIGHT,
    SPLIT,
    FREEZE_FRAME
}

/**
 * Unmistakable visual diagram icon for Trim/Split operations in VideoMix's Midnight-Slate palette.
 * Always drawn in physical LTR coordinates so "Trim Left" trims the left segment and "Trim Right"
 * trims the right segment consistently with the LTR timeline.
 */
@Composable
fun TrimSplitDiagramIcon(
    mode: TrimSplitActionMode,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 32.dp,
    activeColor: Color = VideoMixTheme.colors.accentTeal,
    dimColor: Color = Color(0xFF4B556B).copy(alpha = 0.55f),
    playheadColor: Color = VideoMixTheme.colors.accentPrimary
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(modifier = modifier.size(width = width, height = height)) {
            val w = size.width
            val h = size.height
            when (mode) {
                TrimSplitActionMode.TRIM_LEFT -> {
                    val segH = h * 0.66f
                    val topY = (h - segH) / 2f
                    val cr = CornerRadius(h * 0.14f, h * 0.14f)
                    val gap = w * 0.08f
                    val cutX = w * 0.44f
                    // Trimmed (dimmed) left side
                    drawRoundRect(
                        color = dimColor,
                        topLeft = Offset(w * 0.04f, topY),
                        size = Size(cutX - gap / 2f - w * 0.04f, segH),
                        cornerRadius = cr
                    )
                    // Kept (bright) right side
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(cutX + gap / 2f, topY),
                        size = Size(w * 0.96f - (cutX + gap / 2f), segH),
                        cornerRadius = cr
                    )
                    // Crisp vertical playhead divider
                    drawLine(
                        color = playheadColor,
                        start = Offset(cutX, h * 0.08f),
                        end = Offset(cutX, h * 0.92f),
                        strokeWidth = (w * 0.055f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round
                    )
                }

                TrimSplitActionMode.TRIM_RIGHT -> {
                    val segH = h * 0.66f
                    val topY = (h - segH) / 2f
                    val cr = CornerRadius(h * 0.14f, h * 0.14f)
                    val gap = w * 0.08f
                    val cutX = w * 0.56f
                    // Kept (bright) left side
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(w * 0.04f, topY),
                        size = Size(cutX - gap / 2f - w * 0.04f, segH),
                        cornerRadius = cr
                    )
                    // Trimmed (dimmed) right side
                    drawRoundRect(
                        color = dimColor,
                        topLeft = Offset(cutX + gap / 2f, topY),
                        size = Size(w * 0.96f - (cutX + gap / 2f), segH),
                        cornerRadius = cr
                    )
                    // Crisp vertical playhead divider
                    drawLine(
                        color = playheadColor,
                        start = Offset(cutX, h * 0.08f),
                        end = Offset(cutX, h * 0.92f),
                        strokeWidth = (w * 0.055f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round
                    )
                }

                TrimSplitActionMode.SPLIT -> {
                    val segH = h * 0.66f
                    val topY = (h - segH) / 2f
                    val cr = CornerRadius(h * 0.14f, h * 0.14f)
                    val gap = w * 0.10f
                    val cutX = w * 0.50f
                    // Left kept clip
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(w * 0.04f, topY),
                        size = Size(cutX - gap / 2f - w * 0.04f, segH),
                        cornerRadius = cr
                    )
                    // Right kept clip
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(cutX + gap / 2f, topY),
                        size = Size(w * 0.96f - (cutX + gap / 2f), segH),
                        cornerRadius = cr
                    )
                    // Vertical split line
                    drawLine(
                        color = playheadColor,
                        start = Offset(cutX, h * 0.08f),
                        end = Offset(cutX, h * 0.92f),
                        strokeWidth = (w * 0.055f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round
                    )
                }

                TrimSplitActionMode.FREEZE_FRAME -> {
                    // Filmstrip tray at bottom with sprocket perforations
                    val trayTop = h * 0.60f
                    val trayH = h * 0.32f
                    drawRoundRect(
                        color = Color(0xFF94A3B8),
                        topLeft = Offset(w * 0.04f, trayTop),
                        size = Size(w * 0.92f, trayH),
                        cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
                    )
                    // Cutout cradle inside filmstrip behind popped frame
                    val cardW = w * 0.54f
                    val cardH = h * 0.62f
                    val cardLeft = (w - cardW) / 2f
                    val cardTop = h * 0.08f
                    drawRoundRect(
                        color = Color(0xFF141826),
                        topLeft = Offset(cardLeft - w * 0.03f, trayTop - h * 0.02f),
                        size = Size(cardW + w * 0.06f, h * 0.16f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    // Sprocket dots along bottom of filmstrip
                    val dotCount = 8
                    val dotW = w * 0.05f
                    val dotH = h * 0.06f
                    val dotY = trayTop + trayH - dotH - h * 0.045f
                    val startX = w * 0.09f
                    val step = (w * 0.82f - dotW) / (dotCount - 1)
                    for (i in 0 until dotCount) {
                        drawRoundRect(
                            color = Color(0xFF141826),
                            topLeft = Offset(startX + i * step, dotY),
                            size = Size(dotW, dotH),
                            cornerRadius = CornerRadius(1.5f, 1.5f)
                        )
                    }
                    // Popped-out still photo frame
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.22f),
                        topLeft = Offset(cardLeft, cardTop),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(h * 0.10f, h * 0.10f)
                    )
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(cardLeft, cardTop),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
                        style = Stroke(width = (w * 0.045f).coerceAtLeast(2f))
                    )
                    // Mountain landscape icon inside frame
                    val mountainPath = Path().apply {
                        val b = cardTop + cardH - h * 0.09f
                        moveTo(cardLeft + w * 0.07f, b)
                        lineTo(cardLeft + cardW * 0.36f, cardTop + cardH * 0.42f)
                        lineTo(cardLeft + cardW * 0.56f, cardTop + cardH * 0.64f)
                        lineTo(cardLeft + cardW * 0.72f, cardTop + cardH * 0.48f)
                        lineTo(cardLeft + cardW - w * 0.07f, b)
                        close()
                    }
                    drawPath(path = mountainPath, color = Color.White.copy(alpha = 0.94f))
                    // Sun circle inside frame
                    drawCircle(
                        color = playheadColor,
                        radius = (cardH * 0.11f).coerceAtLeast(2.5f),
                        center = Offset(cardLeft + cardW * 0.72f, cardTop + cardH * 0.28f)
                    )
                }
            }
        }
    }
}

/**
 * Clean Trim/Split menu featuring unmistakable visual diagram icons:
 * - قص يسار (Trim Left of Playhead)
 * - قص يمين (Trim Right of Playhead)
 * - تقسيم (Split at Playhead)
 * - إطار متجمد (Split & Insert Freeze Frame — clips only)
 */
@Composable
fun TrimSplitPanelContent(
    canTrimLeft: Boolean,
    canTrimRight: Boolean,
    canSplit: Boolean,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onSplit: () -> Unit,
    showFreezeFrame: Boolean = true,
    canFreezeFrame: Boolean = false,
    onFreezeFrame: (() -> Unit)? = null,
    showHeader: Boolean = false,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Top
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("trim_split_back")
                    ) {
                        Icon(
                            imageVector = VmIcons.Back,
                            contentDescription = tr("رجوع", "Back"),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
                Text(
                    text = tr("قص / تقسيم", "Trim / Split"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
        }

        TrimSplitVisualActionRow(
            mode = TrimSplitActionMode.TRIM_LEFT,
            label = tr("قص يسار", "Trim Left"),
            subtitle = tr("إزالة الجزء قبل المؤشر", "Remove portion before playhead"),
            enabled = canTrimLeft,
            tag = "trim_split_left",
            onClick = onTrimLeft
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = VmSpacing.sm)
        )
        TrimSplitVisualActionRow(
            mode = TrimSplitActionMode.TRIM_RIGHT,
            label = tr("قص يمين", "Trim Right"),
            subtitle = tr("إزالة الجزء بعد المؤشر", "Remove portion after playhead"),
            enabled = canTrimRight,
            tag = "trim_split_right",
            onClick = onTrimRight
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = VmSpacing.sm)
        )
        TrimSplitVisualActionRow(
            mode = TrimSplitActionMode.SPLIT,
            label = tr("تقسيم", "Split"),
            subtitle = tr("فصل المقطع عند موضع المؤشر", "Split into two at playhead"),
            enabled = canSplit,
            tag = "trim_split_split",
            onClick = onSplit
        )
        if (showFreezeFrame && onFreezeFrame != null) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                modifier = Modifier.padding(horizontal = VmSpacing.sm)
            )
            TrimSplitVisualActionRow(
                mode = TrimSplitActionMode.FREEZE_FRAME,
                label = tr("إطار متجمد", "Freeze Frame"),
                subtitle = tr("إدراج صورة ثابتة عند المؤشر", "Insert still frame at playhead"),
                enabled = canFreezeFrame,
                tag = "trim_split_freeze",
                onClick = onFreezeFrame
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
internal fun TrimSplitVisualActionRow(
    mode: TrimSplitActionMode,
    label: String,
    subtitle: String? = null,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    activeDiagramColor: Color = VideoMixTheme.colors.accentTeal,
    dimDiagramColor: Color = Color(0xFF4B556B).copy(alpha = 0.55f),
    playheadColor: Color = VideoMixTheme.colors.accentPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics { contentDescription = label }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(width = 48.dp, height = 34.dp),
            contentAlignment = Alignment.Center
        ) {
            TrimSplitDiagramIcon(
                mode = mode,
                width = 44.dp,
                height = 30.dp,
                activeColor = activeDiagramColor,
                dimColor = dimDiagramColor,
                playheadColor = playheadColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
