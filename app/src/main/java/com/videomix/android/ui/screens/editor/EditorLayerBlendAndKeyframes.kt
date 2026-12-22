package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.removeLayerKeyframeById
import com.videomix.android.domain.sampleKeyframes
import com.videomix.android.domain.upsertLayerKeyframe
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

fun LayerBlendMode.toComposeBlendMode(): BlendMode = when (this) {
    LayerBlendMode.NORMAL -> BlendMode.SrcOver
    LayerBlendMode.MULTIPLY -> BlendMode.Multiply
    LayerBlendMode.SCREEN -> BlendMode.Screen
    LayerBlendMode.OVERLAY -> BlendMode.Overlay
    LayerBlendMode.DARKEN -> BlendMode.Darken
    LayerBlendMode.LIGHTEN -> BlendMode.Lighten
    LayerBlendMode.ADD -> BlendMode.Plus
    LayerBlendMode.COLOR_BURN -> BlendMode.ColorBurn
    LayerBlendMode.COLOR_DODGE -> BlendMode.ColorDodge
    LayerBlendMode.SOFT_LIGHT -> BlendMode.Softlight
    LayerBlendMode.HARD_LIGHT -> BlendMode.Hardlight
    LayerBlendMode.DIFFERENCE -> BlendMode.Difference
    LayerBlendMode.EXCLUSION -> BlendMode.Exclusion
}

/**
 * Applies a Compose [BlendMode] inside an offscreen layer so non-NORMAL modes blend cleanly
 * against the parent canvas buffer (still images, background color, and stacked overlays).
 */
fun Modifier.applyComposeBlendMode(mode: LayerBlendMode): Modifier {
    if (mode == LayerBlendMode.NORMAL) return this
    val composeMode = mode.toComposeBlendMode()
    return drawWithContent {
        val paint = Paint().apply { blendMode = composeMode }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }
}

