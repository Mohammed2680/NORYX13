package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.DrawingShape
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.LayerInAnimation
import com.videomix.android.domain.LayerOutAnimation
import com.videomix.android.domain.LayerOverallAnimation
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.screens.trimLayerLeftOfPlayhead
import com.videomix.android.ui.screens.trimLayerRightOfPlayhead
import java.util.Locale

private enum class LayerPanelPage {
    MAIN,
    PROPERTIES,
    TRIM_SPLIT,
    SLIP,
    IN_ANIM,
    EXPRESSION,
    OUT_ANIM,
    MIXER,
    SPEED,
    SPLIT_SCREEN,
    CROP_MASK,
    TRACKING,
    TRANSFORM,
    FILTER_STYLE,
    ALPHA,
    BLEND,
    EFFECTS,
    CHROMA,
    OUTLINE_SHADOW_GLOW,
    EQ,
    REVERB,
    DENOISE,
    VOICE_CHANGER,
    INFO
}

/**
 * Unified dark obsidian scrollable inspector for LAYER(layerId) mode matching the reference black UI.
 * Routes LayerType.EFFECT directly to the harmonized dark EditorEffectLayerPanel.
 * Zero favorite stars, zero cluttered chip tabs, independent vertical scrolling.
 */
@Composable
fun EditorLayerContextPanel(
    draft: EditorDraft,
    layer: EditorLayer,
    currentTimelineMs: Long,
    importedFonts: List<ImportedFontRecord>,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    canUndoStroke: Boolean,
    canRedoStroke: Boolean,
    eyedropperActive: Boolean,
    onDone: () -> Unit,
    onDraftChange: (EditorDraft) -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    onReplaceLayer: (EditorLayer) -> Unit,
    onSplitLayer: (EditorLayer) -> Unit,
    onSlipWindow: (EditorLayer, deltaMs: Long) -> Unit,
    onSlipSource: (EditorLayer, deltaSourceMs: Long) -> Unit,
    onDuplicateLayer: (EditorLayer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onMoveLayerZOrder: (String, delta: Int) -> Unit,
    onOpenFontLibraryForLayer: (EditorLayer) -> Unit,
    onToggleDrawingMode: (Boolean) -> Unit,
    onChangeBrushStyle: (BrushStyle) -> Unit,
    onChangeBrushColor: (Long) -> Unit,
    onChangeBrushSize: (Float) -> Unit,
    onChangeBrushOpacity: (Float) -> Unit,
    onChangeEraser: (Boolean) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onImportAnimatedSticker: () -> Unit,
    onToggleEyedropper: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    onPickChromaBgVideo: () -> Unit,
    onRefreshPreview: () -> Unit,
    onSeekTimeline: (Long) -> Unit = {},
    onExtractAudioFromLayer: ((EditorLayer) -> Unit)? = null,
    activeDrawingShape: DrawingShape = DrawingShape.FREEHAND,
    onChangeDrawingShape: (DrawingShape) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current

    if (layer.type == LayerType.EFFECT) {
        EditorEffectLayerPanel(
            draft = draft,
            layer = layer,
            currentTimelineMs = currentTimelineMs,
            onDone = onDone,
            onUpdateLayer = onUpdateLayer,
            onSplitLayer = onSplitLayer,
            onSlipWindow = onSlipWindow,
            onDuplicateLayer = onDuplicateLayer,
            onDeleteLayer = onDeleteLayer,
            onSeekTimeline = onSeekTimeline,
            modifier = modifier
        )
        return
    }

    var page by remember(layer.id) { mutableStateOf(LayerPanelPage.MAIN) }
    val totalDurMs = draft.outputDurationMs.coerceAtLeast(1000L)
    val canSplit = currentTimelineMs > layer.startMs + 200L && currentTimelineMs < layer.endMs - 200L
    val canReplace = layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER
    val hasCrop = layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER
    val isVideo = layer.type == LayerType.VIDEO

    val headerTitle = when (page) {
        LayerPanelPage.MAIN -> layer.name.ifBlank { layer.type.localizedLabel(isArabic) }
        LayerPanelPage.PROPERTIES -> tr("الخصائص والتوقيت", "Properties & Timing")
        LayerPanelPage.TRIM_SPLIT -> tr("قص / تقسيم", "Trim / Split")
        LayerPanelPage.SLIP -> tr("انزلاق", "Slip")
        LayerPanelPage.IN_ANIM -> tr("رسوم متحركة داخلية", "In Animation")
        LayerPanelPage.EXPRESSION -> tr("التعبير", "Expression")
        LayerPanelPage.OUT_ANIM -> tr("رسوم متحركة خارجية", "Out Animation")
        LayerPanelPage.MIXER -> tr("المازج والحجم", "Mixer & Volume")
        LayerPanelPage.SPEED -> tr("السرعة", "Speed")
        LayerPanelPage.SPLIT_SCREEN -> tr("تقسيم الشاشة", "Split Screen")
        LayerPanelPage.CROP_MASK -> tr("اقتصاص وقناع", "Crop & Mask")
        LayerPanelPage.TRACKING -> tr("التتبع والإطارات", "Tracking & Keyframes")
        LayerPanelPage.TRANSFORM -> tr("تحول", "Transform")
        LayerPanelPage.FILTER_STYLE -> tr("النمط والفلاتر", "Styles & Filters")
        LayerPanelPage.ALPHA -> tr("ألفا (تعتيم)", "Alpha (Opacity)")
        LayerPanelPage.BLEND -> tr("دمج", "Blend Mode")
        LayerPanelPage.EFFECTS -> tr("تأثير", "Effects")
        LayerPanelPage.CHROMA -> tr("مفتاح الصفاء", "Chroma Key")
        LayerPanelPage.OUTLINE_SHADOW_GLOW -> tr("الحدود والظل والتوهج", "Outline, Shadow & Glow")
        LayerPanelPage.EQ -> "EQ"
        LayerPanelPage.REVERB -> tr("تردد (Reverb)", "Reverb")
        LayerPanelPage.DENOISE -> tr("مزيل الضوضاء", "Noise Reducer")
        LayerPanelPage.VOICE_CHANGER -> tr("مغير الصوت", "Voice Changer")
        LayerPanelPage.INFO -> tr("معلومات الطبقة", "Layer Info")
    }

    DarkInspectorShell(
        title = headerTitle,
        onBack = { if (page == LayerPanelPage.MAIN) onDone() else page = LayerPanelPage.MAIN },
        onDelete = if (page == LayerPanelPage.MAIN) ({ onDeleteLayer(layer.id) }) else null,
        backTag = "layer_context_done_button",
        deleteTag = "layer_action_delete",
        modifier = modifier.testTag("layer_context_panel")
    ) {
        when (page) {
            LayerPanelPage.MAIN -> {
                // Top 3-button quick bar matching reference screenshots: Replace / Trim-Split / Slip
                DarkQuickTopBar(
                    actions = listOf(
                        DarkQuickActionSpec(
                            id = "replace",
                            label = tr("استبدال", "Replace"),
                            icon = VmIcons.Swap,
                            enabled = canReplace && !layer.locked,
                            onClick = { onReplaceLayer(layer) }
                        ),
                        DarkQuickActionSpec(
                            id = "trim_split",
                            label = tr("قص / تقسيم", "Trim / Split"),
                            icon = VmIcons.Cut,
                            enabled = !layer.locked,
                            badgeDot = canSplit,
                            onClick = { page = LayerPanelPage.TRIM_SPLIT }
                        ),
                        DarkQuickActionSpec(
                            id = "slip",
                            label = tr("انزلاق", "Slip"),
                            icon = VmIcons.Drag,
                            enabled = !layer.locked,
                            onClick = { page = LayerPanelPage.SLIP }
                        )
                    )
                )

                // Independently scrollable vertical action list
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // --- Section 1: Properties & Quick Layer State ---
                    DarkSectionHeader(tr("التحكم والخصائص", "Controls & Properties"))
                    DarkInspectorRow(
                        label = tr("الخصائص والتوقيت", "Properties & Timing"),
                        icon = VmIcons.Customize,
                        trailingText = formatDuration((layer.endMs - layer.startMs).coerceAtLeast(0L)),
                        tag = "layer_row_properties",
                        onClick = { page = LayerPanelPage.PROPERTIES }
                    )
                    DarkInspectorRow(
                        label = tr("تكرار الطبقة", "Duplicate"),
                        icon = VmIcons.Copy,
                        tag = "layer_action_duplicate",
                        onClick = { onDuplicateLayer(layer) }
                    )
                    DarkInspectorRow(
                        label = tr("إخفاء / إظهار", "Show / Hide"),
                        icon = if (layer.visible) VmIcons.Visible else VmIcons.Hidden,
                        checked = layer.visible,
                        onCheckedChange = { onUpdateLayer(layer.copy(visible = it)) },
                        tag = "layer_action_visibility",
                        onClick = { onUpdateLayer(layer.copy(visible = !layer.visible)) }
                    )
                    DarkInspectorRow(
                        label = tr("قفل", "Lock"),
                        icon = if (layer.locked) VmIcons.Lock else VmIcons.Unlock,
                        checked = layer.locked,
                        onCheckedChange = { onUpdateLayer(layer.copy(locked = it)) },
                        tag = "layer_action_lock",
                        onClick = { onUpdateLayer(layer.copy(locked = !layer.locked)) }
                    )
                    DarkInspectorRow(
                        label = tr("نقل للأمام", "Bring Forward"),
                        icon = VmIcons.MoveUp,
                        onClick = { onMoveLayerZOrder(layer.id, +1) }
                    )
                    DarkInspectorRow(
                        label = tr("إرسال للخلف", "Send Backward"),
                        icon = VmIcons.MoveDown,
                        onClick = { onMoveLayerZOrder(layer.id, -1) }
                    )

                    // --- Section 2: Animation, Transform & Crop ---
                    DarkSectionHeader(tr("الحركة والتحويل والاقتصاص", "Animation, Transform & Crop"))
                    DarkInspectorRow(
                        label = tr("رسوم متحركة داخلية", "In Animation"),
                        icon = VmIcons.ZoomIn,
                        active = layer.inAnimation != LayerInAnimation.NONE,
                        trailingText = if (layer.inAnimation != LayerInAnimation.NONE) layer.inAnimation.localizedLabel(isArabic) else null,
                        tag = "layer_row_in_anim",
                        onClick = { page = LayerPanelPage.IN_ANIM }
                    )
                    DarkInspectorRow(
                        label = tr("التعبير", "Expression"),
                        icon = VmIcons.Sparkle,
                        active = layer.overallAnimation != LayerOverallAnimation.NONE,
                        trailingText = if (layer.overallAnimation != LayerOverallAnimation.NONE) layer.overallAnimation.localizedLabel(isArabic) else null,
                        tag = "layer_row_expression",
                        onClick = { page = LayerPanelPage.EXPRESSION }
                    )
                    DarkInspectorRow(
                        label = tr("رسوم متحركة خارجية", "Out Animation"),
                        icon = VmIcons.Speed,
                        active = layer.outAnimation != LayerOutAnimation.NONE,
                        trailingText = if (layer.outAnimation != LayerOutAnimation.NONE) layer.outAnimation.localizedLabel(isArabic) else null,
                        tag = "layer_row_out_anim",
                        onClick = { page = LayerPanelPage.OUT_ANIM }
                    )
                    if (isVideo) {
                        DarkInspectorRow(
                            label = tr("سرعة", "Speed"),
                            icon = VmIcons.Speed,
                            trailingText = String.format(Locale.US, "%.2f×", layer.clipSpeed),
                            tag = "layer_row_speed",
                            onClick = { page = LayerPanelPage.SPEED }
                        )
                    }
                    DarkInspectorRow(
                        label = tr("عكس (قلب أفقي)", "Flip Horizontal"),
                        icon = VmIcons.Flip,
                        checked = layer.flipHorizontal,
                        onCheckedChange = { onUpdateLayer(layer.copy(flipHorizontal = it)) },
                        tag = "layer_action_flip_h",
                        onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) }
                    )
                    DarkInspectorRow(
                        label = tr("تقسيم الشاشة", "Split Screen"),
                        icon = VmIcons.AspectRatio,
                        tag = "layer_row_split_screen",
                        onClick = { page = LayerPanelPage.SPLIT_SCREEN }
                    )
                    if (hasCrop) {
                        DarkInspectorRow(
                            label = tr("اقتصاص وقناع", "Crop & Mask"),
                            icon = VmIcons.Crop,
                            active = layer.crop.isActive,
                            tag = "layer_tab_crop",
                            onClick = { page = LayerPanelPage.CROP_MASK }
                        )
                    }
                    DarkInspectorRow(
                        label = tr("التتبع والإطارات", "Tracking & Keyframes"),
                        icon = VmIcons.FitScreen,
                        active = layer.keyframes.isNotEmpty(),
                        trailingText = if (layer.keyframes.isNotEmpty()) "${layer.keyframes.size}" else null,
                        tag = "layer_tab_keyframes",
                        onClick = { page = LayerPanelPage.TRACKING }
                    )
                    DarkInspectorRow(
                        label = tr("تحول", "Transform"),
                        icon = VmIcons.Drag,
                        tag = "layer_row_transform",
                        onClick = { page = LayerPanelPage.TRANSFORM }
                    )

                    // --- Section 3: Color, Effects & Styles ---
                    DarkSectionHeader(tr("اللون والتأثيرات والمظهر", "Color, Effects & Style"))
                    DarkInspectorRow(
                        label = tr("ألفا (تعتيم)", "Alpha (Opacity)"),
                        icon = VmIcons.Blur,
                        trailingText = "${(layer.opacity * 100).toInt()}%",
                        tag = "layer_row_alpha",
                        onClick = { page = LayerPanelPage.ALPHA }
                    )
                    DarkInspectorRow(
                        label = tr("دمج", "Blend Mode"),
                        icon = VmIcons.Layers,
                        active = layer.blendMode != LayerBlendMode.NORMAL,
                        trailingText = if (layer.blendMode != LayerBlendMode.NORMAL) layer.blendMode.localizedLabel(isArabic) else null,
                        tag = "layer_row_blend",
                        onClick = { page = LayerPanelPage.BLEND }
                    )
                    DarkInspectorRow(
                        label = tr("تأثير", "Effect"),
                        icon = VmIcons.MagicFx,
                        active = layer.style.visualEffect != null,
                        trailingText = layer.style.visualEffect?.localizedLabel(isArabic),
                        tag = "layer_row_effects",
                        onClick = { page = LayerPanelPage.EFFECTS }
                    )
                    DarkInspectorRow(
                        label = tr("أنماط فنية (محلي)", "Art Styles (Local)"),
                        icon = VmIcons.Palette,
                        tag = "layer_row_ai_style",
                        onClick = { page = LayerPanelPage.FILTER_STYLE }
                    )
                    if (isVideo) {
                        DarkInspectorRow(
                            label = tr("مفتاح الصفاء", "Chroma Key"),
                            icon = VmIcons.Eyedropper,
                            active = layer.chromaKey.enabled,
                            tag = "layer_row_chroma",
                            onClick = { page = LayerPanelPage.CHROMA }
                        )
                        DarkInspectorRow(
                            label = tr("المزيل السحري (كروما ذكية)", "Magic Remover (Chroma)"),
                            icon = VmIcons.Sparkle,
                            checked = layer.chromaKey.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateLayer(layer.copy(chromaKey = layer.chromaKey.copy(enabled = enabled)))
                            },
                            tag = "layer_switch_magic_remover",
                            onClick = {
                                onUpdateLayer(layer.copy(chromaKey = layer.chromaKey.copy(enabled = !layer.chromaKey.enabled)))
                            }
                        )
                    }
                    DarkInspectorRow(
                        label = tr("الحدود والظل والتوهج", "Outline, Shadow & Glow"),
                        icon = VmIcons.Sun,
                        active = layer.style.borderEnabled || layer.style.shadowEnabled || layer.style.glowEnabled,
                        tag = "layer_row_outline_shadow_glow",
                        onClick = { page = LayerPanelPage.OUTLINE_SHADOW_GLOW }
                    )
                    DarkInspectorRow(
                        label = tr("وضوح معزز (حدود حادة)", "Crisp Outline Boost"),
                        icon = VmIcons.Sparkle,
                        checked = layer.style.visualEffect == EditorEffect.OUTLINE,
                        onCheckedChange = { on ->
                            onUpdateLayer(
                                layer.copy(
                                    style = layer.style.copy(
                                        visualEffect = if (on) EditorEffect.OUTLINE else null,
                                        effectIntensity = if (on) 0.55f else layer.style.effectIntensity
                                    )
                                )
                            )
                        },
                        onClick = {
                            val next = layer.style.visualEffect != EditorEffect.OUTLINE
                            onUpdateLayer(
                                layer.copy(
                                    style = layer.style.copy(
                                        visualEffect = if (next) EditorEffect.OUTLINE else null,
                                        effectIntensity = if (next) 0.55f else layer.style.effectIntensity
                                    )
                                )
                            )
                        }
                    )

                    // --- Section 4: Audio Controls ---
                    if (isVideo || draft.selectedClip != null) {
                        DarkSectionHeader(tr("الصوت", "Audio"))
                        if (isVideo) {
                            DarkInspectorRow(
                                label = tr("كتم صوت الطبقة", "Mute Layer Audio"),
                                icon = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                checked = layer.muteVideoAudio,
                                onCheckedChange = { onUpdateLayer(layer.copy(muteVideoAudio = it)) },
                                onClick = { onUpdateLayer(layer.copy(muteVideoAudio = !layer.muteVideoAudio)) }
                            )
                            if (onExtractAudioFromLayer != null) {
                                DarkInspectorRow(
                                    label = tr("استخراج الصوت كطبقة", "Extract Audio as Layer"),
                                    icon = VmIcons.AudioWave,
                                    tag = "layer_extract_audio",
                                    onClick = { onExtractAudioFromLayer(layer) }
                                )
                            }
                        }
                        DarkInspectorRow(
                            label = tr("المازج والحجم", "Mixer & Volume"),
                            icon = VmIcons.VolumeOn,
                            onClick = { page = LayerPanelPage.MIXER }
                        )
                        DarkInspectorRow(
                            label = "EQ",
                            icon = VmIcons.AudioWave,
                            onClick = { page = LayerPanelPage.EQ }
                        )
                        DarkInspectorRow(
                            label = tr("تردد (Reverb)", "Reverb"),
                            icon = VmIcons.Sparkle,
                            onClick = { page = LayerPanelPage.REVERB }
                        )
                        DarkInspectorRow(
                            label = tr("مزيل الضوضاء", "Noise Reducer"),
                            icon = VmIcons.VolumeOff,
                            active = draft.selectedClip?.audioSettings?.noiseReductionMode != NoiseReductionMode.OFF,
                            onClick = { page = LayerPanelPage.DENOISE }
                        )
                        DarkInspectorRow(
                            label = tr("مغير الصوت", "Voice Changer"),
                            icon = VmIcons.VoiceFx,
                            onClick = { page = LayerPanelPage.VOICE_CHANGER }
                        )
                    }

                    // --- Section 5: Footer Tools ---
                    DarkSectionHeader(tr("أدوات إضافية", "More"))
                    DarkInspectorRow(
                        label = tr("تثبيت", "Pin"),
                        icon = if (layer.isPinned) VmIcons.Lock else VmIcons.Unlock,
                        checked = layer.isPinned,
                        onCheckedChange = { onUpdateLayer(layer.copy(isPinned = it, locked = it)) },
                        tag = "layer_pin_switch",
                        onClick = {
                            val next = !layer.isPinned
                            onUpdateLayer(layer.copy(isPinned = next, locked = next))
                        }
                    )
                    DarkInspectorRow(
                        label = tr("معلومات", "Info"),
                        icon = VmIcons.Info,
                        tag = "layer_row_info",
                        onClick = { page = LayerPanelPage.INFO }
                    )
                    DarkInspectorRow(
                        label = tr("حذف الطبقة", "Delete Layer"),
                        icon = VmIcons.Delete,
                        danger = true,
                        onClick = { onDeleteLayer(layer.id) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            LayerPanelPage.TRIM_SPLIT -> {
                val trimmedLeft = trimLayerLeftOfPlayhead(layer, currentTimelineMs, totalDurMs)
                val trimmedRight = trimLayerRightOfPlayhead(layer, currentTimelineMs, totalDurMs)
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkTrimSplitView(
                        canTrimLeft = trimmedLeft != null && !layer.locked,
                        canTrimRight = trimmedRight != null && !layer.locked,
                        canSplit = canSplit && !layer.locked,
                        startMs = layer.startMs,
                        endMs = layer.endMs,
                        onTrimLeft = { if (trimmedLeft != null) onUpdateLayer(trimmedLeft) },
                        onTrimRight = { if (trimmedRight != null) onUpdateLayer(trimmedRight) },
                        onSplit = { onSplitLayer(layer) },
                        onDuplicate = { onDuplicateLayer(layer) }
                    )
                }
            }

            LayerPanelPage.SLIP -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkSlipPad(
                        startMs = layer.startMs,
                        endMs = layer.endMs,
                        locked = layer.locked,
                        showSourceToggle = isVideo,
                        onSlipWindow = { delta -> onSlipWindow(layer, delta) },
                        onSlipSource = { delta -> onSlipSource(layer, delta) }
                    )
                }
            }

            LayerPanelPage.IN_ANIM -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    LayerInAnimation.entries.forEach { anim ->
                        DarkRadioOptionRow(
                            label = anim.localizedLabel(isArabic),
                            selected = layer.inAnimation == anim,
                            onClick = { onUpdateLayer(layer.copy(inAnimation = anim)) }
                        )
                    }
                }
                if (layer.inAnimation != LayerInAnimation.NONE) {
                    DarkDurationRuler(
                        durationSec = layer.inDurationSec,
                        onDurationChange = { onUpdateLayer(layer.copy(inDurationSec = it)) }
                    )
                }
            }

            LayerPanelPage.EXPRESSION -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    LayerOverallAnimation.entries.forEach { anim ->
                        DarkRadioOptionRow(
                            label = anim.localizedLabel(isArabic),
                            selected = layer.overallAnimation == anim,
                            onClick = { onUpdateLayer(layer.copy(overallAnimation = anim)) }
                        )
                    }
                }
                if (layer.overallAnimation != LayerOverallAnimation.NONE) {
                    DarkSliderRow(
                        label = tr("سرعة التعبير", "Expression Speed"),
                        value = layer.overallSpeed,
                        valueRange = 0.25f..3.0f,
                        valueText = String.format(Locale.US, "%.1f×", layer.overallSpeed),
                        onValueChange = { onUpdateLayer(layer.copy(overallSpeed = it)) }
                    )
                }
            }

            LayerPanelPage.OUT_ANIM -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    LayerOutAnimation.entries.forEach { anim ->
                        DarkRadioOptionRow(
                            label = anim.localizedLabel(isArabic),
                            selected = layer.outAnimation == anim,
                            onClick = { onUpdateLayer(layer.copy(outAnimation = anim)) }
                        )
                    }
                }
                if (layer.outAnimation != LayerOutAnimation.NONE) {
                    DarkDurationRuler(
                        durationSec = layer.outDurationSec,
                        onDurationChange = { onUpdateLayer(layer.copy(outDurationSec = it)) }
                    )
                }
            }

            LayerPanelPage.PROPERTIES -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerPropertiesSubView(
                        draft = draft,
                        layer = layer,
                        importedFonts = importedFonts,
                        drawingModeActive = drawingModeActive,
                        activeBrushStyle = activeBrushStyle,
                        activeBrushColorHex = activeBrushColorHex,
                        activeBrushSize = activeBrushSize,
                        activeBrushOpacity = activeBrushOpacity,
                        activeEraser = activeEraser,
                        canUndoStroke = canUndoStroke,
                        canRedoStroke = canRedoStroke,
                        activeDrawingShape = activeDrawingShape,
                        onUpdateLayer = onUpdateLayer,
                        onOpenFontLibraryForLayer = onOpenFontLibraryForLayer,
                        onImportAnimatedSticker = onImportAnimatedSticker,
                        onToggleDrawingMode = onToggleDrawingMode,
                        onChangeBrushStyle = onChangeBrushStyle,
                        onChangeBrushColor = onChangeBrushColor,
                        onChangeBrushSize = onChangeBrushSize,
                        onChangeBrushOpacity = onChangeBrushOpacity,
                        onChangeEraser = onChangeEraser,
                        onChangeDrawingShape = onChangeDrawingShape,
                        onUndoStroke = onUndoStroke,
                        onRedoStroke = onRedoStroke,
                        onClearStrokes = onClearStrokes
                    )
                }
            }

            LayerPanelPage.SPEED -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    DarkSliderRow(
                        label = tr("سرعة طبقة الفيديو", "Video Layer Speed"),
                        value = layer.clipSpeed.coerceIn(0.25f, 4.0f),
                        valueRange = 0.25f..4.0f,
                        valueText = String.format(Locale.US, "%.2f×", layer.clipSpeed),
                        onValueChange = { onUpdateLayer(layer.copy(clipSpeed = it)) }
                    )
                    listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { sp ->
                        DarkRadioOptionRow(
                            label = String.format(Locale.US, "%.1f×", sp),
                            selected = kotlin.math.abs(layer.clipSpeed - sp) < 0.05f,
                            onClick = { onUpdateLayer(layer.copy(clipSpeed = sp)) }
                        )
                    }
                }
            }

            LayerPanelPage.SPLIT_SCREEN -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkSplitScreenView(layer = layer, onUpdateLayer = onUpdateLayer)
                }
            }

            LayerPanelPage.CROP_MASK -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp)) {
                    LayerCropControls(layer = layer, onUpdateLayer = onUpdateLayer)
                }
            }

            LayerPanelPage.TRACKING -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp)) {
                    LayerKeyframesControls(
                        layer = layer,
                        currentTimelineMs = currentTimelineMs,
                        onUpdateLayer = onUpdateLayer,
                        onSeekToTimelineMs = onSeekTimeline
                    )
                }
            }

            LayerPanelPage.TRANSFORM -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkTransformSubView(layer = layer, onUpdateLayer = onUpdateLayer)
                }
            }

            LayerPanelPage.FILTER_STYLE -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkAiStyleView(layer = layer, onUpdateLayer = onUpdateLayer)
                }
            }

            LayerPanelPage.ALPHA -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    DarkSliderRow(
                        label = tr("ألفا / الشفافية", "Alpha / Opacity"),
                        value = layer.opacity.coerceIn(0.05f, 1f),
                        valueRange = 0.05f..1f,
                        valueText = "${(layer.opacity * 100).toInt()}%",
                        onValueChange = { onUpdateLayer(layer.copy(opacity = it)) }
                    )
                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { p ->
                        DarkRadioOptionRow(
                            label = "${(p * 100).toInt()}%",
                            selected = kotlin.math.abs(layer.opacity - p) < 0.04f,
                            onClick = { onUpdateLayer(layer.copy(opacity = p)) }
                        )
                    }
                }
            }

            LayerPanelPage.BLEND -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    LayerBlendMode.entries.forEach { mode ->
                        DarkRadioOptionRow(
                            label = mode.localizedLabel(isArabic),
                            selected = layer.blendMode == mode,
                            tag = "blend_mode_${mode.name.lowercase(Locale.US)}",
                            onClick = { onUpdateLayer(layer.copy(blendMode = mode)) }
                        )
                    }
                    Text(
                        text = tr(
                            "يُطبَّق الدمج الكامل على GPU أثناء التصدير والمعاينة المُعالَجة.",
                            "Full GPU blending applies during rendered preview and final export."
                        ),
                        color = DarkInspectorPalette.TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            LayerPanelPage.EFFECTS, LayerPanelPage.OUTLINE_SHADOW_GLOW -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp)) {
                    LayerEffectsControls(layer = layer, onUpdate = onUpdateLayer)
                }
            }

            LayerPanelPage.CHROMA -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp)) {
                    if (isVideo) {
                        ChromaKeyPanelContent(
                            draft = draft,
                            eyedropperActive = eyedropperActive,
                            onDraftChange = onDraftChange,
                            onUpdateLayer = onUpdateLayer,
                            onToggleEyedropper = onToggleEyedropper,
                            onPickChromaBgImage = onPickChromaBgImage,
                            onPickChromaBgVideo = onPickChromaBgVideo,
                            onRefreshPreview = onRefreshPreview,
                            onSelectVideoTarget = {},
                            onAddVideoLayer = {}
                        )
                    }
                }
            }

            LayerPanelPage.MIXER -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerAudioView(draft, layer, "mixer", onDraftChange, onUpdateLayer)
                }
            }

            LayerPanelPage.EQ -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerAudioView(draft, layer, "eq", onDraftChange, onUpdateLayer)
                }
            }

            LayerPanelPage.REVERB -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerAudioView(draft, layer, "reverb", onDraftChange, onUpdateLayer)
                }
            }

            LayerPanelPage.DENOISE -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerAudioView(draft, layer, "denoise", onDraftChange, onUpdateLayer)
                }
            }

            LayerPanelPage.VOICE_CHANGER -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerAudioView(draft, layer, "voice", onDraftChange, onUpdateLayer)
                }
            }

            LayerPanelPage.INFO -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    DarkLayerInfoView(layer = layer)
                }
            }
        }
    }
}
