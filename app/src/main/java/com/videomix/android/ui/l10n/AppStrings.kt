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
    VoiceEffect.NONE -> trSync(isArabic, "طبيعي", "Normal")
    VoiceEffect.TWO_FACES -> trSync(isArabic, "بوجهين", "Two Faces")
    VoiceEffect.ALIEN -> trSync(isArabic, "فضائي", "Alien")
    VoiceEffect.CHIPMUNK -> trSync(isArabic, "سنجاب", "Chipmunk")
    VoiceEffect.MICROPHONE -> trSync(isArabic, "ميكروفون", "Microphone")
    VoiceEffect.CONFUSING -> trSync(isArabic, "مربك", "Confusing")
    VoiceEffect.GRUMBLING -> trSync(isArabic, "متذمر", "Grumbling")
    VoiceEffect.MONSTER -> trSync(isArabic, "وحش", "Monster")
    VoiceEffect.BAD_BOY -> trSync(isArabic, "شقي", "Bad Boy")
    VoiceEffect.HEAVY_ECHO -> trSync(isArabic, "صدى ثقيل", "Heavy Echo")
    VoiceEffect.CUTTING_MACHINE -> trSync(isArabic, "آلة تقطيع", "Cutting Machine")
    VoiceEffect.FUNNY -> trSync(isArabic, "مضحك", "Funny")
    VoiceEffect.CHILD -> trSync(isArabic, "طفل", "Child")
    VoiceEffect.MAN -> trSync(isArabic, "رجل", "Man")
    VoiceEffect.CHEERFUL -> trSync(isArabic, "مبهج", "Cheerful")
    VoiceEffect.RADIO -> trSync(isArabic, "راديو", "Radio")
    VoiceEffect.ROBOT -> trSync(isArabic, "روبوت", "Robot")
    VoiceEffect.COMPUTER -> trSync(isArabic, "كمبيوتر", "Computer")
    VoiceEffect.BLACK_HOLE -> trSync(isArabic, "ثقب أسود", "Black Hole")
    VoiceEffect.HIGH_AND_LOW -> trSync(isArabic, "عالي ومنخفض", "High & Low")
    VoiceEffect.WOMAN -> trSync(isArabic, "امرأة", "Woman")
    VoiceEffect.TWO_VOICES -> trSync(isArabic, "صوتان", "Two Voices")
    VoiceEffect.ROBOTIC_VOICE -> trSync(isArabic, "صوت روبوتي", "Robotic Voice")
    VoiceEffect.MECHANICAL_VOICE -> trSync(isArabic, "صوت ميكانيكي", "Mechanical Voice")
    VoiceEffect.CRIMINAL -> trSync(isArabic, "مجرم", "Criminal")
}

fun com.videomix.android.domain.ReverbPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.ReverbPreset.NORMAL -> trSync(isArabic, "طبيعي", "Normal")
    com.videomix.android.domain.ReverbPreset.BATHROOM -> trSync(isArabic, "حمام", "Bathroom")
    com.videomix.android.domain.ReverbPreset.CATHEDRAL -> trSync(isArabic, "كاتدرائية", "Cathedral")
    com.videomix.android.domain.ReverbPreset.CAVE -> trSync(isArabic, "كهف", "Cave")
    com.videomix.android.domain.ReverbPreset.ARENA -> trSync(isArabic, "ساحة / مدرج", "Arena")
    com.videomix.android.domain.ReverbPreset.CHURCH -> trSync(isArabic, "كنيسة", "Church")
    com.videomix.android.domain.ReverbPreset.CONCERT_HALL -> trSync(isArabic, "قاعة حفلات", "Concert Hall")
    com.videomix.android.domain.ReverbPreset.ECHO_ROOM -> trSync(isArabic, "غرفة صدى", "Echo Room")
    com.videomix.android.domain.ReverbPreset.DELAY_HALL -> trSync(isArabic, "قاعة تأخير", "Delay Hall")
    com.videomix.android.domain.ReverbPreset.SPRING_REVERB -> trSync(isArabic, "صدى زنبركي", "Spring Reverb")
    com.videomix.android.domain.ReverbPreset.STUDIO -> trSync(isArabic, "استوديو", "Studio")
}

