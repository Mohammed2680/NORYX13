package com.videomix.android.domain

import kotlinx.serialization.Serializable

/**
 * Categorized color tint / filter catalog matching the reference `صبغة اللون` browser.
 * Every filter produces real mathematical color adjustments shared by live preview & GPU export.
 */
@Serializable
data class ColorFilterCategory(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val previewStartHex: Long,
    val previewEndHex: Long,
    val presets: List<ColorFilterPreset>
)

@Serializable
data class ColorFilterPreset(
    val id: String,
    val categoryId: String,
    val labelAr: String,
    val labelEn: String,
    val swatchStartHex: Long,
    val swatchEndHex: Long,
    val adjustment: ColorAdjustments
)

object ColorFilterCatalog {

    val categories: List<ColorFilterCategory> = listOf(
        ColorFilterCategory(
            id = "none",
            labelAr = "لا شيء",
            labelEn = "None",
            previewStartHex = 0xFF3A3A44,
            previewEndHex = 0xFF565664,
            presets = listOf(
                ColorFilterPreset("none", "none", "أصلي", "Original", 0xFF454550, 0xFF606070, ColorAdjustments())
            )
        ),
        ColorFilterCategory(
            id = "low_sat",
            labelAr = "تشبع لوني منخفض",
            labelEn = "Low Saturation",
            previewStartHex = 0xFF7D857B,
            previewEndHex = 0xFFA2A89C,
            presets = listOf(
                ColorFilterPreset("l01", "low_sat", "L01 خافت", "L01 Soft", 0xFF7F8880, 0xFFB0B7AB, ColorAdjustments(saturation = 0.58, contrast = 1.04, brightness = 0.04)),
                ColorFilterPreset("l02", "low_sat", "L02 ضبابي", "L02 Mist", 0xFF8C9296, 0xFFBDC4C9, ColorAdjustments(saturation = 0.42, contrast = 0.94, brightness = 0.07, lift = 0.08)),
                ColorFilterPreset("l03", "low_sat", "L03 رملي", "L03 Sand", 0xFF9C8F7C, 0xFFC7B89E, ColorAdjustments(saturation = 0.52, temperature = 0.22, lift = 0.05)),
                ColorFilterPreset("l04", "low_sat", "L04 هادئ", "L04 Calm", 0xFF6E7A85, 0xFF9EAAB5, ColorAdjustments(saturation = 0.48, temperature = -0.18, contrast = 1.08))
            )
        ),
        ColorFilterCategory(
            id = "basic",
            labelAr = "الأساسي",
            labelEn = "Basic",
            previewStartHex = 0xFFD98B38,
            previewEndHex = 0xFF3E7CB1,
            presets = listOf(
                ColorFilterPreset("b01", "basic", "B01 واضح", "B01 Crisp", 0xFF4C86A8, 0xFFDDA15E, ColorAdjustments(contrast = 1.12, saturation = 1.08, vibrance = 0.16)),
                ColorFilterPreset("b02", "basic", "B02 ناعم", "B02 Smooth", 0xFF7EA1B2, 0xFFE6C79C, ColorAdjustments(contrast = 0.96, brightness = 0.06, shadows = 0.14)),
                ColorFilterPreset("b03", "basic", "B03 متباين", "B03 Punch", 0xFF284B63, 0xFFF4A261, ColorAdjustments(contrast = 1.24, saturation = 1.14, highlights = -0.08)),
                ColorFilterPreset("b04", "basic", "B04 طبيعي+", "B04 Natural+", 0xFF5A9A78, 0xFFDAB775, ColorAdjustments(vibrance = 0.26, exposure = 0.08, shadows = 0.10))
            )
        ),
        ColorFilterCategory(
            id = "vivid",
            labelAr = "زاهي",
            labelEn = "Vivid",
            previewStartHex = 0xFF0096C7,
            previewEndHex = 0xFFFFB703,
            presets = listOf(
                ColorFilterPreset("v01", "vivid", "V01 مشرق", "V01 Bright", 0xFF00B4D8, 0xFFFFD166, ColorAdjustments(saturation = 1.42, vibrance = 0.35, contrast = 1.12, brightness = 0.06)),
                ColorFilterPreset("v02", "vivid", "V02 ألوان حية", "V02 Pop", 0xFFFF4D6D, 0xFF48CAE4, ColorAdjustments(saturation = 1.56, contrast = 1.18, gain = 0.08)),
                ColorFilterPreset("v03", "vivid", "V03 استوائي", "V03 Tropic", 0xFF06D6A0, 0xFFFFB703, ColorAdjustments(saturation = 1.38, temperature = 0.18, vibrance = 0.40)),
                ColorFilterPreset("v04", "vivid", "V04 نيون خفيف", "V04 Glow", 0xFF7209B7, 0xFF4CC9F0, ColorAdjustments(saturation = 1.48, hue = -12.0, contrast = 1.20))
            )
        ),
        ColorFilterCategory(
            id = "cold",
            labelAr = "بارد",
            labelEn = "Cool",
            previewStartHex = 0xFF1D3557,
            previewEndHex = 0xFF457B9D,
            presets = listOf(
                ColorFilterPreset("c01", "cold", "C01 جليدي", "C01 Ice", 0xFF2B5876, 0xFF8ECAE6, ColorAdjustments(temperature = -0.45, contrast = 1.08, saturation = 0.88)),
                ColorFilterPreset("c02", "cold", "C02 فجري", "C02 Dawn", 0xFF3A506B, 0xFF6FFFE9, ColorAdjustments(temperature = -0.32, tint = -0.10, brightness = 0.05)),
                ColorFilterPreset("c03", "cold", "C03 سينما باردة", "C03 Arctic", 0xFF14213D, 0xFF4895EF, ColorAdjustments(temperature = -0.58, contrast = 1.20, shadows = 0.08)),
                ColorFilterPreset("c04", "cold", "C04 مطري", "C04 Rainy", 0xFF4A5759, 0xFF9FB8AD, ColorAdjustments(temperature = -0.28, saturation = 0.72, gamma = -0.06))
            )
        ),
        ColorFilterCategory(
            id = "mono",
            labelAr = "أحادي",
            labelEn = "Monochrome",
            previewStartHex = 0xFF161618,
            previewEndHex = 0xFF8F8F99,
            presets = listOf(
                ColorFilterPreset("m01", "mono", "M01 كلاسيك", "M01 Classic", 0xFF1A1A1D, 0xFFA5A5AE, ColorAdjustments(saturation = 0.0, contrast = 1.15)),
                ColorFilterPreset("m02", "mono", "M02 نوير", "M02 Noir", 0xFF0A0A0C, 0xFF5A5A62, ColorAdjustments(saturation = 0.0, contrast = 1.48, brightness = -0.08)),
                ColorFilterPreset("m03", "mono", "M03 فضي", "M03 Silver", 0xFF44444C, 0xFFD5D5DC, ColorAdjustments(saturation = 0.0, contrast = 0.94, brightness = 0.12, lift = 0.08)),
                ColorFilterPreset("m04", "mono", "M04 سيبيا", "M04 Sepia", 0xFF4B382A, 0xFFC29B6F, ColorAdjustments(saturation = 0.24, temperature = 0.65, contrast = 1.10))
            )
        ),
        ColorFilterCategory(
            id = "warm",
            labelAr = "دافئ",
            labelEn = "Warm",
            previewStartHex = 0xFF9C4A1A,
            previewEndHex = 0xFFF4A261,
            presets = listOf(
                ColorFilterPreset("w01", "warm", "W01 ذهبي", "W01 Golden", 0xFFB5651D, 0xFFFFCA3A, ColorAdjustments(temperature = 0.45, saturation = 1.16, exposure = 0.06)),
                ColorFilterPreset("w02", "warm", "W02 غروب", "W02 Sunset", 0xFFC84B31, 0xFFEC9B3B, ColorAdjustments(temperature = 0.60, tint = 0.16, contrast = 1.14)),
                ColorFilterPreset("w03", "warm", "W03 قهوة", "W03 Coffee", 0xFF5C3A21, 0xFFB08968, ColorAdjustments(temperature = 0.36, contrast = 1.18, brightness = -0.05)),
                ColorFilterPreset("w04", "warm", "W04 عنبري", "W04 Amber", 0xFFE07A5F, 0xFFF2CC8F, ColorAdjustments(temperature = 0.38, vibrance = 0.22, lift = 0.05))
            )
        ),
        ColorFilterCategory(
            id = "cyber_city",
            labelAr = "مدينة السيبر",
            labelEn = "Cyber City",
            previewStartHex = 0xFF3A0CA3,
            previewEndHex = 0xFFF72585,
            presets = listOf(
                ColorFilterPreset("cy01", "cyber_city", "CY01 سايبربانك", "CY01 Cyber", 0xFF480CA8, 0xFFF72585, ColorAdjustments(hue = -24.0, saturation = 1.52, contrast = 1.24, tint = 0.25)),
                ColorFilterPreset("cy02", "cyber_city", "CY02 نيون ليل", "CY02 Night", 0xFF0077B6, 0xFFB5179E, ColorAdjustments(temperature = -0.40, tint = 0.30, contrast = 1.28, shadows = -0.08))
            )
        ),
        ColorFilterCategory(
            id = "vintage_xmas",
            labelAr = "عيد الميلاد العتيق",
            labelEn = "Vintage Holiday",
            previewStartHex = 0xFF780000,
            previewEndHex = 0xFF2D6A4F,
            presets = listOf(
                ColorFilterPreset("vh01", "vintage_xmas", "VH01 دافئ قديم", "VH01 Retro", 0xFF9B2226, 0xFFE9C46A, ColorAdjustments(temperature = 0.35, saturation = 0.85, lift = 0.12, contrast = 1.08)),
                ColorFilterPreset("vh02", "vintage_xmas", "VH02 أخضر عتيق", "VH02 Pine", 0xFF1B4332, 0xFFCA6702, ColorAdjustments(temperature = 0.20, tint = -0.18, gamma = -0.06, contrast = 1.14))
            )
        ),
        ColorFilterCategory(
            id = "coral_fantasy",
            labelAr = "خيال مرجاني",
            labelEn = "Coral Fantasy",
            previewStartHex = 0xFFFF758F,
            previewEndHex = 0xFF90E0EF,
            presets = listOf(
                ColorFilterPreset("cf01", "coral_fantasy", "CF01 مرجاني", "CF01 Coral", 0xFFFF758F, 0xFFFFB3C1, ColorAdjustments(tint = 0.24, temperature = 0.26, brightness = 0.08, vibrance = 0.22)),
                ColorFilterPreset("cf02", "coral_fantasy", "CF02 باستيل", "CF02 Pastel", 0xFFFFAFCC, 0xFFA2D2FF, ColorAdjustments(contrast = 0.90, brightness = 0.10, lift = 0.12, saturation = 1.10))
            )
        ),
        ColorFilterCategory(
            id = "vintage_blue",
            labelAr = "أزرق عتيق",
            labelEn = "Vintage Blue",
            previewStartHex = 0xFF1D4E89,
            previewEndHex = 0xFF7DCFB6,
            presets = listOf(
                ColorFilterPreset("vb01", "vintage_blue", "VB01 بحري", "VB01 Marine", 0xFF005F73, 0xFF94D2BD, ColorAdjustments(temperature = -0.42, lift = 0.10, saturation = 0.78, contrast = 1.08)),
                ColorFilterPreset("vb02", "vintage_blue", "VB02 فيلم أزرق", "VB02 Film", 0xFF274C77, 0xFFA3CEF1, ColorAdjustments(temperature = -0.34, gamma = -0.05, shadows = 0.14))
            )
        ),
        ColorFilterCategory(
            id = "neutral_tone",
            labelAr = "نبرة محايدة",
            labelEn = "Neutral Tone",
            previewStartHex = 0xFF8D8076,
            previewEndHex = 0xFFD5CCC5,
            presets = listOf(
                ColorFilterPreset("nt01", "neutral_tone", "NT01 متوازن", "NT01 Matte", 0xFF8D8076, 0xFFCDBFB5, ColorAdjustments(contrast = 0.92, saturation = 0.76, lift = 0.10, highlights = -0.08)),
                ColorFilterPreset("nt02", "neutral_tone", "NT02 كريمي", "NT02 Cream", 0xFFB0A395, 0xFFEDE4DA, ColorAdjustments(temperature = 0.14, brightness = 0.08, saturation = 0.80))
            )
        ),
        ColorFilterCategory(
            id = "neo_noir",
            labelAr = "نيو نوير",
            labelEn = "Neo Noir",
            previewStartHex = 0xFF0B132B,
            previewEndHex = 0xFF3A506B,
            presets = listOf(
                ColorFilterPreset("nn01", "neo_noir", "NN01 مظلم", "NN01 Dark", 0xFF0D1B2A, 0xFF415A77, ColorAdjustments(contrast = 1.42, saturation = 0.35, temperature = -0.30, brightness = -0.10)),
                ColorFilterPreset("nn02", "neo_noir", "NN02 قرمزي", "NN02 Crimson", 0xFF2B0D16, 0xFF9E2A2B, ColorAdjustments(contrast = 1.38, saturation = 0.55, tint = 0.22, brightness = -0.08))
            )
        ),
        ColorFilterCategory(
            id = "modern_style",
            labelAr = "أسلوب حديث",
            labelEn = "Modern Style",
            previewStartHex = 0xFF2A9D8F,
            previewEndHex = 0xFFE9C46A,
            presets = listOf(
                ColorFilterPreset("ms01", "modern_style", "MS01 تيل وبرتقالي", "MS01 Teal/Org", 0xFF2A9D8F, 0xFFF4A261, ColorAdjustments(contrast = 1.18, temperature = 0.18, tint = -0.12, vibrance = 0.30)),
                ColorFilterPreset("ms02", "modern_style", "MS02 مينيمال", "MS02 Clean", 0xFF6C757D, 0xFFDEE2E6, ColorAdjustments(contrast = 1.06, saturation = 0.82, exposure = 0.08, highlights = -0.05))
            )
        ),
        ColorFilterCategory(
            id = "teen_pop",
            labelAr = "البوب المراهق",
            labelEn = "Teen Pop",
            previewStartHex = 0xFFFF006E,
            previewEndHex = 0xFFFFBE0B,
            presets = listOf(
                ColorFilterPreset("tp01", "teen_pop", "TP01 حيوي", "TP01 Fresh", 0xFFFF006E, 0xFFFB5607, ColorAdjustments(saturation = 1.45, brightness = 0.08, hue = 8.0, contrast = 1.12)),
                ColorFilterPreset("tp02", "teen_pop", "TP02 ساطع", "TP02 Candy", 0xFF8338EC, 0xFFFFBE0B, ColorAdjustments(saturation = 1.36, tint = 0.16, vibrance = 0.38))
            )
        ),
        ColorFilterCategory(
            id = "autumn_cool",
            labelAr = "بارد الخريف",
            labelEn = "Autumn Cool",
            previewStartHex = 0xFF5F4B32,
            previewEndHex = 0xFF8C7A6B,
            presets = listOf(
                ColorFilterPreset("ac01", "autumn_cool", "AC01 خريف", "AC01 Autumn", 0xFF7F5539, 0xFF9C6644, ColorAdjustments(temperature = 0.24, saturation = 0.72, contrast = 1.12, shadows = -0.06)),
                ColorFilterPreset("ac02", "autumn_cool", "AC02 ضباب خريفي", "AC02 Fog", 0xFF525B56, 0xFFA49E8D, ColorAdjustments(temperature = -0.10, saturation = 0.60, lift = 0.12))
            )
        ),
        ColorFilterCategory(
            id = "summer_memories",
            labelAr = "ذكريات الصيف",
            labelEn = "Summer Memories",
            previewStartHex = 0xFF00A896,
            previewEndHex = 0xFFF77F00,
            presets = listOf(
                ColorFilterPreset("sm01", "summer_memories", "SM01 صيف", "SM01 Sunny", 0xFF00B4D8, 0xFFFFC300, ColorAdjustments(temperature = 0.32, exposure = 0.12, vibrance = 0.34, saturation = 1.24)),
                ColorFilterPreset("sm02", "summer_memories", "SM02 شاطئ", "SM02 Beach", 0xFF028090, 0xFFE9C46A, ColorAdjustments(temperature = 0.16, tint = -0.08, brightness = 0.08, contrast = 1.06))
            )
        )
    )

