package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerCropSettings
import com.videomix.android.domain.LayerMaskShape
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Builds a Compose Path matching the exact shape mask rendered by LayersOverlayRenderer on export.
 */
fun buildComposeMaskPath(shape: LayerMaskShape, bounds: Rect): Path {
    val path = Path()
    val w = bounds.width.coerceAtLeast(1f)
    val h = bounds.height.coerceAtLeast(1f)
    val cx = bounds.left + w / 2f
    val cy = bounds.top + h / 2f
    when (shape) {
        LayerMaskShape.RECTANGLE -> path.addRect(bounds)
        LayerMaskShape.ROUNDED -> {
            val r = min(w, h) * 0.2f
            path.addRoundRect(RoundRect(bounds, CornerRadius(r, r)))
        }
        LayerMaskShape.CIRCLE -> {
            val radius = min(w, h) / 2f
            path.addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
        }
        LayerMaskShape.OVAL -> path.addOval(bounds)
        LayerMaskShape.DIAMOND -> {
            path.moveTo(cx, bounds.top)
            path.lineTo(bounds.right, cy)
            path.lineTo(cx, bounds.bottom)
            path.lineTo(bounds.left, cy)
            path.close()
        }
        LayerMaskShape.TRIANGLE -> {
            path.moveTo(cx, bounds.top)
            path.lineTo(bounds.right, bounds.bottom)
            path.lineTo(bounds.left, bounds.bottom)
            path.close()
        }
        LayerMaskShape.HEART -> {
            path.moveTo(cx, bounds.bottom - h * 0.08f)
            path.cubicTo(
                bounds.left - w * 0.04f, bounds.top + h * 0.56f,
                bounds.left + w * 0.06f, bounds.top + h * 0.02f,
                cx, bounds.top + h * 0.30f
            )
            path.cubicTo(
                bounds.right - w * 0.06f, bounds.top + h * 0.02f,
                bounds.right + w * 0.04f, bounds.top + h * 0.56f,
                cx, bounds.bottom - h * 0.08f
            )
            path.close()
        }
        LayerMaskShape.STAR -> {
            val outer = min(w, h) / 2f
            val inner = outer * 0.44f
            for (i in 0 until 10) {
                val angle = Math.toRadians((-90.0 + i * 36.0))
                val r = if (i % 2 == 0) outer else inner
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
    }
    return path
}

/**
 * Dedicated Crop & Shape Mask panel for layers (`قص / قناع`).
 * Every control maps 1:1 to live Compose preview clipping and Media3 export masking.
 */
@Composable
fun LayerCropControls(
    layer: EditorLayer,
    onUpdateLayer: (EditorLayer) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val crop = layer.crop
    val accent = Color(0xFFFACC15)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("layer_crop_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("القص والقناع", "Crop & Mask"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tr("قص حواف الطبقة أو تطبيق شكل قناع ناعم", "Trim layer edges or apply a soft shape mask"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = crop.enabled,
                onCheckedChange = { enabled ->
                    onUpdateLayer(layer.copy(crop = crop.copy(enabled = enabled)))
                },
                modifier = Modifier.testTag("layer_crop_enabled_switch")
            )
        }

        // Miniature visual crop preview showing the active crop region and mask outline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(Color(0xFF16161B))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(VmRadius.md)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .width(128.dp)
                    .height(68.dp)
            ) {
                // Full layer frame
                drawRoundRect(
                    color = Color(0xFF334155),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                val boundsArr = crop.safeBounds()
                val rect = Rect(
                    left = boundsArr[0] * size.width,
                    top = boundsArr[1] * size.height,
                    right = boundsArr[2] * size.width,
                    bottom = boundsArr[3] * size.height
                )
                val shapePath = if (crop.enabled && crop.maskEnabled) {
                    buildComposeMaskPath(crop.maskShape, rect)
                } else {
                    Path().apply { addRect(rect) }
                }
                drawPath(
                    path = shapePath,
                    color = if (crop.enabled) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.25f)
                )
                drawPath(
                    path = shapePath,
                    color = if (crop.enabled) accent else Color.White.copy(alpha = 0.6f),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        if (crop.enabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("يسار", "Left"),
                        value = crop.left,
                        valueRange = 0f..0.45f,
                        valueText = "${(crop.left * 100).toInt()}%",
                        onValueChange = {
                            onUpdateLayer(layer.copy(crop = crop.copy(left = it)))
                        }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("يمين", "Right"),
                        value = crop.right,
                        valueRange = 0f..0.45f,
                        valueText = "${(crop.right * 100).toInt()}%",
                        onValueChange = {
                            onUpdateLayer(layer.copy(crop = crop.copy(right = it)))
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("أعلى", "Top"),
                        value = crop.top,
                        valueRange = 0f..0.45f,
                        valueText = "${(crop.top * 100).toInt()}%",
                        onValueChange = {
                            onUpdateLayer(layer.copy(crop = crop.copy(top = it)))
                        }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("أسفل", "Bottom"),
                        value = crop.bottom,
                        valueRange = 0f..0.45f,
                        valueText = "${(crop.bottom * 100).toInt()}%",
                        onValueChange = {
                            onUpdateLayer(layer.copy(crop = crop.copy(bottom = it)))
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("قناع الشكل (Mask)", "Shape Mask"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = crop.maskEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateLayer(layer.copy(crop = crop.copy(maskEnabled = enabled)))
                    },
                    modifier = Modifier.testTag("layer_mask_enabled_switch")
                )
            }

            if (crop.maskEnabled) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    items(LayerMaskShape.entries) { shape ->
                        val selected = crop.maskShape == shape
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(
                                    if (selected) accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(VmRadius.sm)
                                )
                                .clickable {
                                    onUpdateLayer(layer.copy(crop = crop.copy(maskShape = shape)))
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("mask_shape_${shape.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                val pad = 2.dp.toPx()
                                val b = Rect(pad, pad, size.width - pad, size.height - pad)
                                drawPath(
                                    path = buildComposeMaskPath(shape, b),
                                    color = if (selected) accent else Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = shape.localizedLabel(isArabic),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                VmValueSlider(
                    label = tr("تنعيم الحواف (Feather)", "Edge Feather"),
                    value = crop.feather,
                    valueRange = 0f..1f,
                    valueText = "${(crop.feather * 100).toInt()}%",
                    onValueChange = {
                        onUpdateLayer(layer.copy(crop = crop.copy(feather = it)))
                    }
                )
            }

            VmButton(
                label = tr("إعادة ضبط القص", "Reset Crop"),
                icon = VmIcons.Undo,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = { onUpdateLayer(layer.copy(crop = LayerCropSettings())) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("layer_crop_reset_button")
            )
        }
    }
}
