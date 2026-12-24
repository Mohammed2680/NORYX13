package com.videomix.android.domain

import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale

@Serializable
enum class ToolKind(val routeKey: String) {
    TRIM("trim"),
    SPLIT("split"),
    MERGE("merge"),
    SPEED("speed"),
    CROP_ROTATE("crop-rotate"),
    COMPRESS("compress"),
    MP3("mp3"),
    MUTE("mute"),
    REPLACE_AUDIO("replace-audio"),
    VOICE_CHANGER("voice-changer");

    val isMultiSelect: Boolean get() = this == MERGE

    companion object {
        fun fromRouteKey(key: String?): ToolKind =
            entries.firstOrNull { it.routeKey == key } ?: TRIM
    }
}

@Serializable
enum class CompressionLevel(val targetBitrateFactor: Double, val qualityScale: Float) {
    HIGH_QUALITY(0.84, 0.85f),
    BALANCED(0.62, 0.68f),
    SMALLER_FILE(0.42, 0.48f)
}

@Serializable
enum class VoiceEffect(
    val speedFactor: Float,
    val pitchFactor: Float,
    val ringModHz: Float = 0f,
    val ringModMix: Float = 0f,
    val tremoloHz: Float = 0f,
    val tremoloDepth: Float = 0f,
    val echoDelayMs: Float = 0f,
    val echoFeedback: Float = 0f,
    val echoMix: Float = 0f,
    val lowCutHz: Float = 0f,
    val highCutHz: Float = 0f,
    val dualVoiceSemitones: Float = 0f,
    val dualVoiceMix: Float = 0f,
    val wobbleHz: Float = 0f,
    val wobbleDepth: Float = 0f,
    val drive: Float = 1.0f
) {
    NONE(1.0f, 1.0f),
    TWO_FACES(1.0f, 1.0f, dualVoiceSemitones = 5f, dualVoiceMix = 0.42f, wobbleHz = 1.6f, wobbleDepth = 0.55f),
    ALIEN(0.98f, 1.24f, ringModHz = 140f, ringModMix = 0.58f, wobbleHz = 6.0f, wobbleDepth = 0.35f),
    CHIPMUNK(1.12f, 1.56f, lowCutHz = 180f),
    MICROPHONE(1.0f, 1.0f, lowCutHz = 160f, highCutHz = 6800f, echoDelayMs = 45f, echoFeedback = 0.22f, echoMix = 0.16f, drive = 1.25f),
    CONFUSING(0.96f, 1.02f, wobbleHz = 3.2f, wobbleDepth = 0.72f, echoDelayMs = 110f, echoFeedback = 0.42f, echoMix = 0.34f),
    GRUMBLING(0.92f, 0.76f, lowCutHz = 60f, highCutHz = 2800f, tremoloHz = 18f, tremoloDepth = 0.28f, drive = 1.35f),
    MONSTER(0.86f, 0.62f, ringModHz = 42f, ringModMix = 0.24f, echoDelayMs = 145f, echoFeedback = 0.35f, echoMix = 0.28f, drive = 1.45f),
    BAD_BOY(0.94f, 0.80f, lowCutHz = 140f, highCutHz = 3400f, drive = 1.55f),
    HEAVY_ECHO(1.0f, 0.96f, echoDelayMs = 260f, echoFeedback = 0.62f, echoMix = 0.55f),
    CUTTING_MACHINE(1.0f, 1.0f, tremoloHz = 14f, tremoloDepth = 0.92f, highCutHz = 5200f),
    FUNNY(1.08f, 1.34f, wobbleHz = 5.4f, wobbleDepth = 0.40f),
    CHILD(1.02f, 1.36f, lowCutHz = 140f),
    MAN(0.97f, 0.80f, highCutHz = 7200f),
    CHEERFUL(1.06f, 1.18f, lowCutHz = 110f, echoDelayMs = 55f, echoFeedback = 0.18f, echoMix = 0.14f),
    RADIO(1.0f, 1.0f, lowCutHz = 380f, highCutHz = 3100f, drive = 1.65f),
    ROBOT(1.0f, 0.88f, ringModHz = 95f, ringModMix = 0.68f, highCutHz = 4800f),
    COMPUTER(1.0f, 1.05f, ringModHz = 185f, ringModMix = 0.52f, echoDelayMs = 32f, echoFeedback = 0.38f, echoMix = 0.26f),
    BLACK_HOLE(0.84f, 0.68f, wobbleHz = 0.8f, wobbleDepth = 0.48f, echoDelayMs = 310f, echoFeedback = 0.66f, echoMix = 0.58f, highCutHz = 2600f),
    HIGH_AND_LOW(1.0f, 1.0f, dualVoiceSemitones = -7f, dualVoiceMix = 0.48f, wobbleHz = 2.4f, wobbleDepth = 0.52f),
    WOMAN(1.0f, 1.24f, lowCutHz = 150f),
    TWO_VOICES(1.0f, 1.0f, dualVoiceSemitones = -4f, dualVoiceMix = 0.55f, echoDelayMs = 24f, echoFeedback = 0.14f, echoMix = 0.18f),
    ROBOTIC_VOICE(1.0f, 0.94f, ringModHz = 62f, ringModMix = 0.72f, echoDelayMs = 18f, echoFeedback = 0.45f, echoMix = 0.30f),
    MECHANICAL_VOICE(0.95f, 0.78f, ringModHz = 118f, ringModMix = 0.60f, tremoloHz = 9f, tremoloDepth = 0.42f, lowCutHz = 220f, highCutHz = 4200f, drive = 1.38f),
    CRIMINAL(0.96f, 0.72f, lowCutHz = 260f, highCutHz = 2600f, ringModHz = 36f, ringModMix = 0.18f, drive = 1.50f)
}

