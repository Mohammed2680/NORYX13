package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Unified VideoMix Studio palette matching the app's Design System (Midnight-Slate + Indigo + Teal).
 * Destructive actions use Rose; all text/icon pairs maintain strong WCAG contrast on #161925.
 */
object DarkInspectorPalette {
    val Bg = Color(0xFF161925)
    val Surface = Color(0xFF1C1F2E)
    val SurfaceRaised = Color(0xFF25293C)
    val Divider = Color.White.copy(alpha = 0.14f)
    val DividerSubtle = Color.White.copy(alpha = 0.08f)
    val TextPrimary = Color(0xFFECEEF6)
    val TextSecondary = Color(0xFFAEB4C8)
    val Accent = Color(0xFFAFA9FF)
    val AccentSolid = Color(0xFF4F46E5)
    val AccentSoft = Color(0xFF312A8E).copy(alpha = 0.55f)
    val Teal = Color(0xFF5EEAD4)
    val TealSoft = Color(0xFF0E473F).copy(alpha = 0.65f)
    val Danger = Color(0xFFFB7185)
    val DangerSoft = Color(0xFF5E1929).copy(alpha = 0.68f)
}

/**
 * Pure domain preset for split-screen / quick layout placement on a layer.
 */
data class LayerSplitScreenPreset(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val x: Float,
    val y: Float,
    val scale: Float,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 0f,
    val cropBottom: Float = 0f
)

val DarkSplitScreenPresets: List<LayerSplitScreenPreset> = listOf(
    LayerSplitScreenPreset("full", "ملء الشاشة", "Full Frame", 0.5f, 0.5f, 1.0f),
    LayerSplitScreenPreset("left", "نصف يسار", "Left Half", 0.25f, 0.5f, 0.96f, cropRight = 0.5f),
    LayerSplitScreenPreset("right", "نصف يمين", "Right Half", 0.75f, 0.5f, 0.96f, cropLeft = 0.5f),
    LayerSplitScreenPreset("top", "نصف علوي", "Top Half", 0.5f, 0.25f, 0.96f, cropBottom = 0.5f),
    LayerSplitScreenPreset("bottom", "نصف سفلي", "Bottom Half", 0.5f, 0.75f, 0.96f, cropTop = 0.5f),
    LayerSplitScreenPreset("pip_tr", "زاوية عليا يمين", "PIP Top-R", 0.76f, 0.24f, 0.45f),
    LayerSplitScreenPreset("pip_tl", "زاوية عليا يسار", "PIP Top-L", 0.24f, 0.24f, 0.45f),
    LayerSplitScreenPreset("pip_br", "زاوية سفلى يمين", "PIP Bot-R", 0.76f, 0.76f, 0.45f),
    LayerSplitScreenPreset("pip_bl", "زاوية سفلى يسار", "PIP Bot-L", 0.24f, 0.76f, 0.45f)
)

/**
 * Pure helper applying a split-screen preset safely onto an [EditorLayer].
 */
fun applySplitScreenPreset(layer: EditorLayer, preset: LayerSplitScreenPreset): EditorLayer {
    val hasCrop = preset.cropLeft > 0f || preset.cropTop > 0f || preset.cropRight > 0f || preset.cropBottom > 0f
    return layer.copy(
        x = preset.x.coerceIn(0.05f, 0.95f),
        y = preset.y.coerceIn(0.05f, 0.95f),
        scale = preset.scale.coerceIn(0.25f, 3.5f),
        rotation = 0f,
        crop = layer.crop.copy(
            enabled = hasCrop,
            left = preset.cropLeft,
            top = preset.cropTop,
            right = preset.cropRight,
            bottom = preset.cropBottom
        )
    )
}

/**
 * Self-contained dark obsidian inspector shell with `<` back button, concise title,
 * optional Trash delete button, optional trailing action, and crisp hairline divider.
 */
