package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.FontManager
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.TextAlignMode
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmTextField
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

private enum class LayerSubTab { PROPERTIES, EFFECTS, ANIMATION }

private val StickerKeys = listOf("star", "heart", "sparkle", "bolt", "crown", "flame", "arrow", "badge")

@Composable
fun EditorLayersPanel(
    draft: EditorDraft,
    importedFonts: List<ImportedFontRecord>,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    canUndoStroke: Boolean,
    canRedoStroke: Boolean,
    onOpenAddLayer: () -> Unit,
    onSelectLayer: (String?) -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    onDuplicateLayer: (EditorLayer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onMoveLayerZOrder: (String, delta: Int) -> Unit,
    onOpenFontLibraryForLayer: (EditorLayer) -> Unit,
    onToggleDrawingMode: (Boolean) -> Unit,
    onChangeBrushStyle: (BrushStyle) -> Unit,
    onChangeBrushColor: (Long) -> Unit,
    onChangeBrushSize: (Float) -> Unit,
    onChangeBrushOpacity: (Float) -> Unit,
    onChangeEraser: (Boolean) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onImportAnimatedSticker: () -> Unit = {},
    onOpenChromaForLayer: () -> Unit = {}
) {
    val isArabic = LocalIsArabic.current
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(LayerSubTab.PROPERTIES) }
    val sortedLayers = remember(draft.layers) { draft.layers.sortedByDescending { it.zIndex } }
    val selected = draft.selectedLayer ?: sortedLayers.firstOrNull()
    val totalDurMs = draft.outputDurationMs.coerceAtLeast(1000L)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("إدارة الطبقات (${draft.layers.size})", "Layers (${draft.layers.size})"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            VmButton(
                label = tr("إضافة طبقة", "Add Layer"),
                icon = VmIcons.Add,
                compact = true,
                onClick = onOpenAddLayer,
                modifier = Modifier.testTag("panel_add_layer_button")
            )
        }

        if (sortedLayers.isEmpty()) {
            VmStatusBanner(
                text = tr(
                    "لا توجد طبقات إضافية بعد. اضغط «إضافة طبقة» لإضافة خط أو صورة أو تأثير أو رسم حر أو ملصق أو نص.",
                    "No extra layers yet. Tap Add Layer to add a line, image, effect, drawing, sticker, or text layer."
                ),
                tone = VmStatusTone.Info
            )
        } else {
            // Layer Selector Strip (top-most first)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                items(sortedLayers, key = { it.id }) { layer ->
                    val isSel = selected?.id == layer.id
                    val icon = when (layer.type) {
                        LayerType.TEXT -> VmIcons.Text
                        LayerType.IMAGE -> VmIcons.Image
                        LayerType.VIDEO -> VmIcons.VideoLibrary
                        LayerType.STICKER -> VmIcons.forSticker(layer.stickerKey)
                        LayerType.LINE -> VmIcons.Line
                        LayerType.DRAWING -> VmIcons.Brush
                        LayerType.EFFECT -> VmIcons.MagicFx
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(
                                if (isSel) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(VmRadius.sm)
                            )
                            .clickable { onSelectLayer(layer.id) }
                            .padding(horizontal = VmSpacing.sm, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = layer.name,
                            tint = if (layer.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = layer.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (layer.locked) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(VmIcons.Lock, contentDescription = null, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }

            if (selected != null) {
                // Quick Layer Action Bar (Z-order, Visibility, Lock, Duplicate, Delete)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { onMoveLayerZOrder(selected.id, +1) }) {
                        Icon(VmIcons.MoveUp, contentDescription = tr("للأمام", "Bring Forward"))
                    }
                    IconButton(onClick = { onMoveLayerZOrder(selected.id, -1) }) {
                        Icon(VmIcons.MoveDown, contentDescription = tr("للخلف", "Send Backward"))
                    }
                    IconButton(onClick = { onUpdateLayer(selected.copy(visible = !selected.visible)) }) {
                        Icon(
                            imageVector = if (selected.visible) VmIcons.Visible else VmIcons.Hidden,
                            contentDescription = tr("إظهار/إخفاء", "Show/Hide")
                        )
                    }
                    IconButton(onClick = { onUpdateLayer(selected.copy(locked = !selected.locked)) }) {
                        Icon(
                            imageVector = if (selected.locked) VmIcons.Lock else VmIcons.Unlock,
                            contentDescription = tr("قفل/فتح", "Lock/Unlock")
                        )
                    }
                    IconButton(onClick = { onDuplicateLayer(selected) }) {
                        Icon(VmIcons.Copy, contentDescription = tr("تكرار الطبقة", "Duplicate Layer"))
                    }
                    IconButton(onClick = { onDeleteLayer(selected.id) }) {
                        Icon(
                            VmIcons.Delete,
                            contentDescription = tr("حذف", "Delete"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Sub-tabs: Properties / Effects / Animation
                Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                    VmChip(
                        label = tr("الخصائص", "Properties"),
                        selected = subTab == LayerSubTab.PROPERTIES,
                        onClick = { subTab = LayerSubTab.PROPERTIES }
                    )
                    VmChip(
                        label = tr("التأثيرات", "Effects"),
                        selected = subTab == LayerSubTab.EFFECTS,
                        onClick = { subTab = LayerSubTab.EFFECTS }
                    )
                    VmChip(
                        label = tr("الحركة", "Animation"),
                        selected = subTab == LayerSubTab.ANIMATION,
                        onClick = { subTab = LayerSubTab.ANIMATION }
                    )
                }

                when (subTab) {
                    LayerSubTab.EFFECTS -> LayerEffectsControls(
                        layer = selected,
                        onUpdate = onUpdateLayer
                    )
                    LayerSubTab.ANIMATION -> LayerAnimationsControls(
                        layer = selected,
                        onUpdate = onUpdateLayer
                    )
                    LayerSubTab.PROPERTIES -> {
                        // Type-specific controls
                        when (selected.type) {
                            LayerType.TEXT -> {
                                val resolvedFont = remember(selected.fontRef, importedFonts) {
                                    FontManager.resolve(context, selected.fontRef, importedFonts)
                                }
                                VmTextField(
                                    value = selected.text,
                                    onValueChange = { onUpdateLayer(selected.copy(text = it)) },
                                    label = tr("نص الطبقة", "Layer Text"),
                                    leadingIcon = VmIcons.Text
                                )
                                if (resolvedFont.isMissingFallback) {
                                    VmStatusBanner(
                                        text = tr(
                                            "الخط المحلي المستخدم غير موجود. تم استخدام خط بديل.",
                                            "Selected local font is missing. Fallback active."
                                        ),
                                        tone = VmStatusTone.Warning
                                    )
                                }
                                VmButton(
                                    label = tr("الخط: ${resolvedFont.displayName}", "Font: ${resolvedFont.displayName}"),
                                    icon = VmIcons.Font,
                                    variant = VmButtonVariant.Secondary,
                                    onClick = { onOpenFontLibraryForLayer(selected) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ColorSwatchRow(
                                    selectedHex = selected.textColorHex,
                                    onSelect = { onUpdateLayer(selected.copy(textColorHex = it)) }
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    items(TextAlignMode.entries) { mode ->
                                        VmChip(
                                            label = mode.localizedLabel(isArabic),
                                            selected = selected.textAlign == mode,
                                            onClick = { onUpdateLayer(selected.copy(textAlign = mode)) }
                                        )
                                    }
                                }
                                VmValueSlider(
                                    label = tr("تباعد الحروف", "Letter Spacing"),
                                    value = selected.letterSpacing,
                                    valueText = String.format(Locale.US, "%.2f", selected.letterSpacing),
                                    valueRange = 0f..0.3f,
                                    onValueChange = { onUpdateLayer(selected.copy(letterSpacing = it)) }
                                )
                                VmValueSlider(
                                    label = tr("تباعد الأسطر", "Line Spacing"),
                                    value = selected.lineSpacing,
                                    valueText = String.format(Locale.US, "%.2f×", selected.lineSpacing),
                                    valueRange = 0.8f..2.2f,
                                    onValueChange = { onUpdateLayer(selected.copy(lineSpacing = it)) }
                                )
                            }

                            LayerType.LINE -> {
                                VmValueSlider(
                                    label = tr("طول الخط", "Line Length"),
                                    value = selected.lineLength,
                                    valueText = "${(selected.lineLength * 100).toInt()}%",
                                    valueRange = 0.1f..1.0f,
                                    onValueChange = { onUpdateLayer(selected.copy(lineLength = it)) }
                                )
                                VmValueSlider(
                                    label = tr("سماكة الخط", "Line Thickness"),
                                    value = selected.lineThickness,
                                    valueText = "${selected.lineThickness.toInt()} px",
                                    valueRange = 2f..28f,
                                    onValueChange = { onUpdateLayer(selected.copy(lineThickness = it)) }
                                )
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("خط متقطع (Dashed)", "Dashed Line"), modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = selected.lineDashed,
                                        onCheckedChange = { onUpdateLayer(selected.copy(lineDashed = it)) }
                                    )
                                }
                                ColorSwatchRow(
                                    selectedHex = selected.lineColorHex,
                                    onSelect = { onUpdateLayer(selected.copy(lineColorHex = it)) }
                                )
                            }

                            LayerType.STICKER -> {
                                Text(
                                    text = tr("ملصقات متجهية ثابتة", "Vector Stickers"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    items(StickerKeys) { key ->
                                        VmChip(
                                            label = key.replaceFirstChar { it.uppercase() },
                                            selected = selected.animatedStickerType == AnimatedStickerType.VECTOR && selected.stickerKey == key,
                                            icon = VmIcons.forSticker(key),
                                            onClick = {
                                                onUpdateLayer(
                                                    selected.copy(
                                                        stickerKey = key,
                                                        animatedStickerType = AnimatedStickerType.VECTOR,
                                                        animatedStickerUri = null
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = tr("ملصقات Lottie متحركة مدمجة", "Bundled Animated Lottie"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    items(AnimatedStickerStore.bundledLottieStickers, key = { it.id }) { bundled ->
                                        val bundledUri = AnimatedStickerStore.assetUriFor(bundled)
                                        VmChip(
                                            label = if (isArabic) bundled.labelAr else bundled.labelEn,
                                            selected = selected.animatedStickerType == AnimatedStickerType.LOTTIE && selected.animatedStickerUri == bundledUri,
                                            icon = VmIcons.Sparkle,
                                            onClick = {
                                                onUpdateLayer(
                                                    selected.copy(
                                                        animatedStickerType = AnimatedStickerType.LOTTIE,
                                                        animatedStickerUri = bundledUri
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                                VmButton(
                                    label = tr("استيراد GIF أو Lottie (.json / .lottie)", "Import GIF / Lottie (.json / .lottie)"),
                                    icon = VmIcons.Upload,
                                    variant = VmButtonVariant.Secondary,
                                    compact = true,
                                    onClick = onImportAnimatedSticker,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("import_animated_sticker_button")
                                )
                                if (selected.animatedStickerType != AnimatedStickerType.VECTOR && !selected.animatedStickerUri.isNullOrBlank()) {
                                    VmStatusBanner(
                                        text = tr(
                                            "نشط: ${selected.animatedStickerType.localizedLabel(isArabic)} — متزامن مع الخط الزمني في المعاينة والتصدير.",
                                            "Active: ${selected.animatedStickerType.localizedLabel(isArabic)} — timeline-synced in preview & export."
                                        ),
                                        tone = VmStatusTone.Success
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            tr("تكرار الحركة تلقائيًا (Loop)", "Loop animation"),
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Switch(
                                            checked = selected.animatedStickerLoop,
                                            onCheckedChange = {
                                                onUpdateLayer(selected.copy(animatedStickerLoop = it))
                                            }
                                        )
                                    }
                                    VmValueSlider(
                                        label = tr("سرعة حركة الملصق", "Animation Speed"),
                                        value = selected.animatedStickerSpeed,
                                        valueText = String.format(Locale.US, "%.2f×", selected.animatedStickerSpeed),
                                        valueRange = 0.25f..3.0f,
                                        onValueChange = {
                                            onUpdateLayer(selected.copy(animatedStickerSpeed = it))
                                        }
                                    )
                                }
                            }

                            LayerType.DRAWING -> {
                                VmButton(
                                    label = if (drawingModeActive) {
                                        tr("إنهاء الرسم على الفيديو", "Done Drawing")
                                    } else {
                                        tr("بدء الرسم على الفيديو", "Draw on Preview")
                                    },
                                    icon = if (drawingModeActive) VmIcons.Check else VmIcons.Brush,
                                    onClick = { onToggleDrawingMode(!drawingModeActive) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("toggle_drawing_mode_button")
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    items(BrushStyle.entries) { style ->
                                        VmChip(
                                            label = style.localizedLabel(isArabic),
                                            selected = !activeEraser && activeBrushStyle == style,
                                            onClick = {
                                                onChangeEraser(false)
                                                onChangeBrushStyle(style)
                                            }
                                        )
                                    }
                                    item {
                                        VmChip(
                                            label = tr("ممحاة", "Eraser"),
                                            selected = activeEraser,
                                            icon = VmIcons.Eraser,
                                            onClick = { onChangeEraser(!activeEraser) }
                                        )
                                    }
                                }
                                VmValueSlider(
                                    label = tr("حجم الفرشاة", "Brush Size"),
                                    value = activeBrushSize,
                                    valueText = "${(activeBrushSize * 1000).toInt()}",
                                    valueRange = 0.004f..0.045f,
                                    onValueChange = onChangeBrushSize
                                )
                                VmValueSlider(
                                    label = tr("شفافية الفرشاة", "Brush Opacity"),
                                    value = activeBrushOpacity,
                                    valueText = "${(activeBrushOpacity * 100).toInt()}%",
                                    valueRange = 0.15f..1.0f,
                                    onValueChange = onChangeBrushOpacity
                                )
                                if (!activeEraser) {
                                    ColorSwatchRow(
                                        selectedHex = activeBrushColorHex,
                                        onSelect = onChangeBrushColor
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                                ) {
                                    VmButton(
                                        label = tr("تراجع", "Undo"),
                                        icon = VmIcons.Undo,
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        enabled = canUndoStroke,
                                        onClick = onUndoStroke,
                                        modifier = Modifier.weight(1f)
                                    )
                                    VmButton(
                                        label = tr("إعادة", "Redo"),
                                        icon = VmIcons.Redo,
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        enabled = canRedoStroke,
                                        onClick = onRedoStroke,
                                        modifier = Modifier.weight(1f)
                                    )
                                    VmButton(
                                        label = tr("مسح", "Clear"),
                                        icon = VmIcons.Delete,
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        enabled = selected.strokes.isNotEmpty(),
                                        onClick = onClearStrokes,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            LayerType.IMAGE -> {
                                VmStatusBanner(
                                    text = tr(
                                        "يمكنك سحب الصورة مباشرة على شاشة المعاينة أو ضبطها من المؤشرات أدناه.",
                                        "Drag this image directly on the preview canvas or fine-tune below."
                                    ),
                                    tone = VmStatusTone.Info
                                )
                            }

                            LayerType.VIDEO -> {
                                val srcDur = selected.sourceDurationMs.coerceAtLeast(
                                    selected.sourceEndMs.coerceAtLeast(selected.endMs - selected.startMs)
                                ).coerceAtLeast(500L)
                                val safeEnd = if (selected.sourceEndMs > selected.sourceStartMs) {
                                    selected.sourceEndMs.coerceAtMost(srcDur)
                                } else srcDur
                                VmStatusBanner(
                                    text = tr(
                                        "طبقة فيديو حقيقية متراكبة (تُقرأ الإطارات المتحركة مباشرة من الملف الأصلي). عند إلغاء الكتم يُدمج صوتها في التصدير النهائي.",
                                        "Real overlapping video layer sampled from the original file. Unmuting mixes its audio into the final export."
                                    ),
                                    tone = VmStatusTone.Info
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("كتم صوت طبقة الفيديو", "Mute video layer audio"),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = selected.muteVideoAudio,
                                        onCheckedChange = { muted ->
                                            onUpdateLayer(selected.copy(muteVideoAudio = muted))
                                        }
                                    )
                                }
                                VmValueSlider(
                                    label = tr("بداية القص من المصدر", "Source Trim Start"),
                                    value = selected.sourceStartMs.coerceIn(0L, (srcDur - 200L).coerceAtLeast(0L)).toFloat(),
                                    valueText = formatDuration(selected.sourceStartMs),
                                    valueRange = 0f..(srcDur - 200L).coerceAtLeast(200L).toFloat(),
                                    onValueChange = { next ->
                                        val st = next.toLong().coerceIn(0L, (safeEnd - 200L).coerceAtLeast(0L))
                                        onUpdateLayer(
                                            selected.copy(
                                                sourceStartMs = st,
                                                sourceEndMs = safeEnd,
                                                sourceDurationMs = srcDur
                                            )
                                        )
                                    }
                                )
                                VmValueSlider(
                                    label = tr("نهاية القص من المصدر", "Source Trim End"),
                                    value = safeEnd.toFloat(),
                                    valueText = formatDuration(safeEnd),
                                    valueRange = (selected.sourceStartMs + 200L).coerceAtMost(srcDur).toFloat()..srcDur.toFloat(),
                                    onValueChange = { next ->
                                        val en = next.toLong().coerceIn(selected.sourceStartMs + 200L, srcDur)
                                        onUpdateLayer(
                                            selected.copy(
                                                sourceEndMs = en,
                                                sourceDurationMs = srcDur
                                            )
                                        )
                                    }
                                )
                                VmValueSlider(
                                    label = tr("سرعة تشغيل الطبقة", "Layer Clip Speed"),
                                    value = selected.clipSpeed.coerceIn(0.25f, 4.0f),
                                    valueText = String.format(Locale.US, "%.2f×", selected.clipSpeed),
                                    valueRange = 0.25f..4.0f,
                                    onValueChange = {
                                        onUpdateLayer(selected.copy(clipSpeed = it))
                                    }
                                )
                                VmButton(
                                    label = tr("فتح الكروما لطبقة الفيديو", "Open Chroma Key for Video Layer"),
                                    icon = VmIcons.Eyedropper,
                                    variant = if (selected.chromaKey.enabled) VmButtonVariant.Tonal else VmButtonVariant.Secondary,
                                    compact = true,
                                    onClick = onOpenChromaForLayer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("video_layer_open_chroma_button")
                                )
                            }

                            LayerType.EFFECT -> {
                                val fxList = listOf(
                                    com.videomix.android.domain.EditorEffect.BLUR,
                                    com.videomix.android.domain.EditorEffect.PIXELATE,
                                    com.videomix.android.domain.EditorEffect.SHAPE_MASK,
                                    com.videomix.android.domain.EditorEffect.LINEAR_MASK,
                                    com.videomix.android.domain.EditorEffect.VIGNETTE,
                                    com.videomix.android.domain.EditorEffect.GLOW,
                                    com.videomix.android.domain.EditorEffect.VHS,
                                    com.videomix.android.domain.EditorEffect.FILM_GRAIN,
                                    com.videomix.android.domain.EditorEffect.LIGHT_FLASH,
                                    com.videomix.android.domain.EditorEffect.OUTLINE,
                                    com.videomix.android.domain.EditorEffect.MAGNIFIER
                                )
                                Text(
                                    text = tr("نوع طبقة الضبابية / التأثير", "Blur / Effect Layer Type"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    items(fxList) { fx ->
                                        VmChip(
                                            label = fx.localizedLabel(isArabic),
                                            selected = selected.style.visualEffect == fx,
                                            onClick = {
                                                onUpdateLayer(
                                                    selected.copy(
                                                        name = fx.localizedLabel(isArabic),
                                                        style = selected.style.copy(visualEffect = fx)
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                                VmValueSlider(
                                    label = if (selected.style.visualEffect == com.videomix.android.domain.EditorEffect.BLUR ||
                                        selected.style.visualEffect == com.videomix.android.domain.EditorEffect.PIXELATE
                                    ) {
                                        tr("شدة الضبابية والتمويه", "Blur / Mosaic Strength")
                                    } else {
                                        tr("شدة التأثير", "Effect Intensity")
                                    },
                                    value = selected.style.effectIntensity,
                                    valueText = "${(selected.style.effectIntensity * 100).toInt()}%",
                                    valueRange = 0.05f..1f,
                                    onValueChange = {
                                        onUpdateLayer(selected.copy(style = selected.style.copy(effectIntensity = it)))
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Timing Controls
                        Text(tr("توقيت الطبقة على الشريط", "Layer Timing"), style = MaterialTheme.typography.labelLarge)
                        VmValueSlider(
                            label = tr("البداية", "Start"),
                            value = selected.startMs.toFloat(),
                            valueText = formatDuration(selected.startMs),
                            valueRange = 0f..(totalDurMs - 100L).coerceAtLeast(100L).toFloat(),
                            onValueChange = { next ->
                                val st = next.toLong().coerceIn(0L, (totalDurMs - 100L).coerceAtLeast(0L))
                                val en = selected.endMs.coerceAtLeast(st + 100L)
                                onUpdateLayer(selected.copy(startMs = st, endMs = en.coerceAtMost(totalDurMs)))
                            }
                        )
                        VmValueSlider(
                            label = tr("النهاية", "End"),
                            value = selected.endMs.coerceAtMost(totalDurMs).toFloat(),
                            valueText = formatDuration(selected.endMs.coerceAtMost(totalDurMs)),
                            valueRange = (selected.startMs + 100L).coerceAtMost(totalDurMs).toFloat()..totalDurMs.toFloat(),
                            onValueChange = { next ->
                                val en = next.toLong().coerceIn(selected.startMs + 100L, totalDurMs)
                                onUpdateLayer(selected.copy(endMs = en))
                            }
                        )

                        // Transform Controls
                        Text(tr("الموضع والحجم والتدوير", "Transform & Opacity"), style = MaterialTheme.typography.labelLarge)
                        VmValueSlider(
                            label = tr("الشفافية", "Opacity"),
                            value = selected.opacity,
                            valueText = "${(selected.opacity * 100).toInt()}%",
                            valueRange = 0.05f..1f,
                            onValueChange = { onUpdateLayer(selected.copy(opacity = it)) }
                        )
                        VmValueSlider(
                            label = tr("الحجم", "Scale"),
                            value = selected.scale,
                            valueText = String.format(Locale.US, "%.2f×", selected.scale),
                            valueRange = 0.25f..3.5f,
                            onValueChange = { onUpdateLayer(selected.copy(scale = it)) }
                        )
                        VmValueSlider(
                            label = tr("التدوير", "Rotation"),
                            value = selected.rotation,
                            valueText = "${selected.rotation.toInt()}°",
                            valueRange = -180f..180f,
                            onValueChange = { onUpdateLayer(selected.copy(rotation = it)) }
                        )
                        VmValueSlider(
                            label = tr("أفقي (X)", "Position X"),
                            value = selected.x,
                            valueText = "${(selected.x * 100).toInt()}%",
                            valueRange = 0.05f..0.95f,
                            onValueChange = { onUpdateLayer(selected.copy(x = it)) }
                        )
                        VmValueSlider(
                            label = tr("رأسي (Y)", "Position Y"),
                            value = selected.y,
                            valueText = "${(selected.y * 100).toInt()}%",
                            valueRange = 0.05f..0.95f,
                            onValueChange = { onUpdateLayer(selected.copy(y = it)) }
                        )
                    }
                }
            }
        }
    }
}
