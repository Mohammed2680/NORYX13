package com.videomix.android.domain

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Serializable
enum class LayerType {
    TEXT, IMAGE, VIDEO, STICKER, LINE, DRAWING, EFFECT
}

@Serializable
enum class LayerBlendMode(val glModeId: Int, val isExportSupported: Boolean = true) {
    NORMAL(0),
    MULTIPLY(1),
    SCREEN(2),
    OVERLAY(3),
    DARKEN(4),
    LIGHTEN(5),
    ADD(6),
    COLOR_BURN(7),
    COLOR_DODGE(8),
    SOFT_LIGHT(9),
    HARD_LIGHT(10),
    DIFFERENCE(11),
    EXCLUSION(12)
}

@Serializable
enum class AnimatedStickerType {
    VECTOR, GIF, LOTTIE
}

@Serializable
enum class AnimationDirection {
    NORMAL, REVERSE, ALTERNATE
}

@Serializable
enum class LayerInAnimation {
    NONE,
    FADE_IN,
    ZOOM_IN,
    SLIDE_LEFT,
    SLIDE_RIGHT,
    SLIDE_UP,
    SLIDE_DOWN,
    BOUNCE_IN,
    ROTATE_IN,
    SCALE_IN,
    TYPEWRITER
}

@Serializable
enum class LayerOverallAnimation {
    NONE,
    DRIFT,
    FLOAT,
    ROTATE,
    PULSE,
    SHAKE,
    ZOOM_PULSE
}

@Serializable
enum class LayerOutAnimation {
    NONE,
    FADE_OUT,
    ZOOM_OUT,
    SLIDE_LEFT,
    SLIDE_RIGHT,
    SLIDE_UP,
    SLIDE_DOWN,
    BOUNCE_OUT,
    ROTATE_OUT,
    SCALE_OUT
}

@Serializable
enum class BrushStyle {
    PEN, MARKER, NEON, CALLIGRAPHY
}

@Serializable
enum class DrawingShape {
    FREEHAND, GLOW, LINE, ARROW, DOUBLE_ARROW, CROSS, RECTANGLE
}

@Serializable
data class LayerStrokePoint(
    val x: Float,
    val y: Float
)

@Serializable
data class LayerDrawingStroke(
    val points: List<LayerStrokePoint>,
    val colorHex: Long = 0xFF8B5CF6,
    val sizeFraction: Float = 0.012f,
    val opacity: Float = 1.0f,
    val brushStyle: BrushStyle = BrushStyle.PEN,
    val shape: DrawingShape = DrawingShape.FREEHAND,
    val isEraser: Boolean = false
)

@Serializable
data class LayerEffectStyle(
    val borderEnabled: Boolean = false,
    val borderWidthDp: Float = 3f,
    val borderColorHex: Long = 0xFFFFFFFF,
    val shadowEnabled: Boolean = false,
    val shadowColorHex: Long = 0xCC000000,
    val shadowOpacity: Float = 0.7f,
    val shadowBlur: Float = 10f,
    val shadowDistance: Float = 6f,
    val glowEnabled: Boolean = false,
    val glowColorHex: Long = 0xFF8B5CF6,
    val glowIntensity: Float = 0.65f,
    val glowRadius: Float = 18f,
    val visualEffect: EditorEffect? = null,
    val effectIntensity: Float = 0.55f,
    val effectScale: Float = 0.5f,
    val effectSpeed: Float = 1.0f,
    val effectColorHex: Long = 0xFF8B5CF6L,
    val sizeEnvelopeStart: Float = 1.0f,
    val sizeEnvelopeMid: Float = 1.0f,
    val sizeEnvelopeEnd: Float = 1.0f,
    val bold: Boolean = false
)

@Serializable
enum class LayerMaskShape {
    RECTANGLE,
    ROUNDED,
    CIRCLE,
    OVAL,
    HEART,
    STAR,
    DIAMOND,
    TRIANGLE
}

