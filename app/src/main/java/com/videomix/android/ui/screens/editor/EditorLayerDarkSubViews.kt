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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.FontManager
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.DrawingShape
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EqPreset
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.ReverbPreset
import com.videomix.android.domain.TextAlignMode
import com.videomix.android.domain.VoiceEffect
import com.videomix.android.domain.AudioEqSettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmTextField
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

private val DarkStickerKeys = listOf("heart", "sparkle", "bolt", "crown", "flame", "arrow", "badge")

/**
 * Local stylization presets wired directly to real layer effects (no fake cloud calls).
 */
private data class LocalStylePreset(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val effect: EditorEffect?,
    val intensity: Float,
    val glow: Boolean = false,
    val glowColorHex: Long = 0xFF8B5CF6L,
    val border: Boolean = false
)

private val LocalStylePresets = listOf(
    LocalStylePreset("none", "أصلي", "Original", null, 0f),
    LocalStylePreset("neon_glow", "نيون متوهج", "Neon Glow", EditorEffect.GLOW, 0.72f, glow = true, glowColorHex = 0xFF22D3EEL),
    LocalStylePreset("retro_vhs", "ريترو VHS", "Retro VHS", EditorEffect.VHS, 0.65f),
    LocalStylePreset("cinema_grain", "سينما فيلم", "Cinema Grain", EditorEffect.FILM_GRAIN, 0.55f),
    LocalStylePreset("comic_edge", "حدود بارزة", "Comic Edge", EditorEffect.OUTLINE, 0.7f, border = true),
    LocalStylePreset("soft_dream", "حالم ناعم", "Soft Dream", EditorEffect.BLUR, 0.25f, glow = true, glowColorHex = 0xFFFFB4A2L),
    LocalStylePreset("vignette_mood", "تظليل درامي", "Dramatic", EditorEffect.VIGNETTE, 0.68f),
    LocalStylePreset("pixel_art", "بكسل آرت", "Pixel Art", EditorEffect.PIXELATE, 0.45f)
)

