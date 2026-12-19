package com.example.videomix.ui.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

private val WaveformHeights = floatArrayOf(
    0.22f, 0.42f, 0.70f, 0.34f, 0.84f, 0.50f, 0.28f,
    0.63f, 0.92f, 0.38f, 0.57f, 0.30f, 0.76f, 0.45f,
    0.88f, 0.24f, 0.59f, 0.36f, 0.72f, 0.48f, 0.25f,
    0.80f, 0.43f, 0.68f, 0.30f, 0.55f, 0.90f, 0.37f
)

/**
 * Standardized audio waveform visual with optional gentle animated playback pulse.
 */
@Composable
fun VmAudioWaveform(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    height: Dp = 44.dp,
    animating: Boolean = false
) {
    val phase = if (animating) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        value
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val gap = size.width / WaveformHeights.size
        val barColor = color.copy(alpha = if (animating) 0.92f else 0.76f)
        val stroke = (gap * 0.46f).coerceIn(2f, 7f)
        WaveformHeights.forEachIndexed { index, baseRatio ->
            val ratio = if (animating) {
                (baseRatio * (0.72f + 0.28f * ((sin(phase + index * 0.55f) + 1f) * 0.5f)))
                    .coerceIn(0.16f, 0.96f)
            } else {
                baseRatio
            }
            val h = size.height * ratio
            val x = index * gap + gap / 2f
            drawLine(
                color = barColor,
                start = Offset(x, (size.height - h) / 2f),
                end = Offset(x, (size.height + h) / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Standardized compact badge/pill label for counts, formats, and status tags.
 */
@Composable
fun VmBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(VmRadius.pill))
            .background(containerColor)
            .padding(horizontal = VmSpacing.xs, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Responsive max-width wrapper so phones remain edge-to-edge while tablets/foldables
 * stay harmoniously centered without stretched cards or buttons.
 */
@Composable
fun VmCenteredContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = VmSizes.maxContentWidth,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
