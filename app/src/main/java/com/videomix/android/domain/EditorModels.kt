package com.videomix.android.domain

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Serializable
enum class EditorPanel {
    CLIPS, AUDIO, TEXT, OVERLAYS, ANIMATION, EFFECTS, CHROMA_KEY, STICKERS, DRAWING, TRANSITIONS, COLOR, BACKGROUND,
    ADJUST, ROTATE_MIRROR, CLIP_GRAPHICS, SPEED, SPEED_CURVE, PAN_ZOOM, VIGNETTE,
    VOLUME_ENVELOPE, EQ, REVERB, VOICE_CHANGER, NOISE_REDUCER, CLIP_INFO
}

/**
 * Explicit 3-level contextual state machine for the VideoMix editor workspace:
 * - [GlobalHub]: Nothing selected (Add mode / KineMaster-style Radial Wheel)
 * - [MainClip]: Primary video/image clip selected on the main timeline track
 * - [Layer]: Independent overlay layer selected (video, image, text, sticker, drawing, line, effect)
 * - [AudioTrack]: Independent timeline audio track selected (music, voiceover, extracted audio)
 */
sealed interface EditorSelectionMode {
    data object GlobalHub : EditorSelectionMode
    data class MainClip(val clipIndex: Int) : EditorSelectionMode
    data class Layer(val layerId: String) : EditorSelectionMode
    data class AudioTrack(val trackId: String) : EditorSelectionMode
}

@Serializable
enum class BlurMode {
    NONE, FULL_FRAME, BLURRED_CANVAS, SELECTED_REGION
}

@Serializable
enum class EditorEffect {
    GLITCH, VHS, FILM_GRAIN, VIGNETTE, GLOW, SHAKE, ZOOM, RGB_SPLIT, PIXELATE, MIRROR, FADE,
    BLUR, COLOR_INVERT, HORROR_SHAKE, RIPPLE, FISHEYE, SWING, SHARPEN, AUTO_HDR,
    COLOR_ISOLATION, OUTLINE, LIGHT_FLASH, WAVE_WARP, SLICE, MIRROR_WARP, POP_OUT,
    OVERALL_ANIMATION, GOOD_VIBES, SHAPE_MASK, LINEAR_MASK, CUBE_3D, MAGNIFIER, MOVING_LAYOUT,
    // Open-source GitHub GLSL Shader Library (MIT / Apache 2.0)
    HALFTONE, CROSSHATCH, SWIRL, KALEIDOSCOPE, EMBOSS, SKETCH, SEPIA, POSTERIZE, SOLARIZE, ZOOM_BLUR
}

@Serializable
enum class EditorTransition {
    FADE, DISSOLVE, SLIDE, PUSH, WIPE, ZOOM, BLUR, FLASH, SPIN,
    CUBE_3D, DOORWAY, PAGE_CURL, FLIP_3D,
    WINDOW_SLICE, DIRECTIONAL_WIPE, SPLIT_HORIZONTAL,
    LIGHT_LEAK, DREAMY, DIP_BLACK, DIP_WHITE,
    CIRCLE_CROP, RADIAL, HEART, PIXELIZE,
    RIPPLE, SWIRL, CROSS_ZOOM, GLITCH_MEMORIES
}

@Serializable
data class EditorTransitionSettings(
    val transition: EditorTransition? = null,
    val durationSeconds: Double = 0.0
) {
    val isEnabled: Boolean get() = transition != null && durationSeconds > 0.0
    val durationMs: Long
        get() = if (isEnabled) (durationSeconds * 1000.0).roundToLong().coerceIn(100L, 2000L) else 0L
}

@Serializable
data class EditorTransitionOverride(
    val fromClipId: String,
    val toClipId: String,
    val transition: EditorTransition? = null,
    val durationSeconds: Double = 0.0
) {
    fun toSettings(): EditorTransitionSettings = EditorTransitionSettings(
        transition = transition,
        durationSeconds = durationSeconds.coerceIn(0.0, 2.0)
    )
}

@Serializable
enum class CanvasRatio {
    ORIGINAL, LANDSCAPE, PORTRAIT, SQUARE, CLASSIC, PORTRAIT_THREE_FOUR, PORTRAIT_FOUR_FIVE, CINEMA, CINEMA_WIDE
}

@Serializable
enum class ImageDisplayMode {
    FIT, FILL, AUTO
}

@Serializable
enum class TextAlignMode {
    START, CENTER, END
}

@Serializable
enum class OverlayFont(val familyName: String, val category: String) {
    TAJAWAL_REGULAR("Tajawal Regular", "Modern"),
    TAJAWAL_MEDIUM("Tajawal Medium", "Modern"),
    TAJAWAL_BOLD("Tajawal Bold", "Display"),
    TAJAWAL("Tajawal ExtraBold", "Display"),
    CAIRO("Cairo", "Modern"),
    AMIRI_REGULAR("Amiri Regular", "Serif"),
    AMIRI("Amiri Bold", "Serif")
}

@Serializable
enum class OverlayTextStyle {
    PILL, OUTLINE, LOWER_THIRD, MINIMAL
}

@Serializable
enum class OverlayAnimation {
    NONE, FADE_IN, SLIDE_UP, ZOOM_IN, BOUNCE, TYPEWRITER, SPIN_IN
}

@Serializable
enum class OverlayExitAnimation {
    NONE, FADE_OUT, SLIDE_DOWN, ZOOM_OUT
}

@Serializable
enum class AnimationEasing {
    LINEAR, EASE_IN_OUT, EASE_OUT_BACK
}

@Serializable
enum class MotionPreset {
    NONE, KEN_BURNS_IN, KEN_BURNS_OUT, PAN_LEFT, PAN_RIGHT, BOUNCE_POP, CAMERA_SHAKE, SLOW_SPIN,
    // Open-source Motion Library (Animate.css MIT / EaseMotion MIT / LottieFiles MIT)
    HEARTBEAT, RUBBER_BAND, JELLO, WOBBLE, PULSE_ZOOM, FLOAT_DRIFT, TILT_3D, ZOOM_PUNCH, SWING_PENDULUM, SLIDE_REVEAL
}

