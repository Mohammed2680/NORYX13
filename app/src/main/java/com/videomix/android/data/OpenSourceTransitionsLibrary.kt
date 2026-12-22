package com.videomix.android.data

import com.videomix.android.domain.EditorTransition

enum class TransitionLibraryCategory(val titleAr: String, val titleEn: String) {
    ALL("الكل", "All"),
    THREE_D("3D", "3D"),
    SLIDE("عرض تقديمي", "Slide & Wipe"),
    FADE_LIGHT("تلاشي وضوء", "Fade & Light"),
    GEOMETRIC("هندسي", "Geometric"),
    SENTIMENTAL("عاطفي", "Sentimental"),
    DISTORTION("تشويه وحركة", "Motion & FX")
}

data class OpenSourceTransitionSpec(
    val id: String,
    val transition: EditorTransition,
    val titleAr: String,
    val titleEn: String,
    val category: TransitionLibraryCategory,
    val glslName: String,
    val author: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val defaultDurationSec: Float = 0.8f,
    val license: String = "MIT",
    val sourceRepo: String = "github.com/gl-transitions/gl-transitions"
)

/**
 * Curated open-source video transitions library modeled after gl-transitions (MIT License).
 * Every entry maps 1:1 to a real EditorTransition enum value with offline animated previews.
 */
object OpenSourceTransitionsLibrary {
    const val SOURCE_ATTRIBUTION = "gl-transitions · MIT License (github.com/gl-transitions/gl-transitions)"
    val durationPresets = listOf(0.5f, 1.0f, 1.5f, 2.0f)

