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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.l10n.trSync
import com.videomix.android.ui.theme.VideoMixTheme

data class LandscapeToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val toggleChecked: Boolean? = null,
    val onToggleChange: ((Boolean) -> Unit)? = null,
    val tab: EditorInspectorTab = EditorInspectorTab.TRANSFORM_MOTION,
    val onClick: () -> Unit
)

private enum class ClipInspectorCategory {
    TIMING,
    TRANSFORM,
    COLOR_FX,
    AUDIO,
    PROJECT
}

private val TIMING_TOOL_IDS = setOf("speed", "curve", "reverse", "freeze", "transitions")
private val TRANSFORM_TOOL_IDS = setOf("pan_zoom", "rotate_mirror", "motion")

/**
 * Redesigned single-header studio clip inspector for VideoMix.
 * Eliminates the old stacked Header + QuickBar + giant TabBox chrome, reclaiming ~95dp
 * vertically in Landscape so full Bento tool cards remain completely legible and tappable.
 */
@Composable
fun EditorLandscapeInspector(
    title: String,
    showToolGrid: Boolean,
    tools: List<LandscapeToolItem>,
    onBack: () -> Unit,
    quickActions: List<LandscapeToolItem> = emptyList(),
    onDelete: (() -> Unit)? = null,
    onToggleGrid: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    detailContent: @Composable () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val hasAudioTools = remember(tools) { tools.any { it.tab == EditorInspectorTab.AUDIO_AI } }
    var activeCategory by remember { mutableStateOf(ClipInspectorCategory.TIMING) }
    val safeCategory = if (activeCategory == ClipInspectorCategory.AUDIO && !hasAudioTools) {
        ClipInspectorCategory.TIMING
    } else {
        activeCategory
    }

    val replaceAction = quickActions.firstOrNull { it.id == "replace" }
    val splitAction = quickActions.firstOrNull { it.id == "split" }
    val trimAction = quickActions.firstOrNull { it.id == "trim" }

    val headerActions = remember(showToolGrid, replaceAction, splitAction, trimAction, onToggleGrid, onBack, isArabic) {
        if (showToolGrid) {
            buildList {
                replaceAction?.let {
                    add(
                        VmHeaderAction(
                            id = "replace",
                            icon = VmIcons.Swap,
                            label = it.label,
                            enabled = it.enabled,
                            tag = "inspector_quick_replace",
                            onClick = it.onClick
                        )
                    )
                }
                splitAction?.let {
                    add(
                        VmHeaderAction(
                            id = "split",
                            icon = VmIcons.Cut,
                            label = it.label,
                            enabled = it.enabled,
                            active = it.active,
                            accent = vmColors.accentTeal,
                            tag = "inspector_quick_trim",
                            onClick = it.onClick
                        )
                    )
                }
                trimAction?.let {
                    add(
                        VmHeaderAction(
                            id = "trim",
                            icon = VmIcons.Crop,
                            label = it.label,
                            enabled = it.enabled,
                            active = it.active,
                            accent = vmColors.accentPrimary,
                            tag = "inspector_quick_slip",
                            onClick = it.onClick
                        )
                    )
                }
            }
        } else if (onToggleGrid != null) {
            listOf(
                VmHeaderAction(
                    id = "done",
                    icon = VmIcons.Check,
                    label = trSync(isArabic, "تم", "Done"),
                    active = true,
                    accent = vmColors.accentTeal,
                    tag = "landscape_inspector_done",
                    onClick = onBack
                )
            )
        } else {
            emptyList()
        }
    }

    val categories = remember(hasAudioTools, isArabic, vmColors) {
        buildList {
            add(
                VmCategoryPillItem(
                    key = ClipInspectorCategory.TIMING,
                    label = trSync(isArabic, "قص وتوقيت", "Timing"),
                    icon = VmIcons.Cut,
                    accent = vmColors.accentTeal,
                    tag = "inspector_tab_timing"
                )
            )
            add(
                VmCategoryPillItem(
                    key = ClipInspectorCategory.TRANSFORM,
                    label = trSync(isArabic, "تحويل وحركة", "Motion"),
                    icon = VmIcons.Crop,
                    accent = vmColors.accentPrimary,
                    tag = "inspector_tab_transform_motion"
                )
            )
            add(
                VmCategoryPillItem(
                    key = ClipInspectorCategory.COLOR_FX,
                    label = trSync(isArabic, "لون وتأثيرات", "Color & FX"),
                    icon = VmIcons.MagicFx,
                    accent = vmColors.accentAmber,
                    tag = "inspector_tab_color_fx"
                )
            )
            if (hasAudioTools) {
                add(
                    VmCategoryPillItem(
                        key = ClipInspectorCategory.AUDIO,
                        label = trSync(isArabic, "الصوت", "Audio"),
                        icon = VmIcons.AudioWave,
                        accent = vmColors.accentTeal,
                        tag = "inspector_tab_audio_ai"
                    )
                )
            }
            add(
                VmCategoryPillItem(
                    key = ClipInspectorCategory.PROJECT,
                    label = trSync(isArabic, "المقطع", "Clip"),
                    icon = VmIcons.Folder,
                    accent = vmColors.accentPrimary,
                    tag = "inspector_tab_manage_file"
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("landscape_side_inspector"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            VmUnifiedPanelHeader(
                title = title,
                onBack = if (!showToolGrid && onToggleGrid != null) onToggleGrid else onBack,
                backTag = "landscape_inspector_back",
                accentDot = if (showToolGrid) vmColors.accentTeal else vmColors.accentPrimary,
                actions = headerActions,
                onDelete = if (showToolGrid) onDelete else null,
                deleteTag = "landscape_inspector_delete"
            )

            if (showToolGrid) {
                VmCategoryPillStrip(
                    items = categories,
                    selectedKey = safeCategory,
                    onSelect = { activeCategory = it }
                )

                AnimatedContent(
                    targetState = safeCategory,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "clip_inspector_category_content"
                ) { cat ->
                    val catTools = remember(tools, cat) {
                        when (cat) {
                            ClipInspectorCategory.TIMING -> tools.filter { it.id in TIMING_TOOL_IDS }
                            ClipInspectorCategory.TRANSFORM -> tools.filter {
                                it.id in TRANSFORM_TOOL_IDS ||
                                    (it.tab == EditorInspectorTab.TRANSFORM_MOTION && it.id !in TIMING_TOOL_IDS)
                            }
                            ClipInspectorCategory.COLOR_FX -> tools.filter { it.tab == EditorInspectorTab.COLOR_FX }
                            ClipInspectorCategory.AUDIO -> tools.filter { it.tab == EditorInspectorTab.AUDIO_AI }
                            ClipInspectorCategory.PROJECT -> tools.filter { it.tab == EditorInspectorTab.MANAGE_FILE }
                        }
                    }
                    val sectionMeta = when (cat) {
                        ClipInspectorCategory.TIMING -> Triple(tr("القص والسرعة والتوقيت", "Trim, Speed & Timing"), VmIcons.Speed, vmColors.accentTeal)
                        ClipInspectorCategory.TRANSFORM -> Triple(tr("الإطار والتحريك", "Framing & Motion"), VmIcons.Crop, vmColors.accentPrimary)
                        ClipInspectorCategory.COLOR_FX -> Triple(tr("الألوان والتأثيرات البصرية", "Color & Visual FX"), VmIcons.MagicFx, vmColors.accentAmber)
                        ClipInspectorCategory.AUDIO -> Triple(tr("الصوت الأصلي للمقطع", "Original Clip Audio"), VmIcons.AudioWave, vmColors.accentTeal)
                        ClipInspectorCategory.PROJECT -> Triple(tr("إدارة المقطع والملف", "Clip & File Actions"), VmIcons.Folder, vmColors.accentPrimary)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = VmSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        if (catTools.isEmpty()) {
                            Text(
                                text = tr(
                                    "لا توجد أدوات إضافية في هذا القسم لهذا المقطع.",
                                    "No additional tools in this section for this clip."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkInspectorPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = VmSpacing.md, vertical = VmSpacing.sm)
                            )
                        } else {
                            VmSectionCard(
                                title = sectionMeta.first,
                                icon = sectionMeta.second,
                                accent = sectionMeta.third
                            ) {
                                catTools.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                    ) {
                                        pair.forEach { tool ->
                                            VmInspectorToolCard(
                                                label = tool.label,
                                                icon = tool.icon,
                                                active = tool.active || tool.toggleChecked == true,
                                                enabled = tool.enabled,
                                                accent = sectionMeta.third,
                                                tag = "landscape_tool_${tool.id}",
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    val toggleFn = tool.onToggleChange
                                                    val curToggle = tool.toggleChecked
                                                    if (toggleFn != null && curToggle != null && !tool.active) {
                                                        toggleFn(!curToggle)
                                                    }
                                                    tool.onClick()
                                                }
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs)
                ) {
                    detailContent()
                }
            }
        }
    }
}