@Serializable
data class LayerCropSettings(
    val enabled: Boolean = false,
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val maskEnabled: Boolean = false,
    val maskShape: LayerMaskShape = LayerMaskShape.ROUNDED,
    val feather: Float = 0f
) {
    /**
     * Normalized (l, t, r, b) bounds in 0..1 guaranteeing at least 10% remaining width and height.
     */
    fun safeBounds(): FloatArray {
        var l = left.coerceIn(0f, 0.45f)
        var r = right.coerceIn(0f, 0.45f)
        if (l + r > 0.90f) {
            val scale = 0.90f / (l + r)
            l *= scale
            r *= scale
        }
        var t = top.coerceIn(0f, 0.45f)
        var b = bottom.coerceIn(0f, 0.45f)
        if (t + b > 0.90f) {
            val scale = 0.90f / (t + b)
            t *= scale
            b *= scale
        }
        return floatArrayOf(l, t, 1f - r, 1f - b)
    }

    val hasActiveBounds: Boolean
        get() = left > 0.005f || top > 0.005f || right > 0.005f || bottom > 0.005f

    val isActive: Boolean
        get() = enabled && (hasActiveBounds || maskEnabled)
}

@Serializable
data class EditorLayer(
    val id: String = "lyr-${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val type: LayerType,
    val startMs: Long = 0L,
    val endMs: Long = 4500L,
    val zIndex: Int = 0,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val opacity: Float = 1.0f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val inAnimation: LayerInAnimation = LayerInAnimation.NONE,
    val overallAnimation: LayerOverallAnimation = LayerOverallAnimation.NONE,
    val outAnimation: LayerOutAnimation = LayerOutAnimation.NONE,
    val inDurationSec: Float = 0.6f,
    val outDurationSec: Float = 0.6f,
    val overallSpeed: Float = 1.0f,
    val animationDirection: AnimationDirection = AnimationDirection.NORMAL,
    val easing: AnimationEasing = AnimationEasing.EASE_IN_OUT,
    val style: LayerEffectStyle = LayerEffectStyle(),
    // Text layer fields
    val text: String = "",
    val fontRef: String = "builtin:tajawal_extrabold",
    val textColorHex: Long = 0xFFFFFFFF,
    val textBgColorHex: Long = 0x00000000,
    val textAlign: TextAlignMode = TextAlignMode.CENTER,
    val letterSpacing: Float = 0f,
    val lineSpacing: Float = 1.15f,
    // Image / Video layer fields
    val mediaUri: String? = null,
    val sourceStartMs: Long = 0L,
    val sourceEndMs: Long = 0L,
    val sourceDurationMs: Long = 0L,
    val clipSpeed: Float = 1.0f,
    val muteVideoAudio: Boolean = true,
    val chromaKey: ChromaKeySettings = ChromaKeySettings(),
    // Sticker layer fields (vector + real animated GIF / Lottie)
    val stickerKey: String = "star",
    val animatedStickerType: AnimatedStickerType = AnimatedStickerType.VECTOR,
    val animatedStickerUri: String? = null,
    val animatedStickerLoop: Boolean = true,
    val animatedStickerSpeed: Float = 1.0f,
    // Line layer fields
    val lineLength: Float = 0.55f,
    val lineThickness: Float = 6f,
    val lineColorHex: Long = 0xFFFFFFFF,
    val lineDashed: Boolean = false,
    // Drawing layer fields
    val strokes: List<LayerDrawingStroke> = emptyList(),
    // Blend Mode & Layer Keyframes (Update 2)
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val keyframes: List<Keyframe> = emptyList(),
    // Independent per-layer Crop & Shape Mask
    val crop: LayerCropSettings = LayerCropSettings(),
    // Independent FX Layer properties (spatial box, per-effect params, shape mask, pin lock)
    val effectCategoryId: String = "basic",
    val effectParams: Map<String, Float> = emptyMap(),
    val effectWidthFraction: Float = 0.44f,
    val effectHeightFraction: Float = 0.40f,
    val effectShape: LayerMaskShape = LayerMaskShape.RECTANGLE,
    val isPinned: Boolean = false
) {
    /**
     * Maps global timeline timestamp into the video layer's source media timestamp,
     * honoring independent trim range [sourceStartMs..sourceEndMs] and playback speed.
     */
    fun videoSourceTimeMs(timelineMs: Long): Long {
        val localMs = (timelineMs - startMs).coerceAtLeast(0L)
        val safeSpeed = clipSpeed.coerceIn(0.25f, 4.0f)
        val safeStart = sourceStartMs.coerceAtLeast(0L)
        val rawPos = safeStart + (localMs * safeSpeed).toLong()
        val effectiveEnd = when {
            sourceEndMs > safeStart -> sourceEndMs
            sourceDurationMs > safeStart -> sourceDurationMs
            else -> rawPos
        }
        return rawPos.coerceIn(safeStart, effectiveEnd.coerceAtLeast(safeStart))
    }
}