fun EditorPanel.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorPanel.CLIPS -> trSync(isArabic, "الفيديو", "Clips")
    EditorPanel.AUDIO -> trSync(isArabic, "المازج", "Mixer")
    EditorPanel.TEXT -> trSync(isArabic, "النصوص", "Text")
    EditorPanel.OVERLAYS -> trSync(isArabic, "الطبقات", "Layers")
    EditorPanel.ANIMATION -> trSync(isArabic, "الحركة", "Animate")
    EditorPanel.EFFECTS -> trSync(isArabic, "تأثير", "Effects")
    EditorPanel.CHROMA_KEY -> trSync(isArabic, "الكروما", "Chroma")
    EditorPanel.STICKERS -> trSync(isArabic, "الملصقات", "Stickers")
    EditorPanel.DRAWING -> trSync(isArabic, "الرسم", "Drawing")
    EditorPanel.TRANSITIONS -> trSync(isArabic, "الانتقالات", "Transitions")
    EditorPanel.COLOR -> trSync(isArabic, "صبغة اللون", "Filter")
    EditorPanel.BACKGROUND -> trSync(isArabic, "خلفية", "Background")
    EditorPanel.ADJUST -> trSync(isArabic, "ضبط", "Adjust")
    EditorPanel.ROTATE_MIRROR -> trSync(isArabic, "تناوب / انعكاس", "Rotate / Mirror")
    EditorPanel.CLIP_GRAPHICS -> trSync(isArabic, "رسومات كليب", "Clip Graphics")
    EditorPanel.SPEED -> trSync(isArabic, "سرعه", "Speed")
    EditorPanel.SPEED_CURVE -> trSync(isArabic, "المنحنى", "Curve")
    EditorPanel.PAN_ZOOM -> trSync(isArabic, "تحريك وزوم", "Pan & Zoom")
    EditorPanel.VIGNETTE -> trSync(isArabic, "لمحة", "Vignette")
    EditorPanel.VOLUME_ENVELOPE -> trSync(isArabic, "مظروف الحجم", "Volume Envelope")
    EditorPanel.EQ -> "EQ"
    EditorPanel.REVERB -> trSync(isArabic, "تردد", "Reverb")
    EditorPanel.VOICE_CHANGER -> trSync(isArabic, "مغير الصوت", "Voice Changer")
    EditorPanel.NOISE_REDUCER -> trSync(isArabic, "مزيل الضوضاء", "Noise Reducer")
    EditorPanel.CLIP_INFO -> trSync(isArabic, "معلومات", "Clip Info")
}

fun CaptionAnimation.localizedLabel(isArabic: Boolean): String = when (this) {
    CaptionAnimation.NONE -> trSync(isArabic, "ثابت", "None")
    CaptionAnimation.FADE_IN -> trSync(isArabic, "تلاشي", "Fade in")
    CaptionAnimation.SLIDE_UP -> trSync(isArabic, "انزلاق للأعلى", "Slide up")
    CaptionAnimation.POP -> trSync(isArabic, "نبضة", "Pop")
}

