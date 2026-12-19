package com.example.videomix.ui.l10n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.CompressionLevel
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransition
import com.example.videomix.domain.ExportQuality
import com.example.videomix.domain.ToolKind

val LocalIsArabic = compositionLocalOf { true }

@Composable
fun tr(ar: String, en: String): String = if (LocalIsArabic.current) ar else en

fun trSync(isArabic: Boolean, ar: String, en: String): String = if (isArabic) ar else en

fun ToolKind.localizedTitle(isArabic: Boolean): String = when (this) {
    ToolKind.TRIM -> trSync(isArabic, "قص الفيديو", "Trim video")
    ToolKind.SPLIT -> trSync(isArabic, "تقطيع الفيديو", "Split video")
    ToolKind.MERGE -> trSync(isArabic, "دمج الفيديوهات", "Merge video")
    ToolKind.MP3 -> trSync(isArabic, "استخراج الصوت", "Extract audio")
    ToolKind.MUTE -> trSync(isArabic, "كتم الصوت", "Mute audio")
    ToolKind.REPLACE_AUDIO -> trSync(isArabic, "استبدال الصوت", "Replace audio")
    ToolKind.COMPRESS -> trSync(isArabic, "ضغط الفيديو", "Compress video")
}

fun ToolKind.localizedDescription(isArabic: Boolean): String = when (this) {
    ToolKind.TRIM -> trSync(isArabic, "حدّد البداية والنهاية", "Set start and end")
    ToolKind.SPLIT -> trSync(isArabic, "قسّم المقطع إلى أجزاء", "Split into segments")
    ToolKind.MERGE -> trSync(isArabic, "رتّب المقاطع في فيديو واحد", "Join clips into one video")
    ToolKind.MP3 -> trSync(isArabic, "استخرج الصوت بجودة عالية", "Extract the soundtrack")
    ToolKind.MUTE -> trSync(isArabic, "أنشئ نسخة بلا صوت", "Create a silent copy")
    ToolKind.REPLACE_AUDIO -> trSync(isArabic, "أضف مسارًا بديلًا", "Add a replacement track")
    ToolKind.COMPRESS -> trSync(isArabic, "قلّل حجم الملف مع حفظ الوضوح", "Reduce size while keeping clarity")
}

fun CompressionLevel.localizedLabel(isArabic: Boolean): String = when (this) {
    CompressionLevel.HIGH_QUALITY -> trSync(isArabic, "أفضل وضوح", "Best quality")
    CompressionLevel.BALANCED -> trSync(isArabic, "متوازن", "Balanced")
    CompressionLevel.SMALLER_FILE -> trSync(isArabic, "حجم أصغر", "Smaller file")
}

fun EditorPanel.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorPanel.CLIPS -> trSync(isArabic, "المقاطع", "Clips")
    EditorPanel.COLOR -> trSync(isArabic, "ألوان", "Color")
    EditorPanel.BLUR -> trSync(isArabic, "تمويه", "Blur")
    EditorPanel.EFFECTS -> trSync(isArabic, "تأثيرات", "Effects")
    EditorPanel.TRANSITIONS -> trSync(isArabic, "انتقالات", "Transitions")
    EditorPanel.AUDIO -> trSync(isArabic, "صوت", "Audio")
    EditorPanel.OVERLAYS -> trSync(isArabic, "نص وملصقات", "Text")
    EditorPanel.EXPORT -> trSync(isArabic, "تصدير", "Export")
}

fun CanvasRatio.localizedLabel(isArabic: Boolean): String = when (this) {
    CanvasRatio.ORIGINAL -> trSync(isArabic, "الأصلية", "Original")
    CanvasRatio.LANDSCAPE -> "16:9"
    CanvasRatio.PORTRAIT -> "9:16"
    CanvasRatio.SQUARE -> "1:1"
    CanvasRatio.PORTRAIT_FOUR_FIVE -> "4:5"
}

fun ExportQuality.localizedLabel(isArabic: Boolean): String = when (this) {
    ExportQuality.HIGH -> trSync(isArabic, "مرتفعة", "High")
    ExportQuality.BALANCED -> trSync(isArabic, "متوازنة", "Balanced")
    ExportQuality.COMPACT -> trSync(isArabic, "أصغر حجمًا", "Smaller")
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
