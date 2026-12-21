package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.EditorPanel
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr

/**
 * Actions dispatched from Tier 2 (contextual tool strip) of the unified bottom toolbar.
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
 * Unified two-tier professional bottom editing toolbar containing all 12 VideoMix categories:
 * Clips, Audio, Text, Layers, Animation, Effects, Chroma Key (video layers only), Stickers,
 * Drawing, Transitions, Filters & Adjustments, and Background.
 *
 * Tier 2 adapts strictly to the currently selected element/layer. Every interactive item
 * enforces a 48.dp+ minimum touch target.
 */
@Composable
fun EditorBottomToolbar(
    selectedPanel: EditorPanel,
    actions: List<EditorToolbarAction>,
    enabled: Boolean,
    chromaKeyAvailable: Boolean,
    activeTargetLabel: String?,
    onSelectPanel: (EditorPanel) -> Unit,
    onAddLayerClick: (() -> Unit)? = null,
    onClearLayerSelection: (() -> Unit)? = null,
    allowedPanels: List<EditorPanel> = EditorPanel.entries,
    clearLabel: String? = null,
    compactSingleRow: Boolean = false,
    singleRowActions: List<EditorToolbarAction> = emptyList(),
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current

    if (compactSingleRow) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("portrait_compact_toolbar"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
                    .padding(bottom = 8.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VmSpacing.xs, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                ) {
                    if (onClearLayerSelection != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 48.dp)
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
                                .clickable(onClick = onClearLayerSelection)
                                .testTag("toolbar_clear_layer_selection"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = VmIcons.Back,
                                contentDescription = clearLabel ?: tr("رجوع", "Back"),
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(singleRowActions, key = { it.id }) { action ->
                            val isEnabled = enabled && action.enabled
                            val tint = when {
                                !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                action.active -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 56.dp)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(VmRadius.sm))
                                    .background(
                                        if (action.active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else Color.Transparent
                                    )
                                    .clickable(enabled = isEnabled, onClick = action.onClick)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("toolbar_action_${action.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.label,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium,
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(bottom = 12.dp)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Compact contextual target indicator so users always know which layer/clip tools apply to
            AnimatedVisibility(
                visible = !activeTargetLabel.isNullOrBlank(),
                enter = fadeIn(spring()) + expandVertically(spring()),
                exit = fadeOut(spring()) + shrinkVertically(spring())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = VmSpacing.sm, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(VmRadius.pill))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = activeTargetLabel.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onClearLayerSelection != null) {
                        Text(
                            text = clearLabel ?: tr("العودة للمقطع", "Main Clip"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(VmRadius.pill))
                                .clickable(onClick = onClearLayerSelection)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("toolbar_clear_layer_selection")
                        )
                    }
                }
            }

            // Tier 2: Context-sensitive Tool Action Strip
            AnimatedVisibility(
                visible = actions.isNotEmpty(),
                enter = fadeIn(spring()) + expandVertically(spring()),
                exit = fadeOut(spring()) + shrinkVertically(spring())
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                action.active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }

            // Tier 1: Prominent +Layer button + 12 Unified Editing Categories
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
                            .widthIn(min = 56.dp)
                            .heightIn(min = 56.dp)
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

                val visiblePanels = allowedPanels
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = VmSpacing.xs, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(visiblePanels, key = { it.name }) { panel ->
                        val isChromaRestricted = panel == EditorPanel.CHROMA_KEY && !chromaKeyAvailable
                        val isTabEnabled = enabled && !isChromaRestricted
                        val selected = panel == selectedPanel
                        val bgColor by animateColorAsState(
                            targetValue = if (selected && !isChromaRestricted) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                            } else Color.Transparent,
                            label = "panel_bg"
                        )
                        val tintColor by animateColorAsState(
                            targetValue = when {
                                !isTabEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
                                selected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "panel_tint"
                        )

                        Column(
                            modifier = Modifier
                                .widthIn(min = 66.dp)
                                .heightIn(min = 56.dp)
                                .alpha(if (isChromaRestricted) 0.5f else 1f)
                                .clip(RoundedCornerShape(VmRadius.md))
                                .background(bgColor)
                                .clickable(enabled = isTabEnabled) { onSelectPanel(panel) }
                                .padding(horizontal = VmSpacing.xs, vertical = 6.dp)
                                .testTag("panel_tab_${panel.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(3.dp)
                                    .width(if (selected && !isChromaRestricted) 22.dp else 0.dp)
                                    .clip(RoundedCornerShape(VmRadius.pill))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            if (selected && !isChromaRestricted) Spacer(modifier = Modifier.height(3.dp))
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
                                color = if (selected && !isChromaRestricted) MaterialTheme.colorScheme.onPrimaryContainer else tintColor,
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