@Serializable
enum class CaptionAnimation {
    NONE, FADE_IN, SLIDE_UP, POP
}

@Serializable
enum class SpeedRampPreset {
    UNIFORM, CUSTOM, MONTAGE, HERO_SLOWMO, BULLET, JUMP_CUT, FLASH_IN, FLASH_OUT, RAMP_UP;

    /**
     * Normalized speed multiplier at normalized clip progress [0f..1f].
     */
    fun speedAt(progress: Float, baseSpeed: Float = 1.0f): Float {
        val p = progress.coerceIn(0f, 1f)
        val ramp = when (this) {
            UNIFORM -> 1.0f
            CUSTOM -> when {
                p < 0.25f -> 1.15f
                p < 0.5f -> 0.75f
                p < 0.75f -> 1.55f
                else -> 1.0f
            }
            MONTAGE -> when {
                p < 0.25f -> 1.8f
                p < 0.55f -> 0.5f
                p < 0.8f -> 1.6f
                else -> 0.85f
            }
            HERO_SLOWMO -> when {
                p < 0.3f -> 1.4f
                p < 0.7f -> 0.38f
                else -> 1.5f
            }
            BULLET -> when {
                p < 0.2f -> 2.4f
                p < 0.5f -> 0.45f
                p < 0.75f -> 0.45f
                else -> 2.2f
            }
            JUMP_CUT -> when {
                p < 0.35f -> 2.0f
                p < 0.65f -> 1.0f
                else -> 2.5f
            }
            FLASH_IN -> when {
                p < 0.25f -> 2.6f
                p < 0.5f -> 1.6f
                else -> 0.85f
            }
            FLASH_OUT -> when {
                p < 0.5f -> 0.85f
                p < 0.75f -> 1.6f
                else -> 2.6f
            }
            RAMP_UP -> 0.6f + p * 1.8f
        }
        return (ramp * baseSpeed).coerceIn(0.125f, 4.0f)
    }

    fun averageFactor(): Float = when (this) {
        UNIFORM -> 1.0f
        CUSTOM -> 1.11f
        MONTAGE -> 1.08f
        HERO_SLOWMO -> 0.86f
        BULLET -> 1.12f
        JUMP_CUT -> 1.68f
        FLASH_IN -> 1.48f
        FLASH_OUT -> 1.48f
        RAMP_UP -> 1.5f
    }

    /**
     * Normalized (x, y) control points for rendering the curve preview icon (y=1 fast, y=0 slow).
     */
    fun curvePoints(): List<Pair<Float, Float>> = when (this) {
        UNIFORM -> listOf(0f to 0.5f, 1f to 0.5f)
        CUSTOM -> listOf(0f to 0.5f, 0.25f to 0.7f, 0.5f to 0.3f, 0.75f to 0.8f, 1f to 0.45f)
        MONTAGE -> listOf(0f to 0.5f, 0.22f to 0.8f, 0.45f to 0.22f, 0.72f to 0.8f, 1f to 0.35f)
        HERO_SLOWMO -> listOf(0f to 0.75f, 0.28f to 0.2f, 0.72f to 0.2f, 1f to 0.75f)
        BULLET -> listOf(0f to 0.25f, 0.3f to 0.82f, 0.7f to 0.82f, 1f to 0.25f)
        JUMP_CUT -> listOf(0f to 0.8f, 0.25f to 0.25f, 0.5f to 0.85f, 0.75f to 0.25f, 1f to 0.8f)
        FLASH_IN -> listOf(0f to 0.88f, 0.35f to 0.45f, 1f to 0.3f)
        FLASH_OUT -> listOf(0f to 0.3f, 0.65f to 0.45f, 1f to 0.88f)
        RAMP_UP -> listOf(0f to 0.22f, 0.5f to 0.52f, 1f to 0.86f)
    }
}

@Serializable
data class ChromaKeySettings(
    val enabled: Boolean = false,
    val keyColorHex: Long = 0xFF00C853,
    val similarity: Float = 0.36f,
    val tolerance: Float = 0.0f,
    val smoothness: Float = 0.14f,
    val feathering: Float = 0.0f,
    val spillSuppression: Float = 0.35f,
    val backgroundImageUri: String? = null,
    val backgroundVideoUri: String? = null,
    val showMask: Boolean = false,
    val detailCurve: Float = 0.5f
)

@Serializable
enum class NoiseReductionMode {
    OFF,
    BASIC_GATE,
    SPECTRAL_DENOISE
}

@Serializable
data class Keyframe(
    val id: String = "kf-${UUID.randomUUID().toString().take(8)}",
    val timeMs: Long,
    val offsetX: Float = 0f, // normalized [-0.5..0.5]
    val offsetY: Float = 0f, // normalized [-0.5..0.5]
    val scale: Float = 1.0f, // [0.5..2.5]
    val rotation: Float = 0f, // degrees [-180..180]
    val opacity: Float = 1.0f // [0.0..1.0]
)

data class SampledTransform(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val opacity: Float = 1.0f
)

