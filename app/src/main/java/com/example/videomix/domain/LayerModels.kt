package com.example.videomix.domain

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Serializable
enum class LayerType {
    TEXT, IMAGE, VIDEO, STICKER, LINE, DRAWING, EFFECT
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
    val sizeEnvelopeStart: Float = 1.0f,
    val sizeEnvelopeMid: Float = 1.0f,
    val sizeEnvelopeEnd: Float = 1.0f,
    val bold: Boolean = false
)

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
    val strokes: List<LayerDrawingStroke> = emptyList()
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
