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
enum class VoiceEffect(val speedFactor: Float, val pitchFactor: Float) {
    NONE(1.0f, 1.0f),
    CHIPMUNK(1.12f, 1.55f),
    HELIUM(1.02f, 1.38f),
    DEEP(0.95f, 0.72f),
    SLOW_DEEP(0.80f, 0.68f),
    ROBOT(1.0f, 0.82f),
    BRIGHT(1.0f, 1.18f)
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
    val defaultAudioFade: Boolean = false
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
