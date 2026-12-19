package com.example.videomix.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.videomix.domain.ChromaKeySettings
import com.example.videomix.domain.EditorDraft
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmSwitchRow
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.tr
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
 * Dedicated Chroma Key (Green/Blue Screen) editing panel powered by OpenGL ES 2.0 CbCr shader.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChromaKeyPanelContent(
    draft: EditorDraft,
    eyedropperActive: Boolean,
    onDraftChange: (EditorDraft) -> Unit,
    onToggleEyedropper: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    onPickChromaBgVideo: () -> Unit = {},
    onRefreshPreview: () -> Unit
) {
    val clip = draft.selectedClip
    if (clip == null) {
        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "أضف مقطع فيديو أولًا لتفعيل إزالة الخلفية بالكروما.",
                "Add a video clip first to enable Chroma Key background removal."
            )
        )
        return
    }
    if (clip.isStillImage) {
        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "مفتاح الكروما مخصص لمقاطع الفيديو عبر OpenGL ES 2.0. اختر مقطع فيديو لتطبيقه.",
                "Chroma Key applies to video clips via OpenGL ES 2.0 shader. Select a video clip to enable it."
            )
        )
        return
    }

    val ck = clip.chromaKey
    val updateCk: (ChromaKeySettings) -> Unit = { nextCk ->
        val nextClips = draft.clips.toMutableList()
        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
        nextClips[idx] = clip.copy(chromaKey = nextCk)
        onDraftChange(draft.copy(clips = nextClips))
    }

    VmSwitchRow(
        title = tr("تفعيل مفتاح الكروما", "Enable Chroma Key"),
        subtitle = tr(
            "يزيل اللون المحدد عبر شيدر OpenGL ES 2.0 ويستبدله بصورة أو فيديو متحرك أو لون.",
            "Removes the key color via OpenGL ES 2.0 CbCr shader and replaces it with a background video, image, or color."
        ),
        checked = ck.enabled,
        onCheckedChange = { updateCk(ck.copy(enabled = it)) }
    )

    // Quick Screen Presets
    Text(tr("قالب الشاشة", "Screen Presets"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmChip(
            label = tr("شاشة خضراء", "Green Screen"),
            selected = ck.enabled && ck.keyColorHex == 0xFF00C853L,
            onClick = { updateCk(ck.copy(enabled = true, keyColorHex = 0xFF00C853L, similarity = 0.36f, smoothness = 0.14f, spillSuppression = 0.35f)) }
        )
        VmChip(
            label = tr("شاشة زرقاء", "Blue Screen"),
            selected = ck.enabled && ck.keyColorHex == 0xFF0070F3L,
            onClick = { updateCk(ck.copy(enabled = true, keyColorHex = 0xFF0070F3L, similarity = 0.34f, smoothness = 0.14f, spillSuppression = 0.32f)) }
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
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(ck.keyColorHex))
                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                Text(
                    text = "#${String.format(Locale.US, "%06X", ck.keyColorHex and 0xFFFFFFL)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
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

        // Custom quick swatches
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
            label = tr("التشابه (Similarity)", "Similarity"),
            value = ck.similarity,
            valueRange = 0.08f..0.75f,
            valueText = "${(ck.similarity * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(similarity = it)) }
        )
        VmValueSlider(
            label = tr("تنعيم الحواف (Edge Smoothing)", "Edge Smoothing"),
            value = ck.smoothness,
            valueRange = 0.02f..0.40f,
            valueText = "${(ck.smoothness * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(smoothness = it)) }
        )
        VmValueSlider(
            label = tr("إزالة تسرب اللون (Spill Suppression)", "Spill Suppression"),
            value = ck.spillSuppression,
            valueRange = 0f..1.0f,
            valueText = "${(ck.spillSuppression * 100f).toInt()}%",
            onValueChange = { updateCk(ck.copy(spillSuppression = it)) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(tr("الخلفية البديلة", "Background Replacement"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = if (ck.backgroundVideoUri.isNullOrBlank()) {
                    tr("اختيار فيديو خلفية", "Pick BG Video")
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
                    tr("اختيار صورة خلفية", "Pick BG Image")
                } else {
                    tr("تغيير صورة الخلفية", "Change BG Image")
                },
                icon = VmIcons.Image,
                variant = VmButtonVariant.Secondary,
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
                    "فيديو خلفية متحرك مفعّل — يُدمج إطارًا بإطار عبر OpenGL ES 2.0 عند معاينة المحرك والتصدير النهائي (يتكرر تلقائيًا).",
                    "Moving video background active — composited frame-by-frame via OpenGL ES 2.0 in render preview & export (auto-loops)."
                )
            )
        }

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

        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "يدعم المحرك الخلفية الثابتة (صورة/لون) وفيديو الخلفية المتحرك عبر OpenGL ES 2.0 مع تنعيم الحواف وإزالة تسرب اللون.",
                "Supports solid color, static image, and moving video backgrounds via OpenGL ES 2.0 shader with feathering & spill suppression."
            )
        )

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onRefreshPreview) {
                Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
                Spacer(Modifier.width(6.dp))
                Text(tr("معاينة الكروما من المحرك", "Render Chroma preview"))
            }
        }
    }
}
