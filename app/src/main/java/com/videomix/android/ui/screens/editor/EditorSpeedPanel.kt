package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.SpeedRampPreset
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SpeedStops = listOf(0.125f, 0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f)
private val SpeedLabelStops = listOf(0.125f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 4.0f)

private fun speedToFraction(speed: Float): Float {
    val clamped = speed.coerceIn(0.125f, 4.0f)
    if (clamped <= SpeedStops.first()) return 0f
    if (clamped >= SpeedStops.last()) return 1f
    for (i in 0 until SpeedStops.lastIndex) {
        val a = SpeedStops[i]
        val b = SpeedStops[i + 1]
        if (clamped in a..b) {
            val local = (clamped - a) / (b - a)
            return (i + local) / SpeedStops.lastIndex.toFloat()
        }
    }
    return 0.4f
}

private fun fractionToSpeed(fraction: Float): Float {
    val f = fraction.coerceIn(0f, 1f) * SpeedStops.lastIndex.toFloat()
    val idx = f.toInt().coerceIn(0, SpeedStops.lastIndex - 1)
    val local = f - idx
    val value = SpeedStops[idx] + (SpeedStops[idx + 1] - SpeedStops[idx]) * local
    return (value * 100f).roundToInt() / 100f
}

private fun formatSpeedStop(value: Float): String = when {
    abs(value - 0.125f) < 0.01f -> "0.125"
    abs(value - 0.5f) < 0.01f -> "0.5"
    abs(value - 1.5f) < 0.01f -> "1.5"
    abs(value - 2.5f) < 0.01f -> "2.5"
    abs(value - value.roundToInt()) < 0.02f -> "${value.roundToInt()}"
    else -> String.format(Locale.US, "%.2f", value)
}

/**
 * Screenshot-matched Speed panel:
 * - Quick chips: 1x, 2x, 4x
 * - Interactive horizontal tick ruler dial (0.125 .. 4) with center triangle pointers
 * - Mute Audio switch (coral/red active track)
 * - Keep Pitch switch
 */
@Composable
fun SpeedControlSection(
    clip: EditorClip,
    onUpdateClip: (EditorClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    val accentCoral = vmColors.accentRose
    val currentSpeed = clip.safeSpeed.toFloat()
    var rulerWidthPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("speed_control_section"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Quick speed preset pills: 1x, 2x, 4x
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs, Alignment.CenterHorizontally)
        ) {
            listOf(1.0, 2.0, 4.0).forEach { sp ->
                val selected = abs(clip.safeSpeed - sp) < 0.04
                Surface(
                    shape = RoundedCornerShape(VmRadius.sm),
                    color = if (selected) accentCoral.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .border(
                            width = if (selected) 1.5.dp else 0.dp,
                            color = if (selected) accentCoral else Color.Transparent,
                            shape = RoundedCornerShape(VmRadius.sm)
                        )
                        .clickable { onUpdateClip(clip.copy(speed = sp)) }
                        .testTag("speed_quick_${sp.toInt()}x")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${sp.toInt()}x",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) accentCoral else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Current speed readout badge
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = String.format(Locale.US, "%.2fx", currentSpeed),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentCoral
            )
        }

        // Horizontal tick ruler dial (0.125 .. 4) with top & bottom center pointers
        val currentFraction = speedToFraction(currentSpeed)
        val onSurface = MaterialTheme.colorScheme.onSurface
        val tickMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f))
                .onSizeChanged { rulerWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(clip.id) {
                    detectTapGestures { offset ->
                        val rel = (offset.x - rulerWidthPx / 2f) / (rulerWidthPx * 0.85f)
                        val nextFrac = (speedToFraction(clip.safeSpeed.toFloat()) + rel).coerceIn(0f, 1f)
                        onUpdateClip(clip.copy(speed = fractionToSpeed(nextFrac).toDouble()))
                    }
                }
                .pointerInput(clip.id) {
                    var dragFrac = speedToFraction(clip.safeSpeed.toFloat())
                    detectHorizontalDragGestures(
                        onDragStart = { dragFrac = speedToFraction(clip.safeSpeed.toFloat()) }
                    ) { change, dragAmount ->
                        change.consume()
                        dragFrac = (dragFrac - dragAmount / (rulerWidthPx * 0.9f)).coerceIn(0f, 1f)
                        onUpdateClip(clip.copy(speed = fractionToSpeed(dragFrac).toDouble()))
                    }
                }
                .testTag("speed_ruler_dial"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val spanPx = size.width * 1.45f
                val totalMinorTicks = SpeedStops.lastIndex * 4

                // Minor dots / ticks
                for (i in 0..totalMinorTicks) {
                    val tickFrac = i / totalMinorTicks.toFloat()
                    val x = centerX + (tickFrac - currentFraction) * spanPx
                    if (x < -12f || x > size.width + 12f) continue
                    val isMajor = i % 4 == 0
                    val distRatio = (1f - abs(x - centerX) / (size.width / 2f)).coerceIn(0.2f, 1f)
                    if (isMajor) {
                        drawCircle(
                            color = onSurface.copy(alpha = distRatio * 0.85f),
                            radius = 2.6f,
                            center = Offset(x, size.height * 0.24f)
                        )
                        drawCircle(
                            color = onSurface.copy(alpha = distRatio * 0.85f),
                            radius = 2.6f,
                            center = Offset(x, size.height * 0.76f)
                        )
                    } else {
                        drawCircle(
                            color = tickMuted.copy(alpha = distRatio * 0.55f),
                            radius = 1.6f,
                            center = Offset(x, size.height * 0.24f)
                        )
                        drawCircle(
                            color = tickMuted.copy(alpha = distRatio * 0.55f),
                            radius = 1.6f,
                            center = Offset(x, size.height * 0.76f)
                        )
                    }
                }

                // Center top triangle pointer
                val topTri = Path().apply {
                    moveTo(centerX - 6f, 2f)
                    lineTo(centerX + 6f, 2f)
                    lineTo(centerX, 11f)
                    close()
                }
                drawPath(topTri, color = onSurface)

                // Center bottom triangle pointer
                val botTri = Path().apply {
                    moveTo(centerX - 6f, size.height - 2f)
                    lineTo(centerX + 6f, size.height - 2f)
                    lineTo(centerX, size.height - 11f)
                    close()
                }
                drawPath(botTri, color = onSurface)
            }

            // Crisp numeric labels positioned along the scrolling ruler
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val visibleStops = remember(currentFraction) {
                    val idx = (currentFraction * SpeedLabelStops.lastIndex).roundToInt()
                    val start = (idx - 2).coerceAtLeast(0)
                    val end = (idx + 2).coerceAtMost(SpeedLabelStops.lastIndex)
                    SpeedLabelStops.subList(start, end + 1)
                }
                visibleStops.forEach { stop ->
                    val isNear = abs(stop - currentSpeed) < 0.14f
                    Text(
                        text = formatSpeedStop(stop),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (isNear) 15.sp else 12.sp
                        ),
                        fontWeight = if (isNear) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isNear) onSurface else onSurface.copy(alpha = 0.58f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onUpdateClip(clip.copy(speed = stop.toDouble())) }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        // Mute Audio toggle (coral/red active track matching screenshot 225259)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable {
                    onUpdateClip(
                        clip.copy(audioSettings = clip.audioSettings.copy(muted = !clip.audioSettings.muted))
                    )
                }
                .padding(horizontal = VmSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("كتم الصوت", "Mute Audio"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = clip.audioSettings.muted,
                onCheckedChange = {
                    onUpdateClip(clip.copy(audioSettings = clip.audioSettings.copy(muted = it)))
                },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = accentCoral,
                    checkedThumbColor = Color.White
                ),
                modifier = Modifier.testTag("speed_mute_audio_switch")
            )
        }

        // Keep Pitch toggle (matching screenshot 225259)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onUpdateClip(clip.copy(keepPitch = !clip.keepPitch)) }
                .padding(horizontal = VmSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("حافظ على النغمة", "Keep Pitch"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = clip.keepPitch,
                onCheckedChange = { onUpdateClip(clip.copy(keepPitch = it)) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = accentCoral,
                    checkedThumbColor = Color.White
                ),
                modifier = Modifier.testTag("speed_keep_pitch_switch")
            )
        }
    }
}