@Composable
fun DarkInspectorShell(
    title: String,
    onBack: () -> Unit,
    onDelete: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
    trailingContentDesc: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    backTag: String = "dark_inspector_back",
    deleteTag: String = "dark_inspector_delete",
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag(backTag)
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = DarkInspectorPalette.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DarkInspectorPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                when {
                    onDelete != null -> {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag(deleteTag)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkInspectorPalette.DangerSoft)
                                    .border(
                                        width = 1.dp,
                                        color = DarkInspectorPalette.Danger.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = VmIcons.Delete,
                                    contentDescription = tr("حذف الطبقة", "Delete layer"),
                                    tint = DarkInspectorPalette.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    trailingIcon != null && onTrailingClick != null -> {
                        IconButton(onClick = onTrailingClick) {
                            Icon(
                                imageVector = trailingIcon,
                                contentDescription = trailingContentDesc,
                                tint = DarkInspectorPalette.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    else -> Spacer(modifier = Modifier.width(48.dp))
                }
            }
            HorizontalDivider(color = DarkInspectorPalette.Divider)
            content()
        }
    }
}

data class DarkQuickActionSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val badgeDot: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun DarkQuickTopBar(actions: List<DarkQuickActionSpec>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            val tint = when {
                !action.enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.36f)
                action.active -> DarkInspectorPalette.Accent
                else -> DarkInspectorPalette.TextPrimary
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .alpha(if (action.enabled) 1f else 0.55f)
                    .clickable(enabled = action.enabled, onClick = action.onClick)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("dark_quick_${action.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    if (action.badgeDot) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(DarkInspectorPalette.Accent)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
    HorizontalDivider(color = DarkInspectorPalette.Divider)
}

@Composable
fun DarkSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = DarkInspectorPalette.TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
fun DarkInspectorRow(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    active: Boolean = false,
    danger: Boolean = false,
    trailingText: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    tag: String = "",
    onClick: () -> Unit
) {
    val labelColor = when {
        !enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.42f)
        danger -> DarkInspectorPalette.Danger
        else -> DarkInspectorPalette.TextPrimary
    }
    val iconColor = when {
        !enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.36f)
        danger -> DarkInspectorPalette.Danger
        active -> DarkInspectorPalette.Accent
        else -> DarkInspectorPalette.TextSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.52f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(end = 12.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(26.dp)
                .background(if (active && !danger) DarkInspectorPalette.Accent else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) DarkInspectorPalette.Accent else DarkInspectorPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
        if (checked != null && onCheckedChange != null) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = DarkInspectorPalette.AccentSolid,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = DarkInspectorPalette.SurfaceRaised,
                    uncheckedThumbColor = DarkInspectorPalette.TextSecondary
                )
            )
        } else {
            Icon(
                imageVector = VmIcons.ChevronEnd,
                contentDescription = null,
                tint = DarkInspectorPalette.TextSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
    HorizontalDivider(
        color = DarkInspectorPalette.DividerSubtle,
        modifier = Modifier.padding(start = 42.dp)
    )
}

@Composable
fun DarkRadioOptionRow(
    label: String,
    selected: Boolean,
    tag: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) DarkInspectorPalette.AccentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.5.dp,
                    color = if (selected) DarkInspectorPalette.Accent else DarkInspectorPalette.TextSecondary.copy(alpha = 0.7f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(DarkInspectorPalette.Accent)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) DarkInspectorPalette.TextPrimary else DarkInspectorPalette.TextPrimary.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
    HorizontalDivider(color = DarkInspectorPalette.DividerSubtle)
}

/**
 * Bottom tick-ruler duration control matching the animation screenshots (`0.5 | 1 | 1.5 | 2`).
 */
