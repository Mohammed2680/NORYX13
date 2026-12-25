package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic

data class LandscapeToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val toggleChecked: Boolean? = null,
    val onToggleChange: ((Boolean) -> Unit)? = null,
    val valueText: String? = null,
    val hasSubpage: Boolean = true,
    val badgeDot: Boolean = false,
    val tab: EditorInspectorTab = EditorInspectorTab.TRANSFORM_MOTION,
    val onClick: () -> Unit
)

/**
 * KineMaster-faithful vertical right-side tool inspector for VideoMix main clip items.
 * - Fixed slim header: `<` back button (physical left) & Delete trash button (physical right)
 * - Quick 3-action strip directly under header: Replace | Trim/Split | Fine Trim
 * - Pure vertical scrollable list of single-row tools (icon left, label right, switch or `>` chevron)
 * - Tapping any tool opens its settings inside the same panel; `<` returns immediately to the list.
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
    val mappedQuickActions = remember(quickActions, isArabic) {
        val ordered = if (isArabic) quickActions.reversed() else quickActions
        ordered.map { item ->
            KmQuickActionSpec(
                id = item.id,
                label = item.label,
                icon = item.icon,
                enabled = item.enabled,
                active = item.active,
                badgeDot = item.badgeDot,
                tag = "inspector_quick_${item.id}",
                onClick = item.onClick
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
            KmInspectorHeader(
                title = if (showToolGrid) null else title,
                onBack = if (!showToolGrid && onToggleGrid != null) onToggleGrid else onBack,
                backTag = "landscape_inspector_back",
                onDelete = if (showToolGrid) onDelete else null,
                deleteTag = "landscape_inspector_delete"
            )

            if (showToolGrid) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (mappedQuickActions.isNotEmpty()) {
                        KmQuickActionBar(actions = mappedQuickActions)
                    }

                    tools.forEach { tool ->
                        KmToolListRow(
                            label = tool.label,
                            icon = tool.icon,
                            enabled = tool.enabled,
                            active = tool.active || tool.toggleChecked == true,
                            valueText = tool.valueText,
                            showChevron = tool.hasSubpage,
                            checked = tool.toggleChecked,
                            onCheckedChange = tool.onToggleChange,
                            tag = "landscape_tool_${tool.id}",
                            onClick = {
                                val toggleFn = tool.onToggleChange
                                val curToggle = tool.toggleChecked
                                if (toggleFn != null && curToggle != null && !tool.hasSubpage) {
                                    toggleFn(!curToggle)
                                } else {
                                    tool.onClick()
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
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
