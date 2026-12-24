package com.videomix.android.ui.screens.export

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.videomix.android.data.CodecCapabilities
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.ExportQuality
import com.videomix.android.domain.MediaProject
import com.videomix.android.domain.formatDurationCompact
import com.videomix.android.domain.readableSize
import com.videomix.android.export.ExportJobState
import com.videomix.android.export.ExportJobStatus
import com.videomix.android.export.ExportManager
import com.videomix.android.ui.designsystem.VmBadge
import com.videomix.android.ui.designsystem.VmBottomSheet
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmCard
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmTextField
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportConfigDialog(
    draft: EditorDraft,
    exportRunning: Boolean,
    onDraftChange: (EditorDraft) -> Unit,
    onStartExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val caps = remember { CodecCapabilities.get() }
    val firstClip = draft.clips.firstOrNull()
    val canvas = firstClip?.let { draft.targetCanvasSize(it.width, it.height) }
    val bitrateBps = canvas?.let { draft.computedVideoBitrateBps(it.first, it.second) } ?: 0
    val estSizeBytes = draft.estimatedExportSizeBytes()
    val estSeconds = remember(draft) { ExportManager.estimateExportDurationSeconds(draft) }
    val estDurationLabel = if (estSeconds >= 60) {
        String.format(Locale.US, "%dm %ds", estSeconds / 60, estSeconds % 60)
    } else {
        "${estSeconds}s"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(VmRadius.xl),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Icon(
                    imageVector = VmIcons.Export,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = tr("إعدادات التصدير", "Export Video"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${draft.name} · ${formatDurationCompact(draft.outputDurationMs)} · ${draft.canvasRatio.localizedLabel(isArabic)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                // Summary metrics card
                Surface(
                    shape = RoundedCornerShape(VmRadius.md),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(VmSpacing.sm),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("الحجم التقديري", "Est. Size"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (estSizeBytes > 0L) readableSize(estSizeBytes) else "—",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("الزمن التقديري", "Est. Time"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "~$estDurationLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("الأبعاد", "Canvas"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = canvas?.let { "${it.first}×${it.second}" } ?: "—",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (exportRunning) {
                    VmStatusBanner(
                        tone = VmStatusTone.Warning,
                        icon = VmIcons.Warning,
                        text = tr(
                            "هناك عملية تصدير جارية حاليًا. يمكنك متابعتها أو إلغاؤها من شريط الحالة.",
                            "Another export is currently running. Track or cancel it from the export status banner."
                        )
                    )
                }

                Text(tr("الدقة", "Resolution"), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    listOf(480 to "480p", 720 to "720p", 1080 to "1080p", 1440 to "2K", 2160 to "4K")
                        .forEach { (h, label) ->
                            val supported = caps.supportsResolution(h)
                            VmChip(
                                label = if (supported) label else "$label (—)",
                                selected = draft.outputHeight == h,
                                enabled = supported,
                                onClick = { onDraftChange(draft.copy(outputHeight = h)) }
                            )
                        }
                }

                Text(tr("معدل الإطارات", "Frame rate"), style = MaterialTheme.typography.labelLarge)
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

                Text(tr("الترميز (Codec)", "Codec"), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    ExportCodec.entries.forEach { codec ->
                        val detail = if (codec == ExportCodec.H265) caps.h265 else caps.h264
                        val enabled = codec == ExportCodec.H264 || caps.supportsHevcEncoder
                        val tag = when {
                            !enabled -> ""
                            detail?.isHardwareAccelerated == true -> " · HW"
                            detail != null -> " · SW"
                            else -> ""
                        }
                        VmChip(
                            label = codec.localizedLabel() + tag,
                            selected = draft.exportCodec == codec,
                            enabled = enabled,
                            onClick = { onDraftChange(draft.copy(exportCodec = codec)) }
                        )
                    }
                }

                Text(tr("الجودة", "Quality preset"), style = MaterialTheme.typography.labelLarge)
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

                val sliderMbps = draft.customBitrateMbps ?: (bitrateBps / 1_000_000f).coerceIn(1f, 35f)
                VmValueSlider(
                    label = tr("معدل البت المخصص", "Custom bitrate"),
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
                    tone = VmStatusTone.Info,
                    icon = VmIcons.Info,
                    text = tr(
                        "يعمل التصدير في الخلفية مع إشعار تقدم مباشر وإمكانية الإلغاء أو إعادة المحاولة.",
                        "Runs in the background via a foreground service with live progress, Cancel, and Retry."
                    )
                )
            }
        },
        dismissButton = {
            VmButton(
                label = tr("إلغاء", "Cancel"),
                variant = VmButtonVariant.Ghost,
                compact = true,
                onClick = onDismiss
            )
        },
        confirmButton = {
            VmButton(
                label = tr("بدء التصدير", "Start Export"),
                icon = VmIcons.Export,
                enabled = !exportRunning && draft.clips.isNotEmpty(),
                compact = true,
                modifier = Modifier.testTag("start_export_button"),
                onClick = onStartExport
            )
        }
    )
}

@Composable
fun SaveProjectDialog(
    initialName: String,
    clipCount: Int,
    durationMs: Long,
    onConfirmSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(VmRadius.xl),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = VmIcons.Save,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("حفظ المشروع", "Save Project"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
                Text(
                    text = tr(
                        "يتم حفظ المسودة فورًا ($clipCount مقاطع · ${formatDurationCompact(durationMs)}) بدون إعادة تصيير أو تصدير.",
                        "Saves your editable draft instantly ($clipCount clips · ${formatDurationCompact(durationMs)}) with zero rendering."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VmTextField(
                    value = name,
                    onValueChange = { if (it.length <= 64) name = it },
                    label = tr("اسم المشروع", "Project name"),
                    placeholder = tr("مثال: رحلة الصيف", "e.g. Summer Trip"),
                    leadingIcon = VmIcons.Edit,
                    modifier = Modifier.testTag("save_project_name_input")
                )
            }
        },
        dismissButton = {
            VmButton(
                label = tr("إلغاء", "Cancel"),
                variant = VmButtonVariant.Ghost,
                compact = true,
                onClick = onDismiss
            )
        },
        confirmButton = {
            VmButton(
                label = tr("حفظ الآن", "Save Now"),
                icon = VmIcons.Save,
                enabled = name.isNotBlank(),
                compact = true,
                modifier = Modifier.testTag("confirm_save_project_button"),
                onClick = { onConfirmSave(name.trim()) }
            )
        }
    )
}

@Composable
fun ExportStatusBanner(
    jobs: List<ExportJobState>,
    onClick: () -> Unit,
    onCancelActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = jobs.firstOrNull { it.status == ExportJobStatus.RUNNING }
    val latest = active ?: jobs.firstOrNull() ?: return

    val statusText = when (latest.status) {
        ExportJobStatus.RUNNING -> {
            val pct = (latest.progress * 100f).toInt()
            val eta = latest.etaSeconds?.let { " · ~${it}s" } ?: ""
            tr("جارٍ التصدير: $pct%$eta", "Exporting: $pct%$eta")
        }
        ExportJobStatus.COMPLETED -> tr("اكتمل التصدير بنجاح", "Export completed")
        ExportJobStatus.FAILED -> tr("فشل التصدير — اضغط للتفاصيل", "Export failed — tap for details")
        ExportJobStatus.CANCELLED -> tr("تم إلغاء التصدير", "Export cancelled")
    }

    val containerColor = when (latest.status) {
        ExportJobStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        ExportJobStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
        ExportJobStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        ExportJobStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when (latest.status) {
        ExportJobStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        ExportJobStatus.COMPLETED -> MaterialTheme.colorScheme.onSecondaryContainer
        ExportJobStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
        ExportJobStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onClick)
            .testTag("export_status_banner"),
        shape = RoundedCornerShape(VmRadius.md),
        color = containerColor
    ) {
        Column(modifier = Modifier.padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = when (latest.status) {
                        ExportJobStatus.RUNNING -> VmIcons.Export
                        ExportJobStatus.COMPLETED -> VmIcons.Success
                        ExportJobStatus.FAILED -> VmIcons.Error
                        ExportJobStatus.CANCELLED -> VmIcons.Cancel
                    },
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(VmSpacing.xs))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = latest.projectName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (latest.status == ExportJobStatus.RUNNING) {
                    IconButton(onClick = onCancelActive) {
                        Icon(
                            imageVector = VmIcons.Close,
                            contentDescription = tr("إلغاء التصدير", "Cancel export"),
                            tint = contentColor
                        )
                    }
                } else {
                    Text(
                        text = tr("التفاصيل", "View"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
            if (latest.status == ExportJobStatus.RUNNING) {
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LinearProgressIndicator(
                        progress = { latest.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(VmRadius.pill)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = contentColor.copy(alpha = 0.18f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun ExportStatusSheet(
    jobs: List<ExportJobState>,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onDismissJob: (String) -> Unit,
    onOpenProject: (MediaProject) -> Unit,
    onShareProject: (MediaProject) -> Unit,
    onDismiss: () -> Unit
) {
    VmBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("حالة عمليات التصدير", "Export Queue"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                VmBadge(text = "${jobs.size}")
            }

            if (jobs.isEmpty()) {
                VmStatusBanner(
                    tone = VmStatusTone.Info,
                    text = tr("لا توجد عمليات تصدير حالية.", "No export jobs right now.")
                )
            } else {
                jobs.forEach { job ->
                    VmCard {
                        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = job.projectName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when (job.status) {
                                            ExportJobStatus.RUNNING -> {
                                                val eta = job.etaSeconds?.let { " · ~${it}s" } ?: ""
                                                tr("جارٍ التصدير ${(job.progress * 100).toInt()}%$eta", "Exporting ${(job.progress * 100).toInt()}%$eta")
                                            }
                                            ExportJobStatus.COMPLETED -> job.encoderLabel ?: tr("مكتمل", "Completed")
                                            ExportJobStatus.FAILED -> job.errorMessage ?: tr("فشل التصدير", "Export failed")
                                            ExportJobStatus.CANCELLED -> tr("تم الإلغاء", "Cancelled")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (job.status == ExportJobStatus.FAILED) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (job.status != ExportJobStatus.RUNNING) {
                                    IconButton(onClick = { onDismissJob(job.id) }) {
                                        Icon(VmIcons.Close, contentDescription = tr("إخفاء", "Dismiss"))
                                    }
                                }
                            }
                            if (job.status == ExportJobStatus.RUNNING) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    LinearProgressIndicator(
                                        progress = { job.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(VmRadius.pill)),
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                    VmButton(
                                        label = tr("إلغاء", "Cancel"),
                                        icon = VmIcons.Cancel,
                                        variant = VmButtonVariant.Destructive,
                                        compact = true,
                                        onClick = { onCancel(job.id) }
                                    )
                                }
                            }
                            if (job.status == ExportJobStatus.COMPLETED && job.outputProject != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    VmButton(
                                        label = tr("تشغيل", "Open"),
                                        icon = VmIcons.Play,
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onOpenProject(job.outputProject) }
                                    )
                                    VmButton(
                                        label = tr("مشاركة", "Share"),
                                        icon = VmIcons.Share,
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onShareProject(job.outputProject) }
                                    )
                                }
                            }
                            if (job.status == ExportJobStatus.FAILED || job.status == ExportJobStatus.CANCELLED) {
                                Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    VmButton(
                                        label = tr("إعادة المحاولة", "Retry"),
                                        icon = VmIcons.Replay,
                                        variant = VmButtonVariant.Tonal,
                                        compact = true,
                                        onClick = { onRetry(job.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(VmSpacing.xs))
        }
    }
}
