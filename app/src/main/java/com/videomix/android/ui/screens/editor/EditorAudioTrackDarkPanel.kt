package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.isExtractedAudioTrack
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.l10n.trSync
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale

private enum class AudioInspectorPage {
    ROOT,
    VOLUME,
    FADE,
    TIMING_SPEED,
    VOICE_FX,
    INFO
}

/**
 * KineMaster-faithful vertical right-side inspector for independent [AudioTrackItem] tracks
 * (extracted video audio, music, voiceover).
 *
 * Keeps extracted audio completely independent from original video mute state.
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
    val vmColors = VideoMixTheme.colors
    var page by remember(track.id) { mutableStateOf(AudioInspectorPage.ROOT) }

    val safeTotalMs = totalDurationMs.coerceAtLeast(1000L)
    val extracted = remember(track.uriString, track.name) { isExtractedAudioTrack(track) }
    val trackTitle = track.name.substringBeforeLast('.').take(24).ifBlank {
        when {
            extracted -> tr("صوت مستخرج", "Extracted Audio")
            track.isVoiceover -> tr("تعليق صوتي", "Voiceover")
            else -> tr("مسار صوتي", "Audio Track")
        }
    }

    val headerTitle = when (page) {
        AudioInspectorPage.ROOT -> null
        AudioInspectorPage.VOLUME -> tr("مستوى الصوت", "Volume")
        AudioInspectorPage.FADE -> tr("التلاشي (Fade)", "Fade")
        AudioInspectorPage.TIMING_SPEED -> tr("التوقيت والسرعة", "Timing & Speed")
        AudioInspectorPage.VOICE_FX -> tr("مغير الصوت", "Voice FX")
        AudioInspectorPage.INFO -> tr("معلومات", "Info")
    }

    val quickActions = remember(track.id, track.muted, isArabic) {
        val base = listOf(
            KmQuickActionSpec(
                id = "replace",
                label = trSync(isArabic, "استبدال", "Replace"),
                icon = VmIcons.Swap,
                tag = "audio_track_replace_button",
                onClick = { onReplaceTrack(track.id) }
            ),
            KmQuickActionSpec(
                id = "mute",
                label = if (track.muted) trSync(isArabic, "مكتوم", "Muted") else trSync(isArabic, "كتم", "Mute"),
                icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                active = track.muted,
                tag = "audio_track_mute_button",
                onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
            ),
            KmQuickActionSpec(
                id = "duplicate",
                label = trSync(isArabic, "تكرار", "Duplicate"),
                icon = VmIcons.Copy,
                tag = "audio_track_duplicate_button",
                onClick = { onDuplicateTrack(track.id) }
            )
        )
        if (isArabic) base.reversed() else base
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("audio_track_dark_panel"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            KmInspectorHeader(
                title = headerTitle,
                onBack = { if (page == AudioInspectorPage.ROOT) onDone() else page = AudioInspectorPage.ROOT },
                backTag = "audio_track_panel_back",
                onDelete = if (page == AudioInspectorPage.ROOT) ({ onDeleteTrack(track.id) }) else null,
                deleteTag = "audio_track_panel_delete"
            )

            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "audio_inspector_page"
            ) { currentPage ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (currentPage) {
                        AudioInspectorPage.ROOT -> {
                            KmQuickActionBar(actions = quickActions)

                            if (extracted) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(vmColors.accentTeal.copy(alpha = 0.10f))
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = VmIcons.AudioFile,
                                        contentDescription = null,
                                        tint = vmColors.accentTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr(
                                            "صوت مستخرج مستقل — لا يتأثر بكتم الفيديو",
                                            "Independent audio — unaffected by video mute"
                                        ),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = vmColors.accentTeal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = DarkInspectorPalette.DividerSubtle)
                            }

                            KmToolListRow(
                                label = tr("مستوى الصوت", "Volume"),
                                icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                active = track.muted || kotlin.math.abs(track.volume - 1f) > 0.02f,
                                valueText = if (track.muted) tr("مكتوم", "Muted") else "${(track.volume * 100).toInt()}%",
                                tag = "audio_row_volume",
                                onClick = { page = AudioInspectorPage.VOLUME }
                            )
                            KmToolListRow(
                                label = tr("كتم هذا المسار", "Mute Track"),
                                icon = VmIcons.VolumeOff,
                                active = track.muted,
                                showChevron = false,
                                checked = track.muted,
                                onCheckedChange = { muted -> onUpdateTrack(track.copy(muted = muted)) },
                                tag = "audio_track_mute_card",
                                onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
                            )
                            KmToolListRow(
                                label = tr("تلاشي الدخول والخروج", "Fade In / Out"),
                                icon = VmIcons.Curve,
                                active = track.fadeInSec > 0.05f || track.fadeOutSec > 0.05f,
                                valueText = if (track.fadeInSec > 0.05f || track.fadeOutSec > 0.05f) {
                                    String.format(Locale.US, "%.1fs/%.1fs", track.fadeInSec, track.fadeOutSec)
                                } else null,
                                tag = "audio_row_fade",
                                onClick = { page = AudioInspectorPage.FADE }
                            )
                            KmToolListRow(
                                label = tr("الموضع والسرعة", "Offset & Speed"),
                                icon = VmIcons.Speed,
                                active = kotlin.math.abs(track.speed - 1f) > 0.02f || track.offsetMs > 0L,
                                valueText = String.format(Locale.US, "%.2f×", track.speed),
                                tag = "audio_row_timing",
                                onClick = { page = AudioInspectorPage.TIMING_SPEED }
                            )
                            KmToolListRow(
                                label = tr("مغير الصوت", "Voice Changer"),
                                icon = VmIcons.VoiceFx,
                                active = track.voiceEffect != VoiceEffect.NONE,
                                valueText = if (track.voiceEffect != VoiceEffect.NONE) track.voiceEffect.localizedLabel(isArabic) else null,
                                tag = "audio_row_voice_fx",
                                onClick = { page = AudioInspectorPage.VOICE_FX }
                            )
                            KmToolListRow(
                                label = tr("استبدال الصوت", "Replace Audio"),
                                icon = VmIcons.Swap,
                                showChevron = false,
                                tag = "audio_row_replace",
                                onClick = { onReplaceTrack(track.id) }
                            )
                            KmToolListRow(
                                label = tr("تكرار المسار", "Duplicate Track"),
                                icon = VmIcons.Copy,
                                showChevron = false,
                                tag = "audio_row_duplicate",
                                onClick = { onDuplicateTrack(track.id) }
                            )
                            KmToolListRow(
                                label = tr("معلومات", "Info"),
                                icon = VmIcons.Info,
                                tag = "audio_row_info",
                                onClick = { page = AudioInspectorPage.INFO }
                            )
                        }

                        AudioInspectorPage.VOLUME -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = VmSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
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
                                KmToolListRow(
                                    label = tr("إعادة إلى 100%", "Reset to 100%"),
                                    icon = VmIcons.Replay,
                                    showChevron = false,
                                    tag = "audio_track_reset_vol",
                                    onClick = { onUpdateTrack(track.copy(volume = 1.0f, muted = false)) }
                                )
                                KmToolListRow(
                                    label = tr("كتم هذا المسار", "Mute Track"),
                                    icon = VmIcons.VolumeOff,
                                    active = track.muted,
                                    showChevron = false,
                                    checked = track.muted,
                                    onCheckedChange = { muted -> onUpdateTrack(track.copy(muted = muted)) },
                                    onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
                                )
                            }
                        }

                        AudioInspectorPage.FADE -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = VmSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                            ) {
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
                        }

                        AudioInspectorPage.TIMING_SPEED -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = VmSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                            ) {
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
                            }
                        }

                        AudioInspectorPage.VOICE_FX -> {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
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
                        }

                        AudioInspectorPage.INFO -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = trackTitle,
                                    color = DarkInspectorPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${tr("النوع", "Type")}: ${
                                        when {
                                            extracted -> tr("صوت مستخرج مستقل", "Extracted independent audio")
                                            track.isVoiceover -> tr("تعليق صوتي", "Voiceover")
                                            else -> tr("طبقة صوت مستقلة", "Audio Layer")
                                        }
                                    }",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${tr("المدة", "Duration")}: ${
                                        if (track.durationMs > 0L) formatDuration(track.durationMs)
                                        else tr("كامل المشروع", "Full timeline")
                                    }",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${tr("بداية التشغيل", "Start Offset")}: ${formatDuration(track.offsetMs.coerceAtLeast(0L))}",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${tr("الحالة", "State")}: ${if (track.muted) tr("مكتوم", "Muted") else tr("نشط (${(track.volume * 100).toInt()}%)", "Active (${(track.volume * 100).toInt()}%)")}",
                                    color = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider(thickness = 0.6.dp, color = DarkInspectorPalette.DividerSubtle)
                            KmToolListRow(
                                label = tr("حذف المسار الصوتي", "Delete Audio Track"),
                                icon = VmIcons.Delete,
                                danger = true,
                                showChevron = false,
                                tag = "audio_track_delete_row",
                                onClick = { onDeleteTrack(track.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}
