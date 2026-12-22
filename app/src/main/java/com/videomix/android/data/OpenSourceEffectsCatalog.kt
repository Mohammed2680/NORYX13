package com.videomix.android.data

import com.videomix.android.domain.EditorEffect

/**
 * Curated offline Open-Source GLSL Video Effects Catalog inspired by verified GitHub repositories:
 * - MasayukiSuda/GPUVideo-android (MIT)
 * - CyberAgent/android-gpuimage (Apache 2.0)
 * - glslify/glsl-halftone (MIT)
 * - mattdesl/glsl-crosshatch-filter (MIT)
 * - genekogan/Processing-Shader-Examples (MIT)
 *
 * Every entry maps 1:1 to a real OpenGL ES 2.0 shader stage inside [VisualEffectsGlEffect].
 */
data class OpenSourceEffectMeta(
    val effect: EditorEffect,
    val sourceRepo: String,
    val license: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val isScaleCapable: Boolean = false,
    val isSpeedCapable: Boolean = false,
    val isColorCapable: Boolean = false
)

object OpenSourceEffectsCatalog {

    val entries: List<OpenSourceEffectMeta> = listOf(
        OpenSourceEffectMeta(
            effect = EditorEffect.HALFTONE,
            sourceRepo = "glslify/glsl-halftone",
            license = "MIT",
            descriptionAr = "شبكة نقاط طباعة كلاسيكية تحاكي المجلات والكوميكس.",
            descriptionEn = "Classic print halftone dot raster inspired by Stefan Gustavson.",
            isScaleCapable = true,
            isColorCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.CROSSHATCH,
            sourceRepo = "mattdesl/glsl-crosshatch-filter",
            license = "MIT",
            descriptionAr = "تظليل بخطوط متقاطعة حسب سطوع الصورة كرسومات الحبر.",
            descriptionEn = "Luminance-driven ink crosshatching shader.",
            isScaleCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.SWIRL,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "تشويه دوامي سلس حول منتصف الإطار مع تحكم بالقطر.",
            descriptionEn = "Smooth rotational vortex warp centered on the frame.",
            isScaleCapable = true,
            isSpeedCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.KALEIDOSCOPE,
            sourceRepo = "MasayukiSuda/GPUVideo-android",
            license = "MIT",
            descriptionAr = "انعكاس متماثل متعدد الأضلاع بتأثير المشكال البصري.",
            descriptionEn = "Multi-segment polar mirror kaleidoscope distortion.",
            isScaleCapable = true,
            isSpeedCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.EMBOSS,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "نقش بارز بمصفوفة التواء 3×3 يبرز العمق والسطوح.",
            descriptionEn = "3x3 convolution relief emboss highlighting surface edges.",
            isScaleCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.SKETCH,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "تحويل الفيديو إلى رسم يدوي بالقلم الرصاص عبر كشف الحواف.",
            descriptionEn = "Pencil sketch conversion using inverted luminance edge detection.",
            isScaleCapable = true,
            isColorCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.SEPIA,
            sourceRepo = "MasayukiSuda/GPUVideo-android",
            license = "MIT",
            descriptionAr = "مصفوفة ألوان دافئة كلاسيكية بطابع الصور القديمة.",
            descriptionEn = "Classic warm sepia tone transformation matrix."
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.POSTERIZE,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "تقليل مستويات الألوان للحصول على مظهر بوستر فني جريء.",
            descriptionEn = "Color quantization creating crisp flat poster bands.",
            isScaleCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.SOLARIZE,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "عكس القيم اللونية الساطعة فقط بتأثير سريالي مميز.",
            descriptionEn = "Partial luminance inversion above a tunable threshold.",
            isScaleCapable = true
        ),
        OpenSourceEffectMeta(
            effect = EditorEffect.ZOOM_BLUR,
            sourceRepo = "CyberAgent/android-gpuimage",
            license = "Apache 2.0",
            descriptionAr = "تمويه حركة شعاعي منطلق من المركز لمنح إحساس بالسرعة.",
            descriptionEn = "Radial zoom motion blur emanating from frame center.",
            isScaleCapable = true
        )
    )

    val allEffects: List<EditorEffect> = entries.map { it.effect }

    private val byEffect: Map<EditorEffect, OpenSourceEffectMeta> = entries.associateBy { it.effect }

    fun find(effect: EditorEffect): OpenSourceEffectMeta? = byEffect[effect]

    fun search(query: String, labelProvider: (EditorEffect) -> String): List<OpenSourceEffectMeta> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return entries
        return entries.filter { meta ->
            labelProvider(meta.effect).lowercase().contains(q) ||
                meta.effect.name.lowercase().contains(q) ||
                meta.sourceRepo.lowercase().contains(q) ||
                meta.descriptionAr.lowercase().contains(q) ||
                meta.descriptionEn.lowercase().contains(q)
        }
    }
}
