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
    EditorPanel.CLIPS -> trSync(isArabic, "الفيديو", "Clips")
    EditorPanel.AUDIO -> trSync(isArabic, "الصوت", "Audio")
    EditorPanel.TEXT -> trSync(isArabic, "النصوص", "Text")
    EditorPanel.OVERLAYS -> trSync(isArabic, "الطبقات", "Layers")
    EditorPanel.ANIMATION -> trSync(isArabic, "الحركة", "Animate")
    EditorPanel.EFFECTS -> trSync(isArabic, "التأثيرات", "Effects")
    EditorPanel.CHROMA_KEY -> trSync(isArabic, "الكروما", "Chroma")
    EditorPanel.STICKERS -> trSync(isArabic, "الملصقات", "Stickers")
    EditorPanel.DRAWING -> trSync(isArabic, "الرسم", "Drawing")
    EditorPanel.TRANSITIONS -> trSync(isArabic, "الانتقالات", "Transitions")
    EditorPanel.COLOR -> trSync(isArabic, "الفلاتر", "Filters")
    EditorPanel.BACKGROUND -> trSync(isArabic, "الخلفية", "Background")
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
    CanvasRatio.CLASSIC -> "4:3"
    CanvasRatio.PORTRAIT_THREE_FOUR -> "3:4"
    CanvasRatio.PORTRAIT_FOUR_FIVE -> "4:5"
    CanvasRatio.CINEMA -> "21:9"
    CanvasRatio.CINEMA_WIDE -> "2.25:1"
}

fun com.example.videomix.domain.ImageDisplayMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.ImageDisplayMode.AUTO -> trSync(isArabic, "تلقائي (ملاءمة)", "Auto (Fit)")
    com.example.videomix.domain.ImageDisplayMode.FILL -> trSync(isArabic, "ملء الإطار (قص)", "Fill (Crop)")
}

fun com.example.videomix.domain.EqPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.EqPreset.FLAT -> trSync(isArabic, "متوازن", "Flat")
    com.example.videomix.domain.EqPreset.BASS_BOOST -> trSync(isArabic, "تعزيز البيس", "Bass Boost")
    com.example.videomix.domain.EqPreset.VOCAL -> trSync(isArabic, "صوت بشري", "Vocal")
    com.example.videomix.domain.EqPreset.PODCAST -> trSync(isArabic, "بودكاست", "Podcast")
    com.example.videomix.domain.EqPreset.TREBLE -> trSync(isArabic, "حدة واضحة", "Treble")
    com.example.videomix.domain.EqPreset.CINEMA -> trSync(isArabic, "سينمائي", "Cinema")
}

fun com.example.videomix.domain.OverlayAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.OverlayAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.example.videomix.domain.OverlayAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    com.example.videomix.domain.OverlayAnimation.SLIDE_UP -> trSync(isArabic, "انزلاق", "Slide up")
    com.example.videomix.domain.OverlayAnimation.ZOOM_IN -> trSync(isArabic, "تكبير", "Zoom in")
    com.example.videomix.domain.OverlayAnimation.BOUNCE -> trSync(isArabic, "ارتداد", "Bounce")
    com.example.videomix.domain.OverlayAnimation.TYPEWRITER -> trSync(isArabic, "آلة كاتبة", "Typewriter")
    com.example.videomix.domain.OverlayAnimation.SPIN_IN -> trSync(isArabic, "دوران", "Spin in")
}

fun com.example.videomix.domain.OverlayExitAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.OverlayExitAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.example.videomix.domain.OverlayExitAnimation.FADE_OUT -> trSync(isArabic, "تلاشي خروج", "Fade out")
    com.example.videomix.domain.OverlayExitAnimation.SLIDE_DOWN -> trSync(isArabic, "انزلاق لأسفل", "Slide down")
    com.example.videomix.domain.OverlayExitAnimation.ZOOM_OUT -> trSync(isArabic, "تصغير خروج", "Zoom out")
}

fun com.example.videomix.domain.AnimationEasing.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.AnimationEasing.LINEAR -> trSync(isArabic, "خطي", "Linear")
    com.example.videomix.domain.AnimationEasing.EASE_IN_OUT -> trSync(isArabic, "سلس", "Ease In/Out")
    com.example.videomix.domain.AnimationEasing.EASE_OUT_BACK -> trSync(isArabic, "ارتداد مرن", "Elastic Back")
}

