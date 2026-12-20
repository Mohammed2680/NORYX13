package com.videomix.android.ui.l10n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.CaptionAnimation
import com.videomix.android.domain.CompressionLevel
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.ExportQuality
import com.videomix.android.domain.OverlayTextStyle
import com.videomix.android.domain.SpeedRampPreset
import com.videomix.android.domain.ToolKind
import com.videomix.android.domain.VoiceEffect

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

fun com.videomix.android.domain.ImageDisplayMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.ImageDisplayMode.FIT -> trSync(isArabic, "توافق", "Fit")
    com.videomix.android.domain.ImageDisplayMode.FILL -> trSync(isArabic, "ملء", "Fill")
    com.videomix.android.domain.ImageDisplayMode.AUTO -> trSync(isArabic, "تلقائي", "Auto")
}

fun com.videomix.android.domain.EqPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.EqPreset.FLAT -> trSync(isArabic, "متوازن", "Flat")
    com.videomix.android.domain.EqPreset.BASS_BOOST -> trSync(isArabic, "تعزيز البيس", "Bass Boost")
    com.videomix.android.domain.EqPreset.VOCAL -> trSync(isArabic, "صوت بشري", "Vocal")
    com.videomix.android.domain.EqPreset.PODCAST -> trSync(isArabic, "بودكاست", "Podcast")
    com.videomix.android.domain.EqPreset.TREBLE -> trSync(isArabic, "حدة واضحة", "Treble")
    com.videomix.android.domain.EqPreset.CINEMA -> trSync(isArabic, "سينمائي", "Cinema")
}

fun com.videomix.android.domain.OverlayAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.OverlayAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.videomix.android.domain.OverlayAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    com.videomix.android.domain.OverlayAnimation.SLIDE_UP -> trSync(isArabic, "انزلاق", "Slide up")
    com.videomix.android.domain.OverlayAnimation.ZOOM_IN -> trSync(isArabic, "تكبير", "Zoom in")
    com.videomix.android.domain.OverlayAnimation.BOUNCE -> trSync(isArabic, "ارتداد", "Bounce")
    com.videomix.android.domain.OverlayAnimation.TYPEWRITER -> trSync(isArabic, "آلة كاتبة", "Typewriter")
    com.videomix.android.domain.OverlayAnimation.SPIN_IN -> trSync(isArabic, "دوران", "Spin in")
}

fun com.videomix.android.domain.OverlayExitAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.OverlayExitAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.videomix.android.domain.OverlayExitAnimation.FADE_OUT -> trSync(isArabic, "تلاشي خروج", "Fade out")
    com.videomix.android.domain.OverlayExitAnimation.SLIDE_DOWN -> trSync(isArabic, "انزلاق لأسفل", "Slide down")
    com.videomix.android.domain.OverlayExitAnimation.ZOOM_OUT -> trSync(isArabic, "تصغير خروج", "Zoom out")
}

fun com.videomix.android.domain.AnimationEasing.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.AnimationEasing.LINEAR -> trSync(isArabic, "خطي", "Linear")
    com.videomix.android.domain.AnimationEasing.EASE_IN_OUT -> trSync(isArabic, "سلس", "Ease In/Out")
    com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK -> trSync(isArabic, "ارتداد مرن", "Elastic Back")
}

fun com.videomix.android.domain.MotionPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.MotionPreset.NONE -> trSync(isArabic, "ثابت", "None")
    com.videomix.android.domain.MotionPreset.KEN_BURNS_IN -> trSync(isArabic, "تقريب سينمائي", "Ken Burns In")
    com.videomix.android.domain.MotionPreset.KEN_BURNS_OUT -> trSync(isArabic, "إبعاد سينمائي", "Ken Burns Out")
    com.videomix.android.domain.MotionPreset.PAN_LEFT -> trSync(isArabic, "تحريك يسار", "Pan Left")
    com.videomix.android.domain.MotionPreset.PAN_RIGHT -> trSync(isArabic, "تحريك يمين", "Pan Right")
    com.videomix.android.domain.MotionPreset.BOUNCE_POP -> trSync(isArabic, "نبضة حركة", "Bounce Pop")
    com.videomix.android.domain.MotionPreset.CAMERA_SHAKE -> trSync(isArabic, "اهتزاز كاميرا", "Camera Shake")
    com.videomix.android.domain.MotionPreset.SLOW_SPIN -> trSync(isArabic, "دوران بطيء", "Slow Spin")
}

