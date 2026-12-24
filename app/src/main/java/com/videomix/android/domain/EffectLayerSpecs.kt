package com.videomix.android.domain

import kotlin.math.abs

/**
 * Pure domain specification for independent FX Layers on the timeline.
 * Decouples UI controls, default parameters, and category taxonomy from both
 * the Compose preview renderer and the OpenGL ES 2.0 export shader node.
 */
data class EffectParamSpec(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float,
    val step: Float = 0f,
    val isInteger: Boolean = false,
    val unitSuffix: String = ""
)

data class EffectCategorySpec(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val effects: List<EditorEffect>,
    val accentStartHex: Long,
    val accentEndHex: Long
)

data class EffectLayerBox(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val rotationDeg: Float
)

object EffectLayerSpecs {

    const val PARAM_BLOCK_SIZE = "blockSize"
    const val PARAM_BLUR_RADIUS = "blurRadius"
    const val PARAM_INTENSITY = "intensity"
    const val PARAM_SCALE = "scale"
    const val PARAM_SPEED = "speed"
    const val PARAM_THRESHOLD = "threshold"
    const val PARAM_LEVELS = "levels"

    val categories: List<EffectCategorySpec> = listOf(
        EffectCategorySpec(
            id = "basic",
            labelAr = "التأثيرات الأساسية",
            labelEn = "Basic Effects",
            effects = listOf(EditorEffect.BLUR, EditorEffect.PIXELATE),
            accentStartHex = 0xFF90A4AE,
            accentEndHex = 0xFF546E7A
        ),
        EffectCategorySpec(
            id = "shake",
            labelAr = "هز وحركة",
            labelEn = "Shake & Motion",
            effects = listOf(
                EditorEffect.SHAKE,
                EditorEffect.HORROR_SHAKE,
                EditorEffect.OVERALL_ANIMATION,
                EditorEffect.SWING,
                EditorEffect.ZOOM,
                EditorEffect.POP_OUT,
                EditorEffect.MOVING_LAYOUT
            ),
            accentStartHex = 0xFF4FC3F7,
            accentEndHex = 0xFF0288D1
        ),
        EffectCategorySpec(
            id = "color",
            labelAr = "انعكاس اللون",
            labelEn = "Color & Light",
            effects = listOf(
                EditorEffect.COLOR_INVERT,
                EditorEffect.GOOD_VIBES,
                EditorEffect.COLOR_ISOLATION,
                EditorEffect.AUTO_HDR,
                EditorEffect.GLOW,
                EditorEffect.LIGHT_FLASH,
                EditorEffect.FADE
            ),
            accentStartHex = 0xFFAB47BC,
            accentEndHex = 0xFF5E35B1
        ),
        EffectCategorySpec(
            id = "github_glsl",
            labelAr = "مكتبة جيت هاب (GPU)",
            labelEn = "GitHub GLSL",
            effects = listOf(
                EditorEffect.HALFTONE,
                EditorEffect.CROSSHATCH,
                EditorEffect.SWIRL,
                EditorEffect.KALEIDOSCOPE,
                EditorEffect.EMBOSS,
                EditorEffect.SKETCH,
                EditorEffect.SEPIA,
                EditorEffect.POSTERIZE,
                EditorEffect.SOLARIZE,
                EditorEffect.ZOOM_BLUR
            ),
            accentStartHex = 0xFF00ACC1,
            accentEndHex = 0xFF6A1B9A
        ),
        EffectCategorySpec(
            id = "masks",
            labelAr = "أقنعة ومكبر",
            labelEn = "Masks & Optics",
            effects = listOf(
                EditorEffect.SHAPE_MASK,
                EditorEffect.LINEAR_MASK,
                EditorEffect.MAGNIFIER,
                EditorEffect.CUBE_3D,
                EditorEffect.VIGNETTE
            ),
            accentStartHex = 0xFFEC407A,
            accentEndHex = 0xFFAD1457
        ),
        EffectCategorySpec(
            id = "distort",
            labelAr = "تموج ومرايا",
            labelEn = "Warp & Mirror",
            effects = listOf(
                EditorEffect.RIPPLE,
                EditorEffect.FISHEYE,
                EditorEffect.MIRROR,
                EditorEffect.MIRROR_WARP,
                EditorEffect.WAVE_WARP,
                EditorEffect.SLICE
            ),
            accentStartHex = 0xFF26A69A,
            accentEndHex = 0xFF00695C
        ),
        EffectCategorySpec(
            id = "digital",
            labelAr = "رقمي وفيلم",
            labelEn = "Digital & VHS",
            effects = listOf(
                EditorEffect.GLITCH,
                EditorEffect.RGB_SPLIT,
                EditorEffect.VHS,
                EditorEffect.FILM_GRAIN,
                EditorEffect.OUTLINE,
                EditorEffect.SHARPEN
            ),
            accentStartHex = 0xFFFF7043,
            accentEndHex = 0xFFD84315
        )
    )