fun com.example.videomix.domain.MotionPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.MotionPreset.NONE -> trSync(isArabic, "ثابت", "None")
    com.example.videomix.domain.MotionPreset.KEN_BURNS_IN -> trSync(isArabic, "تقريب سينمائي", "Ken Burns In")
    com.example.videomix.domain.MotionPreset.KEN_BURNS_OUT -> trSync(isArabic, "إبعاد سينمائي", "Ken Burns Out")
    com.example.videomix.domain.MotionPreset.PAN_LEFT -> trSync(isArabic, "تحريك يسار", "Pan Left")
    com.example.videomix.domain.MotionPreset.PAN_RIGHT -> trSync(isArabic, "تحريك يمين", "Pan Right")
    com.example.videomix.domain.MotionPreset.BOUNCE_POP -> trSync(isArabic, "نبضة حركة", "Bounce Pop")
    com.example.videomix.domain.MotionPreset.CAMERA_SHAKE -> trSync(isArabic, "اهتزاز كاميرا", "Camera Shake")
    com.example.videomix.domain.MotionPreset.SLOW_SPIN -> trSync(isArabic, "دوران بطيء", "Slow Spin")
}

fun com.example.videomix.domain.TextAlignMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.TextAlignMode.START -> trSync(isArabic, "بداية", "Start")
    com.example.videomix.domain.TextAlignMode.CENTER -> trSync(isArabic, "وسط", "Center")
    com.example.videomix.domain.TextAlignMode.END -> trSync(isArabic, "نهاية", "End")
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

fun com.example.videomix.domain.LayerType.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.LayerType.TEXT -> trSync(isArabic, "نص", "Text")
    com.example.videomix.domain.LayerType.IMAGE -> trSync(isArabic, "صورة", "Image")
    com.example.videomix.domain.LayerType.VIDEO -> trSync(isArabic, "فيديو", "Video")
    com.example.videomix.domain.LayerType.STICKER -> trSync(isArabic, "ملصق", "Sticker")
    com.example.videomix.domain.LayerType.LINE -> trSync(isArabic, "خط", "Line")
    com.example.videomix.domain.LayerType.DRAWING -> trSync(isArabic, "رسم حر", "Drawing")
    com.example.videomix.domain.LayerType.EFFECT -> trSync(isArabic, "تأثير", "Effect")
}

fun com.example.videomix.domain.AnimationDirection.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.AnimationDirection.NORMAL -> trSync(isArabic, "أمامي", "Normal")
    com.example.videomix.domain.AnimationDirection.REVERSE -> trSync(isArabic, "عكسي", "Reverse")
    com.example.videomix.domain.AnimationDirection.ALTERNATE -> trSync(isArabic, "ذهاب وإياب", "Alternate")
}

fun com.example.videomix.domain.AnimatedStickerType.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.AnimatedStickerType.VECTOR -> trSync(isArabic, "متجه", "Vector")
    com.example.videomix.domain.AnimatedStickerType.GIF -> "GIF"
    com.example.videomix.domain.AnimatedStickerType.LOTTIE -> "Lottie"
}

fun com.example.videomix.domain.NoiseReductionMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.NoiseReductionMode.OFF -> trSync(isArabic, "إيقاف", "Off")
    com.example.videomix.domain.NoiseReductionMode.BASIC_GATE -> trSync(isArabic, "بوابة ضوضاء", "Basic Gate")
    com.example.videomix.domain.NoiseReductionMode.SPECTRAL_DENOISE -> trSync(isArabic, "عزل طيفي (DSP)", "Spectral DSP")
}

fun com.example.videomix.domain.LayerInAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.LayerInAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.example.videomix.domain.LayerInAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    com.example.videomix.domain.LayerInAnimation.ZOOM_IN -> trSync(isArabic, "تكبير", "Zoom in")
    com.example.videomix.domain.LayerInAnimation.SCALE_IN -> trSync(isArabic, "تمدد", "Scale in")
    com.example.videomix.domain.LayerInAnimation.SLIDE_LEFT -> trSync(isArabic, "من اليمين", "Slide left")
    com.example.videomix.domain.LayerInAnimation.SLIDE_RIGHT -> trSync(isArabic, "من اليسار", "Slide right")
    com.example.videomix.domain.LayerInAnimation.SLIDE_UP -> trSync(isArabic, "للأعلى", "Slide up")
    com.example.videomix.domain.LayerInAnimation.SLIDE_DOWN -> trSync(isArabic, "للأسفل", "Slide down")
    com.example.videomix.domain.LayerInAnimation.BOUNCE_IN -> trSync(isArabic, "ارتداد", "Bounce in")
    com.example.videomix.domain.LayerInAnimation.ROTATE_IN -> trSync(isArabic, "دوران", "Rotate in")
    com.example.videomix.domain.LayerInAnimation.TYPEWRITER -> trSync(isArabic, "آلة كاتبة", "Typewriter")
}

