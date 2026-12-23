package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.vector.ImageVector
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

private enum class LayerContextTab { PROPERTIES, TRANSFORM, CROP, KEYFRAMES, EFFECTS, ANIMATION, CHROMA }

private val ContextStickerKeys = listOf("star", "heart", "sparkle", "bolt", "crown", "flame", "arrow", "badge")

/**
 * Dedicated independent contextual panel for LAYER(layerId) mode.
 * Displays ONLY controls for the currently selected overlay layer:
 * Replace, Split, Slip/Shift, Mirror/Flip (H/V), Z-order, Lock/Unlock, Show/Hide,
 * Duplicate, Delete, Properties, Transform & Opacity, Effects, Animations, and inline Chroma Key
 * strictly for LayerType.VIDEO.
 */
@Composable
fun EditorLayerContextPanel(
    draft: EditorDraft,
    layer: EditorLayer,
    currentTimelineMs: Long,
    importedFonts: List<ImportedFontRecord>,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    canUndoStroke: Boolean,
    canRedoStroke: Boolean,
    eyedropperActive: Boolean,
    onDone: () -> Unit,
    onDraftChange: (EditorDraft) -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    onReplaceLayer: (EditorLayer) -> Unit,
    onSplitLayer: (EditorLayer) -> Unit,
    onSlipWindow: (EditorLayer, deltaMs: Long) -> Unit,
    onSlipSource: (EditorLayer, deltaSourceMs: Long) -> Unit,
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
    onImportAnimatedSticker: () -> Unit,
    onToggleEyedropper: () -> Unit,
    onPickChromaBgImage: () -> Unit,
    onPickChromaBgVideo: () -> Unit,
    onRefreshPreview: () -> Unit,
    onSeekTimeline: (Long) -> Unit = {},
    activeDrawingShape: com.videomix.android.domain.DrawingShape = com.videomix.android.domain.DrawingShape.FREEHAND,
    onChangeDrawingShape: (com.videomix.android.domain.DrawingShape) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val context = LocalContext.current
    var tab by remember(layer.id) { mutableStateOf(LayerContextTab.PROPERTIES) }
    val totalDurMs = draft.outputDurationMs.coerceAtLeast(1000L)
    val canSplit = currentTimelineMs > layer.startMs + 200L && currentTimelineMs < layer.endMs - 200L
    val canReplace = layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER

    val typeIcon = when (layer.type) {
        LayerType.TEXT -> VmIcons.Text
        LayerType.IMAGE -> VmIcons.Image
        LayerType.VIDEO -> VmIcons.VideoLibrary
        LayerType.STICKER -> VmIcons.forSticker(layer.stickerKey)
        LayerType.LINE -> VmIcons.Line
        LayerType.DRAWING -> VmIcons.Brush
        LayerType.EFFECT -> VmIcons.MagicFx
    }
    val typeLabel = when (layer.type) {
        LayerType.TEXT -> tr("طبقة نص", "Text Layer")
        LayerType.IMAGE -> tr("طبقة صورة", "Image Layer")
        LayerType.VIDEO -> tr("طبقة فيديو", "Video Layer")
        LayerType.STICKER -> tr("ملصق", "Sticker")
        LayerType.LINE -> tr("خط", "Line")
        LayerType.DRAWING -> tr("رسم يدوي", "Drawing")
        LayerType.EFFECT -> tr("طبقة تأثير", "FX Layer")
    }

    VmCard(modifier = modifier.testTag("layer_context_panel")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            // Header with Layer Identity + Done (returns to GLOBAL_HUB)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = typeLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = layer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$typeLabel · ${formatDuration(layer.startMs)} → ${formatDuration(layer.endMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                VmButton(
                    label = tr("تم", "Done"),
                    icon = VmIcons.Check,
                    compact = true,
                    variant = VmButtonVariant.Tonal,
                    onClick = onDone,
                    modifier = Modifier.testTag("layer_context_done_button")
                )
            }

            // Quick Actions Strip (Replace, Split, Slip, Flip H/V, Z-order, Show/Hide, Lock, Dup, Delete)
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canReplace) {
                    item {
                        QuickLayerChip(
                            label = tr("استبدال", "Replace"),
                            icon = VmIcons.Swap,
                            onClick = { onReplaceLayer(layer) },
                            tag = "layer_action_replace"
                        )
                    }
                }
                item {
                    val trimmedLeft = com.videomix.android.ui.screens.trimLayerLeftOfPlayhead(
                        layer = layer,
                        playheadMs = currentTimelineMs,
                        totalDurationMs = draft.outputDurationMs.coerceAtLeast(1000L)
                    )
                    QuickLayerChip(
                        label = tr("قص يسار", "Trim L"),
                        icon = VmIcons.Back,
                        enabled = trimmedLeft != null && !layer.locked,
                        onClick = { if (trimmedLeft != null) onUpdateLayer(trimmedLeft) },
                        tag = "layer_action_trim_left"
                    )
                }
                item {
                    val trimmedRight = com.videomix.android.ui.screens.trimLayerRightOfPlayhead(
                        layer = layer,
                        playheadMs = currentTimelineMs,
                        totalDurationMs = draft.outputDurationMs.coerceAtLeast(1000L)
                    )
                    QuickLayerChip(
                        label = tr("قص يمين", "Trim R"),
                        icon = VmIcons.Forward,
                        enabled = trimmedRight != null && !layer.locked,
                        onClick = { if (trimmedRight != null) onUpdateLayer(trimmedRight) },
                        tag = "layer_action_trim_right"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("تقسيم", "Split"),
                        icon = VmIcons.Split,
                        enabled = canSplit,
                        onClick = { onSplitLayer(layer) },
                        tag = "layer_action_split"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("إزاحة −0.5ث", "Slip -0.5s"),
                        icon = VmIcons.Back,
                        onClick = { onSlipWindow(layer, -500L) },
                        tag = "layer_action_slip_back"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("إزاحة +0.5ث", "Slip +0.5s"),
                        icon = VmIcons.Forward,
                        onClick = { onSlipWindow(layer, +500L) },
                        tag = "layer_action_slip_fwd"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("قلب أفقي", "Flip H"),
                        icon = VmIcons.Flip,
                        active = layer.flipHorizontal,
                        onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) },
                        tag = "layer_action_flip_h"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("قلب رأسي", "Flip V"),
                        icon = VmIcons.Rotate,
                        active = layer.flipVertical,
                        onClick = { onUpdateLayer(layer.copy(flipVertical = !layer.flipVertical)) },
                        tag = "layer_action_flip_v"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("تكرار", "Duplicate"),
                        icon = VmIcons.Copy,
                        onClick = { onDuplicateLayer(layer) },
                        tag = "layer_action_duplicate"
                    )
                }
                item {
                    QuickLayerChip(
                        label = tr("حذف", "Delete"),
                        icon = VmIcons.Delete,
                        danger = true,
                        onClick = { onDeleteLayer(layer.id) },
                        tag = "layer_action_delete"
                    )
                }
            }

            // Secondary structural actions bar: Z-order, Show/Hide, Lock/Unlock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { onMoveLayerZOrder(layer.id, +1) }) {
                    Icon(VmIcons.MoveUp, contentDescription = tr("تقديم للأمام", "Bring Forward"))
                }
                IconButton(onClick = { onMoveLayerZOrder(layer.id, -1) }) {
                    Icon(VmIcons.MoveDown, contentDescription = tr("إرسال للخلف", "Send Backward"))
                }
                IconButton(onClick = { onUpdateLayer(layer.copy(visible = !layer.visible)) }) {
                    Icon(
                        imageVector = if (layer.visible) VmIcons.Visible else VmIcons.Hidden,
                        contentDescription = tr("إظهار/إخفاء", "Show/Hide")
                    )
                }
                IconButton(onClick = { onUpdateLayer(layer.copy(locked = !layer.locked)) }) {
                    Icon(
                        imageVector = if (layer.locked) VmIcons.Lock else VmIcons.Unlock,
                        contentDescription = tr("قفل/فتح", "Lock/Unlock")
                    )
                }
                if (layer.type == LayerType.VIDEO) {
                    IconButton(onClick = { onUpdateLayer(layer.copy(muteVideoAudio = !layer.muteVideoAudio)) }) {
                        Icon(
                            imageVector = if (layer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn,
                            contentDescription = tr("كتم صوت الطبقة", "Mute video layer audio")
                        )
                    }
                }
            }

            // Layer Context Sub-tabs (Chroma shown ONLY for LayerType.VIDEO)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                item {
                    VmChip(
                        label = tr("الخصائص", "Properties"),
                        selected = tab == LayerContextTab.PROPERTIES,
                        onClick = { tab = LayerContextTab.PROPERTIES }
                    )
                }
                item {
                    VmChip(
                        label = tr("التحويل والشفافية", "Transform"),
                        selected = tab == LayerContextTab.TRANSFORM,
                        onClick = { tab = LayerContextTab.TRANSFORM }
                    )
                }
                if (layer.type == LayerType.VIDEO || layer.type == LayerType.IMAGE || layer.type == LayerType.STICKER) {
                    item {
                        VmChip(
                            label = tr("قص وقناع", "Crop & Mask"),
                            selected = tab == LayerContextTab.CROP,
                            icon = VmIcons.Crop,
                            onClick = { tab = LayerContextTab.CROP },
                            modifier = Modifier.testTag("layer_tab_crop")
                        )
                    }
                }
                item {
                    VmChip(
                        label = tr("الإطارات المفتاحية", "Keyframes"),
                        selected = tab == LayerContextTab.KEYFRAMES,
                        icon = VmIcons.Layers,
                        onClick = { tab = LayerContextTab.KEYFRAMES },
                        modifier = Modifier.testTag("layer_tab_keyframes")
                    )
                }
                item {
                    VmChip(
                        label = tr("الحركة", "Animation"),
                        selected = tab == LayerContextTab.ANIMATION,
                        onClick = { tab = LayerContextTab.ANIMATION }
                    )
                }
                item {
                    VmChip(
                        label = tr("التأثيرات", "Effects"),
                        selected = tab == LayerContextTab.EFFECTS,
                        onClick = { tab = LayerContextTab.EFFECTS }
                    )
                }
                if (layer.type == LayerType.VIDEO) {
                    item {
                        VmChip(
                            label = tr("الكروما", "Chroma Key"),
                            selected = tab == LayerContextTab.CHROMA,
                            icon = VmIcons.Eyedropper,
                            onClick = { tab = LayerContextTab.CHROMA }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            when (tab) {
                LayerContextTab.CROP -> LayerCropControls(
                    layer = layer,
                    onUpdateLayer = onUpdateLayer
                )

                LayerContextTab.EFFECTS -> LayerEffectsControls(
                    layer = layer,
                    onUpdate = onUpdateLayer
                )

                LayerContextTab.KEYFRAMES -> LayerKeyframesControls(
                    layer = layer,
                    currentTimelineMs = currentTimelineMs,
                    onUpdateLayer = onUpdateLayer,
                    onSeekToTimelineMs = onSeekTimeline
                )

                LayerContextTab.ANIMATION -> LayerAnimationsControls(
                    layer = layer,
                    onUpdate = onUpdateLayer
                )

                LayerContextTab.CHROMA -> {
                    if (layer.type == LayerType.VIDEO) {
                        ChromaKeyPanelContent(
                            draft = draft,
                            eyedropperActive = eyedropperActive,
                            onDraftChange = onDraftChange,
                            onUpdateLayer = onUpdateLayer,
                            onToggleEyedropper = onToggleEyedropper,
                            onPickChromaBgImage = onPickChromaBgImage,
                            onPickChromaBgVideo = onPickChromaBgVideo,
                            onRefreshPreview = onRefreshPreview,
                            onSelectVideoTarget = {},
                            onAddVideoLayer = {}
                        )
                    }
                }

                LayerContextTab.TRANSFORM -> {
                    Text(
                        text = tr("القلب (Mirror/Flip) والموضع والحجم", "Flip, Position, Scale & Rotation"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                        VmChip(
                            label = tr("قلب أفقي", "Flip Horizontal"),
                            icon = VmIcons.Flip,
                            selected = layer.flipHorizontal,
                            onClick = { onUpdateLayer(layer.copy(flipHorizontal = !layer.flipHorizontal)) }
                        )
                        VmChip(
                            label = tr("قلب رأسي", "Flip Vertical"),
                            icon = VmIcons.Rotate,
                            selected = layer.flipVertical,
                            onClick = { onUpdateLayer(layer.copy(flipVertical = !layer.flipVertical)) }
                        )
                    }
                    VmValueSlider(
                        label = tr("الشفافية", "Opacity"),
                        value = layer.opacity,
                        valueText = "${(layer.opacity * 100).toInt()}%",
                        valueRange = 0.05f..1f,
                        onValueChange = { onUpdateLayer(layer.copy(opacity = it)) }
                    )
                    VmValueSlider(
                        label = tr("الحجم", "Scale"),
                        value = layer.scale,
                        valueText = String.format(Locale.US, "%.2f×", layer.scale),
                        valueRange = 0.25f..3.5f,
                        onValueChange = { onUpdateLayer(layer.copy(scale = it)) }
                    )
                    VmValueSlider(
                        label = tr("التدوير", "Rotation"),
                        value = layer.rotation,
                        valueText = "${layer.rotation.toInt()}°",
                        valueRange = -180f..180f,
                        onValueChange = { onUpdateLayer(layer.copy(rotation = it)) }
                    )
                    VmValueSlider(
                        label = tr("أفقي (X)", "Position X"),
                        value = layer.x,
                        valueText = "${(layer.x * 100).toInt()}%",
                        valueRange = 0.05f..0.95f,
                        onValueChange = { onUpdateLayer(layer.copy(x = it)) }
                    )
                    VmValueSlider(
                        label = tr("رأسي (Y)", "Position Y"),
                        value = layer.y,
                        valueText = "${(layer.y * 100).toInt()}%",
                        valueRange = 0.05f..0.95f,
                        onValueChange = { onUpdateLayer(layer.copy(y = it)) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    BlendModeSelectorRow(
                        selected = layer.blendMode,
                        onSelect = { nextMode -> onUpdateLayer(layer.copy(blendMode = nextMode)) },
                        showSurfaceViewNote = true,
                        opacity = layer.opacity,
                        onOpacityChange = { nextOpacity -> onUpdateLayer(layer.copy(opacity = nextOpacity)) }
                    )
                    VmButton(
                        label = tr("إعادة ضبط التحويل", "Reset Transform"),
                        icon = VmIcons.Replay,
                        variant = VmButtonVariant.Secondary,
                        compact = true,
                        onClick = {
                            onUpdateLayer(
                                layer.copy(
                                    x = 0.5f,
                                    y = 0.5f,
                                    scale = 1f,
                                    rotation = 0f,
                                    flipHorizontal = false,
                                    flipVertical = false
                                )
                            )
                        }
                    )
                }

                LayerContextTab.PROPERTIES -> {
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
                            if (resolvedFont.isMissingFallback) {
                                VmStatusBanner(
                                    text = tr("الخط المحلي غير موجود، تم استخدام خط بديل.", "Local font missing; fallback active."),
                                    tone = VmStatusTone.Warning
                                )
                            }
                            VmButton(
                                label = tr("الخط: ${resolvedFont.displayName}", "Font: ${resolvedFont.displayName}"),
                                icon = VmIcons.Font,
                                variant = VmButtonVariant.Secondary,
                                onClick = { onOpenFontLibraryForLayer(layer) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            ColorSwatchRow(
                                selectedHex = layer.textColorHex,
                                onSelect = { onUpdateLayer(layer.copy(textColorHex = it)) }
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                items(TextAlignMode.entries) { mode ->
                                    VmChip(
                                        label = mode.localizedLabel(isArabic),
                                        selected = layer.textAlign == mode,
                                        onClick = { onUpdateLayer(layer.copy(textAlign = mode)) }
                                    )
                                }
                            }
                            VmValueSlider(
                                label = tr("تباعد الحروف", "Letter Spacing"),
                                value = layer.letterSpacing,
                                valueText = String.format(Locale.US, "%.2f", layer.letterSpacing),
                                valueRange = 0f..0.3f,
                                onValueChange = { onUpdateLayer(layer.copy(letterSpacing = it)) }
                            )
                            VmValueSlider(
                                label = tr("تباعد الأسطر", "Line Spacing"),
                                value = layer.lineSpacing,
                                valueText = String.format(Locale.US, "%.2f×", layer.lineSpacing),
                                valueRange = 0.8f..2.2f,
                                onValueChange = { onUpdateLayer(layer.copy(lineSpacing = it)) }
                            )
                        }

                        LayerType.LINE -> {
                            VmValueSlider(
                                label = tr("طول الخط", "Line Length"),
                                value = layer.lineLength,
                                valueText = "${(layer.lineLength * 100).toInt()}%",
                                valueRange = 0.1f..1.0f,
                                onValueChange = { onUpdateLayer(layer.copy(lineLength = it)) }
                            )
                            VmValueSlider(
                                label = tr("سماكة الخط", "Line Thickness"),
                                value = layer.lineThickness,
                                valueText = "${layer.lineThickness.toInt()} px",
                                valueRange = 2f..28f,
                                onValueChange = { onUpdateLayer(layer.copy(lineThickness = it)) }
                            )
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("خط متقطع (Dashed)", "Dashed Line"), modifier = Modifier.weight(1f))
                                Switch(
                                    checked = layer.lineDashed,
                                    onCheckedChange = { onUpdateLayer(layer.copy(lineDashed = it)) }
                                )
                            }
                            ColorSwatchRow(
                                selectedHex = layer.lineColorHex,
                                onSelect = { onUpdateLayer(layer.copy(lineColorHex = it)) }
                            )
                        }

                        LayerType.STICKER -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                items(ContextStickerKeys) { key ->
                                    VmChip(
                                        label = key.replaceFirstChar { it.uppercase() },
                                        selected = layer.animatedStickerType == AnimatedStickerType.VECTOR && layer.stickerKey == key,
                                        icon = VmIcons.forSticker(key),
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
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                items(AnimatedStickerStore.bundledLottieStickers, key = { it.id }) { bundled ->
                                    val bundledUri = AnimatedStickerStore.assetUriFor(bundled)
                                    VmChip(
                                        label = if (isArabic) bundled.labelAr else bundled.labelEn,
                                        selected = layer.animatedStickerType == AnimatedStickerType.LOTTIE && layer.animatedStickerUri == bundledUri,
                                        icon = VmIcons.Sparkle,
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
                                label = tr("استيراد / استبدال GIF أو Lottie", "Import / Replace GIF / Lottie"),
                                icon = VmIcons.Upload,
                                variant = VmButtonVariant.Secondary,
                                compact = true,
                                onClick = onImportAnimatedSticker,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (layer.animatedStickerType != AnimatedStickerType.VECTOR && !layer.animatedStickerUri.isNullOrBlank()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("تكرار الحركة (Loop)", "Loop animation"), modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = layer.animatedStickerLoop,
                                        onCheckedChange = { onUpdateLayer(layer.copy(animatedStickerLoop = it)) }
                                    )
                                }
                                VmValueSlider(
                                    label = tr("سرعة حركة الملصق", "Animation Speed"),
                                    value = layer.animatedStickerSpeed,
                                    valueText = String.format(Locale.US, "%.2f×", layer.animatedStickerSpeed),
                                    valueRange = 0.25f..3.0f,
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
                            // Slip source window controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("انزلاق المصدر (Slip):", "Slip Source:"),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                VmButton(
                                    label = "−0.5s",
                                    compact = true,
                                    variant = VmButtonVariant.Secondary,
                                    onClick = { onSlipSource(layer, -500L) }
                                )
                                VmButton(
                                    label = "+0.5s",
                                    compact = true,
                                    variant = VmButtonVariant.Secondary,
                                    onClick = { onSlipSource(layer, +500L) }
                                )
                            }
                            VmValueSlider(
                                label = tr("بداية القص من المصدر", "Source Trim Start"),
                                value = layer.sourceStartMs.coerceIn(0L, (srcDur - 200L).coerceAtLeast(0L)).toFloat(),
                                valueText = formatDuration(layer.sourceStartMs),
                                valueRange = 0f..(srcDur - 200L).coerceAtLeast(200L).toFloat(),
                                onValueChange = { next ->
                                    val st = next.toLong().coerceIn(0L, (safeEnd - 200L).coerceAtLeast(0L))
                                    onUpdateLayer(layer.copy(sourceStartMs = st, sourceEndMs = safeEnd, sourceDurationMs = srcDur))
                                }
                            )
                            VmValueSlider(
                                label = tr("نهاية القص من المصدر", "Source Trim End"),
                                value = safeEnd.toFloat(),
                                valueText = formatDuration(safeEnd),
                                valueRange = (layer.sourceStartMs + 200L).coerceAtMost(srcDur).toFloat()..srcDur.toFloat(),
                                onValueChange = { next ->
                                    val en = next.toLong().coerceIn(layer.sourceStartMs + 200L, srcDur)
                                    onUpdateLayer(layer.copy(sourceEndMs = en, sourceDurationMs = srcDur))
                                }
                            )
                            VmValueSlider(
                                label = tr("سرعة طبقة الفيديو", "Video Layer Speed"),
                                value = layer.clipSpeed.coerceIn(0.25f, 4.0f),
                                valueText = String.format(Locale.US, "%.2f×", layer.clipSpeed),
                                valueRange = 0.25f..4.0f,
                                onValueChange = { onUpdateLayer(layer.copy(clipSpeed = it)) }
                            )
                        }

                        LayerType.IMAGE -> {
                            VmStatusBanner(
                                text = tr(
                                    "اسحب الصورة أو استخدم مقابض التحجيم والتدوير مباشرة على المعاينة.",
                                    "Drag this image or use the corner resize/rotate handles directly on preview."
                                ),
                                tone = VmStatusTone.Info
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
                                        selected = layer.style.visualEffect == fx,
                                        onClick = {
                                            onUpdateLayer(
                                                layer.copy(
                                                    name = fx.localizedLabel(isArabic),
                                                    style = layer.style.copy(visualEffect = fx)
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            VmValueSlider(
                                label = if (layer.style.visualEffect == com.videomix.android.domain.EditorEffect.BLUR ||
                                    layer.style.visualEffect == com.videomix.android.domain.EditorEffect.PIXELATE
                                ) {
                                    tr("شدة الضبابية والتمويه", "Blur / Mosaic Strength")
                                } else {
                                    tr("شدة التأثير", "Effect Intensity")
                                },
                                value = layer.style.effectIntensity,
                                valueText = "${(layer.style.effectIntensity * 100).toInt()}%",
                                valueRange = 0.05f..1f,
                                onValueChange = {
                                    onUpdateLayer(layer.copy(style = layer.style.copy(effectIntensity = it)))
                                }
                            )
                            VmStatusBanner(
                                text = tr(
                                    "تُطبَّق طبقة الضبابية/التمويه فقط خلال مدتها على الشريط الزمني.",
                                    "This blur/effect layer applies only during its timeline window."
                                ),
                                tone = VmStatusTone.Info
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // Layer Timeline Window Sliders
                    Text(tr("توقيت الطبقة", "Layer Timing"), style = MaterialTheme.typography.labelLarge)
                    VmValueSlider(
                        label = tr("البداية", "Start"),
                        value = layer.startMs.toFloat(),
                        valueText = formatDuration(layer.startMs),
                        valueRange = 0f..(totalDurMs - 200L).coerceAtLeast(200L).toFloat(),
                        onValueChange = { next ->
                            val st = next.toLong().coerceIn(0L, (totalDurMs - 200L).coerceAtLeast(0L))
                            val en = layer.endMs.coerceAtLeast(st + 200L).coerceAtMost(totalDurMs)
                            onUpdateLayer(layer.copy(startMs = st, endMs = en))
                        }
                    )
                    VmValueSlider(
                        label = tr("النهاية", "End"),
                        value = layer.endMs.coerceAtMost(totalDurMs).toFloat(),
                        valueText = formatDuration(layer.endMs.coerceAtMost(totalDurMs)),
                        valueRange = (layer.startMs + 200L).coerceAtMost(totalDurMs).toFloat()..totalDurMs.toFloat(),
                        onValueChange = { next ->
                            val en = next.toLong().coerceIn(layer.startMs + 200L, totalDurMs)
                            onUpdateLayer(layer.copy(endMs = en))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLayerChip(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    active: Boolean = false,
    danger: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    val bg = when {
        active -> MaterialTheme.colorScheme.primaryContainer
        danger -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f)
        active -> MaterialTheme.colorScheme.primary
        danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        danger -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VmRadius.sm))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}