    fun categoryForEffect(effect: EditorEffect): EffectCategorySpec {
        return categories.firstOrNull { effect in it.effects } ?: categories.first()
    }

    fun categoryById(id: String): EffectCategorySpec {
        return categories.firstOrNull { it.id == id } ?: categories.first()
    }

    fun paramSpecsFor(effect: EditorEffect): List<EffectParamSpec> = when (effect) {
        EditorEffect.PIXELATE -> listOf(
            EffectParamSpec(
                key = PARAM_BLOCK_SIZE,
                labelAr = "مقاس البلوك",
                labelEn = "Block Size",
                min = 5f,
                max = 20f,
                defaultValue = 10f,
                step = 1f,
                isInteger = true
            )
        )
        EditorEffect.BLUR -> listOf(
            EffectParamSpec(
                key = PARAM_BLUR_RADIUS,
                labelAr = "قوة التمويه الضبابي",
                labelEn = "Blur Strength",
                min = 2f,
                max = 30f,
                defaultValue = 14f,
                step = 1f,
                isInteger = true
            )
        )
        EditorEffect.POSTERIZE -> listOf(
            EffectParamSpec(
                key = PARAM_LEVELS,
                labelAr = "مستويات الألوان",
                labelEn = "Color Levels",
                min = 2f,
                max = 12f,
                defaultValue = 4f,
                step = 1f,
                isInteger = true
            ),
            EffectParamSpec(
                key = PARAM_INTENSITY,
                labelAr = "الشدة",
                labelEn = "Strength",
                min = 0.05f,
                max = 1f,
                defaultValue = 0.85f,
                unitSuffix = "%"
            )
        )
        EditorEffect.SOLARIZE -> listOf(
            EffectParamSpec(
                key = PARAM_THRESHOLD,
                labelAr = "العتبة الضوئية",
                labelEn = "Threshold",
                min = 0.1f,
                max = 0.9f,
                defaultValue = 0.5f,
                unitSuffix = "%"
            ),
            EffectParamSpec(
                key = PARAM_INTENSITY,
                labelAr = "الشدة",
                labelEn = "Strength",
                min = 0.05f,
                max = 1f,
                defaultValue = 0.85f,
                unitSuffix = "%"
            )
        )
        EditorEffect.SWIRL,
        EditorEffect.KALEIDOSCOPE,
        EditorEffect.RIPPLE,
        EditorEffect.WAVE_WARP,
        EditorEffect.GLITCH,
        EditorEffect.RGB_SPLIT,
        EditorEffect.VHS,
        EditorEffect.FILM_GRAIN -> listOf(
            EffectParamSpec(
                key = PARAM_INTENSITY,
                labelAr = "الشدة",
                labelEn = "Strength",
                min = 0.05f,
                max = 1f,
                defaultValue = 0.72f,
                unitSuffix = "%"
            ),
            EffectParamSpec(
                key = PARAM_SCALE,
                labelAr = "المقياس / التكرار",
                labelEn = "Scale",
                min = 0.1f,
                max = 1f,
                defaultValue = 0.5f,
                unitSuffix = "%"
            ),
            EffectParamSpec(
                key = PARAM_SPEED,
                labelAr = "السرعة",
                labelEn = "Speed",
                min = 0.2f,
                max = 3.0f,
                defaultValue = 1.0f,
                unitSuffix = "×"
            )
        )
        EditorEffect.HALFTONE,
        EditorEffect.CROSSHATCH,
        EditorEffect.EMBOSS,
        EditorEffect.SKETCH,
        EditorEffect.ZOOM_BLUR,
        EditorEffect.FISHEYE,
        EditorEffect.SLICE,
        EditorEffect.MAGNIFIER,
        EditorEffect.OUTLINE -> listOf(
            EffectParamSpec(
                key = PARAM_INTENSITY,
                labelAr = "الشدة",
                labelEn = "Strength",
                min = 0.05f,
                max = 1f,
                defaultValue = 0.75f,
                unitSuffix = "%"
            ),
            EffectParamSpec(
                key = PARAM_SCALE,
                labelAr = "المقياس / التكرار",
                labelEn = "Scale",
                min = 0.1f,
                max = 1f,
                defaultValue = 0.5f,
                unitSuffix = "%"
            )
        )
        else -> listOf(
            EffectParamSpec(
                key = PARAM_INTENSITY,
                labelAr = "شدة التأثير",
                labelEn = "Effect Strength",
                min = 0.05f,
                max = 1f,
                defaultValue = 0.8f,
                unitSuffix = "%"
            )
        )
    }

