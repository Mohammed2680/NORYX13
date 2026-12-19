package com.example.videomix.ui.screens.editor

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.Keyframe
import com.example.videomix.domain.MotionPreset
import com.example.videomix.domain.SpeedRampPreset
import com.example.videomix.domain.formatDuration
import com.example.videomix.domain.sampleKeyframes
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyframesPanelContent(
    draft: EditorDraft,
    currentClipOffsetMs: Long,
    onSeekToClipMs: (Long) -> Unit,
    onDraftChange: (EditorDraft) -> Unit,
    onRefreshPreview: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val clip = draft.selectedClip

    if (clip == null) {
        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr("اختر مقطعًا أولًا لإضافة الإطارات المفتاحية أو منحنيات السرعة.", "Select a clip first to add keyframes or speed ramps.")
        )
        return
    }

    val safeTimeMs = currentClipOffsetMs.coerceIn(0L, clip.selectedDurationMs)
    val sortedKeyframes = remember(clip.keyframes) { clip.keyframes.sortedBy { it.timeMs } }
    val matchingKeyframe = remember(sortedKeyframes, safeTimeMs) {
        sortedKeyframes.firstOrNull { abs(it.timeMs - safeTimeMs) <= 150L }
    }
    val sampled = remember(sortedKeyframes, safeTimeMs) {
        sampleKeyframes(sortedKeyframes, safeTimeMs)
    }

    var offsetX by remember { mutableFloatStateOf(sampled.offsetX) }
    var offsetY by remember { mutableFloatStateOf(sampled.offsetY) }
    var scale by remember { mutableFloatStateOf(sampled.scale) }
    var rotation by remember { mutableFloatStateOf(sampled.rotation) }
    var opacity by remember { mutableFloatStateOf(sampled.opacity) }

    LaunchedEffect(clip.id, matchingKeyframe?.id, safeTimeMs / 150L) {
        offsetX = sampled.offsetX
        offsetY = sampled.offsetY
        scale = sampled.scale
        rotation = sampled.rotation
        opacity = sampled.opacity
    }

    val updateClip: (com.example.videomix.domain.EditorClip) -> Unit = { updatedClip ->
        val nextClips = draft.clips.toMutableList()
        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
        nextClips[idx] = updatedClip
        onDraftChange(draft.copy(clips = nextClips))
    }

    Text(
        text = tr(
            "أضف إطارات مفتاحية لتحريك الموقع والحجم والدوران والشفافية بسلاسة عبر GPU.",
            "Add keyframes to animate position, scale, rotation, and opacity smoothly on GPU."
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
            text = tr("الوقت داخل المقطع: ", "Clip time: ") + formatDuration(safeTimeMs),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        if (sortedKeyframes.isNotEmpty()) {
            TextButton(onClick = { updateClip(clip.copy(keyframes = emptyList())) }) {
                Text(tr("مسح الكل", "Clear all"))
            }
        }
    }

    VmValueSlider(
        label = tr("الإزاحة الأفقية (X)", "Position X"),
        value = offsetX,
        valueRange = -0.5f..0.5f,
        valueText = String.format(Locale.US, "%+.0f%%", offsetX * 100f),
        onValueChange = { offsetX = it }
    )
    VmValueSlider(
        label = tr("الإزاحة العمودية (Y)", "Position Y"),
        value = offsetY,
        valueRange = -0.5f..0.5f,
        valueText = String.format(Locale.US, "%+.0f%%", offsetY * 100f),
        onValueChange = { offsetY = it }
    )
    VmValueSlider(
        label = tr("التكبير (Scale)", "Scale"),
        value = scale,
        valueRange = 0.5f..2.5f,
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
                tr("إضافة إطار عند ${formatDuration(safeTimeMs)}", "Add at ${formatDuration(safeTimeMs)}")
            },
            icon = VmIcons.Add,
            variant = VmButtonVariant.Secondary,
            compact = true,
            onClick = {
                val targetTime = matchingKeyframe?.timeMs ?: safeTimeMs
                val updated = if (matchingKeyframe != null) {
                    clip.keyframes.map {
                        if (it.id == matchingKeyframe.id) {
                            it.copy(offsetX = offsetX, offsetY = offsetY, scale = scale, rotation = rotation, opacity = opacity)
                        } else {
                            it
                        }
                    }
                } else {
                    clip.keyframes + Keyframe(
                        timeMs = targetTime,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        scale = scale,
                        rotation = rotation,
                        opacity = opacity
                    )
                }
                updateClip(clip.copy(keyframes = updated.sortedBy { it.timeMs }))
            }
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
                "لا توجد إطارات مفتاحية بعد. أضف إطارًا في بداية المقطع وآخر في نهايته لإنشاء حركة.",
                "No keyframes yet. Add one near the start and another near the end to animate."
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
                        .clickable { onSeekToClipMs(kf.timeMs) }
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
                    IconButton(onClick = {
                        updateClip(clip.copy(keyframes = clip.keyframes.filterNot { it.id == kf.id }))
                    }) {
                        Icon(VmIcons.Delete, contentDescription = tr("حذف الإطار", "Delete keyframe"))
                    }
                }
            }
        }
    }

    Text(tr("تأثيرات الكاميرا والحركة (Ken Burns)", "Zoom & Motion Presets"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        MotionPreset.entries.forEach { preset ->
            VmChip(
                label = preset.localizedLabel(isArabic),
                selected = clip.motionPreset == preset,
                onClick = { updateClip(clip.copy(motionPreset = preset)) }
            )
        }
    }

    if (!clip.isStillImage) {
        Text(tr("منحنى السرعة (Speed Ramp)", "Speed ramp preset"), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            SpeedRampPreset.entries.forEach { preset ->
                VmChip(
                    label = preset.localizedLabel(isArabic),
                    selected = clip.speedRamp == preset,
                    onClick = { updateClip(clip.copy(speedRamp = preset)) }
                )
            }
        }
        if (clip.speedRamp != SpeedRampPreset.UNIFORM) {
            Text(
                text = tr(
                    "يُطبّق التصدير متوسط سرعة المنحنى (${String.format(Locale.US, "%.2f×", clip.speedRamp.averageFactor())}) مع الحفاظ على التزامن الصوتي عبر Media3.",
                    "Export applies the preset average factor (${String.format(Locale.US, "%.2f×", clip.speedRamp.averageFactor())}) for reliable Media3 audio/video sync."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = onRefreshPreview) {
            Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("معاينة من محرك التصدير", "Render engine preview"))
        }
    }
}