@Composable
fun DarkLayerPropertiesSubView(
    draft: EditorDraft,
    layer: EditorLayer,
    importedFonts: List<ImportedFontRecord>,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    canUndoStroke: Boolean,
    canRedoStroke: Boolean,
    activeDrawingShape: DrawingShape,
    onUpdateLayer: (EditorLayer) -> Unit,
    onOpenFontLibraryForLayer: (EditorLayer) -> Unit,
    onImportAnimatedSticker: () -> Unit,
    onToggleDrawingMode: (Boolean) -> Unit,
    onChangeBrushStyle: (BrushStyle) -> Unit,
    onChangeBrushColor: (Long) -> Unit,
    onChangeBrushSize: (Float) -> Unit,
    onChangeBrushOpacity: (Float) -> Unit,
    onChangeEraser: (Boolean) -> Unit,
    onChangeDrawingShape: (DrawingShape) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onClearStrokes: () -> Unit
) {
    val isArabic = LocalIsArabic.current
    val context = LocalContext.current
    val totalDurMs = draft.outputDurationMs.coerceAtLeast(1000L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (layer.type) {
            LayerType.TEXT -> {
                val resolvedFont = remember(layer.fontRef, importedFonts) {
                    FontManager.resolve(context, layer.fontRef, importedFonts)
                }
                VmTextField(
                    value = layer.text,
                    onValueChange = { onUpdateLayer(layer.copy(text = it)) },
                    label = tr("نص الطبقة", "Layer Text"),
                    leadingIcon = VmIcons.Text
                )
                DarkInspectorRow(
                    label = tr("الخط: ${resolvedFont.displayName}", "Font: ${resolvedFont.displayName}"),
                    icon = VmIcons.Font,
                    onClick = { onOpenFontLibraryForLayer(layer) }
                )
                ColorSwatchRow(
                    selectedHex = layer.textColorHex,
                    onSelect = { onUpdateLayer(layer.copy(textColorHex = it)) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TextAlignMode.entries) { mode ->
                        DarkPillChip(
                            label = mode.localizedLabel(isArabic),
                            selected = layer.textAlign == mode,
                            onClick = { onUpdateLayer(layer.copy(textAlign = mode)) }
                        )
                    }
                }
                DarkSliderRow(
                    label = tr("تباعد الحروف", "Letter Spacing"),
                    value = layer.letterSpacing,
                    valueRange = 0f..0.3f,
                    valueText = String.format(Locale.US, "%.2f", layer.letterSpacing),
                    onValueChange = { onUpdateLayer(layer.copy(letterSpacing = it)) }
                )
                DarkSliderRow(
                    label = tr("تباعد الأسطر", "Line Spacing"),
                    value = layer.lineSpacing,
                    valueRange = 0.8f..2.2f,
                    valueText = String.format(Locale.US, "%.2f×", layer.lineSpacing),
                    onValueChange = { onUpdateLayer(layer.copy(lineSpacing = it)) }
                )
            }

            LayerType.LINE -> {
                DarkSliderRow(
                    label = tr("طول الخط", "Line Length"),
                    value = layer.lineLength,
                    valueRange = 0.1f..1.0f,
                    valueText = "${(layer.lineLength * 100).toInt()}%",
                    onValueChange = { onUpdateLayer(layer.copy(lineLength = it)) }
                )
                DarkSliderRow(
                    label = tr("سماكة الخط", "Line Thickness"),
                    value = layer.lineThickness,
                    valueRange = 2f..28f,
                    valueText = "${layer.lineThickness.toInt()} px",
                    onValueChange = { onUpdateLayer(layer.copy(lineThickness = it)) }
                )
                DarkInspectorRow(
                    label = tr("خط متقطع", "Dashed Line"),
                    icon = VmIcons.Line,
                    checked = layer.lineDashed,
                    onCheckedChange = { onUpdateLayer(layer.copy(lineDashed = it)) },
                    onClick = { onUpdateLayer(layer.copy(lineDashed = !layer.lineDashed)) }
                )
                ColorSwatchRow(
                    selectedHex = layer.lineColorHex,
                    onSelect = { onUpdateLayer(layer.copy(lineColorHex = it)) }
                )
            }

            LayerType.STICKER -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DarkStickerKeys) { key ->
                        DarkPillChip(
                            label = key.replaceFirstChar { it.uppercase() },
                            selected = layer.animatedStickerType == AnimatedStickerType.VECTOR && layer.stickerKey == key,
                            onClick = {
                                onUpdateLayer(
                                    layer.copy(
                                        stickerKey = key,
                                        animatedStickerType = AnimatedStickerType.VECTOR,
                                        animatedStickerUri = null
                                    )
                                )
                            }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AnimatedStickerStore.bundledLottieStickers, key = { it.id }) { bundled ->
                        val bundledUri = AnimatedStickerStore.assetUriFor(bundled)
                        DarkPillChip(
                            label = if (isArabic) bundled.labelAr else bundled.labelEn,
                            selected = layer.animatedStickerType == AnimatedStickerType.LOTTIE && layer.animatedStickerUri == bundledUri,
                            onClick = {
                                onUpdateLayer(
                                    layer.copy(
                                        animatedStickerType = AnimatedStickerType.LOTTIE,
                                        animatedStickerUri = bundledUri
                                    )
                                )
                            }
                        )
                    }
                }
                VmButton(
                    label = tr("استيراد GIF أو Lottie", "Import GIF / Lottie"),
                    icon = VmIcons.Upload,
                    variant = VmButtonVariant.Secondary,
                    compact = true,
                    onClick = onImportAnimatedSticker,
                    modifier = Modifier.fillMaxWidth()
                )
                if (layer.animatedStickerType != AnimatedStickerType.VECTOR && !layer.animatedStickerUri.isNullOrBlank()) {
                    DarkInspectorRow(
                        label = tr("تكرار الحركة", "Loop Animation"),
                        icon = VmIcons.Replay,
                        checked = layer.animatedStickerLoop,
                        onCheckedChange = { onUpdateLayer(layer.copy(animatedStickerLoop = it)) },
                        onClick = { onUpdateLayer(layer.copy(animatedStickerLoop = !layer.animatedStickerLoop)) }
                    )
                    DarkSliderRow(
                        label = tr("سرعة الملصق", "Sticker Speed"),
                        value = layer.animatedStickerSpeed,
                        valueRange = 0.25f..3.0f,
                        valueText = String.format(Locale.US, "%.2f×", layer.animatedStickerSpeed),
                        onValueChange = { onUpdateLayer(layer.copy(animatedStickerSpeed = it)) }
                    )
                }
            }

            LayerType.DRAWING -> {
                DrawingPanelContent(
                    draft = draft,
                    drawingModeActive = drawingModeActive,
                    activeBrushStyle = activeBrushStyle,
                    activeBrushColorHex = activeBrushColorHex,
                    activeBrushSize = activeBrushSize,
                    activeBrushOpacity = activeBrushOpacity,
                    activeEraser = activeEraser,
                    canUndoStroke = canUndoStroke,
                    canRedoStroke = canRedoStroke,
                    onAddDrawingLayer = {},
                    onToggleDrawingMode = onToggleDrawingMode,
                    onChangeBrushStyle = onChangeBrushStyle,
                    onChangeBrushColor = onChangeBrushColor,
                    onChangeBrushSize = onChangeBrushSize,
                    onChangeBrushOpacity = onChangeBrushOpacity,
                    onChangeEraser = onChangeEraser,
                    onUndoStroke = onUndoStroke,
                    onRedoStroke = onRedoStroke,
                    onClearStrokes = onClearStrokes,
                    onUpdateLayer = onUpdateLayer,
                    activeDrawingShape = activeDrawingShape,
                    onChangeDrawingShape = onChangeDrawingShape
                )
            }

            LayerType.VIDEO -> {
                val srcDur = layer.sourceDurationMs.coerceAtLeast(
                    layer.sourceEndMs.coerceAtLeast(layer.endMs - layer.startMs)
                ).coerceAtLeast(500L)
                val safeEnd = if (layer.sourceEndMs > layer.sourceStartMs) {
                    layer.sourceEndMs.coerceAtMost(srcDur)
                } else srcDur
                DarkSliderRow(
                    label = tr("بداية القص من المصدر", "Source Trim Start"),
                    value = layer.sourceStartMs.coerceIn(0L, (srcDur - 200L).coerceAtLeast(0L)).toFloat(),
                    valueRange = 0f..(srcDur - 200L).coerceAtLeast(200L).toFloat(),
                    valueText = formatDuration(layer.sourceStartMs),
                    onValueChange = { next ->
                        val st = next.toLong().coerceIn(0L, (safeEnd - 200L).coerceAtLeast(0L))
                        onUpdateLayer(layer.copy(sourceStartMs = st, sourceEndMs = safeEnd, sourceDurationMs = srcDur))
                    }
                )
                DarkSliderRow(
                    label = tr("نهاية القص من المصدر", "Source Trim End"),
                    value = safeEnd.toFloat(),
                    valueRange = (layer.sourceStartMs + 200L).coerceAtMost(srcDur).toFloat()..srcDur.toFloat(),
                    valueText = formatDuration(safeEnd),
                    onValueChange = { next ->
                        val en = next.toLong().coerceIn(layer.sourceStartMs + 200L, srcDur)
                        onUpdateLayer(layer.copy(sourceEndMs = en, sourceDurationMs = srcDur))
                    }
                )
            }

            LayerType.IMAGE -> {
                Text(
                    text = tr(
                        "اسحب الصورة أو استخدم مقابض التحجيم والتدوير مباشرة على المعاينة.",
                        "Drag this image or use the corner resize/rotate handles directly on preview."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkInspectorPalette.TextSecondary
                )
            }

            LayerType.EFFECT -> Unit
        }

        HorizontalDivider(color = DarkInspectorPalette.Divider)
        DarkSectionHeader(tr("توقيت الطبقة", "Layer Timing"))
        DarkSliderRow(
            label = tr("البداية", "Start"),
            value = layer.startMs.toFloat(),
            valueRange = 0f..(totalDurMs - 200L).coerceAtLeast(200L).toFloat(),
            valueText = formatDuration(layer.startMs),
            onValueChange = { next ->
                val st = next.toLong().coerceIn(0L, (totalDurMs - 200L).coerceAtLeast(0L))
                val en = layer.endMs.coerceAtLeast(st + 200L).coerceAtMost(totalDurMs)
                onUpdateLayer(layer.copy(startMs = st, endMs = en))
            }
        )
        DarkSliderRow(
            label = tr("النهاية", "End"),
            value = layer.endMs.coerceAtMost(totalDurMs).toFloat(),
            valueRange = (layer.startMs + 200L).coerceAtMost(totalDurMs).toFloat()..totalDurMs.toFloat(),
            valueText = formatDuration(layer.endMs.coerceAtMost(totalDurMs)),
            onValueChange = { next ->
                val en = next.toLong().coerceIn(layer.startMs + 200L, totalDurMs)
                onUpdateLayer(layer.copy(endMs = en))
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarkSplitScreenView(
    layer: EditorLayer,
    onUpdateLayer: (EditorLayer) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tr("اختر موضع وتقسيم الطبقة داخل الإطار.", "Choose a split-screen placement preset."),
            style = MaterialTheme.typography.bodySmall,
            color = DarkInspectorPalette.TextSecondary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 3
        ) {
            DarkSplitScreenPresets.forEach { preset ->
                val isMatch = kotlin.math.abs(layer.x - preset.x) < 0.04f &&
                    kotlin.math.abs(layer.y - preset.y) < 0.04f &&
                    kotlin.math.abs(layer.scale - preset.scale) < 0.05f
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(if (isMatch) DarkInspectorPalette.AccentSoft else DarkInspectorPalette.Surface)
                        .border(
                            width = if (isMatch) 1.5.dp else 1.dp,
                            color = if (isMatch) DarkInspectorPalette.Accent else DarkInspectorPalette.Divider,
                            shape = RoundedCornerShape(VmRadius.sm)
                        )
                        .clickable { onUpdateLayer(applySplitScreenPreset(layer, preset)) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = VmIcons.AspectRatio,
                        contentDescription = null,
                        tint = if (isMatch) DarkInspectorPalette.Accent else DarkInspectorPalette.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isArabic) preset.labelAr else preset.labelEn,
                        fontSize = 10.sp,
                        fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                        color = DarkInspectorPalette.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarkAiStyleView(
    layer: EditorLayer,
    onUpdateLayer: (EditorLayer) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tr(
                "أنماط فنية فورية تعمل محليًا على الجهاز (تأثيرات + توهج + حدود).",
                "Instant on-device artistic styles powered by real layer effects, glow, and outlines."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = DarkInspectorPalette.TextSecondary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2
        ) {
            LocalStylePresets.forEach { preset ->
                val isCurrent = layer.style.visualEffect == preset.effect &&
                    layer.style.glowEnabled == preset.glow &&
                    layer.style.borderEnabled == preset.border
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(if (isCurrent) DarkInspectorPalette.AccentSoft else DarkInspectorPalette.Surface)
                        .border(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) DarkInspectorPalette.Accent else DarkInspectorPalette.Divider,
                            shape = RoundedCornerShape(VmRadius.sm)
                        )
                        .clickable {
                            onUpdateLayer(
                                layer.copy(
                                    style = layer.style.copy(
                                        visualEffect = preset.effect,
                                        effectIntensity = if (preset.effect != null) preset.intensity else layer.style.effectIntensity,
                                        glowEnabled = preset.glow,
                                        glowColorHex = preset.glowColorHex,
                                        borderEnabled = preset.border
                                    )
                                )
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) preset.labelAr else preset.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) DarkInspectorPalette.Accent else DarkInspectorPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DarkTransformSubView(
    layer: EditorLayer,
    onUpdateLayer: (EditorLayer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        DarkInspectorRow(
            label = tr("قلب أفقي", "Flip Horizontal"),
            icon = VmIcons.Flip,
            checked = layer.flipHorizontal,
            onCheckedChange = { onUpdateLayer(layer.copy(flipHorizontal = it)) },
            onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) }
        )
        DarkInspectorRow(
            label = tr("قلب رأسي", "Flip Vertical"),
            icon = VmIcons.Rotate,
            checked = layer.flipVertical,
            onCheckedChange = { onUpdateLayer(layer.copy(flipVertical = it)) },
            onClick = { onUpdateLayer(layer.copy(flipVertical = !layer.flipVertical)) }
        )
        DarkSliderRow(
            label = tr("أفقي (X)", "Position X"),
            value = layer.x,
            valueRange = 0.05f..0.95f,
            valueText = "${(layer.x * 100).toInt()}%",
            onValueChange = { onUpdateLayer(layer.copy(x = it)) }
        )
        DarkSliderRow(
            label = tr("رأسي (Y)", "Position Y"),
            value = layer.y,
            valueRange = 0.05f..0.95f,
            valueText = "${(layer.y * 100).toInt()}%",
            onValueChange = { onUpdateLayer(layer.copy(y = it)) }
        )
        DarkSliderRow(
            label = tr("الحجم (Scale)", "Scale"),
            value = layer.scale,
            valueRange = 0.25f..3.5f,
            valueText = String.format(Locale.US, "%.2f×", layer.scale),
            onValueChange = { onUpdateLayer(layer.copy(scale = it)) }
        )
        DarkSliderRow(
            label = tr("التدوير", "Rotation"),
            value = layer.rotation,
            valueRange = -180f..180f,
            valueText = "${layer.rotation.toInt()}°",
            onValueChange = { onUpdateLayer(layer.copy(rotation = it)) }
        )
        DarkSliderRow(
            label = tr("الشفافية (Alpha)", "Opacity"),
            value = layer.opacity,
            valueRange = 0.05f..1f,
            valueText = "${(layer.opacity * 100).toInt()}%",
            onValueChange = { onUpdateLayer(layer.copy(opacity = it)) }
        )
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            VmButton(
                label = tr("إعادة ضبط التحويل", "Reset Transform"),
                icon = VmIcons.Replay,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    onUpdateLayer(
                        layer.copy(
                            x = 0.5f, y = 0.5f, scale = 1f, rotation = 0f,
                            flipHorizontal = false, flipVertical = false
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DarkLayerAudioView(
    draft: EditorDraft,
    layer: EditorLayer,
    mode: String, // "mixer" | "eq" | "reverb" | "voice"
    onDraftChange: (EditorDraft) -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val clip = draft.selectedClip
    val audio = clip?.audioSettings ?: ClipAudioSettings()
    val updateClipAudio: (ClipAudioSettings) -> Unit = { next ->
        if (clip != null) {
            val nextClips = draft.clips.mapIndexed { i, c ->
                if (i == draft.selectedClipIndex) c.copy(audioSettings = next) else c
            }
            onDraftChange(draft.copy(clips = nextClips))
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (layer.type == LayerType.VIDEO) {
            DarkInspectorRow(
                label = tr("كتم صوت الطبقة", "Mute Layer Audio"),
                icon = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                checked = layer.muteVideoAudio,
                onCheckedChange = { onUpdateLayer(layer.copy(muteVideoAudio = it)) },
                onClick = { onUpdateLayer(layer.copy(muteVideoAudio = !layer.muteVideoAudio)) }
            )
        }
        when (mode) {
            "mixer" -> {
                DarkSliderRow(
                    label = tr("مستوى الصوت الأساسي", "Project Clip Volume"),
                    value = audio.volume,
                    valueRange = 0f..2f,
                    valueText = "${(audio.volume * 100).toInt()}%",
                    onValueChange = { updateClipAudio(audio.copy(volume = it)) }
                )
                DarkSliderRow(
                    label = tr("القناة اليسرى (L)", "Left Channel"),
                    value = audio.leftVolume,
                    valueRange = 0f..1f,
                    valueText = "${(audio.leftVolume * 100).toInt()}%",
                    onValueChange = { updateClipAudio(audio.copy(leftVolume = it)) }
                )
                DarkSliderRow(
                    label = tr("القناة اليمنى (R)", "Right Channel"),
                    value = audio.rightVolume,
                    valueRange = 0f..1f,
                    valueText = "${(audio.rightVolume * 100).toInt()}%",
                    onValueChange = { updateClipAudio(audio.copy(rightVolume = it)) }
                )
                DarkInspectorRow(
                    label = tr("رفع تلقائي للصوت", "Auto Volume"),
                    icon = VmIcons.AudioWave,
                    checked = audio.autoVolume,
                    onCheckedChange = { updateClipAudio(audio.copy(autoVolume = it)) },
                    onClick = { updateClipAudio(audio.copy(autoVolume = !audio.autoVolume)) }
                )
            }
            "eq" -> {
                EqPreset.entries.forEach { preset ->
                    DarkRadioOptionRow(
                        label = preset.localizedLabel(isArabic),
                        selected = audio.eqPreset == preset,
                        onClick = {
                            updateClipAudio(
                                audio.copy(
                                    eqPreset = preset,
                                    eq = AudioEqSettings.fromPreset(preset)
                                )
                            )
                        }
                    )
                }
            }
            "reverb" -> {
                ReverbPreset.entries.forEach { preset ->
                    DarkRadioOptionRow(
                        label = preset.localizedLabel(isArabic),
                        selected = audio.reverbPreset == preset,
                        onClick = { updateClipAudio(audio.copy(reverbPreset = preset)) }
                    )
                }
            }
            "voice" -> {
                VoiceEffect.entries.forEach { fx ->
                    DarkRadioOptionRow(
                        label = fx.localizedLabel(isArabic),
                        selected = audio.voiceEffect == fx,
                        onClick = { updateClipAudio(audio.copy(voiceEffect = fx)) }
                    )
                }
            }
            "denoise" -> {
                NoiseReductionMode.entries.forEach { nm ->
                    DarkRadioOptionRow(
                        label = nm.localizedLabel(isArabic),
                        selected = audio.noiseReductionMode == nm,
                        onClick = { updateClipAudio(audio.copy(noiseReductionMode = nm)) }
                    )
                }
            }
        }
    }
}

@Composable
fun DarkLayerInfoView(
    layer: EditorLayer
) {
    val isArabic = LocalIsArabic.current
    val rows = listOf(
        tr("الاسم", "Name") to layer.name,
        tr("النوع", "Type") to layer.type.localizedLabel(isArabic),
        tr("البداية", "Start") to formatDuration(layer.startMs),
        tr("النهاية", "End") to formatDuration(layer.endMs),
        tr("المدة", "Duration") to formatDuration((layer.endMs - layer.startMs).coerceAtLeast(0L)),
        tr("الموضع", "Position") to "${(layer.x * 100).toInt()}%, ${(layer.y * 100).toInt()}%",
        tr("الحجم", "Scale") to String.format(Locale.US, "%.2f×", layer.scale),
        tr("التدوير", "Rotation") to "${layer.rotation.toInt()}°",
        tr("الشفافية", "Opacity") to "${(layer.opacity * 100).toInt()}%",
        tr("الترتيب (Z)", "Layer Order") to "${layer.zIndex}",
        tr("الإطارات المفتاحية", "Keyframes") to "${layer.keyframes.size}"
    )
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        rows.forEach { (k, v) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = DarkInspectorPalette.TextSecondary)
                Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = DarkInspectorPalette.TextPrimary)
            }
            HorizontalDivider(color = DarkInspectorPalette.DividerSubtle)
        }
    }
}

@Composable
fun DarkPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(VmRadius.pill))
            .background(if (selected) DarkInspectorPalette.AccentSoft else DarkInspectorPalette.Surface)
            .border(
                width = 1.dp,
                color = if (selected) DarkInspectorPalette.Accent else DarkInspectorPalette.Divider,
                shape = RoundedCornerShape(VmRadius.pill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DarkInspectorPalette.Accent else DarkInspectorPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
