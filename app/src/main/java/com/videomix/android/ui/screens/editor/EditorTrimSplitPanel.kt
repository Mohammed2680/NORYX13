package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr

/**
 * Clean Trim/Split menu matching the reference screenshot:
 * - قص يسار (Trim Left of Playhead)
 * - قص يمين (Trim Right of Playhead)
 * - تقسيم (Split at Playhead)
 * - إطار متجمد (Split & Insert Freeze Frame — clips only)
 */
@Composable
fun TrimSplitPanelContent(
    canTrimLeft: Boolean,
    canTrimRight: Boolean,
    canSplit: Boolean,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onSplit: () -> Unit,
    showFreezeFrame: Boolean = true,
    canFreezeFrame: Boolean = false,
    onFreezeFrame: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Top
    ) {
        TrimSplitRow(
            icon = VmIcons.Back,
            label = tr("قص يسار", "Trim Left"),
            subtitle = tr("إزالة الجزء قبل المؤشر الأحمر", "Remove portion before playhead"),
            enabled = canTrimLeft,
            tag = "trim_split_left",
            onClick = onTrimLeft
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        TrimSplitRow(
            icon = VmIcons.Forward,
            label = tr("قص يمين", "Trim Right"),
            subtitle = tr("إزالة الجزء بعد المؤشر الأحمر", "Remove portion after playhead"),
            enabled = canTrimRight,
            tag = "trim_split_right",
            onClick = onTrimRight
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        TrimSplitRow(
            icon = VmIcons.Split,
            label = tr("تقسيم", "Split"),
            subtitle = tr("تقسيم عند موضع المؤشر الحالي", "Split into two at playhead"),
            enabled = canSplit,
            tag = "trim_split_split",
            onClick = onSplit
        )
        if (showFreezeFrame && onFreezeFrame != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            TrimSplitRow(
                icon = VmIcons.Freeze,
                label = tr("إطار متجمد", "Freeze Frame"),
                subtitle = tr("إدراج صورة ثابتة عند المؤشر", "Insert still frame at playhead"),
                enabled = canFreezeFrame,
                tag = "trim_split_freeze",
                onClick = onFreezeFrame
            )
        }
    }
}

@Composable
private fun TrimSplitRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(VmSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
