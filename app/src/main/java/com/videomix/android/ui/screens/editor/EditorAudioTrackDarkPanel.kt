package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private enum class AudioPanelTab {
    VOLUME_FADE,
    TIMING_SPEED,
    FX_INFO
}

/**
 * Redesigned unified inspector for independent timeline [AudioTrackItem] tracks
 * (extracted video audio, music, voiceover).
 *
 * Uses a single compact [VmUnifiedPanelHeader] + [VmCategoryPillStrip] + [VmSectionCard] layout
 * so volume, mute, fade, timing, and FX sliders are directly accessible with zero nested clutter.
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
    var activeTab by remember(track.id) { mutableStateOf(AudioPanelTab.VOLUME_FADE) }

    val safeTotalMs = totalDurationMs.coerceAtLeast(1000L)
    val extracted = remember(track.uriString, track.name) { isExtractedAudioTrack(track) }
    val trackTitle = track.name.substringBeforeLast('.').take(24).ifBlank {
        when {
            extracted -> tr("صوت مستخرج", "Extracted Audio")
            track.isVoiceover -> tr("تعليق صوتي", "Voiceover")
            else -> tr("مسار صوتي", "Audio Track")
        }
    }

    val headerActions = remember(track.id, track.muted, isArabic, vmColors) {
        listOf(
            VmHeaderAction(
                id = "mute",
                icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                label = if (track.muted) trSync(isArabic, "إلغاء الكتم", "Unmute") else trSync(isArabic, "كتم", "Mute"),
                active = track.muted,
                accent = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal,
                tag = "audio_track_mute_button",
                onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
            ),
            VmHeaderAction(
                id = "replace",
                icon = VmIcons.Swap,
                label = trSync(isArabic, "استبدال", "Replace"),
                tag = "audio_track_replace_button",
                onClick = { onReplaceTrack(track.id) }
            ),
            VmHeaderAction(
                id = "duplicate",
                icon = VmIcons.Copy,
                label = trSync(isArabic, "تكرار", "Duplicate"),
                tag = "audio_track_duplicate_button",
                onClick = { onDuplicateTrack(track.id) }
            )
        )
    }

    val tabs = remember(isArabic, vmColors) {
        listOf(
            VmCategoryPillItem(
                key = AudioPanelTab.VOLUME_FADE,
                label = trSync(isArabic, "الصوت والتلاشي", "Volume & Fade"),
                icon = VmIcons.VolumeOn,
                accent = vmColors.accentTeal,
                tag = "audio_tab_volume"
            ),
            VmCategoryPillItem(
                key = AudioPanelTab.TIMING_SPEED,
                label = trSync(isArabic, "التوقيت والسرعة", "Timing"),
                icon = VmIcons.Speed,
                accent = vmColors.accentPrimary,
                tag = "audio_tab_timing"
            ),
            VmCategoryPillItem(
                key = AudioPanelTab.FX_INFO,
                label = trSync(isArabic, "مؤثرات ومعلومات", "FX & Info"),
                icon = VmIcons.AudioWave,
                accent = vmColors.accentAmber,
                tag = "audio_tab_fx"
            )
        )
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
            VmUnifiedPanelHeader(
                title = trackTitle,
                subtitle = when {
                    track.muted -> tr("هذا المسار مكتوم", "This track is muted")
                    extracted -> tr("مسار مستقل • ${(track.volume * 100).toInt()}%", "Independent • ${(track.volume * 100).toInt()}%")
                    else -> "${(track.volume * 100).toInt()}% • ${String.format(Locale.US, "%.2f×", track.speed)}"
                },
                accentDot = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal,
                onBack = onDone,
                backTag = "audio_track_panel_back",
                actions = headerActions,
                onDelete = { onDeleteTrack(track.id) },
                deleteTag = "audio_track_panel_delete"
            )

            VmCategoryPillStrip(
                items = tabs,
                selectedKey = activeTab,
                onSelect = { activeTab = it }
            )

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "audio_panel_tab_content"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    if (extracted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = VmSpacing.xs)
                                .clip(RoundedCornerShape(VmRadius.sm))
                                .background(vmColors.accentTeal.copy(alpha = 0.12f))
                                .border(1.dp, vmColors.accentTeal.copy(alpha = 0.45f), RoundedCornerShape(VmRadius.sm))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                    "صوت مستخرج مستقل — لا يتأثر بكتم الفيديو الأصلي",
                                    "Independent extracted audio — unaffected by video mute"
                                ),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = vmColors.accentTeal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    when (tab) {
                        AudioPanelTab.VOLUME_FADE -> {
                            VmSectionCard(
                                title = tr("التحكم في مستوى الصوت", "Volume Control"),
                                icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                accent = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmInspectorToolCard(
                                        label = if (track.muted) tr("تشغيل هذا المسار", "Unmute Track") else tr("كتم هذا المسار", "Mute Track"),
                                        icon = if (track.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                        active = track.muted,
                                        accent = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal,
                                        tag = "audio_track_mute_card",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateTrack(track.copy(muted = !track.muted)) }
                                    )
                                    VmInspectorToolCard(
                                        label = "100%",
                                        subtitle = tr("إعادة الصوت", "Reset level"),
                                        icon = VmIcons.Replay,
                                        tag = "audio_track_reset_vol",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateTrack(track.copy(volume = 1.0f, muted = false)) }
                                    )
                                }
                            }

                            VmSectionCard(
                                title = tr("التلاشي الناعم (Fade)", "Smooth Fade"),
                                icon = VmIcons.Curve,
                                accent = vmColors.accentPrimary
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

                        AudioPanelTab.TIMING_SPEED -> {
                            VmSectionCard(
                                title = tr("الموضع والسرعة", "Offset & Speed"),
                                icon = VmIcons.Speed,
                                accent = vmColors.accentPrimary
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

                        AudioPanelTab.FX_INFO -> {
                            VmSectionCard(
                                title = tr("تأثيرات الصوت", "Voice Effects"),
                                icon = VmIcons.VoiceFx,
                                accent = vmColors.accentAmber
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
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

                            VmSectionCard(
                                title = tr("معلومات المسار", "Track Info"),
                                icon = VmIcons.Info,
                                accent = vmColors.accentTeal
                            ) {
                                Text(
                                    text = "${tr("النوع", "Type")}: ${
                                        when {
                                            extracted -> tr("صوت مستخرج مستقل", "Extracted independent audio")
                                            track.isVoiceover -> tr("تعليق صوتي", "Voiceover")
                                            else -> tr("طبقة صوت مستقلة", "Audio Layer")
                                        }
                                    }",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "${tr("المدة", "Duration")}: ${
                                        if (track.durationMs > 0L) formatDuration(track.durationMs)
                                        else tr("كامل المشروع", "Full timeline")
                                    }",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "${tr("بداية التشغيل", "Start Offset")}: ${formatDuration(track.offsetMs.coerceAtLeast(0L))}",
                                    color = DarkInspectorPalette.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "${tr("الحالة", "State")}: ${if (track.muted) tr("مكتوم", "Muted") else tr("نشط (${(track.volume * 100).toInt()}%)", "Active (${(track.volume * 100).toInt()}%)")}",
                                    color = if (track.muted) DarkInspectorPalette.Danger else vmColors.accentTeal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            DarkInspectorRow(
                                label = tr("حذف المسار الصوتي", "Delete Audio Track"),
                                icon = VmIcons.Delete,
                                danger = true,
                                tag = "audio_track_delete_row",
                                onClick = { onDeleteTrack(track.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}