    val allPresets: List<ColorFilterPreset> = categories.flatMap { it.presets }

    fun findById(id: String): ColorFilterPreset =
        allPresets.firstOrNull { it.id == id } ?: allPresets.first()

    /**
     * Combines base manual `Adjust` sliders with the selected `Color Tint` filter scaled by [intensity] (0..1).
     */
    fun combineWithAdjustments(base: ColorAdjustments, filterId: String, intensity: Double): ColorAdjustments {
        if (filterId == "none" || intensity <= 0.005) return base
        val preset = findById(filterId).adjustment
        val t = intensity.coerceIn(0.0, 1.0)
        return ColorAdjustments(
            brightness = (base.brightness + preset.brightness * t).coerceIn(-1.0, 1.0),
            contrast = (base.contrast + (preset.contrast - 1.0) * t).coerceIn(0.0, 2.5),
            saturation = (base.saturation * (1.0 + (preset.saturation - 1.0) * t)).coerceIn(0.0, 3.0),
            exposure = (base.exposure + preset.exposure * t).coerceIn(-1.5, 1.5),
            temperature = (base.temperature + preset.temperature * t).coerceIn(-1.0, 1.0),
            tint = (base.tint + preset.tint * t).coerceIn(-1.0, 1.0),
            highlights = (base.highlights + preset.highlights * t).coerceIn(-1.0, 1.0),
            shadows = (base.shadows + preset.shadows * t).coerceIn(-1.0, 1.0),
            sharpness = (base.sharpness + preset.sharpness * t).coerceIn(0.0, 1.0),
            vibrance = (base.vibrance + preset.vibrance * t).coerceIn(-1.0, 1.0),
            gain = (base.gain + preset.gain * t).coerceIn(-1.0, 1.0),
            gamma = (base.gamma + preset.gamma * t).coerceIn(-1.0, 1.0),
            lift = (base.lift + preset.lift * t).coerceIn(-1.0, 1.0),
            hue = (base.hue + preset.hue * t).coerceIn(-180.0, 180.0)
        )
    }
}