fun com.example.videomix.domain.LayerOverallAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.LayerOverallAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.example.videomix.domain.LayerOverallAnimation.DRIFT -> trSync(isArabic, "انسياب", "Drift")
    com.example.videomix.domain.LayerOverallAnimation.FLOAT -> trSync(isArabic, "طفو", "Float")
    com.example.videomix.domain.LayerOverallAnimation.ROTATE -> trSync(isArabic, "دوران مستمر", "Rotate")
    com.example.videomix.domain.LayerOverallAnimation.PULSE -> trSync(isArabic, "نبض", "Pulse")
    com.example.videomix.domain.LayerOverallAnimation.SHAKE -> trSync(isArabic, "اهتزاز", "Shake")
    com.example.videomix.domain.LayerOverallAnimation.ZOOM_PULSE -> trSync(isArabic, "تنفس/تكبير", "Zoom pulse")
}

fun com.example.videomix.domain.LayerOutAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.LayerOutAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.example.videomix.domain.LayerOutAnimation.FADE_OUT -> trSync(isArabic, "تلاشي", "Fade out")
    com.example.videomix.domain.LayerOutAnimation.ZOOM_OUT -> trSync(isArabic, "تصغير", "Zoom out")
    com.example.videomix.domain.LayerOutAnimation.SCALE_OUT -> trSync(isArabic, "انكماش", "Scale out")
    com.example.videomix.domain.LayerOutAnimation.SLIDE_LEFT -> trSync(isArabic, "ليسار", "Slide left")
    com.example.videomix.domain.LayerOutAnimation.SLIDE_RIGHT -> trSync(isArabic, "ليمين", "Slide right")
    com.example.videomix.domain.LayerOutAnimation.SLIDE_UP -> trSync(isArabic, "لأعلى", "Slide up")
    com.example.videomix.domain.LayerOutAnimation.SLIDE_DOWN -> trSync(isArabic, "لأسفل", "Slide down")
    com.example.videomix.domain.LayerOutAnimation.BOUNCE_OUT -> trSync(isArabic, "ارتداد خروج", "Bounce out")
    com.example.videomix.domain.LayerOutAnimation.ROTATE_OUT -> trSync(isArabic, "دوران خروج", "Rotate out")
}

fun com.example.videomix.domain.BrushStyle.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.BrushStyle.PEN -> trSync(isArabic, "قلم", "Pen")
    com.example.videomix.domain.BrushStyle.MARKER -> trSync(isArabic, "ماركر", "Marker")
    com.example.videomix.domain.BrushStyle.NEON -> trSync(isArabic, "نيون", "Neon")
    com.example.videomix.domain.BrushStyle.CALLIGRAPHY -> trSync(isArabic, "خط عربي", "Calligraphy")
}

fun com.example.videomix.domain.LayerBlendMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.example.videomix.domain.LayerBlendMode.NORMAL -> trSync(isArabic, "عادي", "Normal")
    com.example.videomix.domain.LayerBlendMode.MULTIPLY -> trSync(isArabic, "ضرب", "Multiply")
    com.example.videomix.domain.LayerBlendMode.SCREEN -> trSync(isArabic, "شاشة", "Screen")
    com.example.videomix.domain.LayerBlendMode.OVERLAY -> trSync(isArabic, "تراكب", "Overlay")
    com.example.videomix.domain.LayerBlendMode.DARKEN -> trSync(isArabic, "تغميق", "Darken")
    com.example.videomix.domain.LayerBlendMode.LIGHTEN -> trSync(isArabic, "تفتيح", "Lighten")
    com.example.videomix.domain.LayerBlendMode.ADD -> trSync(isArabic, "إضافة", "Add")
}
