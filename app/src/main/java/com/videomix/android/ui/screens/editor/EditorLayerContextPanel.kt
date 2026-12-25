package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.domain.AnimationEasing
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.DrawingShape
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EqPreset
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.LayerInAnimation
import com.videomix.android.domain.LayerOutAnimation
import com.videomix.android.domain.LayerOverallAnimation
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.l10n.trSync
import com.videomix.android.ui.screens.trimLayerLeftOfPlayhead
import com.videomix.android.ui.screens.trimLayerRightOfPlayhead
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

private enum class LayerPanelPage {
    TABS,
    PROPERTIES,
    TRIM_SPLIT,
    SLIP,
    IN_ANIM,
    EXPRESSION,
    OUT_ANIM,
    CURVE,
    CORNER_PIN,
    MIXER,
    SPEED,
    SPLIT_SCREEN,
    CROP_MASK,
    TRACKING,
    TRANSFORM,
    FILTER_STYLE,
    ADJUST,
    ALPHA,
    BLEND,
    EFFECTS,
    CHROMA,
    OUTLINE_SHADOW_GLOW,
    EQ,
    REVERB,
    DENOISE,
    VOICE_AI,
    VOICE_CHANGER,
    AUDIO_SEPARATOR,
    CODEC,
    INFO
}