fun com.videomix.android.domain.TextAlignMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.TextAlignMode.START -> trSync(isArabic, "بداية", "Start")
    com.videomix.android.domain.TextAlignMode.CENTER -> trSync(isArabic, "وسط", "Center")
    com.videomix.android.domain.TextAlignMode.END -> trSync(isArabic, "نهاية", "End")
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

fun com.videomix.android.domain.LayerType.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerType.TEXT -> trSync(isArabic, "نص", "Text")
    com.videomix.android.domain.LayerType.IMAGE -> trSync(isArabic, "صورة", "Image")
    com.videomix.android.domain.LayerType.VIDEO -> trSync(isArabic, "فيديو", "Video")
    com.videomix.android.domain.LayerType.STICKER -> trSync(isArabic, "ملصق", "Sticker")
    com.videomix.android.domain.LayerType.LINE -> trSync(isArabic, "خط", "Line")
    com.videomix.android.domain.LayerType.DRAWING -> trSync(isArabic, "رسم حر", "Drawing")
    com.videomix.android.domain.LayerType.EFFECT -> trSync(isArabic, "تأثير", "Effect")
}

fun com.videomix.android.domain.AnimationDirection.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.AnimationDirection.NORMAL -> trSync(isArabic, "أمامي", "Normal")
    com.videomix.android.domain.AnimationDirection.REVERSE -> trSync(isArabic, "عكسي", "Reverse")
    com.videomix.android.domain.AnimationDirection.ALTERNATE -> trSync(isArabic, "ذهاب وإياب", "Alternate")
}

fun com.videomix.android.domain.AnimatedStickerType.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.AnimatedStickerType.VECTOR -> trSync(isArabic, "متجه", "Vector")
    com.videomix.android.domain.AnimatedStickerType.GIF -> "GIF"
    com.videomix.android.domain.AnimatedStickerType.LOTTIE -> "Lottie"
}

fun com.videomix.android.domain.NoiseReductionMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.NoiseReductionMode.OFF -> trSync(isArabic, "إيقاف", "Off")
    com.videomix.android.domain.NoiseReductionMode.BASIC_GATE -> trSync(isArabic, "بوابة ضوضاء", "Basic Gate")
    com.videomix.android.domain.NoiseReductionMode.SPECTRAL_DENOISE -> trSync(isArabic, "عزل طيفي (DSP)", "Spectral DSP")
}

fun com.videomix.android.domain.LayerInAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerInAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.videomix.android.domain.LayerInAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    com.videomix.android.domain.LayerInAnimation.ZOOM_IN -> trSync(isArabic, "تكبير", "Zoom in")
    com.videomix.android.domain.LayerInAnimation.SCALE_IN -> trSync(isArabic, "تمدد", "Scale in")
    com.videomix.android.domain.LayerInAnimation.SLIDE_LEFT -> trSync(isArabic, "من اليمين", "Slide left")
    com.videomix.android.domain.LayerInAnimation.SLIDE_RIGHT -> trSync(isArabic, "من اليسار", "Slide right")
    com.videomix.android.domain.LayerInAnimation.SLIDE_UP -> trSync(isArabic, "للأعلى", "Slide up")
    com.videomix.android.domain.LayerInAnimation.SLIDE_DOWN -> trSync(isArabic, "للأسفل", "Slide down")
    com.videomix.android.domain.LayerInAnimation.BOUNCE_IN -> trSync(isArabic, "ارتداد", "Bounce in")
    com.videomix.android.domain.LayerInAnimation.ROTATE_IN -> trSync(isArabic, "دوران", "Rotate in")
    com.videomix.android.domain.LayerInAnimation.TYPEWRITER -> trSync(isArabic, "آلة كاتبة", "Typewriter")
}

