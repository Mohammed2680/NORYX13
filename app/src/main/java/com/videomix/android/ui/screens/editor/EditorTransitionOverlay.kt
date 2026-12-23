package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorTransition
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

data class ActiveTransitionSample(
    val boundaryIndex: Int,
    val boundaryMs: Long,
    val transition: EditorTransition,
    val durationMs: Long,
    /** Normalized progress across the boundary window: 0 = enter, 0.5 = cut point, 1 = exit. */
    val progress: Float
)

/**
 * Pure JVM-testable resolver that detects when timeline playback/scrubbing crosses any clip
 * boundary with an active transition (honoring per-boundary overrides and default settings).
 */
internal fun resolveActiveTransition(
    draft: EditorDraft,
    positionMs: Long
): ActiveTransitionSample? {
    if (draft.clips.size < 2) return null
    var cumulativeMs = 0L
    for (i in 0 until draft.clips.lastIndex) {
        cumulativeMs += draft.clips[i].outputDurationMs
        val settings = draft.transitionForBoundary(i)
        val transition = settings.transition ?: continue
        if (!settings.isEnabled) continue
        val durMs = settings.durationMs.coerceIn(120L, 2000L)
        val half = durMs / 2L
        val start = cumulativeMs - half
        val end = cumulativeMs + half
        if (positionMs in start..end && end > start) {
            val p = ((positionMs - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)
            return ActiveTransitionSample(
                boundaryIndex = i,
                boundaryMs = cumulativeMs,
                transition = transition,
                durationMs = durMs,
                progress = p
            )
        }
    }
    return null
}

/**
 * Live playback & scrub visual transition overlay rendered directly on the main preview stage.
 * Synchronizes smoothly with [ActiveTransitionSample.progress] across all 28 gl-transitions presets.
 */
@Composable
fun TimelineTransitionOverlay(
    sample: ActiveTransitionSample,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val p = sample.progress.coerceIn(0f, 1f)
    // Peak intensity at the cut point (progress = 0.5 -> intensity = 1.0)
    val peak = sin(p * PI).toFloat().coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            when (sample.transition) {
                EditorTransition.FADE,
                EditorTransition.DISSOLVE -> {
                    drawRect(Color.Black.copy(alpha = peak * 0.42f))
                }
                EditorTransition.DIP_BLACK -> {
                    drawRect(Color.Black.copy(alpha = peak * 0.96f))
                }
                EditorTransition.DIP_WHITE,
                EditorTransition.FLASH -> {
                    drawRect(Color.White.copy(alpha = peak * (if (sample.transition == EditorTransition.FLASH) 0.92f else 0.96f)))
                }
                EditorTransition.LIGHT_LEAK -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFA726).copy(alpha = peak * 0.72f),
                                Color(0xFFFF5722).copy(alpha = peak * 0.52f),
                                Color(0xFFFFF176).copy(alpha = peak * 0.65f)
                            ),
                            start = Offset(w * p, 0f),
                            end = Offset(w * (1f - p), h)
                        )
                    )
                }
                EditorTransition.DREAMY -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = peak * 0.58f),
                                Color(0xFFF472B6).copy(alpha = peak * 0.35f),
                                Color(0xFF60A5FA).copy(alpha = peak * 0.25f)
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(w, h) * (0.35f + peak * 0.5f)
                        )
                    )
                }
                EditorTransition.BLUR -> {
                    drawRect(Color(0xFFE2E8F0).copy(alpha = peak * 0.34f))
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = peak * 0.16f),
                                Color.Transparent,
                                Color.White.copy(alpha = peak * 0.16f)
                            )
                        )
                    )
                }
                EditorTransition.SLIDE,
                EditorTransition.PUSH,
                EditorTransition.WIPE,
                EditorTransition.DIRECTIONAL_WIPE -> {
                    val edgeX = w * p
                    val bandW = w * 0.14f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = peak * 0.55f), Color.Transparent),
                            startX = (edgeX - bandW).coerceAtLeast(0f),
                            endX = (edgeX + bandW).coerceAtMost(w)
                        ),
                        topLeft = Offset(edgeX - bandW, 0f),
                        size = Size(bandW * 2f, h)
                    )
                }
                EditorTransition.SPLIT_HORIZONTAL -> {
                    val halfGap = h * 0.5f * peak
                    drawRect(
                        color = Color.Black.copy(alpha = peak * 0.72f),
                        topLeft = Offset(0f, cy - halfGap * 0.35f),
                        size = Size(w, halfGap * 0.7f)
                    )
                }
                EditorTransition.WINDOW_SLICE -> {
                    val cols = 6
                    val colW = w / cols
                    for (i in 0 until cols) {
                        val localAlpha = (peak * (0.35f + 0.45f * ((i % 2) * 0.6f + 0.4f))).coerceIn(0f, 0.85f)
                        val barW = colW * peak
                        drawRect(
                            color = Color.Black.copy(alpha = localAlpha),
                            topLeft = Offset(i * colW, 0f),
                            size = Size(barW, h)
                        )
                    }
                }
                EditorTransition.CUBE_3D,
                EditorTransition.FLIP_3D -> {
                    val foldX = w * p
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = peak * 0.65f),
                                Color.Black.copy(alpha = peak * 0.18f),
                                Color.Black.copy(alpha = peak * 0.65f)
                            )
                        )
                    )
                    drawLine(
                        color = Color.White.copy(alpha = peak * 0.65f),
                        start = Offset(foldX, 0f),
                        end = Offset(foldX, h),
                        strokeWidth = 3f
                    )
                }
                EditorTransition.DOORWAY -> {
                    val doorW = w * 0.5f * (1f - abs(p - 0.5f) * 2f)
                    drawRect(Color.Black.copy(alpha = peak * 0.68f), Offset(0f, 0f), Size(doorW * 0.5f, h))
                    drawRect(Color.Black.copy(alpha = peak * 0.68f), Offset(w - doorW * 0.5f, 0f), Size(doorW * 0.5f, h))
                }
                EditorTransition.PAGE_CURL -> {
                    val curlX = w * (1f - p)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = peak * 0.55f),
                                Color.White.copy(alpha = peak * 0.68f),
                                Color.Transparent
                            ),
                            start = Offset(curlX - 60f, 0f),
                            end = Offset(curlX + 60f, h * 0.3f)
                        )
                    )
                }
                EditorTransition.CIRCLE_CROP -> {
                    val maxR = min(w, h) * 0.7f
                    drawCircle(
                        color = Color.Black.copy(alpha = peak * 0.58f),
                        radius = (maxR * (1f - peak * 0.5f)).coerceAtLeast(12f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (peak * 64f).coerceAtLeast(4f))
                    )
                }
                EditorTransition.RADIAL -> {
                    drawArc(
                        color = Color.Black.copy(alpha = peak * 0.55f),
                        startAngle = -90f,
                        sweepAngle = 360f * p,
                        useCenter = true,
                        topLeft = Offset(cx - maxOf(w, h), cy - maxOf(w, h)),
                        size = Size(maxOf(w, h) * 2f, maxOf(w, h) * 2f)
                    )
                }
                EditorTransition.HEART -> {
                    val hs = min(w, h) * (0.2f + peak * 0.48f)
                    val path = Path().apply {
                        moveTo(cx, cy + hs * 0.45f)
                        cubicTo(cx - hs * 0.85f, cy, cx - hs * 0.65f, cy - hs * 0.7f, cx, cy - hs * 0.25f)
                        cubicTo(cx + hs * 0.65f, cy - hs * 0.7f, cx + hs * 0.85f, cy, cx, cy + hs * 0.45f)
                        close()
                    }
                    drawPath(path, color = Color(0xFFFF4081).copy(alpha = peak * 0.45f))
                }
                EditorTransition.PIXELIZE -> {
                    val cols = 10
                    val rows = 6
                    val cw = w / cols
                    val ch = h / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val checker = (r + c) % 2 == 0
                            drawRect(
                                color = (if (checker) Color.White else Color.Black).copy(alpha = peak * 0.34f),
                                topLeft = Offset(c * cw, r * ch),
                                size = Size(cw, ch)
                            )
                        }
                    }
                }
                EditorTransition.RIPPLE -> {
                    val baseR = min(w, h) * 0.14f
                    repeat(3) { idx ->
                        val r = baseR * (1f + idx * 0.9f + peak * 1.4f)
                        drawCircle(
                            color = Color.White.copy(alpha = peak * (0.5f - idx * 0.13f).coerceAtLeast(0.1f)),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 6f)
                        )
                    }
                }
                EditorTransition.SWIRL,
                EditorTransition.SPIN -> {
                    drawArc(
                        color = Color.White.copy(alpha = peak * 0.42f),
                        startAngle = p * 540f,
                        sweepAngle = 220f,
                        useCenter = false,
                        topLeft = Offset(cx - min(w, h) * 0.35f, cy - min(w, h) * 0.35f),
                        size = Size(min(w, h) * 0.7f, min(w, h) * 0.7f),
                        style = Stroke(width = 18f * peak + 2f)
                    )
                }
                EditorTransition.ZOOM,
                EditorTransition.CROSS_ZOOM -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = peak * 0.42f),
                                Color.Transparent,
                                Color.Black.copy(alpha = peak * 0.45f)
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(w, h) * (0.4f + peak * 0.35f)
                        )
                    )
                }
                EditorTransition.GLITCH_MEMORIES -> {
                    val barH = h / 7f
                    val shift = (peak * 28f)
                    drawRect(Color(0xFF00E5FF).copy(alpha = peak * 0.42f), Offset(-shift, barH * 1f), Size(w, barH * 0.55f))
                    drawRect(Color(0xFFFF1744).copy(alpha = peak * 0.42f), Offset(shift, barH * 3f), Size(w, barH * 0.65f))
                    drawRect(Color(0xFFFFEA00).copy(alpha = peak * 0.35f), Offset(-shift * 0.7f, barH * 5f), Size(w, barH * 0.5f))
                }
            }
        }

        // Subtle live indicator badge during active transition playback
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${sample.transition.localizedLabel(isArabic)} · ${(p * 100).toInt()}%",
                color = Color(0xFFFACC15),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