    val all: List<OpenSourceTransitionSpec> = listOf(
        // Fade & Light
        OpenSourceTransitionSpec("fade", EditorTransition.FADE, "تلاشي", "Fade", TransitionLibraryCategory.FADE_LIGHT, "fade", "gre", "تلاشي ناعم متدرج بين المقطعين", "Smooth opacity cross-fade", 0.7f),
        OpenSourceTransitionSpec("dissolve", EditorTransition.DISSOLVE, "ذوبان", "Dissolve", TransitionLibraryCategory.FADE_LIGHT, "fadecolor", "gre", "ذوبان متوازن ناعم", "Balanced soft dissolve", 0.8f),
        OpenSourceTransitionSpec("dip_black", EditorTransition.DIP_BLACK, "تلاشي للأسود", "Dip to Black", TransitionLibraryCategory.FADE_LIGHT, "fadegrayscale", "gre", "انطفاء للأسود ثم ظهور المقطع التالي", "Fade down to black then reveal next", 0.9f),
        OpenSourceTransitionSpec("dip_white", EditorTransition.DIP_WHITE, "تلاشي للأبيض", "Dip to White", TransitionLibraryCategory.FADE_LIGHT, "fadecolor", "gre", "إضاءة للأبيض ثم إظهار التالي", "Bright fade through white", 0.7f),
        OpenSourceTransitionSpec("light_leak", EditorTransition.LIGHT_LEAK, "تسرب ضوئي", "Light Leak", TransitionLibraryCategory.FADE_LIGHT, "burn", "kp", "توهج ضوئي دافئ سينمائي", "Warm cinematic light leak burn", 0.9f),
        OpenSourceTransitionSpec("flash", EditorTransition.FLASH, "وميض", "Flash", TransitionLibraryCategory.FADE_LIGHT, "LinearBlur", "gre", "وميض سريع خاطف بين اللقطات", "Quick bright camera flash", 0.5f),
        OpenSourceTransitionSpec("blur", EditorTransition.BLUR, "تمويه", "Blur", TransitionLibraryCategory.FADE_LIGHT, "LinearBlur", "gre", "انتقال ضبابي سلس", "Smooth defocused blur cross", 0.8f),

        // 3D
        OpenSourceTransitionSpec("cube_3d", EditorTransition.CUBE_3D, "مكعب 3D", "3D Cube", TransitionLibraryCategory.THREE_D, "cube", "gre", "دوران منظور ثلاثي الأبعاد كالمكعب", "3D perspective cube rotation", 1.0f),
        OpenSourceTransitionSpec("doorway", EditorTransition.DOORWAY, "بوابة 3D", "Doorway", TransitionLibraryCategory.THREE_D, "doorway", "gre", "فتح بابين ثلاثيي الأبعاد للمشهد التالي", "Perspective double doorway split", 1.0f),
        OpenSourceTransitionSpec("page_curl", EditorTransition.PAGE_CURL, "قلب صفحة", "Page Curl", TransitionLibraryCategory.THREE_D, "InvertedPageCurl", "Hewlett-Packard", "طي المشهد كصفحة كتاب", "Smooth page turn reveal", 1.1f),
        OpenSourceTransitionSpec("flip_3d", EditorTransition.FLIP_3D, "انقلاب 3D", "3D Flip", TransitionLibraryCategory.THREE_D, "flip", "gl-transitions", "انقلاب أفقي ثلاثي الأبعاد", "Horizontal 3D card flip", 0.9f),

        // Slide & Wipe
        OpenSourceTransitionSpec("slide", EditorTransition.SLIDE, "انزلاق", "Slide", TransitionLibraryCategory.SLIDE, "directional", "gre", "انزلاق المقطع الجديد فوق السابق", "Slide next clip over previous", 0.6f),
        OpenSourceTransitionSpec("push", EditorTransition.PUSH, "دفع", "Push", TransitionLibraryCategory.SLIDE, "directional", "gre", "دفع المقطع السابق للخارج", "Push previous clip out smoothly", 0.6f),
        OpenSourceTransitionSpec("wipe", EditorTransition.WIPE, "مسح", "Wipe", TransitionLibraryCategory.SLIDE, "directionalwipe", "gre", "مسح مستقيم من الحافة للحافة", "Clean straight edge wipe", 0.7f),
        OpenSourceTransitionSpec("directional_wipe", EditorTransition.DIRECTIONAL_WIPE, "مسح اتجاهي", "Directional Wipe", TransitionLibraryCategory.SLIDE, "directionalwipe", "gre", "مسح مائل ناعم الحواف", "Soft diagonal directional wipe", 0.8f),
        OpenSourceTransitionSpec("window_slice", EditorTransition.WINDOW_SLICE, "شرائح نافذة", "Window Slice", TransitionLibraryCategory.SLIDE, "windowslice", "gre", "تبديل عبر شرائح رأسية متتابعة", "Venetian vertical slice reveal", 0.9f),
        OpenSourceTransitionSpec("split_horizontal", EditorTransition.SPLIT_HORIZONTAL, "انشقاق أفقي", "Horizontal Split", TransitionLibraryCategory.SLIDE, "split", "gl-transitions", "انقسام من المنتصف للأعلى والأسفل", "Center split opening top and bottom", 0.8f),

        // Geometric
        OpenSourceTransitionSpec("circle_crop", EditorTransition.CIRCLE_CROP, "قص دائري", "Circle Crop", TransitionLibraryCategory.GEOMETRIC, "circlecrop", "gre", "توسع دائري يكشف المشهد القادم", "Expanding iris circle crop", 0.9f),
        OpenSourceTransitionSpec("radial", EditorTransition.RADIAL, "شعاعي دائري", "Radial", TransitionLibraryCategory.GEOMETRIC, "radial", "Xaychru", "مسح دائري كعقرب الساعة", "Clock-hand radial sweep", 0.9f),
        OpenSourceTransitionSpec("pixelize", EditorTransition.PIXELIZE, "تقطيع بكسل", "Pixelize", TransitionLibraryCategory.GEOMETRIC, "pixelize", "gre", "تبديل إلى مربعات بكسل رقمية", "Mosaic pixel block transition", 0.8f),

        // Sentimental
        OpenSourceTransitionSpec("heart", EditorTransition.HEART, "قلب", "Heart", TransitionLibraryCategory.SENTIMENTAL, "heart", "gre", "توسع بشكل قلب رومانسي", "Romantic expanding heart mask", 1.1f),
        OpenSourceTransitionSpec("dreamy", EditorTransition.DREAMY, "حالم", "Dreamy", TransitionLibraryCategory.SENTIMENTAL, "Dreamy", "mikolalysenko", "موجة ناعمة حالمة متوهجة", "Soft wavy dreamy crossfade", 1.2f),

        // Motion & Distortion
        OpenSourceTransitionSpec("zoom", EditorTransition.ZOOM, "تكبير", "Zoom", TransitionLibraryCategory.DISTORTION, "ZoomInCircles", "dycm8009", "تقريب متدرج نحو المشهد التالي", "Punchy zoom-in reveal", 0.6f),
        OpenSourceTransitionSpec("cross_zoom", EditorTransition.CROSS_ZOOM, "زوم متقاطع", "Cross Zoom", TransitionLibraryCategory.DISTORTION, "CrossZoom", "rectalogic", "اندفاع سريع بضبابية حركة", "High-energy radial cross zoom", 0.7f),
        OpenSourceTransitionSpec("spin", EditorTransition.SPIN, "دوران", "Spin", TransitionLibraryCategory.DISTORTION, "rotate_scale_fade", "Fernando Kuteken", "دوران وتصغير مع تلاشي", "Smooth spin scale dissolve", 0.8f),
        OpenSourceTransitionSpec("ripple", EditorTransition.RIPPLE, "تموج ماء", "Ripple", TransitionLibraryCategory.DISTORTION, "ripple", "gre", "دوائر تموج مائية تنبض للمركز", "Concentric liquid ripple wave", 1.0f),
        OpenSourceTransitionSpec("swirl", EditorTransition.SWIRL, "دوامة", "Swirl", TransitionLibraryCategory.DISTORTION, "Swirl", "Sergey Kosarevsky", "التفاف دوامي ديناميكي", "Dynamic vortex swirl morph", 1.0f),
        OpenSourceTransitionSpec("glitch_memories", EditorTransition.GLITCH_MEMORIES, "تشويش رقمي", "Glitch", TransitionLibraryCategory.DISTORTION, "GlitchMemories", "Gunnar Roth", "انزلاق لوني رقمي متقطع", "RGB chromatic glitch jump", 0.6f)
    )

    fun byTransition(transition: EditorTransition): OpenSourceTransitionSpec {
        return all.firstOrNull { it.transition == transition } ?: all.first()
    }

    fun filter(
        category: TransitionLibraryCategory,
        query: String = ""
    ): List<OpenSourceTransitionSpec> {
        val q = query.trim().lowercase()
        return all.filter { spec ->
            val catOk = category == TransitionLibraryCategory.ALL || spec.category == category
            val qOk = q.isEmpty() ||
                spec.titleAr.lowercase().contains(q) ||
                spec.titleEn.lowercase().contains(q) ||
                spec.glslName.lowercase().contains(q) ||
                spec.descriptionAr.lowercase().contains(q) ||
                spec.descriptionEn.lowercase().contains(q)
            catOk && qOk
        }
    }
}
