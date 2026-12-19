package com.example.videomix.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.ColorAdjustments
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransition
import com.example.videomix.domain.SpeedRampPreset
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmCard
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.screens.editor.AudioPanelContent
import com.example.videomix.ui.screens.editor.CaptionsPanelContent
import com.example.videomix.ui.screens.editor.ExportStudioPanelContent
import com.example.videomix.ui.screens.editor.KeyframesPanelContent
import com.example.videomix.ui.screens.editor.OverlaysPanelContent
import com.example.videomix.ui.screens.editor.TransformPanelContent
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorSettingsPanel(
    draft: EditorDraft,
    currentTimelineMs: Long,
    currentClipOffsetMs: Long,
    isRecordingVoiceover: Boolean,
    voiceoverElapsedMs: Long,
    onDraftChange: (EditorDraft) -> Unit,
    onSeekTimeline: (Long) -> Unit,
    onSeekToClipMs: (Long) -> Unit,
    onPickVideo: () -> Unit,
    onMoveClip: (delta: Int) -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onFreezeFrame: () -> Unit,
    onReverseClip: () -> Unit,
    onRemoveClip: () -> Unit,
    onPickMusic: () -> Unit,
    onPickOverlayImage: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    eyedropperActive: Boolean,
    onToggleEyedropper: () -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit,
    onToggleVoiceoverRecording: () -> Unit,
    onExtractAudio: () -> Unit,
    onRefreshPreview: () -> Unit
) {
    val isArabic = LocalIsArabic.current

    VmCard {
        AnimatedContent(targetState = draft.panel, label = "editor_panel") { panel ->
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
                PanelHeading(panel = panel, title = panel.localizedLabel(isArabic))

                when (panel) {
                    EditorPanel.CLIPS -> {
                        Text(
                            text = tr(
                                "أضف المقاطع، قسّم عند المؤشر، انسخ، جمّد إطارًا، أو اضبط السرعة.",
                                "Add clips, split at playhead, duplicate, freeze frame, or adjust speed."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            VmButton(tr("إضافة مقطع", "Add clip"), onPickVideo, variant = VmButtonVariant.Secondary, icon = VmIcons.Add, compact = true)
                            VmButton(tr("تقسيم عند المؤشر", "Split"), onSplitClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Split, enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage, compact = true)
                            VmButton(tr("نسخ المقطع", "Duplicate"), onDuplicateClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Copy, enabled = draft.selectedClip != null && draft.clips.size < 12, compact = true)
                            VmButton(tr("تجميد إطار", "Freeze frame"), onFreezeFrame, variant = VmButtonVariant.Secondary, icon = VmIcons.Freeze, enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage && draft.clips.size < 12, compact = true)
                            VmButton(
                                label = if (draft.selectedClip?.reversed == true) tr("استعادة الاتجاه الأصلي", "Restore forward") else tr("عكس المقطع", "Reverse clip"),
                                onClick = onReverseClip,
                                variant = if (draft.selectedClip?.reversed == true) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                                icon = VmIcons.Replay,
                                enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage,
                                compact = true
                            )
                            VmButton(tr("استخراج الصوت", "Extract audio"), onExtractAudio, variant = VmButtonVariant.Secondary, icon = VmIcons.AudioWave, enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage, compact = true)
                            VmButton(tr("حذف المقطع", "Remove clip"), onRemoveClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Delete, enabled = draft.selectedClip != null, compact = true)
                        }
                        if (draft.clips.size > 1) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                VmButton(
                                    label = tr("تحريك للسابق", "Move earlier"),
                                    icon = VmIcons.Back,
                                    variant = VmButtonVariant.Tonal,
                                    enabled = draft.selectedClipIndex > 0,
                                    compact = true,
                                    onClick = { onMoveClip(-1) }
                                )
                                VmButton(
                                    label = tr("تحريك للتالي", "Move later"),
                                    icon = VmIcons.Forward,
                                    variant = VmButtonVariant.Tonal,
                                    enabled = draft.selectedClipIndex < draft.clips.lastIndex,
                                    compact = true,
                                    onClick = { onMoveClip(1) }
                                )
                            }
                        }
                        val clip = draft.selectedClip
                        if (clip != null && !clip.isStillImage) {
                            VmValueSlider(
                                label = tr("سرعة المقطع", "Clip speed"),
                                value = clip.safeSpeed.toFloat(),
                                valueRange = 0.25f..4.0f,
                                valueText = String.format(Locale.US, "%.2f×", clip.safeSpeed),
                                onValueChange = { v ->
                                    val updated = draft.clips.toMutableList()
                                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                    updated[idx] = clip.copy(speed = v.toDouble())
                                    onDraftChange(draft.copy(clips = updated))
                                }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                listOf(0.25, 0.5, 1.0, 1.5, 2.0, 4.0).forEach { sp ->
                                    VmChip(
                                        label = "${sp}×",
                                        selected = abs(clip.safeSpeed - sp) < 0.03,
                                        onClick = {
                                            val updated = draft.clips.toMutableList()
                                            val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                            updated[idx] = clip.copy(speed = sp)
                                            onDraftChange(draft.copy(clips = updated))
                                        }
                                    )
                                }
                            }
                            Text(tr("منحنى السرعة (Speed Ramp)", "Speed ramp"), style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                SpeedRampPreset.entries.forEach { preset ->
                                    VmChip(
                                        label = preset.localizedLabel(isArabic),
                                        selected = clip.speedRamp == preset,
                                        onClick = {
                                            val updated = draft.clips.toMutableList()
                                            val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                            updated[idx] = clip.copy(speedRamp = preset)
                                            onDraftChange(draft.copy(clips = updated))
                                        }
                                    )
                                }
                            }
                        } else if (clip != null && clip.isStillImage) {
                            VmValueSlider(
                                label = tr("مدة الإطار المجمد", "Freeze frame duration"),
                                value = (clip.safeDurationMs / 1000f).coerceIn(0.5f, 10f),
                                valueRange = 0.5f..10f,
                                valueText = String.format(Locale.US, "%.1fs", clip.safeDurationMs / 1000f),
                                onValueChange = { sec ->
                                    val updated = draft.clips.toMutableList()
                                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                    updated[idx] = clip.copy(durationMs = (sec * 1000f).toLong())
                                    onDraftChange(draft.copy(clips = updated))
                                }
                            )
                        }
                    }

                    EditorPanel.TRANSFORM -> {
                        TransformPanelContent(draft = draft, onDraftChange = onDraftChange)
                    }

                    EditorPanel.KEYFRAMES -> {
                        KeyframesPanelContent(
                            draft = draft,
                            currentClipOffsetMs = currentClipOffsetMs,
                            onSeekToClipMs = onSeekToClipMs,
                            onDraftChange = onDraftChange,
                            onRefreshPreview = onRefreshPreview
                        )
                    }

                    EditorPanel.COLOR -> {
                        val color = draft.color
                        val presets = listOf(
                            Triple(tr("أصلي", "Original"), ColorAdjustments(), color == ColorAdjustments()),
                            Triple(tr("سينمائي", "Cinematic"), ColorAdjustments(contrast = 1.12, saturation = 0.88, temperature = -0.08, highlights = -0.08, shadows = 0.12), false),
                            Triple(tr("دافئ", "Warm"), ColorAdjustments(contrast = 1.04, saturation = 1.08, temperature = 0.42, tint = 0.08), false),
                            Triple(tr("بارد", "Cool"), ColorAdjustments(contrast = 1.04, saturation = 0.92, temperature = -0.38, tint = -0.05), false),
                            Triple(tr("أبيض وأسود", "B&W"), ColorAdjustments(contrast = 1.15, saturation = 0.0), false),
                            Triple(tr("حيوي", "Vivid"), ColorAdjustments(contrast = 1.08, saturation = 1.35, highlights = 0.05), false)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            presets.forEach { (label, preset, isDefault) ->
                                VmChip(
                                    label = label,
                                    selected = isDefault || color == preset,
                                    onClick = { onDraftChange(draft.copy(color = preset)) }
                                )
                            }
                        }
                        VmValueSlider(tr("السطوع", "Brightness"), color.brightness.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(brightness = it.toDouble()))) })
                        VmValueSlider(tr("التباين", "Contrast"), color.contrast.toFloat(), 0f..2f, { onDraftChange(draft.copy(color = color.copy(contrast = it.toDouble()))) })
                        VmValueSlider(tr("التشبع", "Saturation"), color.saturation.toFloat(), 0f..3f, { onDraftChange(draft.copy(color = color.copy(saturation = it.toDouble()))) })
                        VmValueSlider(tr("درجة الحرارة", "Temperature"), color.temperature.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(temperature = it.toDouble()))) })
                        VmValueSlider(tr("الصبغة", "Tint"), color.tint.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(tint = it.toDouble()))) })
                        VmValueSlider(tr("الإضاءة", "Highlights"), color.highlights.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(highlights = it.toDouble()))) })
                        VmValueSlider(tr("الظلال", "Shadows"), color.shadows.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(shadows = it.toDouble()))) })
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.BLUR -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            BlurMode.entries.forEach { mode ->
                                VmChip(
                                    label = mode.localizedLabel(isArabic),
                                    selected = draft.blurMode == mode,
                                    onClick = {
                                        val nextRatio = if (mode == BlurMode.BLURRED_CANVAS && draft.canvasRatio == CanvasRatio.ORIGINAL) {
                                            CanvasRatio.PORTRAIT
                                        } else {
                                            draft.canvasRatio
                                        }
                                        onDraftChange(draft.copy(blurMode = mode, canvasRatio = nextRatio))
                                    }
                                )
                            }
                        }
                        if (draft.blurMode != BlurMode.NONE) {
                            VmValueSlider(
                                label = tr("قوة التمويه", "Blur strength"),
                                value = draft.blurStrength.toFloat(),
                                valueRange = 1f..30f,
                                valueText = draft.blurStrength.toInt().toString(),
                                onValueChange = { onDraftChange(draft.copy(blurStrength = it.toDouble())) }
                            )
                        }
                        if (draft.blurMode == BlurMode.SELECTED_REGION) {
                            VmStatusBanner(
                                tone = VmStatusTone.Info,
                                text = tr(
                                    "اسحب الإطار فوق المعاينة لتحديد منطقة ثابتة للتمويه.",
                                    "Drag the box on the preview to position the privacy region."
                                )
                            )
                        }
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.EFFECTS -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            EditorEffect.entries.forEach { effect ->
                                val active = draft.effects.contains(effect)
                                VmChip(
                                    label = effect.localizedLabel(isArabic),
                                    selected = active,
                                    onClick = {
                                        val next = draft.effects.toMutableSet()
                                        if (active) next.remove(effect) else next.add(effect)
                                        onDraftChange(draft.copy(effects = next))
                                    }
                                )
                            }
                        }
                        if (draft.effects.isNotEmpty()) {
                            VmValueSlider(
                                label = tr("شدة التأثير", "Effect intensity"),
                                value = draft.effectIntensity.toFloat(),
                                valueRange = 0f..1f,
                                onValueChange = { onDraftChange(draft.copy(effectIntensity = it.toDouble())) }
                            )
                        }
                        val ckClip = draft.selectedClip
                        if (ckClip != null && !ckClip.isStillImage) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val ck = ckClip.chromaKey
                            val updateCk: (com.example.videomix.domain.ChromaKeySettings) -> Unit = { nextCk ->
                                val nextClips = draft.clips.toMutableList()
                                val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                                nextClips[idx] = ckClip.copy(chromaKey = nextCk)
                                onDraftChange(draft.copy(clips = nextClips))
                            }
                            com.example.videomix.ui.designsystem.VmSwitchRow(
                                title = tr("مفتاح الكروما (الشاشة الخضراء)", "Chroma Key (Green Screen)"),
                                subtitle = tr(
                                    "يزيل اللون المحدد عبر OpenGL ES ويستبدله بلون خلفية الإطار عند المعاينة والتصدير.",
                                    "Keys out the selected color via OpenGL ES shader and replaces it with your canvas background."
                                ),
                                checked = ck.enabled,
                                onCheckedChange = { updateCk(ck.copy(enabled = it)) }
                            )
                            if (ck.enabled) {
                                Text(tr("لون المفتاح", "Key color"), style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
                                    listOf(
                                        0xFF00C853L to tr("أخضر", "Green"),
                                        0xFF0070F3L to tr("أزرق", "Blue"),
                                        0xFF00BCD4L to tr("سماوي", "Cyan"),
                                        0xFFE91E63L to tr("أرجواني", "Magenta")
                                    ).forEach { (hex, desc) ->
                                        val selected = ck.keyColorHex == hex
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable(onClickLabel = desc) { updateCk(ck.copy(keyColorHex = hex)) },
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
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmButton(
                                        label = if (eyedropperActive) {
                                            tr("اضغط على المعاينة للالتقاط...", "Tap preview to pick…")
                                        } else {
                                            tr("القطّارة (Eyedropper)", "Eyedropper")
                                        },
                                        icon = VmIcons.Eyedropper,
                                        variant = if (eyedropperActive) VmButtonVariant.Primary else VmButtonVariant.Tonal,
                                        compact = true,
                                        onClick = onToggleEyedropper
                                    )
                                    VmButton(
                                        label = if (ck.backgroundImageUri.isNullOrBlank()) {
                                            tr("صورة خلفية للكروما", "BG Image")
                                        } else {
                                            tr("تغيير الخلفية", "Change BG")
                                        },
                                        icon = VmIcons.Image,
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        onClick = onPickChromaBgImage
                                    )
                                    if (!ck.backgroundImageUri.isNullOrBlank()) {
                                        VmButton(
                                            label = tr("إزالة الصورة", "Remove BG"),
                                            icon = VmIcons.Close,
                                            variant = VmButtonVariant.Ghost,
                                            compact = true,
                                            onClick = { updateCk(ck.copy(backgroundImageUri = null)) }
                                        )
                                    }
                                }
                                VmValueSlider(
                                    label = tr("التشابه (Similarity)", "Similarity"),
                                    value = ck.similarity,
                                    valueRange = 0.08f..0.75f,
                                    valueText = "${(ck.similarity * 100f).toInt()}%",
                                    onValueChange = { updateCk(ck.copy(similarity = it)) }
                                )
                                VmValueSlider(
                                    label = tr("النعومة (Smoothness)", "Smoothness"),
                                    value = ck.smoothness,
                                    valueRange = 0.02f..0.4f,
                                    valueText = "${(ck.smoothness * 100f).toInt()}%",
                                    onValueChange = { updateCk(ck.copy(smoothness = it)) }
                                )
                                VmValueSlider(
                                    label = tr("إزالة تسرب اللون (Spill)", "Spill suppression"),
                                    value = ck.spillSuppression,
                                    valueRange = 0f..1.0f,
                                    valueText = "${(ck.spillSuppression * 100f).toInt()}%",
                                    onValueChange = { updateCk(ck.copy(spillSuppression = it)) }
                                )
                            }
                        }
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.TRANSITIONS -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            EditorTransition.entries.forEach { t ->
                                VmChip(
                                    label = t.localizedLabel(isArabic),
                                    selected = draft.transition == t,
                                    onClick = { onDraftChange(draft.copy(transition = t)) }
                                )
                            }
                        }
                        VmValueSlider(
                            label = tr("مدة الانتقال", "Transition duration"),
                            value = draft.transitionSeconds.toFloat(),
                            valueRange = 0.1f..2.0f,
                            valueText = String.format(Locale.US, "%.1fs", draft.transitionSeconds),
                            onValueChange = { onDraftChange(draft.copy(transitionSeconds = it.toDouble())) }
                        )
                        VmStatusBanner(
                            tone = VmStatusTone.Info,
                            text = tr(
                                "اضغط على زر الوصلة بين أي مقطعين في الخط الزمني لتخصيص الانتقال.",
                                "Tap the transition button between clips on the timeline to customize."
                            )
                        )
                    }

                    EditorPanel.AUDIO -> {
                        AudioPanelContent(
                            draft = draft,
                            isRecordingVoiceover = isRecordingVoiceover,
                            voiceoverElapsedMs = voiceoverElapsedMs,
                            onDraftChange = onDraftChange,
                            onPickMusic = onPickMusic,
                            onExtractAudio = onExtractAudio,
                            onToggleVoiceoverRecording = onToggleVoiceoverRecording
                        )
                    }

                    EditorPanel.OVERLAYS -> {
                        OverlaysPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange,
                            onPickOverlayImage = onPickOverlayImage,
                            onRefreshPreview = onRefreshPreview
                        )
                    }

                    EditorPanel.CAPTIONS -> {
                        CaptionsPanelContent(
                            draft = draft,
                            currentTimelineMs = currentTimelineMs,
                            onDraftChange = onDraftChange,
                            onSeekTo = onSeekTimeline,
                            onImportSrt = onImportSrt,
                            onExportSrt = onExportSrt
                        )
                    }

                    EditorPanel.EXPORT -> {
                        ExportStudioPanelContent(draft = draft, onDraftChange = onDraftChange)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHeading(panel: EditorPanel, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(VmSizes.iconContainerSm)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = VmIcons.forPanel(panel),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(VmSizes.iconSm)
            )
        }
        Spacer(modifier = Modifier.width(VmSpacing.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PreviewActionButton(onRefreshPreview: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = onRefreshPreview) {
            Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
            Spacer(Modifier.width(6.dp))
            Text(tr("معاينة من محرك التصدير", "Render engine preview"))
        }
    }
}
