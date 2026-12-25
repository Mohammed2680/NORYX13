package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

/**
 * The 4 unified tabs across VideoMix's original Layer, FX Layer, and Main Clip inspectors.
 */
enum class EditorInspectorTab {
    TRANSFORM_MOTION,
    COLOR_FX,
    AUDIO_AI,
    MANAGE_FILE
}

@Composable
fun EditorInspectorTab.label(): String = when (this) {
    EditorInspectorTab.TRANSFORM_MOTION -> tr("حركة", "Motion")
    EditorInspectorTab.COLOR_FX -> tr("تأثيرات", "FX")
    EditorInspectorTab.AUDIO_AI -> tr("صوت AI", "Audio")
    EditorInspectorTab.MANAGE_FILE -> tr("إدارة", "File")
}

@Composable
fun EditorInspectorTab.fullLabel(): String = when (this) {
    EditorInspectorTab.TRANSFORM_MOTION -> tr("تحويل وحركة", "Transform & Motion")
    EditorInspectorTab.COLOR_FX -> tr("لون وتأثيرات (FX)", "Color & Effects")
    EditorInspectorTab.AUDIO_AI -> tr("صوت وذكاء اصطناعي", "Audio & AI")
    EditorInspectorTab.MANAGE_FILE -> tr("إدارة وملف", "Manage & File")
}

fun EditorInspectorTab.icon(): ImageVector = when (this) {
    EditorInspectorTab.TRANSFORM_MOTION -> VmIcons.Crop
    EditorInspectorTab.COLOR_FX -> VmIcons.MagicFx
    EditorInspectorTab.AUDIO_AI -> VmIcons.AudioWave
    EditorInspectorTab.MANAGE_FILE -> VmIcons.Folder
}

/**
 * Fixed two-tier Quick Action + State Strip pinned at the top of the VideoMix 4-tab inspector:
 * - Row 1: Done/Confirm, Replace, Trim/Split, Slip, Delete (Rose).
 * - Row 2: Layer/Clip State strip (Mute, Lock, Hide/Show, Bring Forward, Send Backward).
 */
