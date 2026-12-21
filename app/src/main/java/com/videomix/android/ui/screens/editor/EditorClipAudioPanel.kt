package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EqPreset
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.ReverbPreset
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.ui.designsystem.VmAudioWaveform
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
import kotlin.math.abs

/**
 * Contextual Original Audio Controls, DSP, 5-Band EQ, Reverb, and Voice Changer
 * scoped exclusively to the currently selected video clip on the timeline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectedClipAudioPanelContent(
    clip: EditorClip,
    onUpdateAudioSettings: (ClipAudioSettings) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors
    val audio = clip.audioSettings

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_clip_audio_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Clear scope header separating Selected Clip Original Audio from Global / Added Tracks
        Surface(
            shape = RoundedCornerShape(VmRadius.md),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = VmIcons.VolumeOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(VmSpacing.xs))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("الصوت الأصلي للمقطع المحدد", "Selected Clip Original Audio"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = clip.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!audio.isDefault) {
                    TextButton(
                        onClick = { onUpdateAudioSettings(ClipAudioSettings()) },
                        modifier = Modifier.testTag("clip_audio_reset_all_button")
                    ) {
                        Text(tr("إعادة ضبط", "Reset"))
                    }
                }
            }
        }

        if (clip.isStillImage || !clip.hasAudio) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                icon = VmIcons.VolumeOff,
                text = if (clip.isStillImage) {
                    tr(
                        "الصور الثابتة لا تحتوي على مسار صوتي أصلي.",
                        "Still images do not contain an original audio stream."
                    )
                } else {
                    tr(
                        "هذا المقطع لا يحتوي على مسار صوتي أصلي.",
                        "This video clip does not contain an original audio stream."
                    )
                }
            )
            return@Column
        }

        // 1. Original Clip Audio Controls (matching screenshot 225254: Auto Volume switch + mute circle + 0-200% slider)
        val accentCoral = vmColors.accentRose
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onUpdateAudioSettings(audio.copy(autoVolume = !audio.autoVolume)) }
                .padding(horizontal = VmSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("مستوى الصوت التلقائي", "Auto Volume"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.Switch(
                checked = audio.autoVolume,
                onCheckedChange = { onUpdateAudioSettings(audio.copy(autoVolume = it)) },
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedTrackColor = accentCoral,
                    checkedThumbColor = androidx.compose.ui.graphics.Color.White
                ),
                modifier = Modifier.testTag("clip_audio_auto_volume_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            androidx.compose.material3.IconButton(
                onClick = { onUpdateAudioSettings(audio.copy(muted = !audio.muted)) },
                modifier = Modifier.testTag("clip_audio_mute_switch")
            ) {
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = if (audio.muted) accentCoral.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(36.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (audio.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                            contentDescription = tr("كتم صوت هذا المقطع", "Mute this clip"),
                            tint = if (audio.muted) accentCoral else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            androidx.compose.material3.Slider(
                value = if (audio.muted) 0f else audio.volume,
                onValueChange = { next ->
                    onUpdateAudioSettings(audio.copy(volume = next, muted = next <= 0.005f))
                },
                valueRange = 0f..2.0f,
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = androidx.compose.ui.graphics.Color.White,
                    activeTrackColor = androidx.compose.ui.graphics.Color.White,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("clip_audio_volume_slider")
            )
            Text(
                text = if (audio.muted) "0%" else "${(audio.volume * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (audio.muted) accentCoral else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(46.dp)
            )
        }

        if (!audio.muted) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("تلاشي الدخول", "Fade In"),
                        value = audio.fadeInSec,
                        valueRange = 0f..5.0f,
                        valueText = String.format(Locale.US, "%.1fs", audio.fadeInSec),
                        onValueChange = { onUpdateAudioSettings(audio.copy(fadeInSec = it)) },
                        modifier = Modifier.testTag("clip_audio_fade_in_slider")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    VmValueSlider(
                        label = tr("تلاشي الخروج", "Fade Out"),
                        value = audio.fadeOutSec,
                        valueRange = 0f..5.0f,
                        valueText = String.format(Locale.US, "%.1fs", audio.fadeOutSec),
                        onValueChange = { onUpdateAudioSettings(audio.copy(fadeOutSec = it)) },
                        modifier = Modifier.testTag("clip_audio_fade_out_slider")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Audio Processing & Effects (DSP)
            Text(
                text = tr("تقليل الضوضاء الصوتية (DSP)", "Noise Reduction (DSP)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                NoiseReductionMode.entries.forEach { mode ->
                    VmChip(
                        label = mode.localizedLabel(isArabic),
                        selected = audio.noiseReductionMode == mode,
                        onClick = { onUpdateAudioSettings(audio.copy(noiseReductionMode = mode)) },
                        modifier = Modifier.testTag("clip_nr_${mode.name.lowercase(Locale.US)}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("درجة الصوت / النغمة (Pitch)", "Pitch Control"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (abs(audio.pitchSemitones) >= 0.1f) {
                    TextButton(onClick = { onUpdateAudioSettings(audio.copy(pitchSemitones = 0f)) }) {
                        Text("0 st")
                    }
                }
            }
            VmValueSlider(
                label = tr("تغيير النغمة", "Semitones"),
                value = audio.pitchSemitones,
                valueRange = -12f..12f,
                valueText = String.format(Locale.US, "%+.0f st", audio.pitchSemitones),
                onValueChange = { onUpdateAudioSettings(audio.copy(pitchSemitones = it)) },
                modifier = Modifier.testTag("clip_audio_pitch_slider")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Five-Band Equalizer (EQ-5) with 15 reference presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("المعادل الصوتي خماسي النطاق (EQ-5)", "Five-Band Equalizer (EQ-5)"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!audio.eq.isNeutral || audio.eqPreset != EqPreset.NORMAL) {
                    TextButton(
                        onClick = {
                            onUpdateAudioSettings(
                                audio.copy(
                                    eqPreset = EqPreset.NORMAL,
                                    eq = AudioEqSettings()
                                )
                            )
                        },
                        modifier = Modifier.testTag("clip_eq_reset_button")
                    ) {
                        Text(tr("إعادة ضبط", "Reset"))
                    }
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(EqPreset.entries, key = { it.name }) { preset ->
                    VmChip(
                        label = preset.localizedLabel(isArabic),
                        selected = audio.eqPreset == preset,
                        onClick = {
                            onUpdateAudioSettings(
                                audio.copy(
                                    eqPreset = preset,
                                    eq = AudioEqSettings.fromPreset(preset)
                                )
                            )
                        },
                        modifier = Modifier.testTag("clip_eq_${preset.name.lowercase(Locale.US)}")
                    )
                }
            }
            val eq = audio.eq
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                VmValueSlider(
                    label = "60 Hz",
                    value = eq.band60Db,
                    valueRange = -12f..12f,
                    valueText = String.format(Locale.US, "%+.1f dB", eq.band60Db),
                    onValueChange = {
                        onUpdateAudioSettings(audio.copy(eqPreset = EqPreset.NORMAL, eq = eq.copy(band60Db = it)))
                    }
                )
                VmValueSlider(
                    label = "230 Hz",
                    value = eq.lowGainDb,
                    valueRange = -12f..12f,
                    valueText = String.format(Locale.US, "%+.1f dB", eq.lowGainDb),
                    onValueChange = {
                        onUpdateAudioSettings(audio.copy(eqPreset = EqPreset.NORMAL, eq = eq.copy(lowGainDb = it)))
                    }
                )
                VmValueSlider(
                    label = "910 Hz",
                    value = eq.midGainDb,
                    valueRange = -12f..12f,
                    valueText = String.format(Locale.US, "%+.1f dB", eq.midGainDb),
                    onValueChange = {
                        onUpdateAudioSettings(audio.copy(eqPreset = EqPreset.NORMAL, eq = eq.copy(midGainDb = it)))
                    }
                )
                VmValueSlider(
                    label = "3.6 kHz",
                    value = eq.highGainDb,
                    valueRange = -12f..12f,
                    valueText = String.format(Locale.US, "%+.1f dB", eq.highGainDb),
                    onValueChange = {
                        onUpdateAudioSettings(audio.copy(eqPreset = EqPreset.NORMAL, eq = eq.copy(highGainDb = it)))
                    }
                )
                VmValueSlider(
                    label = "14 kHz",
                    value = eq.band14kDb,
                    valueRange = -12f..12f,
                    valueText = String.format(Locale.US, "%+.1f dB", eq.band14kDb),
                    onValueChange = {
                        onUpdateAudioSettings(audio.copy(eqPreset = EqPreset.NORMAL, eq = eq.copy(band14kDb = it)))
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 4. Reverb Effects (11 reference presets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("تأثيرات الصدى والمساحة (Reverb)", "Reverb Effects"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (audio.reverbPreset != ReverbPreset.NORMAL) {
                    TextButton(onClick = { onUpdateAudioSettings(audio.copy(reverbPreset = ReverbPreset.NORMAL)) }) {
                        Text(tr("إعادة ضبط", "Reset"))
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                ReverbPreset.entries.forEach { preset ->
                    VmChip(
                        label = preset.localizedLabel(isArabic),
                        selected = audio.reverbPreset == preset,
                        onClick = { onUpdateAudioSettings(audio.copy(reverbPreset = preset)) },
                        modifier = Modifier.testTag("clip_reverb_${preset.name.lowercase(Locale.US)}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 5. Voice Changer (25 reference presets with real-time preview)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("مغيّر الصوت (معاينة فورية)", "Voice Changer (Live Preview)"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (audio.voiceEffect != VoiceEffect.NONE) {
                    TextButton(onClick = { onUpdateAudioSettings(audio.copy(voiceEffect = VoiceEffect.NONE)) }) {
                        Text(tr("طبيعي", "Normal"))
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                VoiceEffect.entries.forEach { fx ->
                    VmChip(
                        label = fx.localizedLabel(isArabic),
                        selected = audio.voiceEffect == fx,
                        onClick = { onUpdateAudioSettings(audio.copy(voiceEffect = fx)) },
                        modifier = Modifier.testTag("clip_voice_${fx.name.lowercase(Locale.US)}")
                    )
                }
            }
        }

        VmAudioWaveform(
            height = 24.dp,
            color = if (audio.muted) MaterialTheme.colorScheme.outline else vmColors.accentTeal
        )
    }
}