/**
 * 100% original VideoMix 4-Tab Layer Inspector matching the unified app Design System.
 * Replaces the legacy flat vertical list with:
 * - Fixed Quick Action Bar (Done, Replace, Trim/Split, Slip, Delete)
 * - Fixed Layer State Strip (Mute, Lock, Hide/Show, Up, Down)
 * - 4 Segmented Tabs (Transform & Motion, Color & FX, Audio & AI, Manage & File)
 * Routes LayerType.EFFECT directly to the harmonized 4-Tab EditorEffectLayerPanel.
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
    onSaveLayerFrame: (() -> Unit)? = null,
    onOpenCaptions: (() -> Unit)? = null,
    activeDrawingShape: DrawingShape = DrawingShape.FREEHAND,
    onChangeDrawingShape: (DrawingShape) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors

    if (layer.type == LayerType.EFFECT) {
        EditorEffectLayerPanel(
            draft = draft,
            layer = layer,
            currentTimelineMs = currentTimelineMs,
            onDone = onDone,
            onDraftChange = onDraftChange,
            onUpdateLayer = onUpdateLayer,
            onSplitLayer = onSplitLayer,
            onSlipWindow = onSlipWindow,
            onDuplicateLayer = onDuplicateLayer,
            onDeleteLayer = onDeleteLayer,
            onMoveLayerZOrder = onMoveLayerZOrder,
            onSeekTimeline = onSeekTimeline,
            onSaveLayerFrame = onSaveLayerFrame,
            modifier = modifier
        )
        return
    }

    var page by remember(layer.id) { mutableStateOf(LayerPanelPage.TABS) }
    var activeTab by remember(layer.id) { mutableStateOf(EditorInspectorTab.TRANSFORM_MOTION) }
    val totalDurMs = draft.outputDurationMs.coerceAtLeast(1000L)
    val canSplit = currentTimelineMs > layer.startMs + 200L && currentTimelineMs < layer.endMs - 200L
    val canReplace = layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER
    val hasCrop = layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER
    val isVideo = layer.type == LayerType.VIDEO
    val isText = layer.type == LayerType.TEXT
    val visibleTabs = remember(layer.type) {
        if (isVideo) {
            EditorInspectorTab.entries
        } else {
            listOf(
                EditorInspectorTab.TRANSFORM_MOTION,
                EditorInspectorTab.COLOR_FX,
                EditorInspectorTab.MANAGE_FILE
            )
        }
    }
    if (activeTab !in visibleTabs) {
        activeTab = visibleTabs.first()
    }

    val headerTitle = when (page) {
        LayerPanelPage.TABS -> layer.name.ifBlank { layer.type.localizedLabel(isArabic) }
        LayerPanelPage.PROPERTIES -> tr("الخصائص والتوقيت", "Properties & Timing")
        LayerPanelPage.TRIM_SPLIT -> tr("قص / تقسيم", "Trim / Split")
        LayerPanelPage.SLIP -> tr("انزلاق", "Slip")
        LayerPanelPage.IN_ANIM -> tr("رسوم متحركة داخلية", "In Animation")
        LayerPanelPage.EXPRESSION -> tr("التعبير", "Expression")
        LayerPanelPage.OUT_ANIM -> tr("رسوم متحركة خارجية", "Out Animation")
        LayerPanelPage.CURVE -> tr("المنحنى والتنعيم", "Curve & Easing")
        LayerPanelPage.CORNER_PIN -> tr("دبوس الزاوية", "Corner Pin")
        LayerPanelPage.MIXER -> tr("الحجم والمازج", "Volume & Mixer")
        LayerPanelPage.SPEED -> tr("السرعة", "Speed")
        LayerPanelPage.SPLIT_SCREEN -> tr("تقسيم الشاشة", "Split Screen")
        LayerPanelPage.CROP_MASK -> tr("اقتصاص وقناع", "Crop & Mask")
        LayerPanelPage.TRACKING -> tr("التتبع والإطارات", "Tracking & Keyframes")
        LayerPanelPage.TRANSFORM -> tr("تحول", "Transform")
        LayerPanelPage.FILTER_STYLE -> tr("الفلتر والأنماط", "Filters & Styles")
        LayerPanelPage.ADJUST -> tr("ضبط الألوان", "Color Adjust")
        LayerPanelPage.ALPHA -> tr("ألفا (تعتيم)", "Alpha (Opacity)")
        LayerPanelPage.BLEND -> tr("دمج / مازج", "Blend Mode")
        LayerPanelPage.EFFECTS -> tr("تأثيرات FX", "FX Effects")
        LayerPanelPage.CHROMA -> tr("مفتاح الصفاء", "Chroma Key")
        LayerPanelPage.OUTLINE_SHADOW_GLOW -> tr("الخط والظل والتوهج", "Outline, Shadow & Glow")
        LayerPanelPage.EQ -> "EQ"
        LayerPanelPage.REVERB -> tr("تردد (Reverb)", "Reverb")
        LayerPanelPage.DENOISE -> tr("مزيل الضوضاء", "Noise Reducer")
        LayerPanelPage.VOICE_AI -> tr("صوت AI (تحسين ذكي)", "Voice AI Enhance")
        LayerPanelPage.VOICE_CHANGER -> tr("مغير الصوت", "Voice Changer")
        LayerPanelPage.AUDIO_SEPARATOR -> tr("فاصل الصوت والقنوات", "Audio Separator")
        LayerPanelPage.CODEC -> tr("تبديل الترميز", "Export Codec")
        LayerPanelPage.INFO -> tr("معلومات الطبقة", "Layer Info")
    }

    val layerHeaderActions = remember(page, layer.locked, layer.visible, layer.muteVideoAudio, canReplace, isVideo, canSplit, isArabic, vmColors) {
        if (page == LayerPanelPage.TABS) {
            buildList {
                if (canReplace) {
                    add(
                        VmHeaderAction(
                            id = "replace",
                            icon = VmIcons.Swap,
                            label = trSync(isArabic, "استبدال", "Replace"),
                            enabled = !layer.locked,
                            tag = "inspector_quick_replace",
                            onClick = { onReplaceLayer(layer) }
                        )
                    )
                }
                add(
                    VmHeaderAction(
                        id = "trim",
                        icon = VmIcons.Cut,
                        label = trSync(isArabic, "قص", "Trim"),
                        enabled = !layer.locked,
                        badge = canSplit,
                        tag = "inspector_quick_trim",
                        onClick = { page = LayerPanelPage.TRIM_SPLIT }
                    )
                )
                if (isVideo) {
                    add(
                        VmHeaderAction(
                            id = "mute",
                            icon = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                            label = if (layer.muteVideoAudio) trSync(isArabic, "مكتوم", "Muted") else trSync(isArabic, "صوت", "Sound"),
                            active = layer.muteVideoAudio,
                            accent = if (layer.muteVideoAudio) DarkInspectorPalette.Danger else vmColors.accentTeal,
                            tag = "inspector_state_mute",
                            onClick = { onUpdateLayer(layer.copy(muteVideoAudio = !layer.muteVideoAudio)) }
                        )
                    )
                }
                add(
                    VmHeaderAction(
                        id = "lock",
                        icon = if (layer.locked) VmIcons.Lock else VmIcons.Unlock,
                        label = if (layer.locked) trSync(isArabic, "مقفل", "Locked") else trSync(isArabic, "قفل", "Lock"),
                        active = layer.locked,
                        accent = vmColors.accentAmber,
                        tag = "inspector_state_lock",
                        onClick = { onUpdateLayer(layer.copy(locked = !layer.locked)) }
                    )
                )
                add(
                    VmHeaderAction(
                        id = "visible",
                        icon = if (layer.visible) VmIcons.Visible else VmIcons.Hidden,
                        label = if (layer.visible) trSync(isArabic, "إظهار", "Shown") else trSync(isArabic, "مخفي", "Hidden"),
                        active = !layer.visible,
                        accent = vmColors.accentPrimary,
                        tag = "inspector_state_visibility",
                        onClick = { onUpdateLayer(layer.copy(visible = !layer.visible)) }
                    )
                )
            }
        } else {
            emptyList()
        }
    }

    val layerPillItems = remember(layer.type, isArabic, vmColors) {
        visibleTabs.map { tab ->
            when (tab) {
                EditorInspectorTab.TRANSFORM_MOTION -> VmCategoryPillItem(
                    key = tab,
                    label = when (layer.type) {
                        LayerType.TEXT -> trSync(isArabic, "النص والحركة", "Text & Motion")
                        LayerType.DRAWING -> trSync(isArabic, "الرسم والحركة", "Draw & Motion")
                        else -> trSync(isArabic, "تحويل وحركة", "Motion")
                    },
                    icon = when (layer.type) {
                        LayerType.TEXT -> VmIcons.Text
                        LayerType.DRAWING -> VmIcons.Brush
                        else -> VmIcons.Crop
                    },
                    accent = vmColors.accentPrimary,
                    tag = "inspector_tab_transform_motion"
                )
                EditorInspectorTab.COLOR_FX -> VmCategoryPillItem(
                    key = tab,
                    label = trSync(isArabic, "المظهر والتأثيرات", "Look & FX"),
                    icon = VmIcons.MagicFx,
                    accent = vmColors.accentAmber,
                    tag = "inspector_tab_color_fx"
                )
                EditorInspectorTab.AUDIO_AI -> VmCategoryPillItem(
                    key = tab,
                    label = trSync(isArabic, "الصوت", "Audio"),
                    icon = VmIcons.AudioWave,
                    accent = vmColors.accentTeal,
                    tag = "inspector_tab_audio_ai"
                )
                EditorInspectorTab.MANAGE_FILE -> VmCategoryPillItem(
                    key = tab,
                    label = trSync(isArabic, "الطبقة", "Layer"),
                    icon = VmIcons.Folder,
                    accent = vmColors.accentTeal,
                    tag = "inspector_tab_manage_file"
                )
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("layer_context_panel"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            VmUnifiedPanelHeader(
                title = headerTitle,
                subtitle = if (page == LayerPanelPage.TABS) {
                    "${layer.type.localizedLabel(isArabic)} • ${formatDuration(layer.startMs)} → ${formatDuration(layer.endMs)}"
                } else null,
                accentDot = when (layer.type) {
                    LayerType.TEXT -> vmColors.accentAmber
                    LayerType.VIDEO -> vmColors.accentTeal
                    LayerType.DRAWING -> vmColors.accentRose
                    else -> vmColors.accentPrimary
                },
                onBack = { if (page == LayerPanelPage.TABS) onDone() else page = LayerPanelPage.TABS },
                backTag = "layer_context_done_button",
                actions = layerHeaderActions,
                onDelete = if (page == LayerPanelPage.TABS) ({ onDeleteLayer(layer.id) }) else null,
                deleteTag = "layer_action_delete"
            )

            if (page == LayerPanelPage.TABS) {
                VmCategoryPillStrip(
                    items = layerPillItems,
                    selectedKey = activeTab,
                    onSelect = { activeTab = it }
                )

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "layer_inspector_tab_content"
                ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    when (tab) {
                        EditorInspectorTab.TRANSFORM_MOTION -> {
                            if (isText) {
                                VmSectionCard(
                                    title = tr("النص والخطوط", "Text & Fonts"),
                                    icon = VmIcons.Text,
                                    accent = vmColors.accentAmber
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("تعديل النص", "Edit Text"),
                                            subtitle = layer.name.take(18),
                                            icon = VmIcons.Text,
                                            accent = vmColors.accentAmber,
                                            tag = "layer_row_properties",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.PROPERTIES }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("مكتبة الخطوط", "Font Library"),
                                            icon = VmIcons.Font,
                                            accent = vmColors.accentPrimary,
                                            tag = "layer_row_fonts",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onOpenFontLibraryForLayer(layer) }
                                        )
                                    }
                                    if (onOpenCaptions != null) {
                                        VmInspectorToolCard(
                                            label = tr("الترجمة النصية (CC)", "Captions (CC)"),
                                            icon = VmIcons.Subtitles,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_card_cc",
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = { onOpenCaptions() }
                                        )
                                    }
                                }
                            } else if (layer.type == LayerType.DRAWING) {
                                VmSectionCard(
                                    title = tr("أدوات الرسم", "Drawing Tools"),
                                    icon = VmIcons.Brush,
                                    accent = vmColors.accentRose
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("إعدادات الفرشاة", "Brush Settings"),
                                            icon = VmIcons.Brush,
                                            accent = vmColors.accentRose,
                                            tag = "layer_row_properties",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.PROPERTIES }
                                        )
                                        VmInspectorToolCard(
                                            label = if (drawingModeActive) tr("إيقاف الرسم", "Exit Draw") else tr("رسم مباشر", "Draw Mode"),
                                            icon = VmIcons.Edit,
                                            active = drawingModeActive,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_toggle_draw",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onToggleDrawingMode(!drawingModeActive) }
                                        )
                                    }
                                }
                            }

                            VmSectionCard(
                                title = tr("الموضع والأبعاد", "Position & Transform"),
                                icon = VmIcons.Drag,
                                accent = vmColors.accentPrimary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تحول", "Transform"),
                                        subtitle = "${(layer.scale * 100).toInt()}% • ${layer.rotation.toInt()}°",
                                        icon = VmIcons.Drag,
                                        tag = "layer_row_transform",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.TRANSFORM }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("التوقيت والمدة", "Timing"),
                                        subtitle = formatDuration((layer.endMs - layer.startMs).coerceAtLeast(0L)),
                                        icon = VmIcons.History,
                                        tag = "layer_row_properties_timing",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.PROPERTIES }
                                    )
                                }
                                if (hasCrop) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("اقتصاص وقناع", "Crop & Mask"),
                                            icon = VmIcons.Crop,
                                            active = layer.crop.isActive,
                                            tag = "layer_tab_crop",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.CROP_MASK }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("تقسيم الشاشة", "Split Screen"),
                                            icon = VmIcons.AspectRatio,
                                            tag = "layer_row_split_screen",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.SPLIT_SCREEN }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("دبوس الزاوية", "Corner Pin"),
                                            icon = VmIcons.FitScreen,
                                            tag = "layer_row_corner_pin",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.CORNER_PIN }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("عكس (قلب)", "Flip / Mirror"),
                                            icon = VmIcons.Flip,
                                            active = layer.flipHorizontal,
                                            tag = "layer_action_flip_h",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) }
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("عكس (قلب)", "Flip / Mirror"),
                                            icon = VmIcons.Flip,
                                            active = layer.flipHorizontal,
                                            tag = "layer_action_flip_h",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("تقسيم الشاشة", "Split Screen"),
                                            icon = VmIcons.AspectRatio,
                                            tag = "layer_row_split_screen",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.SPLIT_SCREEN }
                                        )
                                    }
                                }
                                if (isVideo) {
                                    VmInspectorToolCard(
                                        label = tr("سرعة التشغيل", "Speed"),
                                        subtitle = String.format(Locale.US, "%.2f×", layer.clipSpeed),
                                        icon = VmIcons.Speed,
                                        tag = "layer_row_speed",
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { page = LayerPanelPage.SPEED }
                                    )
                                }
                            }

                            VmSectionCard(
                                title = tr("الحركة والإطارات المفتاحية", "Motion & Keyframes"),
                                icon = VmIcons.Sparkle,
                                accent = vmColors.accentTeal
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("إطارات مفتاحية", "Keyframes"),
                                        subtitle = if (layer.keyframes.isNotEmpty()) "${layer.keyframes.size}" else null,
                                        icon = VmIcons.Sparkle,
                                        active = layer.keyframes.isNotEmpty(),
                                        accent = vmColors.accentTeal,
                                        tag = "layer_tab_keyframes",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.TRACKING }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("منحنى التنعيم", "Easing Curve"),
                                        subtitle = layer.easing.name.replace('_', ' '),
                                        icon = VmIcons.Curve,
                                        active = layer.easing != AnimationEasing.LINEAR,
                                        tag = "layer_row_curve",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.CURVE }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("حركة داخلية", "In Anim"),
                                        subtitle = if (layer.inAnimation != LayerInAnimation.NONE) layer.inAnimation.localizedLabel(isArabic) else null,
                                        icon = VmIcons.ZoomIn,
                                        active = layer.inAnimation != LayerInAnimation.NONE,
                                        tag = "layer_row_in_anim",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.IN_ANIM }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("حركة خارجية", "Out Anim"),
                                        subtitle = if (layer.outAnimation != LayerOutAnimation.NONE) layer.outAnimation.localizedLabel(isArabic) else null,
                                        icon = VmIcons.ZoomOut,
                                        active = layer.outAnimation != LayerOutAnimation.NONE,
                                        tag = "layer_row_out_anim",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.OUT_ANIM }
                                    )
                                }
                                VmInspectorToolCard(
                                    label = tr("تعبير مستمر", "Expression"),
                                    subtitle = if (layer.overallAnimation != LayerOverallAnimation.NONE) layer.overallAnimation.localizedLabel(isArabic) else null,
                                    icon = VmIcons.Bolt,
                                    active = layer.overallAnimation != LayerOverallAnimation.NONE,
                                    tag = "layer_row_expression",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { page = LayerPanelPage.EXPRESSION }
                                )
                            }
                        }

                        EditorInspectorTab.COLOR_FX -> {
                            VmSectionCard(
                                title = tr("المظهر والشفافية", "Appearance & Opacity"),
                                icon = VmIcons.Palette,
                                accent = vmColors.accentAmber
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تأثير (FX)", "FX Effect"),
                                        subtitle = layer.style.visualEffect?.localizedLabel(isArabic),
                                        icon = VmIcons.MagicFx,
                                        active = layer.style.visualEffect != null,
                                        tag = "layer_row_effects",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.EFFECTS }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("فلتر", "Filter"),
                                        icon = VmIcons.Palette,
                                        tag = "layer_row_ai_style",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.FILTER_STYLE }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("ضبط الألوان", "Adjust"),
                                        icon = VmIcons.Sun,
                                        tag = "layer_row_adjust",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.ADJUST }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("ألفا (تعتيم)", "Alpha"),
                                        subtitle = "${(layer.opacity * 100).toInt()}%",
                                        icon = VmIcons.Blur,
                                        tag = "layer_row_alpha",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.ALPHA }
                                    )
                                }
                                VmInspectorToolCard(
                                    label = tr("دمج / مازج", "Blend Mode"),
                                    subtitle = if (layer.blendMode != LayerBlendMode.NORMAL) layer.blendMode.localizedLabel(isArabic) else null,
                                    icon = VmIcons.Layers,
                                    active = layer.blendMode != LayerBlendMode.NORMAL,
                                    tag = "layer_row_blend",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { page = LayerPanelPage.BLEND }
                                )
                            }

                            VmSectionCard(
                                title = tr("الحدود والظل والتوهج", "Outline, Shadow & Glow"),
                                icon = VmIcons.Sparkle,
                                accent = vmColors.accentPrimary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("خط عريض", "Outline"),
                                        icon = VmIcons.Line,
                                        active = layer.style.borderEnabled,
                                        tag = "layer_row_outline",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.OUTLINE_SHADOW_GLOW }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("ظل", "Shadow"),
                                        icon = VmIcons.ThemeDark,
                                        active = layer.style.shadowEnabled,
                                        tag = "layer_row_shadow",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.OUTLINE_SHADOW_GLOW }
                                    )
                                }
                                VmInspectorToolCard(
                                    label = tr("توهج", "Glow"),
                                    icon = VmIcons.Sparkle,
                                    active = layer.style.glowEnabled,
                                    accent = vmColors.accentTeal,
                                    tag = "layer_row_glow",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { page = LayerPanelPage.OUTLINE_SHADOW_GLOW }
                                )
                            }

                            if (isVideo) {
                                VmSectionCard(
                                    title = tr("العزل والتحسين الذكي", "Keying & Crisp Tools"),
                                    icon = VmIcons.Eyedropper,
                                    accent = vmColors.accentTeal
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("مفتاح الصفاء", "Chroma Key"),
                                            icon = VmIcons.Eyedropper,
                                            active = layer.chromaKey.enabled,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_row_chroma",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.CHROMA }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("المزيل السحري", "Magic Remover"),
                                            icon = VmIcons.Sparkle,
                                            active = layer.chromaKey.enabled,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_switch_magic_remover",
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                onUpdateLayer(layer.copy(chromaKey = layer.chromaKey.copy(enabled = !layer.chromaKey.enabled)))
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("نمط فني", "Style Preset"),
                                            icon = VmIcons.MagicFx,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_card_ai_style",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = LayerPanelPage.FILTER_STYLE }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("توضيح الحواف", "Super Crisp"),
                                            icon = VmIcons.Bolt,
                                            active = layer.style.visualEffect == EditorEffect.OUTLINE,
                                            accent = vmColors.accentAmber,
                                            tag = "layer_card_super_crisp",
                                            modifier = Modifier.weight(1f),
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
                                    }
                                }
                            }
                        }

                        EditorInspectorTab.AUDIO_AI -> {
                            VmSectionCard(
                                title = tr("صوت طبقة الفيديو", "Video Layer Audio"),
                                icon = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                accent = if (layer.muteVideoAudio) DarkInspectorPalette.Danger else vmColors.accentTeal
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = if (layer.muteVideoAudio) tr("إلغاء كتم الطبقة", "Unmute Layer") else tr("كتم الطبقة فقط", "Mute Layer Only"),
                                        subtitle = tr("لا يكتم الصوت المستخرج", "Keeps extracted audio"),
                                        icon = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                        active = layer.muteVideoAudio,
                                        accent = if (layer.muteVideoAudio) DarkInspectorPalette.Danger else vmColors.accentTeal,
                                        tag = "layer_card_mute_video",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateLayer(layer.copy(muteVideoAudio = !layer.muteVideoAudio)) }
                                    )
                                    if (isVideo && onExtractAudioFromLayer != null) {
                                        VmInspectorToolCard(
                                            label = tr("استخراج الصوت", "Extract Audio"),
                                            subtitle = tr("كمسار مستقل", "Independent track"),
                                            icon = VmIcons.AudioFile,
                                            accent = vmColors.accentTeal,
                                            tag = "layer_extract_audio",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onExtractAudioFromLayer(layer) }
                                        )
                                    }
                                }
                            }

                            VmSectionCard(
                                title = tr("المعالجة والمؤثرات الصوتية", "Audio Processing & FX"),
                                icon = VmIcons.AudioWave,
                                accent = vmColors.accentPrimary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("الحجم", "Volume"),
                                        icon = VmIcons.VolumeOn,
                                        tag = "layer_card_volume",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.MIXER }
                                    )
                                    VmInspectorToolCard(
                                        label = "EQ",
                                        icon = VmIcons.AudioWave,
                                        tag = "layer_card_eq",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.EQ }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تردد", "Reverb"),
                                        icon = VmIcons.Sparkle,
                                        tag = "layer_card_reverb",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.REVERB }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("مزيل الضوضاء", "Denoise"),
                                        icon = VmIcons.VolumeOff,
                                        tag = "layer_card_denoise",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.DENOISE }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تحسين الصوت", "Voice Enhance"),
                                        icon = VmIcons.Mic,
                                        accent = vmColors.accentTeal,
                                        tag = "layer_card_voice_ai",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.VOICE_AI }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("مغير الصوت", "Voice FX"),
                                        icon = VmIcons.VoiceFx,
                                        tag = "layer_card_voice_changer",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.VOICE_CHANGER }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("التسميات (CC)", "Captions CC"),
                                        icon = VmIcons.Subtitles,
                                        enabled = onOpenCaptions != null,
                                        accent = vmColors.accentAmber,
                                        tag = "layer_card_cc",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onOpenCaptions?.invoke() }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("فاصل القنوات", "Channel Split"),
                                        icon = VmIcons.Split,
                                        tag = "layer_card_audio_separator",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.AUDIO_SEPARATOR }
                                    )
                                }
                            }
                        }

                        EditorInspectorTab.MANAGE_FILE -> {
                            VmSectionCard(
                                title = tr("ترتيب وتوقيت الطبقة", "Layer Order & Timing"),
                                icon = VmIcons.Layers,
                                accent = vmColors.accentTeal
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("للأمام", "Bring Up"),
                                        icon = VmIcons.MoveUp,
                                        tag = "inspector_state_up",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onMoveLayerZOrder(layer.id, +1) }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("للخلف", "Send Down"),
                                        icon = VmIcons.MoveDown,
                                        tag = "inspector_state_down",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onMoveLayerZOrder(layer.id, -1) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = if (layer.isPinned) tr("مثبّت ✓", "Pinned ✓") else tr("تثبيت", "Pin"),
                                        icon = if (layer.isPinned) VmIcons.Lock else VmIcons.Unlock,
                                        active = layer.isPinned,
                                        tag = "layer_pin_switch",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val next = !layer.isPinned
                                            onUpdateLayer(layer.copy(isPinned = next, locked = next))
                                        }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("انزلاق", "Slip"),
                                        icon = VmIcons.Drag,
                                        enabled = !layer.locked,
                                        tag = "inspector_quick_slip",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.SLIP }
                                    )
                                }
                            }

                            VmSectionCard(
                                title = tr("ملف وإدارة", "File & Actions"),
                                icon = VmIcons.Folder,
                                accent = vmColors.accentPrimary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تبديل الترميز", "Switch Codec"),
                                        subtitle = draft.exportCodec.name,
                                        icon = VmIcons.Settings,
                                        tag = "layer_card_codec",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.CODEC }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("حفظ الطبقة", "Save Layer"),
                                        icon = VmIcons.Save,
                                        tag = "layer_card_save",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (onSaveLayerFrame != null) onSaveLayerFrame()
                                            else onDuplicateLayer(layer)
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = tr("تكرار الطبقة", "Duplicate"),
                                        icon = VmIcons.Copy,
                                        tag = "layer_action_duplicate",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onDuplicateLayer(layer) }
                                    )
                                    VmInspectorToolCard(
                                        label = tr("معلومات", "Info"),
                                        icon = VmIcons.Info,
                                        tag = "layer_row_info",
                                        modifier = Modifier.weight(1f),
                                        onClick = { page = LayerPanelPage.INFO }
                                    )
                                }
                            }

                            DarkInspectorRow(
                                label = tr("حذف الطبقة", "Delete Layer"),
                                icon = VmIcons.Delete,
                                danger = true,
                                onClick = { onDeleteLayer(layer.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        } else {
            when (page) {
                LayerPanelPage.TABS -> Unit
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
                LayerPanelPage.CURVE -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        DarkSectionHeader(tr("منحنى تسارع الحركة", "Animation Easing Curve"))
                        AnimationEasing.entries.forEach { ease ->
                            val lbl = when (ease) {
                                AnimationEasing.LINEAR -> tr("خطي ثابت (Linear)", "Linear")
                                AnimationEasing.EASE_IN_OUT -> tr("ناعم دخول وخروج (Ease In/Out)", "Ease In/Out")
                                AnimationEasing.EASE_OUT_BACK -> tr("ارتداد مرن (Ease Out Back)", "Ease Out Back")
                            }
                            DarkRadioOptionRow(
                                label = lbl,
                                selected = layer.easing == ease,
                                onClick = { onUpdateLayer(layer.copy(easing = ease)) }
                            )
                        }
                    }
                }
                LayerPanelPage.CORNER_PIN -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DarkSectionHeader(tr("ضبط الزوايا والإمالة", "Corner Alignment & Framing"))
                        DarkSliderRow(
                            label = tr("ميلان / تدوير", "Angle Tilt"),
                            value = layer.rotation,
                            valueRange = -45f..45f,
                            valueText = "${layer.rotation.toInt()}°",
                            onValueChange = { onUpdateLayer(layer.copy(rotation = it)) }
                        )
                        DarkSliderRow(
                            label = tr("امتداد أفقي (قص)", "Horizontal Pin"),
                            value = layer.crop.left,
                            valueRange = 0f..0.35f,
                            valueText = "${(layer.crop.left * 100).toInt()}%",
                            onValueChange = { v ->
                                onUpdateLayer(layer.copy(crop = layer.crop.copy(enabled = v > 0f || layer.crop.right > 0f, left = v, right = v)))
                            }
                        )
                        DarkSliderRow(
                            label = tr("امتداد رأسي (قص)", "Vertical Pin"),
                            value = layer.crop.top,
                            valueRange = 0f..0.35f,
                            valueText = "${(layer.crop.top * 100).toInt()}%",
                            onValueChange = { v ->
                                onUpdateLayer(layer.copy(crop = layer.crop.copy(enabled = v > 0f || layer.crop.bottom > 0f, top = v, bottom = v)))
                            }
                        )
                        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                            VmButton(
                                label = tr("إعادة ضبط الزوايا", "Reset Pins"),
                                icon = VmIcons.Replay,
                                variant = VmButtonVariant.Secondary,
                                compact = true,
                                onClick = {
                                    onUpdateLayer(
                                        layer.copy(
                                            rotation = 0f,
                                            crop = layer.crop.copy(enabled = false, left = 0f, top = 0f, right = 0f, bottom = 0f)
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                                selected = abs(layer.clipSpeed - sp) < 0.05f,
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
                            onCommitLayer = { nextLayer ->
                                onDraftChange(
                                    draft.copy(
                                        layers = draft.layers.map { if (it.id == nextLayer.id) nextLayer else it },
                                        selectedLayerId = nextLayer.id
                                    )
                                )
                            },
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
                LayerPanelPage.ADJUST -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(10.dp)) {
                        val clip = draft.selectedClip
                        if (clip != null) {
                            AdjustPanelContent(
                                draft = draft,
                                onDraftChange = onDraftChange,
                                onApplyToAll = {}
                            )
                        } else {
                            Text(
                                text = tr("أضف مقطع فيديو أولاً لضبط الإضاءة والتباين.", "Add a video clip first to adjust color."),
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkInspectorPalette.TextSecondary
                            )
                        }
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
                                selected = abs(layer.opacity - p) < 0.04f,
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
                LayerPanelPage.VOICE_AI -> {
                    val clip = draft.selectedClip
                    val audio = clip?.audioSettings ?: ClipAudioSettings()
                    val updateAudio: (ClipAudioSettings) -> Unit = { next ->
                        if (clip != null) {
                            val nextClips = draft.clips.mapIndexed { i, c ->
                                if (i == draft.selectedClipIndex) c.copy(audioSettings = next) else c
                            }
                            onDraftChange(draft.copy(clips = nextClips))
                        }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr(
                                "معالجة محلية فورية لتحسين وضوح الصوت وعزل الضجيج وتوازن المستوى.",
                                "Instant local processing for voice clarity, noise gating, and balanced loudness."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkInspectorPalette.TextSecondary
                        )
                        DarkInspectorRow(
                            label = tr("تفعيل تحسين الصوت الذكي", "Enable Voice AI Boost"),
                            icon = VmIcons.Mic,
                            checked = audio.autoVolume && audio.eqPreset == EqPreset.VOCAL,
                            onCheckedChange = { enabled ->
                                updateAudio(
                                    audio.copy(
                                        autoVolume = enabled,
                                        eqPreset = if (enabled) EqPreset.VOCAL else EqPreset.NORMAL,
                                        eq = AudioEqSettings.fromPreset(if (enabled) EqPreset.VOCAL else EqPreset.NORMAL),
                                        noiseReductionMode = if (enabled) NoiseReductionMode.BASIC_GATE else NoiseReductionMode.OFF
                                    )
                                )
                            },
                            onClick = {
                                val next = !(audio.autoVolume && audio.eqPreset == EqPreset.VOCAL)
                                updateAudio(
                                    audio.copy(
                                        autoVolume = next,
                                        eqPreset = if (next) EqPreset.VOCAL else EqPreset.NORMAL,
                                        eq = AudioEqSettings.fromPreset(if (next) EqPreset.VOCAL else EqPreset.NORMAL),
                                        noiseReductionMode = if (next) NoiseReductionMode.BASIC_GATE else NoiseReductionMode.OFF
                                    )
                                )
                            }
                        )
                    }
                }
                LayerPanelPage.VOICE_CHANGER -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        DarkLayerAudioView(draft, layer, "voice", onDraftChange, onUpdateLayer)
                    }
                }
                LayerPanelPage.AUDIO_SEPARATOR -> {
                    val clip = draft.selectedClip
                    val audio = clip?.audioSettings ?: ClipAudioSettings()
                    val updateAudio: (ClipAudioSettings) -> Unit = { next ->
                        if (clip != null) {
                            val nextClips = draft.clips.mapIndexed { i, c ->
                                if (i == draft.selectedClipIndex) c.copy(audioSettings = next) else c
                            }
                            onDraftChange(draft.copy(clips = nextClips))
                        }
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                        DarkSectionHeader(tr("فصل القنوات الصوتية (L / R)", "Stereo Channel Split (L / R)"))
                        DarkSliderRow(
                            label = tr("القناة اليسرى (Left)", "Left Channel"),
                            value = audio.leftVolume,
                            valueRange = 0f..1f,
                            valueText = "${(audio.leftVolume * 100).toInt()}%",
                            onValueChange = { updateAudio(audio.copy(leftVolume = it)) }
                        )
                        DarkSliderRow(
                            label = tr("القناة اليمنى (Right)", "Right Channel"),
                            value = audio.rightVolume,
                            valueRange = 0f..1f,
                            valueText = "${(audio.rightVolume * 100).toInt()}%",
                            onValueChange = { updateAudio(audio.copy(rightVolume = it)) }
                        )
                        if (isVideo && onExtractAudioFromLayer != null) {
                            DarkInspectorRow(
                                label = tr("استخراج الصوت كطبقة مستقلة", "Extract Audio to Layer"),
                                icon = VmIcons.AudioFile,
                                onClick = { onExtractAudioFromLayer(layer) }
                            )
                        }
                    }
                }
                LayerPanelPage.CODEC -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        DarkSectionHeader(tr("ترميز تصدير المشروع", "Project Export Codec"))
                        ExportCodec.entries.forEach { codec ->
                            DarkRadioOptionRow(
                                label = if (codec == ExportCodec.H264) "H.264 (AVC — متوافق)" else "H.265 (HEVC — حجم أصغر)",
                                selected = draft.exportCodec == codec,
                                onClick = { onDraftChange(draft.copy(exportCodec = codec)) }
                            )
                        }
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
    }
}
