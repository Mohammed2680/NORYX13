package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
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

/**
 * 100% original VideoMix 4-Tab Clip Inspector matching the unified app Design System.
 * Replaces the legacy single vertical scrolling list with:
 * - Fixed Quick Action Bar (Done, Replace, Trim/Split, Slip/Fine Trim, Delete)
 * - 4 Segmented Tabs (Transform & Motion, Color & FX, Audio & AI, Manage & File)
 * - Crisp 2-column Bento tool cards inside each tab with independent vertical scrolling.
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
    val vmColors = VideoMixTheme.colors
    var activeTab by remember { mutableStateOf(EditorInspectorTab.TRANSFORM_MOTION) }

    val replaceAction = quickActions.firstOrNull { it.id == "replace" }
    val splitAction = quickActions.firstOrNull { it.id == "split" }
    val trimAction = quickActions.firstOrNull { it.id == "trim" }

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
            // Clean header: Back arrow at start, clip/detail title, Delete or Done pill at end
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = VmSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = if (!showToolGrid && onToggleGrid != null) onToggleGrid else onBack,
                    modifier = Modifier.testTag("landscape_inspector_back")
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = DarkInspectorPalette.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DarkInspectorPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showToolGrid && onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("landscape_inspector_delete")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DarkInspectorPalette.DangerSoft)
                                .border(
                                    width = 1.dp,
                                    color = DarkInspectorPalette.Danger.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = VmIcons.Delete,
                                contentDescription = tr("حذف", "Delete"),
                                tint = DarkInspectorPalette.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else if (onToggleGrid != null && !showToolGrid) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("landscape_inspector_done")
                    ) {
                        Icon(
                            imageVector = VmIcons.Check,
                            contentDescription = tr("تم", "Done"),
                            tint = vmColors.accentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = DarkInspectorPalette.Divider)

            // Fixed Quick Action Bar pinned at top of inspector
            if (showToolGrid && (quickActions.isNotEmpty() || onDelete != null)) {
                VmInspectorFixedQuickBar(
                    onDone = onBack,
                    onReplace = replaceAction?.takeIf { it.enabled }?.onClick,
                    onTrimSplit = splitAction?.takeIf { it.enabled }?.onClick,
                    onSlip = trimAction?.takeIf { it.enabled }?.onClick,
                    onDelete = onDelete,
                    showStateRow = false
                )
            }

            if (showToolGrid) {
                VmInspectorTabBar(
                    selectedTab = activeTab,
                    onSelectTab = { activeTab = it }
                )

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "clip_inspector_tab_content"
                ) { tab ->
                    val tabTools = remember(tools, tab) { tools.filter { it.tab == tab } }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = VmSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        if (tabTools.isEmpty()) {
                            Text(
                                text = tr("لا توجد أدوات إضافية في هذا القسم لهذا المقطع.", "No additional tools in this tab for this clip."),
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkInspectorPalette.TextSecondary,
                                modifier = Modifier.padding(horizontal = VmSpacing.md, vertical = VmSpacing.sm)
                            )
                        } else {
                            tabTools.chunked(2).forEach { pair ->
                                VmInspectorGridRow {
                                    pair.forEach { tool ->
                                        VmInspectorToolCard(
                                            label = tool.label,
                                            icon = tool.icon,
                                            active = tool.active || tool.toggleChecked == true,
                                            enabled = tool.enabled,
                                            accent = if (tool.tab == EditorInspectorTab.COLOR_FX || tool.tab == EditorInspectorTab.AUDIO_AI) {
                                                vmColors.accentTeal
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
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
                        Spacer(modifier = Modifier.height(VmSpacing.sm))
                    }
                }
            } else {
                // Scrollable contextual detail panel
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
