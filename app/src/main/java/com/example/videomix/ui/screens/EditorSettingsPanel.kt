package com.example.videomix.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.ColorAdjustments
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransition
import com.example.videomix.domain.ExportQuality
import com.example.videomix.domain.OverlayFont
import com.example.videomix.ui.designsystem.VmAudioWaveform
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmCard
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmSwitchRow
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.AmiriFontFamily
import com.example.videomix.ui.theme.CairoFontFamily
import com.example.videomix.ui.theme.TajawalFontFamily
import com.example.videomix.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorSettingsPanel(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit,
    onPickVideo: () -> Unit,
    onMoveClip: (delta: Int) -> Unit,
    onSplitClip: () -> Unit,
    onRemoveClip: () -> Unit,
    onPickMusic: () -> Unit,
    onExtractAudio: () -> Unit,
    onRefreshPreview: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val vmColors = VideoMixTheme.colors

    VmCard {
        AnimatedContent(targetState = draft.panel, label = "editor_panel") { panel ->
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
                PanelHeading(panel = panel, title = when (panel) {
                    EditorPanel.CLIPS -> tr("المقاطع", "Clips")
                    EditorPanel.COLOR -> tr("الفلاتر والألوان", "Filters & color")
                    EditorPanel.BLUR -> tr("التمويه", "Blur")
                    EditorPanel.EFFECTS -> tr("التأثيرات", "Effects")
                    EditorPanel.TRANSITIONS -> tr("الانتقالات", "Transitions")
                    EditorPanel.AUDIO -> tr("الصوت", "Audio")
                    EditorPanel.OVERLAYS -> tr("النص والملصقات", "Text & stickers")
                    EditorPanel.EXPORT -> tr("إعدادات التصدير", "Export settings")
                })

                when (panel) {
                    EditorPanel.CLIPS -> {
                        Text(
                            text = tr(
                                "أضف المقاطع، رتّبها، ثم حدّد السرعة ونسبة الإطار.",
                                "Add clips, reorder them, then set speed and canvas ratio."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            VmButton(tr("إضافة مقطع", "Add clip"), onPickVideo, variant = VmButtonVariant.Secondary, icon = VmIcons.Add, compact = true)
                            VmButton(tr("استخراج الصوت", "Extract audio"), onExtractAudio, variant = VmButtonVariant.Secondary, icon = VmIcons.AudioWave, enabled = draft.selectedClip != null, compact = true)
                            VmButton(tr("تقسيم", "Split"), onSplitClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Split, enabled = draft.selectedClip != null, compact = true)
                            VmButton(tr("حذف المقطع", "Remove clip"), onRemoveClip, variant = VmButtonVariant.Secondary, icon = VmIcons.Delete, enabled = draft.selectedClip != null, compact = true)
                        }
                        if (draft.clips.size > 1) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                VmButton(
                                    label = tr("تحريك للسابق", "Move earlier"),
                                    icon = VmIcons.Back,
                                    variant = VmButtonVariant.Tonal,
                                    enabled = draft.selectedClipIndex > 0,
                                    compact = true,
                                    onClick = { onMoveClip(-1) }
                                )
                                VmButton(
                                    label = tr("تحريك للتالي", "Move later"),
                                    icon = VmIcons.Forward,
                                    variant = VmButtonVariant.Tonal,
                                    enabled = draft.selectedClipIndex < draft.clips.lastIndex,
                                    compact = true,
                                    onClick = { onMoveClip(1) }
                                )
                            }
                        }
                        val clip = draft.selectedClip
                        if (clip != null) {
                            VmValueSlider(
                                label = tr("السرعة", "Speed"),
                                value = clip.safeSpeed.toFloat(),
                                valueRange = 0.5f..2.0f,
                                valueText = String.format(Locale.US, "%.1f×", clip.safeSpeed),
                                onValueChange = { v ->
                                    val updated = draft.clips.toMutableList()
                                    val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                    updated[idx] = clip.copy(speed = v.toDouble())
                                    onDraftChange(draft.copy(clips = updated))
                                }
                            )
                            Text(tr("نسبة الإطار", "Canvas ratio"), style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                CanvasRatio.entries.forEach { ratio ->
                                    VmChip(
                                        label = ratio.localizedLabel(isArabic),
                                        selected = draft.canvasRatio == ratio,
                                        onClick = { onDraftChange(draft.copy(canvasRatio = ratio)) }
                                    )
                                }
                            }
                        }
                    }

                    EditorPanel.COLOR -> {
                        val color = draft.color
                        val presets = listOf(
                            Triple(tr("أصلي", "Original"), ColorAdjustments(), color == ColorAdjustments()),
                            Triple(tr("سينمائي", "Cinematic"), ColorAdjustments(contrast = 1.12, saturation = 0.88, temperature = -0.08, highlights = -0.08, shadows = 0.12), false),
                            Triple(tr("دافئ", "Warm"), ColorAdjustments(contrast = 1.04, saturation = 1.08, temperature = 0.42, tint = 0.08), false),
                            Triple(tr("بارد", "Cool"), ColorAdjustments(contrast = 1.04, saturation = 0.92, temperature = -0.38, tint = -0.05), false),
                            Triple(tr("أبيض وأسود", "B&W"), ColorAdjustments(contrast = 1.15, saturation = 0.0), false),
                            Triple(tr("حيوي", "Vivid"), ColorAdjustments(contrast = 1.08, saturation = 1.35, highlights = 0.05), false)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            presets.forEach { (label, preset, isDefault) ->
                                VmChip(
                                    label = label,
                                    selected = isDefault || color == preset,
                                    onClick = { onDraftChange(draft.copy(color = preset)) }
                                )
                            }
                        }
                        VmValueSlider(tr("السطوع", "Brightness"), color.brightness.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(brightness = it.toDouble()))) })
                        VmValueSlider(tr("التباين", "Contrast"), color.contrast.toFloat(), 0f..2f, { onDraftChange(draft.copy(color = color.copy(contrast = it.toDouble()))) })
                        VmValueSlider(tr("التشبع", "Saturation"), color.saturation.toFloat(), 0f..3f, { onDraftChange(draft.copy(color = color.copy(saturation = it.toDouble()))) })
                        VmValueSlider(tr("درجة الحرارة", "Temperature"), color.temperature.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(temperature = it.toDouble()))) })
                        VmValueSlider(tr("الصبغة", "Tint"), color.tint.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(tint = it.toDouble()))) })
                        VmValueSlider(tr("الإضاءة", "Highlights"), color.highlights.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(highlights = it.toDouble()))) })
                        VmValueSlider(tr("الظلال", "Shadows"), color.shadows.toFloat(), -1f..1f, { onDraftChange(draft.copy(color = color.copy(shadows = it.toDouble()))) })
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.BLUR -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            BlurMode.entries.forEach { mode ->
                                VmChip(
                                    label = mode.localizedLabel(isArabic),
                                    selected = draft.blurMode == mode,
                                    onClick = {
                                        val nextRatio = if (mode == BlurMode.BLURRED_CANVAS && draft.canvasRatio == CanvasRatio.ORIGINAL) {
                                            CanvasRatio.PORTRAIT
                                        } else {
                                            draft.canvasRatio
                                        }
                                        onDraftChange(draft.copy(blurMode = mode, canvasRatio = nextRatio))
                                    }
                                )
                            }
                        }
                        if (draft.blurMode != BlurMode.NONE) {
                            VmValueSlider(
                                label = tr("قوة التمويه", "Blur strength"),
                                value = draft.blurStrength.toFloat(),
                                valueRange = 1f..30f,
                                valueText = draft.blurStrength.toInt().toString(),
                                onValueChange = { onDraftChange(draft.copy(blurStrength = it.toDouble())) }
                            )
                        }
                        if (draft.blurMode == BlurMode.SELECTED_REGION) {
                            VmStatusBanner(
                                tone = VmStatusTone.Info,
                                text = tr(
                                    "اسحب الإطار فوق المعاينة لتحديد منطقة ثابتة للتمويه.",
                                    "Drag the box on the preview to position the privacy region."
                                )
                            )
                        }
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.EFFECTS -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            EditorEffect.entries.forEach { effect ->
                                val active = draft.effects.contains(effect)
                                VmChip(
                                    label = effect.localizedLabel(isArabic),
                                    selected = active,
                                    onClick = {
                                        val next = draft.effects.toMutableSet()
                                        if (active) next.remove(effect) else next.add(effect)
                                        onDraftChange(draft.copy(effects = next))
                                    }
                                )
                            }
                        }
                        if (draft.effects.isNotEmpty()) {
                            VmValueSlider(
                                label = tr("شدة التأثير", "Effect intensity"),
                                value = draft.effectIntensity.toFloat(),
                                valueRange = 0f..1f,
                                onValueChange = { onDraftChange(draft.copy(effectIntensity = it.toDouble())) }
                            )
                        }
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.TRANSITIONS -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            EditorTransition.entries.forEach { t ->
                                VmChip(
                                    label = t.localizedLabel(isArabic),
                                    selected = draft.transition == t,
                                    onClick = { onDraftChange(draft.copy(transition = t)) }
                                )
                            }
                        }
                        VmValueSlider(
                            label = tr("مدة الانتقال", "Transition duration"),
                            value = draft.transitionSeconds.toFloat(),
                            valueRange = 0.1f..2.0f,
                            valueText = String.format(Locale.US, "%.1fs", draft.transitionSeconds),
                            onValueChange = { onDraftChange(draft.copy(transitionSeconds = it.toDouble())) }
                        )
                        VmStatusBanner(
                            tone = VmStatusTone.Info,
                            text = tr(
                                "اضغط على زر الوصلة بين أي مقطعين في الخط الزمني لتخصيص الانتقال.",
                                "Tap the transition button between clips on the timeline to customize."
                            )
                        )
                    }

                    EditorPanel.AUDIO -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            VmButton(tr("إضافة موسيقى", "Add music"), onPickMusic, variant = VmButtonVariant.Secondary, icon = VmIcons.MusicNote, compact = true)
                            VmButton(tr("استخراج الصوت", "Extract audio"), onExtractAudio, variant = VmButtonVariant.Secondary, icon = VmIcons.AudioWave, enabled = draft.selectedClip != null, compact = true)
                        }
                        if (!draft.musicUri.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(VmRadius.sm))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xxs, bottom = VmSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(VmIcons.MusicNote, contentDescription = null, tint = vmColors.accentTeal)
                                Spacer(Modifier.width(VmSpacing.xs))
                                Text(
                                    text = draft.musicName.orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDraftChange(draft.copy(musicUri = null, musicName = null)) }) {
                                    Icon(VmIcons.Close, contentDescription = tr("إزالة الموسيقى", "Remove music"))
                                }
                            }
                        }
                        VmSwitchRow(
                            title = tr("كتم صوت المقاطع الأصلية", "Mute original clip audio"),
                            subtitle = tr("عند التفعيل، يبقى مسار الموسيقى المضاف فقط.", "When enabled, only the added music track is used."),
                            checked = draft.muteOriginal,
                            onCheckedChange = { onDraftChange(draft.copy(muteOriginal = it)) }
                        )
                        if (!draft.muteOriginal) {
                            VmValueSlider(
                                label = tr("مستوى الصوت الأصلي", "Original audio level"),
                                value = draft.originalVolume.toFloat(),
                                valueRange = 0f..1f,
                                valueText = "${(draft.originalVolume * 100).toInt()}%",
                                onValueChange = { onDraftChange(draft.copy(originalVolume = it.toDouble())) }
                            )
                        }
                        if (!draft.musicUri.isNullOrBlank()) {
                            VmValueSlider(
                                label = tr("سرعة الموسيقى", "Music speed"),
                                value = draft.musicSpeed.toFloat(),
                                valueRange = 0.5f..2.0f,
                                valueText = String.format(Locale.US, "%.1f×", draft.musicSpeed),
                                onValueChange = { onDraftChange(draft.copy(musicSpeed = it.toDouble())) }
                            )
                            VmValueSlider(
                                label = tr("مستوى الموسيقى", "Music level"),
                                value = draft.musicVolume.toFloat(),
                                valueRange = 0f..1f,
                                valueText = "${(draft.musicVolume * 100).toInt()}%",
                                onValueChange = { onDraftChange(draft.copy(musicVolume = it.toDouble())) }
                            )
                        }
                        VmAudioWaveform(height = 30.dp, color = vmColors.accentTeal)
                    }

                    EditorPanel.OVERLAYS -> {
                        VmTextField(
                            value = draft.overlayText,
                            onValueChange = { if (it.length <= 80) onDraftChange(draft.copy(overlayText = it)) },
                            label = tr("نص يظهر على الفيديو", "Text on video"),
                            placeholder = tr("اكتب عنوانًا قصيرًا", "Enter a short title"),
                            helperText = "${draft.overlayText.length} / 80",
                            leadingIcon = VmIcons.Text
                        )
                        Text(tr("نمط الخط", "Typeface"), style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                            items(OverlayFont.entries) { font ->
                                val selected = draft.overlayFont == font
                                val family = when (font) {
                                    OverlayFont.TAJAWAL -> TajawalFontFamily
                                    OverlayFont.CAIRO -> CairoFontFamily
                                    OverlayFont.AMIRI -> AmiriFontFamily
                                }
                                Column(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .clip(RoundedCornerShape(VmRadius.md))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else vmColors.cardBorderSubtle,
                                            shape = RoundedCornerShape(VmRadius.md)
                                        )
                                        .clickable { onDraftChange(draft.copy(overlayFont = font)) }
                                        .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.sm)
                                ) {
                                    Text(
                                        text = font.familyName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = tr("عنوان جميل", "Video title"),
                                        fontFamily = family,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Text(tr("ملصق", "Sticker"), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            listOf(
                                "" to tr("بدون", "None"),
                                "star" to tr("نجمة", "Star"),
                                "heart" to tr("قلب", "Heart"),
                                "sparkle" to tr("بريق", "Sparkle"),
                                "bolt" to tr("برق", "Bolt")
                            ).forEach { (key, label) ->
                                VmChip(
                                    label = label,
                                    selected = draft.stickerKey == key,
                                    icon = VmIcons.forSticker(key),
                                    onClick = { onDraftChange(draft.copy(stickerKey = key)) }
                                )
                            }
                        }
                        Text(tr("موضع النص", "Text position"), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            listOf(
                                tr("أعلى", "Top") to 0.2,
                                tr("الوسط", "Middle") to 0.5,
                                tr("أسفل", "Bottom") to 0.8
                            ).forEach { (label, y) ->
                                VmChip(
                                    label = label,
                                    selected = abs(draft.overlayY - y) < 0.08,
                                    onClick = { onDraftChange(draft.copy(overlayY = y)) }
                                )
                            }
                        }
                        VmValueSlider(
                            label = tr("حجم الطبقة", "Overlay size"),
                            value = draft.overlayScale.toFloat(),
                            valueRange = 0.5f..2.0f,
                            valueText = String.format(Locale.US, "%.1f×", draft.overlayScale),
                            onValueChange = { onDraftChange(draft.copy(overlayScale = it.toDouble())) }
                        )
                        PreviewActionButton(onRefreshPreview)
                    }

                    EditorPanel.EXPORT -> {
                        Text(tr("الدقة", "Resolution"), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            listOf(540, 720, 1080).forEach { h ->
                                VmChip(
                                    label = "${h}p",
                                    selected = draft.outputHeight == h,
                                    onClick = { onDraftChange(draft.copy(outputHeight = h)) }
                                )
                            }
                        }
                        Text(tr("معدل الإطارات", "Frame rate"), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            listOf(24, 30, 60).forEach { fps ->
                                VmChip(
                                    label = "$fps fps",
                                    selected = draft.fps == fps,
                                    onClick = { onDraftChange(draft.copy(fps = fps)) }
                                )
                            }
                        }
                        Text(tr("الجودة", "Quality"), style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                        ) {
                            ExportQuality.entries.forEach { q ->
                                VmChip(
                                    label = q.localizedLabel(isArabic),
                                    selected = draft.quality == q,
                                    onClick = { onDraftChange(draft.copy(quality = q)) }
                                )
                            }
                        }
                        VmStatusBanner(
                            tone = VmStatusTone.Success,
                            icon = VmIcons.Folder,
                            text = tr(
                                "يُحفظ MP4 في الملفات ضمن Movies/VideMix بلا علامة مائية عبر Media3 Transformer.",
                                "Saves MP4 in Files under Movies/VideMix without a watermark via Media3 Transformer."
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHeading(panel: EditorPanel, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(VmSizes.iconContainerSm)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = VmIcons.forPanel(panel),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(VmSizes.iconSm)
            )
        }
        Spacer(modifier = Modifier.width(VmSpacing.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PreviewActionButton(onRefreshPreview: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = onRefreshPreview) {
            Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
            Spacer(Modifier.width(6.dp))
            Text(tr("معاينة من محرك التصدير", "Render engine preview"))
        }
    }
}
