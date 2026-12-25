package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.OpenSourceEffectsCatalog
import com.videomix.android.domain.AnimationEasing
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EffectCategorySpec
import com.videomix.android.domain.EffectLayerSpecs
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.LayerInAnimation
import com.videomix.android.domain.LayerMaskShape
import com.videomix.android.domain.LayerOutAnimation
import com.videomix.android.domain.LayerOverallAnimation
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.removeLayerKeyframeById
import com.videomix.android.domain.upsertLayerKeyframe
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

private enum class FxPanelPage {
    TABS,
    REPLACE,
    SETTINGS,
    ALPHA,
    IN_ANIM,
    EXPRESSION,
    OUT_ANIM,
    CURVE,
    TRIM_SPLIT,
    SLIP,
    SHAPE,
    TRACKING,
    TRANSFORM,
    CODEC,
    INFO
}

/**
 * 100% original VideoMix 4-Tab FX Layer Inspector matching the unified app Design System.
 * Keeps per-effect independent parameters (e.g. Mosaic blockSize 5..20), shape masks, tracking,
 * corner framing, and live preview/GLSL export parity fully intact.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorEffectLayerPanel(
    draft: EditorDraft,
    layer: EditorLayer,
    currentTimelineMs: Long,
    onDone: () -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    onSplitLayer: (EditorLayer) -> Unit,
    onSlipWindow: (EditorLayer, Long) -> Unit,
    onDuplicateLayer: (EditorLayer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onSeekTimeline: (Long) -> Unit = {},
    onDraftChange: ((EditorDraft) -> Unit)? = null,
    onMoveLayerZOrder: ((String, Int) -> Unit)? = null,
    onSaveLayerFrame: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val fxVisibleTabs = remember {
        listOf(
            EditorInspectorTab.COLOR_FX,
            EditorInspectorTab.TRANSFORM_MOTION,
            EditorInspectorTab.MANAGE_FILE
        )
    }
    var page by remember(layer.id) { mutableStateOf(FxPanelPage.TABS) }
    var activeTab by remember(layer.id) { mutableStateOf(EditorInspectorTab.COLOR_FX) }
    val safeActiveTab = if (activeTab in fxVisibleTabs) activeTab else EditorInspectorTab.COLOR_FX
    val commitLayer: (EditorLayer) -> Unit = { nextLayer ->
        if (onDraftChange != null) {
            onDraftChange(
                draft.copy(
                    layers = draft.layers.map { if (it.id == nextLayer.id) nextLayer else it },
                    selectedLayerId = nextLayer.id
                )
            )
        } else {
            onUpdateLayer(nextLayer)
        }
    }
    val fx = layer.style.visualEffect ?: EditorEffect.BLUR
    val category = EffectLayerSpecs.categoryForEffect(fx)
    val fxTitle = EffectLayerSpecs.formatTimelineLabel(layer, fx.localizedLabel(isArabic), isArabic)
    val canSplit = currentTimelineMs > layer.startMs + 200L && currentTimelineMs < layer.endMs - 200L

    val title = when (page) {
        FxPanelPage.TABS -> fxTitle
        FxPanelPage.REPLACE -> tr("استبدال التأثير", "Replace Effect")
        FxPanelPage.SETTINGS -> tr("إعدادات التأثير", "FX Settings")
        FxPanelPage.ALPHA -> tr("ألفا (تعتيم)", "Alpha (Opacity)")
        FxPanelPage.IN_ANIM -> tr("رسوم متحركة داخلية", "In Animation")
        FxPanelPage.EXPRESSION -> tr("التعبير", "Expression")
        FxPanelPage.OUT_ANIM -> tr("رسوم متحركة خارجية", "Out Animation")
        FxPanelPage.CURVE -> tr("المنحنى", "Curve")
        FxPanelPage.TRIM_SPLIT -> tr("قص / تقسيم", "Trim / Split")
        FxPanelPage.SLIP -> tr("انزلاق", "Slip")
        FxPanelPage.SHAPE -> tr("شكل القناع", "Shape Mask")
        FxPanelPage.TRACKING -> tr("التتبع", "Tracking")
        FxPanelPage.TRANSFORM -> tr("تحول", "Transform")
        FxPanelPage.CODEC -> tr("تبديل الترميز", "Switch Codec")
        FxPanelPage.INFO -> tr("معلومات", "Info")
    }

    val fxHeaderActions = remember(page, layer.locked, layer.visible, canSplit, isArabic, vmColors) {
        if (page == FxPanelPage.TABS) {
            listOf(
                VmHeaderAction(
                    id = "replace",
                    icon = VmIcons.Swap,
                    label = trSync(isArabic, "استبدال", "Replace"),
                    tag = "inspector_quick_replace",
                    onClick = { page = FxPanelPage.REPLACE }
                ),
                VmHeaderAction(
                    id = "trim",
                    icon = VmIcons.Cut,
                    label = trSync(isArabic, "قص", "Trim"),
                    enabled = !layer.locked,
                    badge = canSplit,
                    tag = "inspector_quick_trim",
                    onClick = { page = FxPanelPage.TRIM_SPLIT }
                ),
                VmHeaderAction(
                    id = "lock",
                    icon = if (layer.locked) VmIcons.Lock else VmIcons.Unlock,
                    label = if (layer.locked) trSync(isArabic, "مقفل", "Locked") else trSync(isArabic, "قفل", "Lock"),
                    active = layer.locked,
                    accent = vmColors.accentAmber,
                    tag = "inspector_state_lock",
                    onClick = { onUpdateLayer(layer.copy(locked = !layer.locked)) }
                ),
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
        } else {
            emptyList()
        }
    }

    val fxPillItems = remember(isArabic, vmColors) {
        listOf(
            VmCategoryPillItem(
                key = EditorInspectorTab.COLOR_FX,
                label = trSync(isArabic, "إعدادات FX", "FX Settings"),
                icon = VmIcons.MagicFx,
                accent = vmColors.accentTeal,
                tag = "inspector_tab_color_fx"
            ),
            VmCategoryPillItem(
                key = EditorInspectorTab.TRANSFORM_MOTION,
                label = trSync(isArabic, "الحركة والتتبع", "Motion"),
                icon = VmIcons.Crop,
                accent = vmColors.accentPrimary,
                tag = "inspector_tab_transform_motion"
            ),
            VmCategoryPillItem(
                key = EditorInspectorTab.MANAGE_FILE,
                label = trSync(isArabic, "الطبقة", "Layer"),
                icon = VmIcons.Folder,
                accent = vmColors.accentAmber,
                tag = "inspector_tab_manage_file"
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("fx_layer_context_panel"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            VmUnifiedPanelHeader(
                title = title,
                subtitle = if (page == FxPanelPage.TABS) {
                    "${formatDuration(layer.startMs)} → ${formatDuration(layer.endMs)}"
                } else null,
                accentDot = vmColors.accentTeal,
                onBack = { if (page == FxPanelPage.TABS) onDone() else page = FxPanelPage.TABS },
                backTag = "fx_panel_back",
                actions = fxHeaderActions,
                onDelete = if (page == FxPanelPage.TABS) ({ onDeleteLayer(layer.id) }) else null,
                deleteTag = "fx_panel_delete"
            )

            if (page == FxPanelPage.TABS) {
                VmCategoryPillStrip(
                    items = fxPillItems,
                    selectedKey = safeActiveTab,
                    onSelect = { activeTab = it }
                )

                AnimatedContent(
                    targetState = safeActiveTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "fx_inspector_tab_content"
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = VmSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        when (tab) {
                            EditorInspectorTab.COLOR_FX -> {
                                val specs = remember(fx) { EffectLayerSpecs.paramSpecsFor(fx) }
                                VmSectionCard(
                                    title = fx.localizedLabel(isArabic),
                                    icon = VmIcons.Customize,
                                    accent = vmColors.accentTeal
                                ) {
                                    specs.forEach { spec ->
                                        val cur = EffectLayerSpecs.resolveParam(layer, spec.key, spec.defaultValue)
                                        val steps = if (spec.step > 0f) {
                                            (((spec.max - spec.min) / spec.step).toInt() - 1).coerceAtLeast(0)
                                        } else 0
                                        DarkSliderRow(
                                            label = if (isArabic) spec.labelAr else spec.labelEn,
                                            value = cur.coerceIn(spec.min, spec.max),
                                            valueRange = spec.min..spec.max,
                                            steps = steps,
                                            valueText = EffectLayerSpecs.formatParamValue(spec, cur),
                                            onValueChange = { nextVal ->
                                                val cleanVal = if (spec.isInteger) kotlin.math.round(nextVal) else nextVal
                                                val nextParams = layer.effectParams.toMutableMap().apply {
                                                    put(spec.key, cleanVal)
                                                }
                                                val nextStyle = when (spec.key) {
                                                    EffectLayerSpecs.PARAM_INTENSITY -> layer.style.copy(effectIntensity = cleanVal)
                                                    EffectLayerSpecs.PARAM_SCALE -> layer.style.copy(effectScale = cleanVal)
                                                    EffectLayerSpecs.PARAM_SPEED -> layer.style.copy(effectSpeed = cleanVal)
                                                    EffectLayerSpecs.PARAM_BLOCK_SIZE -> layer.style.copy(
                                                        effectScale = ((cleanVal - 5f) / 15f).coerceIn(0f, 1f)
                                                    )
                                                    EffectLayerSpecs.PARAM_BLUR_RADIUS -> layer.style.copy(
                                                        effectIntensity = ((cleanVal - 2f) / 28f).coerceIn(0.05f, 1f)
                                                    )
                                                    else -> layer.style
                                                }
                                                onUpdateLayer(layer.copy(effectParams = nextParams, style = nextStyle))
                                            }
                                        )
                                    }
                                    DarkSliderRow(
                                        label = tr("الشفافية (Alpha)", "Opacity"),
                                        value = layer.opacity.coerceIn(0.05f, 1f),
                                        valueRange = 0.05f..1f,
                                        valueText = "${(layer.opacity * 100).toInt()}%",
                                        onValueChange = { onUpdateLayer(layer.copy(opacity = it)) }
                                    )
                                }
                                VmSectionCard(
                                    title = tr("القناع والاستبدال", "Mask & Replace"),
                                    icon = VmIcons.Crop,
                                    accent = vmColors.accentPrimary
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("استبدال التأثير", "Replace FX"),
                                            icon = VmIcons.Swap,
                                            tag = "fx_card_replace",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.REPLACE }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("شكل القناع", "Shape"),
                                            subtitle = shapeLabel(layer.effectShape, isArabic),
                                            icon = VmIcons.Crop,
                                            tag = "fx_row_shape",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.SHAPE }
                                        )
                                    }
                                }
                            }

                            EditorInspectorTab.TRANSFORM_MOTION -> {
                                VmSectionCard(
                                    title = tr("الإطار والتتبع", "Framing & Tracking"),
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
                                            tag = "fx_row_transform",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.TRANSFORM }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("التتبع", "Tracking"),
                                            subtitle = if (layer.keyframes.isNotEmpty()) "${layer.keyframes.size}" else null,
                                            icon = VmIcons.FitScreen,
                                            active = layer.keyframes.isNotEmpty(),
                                            accent = vmColors.accentTeal,
                                            tag = "fx_row_tracking",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.TRACKING }
                                        )
                                    }
                                }
                                VmSectionCard(
                                    title = tr("الحركات والمنحنى", "Animations & Curve"),
                                    icon = VmIcons.Sparkle,
                                    accent = vmColors.accentTeal
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("حركة داخلية", "In Anim"),
                                            active = layer.inAnimation != LayerInAnimation.NONE,
                                            icon = VmIcons.ZoomIn,
                                            tag = "fx_row_in_anim",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.IN_ANIM }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("حركة خارجية", "Out Anim"),
                                            active = layer.outAnimation != LayerOutAnimation.NONE,
                                            icon = VmIcons.ZoomOut,
                                            tag = "fx_row_out_anim",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.OUT_ANIM }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("تعبير", "Expression"),
                                            active = layer.overallAnimation != LayerOverallAnimation.NONE,
                                            icon = VmIcons.Sparkle,
                                            tag = "fx_row_expression",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.EXPRESSION }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("منحنى", "Curve"),
                                            icon = VmIcons.Curve,
                                            tag = "fx_row_curve",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.CURVE }
                                        )
                                    }
                                }
                            }

                            EditorInspectorTab.AUDIO_AI -> Unit

                            EditorInspectorTab.MANAGE_FILE -> {
                                VmSectionCard(
                                    title = tr("التوقيت والترتيب", "Timing & Order"),
                                    icon = VmIcons.Cut,
                                    accent = vmColors.accentAmber
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        VmInspectorToolCard(
                                            label = tr("قص / تقسيم", "Trim / Split"),
                                            icon = VmIcons.Cut,
                                            enabled = !layer.locked,
                                            tag = "fx_card_trim",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.TRIM_SPLIT }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("انزلاق", "Slip"),
                                            icon = VmIcons.Drag,
                                            enabled = !layer.locked,
                                            tag = "fx_card_slip",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.SLIP }
                                        )
                                    }
                                    if (onMoveLayerZOrder != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                        ) {
                                            VmInspectorToolCard(
                                                label = tr("للأمام", "Bring Up"),
                                                icon = VmIcons.MoveUp,
                                                modifier = Modifier.weight(1f),
                                                onClick = { onMoveLayerZOrder(layer.id, +1) }
                                            )
                                            VmInspectorToolCard(
                                                label = tr("للخلف", "Send Down"),
                                                icon = VmIcons.MoveDown,
                                                modifier = Modifier.weight(1f),
                                                onClick = { onMoveLayerZOrder(layer.id, -1) }
                                            )
                                        }
                                    }
                                }
                                VmSectionCard(
                                    title = tr("ملف وإدارة", "File & Info"),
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
                                            enabled = onDraftChange != null,
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.CODEC }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("حفظ الطبقة", "Save Layer"),
                                            icon = VmIcons.Save,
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
                                            label = if (layer.isPinned) tr("مثبّت ✓", "Pinned ✓") else tr("تثبيت", "Pin"),
                                            icon = if (layer.isPinned) VmIcons.Lock else VmIcons.Unlock,
                                            active = layer.isPinned,
                                            tag = "fx_pin_switch",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onUpdateLayer(layer.copy(isPinned = !layer.isPinned)) }
                                        )
                                        VmInspectorToolCard(
                                            label = tr("معلومات", "Info"),
                                            icon = VmIcons.Info,
                                            tag = "fx_row_info",
                                            modifier = Modifier.weight(1f),
                                            onClick = { page = FxPanelPage.INFO }
                                        )
                                    }
                                }
                                DarkInspectorRow(
                                    label = tr("حذف طبقة التأثير", "Delete FX Layer"),
                                    icon = VmIcons.Delete,
                                    danger = true,
                                    onClick = { onDeleteLayer(layer.id) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            } else {
            when (page) {
                FxPanelPage.TABS -> Unit
                FxPanelPage.SETTINGS -> {
                    val specs = remember(fx) { EffectLayerSpecs.paramSpecsFor(fx) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = fx.localizedLabel(isArabic),
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkInspectorPalette.Teal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        specs.forEach { spec ->
                            val cur = EffectLayerSpecs.resolveParam(layer, spec.key, spec.defaultValue)
                            val steps = if (spec.step > 0f) {
                                (((spec.max - spec.min) / spec.step).toInt() - 1).coerceAtLeast(0)
                            } else 0
                            DarkSliderRow(
                                label = if (isArabic) spec.labelAr else spec.labelEn,
                                value = cur.coerceIn(spec.min, spec.max),
                                valueRange = spec.min..spec.max,
                                steps = steps,
                                valueText = EffectLayerSpecs.formatParamValue(spec, cur),
                                onValueChange = { nextVal ->
                                    val cleanVal = if (spec.isInteger) kotlin.math.round(nextVal) else nextVal
                                    val nextParams = layer.effectParams.toMutableMap().apply {
                                        put(spec.key, cleanVal)
                                    }
                                    val nextStyle = when (spec.key) {
                                        EffectLayerSpecs.PARAM_INTENSITY -> layer.style.copy(effectIntensity = cleanVal)
                                        EffectLayerSpecs.PARAM_SCALE -> layer.style.copy(effectScale = cleanVal)
                                        EffectLayerSpecs.PARAM_SPEED -> layer.style.copy(effectSpeed = cleanVal)
                                        EffectLayerSpecs.PARAM_BLOCK_SIZE -> layer.style.copy(
                                            effectScale = ((cleanVal - 5f) / 15f).coerceIn(0f, 1f)
                                        )
                                        EffectLayerSpecs.PARAM_BLUR_RADIUS -> layer.style.copy(
                                            effectIntensity = ((cleanVal - 2f) / 28f).coerceIn(0.05f, 1f)
                                        )
                                        else -> layer.style
                                    }
                                    onUpdateLayer(layer.copy(effectParams = nextParams, style = nextStyle))
                                }
                            )
                        }
                        Text(
                            text = tr(
                                "تُحفظ الإعدادات لهذه الطبقة فقط وتُطبَّق لحظيًا في المعاينة والتصدير.",
                                "Stored per layer and synced live between preview and export."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkInspectorPalette.TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                            VmButton(
                                label = tr("إعادة الضبط الافتراضي", "Reset Parameters"),
                                icon = VmIcons.Replay,
                                variant = VmButtonVariant.Secondary,
                                compact = true,
                                onClick = {
                                    onUpdateLayer(layer.copy(effectParams = EffectLayerSpecs.defaultParamsFor(fx)))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                FxPanelPage.REPLACE -> {
                    var selectedCat by remember(layer.effectCategoryId) {
                        mutableStateOf(EffectLayerSpecs.categoryById(layer.effectCategoryId))
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        EffectLayerCategoryGridPickerDark(
                            selectedCategory = selectedCat,
                            activeEffect = fx,
                            onSelectCategory = { selectedCat = it },
                            onPickEffect = { nextCat, nextFx ->
                                val nextLabel = EffectLayerSpecs.formatTimelineLabel(
                                    layer.copy(effectCategoryId = nextCat.id),
                                    nextFx.localizedLabel(isArabic),
                                    isArabic
                                )
                                commitLayer(
                                    layer.copy(
                                        name = nextLabel,
                                        effectCategoryId = nextCat.id,
                                        effectParams = EffectLayerSpecs.defaultParamsFor(nextFx),
                                        style = layer.style.copy(visualEffect = nextFx)
                                    )
                                )
                                page = FxPanelPage.SETTINGS
                            }
                        )
                    }
                }
                FxPanelPage.ALPHA -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                        DarkSliderRow(
                            label = tr("شفافية طبقة التأثير", "FX Layer Opacity"),
                            value = layer.opacity.coerceIn(0.05f, 1f),
                            valueRange = 0.05f..1f,
                            valueText = "${(layer.opacity * 100).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(opacity = it)) }
                        )
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { preset ->
                            DarkRadioOptionRow(
                                label = "${(preset * 100).toInt()}%",
                                selected = kotlin.math.abs(layer.opacity - preset) < 0.04f,
                                onClick = { onUpdateLayer(layer.copy(opacity = preset)) }
                            )
                        }
                    }
                }
                FxPanelPage.IN_ANIM -> {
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
                FxPanelPage.EXPRESSION -> {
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
                FxPanelPage.OUT_ANIM -> {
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
                FxPanelPage.CURVE -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        AnimationEasing.entries.forEach { ease ->
                            val lbl = when (ease) {
                                AnimationEasing.LINEAR -> tr("خطي ثابت (Linear)", "Linear")
                                AnimationEasing.EASE_IN_OUT -> tr("ناعم دخول وخروج", "Ease In/Out")
                                AnimationEasing.EASE_OUT_BACK -> tr("ارتداد مرن", "Ease Out Back")
                            }
                            DarkRadioOptionRow(
                                label = lbl,
                                selected = layer.easing == ease,
                                onClick = { commitLayer(layer.copy(easing = ease)) }
                            )
                        }
                    }
                }
                FxPanelPage.TRIM_SPLIT -> {
                    val totalDur = draft.outputDurationMs.coerceAtLeast(1000L)
                    val trimmedLeft = trimLayerLeftOfPlayhead(layer, currentTimelineMs, totalDur)
                    val trimmedRight = trimLayerRightOfPlayhead(layer, currentTimelineMs, totalDur)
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
                FxPanelPage.SLIP -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        DarkSlipPad(
                            startMs = layer.startMs,
                            endMs = layer.endMs,
                            locked = layer.locked,
                            showSourceToggle = false,
                            onSlipWindow = { delta -> onSlipWindow(layer, delta) },
                            onSlipSource = {}
                        )
                    }
                }
                FxPanelPage.SHAPE -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayerMaskShape.entries.forEach { s ->
                                DarkPillChip(
                                    label = shapeLabel(s, isArabic),
                                    selected = layer.effectShape == s,
                                    onClick = { onUpdateLayer(layer.copy(effectShape = s)) }
                                )
                            }
                        }
                        DarkSliderRow(
                            label = tr("نعومة الحواف (Feather)", "Edge Feather"),
                            value = layer.crop.feather.coerceIn(0f, 0.5f),
                            valueRange = 0f..0.5f,
                            valueText = "${(layer.crop.feather * 200).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(crop = layer.crop.copy(feather = it))) }
                        )
                    }
                }
                FxPanelPage.TRACKING -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr(
                                "حرّك المربع فوق الهدف ثم أضف نقطة تتبع في كل لحظة زمنية ليتبع التأثير الحركة تلقائيًا.",
                                "Move the box over the subject and add tracking keyframes along the timeline."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkInspectorPalette.TextSecondary
                        )
                        VmButton(
                            label = tr("إضافة نقطة تتبع هنا", "Add Tracking Point Here"),
                            icon = VmIcons.FitScreen,
                            variant = VmButtonVariant.Primary,
                            compact = true,
                            onClick = {
                                commitLayer(
                                    upsertLayerKeyframe(
                                        layer = layer,
                                        timelineMs = currentTimelineMs,
                                        offsetX = 0f,
                                        offsetY = 0f,
                                        scale = 1f,
                                        rotation = 0f,
                                        opacity = 1f
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        layer.keyframes.forEach { kf ->
                            val globalMs = layer.startMs + kf.timeMs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(VmRadius.sm))
                                    .background(DarkInspectorPalette.Surface)
                                    .clickable { onSeekTimeline(globalMs) }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDuration(globalMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkInspectorPalette.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { commitLayer(removeLayerKeyframeById(layer, kf.id)) }) {
                                    Icon(
                                        VmIcons.Delete,
                                        contentDescription = tr("حذف النقطة", "Remove point"),
                                        tint = DarkInspectorPalette.Danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                FxPanelPage.TRANSFORM -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                        DarkSliderRow(
                            label = tr("العرض", "Width"),
                            value = layer.effectWidthFraction,
                            valueRange = 0.12f..1.0f,
                            valueText = "${(layer.effectWidthFraction * 100).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(effectWidthFraction = it)) }
                        )
                        DarkSliderRow(
                            label = tr("الارتفاع", "Height"),
                            value = layer.effectHeightFraction,
                            valueRange = 0.12f..1.0f,
                            valueText = "${(layer.effectHeightFraction * 100).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(effectHeightFraction = it)) }
                        )
                        DarkSliderRow(
                            label = tr("الحجم", "Scale"),
                            value = layer.scale,
                            valueRange = 0.25f..3.5f,
                            valueText = String.format(Locale.US, "%.2f×", layer.scale),
                            onValueChange = { onUpdateLayer(layer.copy(scale = it)) }
                        )
                        DarkSliderRow(
                            label = tr("التدوير", "Rotation"),
                            value = layer.rotation,
                            valueRange = -180f..180f,
                            valueText = "${layer.rotation.toInt()}°",
                            onValueChange = { onUpdateLayer(layer.copy(rotation = it)) }
                        )
                        DarkSliderRow(
                            label = tr("أفقي (X)", "Position X"),
                            value = layer.x,
                            valueRange = 0.05f..0.95f,
                            valueText = "${(layer.x * 100).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(x = it)) }
                        )
                        DarkSliderRow(
                            label = tr("رأسي (Y)", "Position Y"),
                            value = layer.y,
                            valueRange = 0.05f..0.95f,
                            valueText = "${(layer.y * 100).toInt()}%",
                            onValueChange = { onUpdateLayer(layer.copy(y = it)) }
                        )
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            VmButton(
                                label = tr("إعادة ضبط الإطار", "Reset Transform"),
                                icon = VmIcons.Replay,
                                variant = VmButtonVariant.Secondary,
                                compact = true,
                                onClick = {
                                    onUpdateLayer(
                                        layer.copy(
                                            x = 0.5f, y = 0.5f, scale = 1f, rotation = 0f,
                                            effectWidthFraction = 0.44f, effectHeightFraction = 0.40f
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                FxPanelPage.CODEC -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        ExportCodec.entries.forEach { codec ->
                            DarkRadioOptionRow(
                                label = if (codec == ExportCodec.H264) "H.264 (AVC)" else "H.265 (HEVC)",
                                selected = draft.exportCodec == codec,
                                onClick = { onDraftChange?.invoke(draft.copy(exportCodec = codec)) }
                            )
                        }
                    }
                }
                FxPanelPage.INFO -> {
                    val osMeta = remember(fx) { OpenSourceEffectsCatalog.find(fx) }
                    Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp)) {
                        val rows = listOf(
                            tr("التأثير", "Effect") to fx.localizedLabel(isArabic),
                            tr("التصنيف", "Category") to if (isArabic) category.labelAr else category.labelEn,
                            tr("المدة", "Duration") to "${formatDuration(layer.startMs)} → ${formatDuration(layer.endMs)}",
                            tr("الشكل", "Shape") to shapeLabel(layer.effectShape, isArabic),
                            tr("الموضع", "Position") to "${(layer.x * 100).toInt()}%, ${(layer.y * 100).toInt()}%",
                            tr("التدوير", "Rotation") to "${layer.rotation.toInt()}°",
                            tr("الشفافية", "Opacity") to "${(layer.opacity * 100).toInt()}%",
                            tr("المحرك", "Engine") to (osMeta?.let { "${it.sourceRepo} (${it.license})" } ?: "VideoMix OpenGL ES 2.0")
                        )
                        rows.forEach { (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = DarkInspectorPalette.TextSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = DarkInspectorPalette.TextPrimary)
                            }
                            HorizontalDivider(color = DarkInspectorPalette.DividerSubtle)
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EffectLayerCategoryGridPickerDark(
    selectedCategory: EffectCategorySpec,
    activeEffect: EditorEffect,
    onSelectCategory: (EffectCategorySpec) -> Unit,
    onPickEffect: (EffectCategorySpec, EditorEffect) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(0.46f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(EffectLayerSpecs.categories, key = { it.id }) { cat ->
                val selected = cat.id == selectedCategory.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(if (selected) DarkInspectorPalette.SurfaceRaised else Color.Transparent)
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.linearGradient(listOf(Color(cat.accentStartHex), Color(cat.accentEndHex))))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) cat.labelAr else cat.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = DarkInspectorPalette.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        VerticalDivider(color = DarkInspectorPalette.Divider)
        LazyColumn(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxSize()
                .padding(8.dp)
        ) {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    maxItemsInEachRow = 2
                ) {
                    selectedCategory.effects.forEach { fx ->
                        val isCurrent = fx == activeEffect
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 68.dp)
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(if (isCurrent) DarkInspectorPalette.AccentSoft else DarkInspectorPalette.Surface)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) DarkInspectorPalette.Accent else DarkInspectorPalette.Divider,
                                    shape = RoundedCornerShape(VmRadius.sm)
                                )
                                .clickable { onPickEffect(selectedCategory, fx) }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = VmIcons.MagicFx,
                                contentDescription = null,
                                tint = if (isCurrent) DarkInspectorPalette.Accent else DarkInspectorPalette.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = fx.localizedLabel(isArabic),
                                fontSize = 10.sp,
                                color = DarkInspectorPalette.TextPrimary,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shapeLabel(shape: LayerMaskShape, isArabic: Boolean): String = when (shape) {
    LayerMaskShape.RECTANGLE -> if (isArabic) "مستطيل" else "Rectangle"
    LayerMaskShape.ROUNDED -> if (isArabic) "مستدير" else "Rounded"
    LayerMaskShape.CIRCLE -> if (isArabic) "دائرة" else "Circle"
    LayerMaskShape.OVAL -> if (isArabic) "بيضاوي" else "Oval"
    LayerMaskShape.HEART -> if (isArabic) "قلب" else "Heart"
    LayerMaskShape.STAR -> if (isArabic) "نجمة" else "Star"
    LayerMaskShape.DIAMOND -> if (isArabic) "معين" else "Diamond"
    LayerMaskShape.TRIANGLE -> if (isArabic) "مثلث" else "Triangle"
}