fun com.videomix.android.domain.LayerOverallAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerOverallAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.videomix.android.domain.LayerOverallAnimation.DRIFT -> trSync(isArabic, "انسياب", "Drift")
    com.videomix.android.domain.LayerOverallAnimation.FLOAT -> trSync(isArabic, "طفو", "Float")
    com.videomix.android.domain.LayerOverallAnimation.ROTATE -> trSync(isArabic, "دوران مستمر", "Rotate")
    com.videomix.android.domain.LayerOverallAnimation.PULSE -> trSync(isArabic, "نبض", "Pulse")
    com.videomix.android.domain.LayerOverallAnimation.SHAKE -> trSync(isArabic, "اهتزاز", "Shake")
    com.videomix.android.domain.LayerOverallAnimation.ZOOM_PULSE -> trSync(isArabic, "تنفس/تكبير", "Zoom pulse")
}

fun com.videomix.android.domain.LayerOutAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerOutAnimation.NONE -> trSync(isArabic, "بدون", "None")
    com.videomix.android.domain.LayerOutAnimation.FADE_OUT -> trSync(isArabic, "تلاشي", "Fade out")
    com.videomix.android.domain.LayerOutAnimation.ZOOM_OUT -> trSync(isArabic, "تصغير", "Zoom out")
    com.videomix.android.domain.LayerOutAnimation.SCALE_OUT -> trSync(isArabic, "انكماش", "Scale out")
    com.videomix.android.domain.LayerOutAnimation.SLIDE_LEFT -> trSync(isArabic, "ليسار", "Slide left")
    com.videomix.android.domain.LayerOutAnimation.SLIDE_RIGHT -> trSync(isArabic, "ليمين", "Slide right")
    com.videomix.android.domain.LayerOutAnimation.SLIDE_UP -> trSync(isArabic, "لأعلى", "Slide up")
    com.videomix.android.domain.LayerOutAnimation.SLIDE_DOWN -> trSync(isArabic, "لأسفل", "Slide down")
    com.videomix.android.domain.LayerOutAnimation.BOUNCE_OUT -> trSync(isArabic, "ارتداد خروج", "Bounce out")
    com.videomix.android.domain.LayerOutAnimation.ROTATE_OUT -> trSync(isArabic, "دوران خروج", "Rotate out")
}

fun com.videomix.android.domain.BrushStyle.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.BrushStyle.PEN -> trSync(isArabic, "قلم", "Pen")
    com.videomix.android.domain.BrushStyle.MARKER -> trSync(isArabic, "ماركر", "Marker")
    com.videomix.android.domain.BrushStyle.NEON -> trSync(isArabic, "نيون", "Neon")
    com.videomix.android.domain.BrushStyle.CALLIGRAPHY -> trSync(isArabic, "خط عربي", "Calligraphy")
}

fun com.videomix.android.domain.LayerBlendMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerBlendMode.NORMAL -> trSync(isArabic, "عادي", "Normal")
    com.videomix.android.domain.LayerBlendMode.MULTIPLY -> trSync(isArabic, "ضرب", "Multiply")
    com.videomix.android.domain.LayerBlendMode.SCREEN -> trSync(isArabic, "شاشة", "Screen")
    com.videomix.android.domain.LayerBlendMode.OVERLAY -> trSync(isArabic, "تراكب", "Overlay")
    com.videomix.android.domain.LayerBlendMode.DARKEN -> trSync(isArabic, "تغميق", "Darken")
    com.videomix.android.domain.LayerBlendMode.LIGHTEN -> trSync(isArabic, "تفتيح", "Lighten")
    com.videomix.android.domain.LayerBlendMode.ADD -> trSync(isArabic, "إضافة", "Add")
}