    fun defaultParamsFor(effect: EditorEffect): Map<String, Float> {
        return paramSpecsFor(effect).associate { it.key to it.defaultValue }
    }

    fun resolveParam(layer: EditorLayer, key: String, fallback: Float): Float {
        val raw = layer.effectParams[key]
        if (raw != null && raw.isFinite()) return raw
        val fx = layer.style.visualEffect
        if (fx != null) {
            val spec = paramSpecsFor(fx).firstOrNull { it.key == key }
            if (spec != null) {
                return when (key) {
                    PARAM_INTENSITY -> layer.style.effectIntensity.coerceIn(spec.min, spec.max)
                    PARAM_SCALE -> layer.style.effectScale.coerceIn(spec.min, spec.max)
                    PARAM_SPEED -> layer.style.effectSpeed.coerceIn(spec.min, spec.max)
                    PARAM_BLOCK_SIZE -> (5f + layer.style.effectScale.coerceIn(0f, 1f) * 15f).coerceIn(5f, 20f)
                    PARAM_BLUR_RADIUS -> (2f + layer.style.effectIntensity.coerceIn(0f, 1f) * 28f).coerceIn(2f, 30f)
                    else -> spec.defaultValue
                }
            }
        }
        return fallback
    }

    /**
     * Normalized bounding box (center + width/height in 0..1 canvas space) shared identically
     * between Jetpack Compose preview overlay, drag/resize handles, and GLSL export shader.
     */
    fun computeBox(layer: EditorLayer, sample: LayerAnimSample, canvasW: Float, canvasH: Float): EffectLayerBox {
        val safeW = canvasW.coerceAtLeast(1f)
        val safeH = canvasH.coerceAtLeast(1f)
        val totalScale = (layer.scale * sample.scale).coerceIn(0.15f, 4.0f)
        val baseW = (layer.effectWidthFraction.coerceIn(0.10f, 1.0f) * totalScale * safeW).coerceIn(24f, safeW * 2.5f)
        val baseH = (layer.effectHeightFraction.coerceIn(0.10f, 1.0f) * totalScale * safeH).coerceIn(24f, safeH * 2.5f)
        val cx = (layer.x + sample.offsetX).coerceIn(-0.4f, 1.4f) * safeW
        val cy = (layer.y + sample.offsetY).coerceIn(-0.4f, 1.4f) * safeH
        val rot = layer.rotation + sample.rotation
        return EffectLayerBox(
            centerX = cx,
            centerY = cy,
            width = baseW,
            height = baseH,
            rotationDeg = if (rot.isFinite()) rot else 0f
        )
    }

