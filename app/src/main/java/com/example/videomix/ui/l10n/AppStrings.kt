package com.example.videomix.ui.l10n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.CaptionAnimation
import com.example.videomix.domain.CompressionLevel
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransition
import com.example.videomix.domain.ExportCodec
import com.example.videomix.domain.ExportQuality
import com.example.videomix.domain.OverlayTextStyle
import com.example.videomix.domain.SpeedRampPreset
import com.example.videomix.domain.ToolKind
import com.example.videomix.domain.VoiceEffect

val LocalIsArabic = compositionLocalOf { true }

@Composable
fun tr(ar: String, en: String): String = if (LocalIsArabic.current) ar else en

fun trSync(isArabic: Boolean, ar: String, en: String): String = if (isArabic) ar else en

fun ToolKind.localizedTitle(isArabic: Boolean): String = when (this) {
    ToolKind.TRIM -> trSync(isArabic, "قص الفيديو", "Trim video")
    ToolKind.SPLIT -> trSync(isArabic, "تقطيع الفيديو", "Split video")
    ToolKind.MERGE -> trSync(isArabic, "دمج الفيديوهات", "Merge video")
    ToolKind.SPEED -> trSync(isArabic, "السرعة", "Speed control")
    ToolKind.CROP_ROTATE -> trSync(isArabic, "قص وتدوير", "Crop & rotate")
    ToolKind.COMPRESS -> trSync(isArabic, "ضغط الفيديو", "Compress video")
    ToolKind.MP3 -> trSync(isArabic, "استخراج الصوت", "Extract audio")
    ToolKind.MUTE -> trSync(isArabic, "كتم الصوت", "Mute audio")
    ToolKind.REPLACE_AUDIO -> trSync(isArabic, "استبدال الصوت", "Replace audio")
    ToolKind.VOICE_CHANGER -> trSync(isArabic, "مغيّر الصوت", "Voice changer")
}

fun ToolKind.localizedDescription(isArabic: Boolean): String = when (this) {
    ToolKind.TRIM -> trSync(isArabic, "حدّد البداية والنهاية", "Exact start and end")
    ToolKind.SPLIT -> trSync(isArabic, "قسّم المقطع إلى أجزاء", "Split into segments")
    ToolKind.MERGE -> trSync(isArabic, "اجمع المقاطع بفيديو واحد", "Join multiple clips")
    ToolKind.SPEED -> trSync(isArabic, "بطيء وسريع 0.25×–4×", "Slow & fast 0.25×–4×")
    ToolKind.CROP_ROTATE -> trSync(isArabic, "تدوير، قلب، ونسب إطار", "Rotate, flip & ratios")
    ToolKind.COMPRESS -> trSync(isArabic, "حجم أصغر بجودة عالية", "Smaller size, sharp look")
    ToolKind.MP3 -> trSync(isArabic, "حفظ الصوت بصيغة AAC", "Export AAC soundtrack")
    ToolKind.MUTE -> trSync(isArabic, "نسخة صامتة بلا مسار", "Create a silent copy")
    ToolKind.REPLACE_AUDIO -> trSync(isArabic, "دمج مسار صوتي جديد", "Swap soundtrack easily")
    ToolKind.VOICE_CHANGER -> trSync(isArabic, "تأثيرات ونبرات صوتية", "Fun pitch & tone FX")
}

fun CompressionLevel.localizedLabel(isArabic: Boolean): String = when (this) {
    CompressionLevel.HIGH_QUALITY -> trSync(isArabic, "أفضل وضوح", "Best quality")
    CompressionLevel.BALANCED -> trSync(isArabic, "متوازن", "Balanced")
    CompressionLevel.SMALLER_FILE -> trSync(isArabic, "حجم أصغر", "Smaller file")
}

fun VoiceEffect.localizedLabel(isArabic: Boolean): String = when (this) {
    VoiceEffect.NONE -> trSync(isArabic, "طبيعي", "Natural")
    VoiceEffect.CHIPMUNK -> trSync(isArabic, "سريع حاد", "Chipmunk")
    VoiceEffect.HELIUM -> trSync(isArabic, "هيليوم", "Helium")
    VoiceEffect.DEEP -> trSync(isArabic, "عميق", "Deep")
    VoiceEffect.SLOW_DEEP -> trSync(isArabic, "بطيء عميق", "Slow Deep")
    VoiceEffect.ROBOT -> trSync(isArabic, "آلي", "Robot")
    VoiceEffect.BRIGHT -> trSync(isArabic, "واضح مشرق", "Bright")
}

fun EditorPanel.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorPanel.CLIPS -> trSync(isArabic, "المقاطع", "Clips")
    EditorPanel.TRANSFORM -> trSync(isArabic, "قص وتدوير", "Transform")
    EditorPanel.KEYFRAMES -> trSync(isArabic, "الإطارات", "Keyframes")
    EditorPanel.COLOR -> trSync(isArabic, "ألوان", "Color")
    EditorPanel.BLUR -> trSync(isArabic, "تمويه", "Blur")
    EditorPanel.EFFECTS -> trSync(isArabic, "تأثيرات", "Effects")
    EditorPanel.TRANSITIONS -> trSync(isArabic, "انتقالات", "Transitions")
    EditorPanel.AUDIO -> trSync(isArabic, "صوت", "Audio")
    EditorPanel.OVERLAYS -> trSync(isArabic, "طبقات ونص", "Overlays")
    EditorPanel.CAPTIONS -> trSync(isArabic, "ترجمة", "Captions")
    EditorPanel.EXPORT -> trSync(isArabic, "تصدير", "Export")
}