data class LayerAnimSample(
    val alpha: Float = 1f,
    val offsetX: Float = 0f, // normalized canvas width
    val offsetY: Float = 0f, // normalized canvas height
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val typewriterProgress: Float = 1f
)

private fun applyEasing(p: Float, easing: AnimationEasing): Float {
    val t = p.coerceIn(0f, 1f)
    return when (easing) {
        AnimationEasing.LINEAR -> t
        AnimationEasing.EASE_IN_OUT -> t * t * (3f - 2f * t)
        AnimationEasing.EASE_OUT_BACK -> {
            val c1 = 1.70158f
            val c3 = c1 + 1f
            val u = t - 1f
            1f + c3 * u * u * u + c1 * u * u
        }
    }
}

/**
 * Deterministic animation evaluator shared identically between live Jetpack Compose preview
 * and Media3 BitmapOverlay export so rendered output matches what the user sees on screen.
 */
fun sampleLayerAnimation(layer: EditorLayer, timelineMs: Long): LayerAnimSample {
    val durMs = (layer.endMs - layer.startMs).coerceAtLeast(100L)
    val localMs = (timelineMs - layer.startMs).coerceIn(0L, durMs)
    val lifeP = (localMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)

    // Size envelope interpolated smoothly across start -> mid -> end
    val envStart = layer.style.sizeEnvelopeStart.coerceIn(0.2f, 2.5f)
    val envMid = layer.style.sizeEnvelopeMid.coerceIn(0.2f, 2.5f)
    val envEnd = layer.style.sizeEnvelopeEnd.coerceIn(0.2f, 2.5f)
    val envScale = if (lifeP <= 0.5f) {
        val t = lifeP / 0.5f
        val e = t * t * (3f - 2f * t)
        envStart + (envMid - envStart) * e
    } else {
        val t = (lifeP - 0.5f) / 0.5f
        val e = t * t * (3f - 2f * t)
        envMid + (envEnd - envMid) * e
    }

    var alpha = layer.opacity.coerceIn(0f, 1f)
    var tx = 0f
    var ty = 0f
    var sc = envScale
    var rot = 0f
    var typewriter = 1f

    // 0. Per-layer keyframes (timeMs relative to layer.startMs so slipping keeps them attached)
    if (layer.keyframes.isNotEmpty()) {
        val kf = sampleKeyframes(layer.keyframes, localMs)
        tx += kf.offsetX
        ty += kf.offsetY
        sc *= kf.scale.coerceIn(0.1f, 4.0f)
        rot += kf.rotation
        alpha *= kf.opacity.coerceIn(0f, 1f)
    }

    // 1. In animation
    val inDurMs = (layer.inDurationSec.coerceIn(0.15f, 3.0f) * 1000f).toLong().coerceAtMost(durMs)
    if (layer.inAnimation != LayerInAnimation.NONE && localMs < inDurMs) {
        val p = (localMs.toFloat() / inDurMs.toFloat()).coerceIn(0f, 1f)
        val e = applyEasing(p, layer.easing)
        val ec = e.coerceIn(0f, 1.3f)
        when (layer.inAnimation) {
            LayerInAnimation.NONE -> Unit
            LayerInAnimation.FADE_IN -> alpha *= ec.coerceIn(0f, 1f)
            LayerInAnimation.ZOOM_IN -> {
                alpha *= p.coerceIn(0.1f, 1f)
                sc *= (0.4f + 0.6f * ec).coerceAtLeast(0.15f)
            }
            LayerInAnimation.SCALE_IN -> sc *= (0.05f + 0.95f * ec).coerceAtLeast(0.05f)
            LayerInAnimation.SLIDE_LEFT -> {
                alpha *= p.coerceIn(0.1f, 1f)
                tx -= (1f - ec) * 0.28f
            }
            LayerInAnimation.SLIDE_RIGHT -> {
                alpha *= p.coerceIn(0.1f, 1f)
                tx += (1f - ec) * 0.28f
            }
            LayerInAnimation.SLIDE_UP -> {
                alpha *= p.coerceIn(0.1f, 1f)
                ty += (1f - ec) * 0.24f
            }
            LayerInAnimation.SLIDE_DOWN -> {
                alpha *= p.coerceIn(0.1f, 1f)
                ty -= (1f - ec) * 0.24f
            }
            LayerInAnimation.BOUNCE_IN -> {
                val overshoot = 1f + sin(p * PI).toFloat() * 0.22f * (1f - p)
                alpha *= p.coerceIn(0.2f, 1f)
                sc *= (0.55f + 0.45f * p) * overshoot
            }
            LayerInAnimation.ROTATE_IN -> {
                alpha *= p.coerceIn(0.15f, 1f)
                sc *= (0.5f + 0.5f * ec).coerceAtLeast(0.2f)
                rot += (1f - ec) * -90f
            }
            LayerInAnimation.TYPEWRITER -> {
                typewriter = p
            }
        }
    }

    // 2. Overall continuous animation (honoring direction: NORMAL / REVERSE / ALTERNATE)
    if (layer.overallAnimation != LayerOverallAnimation.NONE) {
        val speed = layer.overallSpeed.coerceIn(0.25f, 3.0f)
        val rawSec = (localMs / 1000f) * speed
        val sec = when (layer.animationDirection) {
            AnimationDirection.NORMAL -> rawSec
            AnimationDirection.REVERSE -> -rawSec
            AnimationDirection.ALTERNATE -> {
                val period = 2.0f
                val mod = rawSec % (period * 2f)
                if (mod <= period) mod else (period * 2f - mod)
            }
        }
        when (layer.overallAnimation) {
            LayerOverallAnimation.NONE -> Unit
            LayerOverallAnimation.DRIFT -> {
                tx += sin(sec * 1.4f) * 0.032f
                ty += cos(sec * 1.1f) * 0.018f
            }
            LayerOverallAnimation.FLOAT -> {
                ty += sin(sec * 2.2f) * 0.032f
            }
            LayerOverallAnimation.ROTATE -> {
                rot += (sec * 45f) % 360f
            }
            LayerOverallAnimation.PULSE -> {
                sc *= 1f + sin(sec * 4.5f) * 0.09f
            }
            LayerOverallAnimation.SHAKE -> {
                tx += sin(sec * 26f) * 0.012f
                ty += cos(sec * 31f) * 0.009f
                rot += sin(sec * 22f) * 2.2f
            }
            LayerOverallAnimation.ZOOM_PULSE -> {
                sc *= 1f + (sin(sec * 2.4f) * 0.5f + 0.5f) * 0.16f
            }
        }
    }

    // 3. Out animation
    val outDurMs = (layer.outDurationSec.coerceIn(0.15f, 3.0f) * 1000f).toLong().coerceAtMost(durMs)
    val outStartMs = (durMs - outDurMs).coerceAtLeast(0L)
    if (layer.outAnimation != LayerOutAnimation.NONE && localMs > outStartMs) {
        val p = ((localMs - outStartMs).toFloat() / outDurMs.toFloat()).coerceIn(0f, 1f)
        val e = applyEasing(p, layer.easing)
        val ec = e.coerceIn(0f, 1.3f)
        when (layer.outAnimation) {
            LayerOutAnimation.NONE -> Unit
            LayerOutAnimation.FADE_OUT -> alpha *= (1f - ec).coerceIn(0f, 1f)
            LayerOutAnimation.ZOOM_OUT -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                sc *= (1f - 0.55f * ec).coerceAtLeast(0.1f)
            }
            LayerOutAnimation.SCALE_OUT -> sc *= (1f - 0.92f * ec).coerceAtLeast(0.05f)
            LayerOutAnimation.SLIDE_LEFT -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                tx -= ec * 0.28f
            }
            LayerOutAnimation.SLIDE_RIGHT -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                tx += ec * 0.28f
            }
            LayerOutAnimation.SLIDE_UP -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                ty -= ec * 0.24f
            }
            LayerOutAnimation.SLIDE_DOWN -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                ty += ec * 0.24f
            }
            LayerOutAnimation.BOUNCE_OUT -> {
                val pop = if (p < 0.35f) 1f + sin((p / 0.35f) * PI).toFloat() * 0.16f else (1f - (p - 0.35f) / 0.65f)
                alpha *= (1f - (p - 0.3f).coerceAtLeast(0f) / 0.7f).coerceIn(0f, 1f)
                sc *= pop.coerceAtLeast(0.08f)
            }
            LayerOutAnimation.ROTATE_OUT -> {
                alpha *= (1f - p).coerceIn(0f, 1f)
                sc *= (1f - 0.5f * ec).coerceAtLeast(0.15f)
                rot += ec * 90f
            }
        }
    }

    return LayerAnimSample(
        alpha = alpha.coerceIn(0f, 1f),
        offsetX = tx,
        offsetY = ty,
        scale = sc.coerceIn(0.05f, 4.0f),
        rotation = rot,
        typewriterProgress = typewriter.coerceIn(0f, 1f)
    )
}