    /**
     * Formats a timeline label matching the reference style: "<Category> - <EffectName>".
     */
    fun formatTimelineLabel(layer: EditorLayer, effectLabel: String, isArabic: Boolean): String {
        val cat = categoryById(layer.effectCategoryId)
        val catLabel = if (isArabic) cat.labelAr else cat.labelEn
        return "$catLabel - $effectLabel"
    }

    /**
     * Ensures block size always stays in [5..20] and converts to pixel cell size relative to frame width.
     */
    fun mosaicCellPx(blockSize: Float, frameWidthPx: Float): Float {
        val clamped = if (blockSize.isFinite()) blockSize.coerceIn(5f, 20f) else 10f
        val safeW = frameWidthPx.coerceAtLeast(64f)
        // At blockSize=5 -> fine mosaic (~1/48 of frame width); at blockSize=20 -> bold blocks (~1/12 of frame width)
        return (safeW * (0.009f + (clamped - 5f) / 15f * 0.056f)).coerceAtLeast(3f)
    }

    /**
     * Maps normalized effect shader ID used inside LocalizedEffectLayerGlEffect.
     */
    fun shaderEffectId(effect: EditorEffect?): Int = when (effect) {
        EditorEffect.BLUR -> 1
        EditorEffect.PIXELATE -> 2
        EditorEffect.COLOR_INVERT -> 3
        EditorEffect.SEPIA -> 4
        EditorEffect.POSTERIZE -> 5
        EditorEffect.SOLARIZE -> 6
        EditorEffect.SWIRL -> 7
        EditorEffect.KALEIDOSCOPE -> 8
        EditorEffect.HALFTONE -> 9
        EditorEffect.CROSSHATCH -> 10
        EditorEffect.EMBOSS -> 11
        EditorEffect.SKETCH -> 12
        EditorEffect.ZOOM_BLUR -> 13
        EditorEffect.RGB_SPLIT -> 14
        EditorEffect.GLITCH -> 15
        EditorEffect.VHS -> 16
        EditorEffect.RIPPLE -> 17
        EditorEffect.WAVE_WARP -> 18
        EditorEffect.FISHEYE -> 19
        EditorEffect.MIRROR, EditorEffect.MIRROR_WARP -> 20
        EditorEffect.SLICE -> 21
        EditorEffect.MAGNIFIER -> 22
        EditorEffect.OUTLINE -> 23
        EditorEffect.SHARPEN -> 24
        EditorEffect.FILM_GRAIN -> 25
        EditorEffect.GLOW -> 26
        EditorEffect.VIGNETTE -> 27
        EditorEffect.LIGHT_FLASH, EditorEffect.FADE -> 28
        EditorEffect.COLOR_ISOLATION -> 29
        EditorEffect.GOOD_VIBES -> 30
        EditorEffect.AUTO_HDR -> 31
        EditorEffect.SHAPE_MASK -> 32
        EditorEffect.LINEAR_MASK -> 33
        else -> 1 // Default to real Blur for motion/generic FX layers
    }

    fun maskShapeId(shape: LayerMaskShape): Int = when (shape) {
        LayerMaskShape.RECTANGLE -> 0
        LayerMaskShape.ROUNDED -> 1
        LayerMaskShape.CIRCLE -> 2
        LayerMaskShape.OVAL -> 3
        LayerMaskShape.HEART -> 4
        LayerMaskShape.STAR -> 5
        LayerMaskShape.DIAMOND -> 6
        LayerMaskShape.TRIANGLE -> 7
    }

    fun formatParamValue(spec: EffectParamSpec, value: Float): String {
        val safe = if (value.isFinite()) value.coerceIn(spec.min, spec.max) else spec.defaultValue
        return when {
            spec.isInteger -> "${safe.toInt()}"
            spec.unitSuffix == "%" -> "${(safe * 100f).toInt()}%"
            spec.unitSuffix == "×" -> String.format(java.util.Locale.US, "%.1f×", safe)
            abs(spec.max - spec.min) <= 2f -> String.format(java.util.Locale.US, "%.2f", safe)
            else -> String.format(java.util.Locale.US, "%.1f", safe)
        }
    }
}
