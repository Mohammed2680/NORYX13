package com.example.videomix.domain

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Serializable
enum class EditorPanel {
    CLIPS, COLOR, BLUR, EFFECTS, TRANSITIONS, AUDIO, OVERLAYS, EXPORT
}

@Serializable
enum class BlurMode {
    NONE, FULL_FRAME, BLURRED_CANVAS, SELECTED_REGION
}

@Serializable
enum class EditorEffect {
    GLITCH, VHS, FILM_GRAIN, VIGNETTE, GLOW, SHAKE, ZOOM, RGB_SPLIT, PIXELATE, MIRROR, FADE
}

@Serializable
enum class EditorTransition {
    FADE, DISSOLVE, SLIDE, PUSH, WIPE, ZOOM, BLUR, FLASH, SPIN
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
    ORIGINAL, LANDSCAPE, PORTRAIT, SQUARE, PORTRAIT_FOUR_FIVE
}

@Serializable
enum class OverlayFont(val familyName: String) {
    TAJAWAL("Tajawal"),
    CAIRO("Cairo"),
    AMIRI("Amiri")
}

@Serializable
enum class ExportQuality(val bitsPerPixel: Double) {
    HIGH(0.12),
    BALANCED(0.075),
    COMPACT(0.045)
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
    val hasAudio: Boolean = true
) {
    val safeDurationMs: Long get() = durationMs.coerceAtLeast(1L)
    val safeTrimStartMs: Long get() = trimStartMs.coerceIn(0L, safeDurationMs - 1L)
    val safeTrimEndMs: Long get() = trimEndMs.coerceIn(safeTrimStartMs + 1L, safeDurationMs)
    val selectedDurationMs: Long get() = (safeTrimEndMs - safeTrimStartMs).coerceAtLeast(1L)
    val safeSpeed: Double get() = speed.coerceIn(0.5, 2.0)
    val outputDurationMs: Long get() = (selectedDurationMs / safeSpeed).roundToLong().coerceAtLeast(1L)
}

@Serializable
data class ColorAdjustments(
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val temperature: Double = 0.0,
    val tint: Double = 0.0,
    val highlights: Double = 0.0,
    val shadows: Double = 0.0
)

@Serializable
data class EditorDraft(
    val name: String = "مشروع جديد",
    val clips: List<EditorClip> = emptyList(),
    val selectedClipIndex: Int = 0,
    val panel: EditorPanel = EditorPanel.CLIPS,
    val color: ColorAdjustments = ColorAdjustments(),
    val effects: Set<EditorEffect> = emptySet(),
    val effectIntensity: Double = 0.55,
    val blurMode: BlurMode = BlurMode.NONE,
    val blurStrength: Double = 12.0,
    val regionLeft: Double = 0.25,
    val regionTop: Double = 0.25,
    val regionWidth: Double = 0.5,
    val regionHeight: Double = 0.5,
    val transition: EditorTransition = EditorTransition.FADE,
    val transitionSeconds: Double = 0.6,
    val transitionOverrides: List<EditorTransitionOverride> = emptyList(),
    val canvasRatio: CanvasRatio = CanvasRatio.ORIGINAL,
    val outputHeight: Int = 1080,
    val fps: Int = 30,
    val quality: ExportQuality = ExportQuality.HIGH,
    val muteOriginal: Boolean = false,
    val originalVolume: Double = 1.0,
    val musicVolume: Double = 0.7,
    val musicSpeed: Double = 1.0,
    val musicUri: String? = null,
    val musicName: String? = null,
    val overlayText: String = "",
    val overlayFont: OverlayFont = OverlayFont.TAJAWAL,
    val stickerKey: String = "",
    val overlayX: Double = 0.5,
    val overlayY: Double = 0.78,
    val overlayScale: Double = 1.0
) {
    val selectedClip: EditorClip?
        get() = if (clips.isEmpty()) null else clips[selectedClipIndex.coerceIn(0, clips.lastIndex)]

    val defaultTransition: EditorTransitionSettings
        get() = EditorTransitionSettings(
            transition = transition,
            durationSeconds = transitionSeconds.coerceIn(0.0, 2.0)
        )

    /**
     * Computes total output duration safely clamped so overlapping transitions
     * can never produce a negative or zero duration (fixes bug in original Dart model).
     */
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

    fun targetCanvasSize(sourceWidth: Int, sourceHeight: Int): Pair<Int, Int> {
        val safeH = evenDimension(outputHeight.coerceIn(540, 1080))
        val safeSrcW = if (sourceWidth > 0) sourceWidth else 16
        val safeSrcH = if (sourceHeight > 0) sourceHeight else 9
        val rawW = when (canvasRatio) {
            CanvasRatio.ORIGINAL -> safeH.toDouble() * safeSrcW / safeSrcH
            CanvasRatio.LANDSCAPE -> safeH.toDouble() * 16.0 / 9.0
            CanvasRatio.PORTRAIT -> safeH.toDouble() * 9.0 / 16.0
            CanvasRatio.SQUARE -> safeH.toDouble()
            CanvasRatio.PORTRAIT_FOUR_FIVE -> safeH.toDouble() * 4.0 / 5.0
        }
        return evenDimension(rawW.roundToInt().coerceAtLeast(2)) to safeH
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