/**
 * Helper to slice visible text by Unicode code points so Arabic combining marks and emojis never corrupt.
 */
fun sliceByTypewriterProgress(text: String, progress: Float): String {
    if (text.isEmpty() || progress >= 0.999f) return text
    if (progress <= 0f) return ""
    val cpCount = text.codePointCount(0, text.length)
    val target = (cpCount * progress).toInt().coerceIn(0, cpCount)
    val endIdx = text.offsetByCodePoints(0, target)
    return text.substring(0, endIdx)
}

data class PinchTransformResult(
    val x: Float,
    val y: Float,
    val scale: Float
)

/**
 * Pure math helper for two-finger pinch-to-zoom + two-finger pan anchored at the
 * gesture centroid (midpoint between fingers). Coordinates are normalized [0..1].
 */
fun computePinchZoomAroundCentroid(
    currentX: Float,
    currentY: Float,
    currentScale: Float,
    centroidX: Float,
    centroidY: Float,
    panDeltaX: Float,
    panDeltaY: Float,
    zoomFactor: Float,
    minScale: Float = 0.25f,
    maxScale: Float = 3.5f,
    minPos: Float = 0.05f,
    maxPos: Float = 0.95f
): PinchTransformResult {
    val safeZoom = if (zoomFactor.isFinite() && zoomFactor > 0f) zoomFactor else 1f
    val nextScale = (currentScale * safeZoom).coerceIn(minScale, maxScale)
    val effectiveZoom = if (currentScale > 0.0001f) nextScale / currentScale else 1f
    val nextX = (centroidX + (currentX - centroidX) * effectiveZoom + panDeltaX).coerceIn(minPos, maxPos)
    val nextY = (centroidY + (currentY - centroidY) * effectiveZoom + panDeltaY).coerceIn(minPos, maxPos)
    return PinchTransformResult(x = nextX, y = nextY, scale = nextScale)
}

