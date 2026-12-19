package com.example.videomix.ui.screens.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.videomix.domain.EditorPanel
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr

/**
 * Actions dispatched from Tier 2 (contextual tool strip) of the editor bottom toolbar.
 * Every action maps strictly to a working implementation inside FullEditorScreen.
 */
data class EditorToolbarAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Two-tier professional bottom editing toolbar:
 * - Tier 2 (top row): horizontally scrollable contextual tool actions for the selected category.
 * - Tier 1 (bottom row): horizontally scrollable 8 primary editing categories.
 * Every interactive item enforces a 48.dp+ minimum touch target.
 */
@Composable
fun EditorBottomToolbar(
    selectedPanel: EditorPanel,
    actions: List<EditorToolbarAction>,
    enabled: Boolean,
    onSelectPanel: (EditorPanel) -> Unit,
    onAddLayerClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Tier 2: Contextual Tool Action Strip
            if (actions.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentPadding = PaddingValues(horizontal = VmSpacing.sm, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(actions, key = { it.id }) { action ->
                        val isEnabled = enabled && action.enabled
                        val containerColor = when {
                            action.active -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val contentColor = when {
                            !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            action.active -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val borderColor = when {
                            action.active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(containerColor)
                                .border(1.dp, borderColor, RoundedCornerShape(VmRadius.sm))
                                .clickable(enabled = isEnabled, onClick = action.onClick)
                                .padding(horizontal = VmSpacing.sm, vertical = 8.dp)
                                .testTag("toolbar_action_${action.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }

            // Tier 1: Prominent +Layer button + 8 Primary Editing Categories Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onAddLayerClick != null) {
                    Column(
                        modifier = Modifier
                            .padding(start = VmSpacing.xs, top = 4.dp, bottom = 4.dp)
                            .widthIn(min = 58.dp)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(enabled = enabled, onClick = onAddLayerClick)
                            .padding(horizontal = VmSpacing.xs, vertical = 6.dp)
                            .testTag("toolbar_add_layer_button"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Add,
                            contentDescription = tr("إضافة طبقة", "Add Layer"),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr("طبقة", "Layer"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = VmSpacing.xs, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(EditorPanel.entries, key = { it.name }) { panel ->
                    val selected = panel == selectedPanel
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
                        label = "panel_bg"
                    )
                    val tintColor by animateColorAsState(
                        targetValue = when {
                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "panel_tint"
                    )

                    Column(
                        modifier = Modifier
                            .widthIn(min = 66.dp)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(bgColor)
                            .clickable(enabled = enabled) { onSelectPanel(panel) }
                            .padding(horizontal = VmSpacing.xs, vertical = 6.dp)
                            .testTag("panel_tab_${panel.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(if (selected) 20.dp else 0.dp)
                                .clip(RoundedCornerShape(VmRadius.pill))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        if (selected) Spacer(modifier = Modifier.height(3.dp))
                        Icon(
                            imageVector = VmIcons.forPanel(panel),
                            contentDescription = panel.localizedLabel(isArabic),
                            tint = tintColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = panel.localizedLabel(isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else tintColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
        }
    }
}