fun CaptionAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    CaptionAnimation.NONE -> trSync(isArabic, "ثابت", "None")
    CaptionAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    CaptionAnimation.SLIDE_UP -> trSync(isArabic, "انزلاق للأعلى", "Slide up")
    CaptionAnimation.POP -> trSync(isArabic, "نبضة", "Pop")
}

fun SpeedRampPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    SpeedRampPreset.UNIFORM -> trSync(isArabic, "ثابت", "Uniform")
    SpeedRampPreset.MONTAGE -> trSync(isArabic, "مونتاج", "Montage")
    SpeedRampPreset.HERO_SLOWMO -> trSync(isArabic, "بطيء بطولي", "Hero Slow-Mo")
    SpeedRampPreset.BULLET -> trSync(isArabic, "رصاصة", "Bullet")
    SpeedRampPreset.JUMP_CUT -> trSync(isArabic, "سريع متصاعد", "Jump Cut")
}

fun CanvasRatio.localizedLabel(isArabic: Boolean): String = when (this) {
    CanvasRatio.ORIGINAL -> trSync(isArabic, "الأصلية", "Original")
    CanvasRatio.LANDSCAPE -> "16:9"
    CanvasRatio.PORTRAIT -> "9:16"
    CanvasRatio.SQUARE -> "1:1"
    CanvasRatio.PORTRAIT_FOUR_FIVE -> "4:5"
    CanvasRatio.CINEMA -> "21:9"
    CanvasRatio.CLASSIC -> "4:3"
}

fun OverlayTextStyle.localizedLabel(isArabic: Boolean): String = when (this) {
    OverlayTextStyle.PILL -> trSync(isArabic, "بطاقة", "Pill")
    OverlayTextStyle.OUTLINE -> trSync(isArabic, "محدد", "Outline")
    OverlayTextStyle.LOWER_THIRD -> trSync(isArabic, "شريط سفلي", "Lower 3rd")
    OverlayTextStyle.MINIMAL -> trSync(isArabic, "بسيط", "Minimal")
}

fun ExportCodec.localizedLabel(): String = when (this) {
    ExportCodec.H264 -> "H.264 (AVC)"
    ExportCodec.H265 -> "H.265 (HEVC)"
}

fun ExportQuality.localizedLabel(isArabic: Boolean): String = when (this) {
    ExportQuality.MASTER -> trSync(isArabic, "فائقة", "Master")
    ExportQuality.HIGH -> trSync(isArabic, "مرتفعة", "High")
    ExportQuality.BALANCED -> trSync(isArabic, "متوازنة", "Balanced")
    ExportQuality.COMPACT -> trSync(isArabic, "موفّرة", "Compact")
}

fun EditorTransition.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorTransition.FADE -> trSync(isArabic, "تلاشي", "Fade")
    EditorTransition.DISSOLVE -> trSync(isArabic, "ذوبان", "Dissolve")
    EditorTransition.SLIDE -> trSync(isArabic, "انزلاق", "Slide")
    EditorTransition.PUSH -> trSync(isArabic, "دفع", "Push")
    EditorTransition.WIPE -> trSync(isArabic, "مسح", "Wipe")
    EditorTransition.ZOOM -> trSync(isArabic, "تكبير", "Zoom")
    EditorTransition.BLUR -> trSync(isArabic, "تمويه", "Blur")
    EditorTransition.FLASH -> trSync(isArabic, "وميض", "Flash")
    EditorTransition.SPIN -> trSync(isArabic, "دوران", "Spin")
}

fun EditorEffect.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorEffect.GLITCH -> trSync(isArabic, "تشويش", "Glitch")
    EditorEffect.VHS -> "VHS"
    EditorEffect.FILM_GRAIN -> trSync(isArabic, "تحبب الفيلم", "Film grain")
    EditorEffect.VIGNETTE -> trSync(isArabic, "تظليل الأطراف", "Vignette")
    EditorEffect.GLOW -> trSync(isArabic, "توهج", "Glow")
    EditorEffect.SHAKE -> trSync(isArabic, "اهتزاز", "Shake")
    EditorEffect.ZOOM -> trSync(isArabic, "تكبير", "Zoom")
    EditorEffect.RGB_SPLIT -> "RGB Split"
    EditorEffect.PIXELATE -> trSync(isArabic, "بكسلة", "Pixelate")
    EditorEffect.MIRROR -> trSync(isArabic, "انعكاس", "Mirror")
    EditorEffect.FADE -> trSync(isArabic, "تلاشي", "Fade")
}

fun BlurMode.localizedLabel(isArabic: Boolean): String = when (this) {
    BlurMode.NONE -> trSync(isArabic, "إيقاف", "Off")
    BlurMode.FULL_FRAME -> trSync(isArabic, "الفيديو كاملًا", "Full frame")
    BlurMode.BLURRED_CANVAS -> trSync(isArabic, "خلفية الإطار", "Canvas background")
    BlurMode.SELECTED_REGION -> trSync(isArabic, "منطقة محددة", "Selected region")
}
