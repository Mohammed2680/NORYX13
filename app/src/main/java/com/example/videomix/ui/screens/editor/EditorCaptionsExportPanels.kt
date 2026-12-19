package com.example.videomix.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.videomix.data.CodecCapabilities
import com.example.videomix.domain.CaptionAnimation
import com.example.videomix.domain.CaptionItem
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.ExportCodec
import com.example.videomix.domain.ExportQuality
import com.example.videomix.domain.formatDuration
import com.example.videomix.domain.readableSize
import com.example.videomix.ui.designsystem.VmBadge
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptionsPanelContent(
    draft: EditorDraft,
    currentTimelineMs: Long,
    onDraftChange: (EditorDraft) -> Unit,
    onSeekTo: (Long) -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    var captionText by remember { mutableStateOf("") }
    var durationSec by remember { mutableFloatStateOf(2.5f) }

    Text(
        text = tr(
            "أضف ترجمات مؤقتة أو استورد ملف .srt وصدّره، مع حركات دخول سلسة.",
            "Add timed captions, import/export .srt subtitles, and choose entrance animations."
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmButton(
            label = tr("استيراد SRT", "Import .srt"),
            icon = VmIcons.Upload,
            variant = VmButtonVariant.Secondary,
            compact = true,
            onClick = onImportSrt
        )
        VmButton(
            label = tr("تصدير SRT", "Export .srt"),
            icon = VmIcons.Export,
            variant = VmButtonVariant.Tonal,
            compact = true,
            enabled = draft.captions.isNotEmpty(),
            onClick = onExportSrt
        )
    }

    Text(tr("حركة الترجمة", "Caption animation"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        CaptionAnimation.entries.forEach { anim ->
            VmChip(
                label = anim.localizedLabel(isArabic),
                selected = draft.captionAnimation == anim,
                onClick = {
                    val updatedCaps = draft.captions.map { it.copy(animation = anim) }
                    onDraftChange(draft.copy(captionAnimation = anim, captions = updatedCaps))
                }
            )
        }
    }

    VmTextField(
        value = captionText,
        onValueChange = { if (it.length <= 160) captionText = it },
        label = tr("نص الترجمة", "Caption text"),
        placeholder = tr("مثال: مرحبًا بكم في الفيديو", "e.g. Welcome to the video"),
        leadingIcon = VmIcons.Subtitles
    )

    VmValueSlider(
        label = tr("مدة الظهور", "Display duration"),
        value = durationSec,
        valueRange = 0.8f..10.0f,
        valueText = String.format(Locale.US, "%.1fs", durationSec),
        onValueChange = { durationSec = it }
    )

    VmButton(
        label = tr(
            "إضافة عند ${formatDuration(currentTimelineMs)}",
            "Add at ${formatDuration(currentTimelineMs)}"
        ),
        icon = VmIcons.Add,
        variant = VmButtonVariant.Secondary,
        compact = true,
        enabled = captionText.isNotBlank() && draft.clips.isNotEmpty(),
        onClick = {
            val start = currentTimelineMs.coerceAtLeast(0L)
            val end = (start + (durationSec * 1000f).toLong())
                .coerceAtMost(draft.outputDurationMs.coerceAtLeast(start + 800L))
            val item = CaptionItem(
                text = captionText.trim(),
                startMs = start,
                endMs = end,
                animation = draft.captionAnimation
            )
            onDraftChange(draft.copy(captions = (draft.captions + item).sortedBy { it.startMs }))
            captionText = ""
        }
    )

    if (draft.captions.isEmpty()) {
        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "لا توجد ترجمات بعد. أضف أول ترجمة أو استورد ملف .srt.",
                "No captions yet. Add your first caption or import an .srt file."
            )
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            draft.captions.forEach { cap ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onSeekTo(cap.startMs) }
                        .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xxs, bottom = VmSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cap.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDuration(cap.startMs)} → ${formatDuration(cap.endMs)} · ${cap.animation.localizedLabel(isArabic)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        onDraftChange(draft.copy(captions = draft.captions.filterNot { it.id == cap.id }))
                    }) {
                        Icon(VmIcons.Delete, contentDescription = tr("حذف الترجمة", "Delete caption"))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportStudioPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val caps = remember { CodecCapabilities.get() }
    val firstClip = draft.clips.firstOrNull()
    val canvas = firstClip?.let { draft.targetCanvasSize(it.width, it.height) }
    val bitrateBps = canvas?.let { draft.computedVideoBitrateBps(it.first, it.second) } ?: 0
    val estSizeBytes = draft.estimatedExportSizeBytes()
    val activeDetail = if (draft.exportCodec == ExportCodec.H265 && caps.supportsHevcEncoder) caps.h265 else caps.h264

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(tr("الحجم التقديري", "Estimated size"), style = MaterialTheme.typography.titleSmall)
        VmBadge(
            text = if (estSizeBytes > 0L) readableSize(estSizeBytes) else "—",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }

    if (activeDetail != null) {
        VmStatusBanner(
            tone = VmStatusTone.Info,
            icon = VmIcons.Export,
            text = buildString {
                append(if (activeDetail.isHardwareAccelerated) "HW" else "SW")
                append(" · ")
                append(activeDetail.encoderName)
                append(" (max ${activeDetail.maxWidth}×${activeDetail.maxHeight}, ${activeDetail.maxFpsAt1080p}fps@1080p)")
            }
        )
    }

    Text(tr("الدقة", "Resolution"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        listOf(
            480 to "480p",
            720 to "720p HD",
            1080 to "1080p FHD",
            1440 to "2K",
            2160 to "4K"
        ).forEach { (h, label) ->
            val supported = caps.supportsResolution(h)
            VmChip(
                label = if (supported) label else "$label (—)",
                selected = draft.outputHeight == h,
                enabled = supported,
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
            val supported = caps.supportsFps(fps)
            VmChip(
                label = "$fps fps",
                selected = draft.fps == fps,
                enabled = supported,
                onClick = { onDraftChange(draft.copy(fps = fps)) }
            )
        }
    }

    Text(tr("الترميز (Codec)", "Video codec"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        ExportCodec.entries.forEach { codec ->
            val detail = if (codec == ExportCodec.H265) caps.h265 else caps.h264
            val enabled = codec == ExportCodec.H264 || caps.supportsHevcEncoder
            val badge = when {
                !enabled -> ""
                detail?.isHardwareAccelerated == true -> " · HW"
                detail != null -> " · SW"
                else -> ""
            }
            VmChip(
                label = codec.localizedLabel() + badge,
                selected = draft.exportCodec == codec,
                enabled = enabled,
                onClick = { onDraftChange(draft.copy(exportCodec = codec)) }
            )
        }
    }
    if (!caps.supportsHevcEncoder) {
        Text(
            text = tr(
                "هذا الجهاز لا يدعم ترميز H.265؛ سيتم التصدير بترميز H.264 المتوافق.",
                "This device lacks an H.265 encoder; exports will use H.264."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Text(tr("الجودة المسبقة", "Quality preset"), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        ExportQuality.entries.forEach { q ->
            VmChip(
                label = q.localizedLabel(isArabic),
                selected = draft.customBitrateMbps == null && draft.quality == q,
                onClick = { onDraftChange(draft.copy(quality = q, customBitrateMbps = null)) }
            )
        }
    }

    val sliderMbps = draft.customBitrateMbps ?: ((bitrateBps / 1_000_000f).coerceIn(1f, 35f))
    VmValueSlider(
        label = tr("معدل البت المخصص (Mbps)", "Custom bitrate (Mbps)"),
        value = sliderMbps,
        valueRange = 1f..35f,
        valueText = if (draft.customBitrateMbps != null) {
            String.format(Locale.US, "%.1f Mbps", sliderMbps)
        } else {
            tr("تلقائي", "Auto") + " (${String.format(Locale.US, "%.1f", sliderMbps)})"
        },
        onValueChange = { onDraftChange(draft.copy(customBitrateMbps = it)) }
    )

    VmStatusBanner(
        tone = VmStatusTone.Success,
        icon = VmIcons.Folder,
        text = tr(
            "يُحفظ MP4 في الملفات ضمن Movies/VideMix بلا علامة مائية عبر Media3 Transformer.",
            "Saves MP4 in Files under Movies/VideMix without a watermark via Media3 Transformer."
        )
    )
    VmStatusBanner(
        tone = VmStatusTone.Info,
        text = tr(
            "ملاحظة تقنية: محرك Media3 Transformer لا يدعم الإيقاف المؤقت والاستئناف الأصلي، لذلك يوفر التطبيق الإلغاء، وإعادة المحاولة بنقرة واحدة، والتصدير في الخلفية عبر خدمة Foreground.",
            "Technical note: Media3 Transformer does not support native pause/resume, so VideoMix provides Cancel, One-Tap Retry, and background Foreground Service export."
        )
    )
}
