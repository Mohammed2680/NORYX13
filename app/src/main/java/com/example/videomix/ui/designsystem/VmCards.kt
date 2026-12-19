package com.example.videomix.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.videomix.ui.theme.VideoMixTheme

enum class VmCardVariant {
    Default,
    Sunken,
    Outlined,
    Tinted
}

enum class VmStatusTone {
    Info,
    Success,
    Warning,
    Error
}

/**
 * Standardized surface card with optional tactile press micro-interaction.
 */
@Composable
fun VmCard(
    modifier: Modifier = Modifier,
    variant: VmCardVariant = VmCardVariant.Default,
    padding: PaddingValues = PaddingValues(VmSpacing.md),
    cornerRadius: Dp = VmRadius.lg,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val vmColors = VideoMixTheme.colors
    val resolvedBg = backgroundColor ?: when (variant) {
        VmCardVariant.Default -> MaterialTheme.colorScheme.surface
        VmCardVariant.Sunken -> vmColors.surfaceSunken
        VmCardVariant.Outlined -> MaterialTheme.colorScheme.surface
        VmCardVariant.Tinted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }
    val resolvedBorder = borderColor ?: when (variant) {
        VmCardVariant.Default -> vmColors.cardBorderSubtle
        VmCardVariant.Sunken -> Color.Transparent
        VmCardVariant.Outlined -> MaterialTheme.colorScheme.outline
        VmCardVariant.Tinted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = VmMotion.snappySpring(),
        label = "vm_card_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(),
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = resolvedBg,
        border = if (resolvedBorder != Color.Transparent) BorderStroke(1.dp, resolvedBorder) else null,
        tonalElevation = if (variant == VmCardVariant.Default) 0.5.dp else 0.dp
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

/**
 * Standardized section header with optional subtitle, badge, or action text button.
 */
@Composable
fun VmSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    countBadge: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!countBadge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(VmSpacing.xs))
                    VmBadge(text = countBadge)
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Standardized inline status/feedback banner for Info, Success, Warning, and Error states.
 */
@Composable
fun VmStatusBanner(
    text: String,
    modifier: Modifier = Modifier,
    tone: VmStatusTone = VmStatusTone.Info,
    icon: ImageVector? = null,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val vmColors = VideoMixTheme.colors
    val (bg, fg, defaultIcon) = when (tone) {
        VmStatusTone.Info -> Triple(vmColors.infoContainer, vmColors.onInfoContainer, VmIcons.Info)
        VmStatusTone.Success -> Triple(vmColors.successContainer, vmColors.onSuccessContainer, VmIcons.Success)
        VmStatusTone.Warning -> Triple(vmColors.warningContainer, vmColors.onWarningContainer, VmIcons.Warning)
        VmStatusTone.Error -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            VmIcons.Error
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(bg)
            .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.sm),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon ?: defaultIcon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(VmSizes.iconSm)
        )
        Spacer(modifier = Modifier.width(VmSpacing.xs))
        Column(modifier = Modifier.weight(1f)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.92f)
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