fun SpeedRampPreset.localizedLabel(isArabic: Boolean): String = when (this) {
    SpeedRampPreset.UNIFORM -> trSync(isArabic, "بدون", "None")
    SpeedRampPreset.CUSTOM -> trSync(isArabic, "مخصص", "Custom")
    SpeedRampPreset.MONTAGE -> trSync(isArabic, "مونتاج", "Montage")
    SpeedRampPreset.HERO_SLOWMO -> trSync(isArabic, "بطل", "Hero")
    SpeedRampPreset.BULLET -> trSync(isArabic, "رصاصة", "Bullet")
    SpeedRampPreset.JUMP_CUT -> trSync(isArabic, "قطع القفز", "Jump Cut")
    SpeedRampPreset.FLASH_IN -> trSync(isArabic, "فلاش للداخل", "Flash In")
    SpeedRampPreset.FLASH_OUT -> trSync(isArabic, "فلاش للخارج", "Flash Out")
    SpeedRampPreset.RAMP_UP -> trSync(isArabic, "تصاعد", "Ramp Up")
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
    com.videomix.android.domain.EqPreset.NORMAL -> trSync(isArabic, "طبيعي", "Normal")
    com.videomix.android.domain.EqPreset.AM_RADIO -> trSync(isArabic, "راديو AM", "AM Radio")
    com.videomix.android.domain.EqPreset.ACOUSTIC -> trSync(isArabic, "أكوستيك", "Acoustic")
    com.videomix.android.domain.EqPreset.BASS_REDUCER -> trSync(isArabic, "خافض البيس", "Bass Reducer")
    com.videomix.android.domain.EqPreset.BASS_BOOSTER -> trSync(isArabic, "معزز البيس", "Bass Booster")
    com.videomix.android.domain.EqPreset.TREBLE_BOOSTER -> trSync(isArabic, "معزز الحدة", "Treble Booster")
    com.videomix.android.domain.EqPreset.TREBLE_REDUCER -> trSync(isArabic, "خافض الحدة", "Treble Reducer")
    com.videomix.android.domain.EqPreset.HIP_HOP -> trSync(isArabic, "هيب هوب", "Hip Hop")
    com.videomix.android.domain.EqPreset.JAZZ -> trSync(isArabic, "جاز", "Jazz")
    com.videomix.android.domain.EqPreset.NATURAL -> trSync(isArabic, "متوازن طبيعي", "Natural")
    com.videomix.android.domain.EqPreset.POP -> trSync(isArabic, "بوب", "Pop")
    com.videomix.android.domain.EqPreset.RNB -> "R&B"
    com.videomix.android.domain.EqPreset.ROCK -> trSync(isArabic, "روك", "Rock")
    com.videomix.android.domain.EqPreset.VOCAL -> trSync(isArabic, "صوت بشري", "Vocal")
    com.videomix.android.domain.EqPreset.BGM_MODE -> trSync(isArabic, "خلفية موسيقية", "BGM Mode")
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
    com.videomix.android.domain.MotionPreset.HEARTBEAT -> trSync(isArabic, "نبض القلب", "Heartbeat")
    com.videomix.android.domain.MotionPreset.RUBBER_BAND -> trSync(isArabic, "شريط مطاطي", "Rubber Band")
    com.videomix.android.domain.MotionPreset.JELLO -> trSync(isArabic, "اهتزاز جيلي", "Jello")
    com.videomix.android.domain.MotionPreset.WOBBLE -> trSync(isArabic, "تمايل", "Wobble")
    com.videomix.android.domain.MotionPreset.PULSE_ZOOM -> trSync(isArabic, "نبض تكبير", "Pulse Zoom")
    com.videomix.android.domain.MotionPreset.FLOAT_DRIFT -> trSync(isArabic, "طفو انسيابي", "Float Drift")
    com.videomix.android.domain.MotionPreset.TILT_3D -> trSync(isArabic, "إمالة 3D", "3D Tilt")
    com.videomix.android.domain.MotionPreset.ZOOM_PUNCH -> trSync(isArabic, "ضربة تكبير", "Zoom Punch")
    com.videomix.android.domain.MotionPreset.SWING_PENDULUM -> trSync(isArabic, "بندول متأرجح", "Swing")
    com.videomix.android.domain.MotionPreset.SLIDE_REVEAL -> trSync(isArabic, "انزلاق كاشف", "Slide Reveal")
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
    EditorTransition.CUBE_3D -> trSync(isArabic, "مكعب 3D", "3D Cube")
    EditorTransition.DOORWAY -> trSync(isArabic, "بوابة 3D", "Doorway")
    EditorTransition.PAGE_CURL -> trSync(isArabic, "قلب صفحة", "Page Curl")
    EditorTransition.FLIP_3D -> trSync(isArabic, "انقلاب 3D", "3D Flip")
    EditorTransition.WINDOW_SLICE -> trSync(isArabic, "شرائح نافذة", "Window Slice")
    EditorTransition.DIRECTIONAL_WIPE -> trSync(isArabic, "مسح اتجاهي", "Directional Wipe")
    EditorTransition.SPLIT_HORIZONTAL -> trSync(isArabic, "انشقاق أفقي", "Horizontal Split")
    EditorTransition.LIGHT_LEAK -> trSync(isArabic, "تسرب ضوئي", "Light Leak")
    EditorTransition.DREAMY -> trSync(isArabic, "حالم", "Dreamy")
    EditorTransition.DIP_BLACK -> trSync(isArabic, "تلاشي للأسود", "Dip to Black")
    EditorTransition.DIP_WHITE -> trSync(isArabic, "تلاشي للأبيض", "Dip to White")
    EditorTransition.CIRCLE_CROP -> trSync(isArabic, "قص دائري", "Circle Crop")
    EditorTransition.RADIAL -> trSync(isArabic, "شعاعي دائري", "Radial")
    EditorTransition.HEART -> trSync(isArabic, "قلب", "Heart")
    EditorTransition.PIXELIZE -> trSync(isArabic, "تقطيع بكسل", "Pixelize")
    EditorTransition.RIPPLE -> trSync(isArabic, "تموج ماء", "Ripple")
    EditorTransition.SWIRL -> trSync(isArabic, "دوامة", "Swirl")
    EditorTransition.CROSS_ZOOM -> trSync(isArabic, "زوم متقاطع", "Cross Zoom")
    EditorTransition.GLITCH_MEMORIES -> trSync(isArabic, "تشويش رقمي", "Glitch")
}

