package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val onClick: () -> Unit
)

/**
 * Clean KineMaster-style Landscape side inspector matching the reference screenshot:
 * - Header: Back arrow (`<`) at start, Delete icon (Trash) at end.
 * - Optional 3-item quick action bar right under the header (Replace / Trim-Split / Fine Trim).
 * - Scrollable single-column list of crisp icon + label + chevron rows (subtle accent bar on active row).
 * - Detail view opens in-place inside the same container with Back returning to the list.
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
    val activeIndicator = vmColors.accentRose

    val panelBg = Color(0xFF131418)
    val textPrimary = Color(0xFFF5F6FA)
    val textSecondary = Color(0xFFA2A7B3)
    val hairline = Color.White.copy(alpha = 0.12f)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("landscape_side_inspector"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = panelBg,
        contentColor = textPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean header: Back arrow at start, optional detail title, Delete icon at end
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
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
                        tint = textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (showToolGrid) "" else title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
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
                                .background(DarkInspectorPalette.AccentSoft)
                                .border(
                                    width = 1.dp,
                                    color = DarkInspectorPalette.Accent.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = VmIcons.Delete,
                                contentDescription = tr("حذف", "Delete"),
                                tint = DarkInspectorPalette.Accent,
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
                            tint = activeIndicator,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = hairline)

            if (showToolGrid) {
                // Top 3 quick action buttons (Replace / Trim-Split / Fine Trim)
                if (quickActions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = VmSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickActions.forEach { action ->
                            val tint = when {
                                !action.enabled -> textSecondary.copy(alpha = 0.4f)
                                action.active -> activeIndicator
                                else -> textPrimary
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .alpha(if (action.enabled) 1f else 0.5f)
                                    .clickable(enabled = action.enabled, onClick = action.onClick)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("landscape_tool_${action.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium,
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = hairline)
                }

                // Scrollable single-column icon + label + chevron list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(tools, key = { it.id }) { tool ->
                        val tint = when {
                            !tool.enabled -> textSecondary.copy(alpha = 0.4f)
                            else -> textPrimary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .alpha(if (tool.enabled) 1f else 0.48f)
                                .clickable(enabled = tool.enabled, onClick = tool.onClick)
                                .padding(end = VmSpacing.sm)
                                .testTag("landscape_tool_${tool.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .background(if (tool.active) activeIndicator else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(VmSpacing.sm))
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = if (tool.active) activeIndicator else textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(VmSpacing.sm))
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (tool.active) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (tool.toggleChecked != null && tool.onToggleChange != null) {
                                androidx.compose.material3.Switch(
                                    checked = tool.toggleChecked,
                                    onCheckedChange = tool.onToggleChange,
                                    enabled = tool.enabled,
                                    colors = androidx.compose.material3.SwitchDefaults.colors(
                                        checkedTrackColor = activeIndicator,
                                        checkedThumbColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("landscape_switch_${tool.id}")
                                )
                            } else {
                                Icon(
                                    imageVector = VmIcons.ChevronEnd,
                                    contentDescription = null,
                                    tint = textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.padding(start = VmSpacing.md)
                        )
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
