package com.videomix.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.AnimationEasing
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.OverlayAnimation
import com.videomix.android.domain.OverlayExitAnimation
import com.videomix.android.domain.SpeedRampPreset
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmCard
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.screens.editor.AudioPanelContent
import com.videomix.android.ui.screens.editor.BackgroundPanelContent
import com.videomix.android.ui.screens.editor.ChromaKeyPanelContent
import com.videomix.android.ui.screens.editor.DrawingPanelContent
import com.videomix.android.ui.screens.editor.KeyframesPanelContent
import com.videomix.android.ui.screens.editor.OverlaysPanelContent
import com.videomix.android.ui.screens.editor.StickersPanelContent
import com.videomix.android.ui.screens.editor.TextAndSubtitlesPanelContent
import com.videomix.android.ui.screens.editor.TransformPanelContent
import com.videomix.android.ui.screens.editor.TransitionsPanelContent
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
    textSubTab: Int = 0,
    onDraftChange: (EditorDraft) -> Unit,
    onSeekTimeline: (Long) -> Unit,
    onSeekToClipMs: (Long) -> Unit,
    onPickVideo: () -> Unit,
    onPickImageClip: () -> Unit,
    onReplaceClipMedia: () -> Unit,
    onMoveClip: (delta: Int) -> Unit,
    onSplitClip: () -> Unit,
    onCutClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onFreezeFrame: () -> Unit,
    onReverseClip: () -> Unit,
    onRemoveClip: () -> Unit,
    onPickMusic: () -> Unit,
    onReplaceAudioTrack: (String) -> Unit = {},
    onPickOverlayImage: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    onPickChromaBgVideo: () -> Unit = {},
    onImportAnimatedSticker: () -> Unit = {},
    eyedropperActive: Boolean,
    onToggleEyedropper: () -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit,
    onToggleVoiceoverRecording: () -> Unit,
    onExtractAudio: () -> Unit,
    onRefreshPreview: () -> Unit,
    importedFonts: List<com.videomix.android.data.ImportedFontRecord> = emptyList(),
    onOpenFontLibrary: () -> Unit = {},
    onOpenFontLibraryForLayer: (com.videomix.android.domain.EditorLayer) -> Unit = {},
    onAddTextLayer: () -> Unit = {},
    onOpenAddLayer: () -> Unit = {},
    onSelectLayer: (String?) -> Unit = {},
    onUpdateLayer: (com.videomix.android.domain.EditorLayer) -> Unit = {},
    onDuplicateLayer: (com.videomix.android.domain.EditorLayer) -> Unit = {},
    onDeleteLayer: (String) -> Unit = {},
    onMoveLayerZOrder: (String, Int) -> Unit = { _, _ -> },
    drawingModeActive: Boolean = false,
    activeBrushStyle: com.videomix.android.domain.BrushStyle = com.videomix.android.domain.BrushStyle.PEN,
    activeBrushColorHex: Long = 0xFF8B5CF6L,
    activeBrushSize: Float = 0.012f,
    activeBrushOpacity: Float = 1.0f,
    activeEraser: Boolean = false,
    canUndoStroke: Boolean = false,
    canRedoStroke: Boolean = false,
    onToggleDrawingMode: (Boolean) -> Unit = {},
    onChangeBrushStyle: (com.videomix.android.domain.BrushStyle) -> Unit = {},
    onChangeBrushColor: (Long) -> Unit = {},
    onChangeBrushSize: (Float) -> Unit = {},
    onChangeBrushOpacity: (Float) -> Unit = {},
    onChangeEraser: (Boolean) -> Unit = {},
    onUndoStroke: () -> Unit = {},
    onRedoStroke: () -> Unit = {},
    onClearStrokes: () -> Unit = {},
    onAddStickerLayer: () -> Unit = {},
    onAddDrawingLayer: () -> Unit = {},
    onAddVideoLayer: () -> Unit = {},
    onSelectVideoTarget: () -> Unit = {},
    onOpenChromaForLayer: () -> Unit = {}
) {
    val isArabic = LocalIsArabic.current

    VmCard {
        AnimatedContent(
            targetState = draft.panel,
            transitionSpec = {
                (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 16 }) togetherWith
                    fadeOut(tween(110))
            },
            label = "editor_panel"
        ) { panel ->
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
                PanelHeading(panel = panel, title = panel.localizedLabel(isArabic))

                when (panel) {
                    EditorPanel.CLIPS -> {
                        Text(
                            text = tr(
                                "أضف فيديوهات أو صورًا، قصّ، قسّم عند المؤشر، انسخ، بدّل، جمّد إطارًا، اعكس، أو اضبط السرعة والتدوير.",
                                "Add videos or images, split, cut, duplicate, replace, freeze, reverse, speed-ramp, or rotate/crop."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            VmButton(tr("إضافة فيديو", "Add video"), onPickVideo, variant = VmButtonVariant.Secondary, icon = VmIcons.VideoLibrary, compact = true)
                            VmButton(tr("إضافة صورة", "Add image"), onPickImageClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Image, compact = true)
                            VmButton(tr("تقسيم", "Split"), onSplitClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Split, enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage, compact = true)
                            VmButton(tr("قص", "Cut"), onCutClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Cut, enabled = draft.selectedClip != null, compact = true)
                            VmButton(tr("نسخ", "Duplicate"), onDuplicateClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Copy, enabled = draft.selectedClip != null && draft.clips.size < 12, compact = true)
                            VmButton(tr("استبدال", "Replace"), onReplaceClipMedia, variant = VmButtonVariant.Secondary, icon = VmIcons.Swap, enabled = draft.selectedClip != null, compact = true)
                            VmButton(tr("تجميد إطار", "Freeze"), onFreezeFrame, variant = VmButtonVariant.Secondary, icon = VmIcons.Freeze, enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage && draft.clips.size < 12, compact = true)
                            VmButton(
                                label = if (draft.selectedClip?.reversed == true) tr("استعادة الاتجاه", "Forward") else tr("عكس المقطع", "Reverse"),
                                onClick = onReverseClip,
                                variant = if (draft.selectedClip?.reversed == true) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                                icon = VmIcons.Replay,
                                enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage,
                                compact = true
                            )
                            VmButton(tr("حذف", "Delete"), onRemoveClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Delete, enabled = draft.selectedClip != null, compact = true)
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
                                label = tr("سرعة التشغيل", "Playback Speed"),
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
                            Text(tr("منحنى السرعة (Speed Ramp)", "Speed Ramping"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                label = tr("مدة الصورة", "Image Duration"),
                                value = (clip.safeDurationMs / 1000f).coerceIn(0.5f, 15f),
                                valueRange = 0.5f..15f,
                                valueText = String.format(Locale.US, "%.1fs", clip.safeDurationMs / 1000f),
                                onValueChange = { sec ->
                                    val updated = draft.clips.toMutableList()
                                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                    updated[idx] = clip.copy(durationMs = (sec * 1000f).toLong())
                                    onDraftChange(draft.copy(clips = updated))
                                }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TransformPanelContent(draft = draft, onDraftChange = onDraftChange)
                    }

                    EditorPanel.AUDIO -> {
                        AudioPanelContent(
                            draft = draft,
                            isRecordingVoiceover = isRecordingVoiceover,
                            voiceoverElapsedMs = voiceoverElapsedMs,
                            onDraftChange = onDraftChange,
                            onPickMusic = onPickMusic,
                            onReplaceTrack = onReplaceAudioTrack,
                            onExtractAudio = onExtractAudio,
                            onToggleVoiceoverRecording = onToggleVoiceoverRecording
                        )
                    }

                    EditorPanel.TEXT -> {
                        TextAndSubtitlesPanelContent(
                            draft = draft,
                            currentTimelineMs = currentTimelineMs,
                            initialSubTab = textSubTab,
                            importedFonts = importedFonts,
                            onOpenFontLibrary = onOpenFontLibrary,
                            onAddTextLayer = onAddTextLayer,
                            onDraftChange = onDraftChange,
                            onSeekTimeline = onSeekTimeline,
                            onImportSrt = onImportSrt,
                            onExportSrt = onExportSrt,
                            onRefreshPreview = onRefreshPreview
                        )
                    }

                    EditorPanel.ANIMATION -> {
                        KeyframesPanelContent(
                            draft = draft,
                            currentClipOffsetMs = currentClipOffsetMs,
                            onSeekToClipMs = onSeekToClipMs,
                            onDraftChange = onDraftChange,
                            onRefreshPreview = onRefreshPreview
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(tr("حركة دخول وخروج العنوان ومنحنى التباطؤ", "Title Entrance / Exit & Easing"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            OverlayAnimation.entries.forEach { anim ->
                                VmChip(
                                    label = anim.localizedLabel(isArabic),
                                    selected = draft.overlayAnimation == anim,
                                    onClick = { onDraftChange(draft.copy(overlayAnimation = anim)) }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            OverlayExitAnimation.entries.forEach { anim ->
                                VmChip(
                                    label = anim.localizedLabel(isArabic),
                                    selected = draft.overlayExitAnimation == anim,
                                    onClick = { onDraftChange(draft.copy(overlayExitAnimation = anim)) }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            AnimationEasing.entries.forEach { easing ->
                                VmChip(
                                    label = easing.localizedLabel(isArabic),
                                    selected = draft.overlayEasing == easing,
                                    onClick = { onDraftChange(draft.copy(overlayEasing = easing)) }
                                )
                            }
                        }
                    }

                    EditorPanel.CHROMA_KEY -> {
                        ChromaKeyPanelContent(
                            draft = draft,
                            eyedropperActive = eyedropperActive,
                            onDraftChange = onDraftChange,
                            onUpdateLayer = onUpdateLayer,
                            onToggleEyedropper = onToggleEyedropper,
                            onPickChromaBgImage = onPickChromaBgImage,
                            onPickChromaBgVideo = onPickChromaBgVideo,
                            onRefreshPreview = onRefreshPreview,
                            onSelectVideoTarget = onSelectVideoTarget,
                            onAddVideoLayer = onAddVideoLayer
                        )
                    }

                    EditorPanel.STICKERS -> {
                        StickersPanelContent(
                            draft = draft,
                            onAddStickerLayer = onAddStickerLayer,
                            onUpdateLayer = onUpdateLayer,
                            onImportAnimatedSticker = onImportAnimatedSticker,
                            onDuplicateLayer = onDuplicateLayer,
                            onDeleteLayer = onDeleteLayer
                        )
                    }

                    EditorPanel.DRAWING -> {
                        DrawingPanelContent(
                            draft = draft,
                            drawingModeActive = drawingModeActive,
                            activeBrushStyle = activeBrushStyle,
                            activeBrushColorHex = activeBrushColorHex,
                            activeBrushSize = activeBrushSize,
                            activeBrushOpacity = activeBrushOpacity,
                            activeEraser = activeEraser,
                            canUndoStroke = canUndoStroke,
                            canRedoStroke = canRedoStroke,
                            onAddDrawingLayer = onAddDrawingLayer,
                            onToggleDrawingMode = onToggleDrawingMode,
                            onChangeBrushStyle = onChangeBrushStyle,
                            onChangeBrushColor = onChangeBrushColor,
                            onChangeBrushSize = onChangeBrushSize,
                            onChangeBrushOpacity = onChangeBrushOpacity,
                            onChangeEraser = onChangeEraser,
                            onUndoStroke = onUndoStroke,
                            onRedoStroke = onRedoStroke,
                            onClearStrokes = onClearStrokes,
                            onUpdateLayer = onUpdateLayer
                        )
                    }

                    EditorPanel.TRANSITIONS -> {
                        TransitionsPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange
                        )
                    }

                    EditorPanel.BACKGROUND -> {
                        BackgroundPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange
                        )
                    }

                    EditorPanel.COLOR -> {
                        val color = draft.color
                        val presets = listOf(
                            Triple(tr("أصلي", "Original"), ColorAdjustments(), color == ColorAdjustments()),
                            Triple(tr("سينمائي", "Cinematic"), ColorAdjustments(contrast = 1.12, saturation = 0.88, exposure = -0.05, temperature = -0.08, highlights = -0.08, shadows = 0.12), false),
                            Triple(tr("دافئ", "Warm"), ColorAdjustments(contrast = 1.04, saturation = 1.08, exposure = 0.08, temperature = 0.42, tint = 0.08), false),
                            Triple(tr("بارد", "Cool"), ColorAdjustments(contrast = 1.04, saturation = 0.92, temperature = -0.38, tint = -0.05), false),
                            Triple(tr("أبيض وأسود", "B&W"), ColorAdjustments(contrast = 1.15, saturation = 0.0), false),
                            Triple(tr("حيوي", "Vivid"), ColorAdjustments(contrast = 1.08, saturation = 1.35, exposure = 0.1, highlights = 0.05), false)
                        )
                        Text(tr("فلاتر وقوالب لونية", "Filter Presets"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                        VmValueSlider(tr("السطوع (Brightness)", "Brightness"), color.brightness.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(brightness = it.toDouble()))) })
                        VmValueSlider(tr("التعريض (Exposure EV)", "Exposure (EV)"), color.exposure.toFloat(), -1.5f..1.5f, { onDraftChange(draft.copy(color = color.copy(exposure = it.toDouble()))) }, valueText = String.format(Locale.US, "%+.2f", color.exposure))
                        VmValueSlider(tr("التباين (Contrast)", "Contrast"), color.contrast.toFloat(), 0f..2f, { onDraftChange(draft.copy(color = color.copy(contrast = it.toDouble()))) })
                        VmValueSlider(tr("التشبع (Saturation)", "Saturation"), color.saturation.toFloat(), 0f..3f, { onDraftChange(draft.copy(color = color.copy(saturation = it.toDouble()))) })
                        VmValueSlider(tr("درجة الحرارة (Temperature)", "Temperature"), color.temperature.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(temperature = it.toDouble()))) })
                        VmValueSlider(tr("الصبغة (Tint)", "Tint"), color.tint.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(tint = it.toDouble()))) })
                        VmValueSlider(tr("الإضاءات العالية (Highlights)", "Highlights"), color.highlights.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(highlights = it.toDouble()))) })
                        VmValueSlider(tr("الظلال (Shadows)", "Shadows"), color.shadows.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(shadows = it.toDouble()))) })
                        VmValueSlider(tr("وضوح الحواف (Contrast Clarity)", "Clarity (Matrix)"), color.sharpness.toFloat(), 0f..1f, { onDraftChange(draft.copy(color = color.copy(sharpness = it.toDouble()))) }, valueText = "${(color.sharpness * 100).toInt()}%")
                        Text(
                            text = tr(
                                "ملاحظة: «وضوح الحواف» يستخدم تعزيز التباين الدقيق بالمصفوفة وليس مرشح التواء (Convolution Kernel).",
                                "Note: Clarity applies subtle contrast-matrix crispening rather than a multi-tap convolution sharpening kernel."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.EFFECTS -> {
                        Text(tr("الانتقالات بين المقاطع", "Transitions Library"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                            label = tr("مدة الانتقال الافتراضية", "Transition Duration"),
                            value = draft.transitionSeconds.toFloat(),
                            valueRange = 0.1f..2.0f,
                            valueText = String.format(Locale.US, "%.1fs", draft.transitionSeconds),
                            onValueChange = { onDraftChange(draft.copy(transitionSeconds = it.toDouble(), defaultTransitionDurationSec = it)) }
                        )
                        VmStatusBanner(
                            tone = VmStatusTone.Info,
                            text = tr(
                                "اضغط على زر الوصلة بين أي مقطعين في الخط الزمني لتخصيص انتقال منفصل.",
                                "Tap the transition connector between clips on the timeline to override per boundary."
                            )
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(tr("التأثيرات البصرية والحركية", "Visual & Motion Effects"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                label = tr("شدة التأثير", "Effect Intensity"),
                                value = draft.effectIntensity.toFloat(),
                                valueRange = 0f..1f,
                                onValueChange = { onDraftChange(draft.copy(effectIntensity = it.toDouble())) }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(tr("التمويه (Blur & Privacy)", "Blur"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                label = tr("قوة التمويه", "Blur Strength"),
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

                    EditorPanel.OVERLAYS -> {
                        com.videomix.android.ui.screens.editor.EditorLayersPanel(
                            draft = draft,
                            importedFonts = importedFonts,
                            drawingModeActive = drawingModeActive,
                            activeBrushStyle = activeBrushStyle,
                            activeBrushColorHex = activeBrushColorHex,
                            activeBrushSize = activeBrushSize,
                            activeBrushOpacity = activeBrushOpacity,
                            activeEraser = activeEraser,
                            canUndoStroke = canUndoStroke,
                            canRedoStroke = canRedoStroke,
                            onOpenAddLayer = onOpenAddLayer,
                            onSelectLayer = onSelectLayer,
                            onUpdateLayer = onUpdateLayer,
                            onDuplicateLayer = onDuplicateLayer,
                            onDeleteLayer = onDeleteLayer,
                            onMoveLayerZOrder = onMoveLayerZOrder,
                            onOpenFontLibraryForLayer = onOpenFontLibraryForLayer,
                            onToggleDrawingMode = onToggleDrawingMode,
                            onChangeBrushStyle = onChangeBrushStyle,
                            onChangeBrushColor = onChangeBrushColor,
                            onChangeBrushSize = onChangeBrushSize,
                            onChangeBrushOpacity = onChangeBrushOpacity,
                            onChangeEraser = onChangeEraser,
                            onUndoStroke = onUndoStroke,
                            onRedoStroke = onRedoStroke,
                            onClearStrokes = onClearStrokes,
                            onImportAnimatedSticker = onImportAnimatedSticker,
                            onOpenChromaForLayer = onOpenChromaForLayer
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OverlaysPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange,
                            onPickOverlayImage = onPickOverlayImage,
                            onRefreshPreview = onRefreshPreview
                        )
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