fun com.videomix.android.domain.LayerMaskShape.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerMaskShape.RECTANGLE -> trSync(isArabic, "مستطيل", "Rectangle")
    com.videomix.android.domain.LayerMaskShape.ROUNDED -> trSync(isArabic, "دائري الحواف", "Rounded")
    com.videomix.android.domain.LayerMaskShape.CIRCLE -> trSync(isArabic, "دائرة", "Circle")
    com.videomix.android.domain.LayerMaskShape.OVAL -> trSync(isArabic, "بيضاوي", "Oval")
    com.videomix.android.domain.LayerMaskShape.HEART -> trSync(isArabic, "قلب", "Heart")
    com.videomix.android.domain.LayerMaskShape.STAR -> trSync(isArabic, "نجمة", "Star")
    com.videomix.android.domain.LayerMaskShape.DIAMOND -> trSync(isArabic, "معين", "Diamond")
    com.videomix.android.domain.LayerMaskShape.TRIANGLE -> trSync(isArabic, "مثلث", "Triangle")
}

fun EditorEffect.localizedLabel(isArabic: Boolean): String = when (this) {
    EditorEffect.GLITCH -> trSync(isArabic, "تشويش", "Glitch")
    EditorEffect.VHS -> "VHS"
    EditorEffect.FILM_GRAIN -> trSync(isArabic, "تحبب الفيلم", "Film grain")
    EditorEffect.VIGNETTE -> trSync(isArabic, "المقالة القصيرة", "Vignette")
    EditorEffect.GLOW -> trSync(isArabic, "توهج", "Glow")
    EditorEffect.SHAKE -> trSync(isArabic, "هز", "Shake")
    EditorEffect.ZOOM -> trSync(isArabic, "تكبير", "Zoom")
    EditorEffect.RGB_SPLIT -> trSync(isArabic, "تحطم رقمي", "RGB Split")
    EditorEffect.PIXELATE -> trSync(isArabic, "فسيفساء", "Mosaic")
    EditorEffect.MIRROR -> trSync(isArabic, "المرايا الزاوية", "Mirror")
    EditorEffect.FADE -> trSync(isArabic, "تلاشي", "Fade")
    EditorEffect.BLUR -> trSync(isArabic, "التمويه الضبابي", "Gaussian Blur")
    EditorEffect.COLOR_INVERT -> trSync(isArabic, "انعكاس اللون", "Color Invert")
    EditorEffect.HORROR_SHAKE -> trSync(isArabic, "اهتزاز الرعب", "Horror Shake")
    EditorEffect.RIPPLE -> trSync(isArabic, "تموج", "Ripple")
    EditorEffect.FISHEYE -> trSync(isArabic, "عدسة عين السمكة", "Fisheye")
    EditorEffect.SWING -> trSync(isArabic, "تأرجح", "Swing")
    EditorEffect.SHARPEN -> trSync(isArabic, "حد", "Sharpen")
    EditorEffect.AUTO_HDR -> trSync(isArabic, "تلقائي HDR", "Auto HDR")
    EditorEffect.COLOR_ISOLATION -> trSync(isArabic, "عزل اللون", "Color Isolation")
    EditorEffect.OUTLINE -> trSync(isArabic, "الرسوم الخارجية", "Outline")
    EditorEffect.LIGHT_FLASH -> trSync(isArabic, "وميض الأضواء", "Light Flash")
    EditorEffect.WAVE_WARP -> trSync(isArabic, "موجة الاعوجاج 2.0", "Wave Warp 2.0")
    EditorEffect.SLICE -> trSync(isArabic, "شريحة", "Slice")
    EditorEffect.MIRROR_WARP -> trSync(isArabic, "مرآة الاعوجاج", "Mirror Warp")
    EditorEffect.POP_OUT -> trSync(isArabic, "انبثاق", "Pop Out")
    EditorEffect.OVERALL_ANIMATION -> trSync(isArabic, "الرسوم المتحركة الشاملة 4", "Overall Animation 4")
    EditorEffect.GOOD_VIBES -> trSync(isArabic, "إحساس جيد", "Good Vibes")
    EditorEffect.SHAPE_MASK -> trSync(isArabic, "شكل القناع 2", "Shape Mask 2")
    EditorEffect.LINEAR_MASK -> trSync(isArabic, "قناع خطي 2", "Linear Mask 2")
    EditorEffect.CUBE_3D -> trSync(isArabic, "الوجه ثلاثي الأبعاد", "3D Face")
    EditorEffect.MAGNIFIER -> trSync(isArabic, "المكبر", "Magnifier")
    EditorEffect.MOVING_LAYOUT -> trSync(isArabic, "تخطيط متحرك", "Moving Layout")
    EditorEffect.HALFTONE -> trSync(isArabic, "نقاط هالفتون", "Halftone")
    EditorEffect.CROSSHATCH -> trSync(isArabic, "تظليل متقاطع", "Crosshatch")
    EditorEffect.SWIRL -> trSync(isArabic, "دوامة", "Swirl")
    EditorEffect.KALEIDOSCOPE -> trSync(isArabic, "مشكال", "Kaleidoscope")
    EditorEffect.EMBOSS -> trSync(isArabic, "نقش بارز", "Emboss")
    EditorEffect.SKETCH -> trSync(isArabic, "رسم بالقلم", "Pencil Sketch")
    EditorEffect.SEPIA -> trSync(isArabic, "سيبيا عتيق", "Sepia")
    EditorEffect.POSTERIZE -> trSync(isArabic, "بوسترايز", "Posterize")
    EditorEffect.SOLARIZE -> trSync(isArabic, "سولارايز", "Solarize")
    EditorEffect.ZOOM_BLUR -> trSync(isArabic, "تمويه حركة شعاعي", "Zoom Blur")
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
    com.videomix.android.domain.NoiseReductionMode.BASIC_GATE -> trSync(isArabic, "بوابة ضوضاء", "Noise Gate")
    com.videomix.android.domain.NoiseReductionMode.SPECTRAL_DENOISE -> trSync(isArabic, "عزل طيفي", "Spectral Isolation")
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

fun com.videomix.android.domain.DrawingShape.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.DrawingShape.FREEHAND -> trSync(isArabic, "رسم حر", "Freehand")
    com.videomix.android.domain.DrawingShape.GLOW -> trSync(isArabic, "قلم متوهج", "Glow Brush")
    com.videomix.android.domain.DrawingShape.LINE -> trSync(isArabic, "خط", "Line")
    com.videomix.android.domain.DrawingShape.ARROW -> trSync(isArabic, "سهم", "Arrow")
    com.videomix.android.domain.DrawingShape.DOUBLE_ARROW -> trSync(isArabic, "سهم مزدوج", "Double Arrow")
    com.videomix.android.domain.DrawingShape.CROSS -> trSync(isArabic, "علامة ×", "Cross")
    com.videomix.android.domain.DrawingShape.RECTANGLE -> trSync(isArabic, "مربع", "Rectangle")
}