/**
 * Splits an EditorLayer cleanly at [timelineMs] into two independent contiguous layers.
 * For VIDEO layers, preserves source trim offsets using clipSpeed so playback stays continuous.
 * Returns null if [timelineMs] is too close to either boundary (< 200ms).
 */
fun splitLayerAtTime(
    layer: EditorLayer,
    timelineMs: Long,
    newRightId: String = "lyr-${UUID.randomUUID().toString().take(8)}"
): Pair<EditorLayer, EditorLayer>? {
    val minPartMs = 200L
    if (timelineMs <= layer.startMs + minPartMs || timelineMs >= layer.endMs - minPartMs) return null
    val leftDurMs = timelineMs - layer.startMs
    val safeSpeed = layer.clipSpeed.coerceIn(0.25f, 4.0f)
    val leftSourceEnd = if (layer.type == LayerType.VIDEO) {
        val rawSplit = layer.sourceStartMs + (leftDurMs * safeSpeed).toLong()
        val maxEnd = if (layer.sourceEndMs > layer.sourceStartMs) layer.sourceEndMs else maxOf(layer.sourceDurationMs, rawSplit)
        rawSplit.coerceIn(layer.sourceStartMs + 100L, maxEnd.coerceAtLeast(layer.sourceStartMs + 100L))
    } else layer.sourceEndMs

    val leftKeyframes = layer.keyframes
        .filter { it.timeMs <= leftDurMs }
        .sortedBy { it.timeMs }
    val rightKeyframes = layer.keyframes
        .filter { it.timeMs >= leftDurMs }
        .map { it.copy(id = "kf-${UUID.randomUUID().toString().take(8)}", timeMs = it.timeMs - leftDurMs) }
        .sortedBy { it.timeMs }

    val left = layer.copy(
        endMs = timelineMs,
        sourceEndMs = leftSourceEnd,
        keyframes = leftKeyframes
    )
    val right = layer.copy(
        id = newRightId,
        name = "${layer.name} 2",
        startMs = timelineMs,
        sourceStartMs = if (layer.type == LayerType.VIDEO) leftSourceEnd else layer.sourceStartMs,
        keyframes = rightKeyframes
    )
    return left to right
}

