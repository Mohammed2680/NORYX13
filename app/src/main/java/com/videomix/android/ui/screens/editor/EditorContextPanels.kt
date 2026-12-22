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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.domain.AnimatedStickerType
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.DrawingShape
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.ImageDisplayMode
import com.videomix.android.domain.LayerType
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

private val PanelStickerKeys = listOf("star", "heart", "sparkle", "bolt", "crown", "flame", "arrow", "badge")

private val PanelCanvasBgSwatches = listOf(
    0xFF0E1018L, 0xFF000000L, 0xFFFFFFFFL, 0xFF1E1B4BL,
    0xFF0F172AL, 0xFF0B2E28L, 0xFF3F1D2EL, 0xFF27272AL
)

@Composable
fun StickersPanelContent(
    draft: EditorDraft,
    onAddStickerLayer: () -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    onImportAnimatedSticker: () -> Unit,
    onDuplicateLayer: (EditorLayer) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onAddStaticStickerWithKey: (String) -> Unit = { _ -> onAddStickerLayer() }
) {
    val stickerLayer = draft.selectedLayer?.takeIf { it.type == LayerType.STICKER }

    Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
        EditorStickerLibraryPanel(
            selectedStickerKey = stickerLayer?.takeIf { it.animatedStickerType == AnimatedStickerType.VECTOR }?.stickerKey,
            selectedAnimatedUri = stickerLayer?.takeIf { it.animatedStickerType != AnimatedStickerType.VECTOR }?.animatedStickerUri,
            onSelectStaticSticker = { key ->
                if (stickerLayer != null) {
                    onUpdateLayer(
                        stickerLayer.copy(
                            stickerKey = key,
                            animatedStickerType = AnimatedStickerType.VECTOR,
                            animatedStickerUri = null
                        )
                    )
                } else {
                    onAddStaticStickerWithKey(key)
                }
            },
            onSelectBundledLottie = { uri ->
                if (stickerLayer != null) {
                    onUpdateLayer(
                        stickerLayer.copy(
                            animatedStickerType = AnimatedStickerType.LOTTIE,
                            animatedStickerUri = uri
                        )
                    )
                } else {
                    onAddStickerLayer()
                }
            },
            onImportAnimatedSticker = onImportAnimatedSticker
        )

        if (stickerLayer != null) {
            if (stickerLayer.animatedStickerType != AnimatedStickerType.VECTOR && !stickerLayer.animatedStickerUri.isNullOrBlank()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("تكرار الحركة تلقائيًا (Loop)", "Loop animation"), modifier = Modifier.weight(1f))
                    Switch(
                        checked = stickerLayer.animatedStickerLoop,
                        onCheckedChange = { onUpdateLayer(stickerLayer.copy(animatedStickerLoop = it)) }
                    )
                }
                VmValueSlider(
                    label = tr("سرعة حركة الملصق", "Animation Speed"),
                    value = stickerLayer.animatedStickerSpeed,
                    valueText = String.format(Locale.US, "%.2f×", stickerLayer.animatedStickerSpeed),
                    valueRange = 0.25f..3.0f,
                    onValueChange = { onUpdateLayer(stickerLayer.copy(animatedStickerSpeed = it)) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LayerQuickTransformSliders(stickerLayer, onUpdateLayer)

            Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                VmButton(
                    label = tr("تكرار", "Duplicate"),
                    icon = VmIcons.Copy,
                    variant = VmButtonVariant.Secondary,
                    compact = true,
                    onClick = { onDuplicateLayer(stickerLayer) },
                    modifier = Modifier.weight(1f)
                )
                VmButton(
                    label = tr("حذف", "Delete"),
                    icon = VmIcons.Delete,
                    variant = VmButtonVariant.Destructive,
                    compact = true,
                    onClick = { onDeleteLayer(stickerLayer.id) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun DrawingPanelContent(
    draft: EditorDraft,
    drawingModeActive: Boolean,
    activeBrushStyle: BrushStyle,
    activeBrushColorHex: Long,
    activeBrushSize: Float,
    activeBrushOpacity: Float,
    activeEraser: Boolean,
    canUndoStroke: Boolean,
    canRedoStroke: Boolean,
    onAddDrawingLayer: () -> Unit,
    onToggleDrawingMode: (Boolean) -> Unit,
    onChangeBrushStyle: (BrushStyle) -> Unit,
    onChangeBrushColor: (Long) -> Unit,
    onChangeBrushSize: (Float) -> Unit,
    onChangeBrushOpacity: (Float) -> Unit,
    onChangeEraser: (Boolean) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onUpdateLayer: (EditorLayer) -> Unit,
    activeDrawingShape: DrawingShape = DrawingShape.FREEHAND,
    onChangeDrawingShape: (DrawingShape) -> Unit = {}
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = com.videomix.android.ui.theme.VideoMixTheme.colors.accentRose
    val drawingLayer = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
        ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
    var showColorSwatches by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
        if (drawingLayer == null) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr(
                    "أنشئ طبقة رسم حر للكتابة أو التخطيط فوق الفيديو بفرش متنوعة وممحاة.",
                    "Create a freehand drawing layer to sketch directly over the preview with multiple brushes & eraser."
                )
            )
            VmButton(
                label = tr("بدء طبقة رسم جديدة", "New Drawing Layer"),
                icon = VmIcons.Brush,
                onClick = onAddDrawingLayer,
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }

        // Header matching screenshot 225246: title + Eraser icon button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("تحرير", "Edit"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onChangeEraser(!activeEraser) },
                modifier = Modifier.testTag("drawing_eraser_button")
            ) {
                Icon(
                    imageVector = VmIcons.Eraser,
                    contentDescription = tr("ممحاة", "Eraser"),
                    tint = if (activeEraser) accentCoral else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        VmButton(
            label = if (drawingModeActive) tr("إنهاء الرسم على الفيديو", "Done Drawing")
            else tr("تفعيل الرسم على المعاينة", "Draw on Preview"),
            icon = if (drawingModeActive) VmIcons.Check else VmIcons.Brush,
            onClick = { onToggleDrawingMode(!drawingModeActive) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawing_panel_toggle")
        )

        // Screenshot 225246 Horizontal shape tool bar + color swatch square
        val activeColor = Color(activeBrushColorHex)
        val iconColor = MaterialTheme.colorScheme.onSurface
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(DrawingShape.entries) { shape ->
                val isSelected = !activeEraser && activeDrawingShape == shape
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(
                            if (isSelected) accentCoral.copy(alpha = 0.2f) else Color.Transparent
                        )
                        .clickable {
                            onChangeEraser(false)
                            onChangeDrawingShape(shape)
                            if (shape == DrawingShape.GLOW) {
                                onChangeBrushStyle(BrushStyle.NEON)
                            } else if (activeBrushStyle == BrushStyle.NEON) {
                                onChangeBrushStyle(BrushStyle.PEN)
                            }
                        }
                        .testTag("drawing_shape_${shape.name.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val c = if (isSelected) activeColor else iconColor
                        val w = size.width
                        val h = size.height
                        when (shape) {
                            DrawingShape.FREEHAND -> {
                                drawCircle(color = c, radius = w * 0.34f)
                            }
                            DrawingShape.GLOW -> {
                                drawCircle(color = c.copy(alpha = 0.35f), radius = w * 0.44f)
                                drawCircle(color = Color.White, radius = w * 0.24f)
                            }
                            DrawingShape.LINE -> {
                                drawLine(c, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.84f, h * 0.16f), 4f, StrokeCap.Round)
                            }
                            DrawingShape.ARROW -> {
                                drawLine(c, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.48f, h * 0.18f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.82f, h * 0.52f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                            }
                            DrawingShape.DOUBLE_ARROW -> {
                                drawLine(c, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.82f, h * 0.5f), Offset(w * 0.82f, h * 0.18f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.18f, h * 0.82f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.5f, h * 0.82f), Offset(w * 0.18f, h * 0.82f), 4f, StrokeCap.Round)
                            }
                            DrawingShape.CROSS -> {
                                drawLine(c, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), 4f, StrokeCap.Round)
                                drawLine(c, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), 4f, StrokeCap.Round)
                            }
                            DrawingShape.RECTANGLE -> {
                                drawRect(color = c, topLeft = Offset(w * 0.16f, h * 0.16f), size = Size(w * 0.68f, h * 0.68f))
                            }
                        }
                    }
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(
                            if (showColorSwatches && !activeEraser) accentCoral.copy(alpha = 0.2f)
                            else Color.Transparent
                        )
                        .clickable {
                            onChangeEraser(false)
                            showColorSwatches = !showColorSwatches
                        }
                        .testTag("drawing_color_swatch_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(activeColor)
                            .border(
                                width = if (showColorSwatches && !activeEraser) 2.dp else 1.dp,
                                color = if (showColorSwatches && !activeEraser) accentCoral else Color.White.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }

        // Screenshot 225246 Visual Size Dots row (`الحجم`) with 8 graduated circles
        val sizePresets = listOf(0.042f, 0.032f, 0.024f, 0.018f, 0.013f, 0.009f, 0.006f, 0.004f)
        Text(
            text = tr("الحجم", "Size"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(sizePresets) { sz ->
                val isSelected = kotlin.math.abs(activeBrushSize - sz) < 0.002f
                val dotDp = (6f + (sz / 0.042f) * 20f).dp
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accentCoral.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable { onChangeBrushSize(sz) }
                        .testTag("drawing_size_${(sz * 1000).toInt()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotDp)
                            .clip(CircleShape)
                            .background(if (isSelected && !activeEraser) activeColor else Color.White)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) accentCoral else Color.Transparent,
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        if (!activeEraser && showColorSwatches) {
            ColorSwatchRow(selectedHex = activeBrushColorHex, onSelect = onChangeBrushColor)
        }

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
        }

        VmValueSlider(
            label = tr("شفافية الفرشاة", "Brush Opacity"),
            value = activeBrushOpacity,
            valueText = "${(activeBrushOpacity * 100).toInt()}%",
            valueRange = 0.15f..1.0f,
            onValueChange = onChangeBrushOpacity
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(tr("تراجع", "Undo"), onUndoStroke, variant = VmButtonVariant.Secondary, icon = VmIcons.Undo, enabled = canUndoStroke, compact = true, modifier = Modifier.weight(1f))
            VmButton(tr("إعادة", "Redo"), onRedoStroke, variant = VmButtonVariant.Secondary, icon = VmIcons.Redo, enabled = canRedoStroke, compact = true, modifier = Modifier.weight(1f))
            VmButton(tr("مسح", "Clear"), onClearStrokes, variant = VmButtonVariant.Secondary, icon = VmIcons.Delete, enabled = drawingLayer.strokes.isNotEmpty(), compact = true, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        VmValueSlider(
            label = tr("شفافية الطبقة", "Layer Opacity"),
            value = drawingLayer.opacity,
            valueText = "${(drawingLayer.opacity * 100).toInt()}%",
            valueRange = 0.05f..1f,
            onValueChange = { onUpdateLayer(drawingLayer.copy(opacity = it)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitionsPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
        Text(tr("مكتبة الانتقالات بين المقاطع", "Transitions Library"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
            label = tr("مدة الانتقال الافتراضية", "Default Transition Duration"),
            value = draft.transitionSeconds.toFloat(),
            valueRange = 0.1f..2.0f,
            valueText = String.format(Locale.US, "%.1fs", draft.transitionSeconds),
            onValueChange = { onDraftChange(draft.copy(transitionSeconds = it.toDouble(), defaultTransitionDurationSec = it)) }
        )
        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "اضغط على زر الوصلة الدائري بين أي مقطعين في الخط الزمني لتخصيص انتقال منفصل.",
                "Tap the transition connector circle between any two clips on the timeline to override per boundary."
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundPanelContent(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = com.videomix.android.ui.theme.VideoMixTheme.colors.accentRose
    val modeBlur = draft.blurMode == BlurMode.BLURRED_CANVAS || draft.blurMode == BlurMode.FULL_FRAME
    val modeTransparent = draft.backgroundTransparent && !modeBlur
    val modeColor = !modeBlur && !modeTransparent

    Column(
        modifier = Modifier.testTag("background_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        Text(tr("نوع الخلفية", "Background Type"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmChip(
                label = tr("اللون", "Color"),
                icon = VmIcons.Palette,
                selected = modeColor,
                onClick = {
                    onDraftChange(draft.copy(backgroundTransparent = false, blurMode = BlurMode.NONE))
                },
                modifier = Modifier.weight(1f)
            )
            VmChip(
                label = tr("شفاف", "Transparent"),
                icon = VmIcons.AspectRatio,
                selected = modeTransparent,
                onClick = {
                    onDraftChange(
                        draft.copy(
                            backgroundTransparent = true,
                            blurMode = BlurMode.NONE,
                            imageDisplayMode = ImageDisplayMode.FIT
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            )
            VmChip(
                label = tr("طمس", "Blur"),
                icon = VmIcons.Blur,
                selected = modeBlur,
                onClick = {
                    val nextRatio = if (draft.canvasRatio == CanvasRatio.ORIGINAL) CanvasRatio.PORTRAIT else draft.canvasRatio
                    onDraftChange(
                        draft.copy(
                            backgroundTransparent = false,
                            imageDisplayMode = ImageDisplayMode.FIT,
                            blurMode = BlurMode.BLURRED_CANVAS,
                            canvasRatio = nextRatio
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        when {
            modeColor -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)) {
                    items(PanelCanvasBgSwatches) { hex ->
                        val selected = draft.backgroundColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onDraftChange(draft.copy(backgroundColorHex = hex, backgroundTransparent = false)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) accentCoral else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
            modeTransparent -> {
                VmStatusBanner(
                    tone = VmStatusTone.Info,
                    text = tr("تم تفعيل خلفية الشفافية (شبكة مربعات) لتمييز حدود الفيديو بدقة.", "Checkerboard transparent canvas preview enabled to inspect framing bounds.")
                )
            }
            modeBlur -> {
                VmValueSlider(
                    label = tr("قوة الطمس", "Blur Strength"),
                    value = (draft.blurStrength.toFloat() / 30f * 100f).coerceIn(0f, 100f),
                    valueRange = 0f..100f,
                    valueText = "${(draft.blurStrength / 30.0 * 100.0).toInt()}%",
                    onValueChange = { pct ->
                        onDraftChange(draft.copy(blurStrength = (pct / 100.0 * 30.0).coerceIn(1.0, 30.0)))
                    }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        Text(tr("وضع ملاءمة الفيديو", "Framing Mode"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmChip(
                label = tr("قص لملء الإطار", "Crop to Fill"),
                icon = VmIcons.AspectRatio,
                selected = draft.imageDisplayMode == ImageDisplayMode.FILL,
                onClick = { onDraftChange(draft.copy(imageDisplayMode = ImageDisplayMode.FILL)) }
            )
            VmChip(
                label = tr("ملاءمة كاملة", "Fit"),
                selected = draft.imageDisplayMode != ImageDisplayMode.FILL,
                onClick = { onDraftChange(draft.copy(imageDisplayMode = ImageDisplayMode.FIT)) }
            )
        }

        Text(tr("نسبة الأبعاد", "Aspect Ratio"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            listOf(
                CanvasRatio.ORIGINAL,
                CanvasRatio.LANDSCAPE,
                CanvasRatio.PORTRAIT,
                CanvasRatio.SQUARE,
                CanvasRatio.CLASSIC,
                CanvasRatio.PORTRAIT_THREE_FOUR,
                CanvasRatio.PORTRAIT_FOUR_FIVE,
                CanvasRatio.CINEMA_WIDE
            ).forEach { ratio ->
                VmChip(
                    label = ratio.localizedLabel(isArabic),
                    selected = draft.canvasRatio == ratio,
                    onClick = { onDraftChange(draft.copy(canvasRatio = ratio)) }
                )
            }
        }

        VmValueSlider(
            label = tr("حواف الإطار (Padding)", "Frame Padding"),
            value = draft.imagePaddingFraction,
            valueRange = 0f..0.18f,
            valueText = "${(draft.imagePaddingFraction * 100).toInt()}%",
            onValueChange = { onDraftChange(draft.copy(imagePaddingFraction = it)) }
        )
    }
}

@Composable
private fun LayerQuickTransformSliders(
    layer: EditorLayer,
    onUpdateLayer: (EditorLayer) -> Unit
) {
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
}