fun com.videomix.android.domain.LayerBlendMode.localizedLabel(isArabic: Boolean): String = when (this) {
    com.videomix.android.domain.LayerBlendMode.NORMAL -> trSync(isArabic, "عادي", "Normal")
    com.videomix.android.domain.LayerBlendMode.MULTIPLY -> trSync(isArabic, "ضاعف", "Multiply")
    com.videomix.android.domain.LayerBlendMode.SCREEN -> trSync(isArabic, "شاشة", "Screen")
    com.videomix.android.domain.LayerBlendMode.OVERLAY -> trSync(isArabic, "تراكب", "Overlay")
    com.videomix.android.domain.LayerBlendMode.DARKEN -> trSync(isArabic, "أغمق", "Darken")
    com.videomix.android.domain.LayerBlendMode.LIGHTEN -> trSync(isArabic, "تفتيح", "Lighten")
    com.videomix.android.domain.LayerBlendMode.ADD -> trSync(isArabic, "أضف", "Add")
    com.videomix.android.domain.LayerBlendMode.COLOR_BURN -> trSync(isArabic, "احتراق الألوان", "Color Burn")
    com.videomix.android.domain.LayerBlendMode.COLOR_DODGE -> trSync(isArabic, "تفتيح اللون", "Color Dodge")
    com.videomix.android.domain.LayerBlendMode.SOFT_LIGHT -> trSync(isArabic, "ضوء ناعم", "Soft Light")
    com.videomix.android.domain.LayerBlendMode.HARD_LIGHT -> trSync(isArabic, "ضوء قوي", "Hard Light")
    com.videomix.android.domain.LayerBlendMode.DIFFERENCE -> trSync(isArabic, "فرق", "Difference")
    com.videomix.android.domain.LayerBlendMode.EXCLUSION -> trSync(isArabic, "إبعاد", "Exclusion")
}