/**
 * Adds or updates a keyframe on [layer] using [timelineMs] converted to layer-local time.
 * If an existing keyframe lies within [snapWindowMs], it is updated in place.
 */
fun upsertLayerKeyframe(
    layer: EditorLayer,
    timelineMs: Long,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    rotation: Float,
    opacity: Float,
    snapWindowMs: Long = 150L,
    newId: String = "kf-${UUID.randomUUID().toString().take(8)}"
): EditorLayer {
    val durMs = (layer.endMs - layer.startMs).coerceAtLeast(100L)
    val localMs = (timelineMs - layer.startMs).coerceIn(0L, durMs)
    val existing = layer.keyframes.firstOrNull { kotlin.math.abs(it.timeMs - localMs) <= snapWindowMs }
    val clampedX = offsetX.coerceIn(-0.5f, 0.5f)
    val clampedY = offsetY.coerceIn(-0.5f, 0.5f)
    val clampedScale = scale.coerceIn(0.25f, 3.5f)
    val clampedRot = rotation.coerceIn(-180f, 180f)
    val clampedOpacity = opacity.coerceIn(0f, 1f)
    val nextList = if (existing != null) {
        layer.keyframes.map {
            if (it.id == existing.id) {
                it.copy(
                    offsetX = clampedX,
                    offsetY = clampedY,
                    scale = clampedScale,
                    rotation = clampedRot,
                    opacity = clampedOpacity
                )
            } else it
        }
    } else {
        layer.keyframes + Keyframe(
            id = newId,
            timeMs = localMs,
            offsetX = clampedX,
            offsetY = clampedY,
            scale = clampedScale,
            rotation = clampedRot,
            opacity = clampedOpacity
        )
    }
    return layer.copy(keyframes = nextList.sortedBy { it.timeMs })
}

