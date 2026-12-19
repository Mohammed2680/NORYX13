package com.example.videomix.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.videomix.data.CodecCapabilities
import com.example.videomix.domain.CanvasRatio
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.ExportCodec
import com.example.videomix.domain.ImageDisplayMode
import com.example.videomix.ui.designsystem.VmBottomSheet
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.VideoMixTheme
import java.util.Locale

private val NewProjectBgColors = listOf(
    0xFF0E1018L,
    0xFF000000L,
    0xFFFFFFFFL,
    0xFF1E1B4BL,
    0xFF0F172AL,
    0xFF0B2E28L,
    0xFF3F1D2EL
)

private data class RatioOption(
    val ratio: CanvasRatio,
    val frameW: Int,
    val frameH: Int,
    val labelAr: String,
    val labelEn: String
)

private val SetupRatios = listOf(
    RatioOption(CanvasRatio.LANDSCAPE, 44, 25, "أفقي", "YouTube"),
    RatioOption(CanvasRatio.PORTRAIT, 24, 42, "ريلز", "Reels"),
    RatioOption(CanvasRatio.SQUARE, 32, 32, "مربع", "Square"),
    RatioOption(CanvasRatio.CLASSIC, 38, 28, "كلاسيكي", "Classic"),
    RatioOption(CanvasRatio.PORTRAIT_THREE_FOUR, 28, 38, "طولي 3:4", "Portrait"),
    RatioOption(CanvasRatio.PORTRAIT_FOUR_FIVE, 28, 35, "بوست", "IG Post"),
    RatioOption(CanvasRatio.CINEMA_WIDE, 48, 21, "سينما", "Cinema")
)