@Composable
fun VmInspectorFixedQuickBar(
    onDone: () -> Unit,
    onReplace: (() -> Unit)?,
    onTrimSplit: (() -> Unit)?,
    onSlip: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    showStateRow: Boolean = true,
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    isLocked: Boolean = false,
    onToggleLock: (() -> Unit)? = null,
    isVisible: Boolean = true,
    onToggleVisible: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    trimSplitBadge: Boolean = false
) {
    val vmColors = VideoMixTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // Primary 5-action row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickStripButton(
                label = tr("تم", "Done"),
                icon = VmIcons.Check,
                tint = vmColors.accentTeal,
                bg = vmColors.accentTeal.copy(alpha = 0.14f),
                enabled = true,
                tag = "inspector_quick_done",
                modifier = Modifier.weight(1f),
                onClick = onDone
            )
            QuickStripButton(
                label = tr("استبدال", "Replace"),
                icon = VmIcons.Swap,
                tint = MaterialTheme.colorScheme.onSurface,
                enabled = onReplace != null,
                tag = "inspector_quick_replace",
                modifier = Modifier.weight(1f),
                onClick = { onReplace?.invoke() }
            )
            QuickStripButton(
                label = tr("قص", "Trim"),
                icon = VmIcons.Cut,
                tint = MaterialTheme.colorScheme.onSurface,
                badge = trimSplitBadge,
                enabled = onTrimSplit != null,
                tag = "inspector_quick_trim",
                modifier = Modifier.weight(1f),
                onClick = { onTrimSplit?.invoke() }
            )
            QuickStripButton(
                label = tr("انزلاق", "Slip"),
                icon = VmIcons.Drag,
                tint = MaterialTheme.colorScheme.onSurface,
                enabled = onSlip != null,
                tag = "inspector_quick_slip",
                modifier = Modifier.weight(1f),
                onClick = { onSlip?.invoke() }
            )
            QuickStripButton(
                label = tr("حذف", "Delete"),
                icon = VmIcons.Delete,
                tint = DarkInspectorPalette.Danger,
                bg = DarkInspectorPalette.DangerSoft,
                enabled = onDelete != null,
                tag = "inspector_quick_delete",
                modifier = Modifier.weight(1f),
                onClick = { onDelete?.invoke() }
            )
        }

        if (showStateRow && (onToggleMute != null || onToggleLock != null || onToggleVisible != null || onMoveUp != null || onMoveDown != null)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StateChipButton(
                    icon = if (isMuted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                    label = if (isMuted) tr("مكتوم", "Muted") else tr("صوت", "Sound"),
                    active = isMuted,
                    enabled = onToggleMute != null,
                    tag = "inspector_state_mute",
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleMute?.invoke() }
                )
                StateChipButton(
                    icon = if (isLocked) VmIcons.Lock else VmIcons.Unlock,
                    label = if (isLocked) tr("مقفل", "Locked") else tr("قفل", "Lock"),
                    active = isLocked,
                    enabled = onToggleLock != null,
                    tag = "inspector_state_lock",
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleLock?.invoke() }
                )
                StateChipButton(
                    icon = if (isVisible) VmIcons.Visible else VmIcons.Hidden,
                    label = if (isVisible) tr("إظهار", "Shown") else tr("مخفي", "Hidden"),
                    active = !isVisible,
                    enabled = onToggleVisible != null,
                    tag = "inspector_state_visibility",
                    modifier = Modifier.weight(1f),
                    onClick = { onToggleVisible?.invoke() }
                )
                StateChipButton(
                    icon = VmIcons.MoveUp,
                    label = tr("أعلى", "Up"),
                    active = false,
                    enabled = onMoveUp != null,
                    tag = "inspector_state_up",
                    modifier = Modifier.weight(1f),
                    onClick = { onMoveUp?.invoke() }
                )
                StateChipButton(
                    icon = VmIcons.MoveDown,
                    label = tr("أسفل", "Down"),
                    active = false,
                    enabled = onMoveDown != null,
                    tag = "inspector_state_down",
                    modifier = Modifier.weight(1f),
                    onClick = { onMoveDown?.invoke() }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun QuickStripButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    bg: Color = Color.Transparent,
    badge: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(if (enabled) bg else Color.Transparent)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            if (badge && enabled) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StateChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(VmRadius.xs))
            .background(if (active && enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Original 4-tab segmented bar matching VideoMix Design System.
 */
@Composable
fun VmInspectorTabBar(
    selectedTab: EditorInspectorTab,
    onSelectTab: (EditorInspectorTab) -> Unit,
    modifier: Modifier = Modifier,
    visibleTabs: List<EditorInspectorTab> = EditorInspectorTab.entries,
    labelOverride: (@Composable (EditorInspectorTab) -> String)? = null,
    iconOverride: ((EditorInspectorTab) -> ImageVector)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = VmSpacing.xs, vertical = 6.dp)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(VmRadius.md))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        visibleTabs.forEach { tab ->
            val selected = tab == selectedTab
            val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val tabText = labelOverride?.invoke(tab) ?: tab.label()
            val tabIcon = iconOverride?.invoke(tab) ?: tab.icon()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent
                    )
                    .then(
                        if (selected) Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(VmRadius.sm)
                        ) else Modifier
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .testTag("inspector_tab_${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = tabIcon,
                    contentDescription = tabText,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tabText,
                    fontSize = 9.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Tactile horizontal drag handle allowing users to resize the video preview stage
 * and timeline freely in both Portrait and Landscape editing modes.
 * Reserves a slim visual pill inside a full accessible touch target; double-tap resets.
 */
@Composable
fun VmWorkspaceResizeHandle(
    onDragDeltaPx: (Float) -> Unit,
    onReset: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 24.dp)
            .pointerInput(tag) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    if (dragAmount.isFinite()) onDragDeltaPx(dragAmount)
                }
            }
            .pointerInput(tag, "reset") {
                detectTapGestures(onDoubleTap = { onReset() })
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 4.dp)
                .clip(RoundedCornerShape(VmRadius.pill))
                .background(vmColors.accentTeal.copy(alpha = 0.55f))
        )
    }
}

/**
 * Inline compact icon action rendered inside [VmUnifiedPanelHeader].
 */
data class VmHeaderAction(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val active: Boolean = false,
    val danger: Boolean = false,
    val enabled: Boolean = true,
    val accent: Color? = null,
    val badge: Boolean = false,
    val tag: String = "",
    val onClick: () -> Unit
)

