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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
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
import com.videomix.android.ui.screens.editor.AdjustPanelContent
import com.videomix.android.ui.screens.editor.AudioMixerPanelContent
import com.videomix.android.ui.screens.editor.BackgroundPanelContent
import com.videomix.android.ui.screens.editor.ChromaKeyPanelContent
import com.videomix.android.ui.screens.editor.ClipGraphicsPanelContent
import com.videomix.android.ui.screens.editor.ClipInfoPanelContent
import com.videomix.android.ui.screens.editor.ColorFilterPanelContent
import com.videomix.android.ui.screens.editor.DrawingPanelContent
import com.videomix.android.ui.screens.editor.EditorEffectsBrowser
import com.videomix.android.ui.screens.editor.EditorMotionLibraryPanel
import com.videomix.android.ui.screens.editor.EqSubPanelContent
import com.videomix.android.ui.screens.editor.KeyframesPanelContent
import com.videomix.android.ui.screens.editor.NoiseReducerSubPanelContent
import com.videomix.android.ui.screens.editor.OverlaysPanelContent
import com.videomix.android.ui.screens.editor.PanZoomPanelContent
import com.videomix.android.ui.screens.editor.ReverbSubPanelContent
import com.videomix.android.ui.screens.editor.RotateMirrorPanelContent
import com.videomix.android.ui.screens.editor.SpeedControlSection
import com.videomix.android.ui.screens.editor.SpeedCurveGridSection
import com.videomix.android.ui.screens.editor.StickersPanelContent
import com.videomix.android.ui.screens.editor.TextAndSubtitlesPanelContent
import com.videomix.android.ui.screens.editor.TransitionsPanelContent
import com.videomix.android.ui.screens.editor.VignettePanelContent
import com.videomix.android.ui.screens.editor.VoiceChangerSubPanelContent
import com.videomix.android.ui.screens.editor.VolumeEnvelopePanelContent
import java.util.Locale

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
    onDuplicateClipAsLayer: () -> Unit = {},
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
    onAddEffectLayer: () -> Unit = {},
    onAddVideoLayer: () -> Unit = {},
    onSelectVideoTarget: () -> Unit = {},
    onOpenChromaForLayer: () -> Unit = {},
    activeDrawingShape: com.videomix.android.domain.DrawingShape = com.videomix.android.domain.DrawingShape.FREEHAND,
    onChangeDrawingShape: (com.videomix.android.domain.DrawingShape) -> Unit = {},
    playheadProgress: Float = 0f,
    onApplyColorToAll: () -> Unit = {},
    onApplyFilterToAll: () -> Unit = {},
    onAddEffectAsLayer: (EditorEffect) -> Unit = {},
    onAddStaticStickerWithKey: (String) -> Unit = { _ -> onAddStickerLayer() },
    onAddLottieStickerWithUri: (String) -> Unit = { _ -> onAddStickerLayer() }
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

                val updateSelectedClip: (com.videomix.android.domain.EditorClip) -> Unit = { nextClip ->
                    if (draft.clips.isNotEmpty()) {
                        val updated = draft.clips.toMutableList()
                        val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                        updated[idx] = nextClip
                        onDraftChange(draft.copy(clips = updated))
                    }
                }
                val updateSelectedAudio: (com.videomix.android.domain.ClipAudioSettings) -> Unit = { nextAudio ->
                    draft.selectedClip?.let { clip ->
                        updateSelectedClip(clip.copy(audioSettings = nextAudio))
                    }
                }

                when (panel) {
                    EditorPanel.CLIPS -> {
                        Text(
                            text = tr(
                                "أضف فيديوهات أو صورًا، قصّ، قسّم عند المؤشر، انسخ، بدّل، جمّد إطارًا، أو اعكس المقطع.",
                                "Add videos or images, split, cut, duplicate, replace, freeze, or reverse the clip."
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
                            VmButton(tr("تكرار الفيديو", "Duplicate"), onDuplicateClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Copy, enabled = draft.selectedClip != null && draft.clips.size < 12, compact = true)
                            VmButton(tr("تكرار كطبقة", "Dup as Layer"), onDuplicateClipAsLayer, variant = VmButtonVariant.Tonal, icon = VmIcons.Layers, enabled = draft.selectedClip != null, compact = true)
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
                        if (clip != null && clip.isStillImage) {
                            VmValueSlider(
                                label = tr("مدة الصورة", "Image Duration"),
                                value = (clip.safeDurationMs / 1000f).coerceIn(0.5f, 15f),
                                valueRange = 0.5f..15f,
                                valueText = String.format(Locale.US, "%.1fs", clip.safeDurationMs / 1000f),
                                onValueChange = { sec -> updateSelectedClip(clip.copy(durationMs = (sec * 1000f).toLong())) }
                            )
                        }
                    }

                    EditorPanel.SPEED -> {
                        val clip = draft.selectedClip
                        if (clip != null && !clip.isStillImage) {
                            SpeedControlSection(clip = clip, onUpdateClip = updateSelectedClip)
                        } else if (clip != null) {
                            VmValueSlider(
                                label = tr("مدة الصورة", "Image Duration"),
                                value = (clip.safeDurationMs / 1000f).coerceIn(0.5f, 15f),
                                valueRange = 0.5f..15f,
                                valueText = String.format(Locale.US, "%.1fs", clip.safeDurationMs / 1000f),
                                onValueChange = { sec -> updateSelectedClip(clip.copy(durationMs = (sec * 1000f).toLong())) }
                            )
                        }
                    }

                    EditorPanel.SPEED_CURVE -> {
                        val clip = draft.selectedClip
                        if (clip != null && !clip.isStillImage) {
                            SpeedCurveGridSection(clip = clip, onUpdateClip = updateSelectedClip)
                        } else {
                            VmStatusBanner(
                                text = tr("اختر مقطع فيديو لضبط منحنى السرعة.", "Select a video clip to adjust speed curve."),
                                tone = VmStatusTone.Info
                            )
                        }
                    }

                    EditorPanel.PAN_ZOOM -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            PanZoomPanelContent(clip = clip, onUpdateClip = updateSelectedClip)
                        }
                    }

                    EditorPanel.ROTATE_MIRROR -> {
                        RotateMirrorPanelContent(draft = draft, onDraftChange = onDraftChange)
                    }

                    EditorPanel.AUDIO -> {
                        AudioMixerPanelContent(
                            clip = draft.selectedClip,
                            isRecordingVoiceover = isRecordingVoiceover,
                            voiceoverElapsedMs = voiceoverElapsedMs,
                            onUpdateAudio = updateSelectedAudio,
                            onPickMusic = onPickMusic,
                            onExtractAudio = onExtractAudio,
                            onToggleVoiceoverRecording = onToggleVoiceoverRecording
                        )
                        if (draft.audioTracks.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = tr("المسارات الصوتية المضافة", "Added Audio Tracks"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            draft.audioTracks.forEach { track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    Text(
                                        text = track.name.ifBlank { tr("مسار صوتي", "Audio track") },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    TextButton(onClick = { onReplaceAudioTrack(track.id) }) {
                                        Text(tr("استبدال", "Replace"))
                                    }
                                    TextButton(
                                        onClick = {
                                            onDraftChange(draft.copy(audioTracks = draft.audioTracks.filterNot { it.id == track.id }))
                                        }
                                    ) {
                                        Text(tr("حذف", "Remove"))
                                    }
                                }
                            }
                        }
                    }

                    EditorPanel.VOLUME_ENVELOPE -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            VolumeEnvelopePanelContent(
                                clip = clip,
                                playheadProgress = playheadProgress,
                                onUpdateAudio = updateSelectedAudio
                            )
                        }
                    }

                    EditorPanel.EQ -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            EqSubPanelContent(audio = clip.audioSettings, onUpdateAudio = updateSelectedAudio)
                        }
                    }

                    EditorPanel.REVERB -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            ReverbSubPanelContent(audio = clip.audioSettings, onUpdateAudio = updateSelectedAudio)
                        }
                    }

                    EditorPanel.NOISE_REDUCER -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            NoiseReducerSubPanelContent(audio = clip.audioSettings, onUpdateAudio = updateSelectedAudio)
                        }
                    }

                    EditorPanel.VOICE_CHANGER -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            VoiceChangerSubPanelContent(audio = clip.audioSettings, onUpdateAudio = updateSelectedAudio)
                        }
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
                        var animSubTab by remember { mutableIntStateOf(0) }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            VmChip(
                                label = tr("مكتبة الحركات", "Motion Library"),
                                selected = animSubTab == 0,
                                onClick = { animSubTab = 0 }
                            )
                            VmChip(
                                label = tr("دخول وخروج", "In / Out"),
                                selected = animSubTab == 1,
                                onClick = { animSubTab = 1 }
                            )
                            VmChip(
                                label = tr("إطارات مفتاحية", "Keyframes"),
                                selected = animSubTab == 2,
                                onClick = { animSubTab = 2 }
                            )
                        }
                        when (animSubTab) {
                            0 -> {
                                val clip = draft.selectedClip
                                if (clip != null) {
                                    EditorMotionLibraryPanel(
                                        clip = clip,
                                        onUpdateClip = updateSelectedClip
                                    )
                                } else {
                                    VmStatusBanner(
                                        text = tr("اختر مقطعًا لتطبيق الحركات.", "Select a clip to apply motions."),
                                        tone = VmStatusTone.Info
                                    )
                                }
                            }
                            1 -> {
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
                            else -> {
                                KeyframesPanelContent(
                                    draft = draft,
                                    currentClipOffsetMs = currentClipOffsetMs,
                                    onSeekToClipMs = onSeekToClipMs,
                                    onDraftChange = onDraftChange,
                                    onRefreshPreview = onRefreshPreview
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
                            onDeleteLayer = onDeleteLayer,
                            onAddStaticStickerWithKey = onAddStaticStickerWithKey,
                            onAddLottieStickerWithUri = onAddLottieStickerWithUri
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
                            onUpdateLayer = onUpdateLayer,
                            activeDrawingShape = activeDrawingShape,
                            onChangeDrawingShape = onChangeDrawingShape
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
                        ColorFilterPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange,
                            onApplyToAll = onApplyFilterToAll
                        )
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.ADJUST -> {
                        AdjustPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange,
                            onApplyToAll = onApplyColorToAll
                        )
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.VIGNETTE -> {
                        VignettePanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange
                        )
                    }

                    EditorPanel.CLIP_GRAPHICS -> {
                        ClipGraphicsPanelContent(
                            draft = draft,
                            onDraftChange = onDraftChange
                        )
                    }

                    EditorPanel.CLIP_INFO -> {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            ClipInfoPanelContent(clip = clip)
                        }
                    }

                    EditorPanel.EFFECTS -> {
                        EditorEffectsBrowser(
                            draft = draft,
                            onDraftChange = onDraftChange,
                            onAddEffectAsLayer = onAddEffectAsLayer
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        VmButton(
                            label = tr("إضافة طبقة ضبابية / تمويه على الشريط", "Add Blur / Effect Layer to Timeline"),
                            icon = VmIcons.Blur,
                            variant = VmButtonVariant.Tonal,
                            compact = true,
                            onClick = onAddEffectLayer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_blur_effect_layer_button")
                        )

                        Text(tr("منطقة التمويه (Blur)", "Blur Region"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
