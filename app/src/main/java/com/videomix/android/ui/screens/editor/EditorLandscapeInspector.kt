package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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

data class LandscapeToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val onClick: () -> Unit
)

/**
 * KineMaster-style scrollable side inspector panel exclusively for Landscape mode.
 * Replaces the full-width bottom toolbar so opening any editing tool NEVER hides,
 * covers, or pushes the video preview off-screen.
 */
@Composable
fun EditorLandscapeInspector(
    title: String,
    showToolGrid: Boolean,
    tools: List<LandscapeToolItem>,
    onBack: () -> Unit,
    onToggleGrid: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    detailContent: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("landscape_side_inspector"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact sticky inspector header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = VmSpacing.xxs, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = if (!showToolGrid && onToggleGrid != null) onToggleGrid else onBack,
                    modifier = Modifier.testTag("landscape_inspector_back")
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onToggleGrid != null && !showToolGrid) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("landscape_inspector_done")
                    ) {
                        Icon(
                            imageVector = VmIcons.Check,
                            contentDescription = tr("تم", "Done"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (showToolGrid) {
                // Scrollable 3-column KineMaster-style tool grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(VmSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                ) {
                    items(tools, key = { it.id }) { tool ->
                        val bg = if (tool.active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val tint = when {
                            !tool.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                            tool.active -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val borderCol = if (tool.active) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .alpha(if (tool.enabled) 1f else 0.55f)
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(bg)
                                .border(1.dp, borderCol, RoundedCornerShape(VmRadius.sm))
                                .clickable(enabled = tool.enabled, onClick = tool.onClick)
                                .padding(horizontal = 3.dp, vertical = 6.dp)
                                .testTag("landscape_tool_${tool.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(2.dp))
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp
                                ),
                                fontWeight = if (tool.active) FontWeight.Bold else FontWeight.Medium,
                                color = if (tool.active) MaterialTheme.colorScheme.onPrimaryContainer else tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Scrollable contextual detail panel (Audio / Text / FX / Chroma / Layer etc.)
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
