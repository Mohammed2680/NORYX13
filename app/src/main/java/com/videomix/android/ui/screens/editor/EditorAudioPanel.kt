package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EqPreset
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmAudioWaveform
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmSwitchRow
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioPanelContent(
    draft: EditorDraft,
    isRecordingVoiceover: Boolean,
    voiceoverElapsedMs: Long,
    onDraftChange: (EditorDraft) -> Unit,
    onPickMusic: () -> Unit,
    onReplaceTrack: (String) -> Unit = {},
    onExtractAudio: () -> Unit,
    onToggleVoiceoverRecording: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val tracks = draft.effectiveAudioTracks

    val updateTracks: (List<AudioTrackItem>) -> Unit = { updated ->
        onDraftChange(
            draft.copy(
                audioTracks = updated,
                musicUri = null,
                musicName = null,
                voiceoverUri = null,
                voiceoverName = null
            )
        )
    }

    val selectedClip = draft.selectedClip
    if (selectedClip != null) {
        SelectedClipAudioPanelContent(
            clip = selectedClip,
            onUpdateAudioSettings = { updatedAudio ->
                val idx = draft.selectedClipIndex.coerceIn(0, draft.clips.lastIndex)
                val nextClips = draft.clips.toMutableList()
                nextClips[idx] = selectedClip.copy(audioSettings = updatedAudio)
                onDraftChange(draft.copy(clips = nextClips))
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Clearly separated section: Additional Audio Tracks & Global Mix
    Text(
        text = tr("المسارات الصوتية الإضافية والمزج العام", "Additional Audio Tracks & Global Mix"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmButton(
            label = tr("إضافة مسار صوتي", "Add audio track"),
            icon = VmIcons.MusicNote,
            variant = VmButtonVariant.Secondary,
            compact = true,
            onClick = onPickMusic
        )
        VmButton(
            label = if (isRecordingVoiceover) {
                tr("إيقاف (${formatDuration(voiceoverElapsedMs)})", "Stop (${formatDuration(voiceoverElapsedMs)})")
            } else {
                tr("تسجيل تعليق صوتي", "Record voiceover")
            },
            icon = if (isRecordingVoiceover) VmIcons.Stop else VmIcons.Mic,
            variant = if (isRecordingVoiceover) VmButtonVariant.Destructive else VmButtonVariant.Tonal,
            compact = true,
            onClick = onToggleVoiceoverRecording
        )
        VmButton(
            label = tr("استخراج الصوت", "Extract audio"),
            icon = VmIcons.AudioWave,
            variant = VmButtonVariant.Secondary,
            enabled = draft.selectedClip != null && !draft.selectedClip!!.isStillImage,
            compact = true,
            onClick = onExtractAudio
        )
    }

    if (isRecordingVoiceover) {
        VmStatusBanner(
            tone = VmStatusTone.Error,
            icon = VmIcons.Mic,
            text = tr(
                "جارٍ التسجيل من الميكروفون… ${formatDuration(voiceoverElapsedMs)}",
                "Recording from microphone… ${formatDuration(voiceoverElapsedMs)}"
            )
        )
    }

    // Independent Multi-Track Audio Mixer
    if (tracks.isNotEmpty()) {
        Text(
            text = tr("مسارات الصوت المستقلة (${tracks.size})", "Independent audio tracks (${tracks.size})"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            tracks.forEach { track ->
                val accentColor = if (track.isVoiceover) MaterialTheme.colorScheme.secondary else vmColors.accentTeal
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(
                            if (track.isVoiceover) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .padding(VmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (track.isVoiceover) VmIcons.Mic else VmIcons.MusicNote,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(VmSpacing.xs))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(if (track.isVoiceover) tr("تعليق صوتي", "Voiceover") else tr("موسيقى", "Music"))
                                    append(" · ")
                                    append(tr("إزاحة ", "Offset "))
                                    append(formatDuration(track.offsetMs))
                                    if (track.durationMs > 0L) {
                                        append(" · ")
                                        append(formatDuration(track.durationMs))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onReplaceTrack(track.id) }) {
                            Icon(
                                imageVector = VmIcons.Swap,
                                contentDescription = tr("استبدال الصوت", "Replace audio"),
                                tint = accentColor
                            )
                        }
                        IconButton(onClick = {
                            updateTracks(tracks.map { if (it.id == track.id) it.copy(muted = !it.muted) else it })
                        }) {
                            Icon(
                                imageVector = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                contentDescription = if (track.muted) tr("إلغاء الكتم", "Unmute") else tr("كتم المسار", "Mute track"),
                                tint = if (track.muted) MaterialTheme.colorScheme.error else accentColor
                            )
                        }
                        IconButton(onClick = {
                            updateTracks(tracks.filterNot { it.id == track.id })
                        }) {
                            Icon(VmIcons.Delete, contentDescription = tr("حذف المسار", "Remove track"))
                        }
                    }

                    if (!track.muted) {
                        VmValueSlider(
                            label = tr("مستوى الصوت", "Volume"),
                            value = track.volume,
                            valueRange = 0f..2.0f,
                            valueText = "${(track.volume * 100).toInt()}%",
                            onValueChange = { v ->
                                updateTracks(tracks.map { if (it.id == track.id) it.copy(volume = v) else it })
                            }
                        )
                        VmValueSlider(
                            label = tr("السرعة", "Speed"),
                            value = track.speed,
                            valueRange = 0.5f..2.0f,
                            valueText = String.format(Locale.US, "%.2f×", track.speed),
                            onValueChange = { sp ->
                                updateTracks(tracks.map { if (it.id == track.id) it.copy(speed = sp) else it })
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
                            Column(modifier = Modifier.weight(1f)) {
                                VmValueSlider(
                                    label = tr("دخول", "Fade-in"),
                                    value = track.fadeInSec,
                                    valueRange = 0f..4f,
                                    valueText = String.format(Locale.US, "%.1fs", track.fadeInSec),
                                    onValueChange = { f ->
                                        updateTracks(tracks.map { if (it.id == track.id) it.copy(fadeInSec = f) else it })
                                    }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                VmValueSlider(
                                    label = tr("خروج", "Fade-out"),
                                    value = track.fadeOutSec,
                                    valueRange = 0f..4f,
                                    valueText = String.format(Locale.US, "%.1fs", track.fadeOutSec),
                                    onValueChange = { f ->
                                        updateTracks(tracks.map { if (it.id == track.id) it.copy(fadeOutSec = f) else it })
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Global Mix setting (applies between added music and voiceover tracks only)
    VmSwitchRow(
        title = tr("خفض الموسيقى التلقائي (Audio Ducking)", "Auto audio ducking"),
        subtitle = tr(
            "يخفض صوت الموسيقى الإضافية تلقائيًا أثناء وجود تعليق صوتي.",
            "Automatically dips added background music during voiceover windows."
        ),
        checked = draft.audioDucking,
        onCheckedChange = { onDraftChange(draft.copy(audioDucking = it)) }
    )

    if (isRecordingVoiceover) {
        VmAudioWaveform(height = 28.dp, color = MaterialTheme.colorScheme.error)
    }
}
