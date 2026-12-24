package com.videomix.android.ui.screens.editor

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.ColorFilterCatalog
import com.videomix.android.domain.EditorDraft
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlin.math.roundToInt

/**
 * Separated `ضبط` (Adjust) panel matching the exact 11 sliders in screenshots 225335..225345:
 * السطوع, التباين, التشبع, الحيوية, درجة الحرارة, تسليط الضوء, الظلال, اكتساب, غاما, رفع, درجة اللون.
 */
@Composable
fun AdjustPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit,
    onApplyToAll: () -> Unit = {}
) {
    val color = draft.color
    val accentCoral = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adjust_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("ضبط", "Adjust"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onDraftChange(draft.copy(color = ColorAdjustments())) },
                modifier = Modifier.testTag("adjust_reset_button")
            ) {
                Icon(
                    imageVector = VmIcons.Replay,
                    contentDescription = tr("إعادة ضبط", "Reset adjustments"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onApplyToAll,
                modifier = Modifier.testTag("adjust_apply_all_button")
            ) {
                Icon(
                    imageVector = VmIcons.Copy,
                    contentDescription = tr("تطبيق على الكل", "Apply to all"),
                    tint = accentCoral,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        VmValueSlider(
            label = tr("السطوع", "Brightness"),
            value = color.brightness.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.brightness * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(brightness = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("التباين", "Contrast"),
            value = (color.contrast - 1.0).toFloat(),
            valueRange = -1f..1f,
            valueText = "${((color.contrast - 1.0) * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(contrast = (1.0 + it).coerceIn(0.0, 2.0)))) }
        )
        VmValueSlider(
            label = tr("التشبع", "Saturation"),
            value = (color.saturation - 1.0).toFloat(),
            valueRange = -1f..1f,
            valueText = "${((color.saturation - 1.0) * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(saturation = (1.0 + it).coerceIn(0.0, 2.5)))) }
        )
        VmValueSlider(
            label = tr("الحيوية", "Vibrance"),
            value = color.vibrance.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.vibrance * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(vibrance = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("درجة الحرارة", "Temperature"),
            value = color.temperature.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.temperature * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(temperature = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("تسليط الضوء", "Highlights"),
            value = color.highlights.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.highlights * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(highlights = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("الظلال", "Shadows"),
            value = color.shadows.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.shadows * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(shadows = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("اكتساب", "Gain"),
            value = color.gain.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.gain * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(gain = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("غاما", "Gamma"),
            value = color.gamma.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.gamma * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(gamma = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("رفع", "Lift"),
            value = color.lift.toFloat(),
            valueRange = -1f..1f,
            valueText = "${(color.lift * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(lift = it.toDouble()))) }
        )
        VmValueSlider(
            label = tr("درجة اللون", "Hue"),
            value = color.hue.toFloat(),
            valueRange = -180f..180f,
            valueText = "${color.hue.roundToInt()}°",
            onValueChange = { onDraftChange(draft.copy(color = color.copy(hue = it.toDouble()))) }
        )
    }
}

/**
 * Separated `صبغة اللون` (Color Tint / Filter) browser matching screenshots 225321..225330:
 * - Top intensity slider (0..100, default 100)
 * - Header with Sort & Apply-to-All buttons
 * - 2-column category + preset grid across all 17 categories in ColorFilterCatalog
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorFilterPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit,
    onApplyToAll: () -> Unit = {}
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    val currentPreset = remember(draft.filterPresetId) { ColorFilterCatalog.findById(draft.filterPresetId) }
    var selectedCategoryId by remember(currentPreset.categoryId) { mutableStateOf(currentPreset.categoryId) }
    var sortAlpha by remember { mutableStateOf(false) }

    val selectedCategory = remember(selectedCategoryId) {
        ColorFilterCatalog.categories.firstOrNull { it.id == selectedCategoryId }
            ?: ColorFilterCatalog.categories.first()
    }
    val displayedPresets = remember(selectedCategory, sortAlpha, isArabic) {
        if (sortAlpha) selectedCategory.presets.sortedBy { if (isArabic) it.labelAr else it.labelEn }
        else selectedCategory.presets
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("color_filter_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        // Top intensity slider matching screenshot 225321..225330
        VmValueSlider(
            label = tr("شدة الفلتر", "Filter Intensity"),
            value = draft.filterIntensity.toFloat(),
            valueRange = 0f..1f,
            valueText = "${(draft.filterIntensity * 100).roundToInt()}",
            onValueChange = { onDraftChange(draft.copy(filterIntensity = it.toDouble())) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("صبغة اللون", "Color Filter"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { sortAlpha = !sortAlpha },
                modifier = Modifier.testTag("filter_sort_button")
            ) {
                Icon(
                    imageVector = VmIcons.Sort,
                    contentDescription = tr("ترتيب", "Sort"),
                    tint = if (sortAlpha) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onApplyToAll,
                modifier = Modifier.testTag("filter_apply_all_button")
            ) {
                Icon(
                    imageVector = VmIcons.Copy,
                    contentDescription = tr("تطبيق على الكل", "Apply to all"),
                    tint = accentCoral,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(ColorFilterCatalog.categories, key = { it.id }) { cat ->
                    val isSelected = cat.id == selectedCategory.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                else Color.Transparent
                            )
                            .clickable {
                                selectedCategoryId = cat.id
                                if (cat.id == "none") {
                                    onDraftChange(draft.copy(filterPresetId = "none"))
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("filter_cat_${cat.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(cat.previewStartHex), Color(cat.previewEndHex))
                                    )
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) cat.labelAr else cat.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxSize()
                    .padding(start = VmSpacing.xs, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                        maxItemsInEachRow = 2
                    ) {
                        displayedPresets.forEach { preset ->
                            val selected = draft.filterPresetId == preset.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 76.dp)
                                    .clickable {
                                        onDraftChange(
                                            draft.copy(
                                                filterPresetId = preset.id,
                                                filterIntensity = if (draft.filterIntensity <= 0.05) 1.0 else draft.filterIntensity
                                            )
                                        )
                                    }
                                    .testTag("filter_preset_${preset.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.18f)
                                        .clip(RoundedCornerShape(VmRadius.sm))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(preset.swatchStartHex), Color(preset.swatchEndHex))
                                            )
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) accentCoral else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(VmRadius.sm)
                                        )
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(5.dp)
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(accentCoral),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = VmIcons.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (isArabic) preset.labelAr else preset.labelEn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Separated `تناوب / انعكاس` (Rotate / Mirror) panel matching screenshot 225316:
 * Clean 4-icon horizontal bar: تدوير 90°, تدوير -90°, أفقي, عمودي.
 */
@Composable
fun RotateMirrorPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val clip = draft.selectedClip ?: return
    val updateClip: (com.videomix.android.domain.EditorClip) -> Unit = { next ->
        val updated = draft.clips.toMutableList()
        val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
        updated[idx] = next
        onDraftChange(draft.copy(clips = updated))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rotate_mirror_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
    ) {
        Text(
            text = tr("تناوب / انعكاس", "Rotate / Mirror"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            RotateMirrorTile(
                label = tr("تدوير 90°", "Rotate +90°"),
                icon = VmIcons.Rotate,
                active = clip.safeRotation == 90 || clip.safeRotation == 180,
                onClick = { updateClip(clip.copy(rotationDegrees = (clip.safeRotation + 90) % 360)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rotate_cw_90")
            )
            RotateMirrorTile(
                label = tr("تدوير -90°", "Rotate -90°"),
                icon = VmIcons.Replay,
                active = clip.safeRotation == 270,
                onClick = { updateClip(clip.copy(rotationDegrees = (clip.safeRotation + 270) % 360)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rotate_ccw_90")
            )
            RotateMirrorTile(
                label = tr("أفقي", "Mirror H"),
                icon = VmIcons.Flip,
                active = clip.flipHorizontal,
                onClick = { updateClip(clip.copy(flipHorizontal = !clip.flipHorizontal)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mirror_horizontal")
            )
            RotateMirrorTile(
                label = tr("عمودي", "Mirror V"),
                icon = VmIcons.Swap,
                active = clip.flipVertical,
                onClick = { updateClip(clip.copy(flipVertical = !clip.flipVertical)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mirror_vertical")
            )
        }
        Text(
            text = tr(
                "الزاوية الحالية: ${clip.safeRotation}° · انعكاس أفقي: ${if (clip.flipHorizontal) "مفعّل" else "إيقاف"} · انعكاس عمودي: ${if (clip.flipVertical) "مفعّل" else "إيقاف"}",
                "Angle: ${clip.safeRotation}° · Flip H: ${if (clip.flipHorizontal) "On" else "Off"} · Flip V: ${if (clip.flipVertical) "On" else "Off"}"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RotateMirrorTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentCoral = VideoMixTheme.colors.accentRose
    Column(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(
                if (active) accentCoral.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
            )
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) accentCoral else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(VmRadius.sm)
            )
            .clickable(onClick = onClick)
            .padding(vertical = VmSpacing.xs, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentCoral else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Separated `لمحة` (Vignette) panel with real GPU + preview radial vignette toggle and strength slider.
 */
@Composable
fun VignettePanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vignette_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("تفعيل اللمحة (Vignette)", "Enable Vignette"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = draft.vignetteEnabled,
                onCheckedChange = { onDraftChange(draft.copy(vignetteEnabled = it)) },
                modifier = Modifier.testTag("vignette_switch")
            )
        }
        if (draft.vignetteEnabled) {
            VmValueSlider(
                label = tr("شدة التعتيم حول الحواف", "Vignette Intensity"),
                value = draft.vignetteIntensity,
                valueRange = 0.1f..1.0f,
                valueText = "${(draft.vignetteIntensity * 100).roundToInt()}%",
                onValueChange = { onDraftChange(draft.copy(vignetteIntensity = it)) }
            )
        } else {
            Text(
                text = tr("تعتيم ناعم حول حواف الإطار لإبراز المنتصف بشكل سينمائي.", "Adds soft dark edges around the frame to highlight the center."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