/**
 * Single sleek studio header replacing the old stacked Header + QuickBar + StateRow triple chrome.
 * Reclaims ~90–125dp of vertical height in Landscape while keeping every primary action one tap away
 * and maintaining full 48.dp accessible touch targets on every icon.
 */
@Composable
fun VmUnifiedPanelHeader(
    title: String,
    onBack: () -> Unit,
    backTag: String = "panel_back",
    subtitle: String? = null,
    accentDot: Color? = null,
    actions: List<VmHeaderAction> = emptyList(),
    onDelete: (() -> Unit)? = null,
    deleteTag: String = "panel_delete",
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onBack)
                    .testTag(backTag),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentDot ?: vmColors.accentTeal)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            actions.forEach { action ->
                val resolvedAccent = action.accent ?: if (action.danger) DarkInspectorPalette.Danger else MaterialTheme.colorScheme.primary
                val iconTint = when {
                    !action.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    action.danger -> DarkInspectorPalette.Danger
                    action.active -> resolvedAccent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val chipBg = when {
                    !action.enabled -> Color.Transparent
                    action.danger -> DarkInspectorPalette.DangerSoft
                    action.active -> resolvedAccent.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                }
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 48.dp)
                        .clickable(enabled = action.enabled, onClick = action.onClick)
                        .then(if (action.tag.isNotBlank()) Modifier.testTag(action.tag) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(chipBg)
                            .then(
                                if (action.active && action.enabled) Modifier.border(
                                    1.dp,
                                    resolvedAccent.copy(alpha = 0.6f),
                                    RoundedCornerShape(VmRadius.sm)
                                ) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                        if (action.badge && action.enabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(vmColors.accentTeal)
                            )
                        }
                    }
                }
            }

            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onDelete)
                        .testTag(deleteTag),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(DarkInspectorPalette.DangerSoft)
                            .border(
                                1.dp,
                                DarkInspectorPalette.Danger.copy(alpha = 0.55f),
                                RoundedCornerShape(VmRadius.sm)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Delete,
                            contentDescription = tr("حذف", "Delete"),
                            tint = DarkInspectorPalette.Danger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    }
}

/**
 * Item model for [VmCategoryPillStrip].
 */
data class VmCategoryPillItem<T>(
    val key: T,
    val label: String,
    val icon: ImageVector,
    val accent: Color? = null,
    val tag: String = ""
)

/**
 * Compact horizontally scrollable pill navigation strip used across ALL redesigned VideoMix panels.
 * Replaces bulky full-width multi-line tab boxes with airy single-row studio pills.
 */
@Composable
fun <T> VmCategoryPillStrip(
    items: List<VmCategoryPillItem<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
            .horizontalScroll(scrollState)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = item.key == selectedKey
            val accent = item.accent ?: vmColors.accentTeal
            val fg = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            val bg = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer
            val border = if (selected) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(item.key) }
                    .then(if (item.tag.isNotBlank()) Modifier.testTag(item.tag) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(VmRadius.pill))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
}

/**
 * Clean Midnight-Slate studio section container grouping related controls with a clear heading
 * and generous inner spacing — eliminating cramped nested boxes and visual clutter.
 */
@Composable
fun VmSectionCard(
    title: String,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = VmSpacing.xs)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                shape = RoundedCornerShape(VmRadius.md)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            trailing?.invoke()
        }
        content()
    }
}

/**
 * Compact 2-column Bento action card used inside each of the redesigned Inspector sections.
 */
@Composable
fun VmInspectorGridRow(
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VmSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        content = content
    )
}

@Composable
fun VmInspectorToolCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
    tag: String = "",
    onClick: () -> Unit
) {
    val bg = when {
        active && enabled -> accent.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val border = when {
        active && enabled -> accent.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    }
    val iconColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VmRadius.sm))
            .alpha(if (enabled) 1f else 0.52f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(VmRadius.xs))
                .background(if (active && enabled) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 9.5.sp,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * KineMaster-style fixed top header bar for the right-side vertical tool inspector:
 * - Physical LEFT: `<` back button (48.dp touch target)
 * - Optional concise centered title (shown on subpages or when desired)
 * - Physical RIGHT: Delete trash button (48.dp touch target) or balanced spacer
 */
@Composable
fun KmInspectorHeader(
    onBack: () -> Unit,
    onDelete: (() -> Unit)? = null,
    title: String? = null,
    backTag: String = "km_inspector_back",
    deleteTag: String = "km_inspector_delete",
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkInspectorPalette.Bg)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag(backTag),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = tr("رجوع", "Back"),
                        tint = DarkInspectorPalette.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = DarkInspectorPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete)
                            .testTag(deleteTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Delete,
                            contentDescription = tr("حذف", "Delete"),
                            tint = DarkInspectorPalette.TextPrimary.copy(alpha = 0.92f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        }
        HorizontalDivider(
            thickness = 0.8.dp,
            color = DarkInspectorPalette.Divider
        )
    }
}

