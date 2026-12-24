package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

/**
 * Unified dark obsidian inspector panel displayed when an independent timeline [AudioTrackItem]
 * (music, voiceover, or extracted video audio) is selected on the timeline.
 * Features a prominent red Delete button in the header and bottom row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorAudioTrackDarkPanel(
    track: AudioTrackItem,
    totalDurationMs: Long,
    onDone: () -> Unit,
    onUpdateTrack: (AudioTrackItem) -> Unit,
    onReplaceTrack: (String) -> Unit,
    onDuplicateTrack: (String) -> Unit,
    onDeleteTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val safeTotalMs = totalDurationMs.coerceAtLeast(1000L)
    val trackTitle = track.name.substringBeforeLast('.').take(26).ifBlank {
        if (track.isVoiceover) tr("تعليق صوتي", "Voiceover") else tr("مسار صوتي", "Audio Track")
    }

    DarkInspectorShell(
        title = trackTitle,
        onBack = onDone,
        onDelete = { onDeleteTrack(track.id) },
        backTag = "audio_track_panel_back",
        deleteTag = "audio_track_panel_delete",
        modifier = modifier.testTag("audio_track_dark_panel")
    ) {
        DarkQuickTopBar(
            actions = listOf(
                DarkQuickActionSpec(
                    id = "replace",
                    label = tr("استبدال", "Replace"),
                    icon = VmIcons.Swap,
                    onClick = { onReplaceTrack(track.id) }
                ),
                DarkQuickActionSpec(
                    id = "mute",
                    label = if (track.muted) tr("تشغيل", "Unmute") else tr("كتم", "Mute"),
                    icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                    active = track.muted,
                    onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
                ),
                DarkQuickActionSpec(
                    id = "duplicate",
                    label = tr("تكرار", "Duplicate"),
                    icon = VmIcons.Copy,
                    onClick = { onDuplicateTrack(track.id) }
                )
            )
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            DarkSectionHeader(tr("مستوى الصوت والتوقيت", "Volume & Timing"))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DarkSliderRow(
                    label = tr("مستوى الصوت", "Volume"),
                    value = if (track.muted) 0f else track.volume.coerceIn(0f, 2f),
                    valueRange = 0f..2f,
                    valueText = if (track.muted) tr("مكتوم", "Muted") else "${(track.volume * 100).toInt()}%",
                    onValueChange = { next ->
                        onUpdateTrack(track.copy(volume = next, muted = next <= 0.005f))
                    }
                )

                DarkSliderRow(
                    label = tr("موضع البداية", "Start Offset"),
                    value = track.offsetMs.coerceIn(0L, safeTotalMs).toFloat(),
                    valueRange = 0f..safeTotalMs.toFloat(),
                    valueText = formatDuration(track.offsetMs.coerceAtLeast(0L)),
                    onValueChange = { next ->
                        onUpdateTrack(track.copy(offsetMs = next.toLong().coerceIn(0L, safeTotalMs)))
                    }
                )

                DarkSliderRow(
                    label = tr("السرعة", "Speed"),
                    value = track.speed.coerceIn(0.5f, 2f),
                    valueRange = 0.5f..2f,
                    valueText = String.format(Locale.US, "%.2f×", track.speed),
                    onValueChange = { next ->
                        onUpdateTrack(track.copy(speed = next.coerceIn(0.5f, 2f)))
                    }
                )

                DarkSliderRow(
                    label = tr("تلاشي الدخول", "Fade In"),
                    value = track.fadeInSec.coerceIn(0f, 4f),
                    valueRange = 0f..4f,
                    valueText = String.format(Locale.US, "%.1fs", track.fadeInSec),
                    onValueChange = { next ->
                        onUpdateTrack(track.copy(fadeInSec = next.coerceIn(0f, 4f)))
                    }
                )

                DarkSliderRow(
                    label = tr("تلاشي الخروج", "Fade Out"),
                    value = track.fadeOutSec.coerceIn(0f, 4f),
                    valueRange = 0f..4f,
                    valueText = String.format(Locale.US, "%.1fs", track.fadeOutSec),
                    onValueChange = { next ->
                        onUpdateTrack(track.copy(fadeOutSec = next.coerceIn(0f, 4f)))
                    }
                )
            }

            DarkSectionHeader(tr("تأثيرات الصوت", "Voice Effects"))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceEffect.entries.forEach { effect ->
                    DarkPillChip(
                        label = effect.localizedLabel(isArabic),
                        selected = track.voiceEffect == effect,
                        onClick = { onUpdateTrack(track.copy(voiceEffect = effect)) }
                    )
                }
            }

            DarkSectionHeader(tr("معلومات المسار", "Track Info"))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${tr("النوع", "Type")}: ${if (track.isVoiceover) tr("تعليق صوتي", "Voiceover") else tr("طبقة صوت مستقلة", "Audio Layer")}",
                    color = DarkInspectorPalette.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${tr("المدة", "Duration")}: ${if (track.durationMs > 0L) formatDuration(track.durationMs) else tr("كامل المشروع", "Full timeline")}",
                    color = DarkInspectorPalette.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${tr("البداية", "Offset")}: ${formatDuration(track.offsetMs.coerceAtLeast(0L))}",
                    color = DarkInspectorPalette.TextSecondary,
                    fontSize = 12.sp
                )
            }

            DarkSectionHeader(tr("إدارة المسار", "Manage"))
            DarkInspectorRow(
                label = tr("حذف المسار الصوتي", "Delete Audio Track"),
                icon = VmIcons.Delete,
                danger = true,
                tag = "audio_track_delete_row",
                onClick = { onDeleteTrack(track.id) }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