/**
 * Removes a single keyframe from [layer] by its identifier.
 */
fun removeLayerKeyframeById(layer: EditorLayer, keyframeId: String): EditorLayer =
    layer.copy(keyframes = layer.keyframes.filterNot { it.id == keyframeId })

/**
 * Shifts a layer's timeline window [startMs..endMs] by [deltaMs] while keeping duration intact
 * and clamping inside [0..totalDurationMs].
 */
fun slipLayerWindow(
    layer: EditorLayer,
    deltaMs: Long,
    totalDurationMs: Long
): EditorLayer {
    val safeTotal = totalDurationMs.coerceAtLeast(500L)
    val dur = (layer.endMs - layer.startMs).coerceIn(200L, safeTotal)
    val nextStart = (layer.startMs + deltaMs).coerceIn(0L, (safeTotal - dur).coerceAtLeast(0L))
    return layer.copy(startMs = nextStart, endMs = nextStart + dur)
}

/**
 * Slips a VIDEO layer's internal source window [sourceStartMs..sourceEndMs] within [0..sourceDurationMs]
 * without moving the layer on the timeline.
 */
fun slipLayerSource(
    layer: EditorLayer,
    deltaSourceMs: Long
): EditorLayer {
    if (layer.type != LayerType.VIDEO) return layer
    val totalSrc = layer.sourceDurationMs.coerceAtLeast(layer.sourceEndMs).coerceAtLeast(500L)
    val currentEnd = if (layer.sourceEndMs > layer.sourceStartMs) layer.sourceEndMs.coerceAtMost(totalSrc) else totalSrc
    val span = (currentEnd - layer.sourceStartMs).coerceIn(200L, totalSrc)
    val nextStart = (layer.sourceStartMs + deltaSourceMs).coerceIn(0L, (totalSrc - span).coerceAtLeast(0L))
    return layer.copy(
        sourceStartMs = nextStart,
        sourceEndMs = nextStart + span,
        sourceDurationMs = totalSrc
    )
}

data class HandleTransformDelta(
    val scale: Float,
    val rotationDeg: Float
)

/**
 * Computes new scale and rotation for a single-finger corner handle drag around a layer center.
 */
fun computeSingleFingerHandleTransform(
    centerX: Float,
    centerY: Float,
    prevPointerX: Float,
    prevPointerY: Float,
    nextPointerX: Float,
    nextPointerY: Float,
    currentScale: Float,
    currentRotationDeg: Float,
    updateScale: Boolean,
    updateRotation: Boolean,
    minScale: Float = 0.25f,
    maxScale: Float = 3.5f
): HandleTransformDelta {
    val prevDist = hypot((prevPointerX - centerX).toDouble(), (prevPointerY - centerY).toDouble()).toFloat()
    val nextDist = hypot((nextPointerX - centerX).toDouble(), (nextPointerY - centerY).toDouble()).toFloat()
    val newScale = if (updateScale && prevDist > 12f) {
        (currentScale * (nextDist / prevDist)).coerceIn(minScale, maxScale)
    } else currentScale

    val newRotation = if (updateRotation && prevDist > 12f && nextDist > 12f) {
        val prevAngle = Math.toDegrees(atan2((prevPointerY - centerY).toDouble(), (prevPointerX - centerX).toDouble())).toFloat()
        val nextAngle = Math.toDegrees(atan2((nextPointerY - centerY).toDouble(), (nextPointerX - centerX).toDouble())).toFloat()
        var delta = nextAngle - prevAngle
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        var normalized = currentRotationDeg + delta
        while (normalized > 180f) normalized -= 360f
        while (normalized < -180f) normalized += 360f
        normalized
    } else currentRotationDeg

    return HandleTransformDelta(scale = newScale, rotationDeg = newRotation)
}