/**
 * Specification for an action button inside [KmQuickActionBar].
 */
data class KmQuickActionSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val badgeDot: Boolean = false,
    val tag: String = "",
    val onClick: () -> Unit
)

/**
 * Slim horizontal 2–3 action bar directly under [KmInspectorHeader] (e.g. Replace | Trim/Split | Slip),
 * matching the reference vertical inspector anatomy.
 */
@Composable
fun KmQuickActionBar(
    actions: List<KmQuickActionSpec>,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    val vmColors = VideoMixTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkInspectorPalette.Bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                val tint = when {
                    !action.enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.36f)
                    action.active -> vmColors.accentPrimary
                    else -> DarkInspectorPalette.TextPrimary
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .alpha(if (action.enabled) 1f else 0.5f)
                        .clickable(enabled = action.enabled, onClick = action.onClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .then(if (action.tag.isNotBlank()) Modifier.testTag(action.tag) else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (action.badgeDot && action.enabled) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DarkInspectorPalette.Danger)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.8.dp,
            color = DarkInspectorPalette.Divider
        )
    }
}

/**
 * Single vertical tool list row matching the reference KineMaster anatomy:
 * - Physical LEFT: optional active vertical indicator bar + uniform 22.dp icon
 * - Label: single-line tool title right-aligned in Arabic (left-aligned in English)
 * - Optional concise value text beside the label when relevant (e.g. `1.5×`, `80%`)
 * - Physical RIGHT: inline Toggle [Switch], OR `>` chevron (for subpages), OR nothing (for direct actions)
 * - Subtle full-width hairline divider below each row
 */
@Composable
fun KmToolListRow(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    danger: Boolean = false,
    valueText: String? = null,
    showChevron: Boolean = true,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    tag: String = "",
    onClick: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val iconTint = when {
        !enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.34f)
        danger -> DarkInspectorPalette.Danger
        active -> vmColors.accentPrimary
        else -> DarkInspectorPalette.TextPrimary.copy(alpha = 0.90f)
    }
    val labelTint = when {
        !enabled -> DarkInspectorPalette.TextSecondary.copy(alpha = 0.38f)
        danger -> DarkInspectorPalette.Danger
        else -> DarkInspectorPalette.TextPrimary
    }
    val barColor = when {
        !enabled -> Color.Transparent
        danger -> Color.Transparent
        active -> vmColors.accentRose
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkInspectorPalette.Bg)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .alpha(if (enabled) 1f else 0.50f)
                    .clickable(enabled = enabled, onClick = onClick)
                    .padding(end = 10.dp)
                    .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .background(barColor)
                )
                Spacer(modifier = Modifier.width(11.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isArabic) {
                        Arrangement.spacedBy(8.dp, Alignment.End)
                    } else {
                        Arrangement.spacedBy(8.dp, Alignment.Start)
                    }
                ) {
                    if (isArabic && !valueText.isNullOrBlank()) {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (active) vmColors.accentTeal else DarkInspectorPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (isArabic) TextAlign.End else TextAlign.Start
                    )
                    if (!isArabic && !valueText.isNullOrBlank()) {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (active) vmColors.accentTeal else DarkInspectorPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                when {
                    checked != null && onCheckedChange != null -> {
                        Switch(
                            checked = checked,
                            onCheckedChange = onCheckedChange,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = vmColors.accentPrimary.copy(alpha = 0.85f),
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF2B2E3D),
                                uncheckedThumbColor = Color(0xFF9EA4B8),
                                uncheckedBorderColor = Color(0xFF454A60)
                            )
                        )
                    }
                    showChevron -> {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = DarkInspectorPalette.TextSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.6.dp,
            color = DarkInspectorPalette.DividerSubtle
        )
    }
}

