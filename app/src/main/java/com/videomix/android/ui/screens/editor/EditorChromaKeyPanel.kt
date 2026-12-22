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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import com.videomix.android.domain.ChromaKeySettings
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerType
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmSwitchRow
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.tr
import java.util.Locale

private val ChromaCanvasBgPalette = listOf(
    0xFF0E1018L,
    0xFF000000L,
    0xFFFFFFFFL,
    0xFF1E1B4BL,
    0xFF0F172AL,
    0xFF0B2E28L,
    0xFF3F1D2EL
)

/**
 * Layer-based Chroma Key (Green/Blue Screen) panel strictly restricted to VIDEO layers
 * (selected LayerType.VIDEO overlay OR main timeline video clip when no non-video layer is focused).
 * Never activates on image, text, sticker, drawing, line, or effect layers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChromaKeyPanelContent(
    draft: EditorDraft,
    eyedropperActive: Boolean,
    onDraftChange: (EditorDraft) -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit = {},
    onToggleEyedropper: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    onPickChromaBgVideo: () -> Unit = {},
    onRefreshPreview: () -> Unit,
    onSelectVideoTarget: () -> Unit = {},
    onAddVideoLayer: () -> Unit = {}
) {
    val selectedLayer = draft.selectedLayer
    val videoLayerTarget = selectedLayer?.takeIf { it.type == LayerType.VIDEO }
    val nonVideoLayerSelected = selectedLayer != null && selectedLayer.type != LayerType.VIDEO
    val mainVideoClipTarget = if (selectedLayer == null) {
        draft.selectedClip?.takeIf { !it.isStillImage }
    } else null

    // Strictly block Chroma Key on non-video elements
    if (nonVideoLayerSelected || (videoLayerTarget == null && mainVideoClipTarget == null)) {
        VmStatusBanner(
            tone = VmStatusTone.Warning,
            text = tr(
                "الكروما متاحة لطبقات ومقاطع الفيديو فقط، وليست متاحة للصور أو النصوص أو الملصقات أو الرسم.",
                "Chroma Key is available for video layers and video clips only — not for images, text, stickers, or drawings."
            )
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            val hasMainVideo = draft.selectedClip?.isStillImage == false
            val hasVideoLayer = draft.layers.any { it.type == LayerType.VIDEO }
            if (hasMainVideo || hasVideoLayer) {
                VmButton(
                    label = tr("تحديد طبقة فيديو", "Select Video Layer"),
                    icon = VmIcons.VideoLibrary,
                    variant = VmButtonVariant.Secondary,
                    compact = true,
                    onClick = onSelectVideoTarget
                )
            }
            VmButton(
                label = tr("إضافة طبقة فيديو", "Add Video Layer"),
                icon = VmIcons.Add,
                compact = true,
                onClick = onAddVideoLayer
            )
        }
        return
    }

    val isLayerTarget = videoLayerTarget != null
    val ck = if (isLayerTarget) videoLayerTarget!!.chromaKey else mainVideoClipTarget!!.chromaKey
    val targetLabel = if (isLayerTarget) {
        tr("الهدف: طبقة الفيديو «${videoLayerTarget!!.name}»", "Target: Video layer \"${videoLayerTarget!!.name}\"")
    } else {
        tr("الهدف: مقطع الفيديو الرئيسي", "Target: Main video clip")
    }

    val updateCk: (ChromaKeySettings) -> Unit = { nextCk ->
        if (isLayerTarget) {
            onUpdateLayer(videoLayerTarget!!.copy(chromaKey = nextCk))
        } else {
            val nextClips = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
            nextClips[idx] = mainVideoClipTarget!!.copy(chromaKey = nextCk)
            onDraftChange(draft.copy(clips = nextClips))
        }
    }

    VmStatusBanner(
        tone = VmStatusTone.Info,
        icon = VmIcons.VideoLibrary,
        text = targetLabel
    )

    VmSwitchRow(
        title = tr("تفعيل مفتاح الكروما", "Enable Chroma Key"),
        subtitle = if (isLayerTarget) {
            tr(
                "يطبق على طبقة الفيديو المحددة فقط مع إبقاء الخلفية كطبقة مستقلة والأصل محفوظًا.",
                "Applies to the selected foreground video layer only. Background stays separate and original video is preserved."
            )
        } else {
            tr(
                "يزيل اللون المحدد عبر شيدر OpenGL ES 2.0 ويستبدله بخلفية فيديو متحركة أو صورة أو لون مستقل.",
                "Removes the key color via OpenGL ES 2.0 CbCr shader with a separate background video, image, or color."
            )
        },
        checked = ck.enabled,
        onCheckedChange = { updateCk(ck.copy(enabled = it)) }
    )

    Text(tr("قالب الشاشة", "Screen Presets"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmChip(
            label = tr("شاشة خضراء", "Green Screen"),
            selected = ck.enabled && ck.keyColorHex == 0xFF00C853L,
            onClick = {
                updateCk(
                    ck.copy(
                        enabled = true,
                        keyColorHex = 0xFF00C853L,
                        similarity = 0.36f,
                        tolerance = 0.0f,
                        smoothness = 0.14f,
                        feathering = 0.0f,
                        spillSuppression = 0.35f
                    )
                )
            }
        )
        VmChip(
            label = tr("شاشة زرقاء", "Blue Screen"),
            selected = ck.enabled && ck.keyColorHex == 0xFF0070F3L,
            onClick = {
                updateCk(
                    ck.copy(
                        enabled = true,
                        keyColorHex = 0xFF0070F3L,
                        similarity = 0.34f,
                        tolerance = 0.0f,
                        smoothness = 0.14f,
                        feathering = 0.0f,
                        spillSuppression = 0.32f
                    )
                )
            }
        )
        VmChip(
            label = tr("سماوي", "Cyan"),
            selected = ck.enabled && ck.keyColorHex == 0xFF00BCD4L,
            onClick = { updateCk(ck.copy(enabled = true, keyColorHex = 0xFF00BCD4L)) }
        )
        VmChip(
            label = tr("أرجواني", "Magenta"),
            selected = ck.enabled && ck.keyColorHex == 0xFFE91E63L,
            onClick = { updateCk(ck.copy(enabled = true, keyColorHex = 0xFFE91E63L)) }
        )
    }

    if (ck.enabled) {
        // Key Color square swatch + Eyedropper matching reference layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(ck.keyColorHex))
                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .testTag("chroma_key_color_swatch")
                )
                Column {
                    Text(
                        text = tr("اللون الرئيسي", "Key Color"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "#${String.format(Locale.US, "%06X", ck.keyColorHex and 0xFFFFFFL)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            VmButton(
                label = if (eyedropperActive) {
                    tr("اضغط على المعاينة…", "Tap preview frame…")
                } else {
                    tr("القطّارة (Eyedropper)", "Eyedropper")
                },
                icon = VmIcons.Eyedropper,
                variant = if (eyedropperActive) VmButtonVariant.Primary else VmButtonVariant.Tonal,
                compact = true,
                onClick = onToggleEyedropper
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
            listOf(
                0xFF00C853L, 0xFF00FF00L, 0xFF2E7D32L,
                0xFF0070F3L, 0xFF00BCD4L, 0xFFE91E63L
            ).forEach { hex ->
                val selected = ck.keyColorHex == hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { updateCk(ck.copy(keyColorHex = hex)) },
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        VmValueSlider(
            label = tr("المقدمة / العتبة", "Foreground / Threshold"),
            value = ck.similarity,
            valueRange = 0.08f..0.75f,
            valueText = "${(ck.similarity * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(similarity = it)) }
        )
        VmValueSlider(
            label = tr("الخلفية / التنعيم", "Background / Smoothing"),
            value = ck.smoothness,
            valueRange = 0.02f..0.50f,
            valueText = "${(ck.smoothness * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(smoothness = it)) }
        )
        VmValueSlider(
            label = tr("التفاوت الدقيق (Tolerance)", "Tolerance"),
            value = ck.tolerance,
            valueRange = -0.25f..0.40f,
            valueText = String.format(Locale.US, "%+d%%", (ck.tolerance * 100f).toInt()),
            onValueChange = { updateCk(ck.copy(tolerance = it)) }
        )
        VmValueSlider(
            label = tr("التدرج الريشي (Feathering)", "Feathering"),
            value = ck.feathering,
            valueRange = 0f..0.50f,
            valueText = "${(ck.feathering * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(feathering = it)) }
        )
        VmValueSlider(
            label = tr("إزالة تسرب اللون (Spill Suppression)", "Spill Suppression"),
            value = ck.spillSuppression,
            valueRange = 0f..1.0f,
            valueText = "${(ck.spillSuppression * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(spillSuppression = it)) }
        )

        // Detail Curve slider + real-time curve preview canvas
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            val curveColor = MaterialTheme.colorScheme.primary
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            Canvas(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, gridColor, RoundedCornerShape(8.dp))
            ) {
                val w = size.width
                val h = size.height
                drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1f)
                drawLine(gridColor, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1f)
                val gamma = 2f.pow((0.5f - ck.detailCurve.coerceIn(0f, 1f)) * 2.2f)
                val p = Path()
                for (step in 0..24) {
                    val x = step / 24f
                    val y = x.pow(gamma).coerceIn(0f, 1f)
                    if (step == 0) p.moveTo(x * w, h - y * h) else p.lineTo(x * w, h - y * h)
                }
                drawPath(p, color = curveColor, style = Stroke(width = 2.5.dp.toPx()))
            }
            Column(modifier = Modifier.weight(1f)) {
                VmValueSlider(
                    label = tr("منحنى التفاصيل", "Detail Curve"),
                    value = ck.detailCurve.coerceIn(0f, 1f),
                    valueRange = 0f..1f,
                    valueText = "${(ck.detailCurve.coerceIn(0f, 1f) * 100f).toInt()}%",
                    onValueChange = { updateCk(ck.copy(detailCurve = it)) }
                )
            }
        }

        // Real B&W Alpha Mask preview toggle
        VmSwitchRow(
            title = tr("إظهار القناع", "Show Mask"),
            subtitle = tr(
                "يعرض قناع العزل بالأبيض والأسود (الأبيض ظاهر، الأسود شفاف) لضبط الحواف بدقة.",
                "Displays the black & white alpha matte (white kept, black removed) for precise edges."
            ),
            checked = ck.showMask,
            onCheckedChange = { updateCk(ck.copy(showMask = it)) },
            modifier = Modifier.testTag("chroma_show_mask_switch")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            tr("طبقة الخلفية المستقلة", "Separate Background Layer"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = if (ck.backgroundVideoUri.isNullOrBlank()) {
                    tr("فيديو خلفية", "BG Video")
                } else {
                    tr("تغيير فيديو الخلفية", "Change BG Video")
                },
                icon = VmIcons.VideoLibrary,
                variant = if (!ck.backgroundVideoUri.isNullOrBlank()) VmButtonVariant.Primary else VmButtonVariant.Secondary,
                compact = true,
                onClick = onPickChromaBgVideo
            )
            VmButton(
                label = if (ck.backgroundImageUri.isNullOrBlank()) {
                    tr("صورة خلفية", "BG Image")
                } else {
                    tr("تغيير صورة الخلفية", "Change BG Image")
                },
                icon = VmIcons.Image,
                variant = if (!ck.backgroundImageUri.isNullOrBlank()) VmButtonVariant.Primary else VmButtonVariant.Secondary,
                compact = true,
                onClick = onPickChromaBgImage
            )
            if (!ck.backgroundImageUri.isNullOrBlank() || !ck.backgroundVideoUri.isNullOrBlank()) {
                VmButton(
                    label = tr("إزالة الخلفية", "Clear BG"),
                    icon = VmIcons.Close,
                    variant = VmButtonVariant.Ghost,
                    compact = true,
                    onClick = { updateCk(ck.copy(backgroundImageUri = null, backgroundVideoUri = null)) }
                )
            }
        }

        if (!ck.backgroundVideoUri.isNullOrBlank()) {
            VmStatusBanner(
                tone = VmStatusTone.Success,
                text = tr(
                    "فيديو خلفية متحرك نشط ومستقل — متزامن مع الخط الزمني في المعاينة والتصدير النهائي.",
                    "Moving video background active — composited separately behind the foreground video layer in preview & export."
                )
            )
        }

        if (!isLayerTarget) {
            Text(tr("أو لون خلفية ثابت", "Or solid background color"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
                ChromaCanvasBgPalette.forEach { hex ->
                    val selected = ck.backgroundImageUri.isNullOrBlank() && ck.backgroundVideoUri.isNullOrBlank() && draft.backgroundColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                updateCk(ck.copy(backgroundImageUri = null, backgroundVideoUri = null))
                                onDraftChange(draft.copy(backgroundColorHex = hex))
                            },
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
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onRefreshPreview) {
                Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
                Spacer(Modifier.width(6.dp))
                Text(tr("معاينة الكروما من المحرك", "Render Chroma preview"))
            }
        }
    }
}