@Composable
fun DarkDurationRuler(
    durationSec: Float,
    minSec: Float = 0.15f,
    maxSec: Float = 2.5f,
    label: String = tr("المدة", "Duration"),
    onDurationChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkInspectorPalette.Surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DarkInspectorPalette.TextSecondary
            )
            Text(
                text = String.format(Locale.US, "%.2fs", durationSec.coerceIn(minSec, maxSec)),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = DarkInspectorPalette.Accent
            )
        }
        Slider(
            value = durationSec.coerceIn(minSec, maxSec),
            onValueChange = onDurationChange,
            valueRange = minSec..maxSec,
            colors = SliderDefaults.colors(
                thumbColor = DarkInspectorPalette.Accent,
                activeTrackColor = DarkInspectorPalette.Accent,
                inactiveTrackColor = DarkInspectorPalette.SurfaceRaised
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .testTag("dark_duration_ruler_slider")
        )
        // Tick marks row: 0.5 | 1 | 1.5 | 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("0.5", "1", "1.5", "2").forEach { mark ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(6.dp)
                            .background(DarkInspectorPalette.TextSecondary.copy(alpha = 0.65f))
                    )
                    Text(
                        text = mark,
                        fontSize = 10.sp,
                        color = DarkInspectorPalette.TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * Interactive dark Slider row with high-contrast label and tabular value readout.
 */
@Composable
fun DarkSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = DarkInspectorPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = DarkInspectorPalette.Accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = DarkInspectorPalette.Accent,
                activeTrackColor = DarkInspectorPalette.Accent,
                inactiveTrackColor = DarkInspectorPalette.SurfaceRaised
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Clean 3-row Trim / Split view matching Screenshot 3 (`قص يسار`, `قص يمين`, `تقسيم`).
 */
@Composable
fun DarkTrimSplitView(
    canTrimLeft: Boolean,
    canTrimRight: Boolean,
    canSplit: Boolean,
    startMs: Long,
    endMs: Long,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onSplit: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TrimSplitVisualRow(
            label = tr("قص يسار", "Trim Left"),
            mode = 0,
            enabled = canTrimLeft,
            tag = "dark_trim_left",
            onClick = onTrimLeft
        )
        TrimSplitVisualRow(
            label = tr("قص يمين", "Trim Right"),
            mode = 1,
            enabled = canTrimRight,
            tag = "dark_trim_right",
            onClick = onTrimRight
        )
        TrimSplitVisualRow(
            label = tr("تقسيم", "Split"),
            mode = 2,
            enabled = canSplit,
            tag = "dark_split_layer",
            onClick = onSplit
        )
        if (onDuplicate != null) {
            DarkInspectorRow(
                label = tr("تكرار الطبقة", "Duplicate Layer"),
                icon = VmIcons.Copy,
                tag = "dark_trim_duplicate",
                onClick = onDuplicate
            )
        }
        Text(
            text = "${formatDuration(startMs)} → ${formatDuration(endMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = DarkInspectorPalette.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        )
    }
}

@Composable
private fun TrimSplitVisualRow(
    label: String,
    mode: Int,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 30.dp, height = 20.dp)) {
            val w = size.width
            val h = size.height
            val dim = Color.White.copy(alpha = 0.25f)
            val bright = Color.White.copy(alpha = 0.92f)
            val cut = DarkInspectorPalette.Accent
            val r = CornerRadius(4f, 4f)
            when (mode) {
                0 -> {
                    drawRoundRect(color = dim, topLeft = Offset.Zero, size = Size(w * 0.44f, h), cornerRadius = r)
                    drawRoundRect(color = bright, topLeft = Offset(w * 0.52f, 0f), size = Size(w * 0.48f, h), cornerRadius = r)
                    drawLine(color = cut, start = Offset(w * 0.48f, -2f), end = Offset(w * 0.48f, h + 2f), strokeWidth = 2.5f)
                }
                1 -> {
                    drawRoundRect(color = bright, topLeft = Offset.Zero, size = Size(w * 0.48f, h), cornerRadius = r)
                    drawRoundRect(color = dim, topLeft = Offset(w * 0.56f, 0f), size = Size(w * 0.44f, h), cornerRadius = r)
                    drawLine(color = cut, start = Offset(w * 0.52f, -2f), end = Offset(w * 0.52f, h + 2f), strokeWidth = 2.5f)
                }
                else -> {
                    drawRoundRect(color = bright, topLeft = Offset.Zero, size = Size(w * 0.44f, h), cornerRadius = r)
                    drawRoundRect(color = bright, topLeft = Offset(w * 0.56f, 0f), size = Size(w * 0.44f, h), cornerRadius = r)
                    drawLine(color = cut, start = Offset(w * 0.5f, -2f), end = Offset(w * 0.5f, h + 2f), strokeWidth = 2.5f)
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = DarkInspectorPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    HorizontalDivider(color = DarkInspectorPalette.DividerSubtle, modifier = Modifier.padding(start = 16.dp))
}

/**
 * Interactive Slip (`انزلاق`) drag pad matching Screenshot 2.
 * Dragging horizontally shifts layer window timing (or video source window when enabled).
 */
@Composable
fun DarkSlipPad(
    startMs: Long,
    endMs: Long,
    locked: Boolean,
    showSourceToggle: Boolean,
    onSlipWindow: (deltaMs: Long) -> Unit,
    onSlipSource: (deltaSourceMs: Long) -> Unit
) {
    var slipSourceMode by remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragAccumMs by remember { mutableFloatStateOf(0f) }
    val latestOnSlipWindow by rememberUpdatedState(onSlipWindow)
    val latestOnSlipSource by rememberUpdatedState(onSlipSource)
    val latestSourceMode by rememberUpdatedState(slipSourceMode)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = tr(
                "قم بالتمرير إلى اليسار واليمين لتغيير نقطتي البداية والنهاية.",
                "Drag left and right to slip start and end points."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = DarkInspectorPalette.TextSecondary,
            textAlign = TextAlign.Center
        )

        if (showSourceToggle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(DarkInspectorPalette.Surface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to tr("موضع الشريط", "Timeline Window"), true to tr("محتوى المصدر", "Source Trim")).forEach { (isSrc, lbl) ->
                    val sel = slipSourceMode == isSrc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(VmRadius.xs))
                            .background(if (sel) DarkInspectorPalette.Accent else Color.Transparent)
                            .clickable { slipSourceMode = isSrc }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = DarkInspectorPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Interactive horizontal drag track matching reference visual
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(DarkInspectorPalette.Surface)
                .border(1.dp, DarkInspectorPalette.Divider, RoundedCornerShape(VmRadius.md))
                .alpha(if (locked) 0.45f else 1f)
                .pointerInput(locked) {
                    if (locked) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumMs = 0f },
                        onDragEnd = { dragAccumMs = 0f },
                        onDragCancel = { dragAccumMs = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        if (!dragAmount.isFinite()) return@detectHorizontalDragGestures
                        dragAccumMs += dragAmount * 14f // ~14ms per pixel feels crisp and controllable
                        if (abs(dragAccumMs) >= 60f) {
                            val stepMs = dragAccumMs.roundToLong()
                            dragAccumMs -= stepMs.toFloat()
                            if (latestSourceMode) latestOnSlipSource(stepMs)
                            else latestOnSlipWindow(stepMs)
                        }
                    }
                }
                .testTag("dark_slip_drag_pad"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = VmIcons.Back,
                    contentDescription = null,
                    tint = DarkInspectorPalette.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
                        .background(DarkInspectorPalette.SurfaceRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Drag,
                        contentDescription = tr("سحب للانزلاق", "Drag to slip"),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = VmIcons.Forward,
                    contentDescription = null,
                    tint = DarkInspectorPalette.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Precision step buttons (-0.5s / +0.5s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(-500L to "−0.5s", -100L to "−0.1s", 100L to "+0.1s", 500L to "+0.5s").forEach { (delta, lbl) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(DarkInspectorPalette.SurfaceRaised)
                        .clickable(enabled = !locked) {
                            if (slipSourceMode) onSlipSource(delta) else onSlipWindow(delta)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lbl,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkInspectorPalette.TextPrimary
                    )
                }
            }
        }

        Text(
            text = "${formatDuration(startMs)}  →  ${formatDuration(endMs)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = DarkInspectorPalette.Accent
        )
    }
}