fun applyEasing(p: Float, easing: AnimationEasing): Float {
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

fun sampleKeyframes(
    keyframes: List<Keyframe>,
    timeMs: Long,
    easing: AnimationEasing = AnimationEasing.EASE_IN_OUT
): SampledTransform {
    if (keyframes.isEmpty()) return SampledTransform()
    val sorted = keyframes.sortedBy { it.timeMs }
    if (timeMs <= sorted.first().timeMs) {
        val k = sorted.first()
        return SampledTransform(k.offsetX, k.offsetY, k.scale, k.rotation, k.opacity.coerceIn(0f, 1f))
    }
    if (timeMs >= sorted.last().timeMs) {
        val k = sorted.last()
        return SampledTransform(k.offsetX, k.offsetY, k.scale, k.rotation, k.opacity.coerceIn(0f, 1f))
    }
    for (i in 0 until sorted.lastIndex) {
        val a = sorted[i]
        val b = sorted[i + 1]
        if (timeMs in a.timeMs..b.timeMs) {
            val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
            val t = ((timeMs - a.timeMs).toFloat() / span).coerceIn(0f, 1f)
            val e = applyEasing(t, easing)
            return SampledTransform(
                offsetX = a.offsetX + (b.offsetX - a.offsetX) * e,
                offsetY = a.offsetY + (b.offsetY - a.offsetY) * e,
                scale = a.scale + (b.scale - a.scale) * e,
                rotation = a.rotation + (b.rotation - a.rotation) * e,
                opacity = (a.opacity + (b.opacity - a.opacity) * e).coerceIn(0f, 1f)
            )
        }
    }
    return SampledTransform()
}

@Serializable
enum class EqPreset(val gains: List<Float>) {
    NORMAL(listOf(0f, 0f, 0f, 0f, 0f)),
    AM_RADIO(listOf(-10f, -3f, 4.5f, 2.5f, -10f)),
    ACOUSTIC(listOf(3f, 2.5f, 1.5f, 3f, 2f)),
    BASS_REDUCER(listOf(-6f, -4f, 0f, 1f, 1f)),
    BASS_BOOSTER(listOf(6f, 4.5f, 0f, 0f, 0.5f)),
    TREBLE_BOOSTER(listOf(0f, 0f, 1f, 4.5f, 6.5f)),
    TREBLE_REDUCER(listOf(1f, 0.5f, 0f, -4.5f, -6.5f)),
    HIP_HOP(listOf(5.5f, 4f, -0.5f, 1.5f, 3.5f)),
    JAZZ(listOf(3.5f, 2f, -1.5f, 2f, 3.5f)),
    NATURAL(listOf(1f, 0.5f, 0.5f, 1f, 0.5f)),
    POP(listOf(-1.5f, 2f, 4f, 2.5f, -1f)),
    RNB(listOf(4.5f, 3f, -1.5f, 2f, 3f)),
    ROCK(listOf(4.5f, 2.5f, -1.5f, 3f, 4.5f)),
    VOCAL(listOf(-2.5f, -0.5f, 4f, 4.5f, 1.5f)),
    BGM_MODE(listOf(-1f, -1.5f, -3.5f, 0.5f, 1.5f))
}

@Serializable
data class AudioEqSettings(
    val band60Db: Float = 0f,     // 60 Hz low shelf
    val lowGainDb: Float = 0f,    // 230 Hz peak (backward-compat name)
    val midGainDb: Float = 0f,    // 910 Hz peak
    val highGainDb: Float = 0f,   // 3.6 kHz peak
    val band14kDb: Float = 0f     // 14 kHz high shelf
) {
    val isNeutral: Boolean
        get() = kotlin.math.abs(band60Db) < 0.25f &&
            kotlin.math.abs(lowGainDb) < 0.25f &&
            kotlin.math.abs(midGainDb) < 0.25f &&
            kotlin.math.abs(highGainDb) < 0.25f &&
            kotlin.math.abs(band14kDb) < 0.25f

    companion object {
        fun fromPreset(preset: EqPreset): AudioEqSettings {
            val g = preset.gains
            return AudioEqSettings(g[0], g[1], g[2], g[3], g[4])
        }
    }
}

@Serializable
data class VolumeEnvelopePoint(
    val timeFraction: Float, // [0f..1f] across clip duration
    val volume: Float = 1.0f // [0f..2.0f]
)

fun sampleVolumeEnvelope(points: List<VolumeEnvelopePoint>, progress: Float): Float {
    if (points.isEmpty()) return 1.0f
    val sorted = points.sortedBy { it.timeFraction }
    val p = progress.coerceIn(0f, 1f)
    if (p <= sorted.first().timeFraction) return sorted.first().volume.coerceIn(0f, 2.0f)
    if (p >= sorted.last().timeFraction) return sorted.last().volume.coerceIn(0f, 2.0f)
    for (i in 0 until sorted.lastIndex) {
        val a = sorted[i]
        val b = sorted[i + 1]
        if (p in a.timeFraction..b.timeFraction) {
            val span = (b.timeFraction - a.timeFraction).coerceAtLeast(0.0001f)
            val t = ((p - a.timeFraction) / span).coerceIn(0f, 1f)
            return (a.volume + (b.volume - a.volume) * t).coerceIn(0f, 2.0f)
        }
    }
    return 1.0f
}

/**
 * Independent original-audio settings stored per video clip on the timeline.
 * Persists with the project and drives both real-time preview and final export.
 */
@Serializable
data class ClipAudioSettings(
    val muted: Boolean = false,
    val autoVolume: Boolean = false,
    val volume: Float = 1.0f,
    val leftVolume: Float = 1.0f,
    val rightVolume: Float = 1.0f,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val noiseReductionMode: NoiseReductionMode = NoiseReductionMode.OFF,
    val pitchSemitones: Float = 0f,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eq: AudioEqSettings = AudioEqSettings(),
    val reverbPreset: ReverbPreset = ReverbPreset.NORMAL,
    val voiceEffect: VoiceEffect = VoiceEffect.NONE,
    val volumeEnvelope: List<VolumeEnvelopePoint> = emptyList()
) {
    val effectiveVolume: Float
        get() = if (muted) 0f else (if (autoVolume) (volume * 1.18f) else volume).coerceIn(0f, 2.0f)

    val effectiveLeftGain: Float
        get() = (effectiveVolume * leftVolume.coerceIn(0f, 1.0f)).coerceIn(0f, 2.0f)

    val effectiveRightGain: Float
        get() = (effectiveVolume * rightVolume.coerceIn(0f, 1.0f)).coerceIn(0f, 2.0f)

    val isDefault: Boolean
        get() = !muted &&
            !autoVolume &&
            kotlin.math.abs(volume - 1.0f) < 0.01f &&
            kotlin.math.abs(leftVolume - 1.0f) < 0.01f &&
            kotlin.math.abs(rightVolume - 1.0f) < 0.01f &&
            fadeInSec <= 0.05f &&
            fadeOutSec <= 0.05f &&
            noiseReductionMode == NoiseReductionMode.OFF &&
            kotlin.math.abs(pitchSemitones) < 0.05f &&
            eq.isNeutral &&
            reverbPreset == ReverbPreset.NORMAL &&
            voiceEffect == VoiceEffect.NONE &&
            volumeEnvelope.isEmpty()

    fun hasActiveEffects(): Boolean =
        autoVolume ||
            kotlin.math.abs(leftVolume - 1.0f) >= 0.01f ||
            kotlin.math.abs(rightVolume - 1.0f) >= 0.01f ||
            noiseReductionMode != NoiseReductionMode.OFF ||
            kotlin.math.abs(pitchSemitones) >= 0.05f ||
            !eq.isNeutral ||
            reverbPreset != ReverbPreset.NORMAL ||
            voiceEffect != VoiceEffect.NONE ||
            fadeInSec > 0.05f ||
            fadeOutSec > 0.05f ||
            volumeEnvelope.isNotEmpty()
}

@Serializable
data class AudioTrackItem(
    val id: String = "atrk-${UUID.randomUUID().toString().take(8)}",
    val uriString: String,
    val name: String,
    val isVoiceover: Boolean = false,
    val volume: Float = 0.85f,
    val speed: Float = 1.0f,
    val offsetMs: Long = 0L,
    val durationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val sourceDurationMs: Long = 0L,
    val muted: Boolean = false,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val voiceEffect: VoiceEffect = VoiceEffect.NONE
)

@Serializable
enum class ExportCodec {
    H264, H265
}

@Serializable
enum class ExportQuality(val bitsPerPixel: Double) {
    MASTER(0.18),
    HIGH(0.12),
    BALANCED(0.075),
    COMPACT(0.045)
}

@Serializable
data class CaptionItem(
    val id: String = "cap-${UUID.randomUUID().toString().take(8)}",
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val animation: CaptionAnimation = CaptionAnimation.FADE_IN
)

@Serializable
enum class ClipGraphicPreset(
    val labelAr: String,
    val labelEn: String,
    val categoryAr: String,
    val categoryEn: String
) {
    NONE("لا شيء", "None", "لا شيء", "None"),
    TITLE_BASIC("عنوان أساسي", "Basic Title", "تأثيرات العنوان", "Title FX"),
    TITLE_CINEMA("عنوان سينمائي", "Cinema Title", "تأثيرات العنوان", "Title FX"),
    TITLE_LOWER_THIRD("شريط سفلي أنيق", "Lower Third", "تأثيرات العنوان", "Title FX"),
    EMOTIONAL("عاطفي", "Sentimental", "عاطفي", "Sentimental"),
    POWERFUL("قوي وديناميكي", "Powerful", "قوي", "Powerful"),
    TRAVEL("رحلات وأنشطة", "Travel", "رحلات وأنشطة", "Travel"),
    HEART_TUNNEL("نفق القلب", "Heart Tunnel", "حب ورومانسية", "Love"),
    LOVE_STORY("قصة حب", "Love Story", "حب ورومانسية", "Love"),
    OUTLINE_FRAME("إطار خارجي", "Outline Frame", "إطارات", "Frames"),
    FILM_STYLE("نمط الأفلام", "Film Strip", "إطارات", "Frames"),
    VLOG_STYLE("أسلوب الفلوق", "Vlog Frame", "فلوق", "Vlog"),
    POLAROID("طباعة صور", "Photo Print", "إطارات", "Frames"),
    TIMELINE_BAR("شريط زمني", "Timeline Bar", "حديث", "Modern"),
    MODERN_GRID("الشبكة الحديثة", "Modern Grid", "حديث", "Modern"),
    ORNATE_FRAME("إطار مزخرف", "Ornate Frame", "إطارات", "Frames"),
    PHOTO_GALLERY("معرض الصور", "Photo Gallery", "حديث", "Modern"),
    PROMO_BADGE("حدث ترويجي", "Promo Event", "حديث", "Modern"),
    CUTE_NOTES("ملاحظات جميلة", "Cute Notes", "فلوق", "Vlog"),
    // Open-source Clip Graphics Library templates
    BREAKING_NEWS("أخبار عاجلة", "Breaking News", "بث وأخبار", "Broadcast"),
    CYBERPUNK_HUD("واجهة سايبربانك", "Cyberpunk HUD", "ساي فاي", "Sci-Fi"),
    VHS_CAMCORDER("كاميرا VHS", "VHS Camcorder", "ريترُو", "Retro"),
    PODCAST_WAVE("بودكاست وموجة", "Podcast Wave", "صوتيات", "Audio"),
    MAGAZINE_COVER("غلاف مجلة", "Magazine Cover", "إطارات", "Frames"),
    SOCIAL_STORY("ستوري تواصل", "Social Story", "تواصل", "Social"),
    NEON_CORNERS("زوايا نيون", "Neon Corners", "نيون", "Neon"),
    COMIC_POP("كوميكس بوب", "Comic Pop", "فن وبوب", "Pop Art"),
    GOLD_WEDDING("دعوة ذهبية", "Gold Wedding", "مناسبات", "Events"),
    TRAVEL_STAMP("ختم سفر", "Travel Stamp", "رحلات وأنشطة", "Travel"),
    QUOTE_CARD("بطاقة اقتباس", "Quote Card", "تأثيرات العنوان", "Title FX"),
    SPORTS_SCORE("شريط رياضي", "Sports Score", "بث وأخبار", "Broadcast")
}

@Serializable
data class EditorClip(
    val id: String,
    val uriString: String,
    val name: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = durationMs,
    val speed: Double = 1.0,
    val width: Int = 1280,
    val height: Int = 720,
    val hasAudio: Boolean = true,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropZoom: Float = 1.0f,
    val panX: Float = 0.0f,
    val panY: Float = 0.0f,
    val isStillImage: Boolean = false,
    val reversed: Boolean = false,
    val originalUriString: String? = null,
    val speedRamp: SpeedRampPreset = SpeedRampPreset.UNIFORM,
    val motionPreset: MotionPreset = MotionPreset.NONE,
    val keyframes: List<Keyframe> = emptyList(),
    val chromaKey: ChromaKeySettings = ChromaKeySettings(),
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val audioSettings: ClipAudioSettings = ClipAudioSettings(),
    val keepPitch: Boolean = true,
    val panZoomLinked: Boolean = true,
    val endCropZoom: Float = 1.0f,
    val endPanX: Float = 0.0f,
    val endPanY: Float = 0.0f,
    val clipGraphic: ClipGraphicPreset = ClipGraphicPreset.NONE,
    val clipGraphicText: String = ""
) {
    val safeDurationMs: Long get() = durationMs.coerceAtLeast(1L)
    val safeTrimStartMs: Long get() = trimStartMs.coerceIn(0L, safeDurationMs - 1L)
    val safeTrimEndMs: Long get() = trimEndMs.coerceIn(safeTrimStartMs + 1L, safeDurationMs)
    val selectedDurationMs: Long get() = (safeTrimEndMs - safeTrimStartMs).coerceAtLeast(1L)
    val safeSpeed: Double get() = speed.coerceIn(0.125, 4.0)
    val safeRotation: Int get() = ((rotationDegrees % 360) + 360) % 360
    val safeCropZoom: Float get() = cropZoom.coerceIn(1.0f, 3.0f)
    val safeEndCropZoom: Float get() = endCropZoom.coerceIn(1.0f, 3.0f)
    val outputDurationMs: Long
        get() = if (isStillImage) {
            safeDurationMs
        } else {
            val effective = (safeSpeed * speedRamp.averageFactor()).coerceIn(0.125, 4.0)
            (selectedDurationMs / effective).roundToLong().coerceAtLeast(1L)
        }
}

@Serializable
data class ColorAdjustments(
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val exposure: Double = 0.0,
    val temperature: Double = 0.0,
    val tint: Double = 0.0,
    val highlights: Double = 0.0,
    val shadows: Double = 0.0,
    val sharpness: Double = 0.0,
    val vibrance: Double = 0.0,
    val gain: Double = 0.0,
    val gamma: Double = 0.0,
    val lift: Double = 0.0,
    val hue: Double = 0.0
)

@Serializable
data class EditorDraft(
    val id: String = "proj-${UUID.randomUUID().toString().take(8)}",
    val name: String = "مشروع جديد",
    val clips: List<EditorClip> = emptyList(),
    val selectedClipIndex: Int = 0,
    val panel: EditorPanel = EditorPanel.CLIPS,
    val color: ColorAdjustments = ColorAdjustments(),
    val filterPresetId: String = "none",
    val filterIntensity: Double = 1.0,
    val effects: Set<EditorEffect> = emptySet(),
    val effectIntensity: Double = 0.55,
    val effectBlockSize: Float = 0.5f,
    val effectSpeed: Float = 1.0f,
    val effectAccentColorHex: Long = 0xFF8B5CF6L,
    val blurMode: BlurMode = BlurMode.NONE,
    val blurStrength: Double = 12.0,
    val backgroundTransparent: Boolean = false,
    val vignetteEnabled: Boolean = false,
    val vignetteIntensity: Float = 0.55f,
    val regionLeft: Double = 0.25,
    val regionTop: Double = 0.25,
    val regionWidth: Double = 0.5,
    val regionHeight: Double = 0.5,
    val transition: EditorTransition = EditorTransition.FADE,
    val transitionSeconds: Double = 1.5,
    val transitionOverrides: List<EditorTransitionOverride> = emptyList(),
    val canvasRatio: CanvasRatio = CanvasRatio.ORIGINAL,
    val imageDisplayMode: ImageDisplayMode = ImageDisplayMode.AUTO,
    val defaultImageDurationSec: Float = 4.5f,
    val defaultTransitionDurationSec: Float = 1.5f,
    val backgroundColorHex: Long = 0xFF0E1018,
    val outputHeight: Int = 1080,
    val fps: Int = 30,
    val quality: ExportQuality = ExportQuality.HIGH,
    val exportCodec: ExportCodec = ExportCodec.H264,
    val customBitrateMbps: Float? = null,
    val muteOriginal: Boolean = false,
    val originalVolume: Double = 1.0,
    val audioFadeInSec: Double = 0.0,
    val audioFadeOutSec: Double = 0.0,
    val voiceEffect: VoiceEffect = VoiceEffect.NONE,
    val audioPitchSemitones: Float = 0f,
    val audioEq: AudioEqSettings = AudioEqSettings(),
    val noiseReduction: Boolean = false,
    val noiseReductionMode: NoiseReductionMode = if (noiseReduction) NoiseReductionMode.BASIC_GATE else NoiseReductionMode.OFF,
    val audioDucking: Boolean = false,
    val musicVolume: Double = 0.7,
    val musicSpeed: Double = 1.0,
    val musicUri: String? = null,
    val musicName: String? = null,
    val voiceoverUri: String? = null,
    val voiceoverName: String? = null,
    val voiceoverVolume: Double = 1.0,
    val audioTracks: List<AudioTrackItem> = emptyList(),
    val overlayText: String = "",
    val overlayFont: OverlayFont = OverlayFont.TAJAWAL,
    val overlayFontRef: String? = null,
    val overlayTextColorHex: Long = 0xFFFFFFFF,
    val overlayTextBgColorHex: Long = 0xB90C0E18,
    val overlayTextShadow: Boolean = true,
    val overlayTextStyle: OverlayTextStyle = OverlayTextStyle.PILL,
    val overlayTextAlign: TextAlignMode = TextAlignMode.CENTER,
    val overlayLetterSpacing: Float = 0f,
    val overlayLineSpacing: Float = 1.15f,
    val overlayOutlineWidth: Float = 1.0f,
    val overlayAnimation: OverlayAnimation = OverlayAnimation.NONE,
    val overlayExitAnimation: OverlayExitAnimation = OverlayExitAnimation.NONE,
    val overlayEasing: AnimationEasing = AnimationEasing.EASE_IN_OUT,
    val overlayAnimDurationSec: Float = 0.65f,
    val stickerKey: String = "",
    val stickerAnimated: Boolean = false,
    val overlayX: Double = 0.5,
    val overlayY: Double = 0.78,
    val overlayScale: Double = 1.0,
    val overlayImageUri: String? = null,
    val overlayImageName: String? = null,
    val overlayImageCorner: Int = 1, // 0 TL, 1 TR, 2 BL, 3 BR, 4 Center
    val overlayImageScale: Double = 0.24,
    val overlayImageOpacity: Double = 0.92,
    val overlayImageStartMs: Long = 0L,
    val overlayImageEndMs: Long = 0L, // 0 = full video
    val imagePaddingFraction: Float = 0f,
    val captions: List<CaptionItem> = emptyList(),
    val captionAnimation: CaptionAnimation = CaptionAnimation.FADE_IN,
    val timelineZoom: Float = 1.0f,
    val layers: List<EditorLayer> = emptyList(),
    val selectedLayerId: String? = null
) {
    val selectedLayer: EditorLayer?
        get() = selectedLayerId?.let { id -> layers.firstOrNull { it.id == id } }
    val selectedClip: EditorClip?
        get() = if (clips.isEmpty()) null else clips[selectedClipIndex.coerceIn(0, clips.lastIndex)]

    /**
     * Unified view of all independent audio tracks (modern audioTracks list plus legacy music/voiceover).
     */
    val effectiveAudioTracks: List<AudioTrackItem>
        get() {
            if (audioTracks.isNotEmpty()) return audioTracks
            val legacy = mutableListOf<AudioTrackItem>()
            if (!musicUri.isNullOrBlank()) {
                legacy.add(
                    AudioTrackItem(
                        id = "legacy-music",
                        uriString = musicUri,
                        name = musicName ?: "Music",
                        isVoiceover = false,
                        volume = musicVolume.toFloat(),
                        speed = musicSpeed.toFloat(),
                        fadeInSec = audioFadeInSec.toFloat(),
                        fadeOutSec = audioFadeOutSec.toFloat()
                    )
                )
            }
            if (!voiceoverUri.isNullOrBlank()) {
                legacy.add(
                    AudioTrackItem(
                        id = "legacy-voiceover",
                        uriString = voiceoverUri,
                        name = voiceoverName ?: "Voiceover",
                        isVoiceover = true,
                        volume = voiceoverVolume.toFloat(),
                        speed = 1.0f,
                        voiceEffect = voiceEffect
                    )
                )
            }
            return legacy
        }

    val defaultTransition: EditorTransitionSettings
        get() = EditorTransitionSettings(
            transition = transition,
            durationSeconds = transitionSeconds.coerceIn(0.0, 2.0)
        )

    val outputDurationMs: Long
        get() {
            if (clips.isEmpty()) return 0L
            var total = clips.sumOf { it.outputDurationMs }
            for (index in 0 until clips.lastIndex) {
                val settings = transitionForBoundary(index)
                if (settings.isEnabled) {
                    val maxAllowed = (minOf(clips[index].outputDurationMs, clips[index + 1].outputDurationMs) - 50L)
                        .coerceAtLeast(0L)
                    total -= settings.durationMs.coerceAtMost(maxAllowed)
                }
            }
            return total.coerceAtLeast(1L)
        }

    fun transitionForBoundary(boundaryIndex: Int): EditorTransitionSettings {
        if (boundaryIndex < 0 || boundaryIndex >= clips.lastIndex) return defaultTransition
        val fromId = clips[boundaryIndex].id
        val toId = clips[boundaryIndex + 1].id
        return transitionOverrides
            .firstOrNull { it.fromClipId == fromId && it.toClipId == toId }
            ?.toSettings()
            ?: defaultTransition
    }

    fun retainAdjacentTransitionOverrides(nextClips: List<EditorClip>): List<EditorTransitionOverride> {
        val adjacentPairs = buildSet {
            for (index in 0 until nextClips.lastIndex) {
                add("${nextClips[index].id}\u0000${nextClips[index + 1].id}")
            }
        }
        val seen = mutableSetOf<String>()
        return transitionOverrides.filter { override ->
            val key = "${override.fromClipId}\u0000${override.toClipId}"
            adjacentPairs.contains(key) && seen.add(key)
        }
    }

    fun transitionOverridesAfterSplit(
        splitClipId: String,
        rightClipId: String,
        nextClipId: String?
    ): List<EditorTransitionOverride> {
        val movedOverride = nextClipId?.let { nextId ->
            transitionOverrides.firstOrNull {
                it.fromClipId == splitClipId && it.toClipId == nextId
            }
        }
        val filtered = transitionOverrides.filterNot {
            movedOverride != null && it.fromClipId == splitClipId && it.toClipId == nextClipId
        }.toMutableList()
        if (movedOverride != null) {
            filtered.add(movedOverride.copy(fromClipId = rightClipId))
        }
        return filtered
    }

    fun targetCanvasSize(sourceWidth: Int, sourceHeight: Int, rotationDegrees: Int = 0): Pair<Int, Int> {
        val safeH = evenDimension(outputHeight.coerceIn(480, 2160))
        val swap = ((rotationDegrees % 360) + 360) % 360 in listOf(90, 270)
        val rawSrcW = if (swap) sourceHeight else sourceWidth
        val rawSrcH = if (swap) sourceWidth else sourceHeight
        val safeSrcW = if (rawSrcW > 0) rawSrcW else 16
        val safeSrcH = if (rawSrcH > 0) rawSrcH else 9
        val rawW = when (canvasRatio) {
            CanvasRatio.ORIGINAL -> safeH.toDouble() * safeSrcW / safeSrcH
            CanvasRatio.LANDSCAPE -> safeH.toDouble() * 16.0 / 9.0
            CanvasRatio.PORTRAIT -> safeH.toDouble() * 9.0 / 16.0
            CanvasRatio.SQUARE -> safeH.toDouble()
            CanvasRatio.CLASSIC -> safeH.toDouble() * 4.0 / 3.0
            CanvasRatio.PORTRAIT_THREE_FOUR -> safeH.toDouble() * 3.0 / 4.0
            CanvasRatio.PORTRAIT_FOUR_FIVE -> safeH.toDouble() * 4.0 / 5.0
            CanvasRatio.CINEMA -> safeH.toDouble() * 21.0 / 9.0
            CanvasRatio.CINEMA_WIDE -> safeH.toDouble() * 2.25
        }
        return evenDimension(rawW.roundToInt().coerceAtLeast(2)) to safeH
    }

    fun computedVideoBitrateBps(canvasW: Int, canvasH: Int): Int {
        val overrideBps = customBitrateMbps?.let { (it * 1_000_000f).roundToInt() }
        if (overrideBps != null) return overrideBps.coerceIn(500_000, 60_000_000)
        return (canvasW.toLong() * canvasH.toLong() * fps * quality.bitsPerPixel)
            .roundToInt()
            .coerceIn(500_000, 50_000_000)
    }

    fun estimatedExportSizeBytes(): Long {
        val first = clips.firstOrNull() ?: return 0L
        val (w, h) = targetCanvasSize(first.width, first.height)
        val videoBps = computedVideoBitrateBps(w, h).toLong()
        val audioBps = 192_000L
        val sec = (outputDurationMs / 1000.0).coerceAtLeast(0.5)
        return (((videoBps + audioBps) / 8.0) * sec).roundToLong()
    }

    companion object {
        private fun evenDimension(value: Int): Int = if (value % 2 == 0) value else (value - 1).coerceAtLeast(2)
    }
}

@Serializable
data class ArchivedDraft(
    val savedAtIso: String,
    val draft: EditorDraft
)

/**
 * Computes the timeline start offset (ms) of [clipIndex], accounting for transition overlaps.
 */
fun clipTimelineOffsetMs(draft: EditorDraft, clipIndex: Int): Long {
    if (draft.clips.isEmpty() || clipIndex <= 0) return 0L
    val targetIdx = clipIndex.coerceIn(0, draft.clips.lastIndex)
    var acc = 0L
    for (i in 0 until targetIdx) {
        acc += draft.clips[i].outputDurationMs
        val trans = draft.transitionForBoundary(i)
        if (trans.isEnabled) {
            val maxAllowed = (minOf(draft.clips[i].outputDurationMs, draft.clips[i + 1].outputDurationMs) - 50L)
                .coerceAtLeast(0L)
            acc -= trans.durationMs.coerceAtMost(maxAllowed)
        }
    }
    return acc.coerceAtLeast(0L)
}

/**
 * Extracts a main video clip's audio into an independent [AudioTrackItem] positioned directly
 * below the clip on the timeline and mutes the source clip so audio does not double up.
 */
fun extractClipAudioAsLayer(
    draft: EditorDraft,
    clipIndex: Int,
    extractedUri: String,
    displayName: String,
    durationMs: Long,
    autoMuteSource: Boolean = true
): Pair<EditorDraft, AudioTrackItem> {
    require(draft.clips.isNotEmpty()) { "No clip available to extract audio from." }
    val safeIndex = clipIndex.coerceIn(0, draft.clips.lastIndex)
    val clip = draft.clips[safeIndex]
    val offsetMs = clipTimelineOffsetMs(draft, safeIndex)
    val trackDurationMs = if (durationMs > 0L) durationMs else clip.outputDurationMs
    val newTrack = AudioTrackItem(
        uriString = extractedUri,
        name = displayName,
        isVoiceover = false,
        volume = clip.audioSettings.volume.coerceIn(0.1f, 2.0f),
        speed = 1.0f,
        offsetMs = offsetMs,
        durationMs = trackDurationMs,
        trimStartMs = 0L,
        sourceDurationMs = trackDurationMs,
        muted = false,
        fadeInSec = clip.audioSettings.fadeInSec,
        fadeOutSec = clip.audioSettings.fadeOutSec,
        voiceEffect = clip.audioSettings.voiceEffect
    )
    val nextClips = draft.clips.toMutableList()
    if (autoMuteSource) {
        nextClips[safeIndex] = clip.copy(audioSettings = clip.audioSettings.copy(muted = true))
    }
    val nextTracks = draft.effectiveAudioTracks + newTrack
    val updatedDraft = draft.copy(
        clips = nextClips,
        audioTracks = nextTracks,
        musicUri = null,
        musicName = null,
        voiceoverUri = null,
        voiceoverName = null
    )
    return updatedDraft to newTrack
}

/**
 * Extracts a video overlay layer's audio into an independent [AudioTrackItem] positioned at
 * [EditorLayer.startMs] and mutes the source video layer (`muteVideoAudio = true`).
 */
fun extractVideoLayerAudioAsLayer(
    draft: EditorDraft,
    layerId: String,
    extractedUri: String,
    displayName: String,
    durationMs: Long,
    autoMuteSource: Boolean = true
): Pair<EditorDraft, AudioTrackItem>? {
    val layer = draft.layers.firstOrNull { it.id == layerId } ?: return null
    val windowMs = (layer.endMs - layer.startMs).coerceAtLeast(350L)
    val initialDurationMs = if (durationMs > 0L) minOf(durationMs, windowMs) else windowMs
    val fullSourceMs = if (durationMs > 0L) maxOf(durationMs, initialDurationMs) else windowMs
    val newTrack = AudioTrackItem(
        uriString = extractedUri,
        name = displayName,
        isVoiceover = false,
        volume = 1.0f,
        speed = 1.0f,
        offsetMs = layer.startMs.coerceAtLeast(0L),
        durationMs = initialDurationMs,
        trimStartMs = 0L,
        sourceDurationMs = fullSourceMs,
        muted = false
    )
    val nextLayers = draft.layers.map {
        if (autoMuteSource && it.id == layer.id) it.copy(muteVideoAudio = true) else it
    }
    val nextTracks = draft.effectiveAudioTracks + newTrack
    val updatedDraft = draft.copy(
        layers = nextLayers,
        audioTracks = nextTracks,
        musicUri = null,
        musicName = null,
        voiceoverUri = null,
        voiceoverName = null
    )
    return updatedDraft to newTrack
}

/**
 * Removes an independent audio track cleanly while migrating legacy audio fields.
 */
fun removeAudioTrackFromDraft(draft: EditorDraft, trackId: String): EditorDraft {
    val nextTracks = draft.effectiveAudioTracks.filterNot { it.id == trackId }
    return draft.copy(
        audioTracks = nextTracks,
        musicUri = null,
        musicName = null,
        voiceoverUri = null,
        voiceoverName = null
    )
}

/**
 * Duplicates an existing audio track directly after its source entry.
 */
fun duplicateAudioTrackInDraft(draft: EditorDraft, trackId: String): Pair<EditorDraft, AudioTrackItem>? {
    val current = draft.effectiveAudioTracks
    val source = current.firstOrNull { it.id == trackId } ?: return null
    val copy = source.copy(
        id = "atrk-${UUID.randomUUID().toString().take(8)}",
        name = "${source.name} (2)",
        offsetMs = (source.offsetMs + 400L).coerceAtLeast(0L)
    )
    val updatedDraft = draft.copy(
        audioTracks = current + copy,
        musicUri = null,
        musicName = null,
        voiceoverUri = null,
        voiceoverName = null
    )
    return updatedDraft to copy
}

/**
 * Computes the updated [AudioTrackItem] when moving its start edge on an LTR timeline.
 * - Positive [deltaMs] (dragging left-to-right) trims the start and shrinks the bar.
 * - Negative [deltaMs] (dragging right-to-left) expands the start toward 0ms up to available source audio.
 */
fun trimAudioTrackLeft(
    track: AudioTrackItem,
    deltaMs: Long,
    totalMs: Long,
    minDurationMs: Long = 350L
): AudioTrackItem {
    val safeTotal = totalMs.coerceAtLeast(minDurationMs)
    val safeSpeed = track.speed.takeIf { it.isFinite() && it >= 0.25f } ?: 1.0f
    val startOffset = track.offsetMs.coerceIn(0L, (safeTotal - minDurationMs).coerceAtLeast(0L))
    val currentDur = if (track.durationMs > 0L) {
        track.durationMs.coerceIn(minDurationMs, (safeTotal - startOffset).coerceAtLeast(minDurationMs))
    } else {
        (safeTotal - startOffset).coerceAtLeast(minDurationMs)
    }
    val endOffset = (startOffset + currentDur).coerceAtMost(safeTotal)
    val maxStart = (endOffset - minDurationMs).coerceAtLeast(0L)
    val safeTrimStart = track.trimStartMs.coerceAtLeast(0L)
    val maxExpandLeftBySource = (safeTrimStart / safeSpeed).toLong()
    val minAllowedStart = (startOffset - maxExpandLeftBySource).coerceAtLeast(0L)
    val nextStart = (startOffset + deltaMs).coerceIn(minAllowedStart, maxStart)
    val appliedDelta = nextStart - startOffset
    val nextTrimStart = (safeTrimStart + (appliedDelta * safeSpeed).toLong()).coerceAtLeast(0L)
    val nextDur = (endOffset - nextStart).coerceAtLeast(minDurationMs)
    return track.copy(
        offsetMs = nextStart,
        durationMs = nextDur,
        trimStartMs = nextTrimStart
    )
}

/**
 * Computes the updated [AudioTrackItem] when moving its end edge on an LTR timeline.
 * - Negative [deltaMs] (dragging right-to-left) trims the end and shrinks the bar.
 * - Positive [deltaMs] (dragging left-to-right) expands the end up to source duration and [totalMs].
 */
fun trimAudioTrackRight(
    track: AudioTrackItem,
    deltaMs: Long,
    totalMs: Long,
    minDurationMs: Long = 350L
): AudioTrackItem {
    val safeTotal = totalMs.coerceAtLeast(minDurationMs)
    val safeSpeed = track.speed.takeIf { it.isFinite() && it >= 0.25f } ?: 1.0f
    val startOffset = track.offsetMs.coerceIn(0L, (safeTotal - minDurationMs).coerceAtLeast(0L))
    val maxTimelineDur = (safeTotal - startOffset).coerceAtLeast(minDurationMs)
    val maxDurBySource = if (track.sourceDurationMs > 0L) {
        val availSrc = (track.sourceDurationMs - track.trimStartMs.coerceAtLeast(0L)).coerceAtLeast(minDurationMs)
        (availSrc / safeSpeed).toLong().coerceAtLeast(minDurationMs)
    } else {
        maxTimelineDur
    }
    val maxDur = minOf(maxTimelineDur, maxDurBySource).coerceAtLeast(minDurationMs)
    val currentDur = if (track.durationMs > 0L) track.durationMs.coerceIn(minDurationMs, maxDur) else maxDur
    val nextDur = (currentDur + deltaMs).coerceIn(minDurationMs, maxDur)
    return track.copy(
        offsetMs = startOffset,
        durationMs = nextDur
    )
}

