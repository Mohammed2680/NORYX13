package com.example.videomix.ui.screens.editor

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videomix.domain.AnimationEasing
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.OverlayAnimation
import com.example.videomix.domain.OverlayExitAnimation
import com.example.videomix.domain.OverlayFont
import com.example.videomix.domain.OverlayTextStyle
import com.example.videomix.domain.TextAlignMode
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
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
import com.example.videomix.data.FontManager
import com.example.videomix.data.ImportedFontRecord
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmButtonVariant
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import kotlin.math.abs

private val TextColorPalette = listOf(
    0xFFFFFFFFL,
    0xFFFFD166L,
    0xFFFF5C8AL,
    0xFF38BDF8L,
    0xFF4ADE80L,
    0xFFA78BFAL,
    0xFF111827L
)

private val TextBgPalette = listOf(
    0xB90C0E18L,
    0xD70E121EL,
    0xCC000000L,
    0xCC6D28D9L,
    0xCC0F766EL,
    0xCCBE123CL,
    0xCCFFFFFFL
)

/**
 * Combined Text & Fonts + Timed Subtitles/SRT panel for the TEXT toolbar category.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextAndSubtitlesPanelContent(
    draft: EditorDraft,
    currentTimelineMs: Long,
    initialSubTab: Int = 0, // 0 = Title & Fonts, 1 = Subtitles & SRT
    importedFonts: List<ImportedFontRecord> = emptyList(),
    onOpenFontLibrary: () -> Unit = {},
    onAddTextLayer: () -> Unit = {},
    onDraftChange: (EditorDraft) -> Unit,
    onSeekTimeline: (Long) -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: () -> Unit,
    onRefreshPreview: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val context = LocalContext.current
    val vmColors = VideoMixTheme.colors
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val activeFontRef = draft.overlayFontRef ?: FontManager.refForLegacy(draft.overlayFont)
    val resolvedFont = remember(activeFontRef, importedFonts) {
        FontManager.resolve(context, activeFontRef, importedFonts)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmChip(
            label = tr("العنوان والخطوط", "Title & Fonts"),
            selected = subTab == 0,
            icon = VmIcons.Text,
            onClick = { subTab = 0 }
        )
        VmChip(
            label = tr("الترجمة و SRT", "Subtitles & SRT"),
            selected = subTab == 1,
            icon = VmIcons.Subtitles,
            onClick = { subTab = 1 }
        )
    }

    if (subTab == 1) {
        CaptionsPanelContent(
            draft = draft,
            currentTimelineMs = currentTimelineMs,
            onDraftChange = onDraftChange,
            onSeekTo = onSeekTimeline,
            onImportSrt = onImportSrt,
            onExportSrt = onExportSrt
        )
        return
    }

    VmTextField(
        value = draft.overlayText,
        onValueChange = { if (it.length <= 80) onDraftChange(draft.copy(overlayText = it)) },
        label = tr("نص يظهر على الفيديو", "Text on video"),
        placeholder = tr("اكتب عنوانًا قصيرًا (عربي أو إنجليزي)", "Enter a short title (Arabic RTL / English)"),
        helperText = "${draft.overlayText.length} / 80",
        leadingIcon = VmIcons.Text
    )

    Text(tr("نمط العرض", "Text Style"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        OverlayTextStyle.entries.forEach { style ->
            VmChip(
                label = style.localizedLabel(isArabic),
                selected = draft.overlayTextStyle == style,
                onClick = { onDraftChange(draft.copy(overlayTextStyle = style)) }
            )
        }
    }

    Text(tr("لون النص", "Font Color"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
        TextColorPalette.forEach { hex ->
            val selected = draft.overlayTextColorHex == hex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onDraftChange(draft.copy(overlayTextColorHex = hex)) },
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

    if (draft.overlayTextStyle == OverlayTextStyle.PILL || draft.overlayTextStyle == OverlayTextStyle.LOWER_THIRD) {
        Text(tr("لون خلفية النص", "Text Background Color"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
            TextBgPalette.forEach { hex ->
                val selected = draft.overlayTextBgColorHex == hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onDraftChange(draft.copy(overlayTextBgColorHex = hex)) },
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
    }

    VmSwitchRow(
        title = tr("ظل النص (Drop Shadow)", "Text Shadow"),
        subtitle = tr("يزيد وضوح النص فوق المشاهد الساطعة.", "Improves readability over bright video scenes."),
        checked = draft.overlayTextShadow,
        onCheckedChange = { onDraftChange(draft.copy(overlayTextShadow = it)) }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        VmButton(
            label = tr("مكتبة الخطوط: ${resolvedFont.displayName}", "Fonts: ${resolvedFont.displayName}"),
            icon = VmIcons.Font,
            variant = VmButtonVariant.Secondary,
            compact = true,
            onClick = onOpenFontLibrary,
            modifier = Modifier.weight(1f)
        )
        VmButton(
            label = tr("كطبقة", "As Layer"),
            icon = VmIcons.Add,
            compact = true,
            onClick = onAddTextLayer
        )
    }

    if (resolvedFont.isMissingFallback) {
        VmStatusBanner(
            text = tr(
                "الخط المحلي المستخدم غير موجود أو حُذف. يتم استخدام خط بديل حاليًا.",
                "The imported font is missing or deleted. A fallback font is active."
            ),
            tone = VmStatusTone.Warning
        )
    }

    Text(
        text = tr(
            "وصول سريع (${FontManager.builtinFonts.size} خطًا مدمجًا + ${importedFonts.size} محلي)",
            "Quick pick (${FontManager.builtinFonts.size} built-in + ${importedFonts.size} local)"
        ),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
        items(OverlayFont.entries) { font ->
            val ref = FontManager.refForLegacy(font)
            val selected = activeFontRef == ref
            val (family, weight) = when (font) {
                OverlayFont.TAJAWAL_REGULAR -> TajawalFontFamily to FontWeight.Normal
                OverlayFont.TAJAWAL_MEDIUM -> TajawalFontFamily to FontWeight.Medium
                OverlayFont.TAJAWAL_BOLD -> TajawalFontFamily to FontWeight.Bold
                OverlayFont.TAJAWAL -> TajawalFontFamily to FontWeight.ExtraBold
                OverlayFont.CAIRO -> CairoFontFamily to FontWeight.Normal
                OverlayFont.AMIRI_REGULAR -> AmiriFontFamily to FontWeight.Normal
                OverlayFont.AMIRI -> AmiriFontFamily to FontWeight.Bold
            }
            Column(
                modifier = Modifier
                    .width(136.dp)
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
                    .clickable {
                        onDraftChange(draft.copy(overlayFont = font, overlayFontRef = ref))
                    }
                    .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.sm)
            ) {
                Text(
                    text = font.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = font.familyName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = tr("مرحباً Aa", "Title أبج"),
                    fontFamily = family,
                    fontWeight = weight,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Text(tr("محاذاة النص (دعم RTL تلقائي)", "Alignment (auto Arabic RTL)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        TextAlignMode.entries.forEach { align ->
            VmChip(
                label = align.localizedLabel(isArabic),
                selected = draft.overlayTextAlign == align,
                onClick = { onDraftChange(draft.copy(overlayTextAlign = align)) }
            )
        }
    }

    VmValueSlider(
        label = tr("حجم الخط والطبقة", "Font & Overlay Size"),
        value = draft.overlayScale.toFloat(),
        valueRange = 0.5f..2.0f,
        valueText = String.format(Locale.US, "%.1f×", draft.overlayScale),
        onValueChange = { onDraftChange(draft.copy(overlayScale = it.toDouble())) }
    )
    VmValueSlider(
        label = tr("تباعد الأحرف", "Letter Spacing"),
        value = draft.overlayLetterSpacing,
        valueRange = -0.05f..0.4f,
        valueText = String.format(Locale.US, "%.2f", draft.overlayLetterSpacing),
        onValueChange = { onDraftChange(draft.copy(overlayLetterSpacing = it)) }
    )
    VmValueSlider(
        label = tr("تباعد الأسطر", "Line Spacing"),
        value = draft.overlayLineSpacing,
        valueRange = 0.8f..2.2f,
        valueText = String.format(Locale.US, "%.2f×", draft.overlayLineSpacing),
        onValueChange = { onDraftChange(draft.copy(overlayLineSpacing = it)) }
    )
    if (draft.overlayTextStyle == OverlayTextStyle.OUTLINE) {
        VmValueSlider(
            label = tr("سماكة الإطار (Outline)", "Outline Width"),
            value = draft.overlayOutlineWidth,
            valueRange = 0.4f..3.0f,
            valueText = String.format(Locale.US, "%.1f×", draft.overlayOutlineWidth),
            onValueChange = { onDraftChange(draft.copy(overlayOutlineWidth = it)) }
        )
    }

    Text(tr("موضع النص", "Text Position"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text(tr("حركة الدخول", "Entrance Animation"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        OverlayAnimation.entries.forEach { anim ->
            VmChip(
                label = anim.localizedLabel(isArabic),
                selected = draft.overlayAnimation == anim,
                onClick = { onDraftChange(draft.copy(overlayAnimation = anim)) }
            )
        }
    }

    Text(tr("حركة الخروج", "Exit Animation"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        OverlayExitAnimation.entries.forEach { anim ->
            VmChip(
                label = anim.localizedLabel(isArabic),
                selected = draft.overlayExitAnimation == anim,
                onClick = { onDraftChange(draft.copy(overlayExitAnimation = anim)) }
            )
        }
    }

    Text(tr("منحنى الحركة (Easing)", "Easing Curve"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        AnimationEasing.entries.forEach { easing ->
            VmChip(
                label = easing.localizedLabel(isArabic),
                selected = draft.overlayEasing == easing,
                onClick = { onDraftChange(draft.copy(overlayEasing = easing)) }
            )
        }
    }

    if (draft.overlayAnimation != OverlayAnimation.NONE || draft.overlayExitAnimation != OverlayExitAnimation.NONE) {
        VmValueSlider(
            label = tr("مدة حركة النص", "Animation Duration"),
            value = draft.overlayAnimDurationSec,
            valueRange = 0.2f..2.5f,
            valueText = String.format(Locale.US, "%.2fs", draft.overlayAnimDurationSec),
            onValueChange = { onDraftChange(draft.copy(overlayAnimDurationSec = it)) }
        )
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = onRefreshPreview) {
            Icon(VmIcons.PlayCircle, contentDescription = null, modifier = Modifier.size(VmSizes.iconSm))
            Spacer(Modifier.width(6.dp))
            Text(tr("معاينة النص من المحرك", "Render text preview"))
        }
    }
}
