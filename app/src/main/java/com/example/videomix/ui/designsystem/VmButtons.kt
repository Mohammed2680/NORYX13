package com.example.videomix.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class VmButtonVariant {
    Primary,
    Secondary,
    Tonal,
    Ghost,
    Destructive
}

/**
 * Standardized button supporting Default, Focused/Pressed, Disabled, and Loading states
 * with subtle spring press micro-interaction and consistent sizing across all screens.
 */
@Composable
fun VmButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VmButtonVariant = VmButtonVariant.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.975f else 1f,
        animationSpec = VmMotion.snappySpring(),
        label = "vm_button_scale"
    )
    val shape = RoundedCornerShape(if (compact) VmRadius.sm else VmRadius.md)
    val minHeight = if (compact) VmSizes.buttonHeightCompact else VmSizes.buttonHeight
    val contentPadding = if (compact) {
        PaddingValues(horizontal = VmSpacing.sm, vertical = VmSpacing.xs)
    } else {
        PaddingValues(horizontal = VmSpacing.lg, vertical = VmSpacing.sm)
    }

    val scaleModifier = modifier
        .heightIn(min = VmSizes.minTouchTarget.coerceAtLeast(minHeight))
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }

    val innerContent: @Composable () -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(VmSizes.iconMd),
                strokeWidth = 2.dp,
                color = when (variant) {
                    VmButtonVariant.Primary -> MaterialTheme.colorScheme.onPrimary
                    VmButtonVariant.Destructive -> MaterialTheme.colorScheme.onError
                    VmButtonVariant.Tonal -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) VmSizes.iconXs else VmSizes.iconSm)
                    )
                    Spacer(modifier = Modifier.width(VmSpacing.xs))
                }
                Text(
                    text = label,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    when (variant) {
        VmButtonVariant.Primary -> Button(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = shape,
            interactionSource = interactionSource,
            contentPadding = contentPadding,
            modifier = scaleModifier
        ) { innerContent() }

        VmButtonVariant.Destructive -> Button(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            interactionSource = interactionSource,
            contentPadding = contentPadding,
            modifier = scaleModifier
        ) { innerContent() }

        VmButtonVariant.Tonal -> FilledTonalButton(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = shape,
            interactionSource = interactionSource,
            contentPadding = contentPadding,
            modifier = scaleModifier
        ) { innerContent() }

        VmButtonVariant.Secondary -> OutlinedButton(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = shape,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled && !loading) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            interactionSource = interactionSource,
            contentPadding = contentPadding,
            modifier = scaleModifier
        ) { innerContent() }

        VmButtonVariant.Ghost -> TextButton(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = shape,
            interactionSource = interactionSource,
            contentPadding = contentPadding,
            modifier = scaleModifier
        ) { innerContent() }
    }
}

/**
 * Standardized selectable chip enforcing 48dp minimum touch target and consistent M3 styling.
 */
@Composable
fun VmChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = VmSizes.minTouchTarget),
        shape = RoundedCornerShape(VmRadius.sm),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(VmSizes.iconXs)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            borderWidth = 1.dp,
            selectedBorderWidth = 1.2.dp
        )
    )
}
