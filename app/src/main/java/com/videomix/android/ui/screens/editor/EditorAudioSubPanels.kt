package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EqPreset
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.ReverbPreset
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.VolumeEnvelopePoint
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Separated `المازج` (Audio Mixer) panel: Auto Volume, Mute, 0–200% Gain, Fade In/Out,
 * Extract Audio, Add Music, Record Voiceover.
 */
@Composable
fun AudioMixerPanelContent(
    clip: EditorClip?,
    isRecordingVoiceover: Boolean,
    voiceoverElapsedMs: Long,
    onUpdateAudio: (ClipAudioSettings) -> Unit,
    onPickMusic: () -> Unit,
    onExtractAudio: () -> Unit,
    onToggleVoiceoverRecording: () -> Unit
) {
    val accentCoral = VideoMixTheme.colors.accentRose
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_mixer_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        if (clip != null && !clip.isStillImage && clip.hasAudio) {
            val audio = clip.audioSettings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onUpdateAudio(audio.copy(autoVolume = !audio.autoVolume)) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("مستوى الصوت التلقائي", "Auto Volume"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = audio.autoVolume,
                    onCheckedChange = { onUpdateAudio(audio.copy(autoVolume = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = accentCoral, checkedThumbColor = Color.White)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                IconButton(
                    onClick = { onUpdateAudio(audio.copy(muted = !audio.muted)) },
                    modifier = Modifier.testTag("mixer_mute_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (audio.muted) accentCoral else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (audio.muted) VmIcons.VolumeOff else VmIcons.VolumeOn,
                                contentDescription = tr("كتم الصوت", "Mute"),
                                tint = if (audio.muted) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                VmValueSlider(
                    label = tr("مستوى الصوت", "Volume"),
                    value = if (audio.muted) 0f else audio.volume,
                    valueRange = 0f..2f,
                    valueText = if (audio.muted) "0%" else "${(audio.volume * 100).roundToInt()}%",
                    onValueChange = { onUpdateAudio(audio.copy(volume = it, muted = it <= 0.005f)) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Stereo L / R Balance sliders matching reference Mixer screenshot
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            VmValueSlider(
                label = tr("يسار", "Left"),
                value = audio.leftVolume.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                valueText = "+${(audio.leftVolume.coerceIn(0f, 1f) * 100).roundToInt()}",
                onValueChange = { onUpdateAudio(audio.copy(leftVolume = it)) },
                modifier = Modifier.testTag("mixer_left_slider")
            )
            VmValueSlider(
                label = tr("يمين", "Right"),
                value = audio.rightVolume.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                valueText = "+${(audio.rightVolume.coerceIn(0f, 1f) * 100).roundToInt()}",
                onValueChange = { onUpdateAudio(audio.copy(rightVolume = it)) },
                modifier = Modifier.testTag("mixer_right_slider")
            )
            VmValueSlider(
                label = tr("نغمة", "Pitch"),
                value = audio.pitchSemitones.coerceIn(-12f, 12f),
                valueRange = -12f..12f,
                valueText = String.format(Locale.US, "%+.0f", audio.pitchSemitones),
                onValueChange = { onUpdateAudio(audio.copy(pitchSemitones = it)) },
                modifier = Modifier.testTag("mixer_pitch_slider")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            VmValueSlider(
                label = tr("تلاشي الدخول", "Fade In"),
                value = audio.fadeInSec,
                valueRange = 0f..5f,
                valueText = String.format(Locale.US, "%.1fs", audio.fadeInSec),
                onValueChange = { onUpdateAudio(audio.copy(fadeInSec = it)) }
            )
            VmValueSlider(
                label = tr("تلاشي الخروج", "Fade Out"),
                value = audio.fadeOutSec,
                valueRange = 0f..5f,
                valueText = String.format(Locale.US, "%.1fs", audio.fadeOutSec),
                onValueChange = { onUpdateAudio(audio.copy(fadeOutSec = it)) }
            )

            VmButton(
                label = tr("استخراج الصوت كطبقة مستقلة", "Extract Audio as Layer"),
                icon = VmIcons.AudioWave,
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = onExtractAudio,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mixer_extract_audio")
            )
        } else {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr("هذا المقطع لا يحتوي على صوت أصلي. يمكنك إضافة موسيقى أو تعليق صوتي.", "This clip has no original audio. Add music or voiceover below.")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = tr("إضافة صوت", "Add Audio"),
                icon = VmIcons.MusicNote,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = onPickMusic,
                modifier = Modifier.weight(1f)
            )
            VmButton(
                label = if (isRecordingVoiceover) {
                    tr("إيقاف (${voiceoverElapsedMs / 1000}ث)", "Stop (${voiceoverElapsedMs / 1000}s)")
                } else {
                    tr("تسجيل صوت", "Record Voice")
                },
                icon = if (isRecordingVoiceover) VmIcons.Stop else VmIcons.Mic,
                variant = if (isRecordingVoiceover) VmButtonVariant.Destructive else VmButtonVariant.Secondary,
                compact = true,
                onClick = onToggleVoiceoverRecording,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Separated `مظروف الحجم` (Volume Envelope) interactive curve editor:
 * - Tap on graph to add a volume keyframe point
 * - Drag any point vertically/horizontally (0%..200%)
 * - Real-time playhead indicator synced to clip progress
 * - Exported seamlessly via VolumeEnvelopeAudioProcessor
 */
@Composable
fun VolumeEnvelopePanelContent(
    clip: EditorClip,
    playheadProgress: Float,
    onUpdateAudio: (ClipAudioSettings) -> Unit
) {
    val accentCoral = VideoMixTheme.colors.accentRose
    val audio = clip.audioSettings
    val points = audio.volumeEnvelope.ifEmpty {
        listOf(VolumeEnvelopePoint(0f, 1.0f), VolumeEnvelopePoint(1f, 1.0f))
    }.sortedBy { it.timeFraction }
    var selectedIdx by remember(points.size) { mutableIntStateOf(0) }
    val latestPoints by rememberUpdatedState(points)
    val latestAudio by rememberUpdatedState(audio)
    val latestOnUpdate by rememberUpdatedState(onUpdateAudio)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("volume_envelope_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Text(
            text = tr("مظروف الحجم", "Volume Envelope"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = tr("اضغط لإضافة نقطة أو اسحب النقاط لرفع/خفض الصوت عبر الزمن (0%–200%).", "Tap to add a point or drag nodes to shape volume over time (0%–200%)."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(Color(0xFF141620))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(VmRadius.md))
                .pointerInput(clip.id) {
                    detectTapGestures { pos ->
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val frac = (pos.x / w).coerceIn(0f, 1f)
                        val vol = ((1f - pos.y / h) * 2.0f).coerceIn(0f, 2f)
                        val list = latestPoints.toMutableList()
                        val nearIdx = list.indexOfFirst {
                            val px = it.timeFraction * w
                            val py = (1f - it.volume / 2f) * h
                            hypot((pos.x - px).toDouble(), (pos.y - py).toDouble()) < 40.0
                        }
                        if (nearIdx >= 0) {
                            selectedIdx = nearIdx
                        } else {
                            list.add(VolumeEnvelopePoint(frac, vol))
                            val sorted = list.sortedBy { it.timeFraction }
                            selectedIdx = sorted.indexOfFirst { kotlin.math.abs(it.timeFraction - frac) < 0.001f }.coerceAtLeast(0)
                            latestOnUpdate(latestAudio.copy(volumeEnvelope = sorted))
                        }
                    }
                }
                .pointerInput(clip.id) {
                    var activeNode = -1
                    detectDragGestures(
                        onDragStart = { start ->
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            activeNode = latestPoints.indexOfFirst {
                                val px = it.timeFraction * w
                                val py = (1f - it.volume / 2f) * h
                                hypot((start.x - px).toDouble(), (start.y - py).toDouble()) < 56.0
                            }
                            if (activeNode >= 0) selectedIdx = activeNode
                        },
                        onDragEnd = { activeNode = -1 },
                        onDragCancel = { activeNode = -1 }
                    ) { change, _ ->
                        if (activeNode < 0) return@detectDragGestures
                        change.consume()
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val list = latestPoints.toMutableList()
                        if (activeNode in list.indices) {
                            val old = list[activeNode]
                            val nextFrac = when (activeNode) {
                                0 -> 0f
                                list.lastIndex -> 1f
                                else -> (change.position.x / w).coerceIn(
                                    list[activeNode - 1].timeFraction + 0.02f,
                                    list[activeNode + 1].timeFraction - 0.02f
                                )
                            }
                            val nextVol = ((1f - change.position.y / h) * 2.0f).coerceIn(0f, 2f)
                            list[activeNode] = old.copy(timeFraction = nextFrac, volume = nextVol)
                            latestOnUpdate(latestAudio.copy(volumeEnvelope = list))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                val w = size.width
                val h = size.height
                // 100% reference line
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.5f),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
                // Playhead vertical line
                val playX = (playheadProgress.coerceIn(0f, 1f)) * w
                drawLine(
                    color = Color(0xFFFFD166).copy(alpha = 0.8f),
                    start = Offset(playX, 0f),
                    end = Offset(playX, h),
                    strokeWidth = 2f
                )
                // Envelope polyline
                if (points.size >= 2) {
                    val path = Path()
                    points.forEachIndexed { idx, pt ->
                        val px = pt.timeFraction * w
                        val py = (1f - pt.volume.coerceIn(0f, 2f) / 2f) * h
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = accentCoral,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }
                // Nodes
                points.forEachIndexed { idx, pt ->
                    val px = pt.timeFraction * w
                    val py = (1f - pt.volume.coerceIn(0f, 2f) / 2f) * h
                    val isSel = idx == selectedIdx
                    drawCircle(
                        color = if (isSel) Color.White else accentCoral,
                        radius = if (isSel) 10f else 7.5f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = accentCoral,
                        radius = if (isSel) 6f else 4f,
                        center = Offset(px, py)
                    )
                }
            }
            Text(
                text = "200%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            )
            Text(
                text = "0%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
            )
        }

        val currentSel = points.getOrNull(selectedIdx)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = tr("إضافة نقطة عند المؤشر", "Add at Playhead"),
                icon = VmIcons.Add,
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = {
                    val list = points.toMutableList()
                    val p = playheadProgress.coerceIn(0.02f, 0.98f)
                    if (list.none { kotlin.math.abs(it.timeFraction - p) < 0.03f }) {
                        list.add(VolumeEnvelopePoint(p, currentSel?.volume ?: 1.0f))
                        val sorted = list.sortedBy { it.timeFraction }
                        selectedIdx = sorted.indexOfFirst { kotlin.math.abs(it.timeFraction - p) < 0.001f }.coerceAtLeast(0)
                        onUpdateAudio(audio.copy(volumeEnvelope = sorted))
                    }
                },
                modifier = Modifier.weight(1f)
            )
            VmButton(
                label = tr("حذف النقطة", "Remove"),
                icon = VmIcons.Delete,
                variant = VmButtonVariant.Secondary,
                compact = true,
                enabled = points.size > 2 && selectedIdx in 1 until points.lastIndex,
                onClick = {
                    val list = points.toMutableList()
                    if (selectedIdx in 1 until list.lastIndex) {
                        list.removeAt(selectedIdx)
                        selectedIdx = (selectedIdx - 1).coerceAtLeast(0)
                        onUpdateAudio(audio.copy(volumeEnvelope = list))
                    }
                },
                modifier = Modifier.weight(0.6f)
            )
            VmButton(
                label = tr("تصفير", "Reset"),
                icon = VmIcons.Replay,
                variant = VmButtonVariant.Secondary,
                compact = true,
                enabled = audio.volumeEnvelope.isNotEmpty(),
                onClick = { onUpdateAudio(audio.copy(volumeEnvelope = emptyList())) },
                modifier = Modifier.weight(0.6f)
            )
        }
    }
}

/**
 * Separated `EQ` (5-Band Equalizer) panel.
 */
@Composable
fun EqSubPanelContent(
    audio: ClipAudioSettings,
    onUpdateAudio: (ClipAudioSettings) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eq_sub_panel"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = tr("معادل الصوت (EQ)", "Equalizer (EQ)"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        // Reference-matched vertical preset list with crisp play-triangle active indicators
        EqPreset.entries.forEach { preset ->
            val selected = audio.eqPreset == preset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(if (selected) accentCoral.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable {
                        onUpdateAudio(audio.copy(eqPreset = preset, eq = AudioEqSettings.fromPreset(preset)))
                    }
                    .padding(horizontal = VmSpacing.xs)
                    .testTag("eq_preset_${preset.name.lowercase(Locale.US)}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = VmIcons.Play,
                    contentDescription = null,
                    tint = if (selected) accentCoral else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(VmSpacing.sm))
                Text(
                    text = preset.localizedLabel(isArabic),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accentCoral else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = VmIcons.Check,
                        contentDescription = null,
                        tint = accentCoral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f))
        }
        Spacer(modifier = Modifier.height(VmSpacing.xs))
        Text(
            text = tr("ضبط يدوي (5 نطاقات)", "Manual 5-Band"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 2.dp)
        )
        VmValueSlider("60 Hz", audio.eq.band60Db, -12f..12f, { onUpdateAudio(audio.copy(eq = audio.eq.copy(band60Db = it))) }, valueText = String.format(Locale.US, "%+.1f dB", audio.eq.band60Db))
        VmValueSlider("230 Hz", audio.eq.lowGainDb, -12f..12f, { onUpdateAudio(audio.copy(eq = audio.eq.copy(lowGainDb = it))) }, valueText = String.format(Locale.US, "%+.1f dB", audio.eq.lowGainDb))
        VmValueSlider("910 Hz", audio.eq.midGainDb, -12f..12f, { onUpdateAudio(audio.copy(eq = audio.eq.copy(midGainDb = it))) }, valueText = String.format(Locale.US, "%+.1f dB", audio.eq.midGainDb))
        VmValueSlider("3.6 kHz", audio.eq.highGainDb, -12f..12f, { onUpdateAudio(audio.copy(eq = audio.eq.copy(highGainDb = it))) }, valueText = String.format(Locale.US, "%+.1f dB", audio.eq.highGainDb))
        VmValueSlider("14 kHz", audio.eq.band14kDb, -12f..12f, { onUpdateAudio(audio.copy(eq = audio.eq.copy(band14kDb = it))) }, valueText = String.format(Locale.US, "%+.1f dB", audio.eq.band14kDb))
    }
}

/**
 * Separated `تردد` (Reverb) panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReverbSubPanelContent(
    audio: ClipAudioSettings,
    onUpdateAudio: (ClipAudioSettings) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reverb_sub_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Text(tr("تردد / صدى الصوت", "Reverb"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            ReverbPreset.entries.forEach { preset ->
                VmChip(
                    label = preset.localizedLabel(isArabic),
                    selected = audio.reverbPreset == preset,
                    onClick = { onUpdateAudio(audio.copy(reverbPreset = preset)) }
                )
            }
        }
    }
}

/**
 * Separated `مزيل الضوضاء` (Noise Reducer) panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoiseReducerSubPanelContent(
    audio: ClipAudioSettings,
    onUpdateAudio: (ClipAudioSettings) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val enabled = audio.noiseReductionMode != NoiseReductionMode.OFF
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("noise_reducer_sub_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("تفعيل مزيل الضوضاء", "Enable Noise Reducer"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = enabled,
                onCheckedChange = {
                    onUpdateAudio(
                        audio.copy(
                            noiseReductionMode = if (it) NoiseReductionMode.SPECTRAL_DENOISE else NoiseReductionMode.OFF
                        )
                    )
                },
                modifier = Modifier.testTag("noise_reducer_switch")
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            NoiseReductionMode.entries.forEach { mode ->
                VmChip(
                    label = mode.localizedLabel(isArabic),
                    selected = audio.noiseReductionMode == mode,
                    onClick = { onUpdateAudio(audio.copy(noiseReductionMode = mode)) }
                )
            }
        }
    }
}

/**
 * Separated `مغير الصوت` (Voice Changer) panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceChangerSubPanelContent(
    audio: ClipAudioSettings,
    onUpdateAudio: (ClipAudioSettings) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_changer_sub_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Text(tr("مغير الصوت", "Voice Changer"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VoiceEffect.entries.forEach { fx ->
                VmChip(
                    label = fx.localizedLabel(isArabic),
                    selected = audio.voiceEffect == fx,
                    onClick = { onUpdateAudio(audio.copy(voiceEffect = fx)) }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        VmValueSlider(
            label = tr("طبقة الصوت (Pitch)", "Pitch Shift"),
            value = audio.pitchSemitones,
            valueRange = -12f..12f,
            valueText = String.format(Locale.US, "%+.0f st", audio.pitchSemitones),
            onValueChange = { onUpdateAudio(audio.copy(pitchSemitones = it)) }
        )
    }
}