/**
 * Screenshot-matched 9-preset Speed Curve grid (`المنحنى`):
 * - None (red Ø), Custom (sliders icon), Montage, Hero, Bullet, Jump Cut, Flash In, Flash Out, Ramp Up
 * - Selected tile shows coral/red border.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedCurveGridSection(
    clip: EditorClip,
    onUpdateClip: (EditorClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("speed_curve_grid"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr("المنحنى", "Speed Curve"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            maxItemsInEachRow = 3
        ) {
            SpeedRampPreset.entries.forEach { preset ->
                val selected = clip.speedRamp == preset
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 66.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) accentCoral
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(VmRadius.sm)
                        )
                        .clickable { onUpdateClip(clip.copy(speedRamp = preset)) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("speed_curve_${preset.name.lowercase(Locale.US)}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (preset) {
                            SpeedRampPreset.UNIFORM -> {
                                Icon(
                                    imageVector = VmIcons.Block,
                                    contentDescription = preset.localizedLabel(isArabic),
                                    tint = accentCoral,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            SpeedRampPreset.CUSTOM -> {
                                Icon(
                                    imageVector = VmIcons.Customize,
                                    contentDescription = preset.localizedLabel(isArabic),
                                    tint = if (selected) accentCoral else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            else -> {
                                val strokeColor = if (selected) accentCoral else MaterialTheme.colorScheme.onSurface
                                val guideColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                    // Subtle midline reference
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(0f, size.height / 2f),
                                        end = Offset(size.width, size.height / 2f),
                                        strokeWidth = 1.5f
                                    )
                                    val pts = preset.curvePoints()
                                    if (pts.size >= 2) {
                                        val path = Path().apply {
                                            pts.forEachIndexed { idx, (px, py) ->
                                                val x = px * size.width
                                                val y = (1f - py) * size.height
                                                if (idx == 0) moveTo(x, y) else {
                                                    val prev = pts[idx - 1]
                                                    val prevX = prev.first * size.width
                                                    val prevY = (1f - prev.second) * size.height
                                                    val midX = (prevX + x) / 2f
                                                    cubicTo(midX, prevY, midX, y, x, y)
                                                }
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = strokeColor,
                                            style = Stroke(
                                                width = 2.6f,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = preset.localizedLabel(isArabic),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