/**
 * Full New Project Setup modal matching KineMaster's project creation workflow:
 * 7 exact aspect ratio cards, Image Display Mode (Auto/Fill with visual preview),
 * Default Image Duration (4.5s), Default Transition Duration (1.5s), resolution, FPS, codec & background.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewProjectSheet(
    onDismiss: () -> Unit,
    onCreate: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val caps = remember { CodecCapabilities.get() }
    val vmColors = VideoMixTheme.colors

    var projectName by remember { mutableStateOf("") }
    var selectedRatio by remember { mutableStateOf(CanvasRatio.LANDSCAPE) }
    var selectedDisplayMode by remember { mutableStateOf(ImageDisplayMode.AUTO) }
    var defaultImageSec by remember { mutableFloatStateOf(4.5f) }
    var defaultTransitionSec by remember { mutableFloatStateOf(1.5f) }
    var selectedHeight by remember { mutableIntStateOf(1080) }
    var selectedFps by remember { mutableIntStateOf(30) }
    var selectedCodec by remember { mutableStateOf(ExportCodec.H264) }
    var selectedBgHex by remember { mutableLongStateOf(0xFF0E1018L) }

    VmBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr("إعداد مشروع جديد", "New Project Setup"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr(
                        "اختر نسبة الإطار وطريقة عرض الصور والمدد الافتراضية قبل دخول الاستوديو.",
                        "Select aspect ratio, image framing mode, and default durations before editing."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            VmTextField(
                value = projectName,
                onValueChange = { if (it.length <= 48) projectName = it },
                label = tr("اسم المشروع", "Project name"),
                placeholder = tr("مثال: ريلز الصيف", "e.g. Summer Reel"),
                leadingIcon = VmIcons.Studio,
                modifier = Modifier.testTag("new_project_name_input")
            )

            // 7 exact aspect ratio cards with accurate visual frame previews
            Text(
                text = tr("نسبة الإطار (7 خيارات)", "Aspect Ratio"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                SetupRatios.forEach { opt ->
                    val selected = selectedRatio == opt.ratio
                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else vmColors.cardBorderSubtle,
                                shape = RoundedCornerShape(VmRadius.md)
                            )
                            .clickable { selectedRatio = opt.ratio }
                            .padding(vertical = VmSpacing.xs, horizontal = VmSpacing.xxs)
                            .testTag("ratio_${opt.ratio.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier.height(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = opt.frameW.dp, height = opt.frameH.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                    )
                            )
                        }
                        Text(
                            text = opt.ratio.localizedLabel(isArabic),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Text(
                            text = if (isArabic) opt.labelAr else opt.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Advanced Settings: Image Display Mode (Auto vs Fill with visual preview)
            Text(
                text = tr("إعدادات متقدمة", "Advanced Settings"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                ImageDisplayMode.entries.forEach { mode ->
                    val selected = selectedDisplayMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(VmRadius.md))
                            .clickable { selectedDisplayMode = mode }
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else vmColors.cardBorderSubtle,
                                shape = RoundedCornerShape(VmRadius.md)
                            ),
                        shape = RoundedCornerShape(VmRadius.md),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(VmSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Visual framing preview box
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF151822)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (mode == ImageDisplayMode.AUTO) {
                                    // Fit inside with letterboxing bars
                                    Box(
                                        modifier = Modifier
                                            .size(width = 34.dp, height = 32.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                                    )
                                } else {
                                    // Fill entire frame edge-to-edge
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 38.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                                    )
                                }
                            }
                            Text(
                                text = mode.localizedLabel(isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            VmValueSlider(
                label = tr("مدة الصورة الافتراضية", "Default Image Duration"),
                value = defaultImageSec,
                valueRange = 1.0f..15.0f,
                valueText = String.format(Locale.US, "%.1fs", defaultImageSec),
                onValueChange = { defaultImageSec = it }
            )

            VmValueSlider(
                label = tr("مدة الانتقال الافتراضية", "Default Transition Duration"),
                value = defaultTransitionSec,
                valueRange = 0.2f..3.0f,
                valueText = String.format(Locale.US, "%.1fs", defaultTransitionSec),
                onValueChange = { defaultTransitionSec = it }
            )

            // Resolution Selection
            Text(tr("الدقة", "Resolution"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                listOf(480 to "480p", 720 to "720p", 1080 to "1080p", 1440 to "2K", 2160 to "4K").forEach { (h, label) ->
                    val supported = caps.supportsResolution(h)
                    VmChip(
                        label = if (supported) label else "$label (—)",
                        selected = selectedHeight == h,
                        enabled = supported,
                        onClick = { selectedHeight = h }
                    )
                }
            }

            // FPS & Codec
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.md)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                    Text(tr("الإطارات", "FPS"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                    ) {
                        listOf(24, 30, 60).forEach { fps ->
                            val supported = caps.supportsFps(fps)
                            VmChip(
                                label = "$fps",
                                selected = selectedFps == fps,
                                enabled = supported,
                                onClick = { selectedFps = fps }
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                    Text(tr("الترميز", "Codec"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                    ) {
                        ExportCodec.entries.forEach { codec ->
                            val detail = if (codec == ExportCodec.H265) caps.h265 else caps.h264
                            val enabled = codec == ExportCodec.H264 || caps.supportsHevcEncoder
                            val tag = if (detail?.isHardwareAccelerated == true) "HW" else "SW"
                            VmChip(
                                label = "${codec.name} $tag",
                                selected = selectedCodec == codec,
                                enabled = enabled,
                                onClick = { selectedCodec = codec }
                            )
                        }
                    }
                }
            }

            // Canvas Background Color
            Text(tr("لون الخلفية (وللكروما)", "Canvas & Chroma background"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
                NewProjectBgColors.forEach { hex ->
                    val selected = selectedBgHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { selectedBgHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            VmButton(
                label = tr("إنشاء المشروع", "Create Project"),
                icon = VmIcons.Play,
                onClick = {
                    val safeName = projectName.trim().ifEmpty {
                        if (isArabic) "مشروع جديد" else "New Project"
                    }
                    onCreate(
                        EditorDraft(
                            name = safeName,
                            canvasRatio = selectedRatio,
                            imageDisplayMode = selectedDisplayMode,
                            defaultImageDurationSec = defaultImageSec,
                            defaultTransitionDurationSec = defaultTransitionSec,
                            transitionSeconds = defaultTransitionSec.toDouble().coerceIn(0.2, 2.0),
                            outputHeight = selectedHeight,
                            fps = selectedFps,
                            exportCodec = selectedCodec,
                            backgroundColorHex = selectedBgHex
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_project_confirm_button")
            )
            Spacer(modifier = Modifier.height(VmSpacing.xs))
        }
    }
}
