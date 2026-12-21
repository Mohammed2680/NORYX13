package com.videomix.android.ui.screens.tools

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.CompressionLevel
import com.videomix.android.domain.readableSize
import com.videomix.android.ui.designsystem.VmAudioWaveform
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmCard
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSectionHeader
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmSwitchRow
import com.videomix.android.ui.designsystem.VmTextField
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitSettingsCard(
    splitSecText: String,
    durationMs: Long,
    onSplitSecChange: (String) -> Unit
) {
    val step = splitSecText.toIntOrNull()?.coerceIn(1, 3600) ?: 30
    val parts = if (durationMs <= 0L) 0 else ceil(durationMs / (step * 1000.0)).toInt()

    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(
                title = tr("إعدادات التقسيم", "Split settings"),
                countBadge = if (parts > 0) "$parts" else null
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                listOf(15, 30, 60, 120).forEach { preset ->
                    VmChip(
                        label = "${preset}s",
                        selected = splitSecText == preset.toString(),
                        onClick = { onSplitSecChange(preset.toString()) }
                    )
                }
            }
            VmTextField(
                value = splitSecText,
                onValueChange = { onSplitSecChange(it.filter(Char::isDigit).take(4)) },
                label = tr("مدة كل مقطع بالثواني", "Duration per clip (seconds)"),
                helperText = "${tr("عدد الملفات المتوقع", "Estimated output files")}: $parts",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioExtractSettingsCard(
    bitrate: Int,
    outputName: String,
    onBitrateChange: (Int) -> Unit,
    onOutputNameChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(title = tr("جودة الصوت", "Audio quality"))
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                VmTextField(
                    value = "$bitrate kbps",
                    onValueChange = {},
                    readOnly = true,
                    label = tr("معدل البت المستهدف", "Target bitrate"),
                    helperText = tr(
                        "يُحفظ بصيغة AAC (.m4a) المتوافقة مع جميع الأجهزة.",
                        "Saved as AAC (.m4a) for universal compatibility."
                    ),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    listOf(128, 192, 256, 320).forEach { opt ->
                        DropdownMenuItem(
                            text = { Text("$opt kbps") },
                            onClick = {
                                onBitrateChange(opt)
                                expanded = false
                            }
                        )
                    }
                }
            }
            VmTextField(
                value = outputName,
                onValueChange = onOutputNameChange,
                label = tr("اسم ملف الصوت (اختياري)", "Audio file name (optional)"),
                leadingIcon = VmIcons.AudioFile
            )
            VmAudioWaveform(height = 38.dp, color = VideoMixTheme.colors.accentTeal)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompressSettingsCard(
    sourceSizeBytes: Long,
    compressionLevel: CompressionLevel,
    outputName: String,
    onLevelChange: (CompressionLevel) -> Unit,
    onOutputNameChange: (String) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val estSize = (sourceSizeBytes * compressionLevel.targetBitrateFactor).toLong()
    val savingsPct = ((1.0 - compressionLevel.targetBitrateFactor) * 100).toInt()

    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(
                title = tr("ضغط الفيديو", "Video compression"),
                countBadge = "-$savingsPct%"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                CompressionLevel.entries.forEach { level ->
                    VmChip(
                        label = level.localizedLabel(isArabic),
                        selected = compressionLevel == level,
                        onClick = { onLevelChange(level) }
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(VmSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        tr("الحجم الأصلي", "Original size"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        readableSize(sourceSizeBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        tr("الحجم المتوقع تقريبًا", "Approx. output size"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "~ ${readableSize(estSize)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            VmTextField(
                value = outputName,
                onValueChange = onOutputNameChange,
                label = tr("اسم الملف الناتج (اختياري)", "Output file name (optional)"),
                leadingIcon = VmIcons.Movie
            )
        }
    }
}

@Composable
fun MuteSettingsCard(
    muteEnabled: Boolean,
    onMuteChange: (Boolean) -> Unit
) {
    val vmColors = VideoMixTheme.colors
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSwitchRow(
                title = tr("كتم صوت النسخة الناتجة", "Mute the exported copy"),
                subtitle = tr("يُحذف المسار الصوتي من النسخة فقط ويبقى الأصل سليمًا.", "Only the copy loses its audio track; original stays intact."),
                icon = if (muteEnabled) VmIcons.VolumeOff else VmIcons.VolumeOn,
                iconTint = if (muteEnabled) vmColors.accentRose else vmColors.accentTeal,
                checked = muteEnabled,
                onCheckedChange = onMuteChange
            )
            VmAudioWaveform(
                height = 34.dp,
                color = if (muteEnabled) vmColors.accentRose else vmColors.accentTeal
            )
        }
    }
}

@Composable
fun ReplaceAudioSettingsCard(
    audioName: String?,
    audioGain: Float,
    onPickAudio: () -> Unit,
    onGainChange: (Float) -> Unit,
    showEmptyActionButton: Boolean = true
) {
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(
                title = tr("المسار الصوتي البديل", "Replacement audio track"),
                actionLabel = if (!audioName.isNullOrBlank() || !showEmptyActionButton) {
                    tr("عرض الكل", "Full list")
                } else null,
                onAction = onPickAudio
            )
            if (audioName.isNullOrBlank()) {
                if (showEmptyActionButton) {
                    VmButton(
                        label = tr("إضافة صوت", "Add sound"),
                        icon = VmIcons.MusicNote,
                        variant = VmButtonVariant.Secondary,
                        onClick = onPickAudio,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = tr(
                            "اختر صوتًا مباشرة من القائمة بالأسفل لاستبدال صوت الفيديو.",
                            "Tap any track below to replace the video's audio."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClick = onPickAudio)
                        .padding(VmSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = VmIcons.AudioWave,
                        contentDescription = null,
                        tint = VideoMixTheme.colors.accentTeal,
                        modifier = Modifier.size(VmSizes.iconMd)
                    )
                    Spacer(modifier = Modifier.width(VmSpacing.xs))
                    Text(
                        text = audioName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = VmIcons.ChevronEnd,
                        contentDescription = tr("عرض كل الأصوات", "View all sounds"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            VmValueSlider(
                label = tr("مستوى الصوت البديل", "Replacement track level"),
                value = audioGain,
                valueRange = 0f..2f,
                valueText = "${(audioGain * 100).toInt()}%",
                onValueChange = onGainChange
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedSettingsCard(
    speedFactor: Float,
    fadeInSec: Float,
    fadeOutSec: Float,
    onSpeedChange: (Float) -> Unit,
    onFadeInChange: (Float) -> Unit,
    onFadeOutChange: (Float) -> Unit
) {
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(
                title = tr("التحكم في السرعة", "Speed control"),
                countBadge = String.format(java.util.Locale.US, "%.2f×", speedFactor)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f).forEach { sp ->
                    VmChip(
                        label = "${sp}×",
                        selected = kotlin.math.abs(speedFactor - sp) < 0.03f,
                        onClick = { onSpeedChange(sp) }
                    )
                }
            }
            VmValueSlider(
                label = tr("سرعة مخصصة", "Custom speed"),
                value = speedFactor,
                valueRange = 0.25f..4.0f,
                valueText = String.format(java.util.Locale.US, "%.2f×", speedFactor),
                onValueChange = onSpeedChange
            )
            VmValueSlider(
                label = tr("تلاشي الدخول (ث)", "Fade-in (s)"),
                value = fadeInSec,
                valueRange = 0f..5f,
                valueText = String.format(java.util.Locale.US, "%.1fs", fadeInSec),
                onValueChange = onFadeInChange
            )
            VmValueSlider(
                label = tr("تلاشي الخروج (ث)", "Fade-out (s)"),
                value = fadeOutSec,
                valueRange = 0f..5f,
                valueText = String.format(java.util.Locale.US, "%.1fs", fadeOutSec),
                onValueChange = onFadeOutChange
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropRotateSettingsCard(
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
    cropRatio: com.videomix.android.domain.CanvasRatio,
    onRotate90: () -> Unit,
    onToggleFlipH: () -> Unit,
    onToggleFlipV: () -> Unit,
    onRatioChange: (com.videomix.android.domain.CanvasRatio) -> Unit
) {
    val isArabic = LocalIsArabic.current
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(
                title = tr("القص والتدوير والقلب", "Crop, rotate & flip"),
                countBadge = "${rotationDegrees}°"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                VmButton(
                    label = tr("تدوير 90°", "Rotate 90°"),
                    icon = VmIcons.Rotate,
                    variant = VmButtonVariant.Secondary,
                    compact = true,
                    onClick = onRotate90
                )
                VmButton(
                    label = tr("قلب أفقي", "Flip H"),
                    icon = VmIcons.Flip,
                    variant = if (flipHorizontal) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                    compact = true,
                    onClick = onToggleFlipH
                )
                VmButton(
                    label = tr("قلب رأسي", "Flip V"),
                    icon = VmIcons.Flip,
                    variant = if (flipVertical) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                    compact = true,
                    onClick = onToggleFlipV
                )
            }
            Text(tr("نسبة الأبعاد", "Aspect ratio"), style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                com.videomix.android.domain.CanvasRatio.entries.forEach { ratio ->
                    VmChip(
                        label = ratio.localizedLabel(isArabic),
                        selected = cropRatio == ratio,
                        onClick = { onRatioChange(ratio) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceChangerSettingsCard(
    voiceEffect: com.videomix.android.domain.VoiceEffect,
    audioGain: Float,
    fadeInSec: Float,
    fadeOutSec: Float,
    onVoiceEffectChange: (com.videomix.android.domain.VoiceEffect) -> Unit,
    onGainChange: (Float) -> Unit,
    onFadeInChange: (Float) -> Unit,
    onFadeOutChange: (Float) -> Unit
) {
    val isArabic = LocalIsArabic.current
    VmCard {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
            VmSectionHeader(title = tr("تأثير الصوت", "Voice effect"))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                com.videomix.android.domain.VoiceEffect.entries.forEach { fx ->
                    VmChip(
                        label = fx.localizedLabel(isArabic),
                        selected = voiceEffect == fx,
                        onClick = { onVoiceEffectChange(fx) }
                    )
                }
            }
            VmValueSlider(
                label = tr("مستوى الصوت", "Volume"),
                value = audioGain,
                valueRange = 0f..2f,
                valueText = "${(audioGain * 100).toInt()}%",
                onValueChange = onGainChange
            )
            VmValueSlider(
                label = tr("تلاشي الدخول (ث)", "Fade-in (s)"),
                value = fadeInSec,
                valueRange = 0f..5f,
                valueText = String.format(java.util.Locale.US, "%.1fs", fadeInSec),
                onValueChange = onFadeInChange
            )
            VmValueSlider(
                label = tr("تلاشي الخروج (ث)", "Fade-out (s)"),
                value = fadeOutSec,
                valueRange = 0f..5f,
                valueText = String.format(java.util.Locale.US, "%.1fs", fadeOutSec),
                onValueChange = onFadeOutChange
            )
            VmAudioWaveform(height = 34.dp, color = VideoMixTheme.colors.accentPrimary)
        }
    }
}