@Composable
fun BlendModeSelectorRow(
    selected: LayerBlendMode,
    onSelect: (LayerBlendMode) -> Unit,
    showSurfaceViewNote: Boolean = true,
    opacity: Float? = null,
    onOpacityChange: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("blend_mode_selector_row"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = tr("دمج (Blend Mode)", "Blend Mode"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        // Clean radio-button list matching reference screenshot
        LayerBlendMode.entries.forEach { mode ->
            val isSelected = selected == mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(if (isSelected) accentCoral.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("blend_mode_${mode.name.lowercase(Locale.US)}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(mode) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = accentCoral,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = mode.localizedLabel(isArabic),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) accentCoral else MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f))
        }
        if (opacity != null && onOpacityChange != null) {
            Spacer(modifier = Modifier.size(6.dp))
            VmValueSlider(
                label = tr("ألفا / الشفافية", "Alpha / Opacity"),
                value = opacity.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                valueText = "${(opacity.coerceIn(0f, 1f) * 100).toInt()}%",
                onValueChange = onOpacityChange
            )
        }
        if (showSurfaceViewNote && selected != LayerBlendMode.NORMAL) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr(
                    "يُطبَّق المزج بدقة GPU كاملة في «تجربة» والتصدير النهائي. في المعاينة الحية يظهر مباشرة فوق الصور والخلفية والطبقات، بينما طبقة الفيديو الحية (SurfaceView) تعرض المزج الدقيق بعد «تجربة».",
                    "Export & Render preview apply exact GPU blending over video frames. Live preview blends directly over still images, canvas background, and stacked layers (ExoPlayer SurfaceView video shows exact blend after tapping Render)."
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayerKeyframesControls(
    layer: EditorLayer,
    currentTimelineMs: Long,
    onUpdateLayer: (EditorLayer) -> Unit,
    onSeekToTimelineMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    val durMs = (layer.endMs - layer.startMs).coerceAtLeast(100L)
    val safeLocalMs = (currentTimelineMs - layer.startMs).coerceIn(0L, durMs)
    val sortedKeyframes = remember(layer.keyframes) { layer.keyframes.sortedBy { it.timeMs } }
    val matchingKeyframe = remember(sortedKeyframes, safeLocalMs) {
        sortedKeyframes.firstOrNull { abs(it.timeMs - safeLocalMs) <= 150L }
    }
    val sampled = remember(sortedKeyframes, safeLocalMs) {
        sampleKeyframes(sortedKeyframes, safeLocalMs)
    }

    var offsetX by remember(layer.id) { mutableFloatStateOf(sampled.offsetX) }
    var offsetY by remember(layer.id) { mutableFloatStateOf(sampled.offsetY) }
    var scale by remember(layer.id) { mutableFloatStateOf(sampled.scale) }
    var rotation by remember(layer.id) { mutableFloatStateOf(sampled.rotation) }
    var opacity by remember(layer.id) { mutableFloatStateOf(sampled.opacity) }

    LaunchedEffect(layer.id, matchingKeyframe?.id, safeLocalMs / 150L) {
        offsetX = sampled.offsetX
        offsetY = sampled.offsetY
        scale = sampled.scale
        rotation = sampled.rotation
        opacity = sampled.opacity
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("layer_keyframes_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr(
                "أضف إطارات مفتاحية مرتبطة بتوقيت الطبقة لتحريك الموقع والحجم والدوران والشفافية في المعاينة والتصدير.",
                "Add keyframes relative to this layer to animate position, scale, rotation, and opacity in preview & export."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tr("داخل الطبقة: ", "Layer time: ") + formatDuration(safeLocalMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            if (sortedKeyframes.isNotEmpty()) {
                TextButton(onClick = { onUpdateLayer(layer.copy(keyframes = emptyList())) }) {
                    Text(tr("مسح الكل", "Clear all"))
                }
            }
        }

        VmValueSlider(
            label = tr("الإزاحة الأفقية (X)", "Offset X"),
            value = offsetX,
            valueRange = -0.5f..0.5f,
            valueText = String.format(Locale.US, "%+.0f%%", offsetX * 100f),
            onValueChange = { offsetX = it }
        )
        VmValueSlider(
            label = tr("الإزاحة العمودية (Y)", "Offset Y"),
            value = offsetY,
            valueRange = -0.5f..0.5f,
            valueText = String.format(Locale.US, "%+.0f%%", offsetY * 100f),
            onValueChange = { offsetY = it }
        )
        VmValueSlider(
            label = tr("التكبير (Scale)", "Scale"),
            value = scale,
            valueRange = 0.25f..3.0f,
            valueText = String.format(Locale.US, "%.2f×", scale),
            onValueChange = { scale = it }
        )
        VmValueSlider(
            label = tr("الدوران", "Rotation"),
            value = rotation,
            valueRange = -180f..180f,
            valueText = String.format(Locale.US, "%.0f°", rotation),
            onValueChange = { rotation = it }
        )
        VmValueSlider(
            label = tr("الشفافية (Opacity)", "Opacity"),
            value = opacity,
            valueRange = 0f..1f,
            valueText = "${(opacity * 100f).toInt()}%",
            onValueChange = { opacity = it }
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = if (matchingKeyframe != null) {
                    tr("تحديث الإطار", "Update keyframe")
                } else {
                    tr("إضافة إطار عند ${formatDuration(safeLocalMs)}", "Add at ${formatDuration(safeLocalMs)}")
                },
                icon = VmIcons.Add,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    onUpdateLayer(
                        upsertLayerKeyframe(
                            layer = layer,
                            timelineMs = currentTimelineMs,
                            offsetX = offsetX,
                            offsetY = offsetY,
                            scale = scale,
                            rotation = rotation,
                            opacity = opacity
                        )
                    )
                },
                modifier = Modifier.testTag("layer_keyframe_upsert_button")
            )
            VmButton(
                label = tr("إعادة ضبط القيم", "Reset sliders"),
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = {
                    offsetX = 0f
                    offsetY = 0f
                    scale = 1.0f
                    rotation = 0f
                    opacity = 1.0f
                }
            )
        }

        if (sortedKeyframes.isEmpty()) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr(
                    "لا توجد إطارات مفتاحية للطبقة بعد. أضف إطارين على الأقل لتتحرك الطبقة تلقائيًا.",
                    "No layer keyframes yet. Add at least two keyframes to animate this layer."
                )
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                sortedKeyframes.forEach { kf ->
                    val active = matchingKeyframe?.id == kf.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .clickable { onSeekToTimelineMs(layer.startMs + kf.timeMs) }
                            .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xxs, bottom = VmSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = VmIcons.Layers,
                            contentDescription = null,
                            tint = vmColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(VmSpacing.xs))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatDuration(kf.timeMs),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "X %+.0f%% · Y %+.0f%% · %.2f× · %.0f° · %.0f%%",
                                    kf.offsetX * 100f,
                                    kf.offsetY * 100f,
                                    kf.scale,
                                    kf.rotation,
                                    kf.opacity * 100f
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onUpdateLayer(removeLayerKeyframeById(layer, kf.id)) },
                            modifier = Modifier.testTag("layer_keyframe_delete_${kf.id}")
                        ) {
                            Icon(VmIcons.Delete, contentDescription = tr("حذف الإطار", "Delete keyframe"))
                        }
                    }
                }
            }
        }
    }
}
