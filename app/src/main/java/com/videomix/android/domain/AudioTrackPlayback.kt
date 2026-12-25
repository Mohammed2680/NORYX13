package com.videomix.android.domain

import kotlin.math.min

/**
 * Computed live-playback state for an independent timeline [AudioTrackItem]
 * (extracted video audio, music, or voiceover).
 *
 * Strictly independent from any video clip's [ClipAudioSettings.muted] or
 * video layer's [EditorLayer.muteVideoAudio].
 */
data class AudioTrackPlaybackState(
    val shouldPlay: Boolean,
    val targetSourceMs: Long,
    val effectiveVolume: Float,
    val playbackSpeed: Float,
    val pitchFactor: Float = 1.0f
)

/**
 * Returns true when an [AudioTrackItem] was created by extracting audio from a video clip or layer.
 */
fun isExtractedAudioTrack(track: AudioTrackItem): Boolean {
    return track.uriString.contains("extracted_audio", ignoreCase = true) ||
        track.name.contains("صوت مستخرج") ||
        track.name.contains("Extracted", ignoreCase = true)
}

/**
 * Computes the live preview gain for the main video clip player.
 * Muting the clip silences ONLY the main video stream — never independent audio tracks.
 */
fun computeVideoClipPlayerVolume(
    clip: EditorClip?,
    enginePreviewActive: Boolean
): Float {
    if (enginePreviewActive) return 1f
    if (clip == null || clip.isStillImage) return 0f
    return if (clip.audioSettings.muted) 0f else 1f
}

/**
 * Pure, deterministic playback state resolver for an independent [AudioTrackItem] at [timelineMs].
 *
 * By design, this function accepts NO video clip or video layer mute flags, guaranteeing
 * that muting the original video can never silence an extracted or independent audio track.
 */
fun computeAudioTrackPlaybackState(
    track: AudioTrackItem,
    timelineMs: Long,
    hostIsPlaying: Boolean,
    enginePreviewActive: Boolean
): AudioTrackPlaybackState {
    val speed = (track.speed * track.voiceEffect.speedFactor).coerceIn(0.25f, 4.0f)
    val pitch = track.voiceEffect.pitchFactor.coerceIn(0.5f, 2.0f)

    // When a pre-rendered Transformer preview is playing, it already mixes all audio tracks.
    if (enginePreviewActive) {
        return AudioTrackPlaybackState(
            shouldPlay = false,
            targetSourceMs = track.trimStartMs.coerceAtLeast(0L),
            effectiveVolume = 0f,
            playbackSpeed = speed,
            pitchFactor = pitch
        )
    }

    val safeTimelineMs = timelineMs.coerceAtLeast(0L)
    val startMs = track.offsetMs.coerceAtLeast(0L)
    val localMs = safeTimelineMs - startMs
    val effectiveDurationMs = if (track.durationMs > 0L) track.durationMs else Long.MAX_VALUE / 4
    val inWindow = localMs >= 0L && localMs < effectiveDurationMs

    val rawSourceMs = if (localMs <= 0L) {
        track.trimStartMs.coerceAtLeast(0L)
    } else {
        track.trimStartMs.coerceAtLeast(0L) + (localMs * speed).toLong()
    }
    val targetSourceMs = if (track.sourceDurationMs > 0L) {
        rawSourceMs.coerceIn(0L, track.sourceDurationMs)
    } else {
        rawSourceMs.coerceAtLeast(0L)
    }

    if (track.muted || track.volume <= 0.005f || !inWindow) {
        return AudioTrackPlaybackState(
            shouldPlay = false,
            targetSourceMs = targetSourceMs,
            effectiveVolume = 0f,
            playbackSpeed = speed,
            pitchFactor = pitch
        )
    }

    // Smooth fade-in and fade-out gain envelopes
    var fadeGain = 1.0f
    val fadeInMs = (track.fadeInSec.coerceAtLeast(0f) * 1000f).toLong()
    if (fadeInMs > 0L && localMs < fadeInMs) {
        fadeGain = min(fadeGain, (localMs.toFloat() / fadeInMs.toFloat()).coerceIn(0f, 1f))
    }
    if (track.durationMs > 0L) {
        val fadeOutMs = (track.fadeOutSec.coerceAtLeast(0f) * 1000f).toLong()
        val remainingMs = (track.durationMs - localMs).coerceAtLeast(0L)
        if (fadeOutMs > 0L && remainingMs < fadeOutMs) {
            fadeGain = min(fadeGain, (remainingMs.toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f))
        }
    }

    val effectiveVolume = (track.volume * fadeGain).coerceIn(0f, 1f)
    return AudioTrackPlaybackState(
        shouldPlay = hostIsPlaying && effectiveVolume > 0.001f,
        targetSourceMs = targetSourceMs,
        effectiveVolume = effectiveVolume,
        playbackSpeed = speed,
        pitchFactor = pitch
    )
}
