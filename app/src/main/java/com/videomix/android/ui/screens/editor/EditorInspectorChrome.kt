package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
 * Compact 2-column Bento action card used inside each of the 4 Inspector tabs
 * (completely replacing the old flat vertical KineMaster list).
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
        active && enabled -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val border = when {
        active && enabled -> accent.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val iconColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VmRadius.sm))
            .alpha(if (enabled) 1f else 0.55f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(VmRadius.xs))
                .background(if (active && enabled) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh),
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
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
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