@Serializable
enum class ReverbPreset(
    val wetMix: Float,
    val roomSize: Float,
    val damping: Float,
    val preDelayMs: Float,
    val feedback: Float,
    val delaySpreadMs: Float
) {
    NORMAL(0f, 0f, 0f, 0f, 0f, 0f),
    BATHROOM(0.32f, 0.30f, 0.18f, 8f, 0.58f, 22f),
    CATHEDRAL(0.56f, 0.94f, 0.36f, 45f, 0.86f, 82f),
    CAVE(0.54f, 0.88f, 0.52f, 55f, 0.84f, 96f),
    ARENA(0.46f, 0.82f, 0.32f, 40f, 0.78f, 74f),
    CHURCH(0.48f, 0.86f, 0.40f, 34f, 0.81f, 68f),
    CONCERT_HALL(0.40f, 0.76f, 0.34f, 28f, 0.75f, 60f),
    ECHO_ROOM(0.44f, 0.66f, 0.28f, 65f, 0.70f, 128f),
    DELAY_HALL(0.46f, 0.74f, 0.30f, 95f, 0.74f, 165f),
    SPRING_REVERB(0.38f, 0.54f, 0.22f, 12f, 0.72f, 42f),
    STUDIO(0.20f, 0.24f, 0.42f, 10f, 0.44f, 18f)
}

@Serializable
enum class AppThemePreference {
    SYSTEM, LIGHT, DARK
}

@Serializable
data class AppSettings(
    val language: String = "ar",
    val themePreference: AppThemePreference = AppThemePreference.DARK,
    val defaultBitrate: Int = 192
)

@Serializable
enum class EditorOrientationMode {
    AUTO, PORTRAIT, LANDSCAPE
}

@Serializable
data class EditorSettings(
    val snapToScreen: Boolean = true,
    val snapToTimeline: Boolean = true,
    val autoPinNewLayers: Boolean = false,
    val orientationMode: EditorOrientationMode = EditorOrientationMode.AUTO,
    val defaultPhotoDurationSec: Float = 4.5f,
    val defaultTransitionDurationSec: Float = 1.5f,
    val autoDuckAudio: Boolean = false,
    val defaultAudioFade: Boolean = false,
    val autoMuteAfterAudioExtract: Boolean = true
)

@Serializable
enum class AudioPickMode {
    ADD, REPLACE, CHANGE
}

@Serializable
data class SavedAudioEntry(
    val uriString: String,
    val name: String,
    val durationMs: Long = 0L,
    val isVoiceover: Boolean = false,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class MediaProject(
    val path: String,
    val contentUri: String? = null,
    val name: String,
    val createdAtEpochMs: Long,
    val isAudio: Boolean,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
) {
    val isAvailable: Boolean
        get() = contentUri != null || File(path).exists()
}

fun formatDuration(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val centiseconds = (safeMs % 1000L) / 10L
    return String.format(Locale.US, "%d:%02d.%02d", minutes, seconds, centiseconds)
}

fun formatDurationCompact(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun readableSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
    }
}
