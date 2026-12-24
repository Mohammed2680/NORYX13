package com.videomix.android.ui.screens.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.AnimationEasing
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.Keyframe
import com.videomix.android.domain.LayerBlendMode
import com.videomix.android.domain.applyEasing
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.removeLayerKeyframeById
import com.videomix.android.domain.sampleKeyframes
import com.videomix.android.domain.upsertLayerKeyframe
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
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

/**
 * One-tap start-to-end keyframe motion presets applied directly to an [EditorLayer].
 */
enum class LayerMotionTemplate(val labelAr: String, val labelEn: String) {
    ZOOM_IN("تقريب تدريجي", "Zoom In"),
    ZOOM_OUT("تبعيد تدريجي", "Zoom Out"),
    SLIDE_UP("صعود سلس", "Slide Up"),
    POP_BOUNCE("ارتداد مرن", "Pop Bounce"),
    SPIN_REVEAL("دوران دخول", "Spin Reveal"),
    FADE_IN_OUT("ظهور واختفاء", "Fade In/Out")
}

/**
 * Pure helper generating start/end (and optional midpoint) [Keyframe]s + matching easing curve
 * for a layer's duration without altering unrelated layer attributes.
 */
fun applyLayerMotionTemplate(layer: EditorLayer, template: LayerMotionTemplate): EditorLayer {
    val durMs = (layer.endMs - layer.startMs).coerceAtLeast(350L)
    val midMs = (durMs / 2L).coerceAtLeast(100L)
    val (frames, easing) = when (template) {
        LayerMotionTemplate.ZOOM_IN -> listOf(
            Keyframe(timeMs = 0L, scale = 0.72f, opacity = 0.85f),
            Keyframe(timeMs = durMs, scale = 1.24f, opacity = 1.0f)
        ) to AnimationEasing.EASE_IN_OUT

        LayerMotionTemplate.ZOOM_OUT -> listOf(
            Keyframe(timeMs = 0L, scale = 1.32f, opacity = 0.9f),
            Keyframe(timeMs = durMs, scale = 1.0f, opacity = 1.0f)
        ) to AnimationEasing.EASE_IN_OUT

        LayerMotionTemplate.SLIDE_UP -> listOf(
            Keyframe(timeMs = 0L, offsetY = 0.28f, opacity = 0.0f),
            Keyframe(timeMs = (durMs * 0.35f).toLong().coerceAtLeast(120L), offsetY = 0f, opacity = 1.0f),
            Keyframe(timeMs = durMs, offsetY = -0.04f, opacity = 1.0f)
        ) to AnimationEasing.EASE_OUT_BACK

        LayerMotionTemplate.POP_BOUNCE -> listOf(
            Keyframe(timeMs = 0L, scale = 0.35f, opacity = 0.0f),
            Keyframe(timeMs = (durMs * 0.28f).toLong().coerceAtLeast(120L), scale = 1.08f, opacity = 1.0f),
            Keyframe(timeMs = (durMs * 0.45f).toLong().coerceAtLeast(180L), scale = 1.0f, opacity = 1.0f)
        ) to AnimationEasing.EASE_OUT_BACK

        LayerMotionTemplate.SPIN_REVEAL -> listOf(
            Keyframe(timeMs = 0L, scale = 0.45f, rotation = -45f, opacity = 0.0f),
            Keyframe(timeMs = midMs, scale = 1.0f, rotation = 0f, opacity = 1.0f),
            Keyframe(timeMs = durMs, scale = 1.06f, rotation = 0f, opacity = 1.0f)
        ) to AnimationEasing.EASE_OUT_BACK

        LayerMotionTemplate.FADE_IN_OUT -> listOf(
            Keyframe(timeMs = 0L, opacity = 0.0f),
            Keyframe(timeMs = (durMs * 0.22f).toLong().coerceAtLeast(100L), opacity = 1.0f),
            Keyframe(timeMs = (durMs * 0.78f).toLong().coerceAtLeast(200L), opacity = 1.0f),
            Keyframe(timeMs = durMs, opacity = 0.0f)
        ) to AnimationEasing.EASE_IN_OUT
    }
    return layer.copy(
        keyframes = frames.sortedBy { it.timeMs },
        easing = easing
    )
}

fun LayerBlendMode.toComposeBlendMode(): BlendMode = when (this) {
    LayerBlendMode.NORMAL -> BlendMode.SrcOver
    LayerBlendMode.MULTIPLY -> BlendMode.Multiply
    LayerBlendMode.SCREEN -> BlendMode.Screen
    LayerBlendMode.OVERLAY -> BlendMode.Overlay
    LayerBlendMode.DARKEN -> BlendMode.Darken
    LayerBlendMode.LIGHTEN -> BlendMode.Lighten
    LayerBlendMode.ADD -> BlendMode.Plus
    LayerBlendMode.COLOR_BURN -> BlendMode.ColorBurn
    LayerBlendMode.COLOR_DODGE -> BlendMode.ColorDodge
    LayerBlendMode.SOFT_LIGHT -> BlendMode.Softlight
    LayerBlendMode.HARD_LIGHT -> BlendMode.Hardlight
    LayerBlendMode.DIFFERENCE -> BlendMode.Difference
    LayerBlendMode.EXCLUSION -> BlendMode.Exclusion
}

/**
 * Applies a Compose [BlendMode] inside an offscreen layer so non-NORMAL modes blend cleanly
 * against the parent canvas buffer (still images, background color, and stacked overlays).
 */
fun Modifier.applyComposeBlendMode(mode: LayerBlendMode): Modifier {
    if (mode == LayerBlendMode.NORMAL) return this
    val composeMode = mode.toComposeBlendMode()
    return drawWithContent {
        val paint = Paint().apply { blendMode = composeMode }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }
}

@Composable
fun BlendModeSelectorRow(
    selected: LayerBlendMode,
    onSelect: (LayerBlendMode) -> Unit,
    showSurfaceViewNote: Boolean = true,
    opacity: Float? = null,
    onOpacityChange: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("blend_mode_selector_row"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = tr("دمج (Blend Mode)", "Blend Mode"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        // Clean radio-button list matching reference screenshot
        LayerBlendMode.entries.forEach { mode ->
            val isSelected = selected == mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(if (isSelected) accentCoral.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("blend_mode_${mode.name.lowercase(Locale.US)}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(mode) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = accentCoral,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = mode.localizedLabel(isArabic),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) accentCoral else MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f))
        }
        if (opacity != null && onOpacityChange != null) {
            Spacer(modifier = Modifier.size(6.dp))
            VmValueSlider(
                label = tr("ألفا / الشفافية", "Alpha / Opacity"),
                value = opacity.coerceIn(0f, 1f),
                valueRange = 0f..1f,
                valueText = "${(opacity.coerceIn(0f, 1f) * 100).toInt()}%",
                onValueChange = onOpacityChange
            )
        }
        if (showSurfaceViewNote && selected != LayerBlendMode.NORMAL) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr(
                    "يُطبَّق المزج بدقة GPU كاملة في «تجربة» والتصدير النهائي. في المعاينة الحية يظهر مباشرة فوق الصور والخلفية والطبقات، بينما طبقة الفيديو الحية (SurfaceView) تعرض المزج الدقيق بعد «تجربة».",
                    "Export & Render preview apply exact GPU blending over video frames. Live preview blends directly over still images, canvas background, and stacked layers (ExoPlayer SurfaceView video shows exact blend after tapping Render)."
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayerKeyframesControls(
    layer: EditorLayer,
    currentTimelineMs: Long,
    onUpdateLayer: (EditorLayer) -> Unit,
    onSeekToTimelineMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onCommitLayer: (EditorLayer) -> Unit = onUpdateLayer
) {
    val vmColors = VideoMixTheme.colors
    val durMs = (layer.endMs - layer.startMs).coerceAtLeast(100L)
    val safeLocalMs = (currentTimelineMs - layer.startMs).coerceIn(0L, durMs)
    val sortedKeyframes = remember(layer.keyframes) { layer.keyframes.sortedBy { it.timeMs } }
    val matchingKeyframe = remember(sortedKeyframes, safeLocalMs) {
        sortedKeyframes.firstOrNull { abs(it.timeMs - safeLocalMs) <= 150L }
    }
    val sampled = remember(sortedKeyframes, safeLocalMs, layer.easing) {
        sampleKeyframes(sortedKeyframes, safeLocalMs, layer.easing)
    }

    var offsetX by remember(layer.id) { mutableFloatStateOf(sampled.offsetX) }
    var offsetY by remember(layer.id) { mutableFloatStateOf(sampled.offsetY) }
    var scale by remember(layer.id) { mutableFloatStateOf(sampled.scale) }
    var rotation by remember(layer.id) { mutableFloatStateOf(sampled.rotation) }
    var opacity by remember(layer.id) { mutableFloatStateOf(sampled.opacity) }

    LaunchedEffect(layer.id, matchingKeyframe?.id, safeLocalMs / 150L) {
        offsetX = sampled.offsetX
        offsetY = sampled.offsetY
        scale = sampled.scale
        rotation = sampled.rotation
        opacity = sampled.opacity
    }

    val isArabic = LocalIsArabic.current
    val syncLiveKeyframe: (Float, Float, Float, Float, Float) -> Unit = { x, y, sc, rot, op ->
        if (matchingKeyframe != null) {
            onUpdateLayer(
                upsertLayerKeyframe(
                    layer = layer,
                    timelineMs = layer.startMs + matchingKeyframe.timeMs,
                    offsetX = x,
                    offsetY = y,
                    scale = sc,
                    rotation = rot,
                    opacity = op
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("layer_keyframes_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        // Section 1: One-tap Motion Templates
        DarkSectionHeader(tr("قوالب حركة سريعة (بداية → نهاية)", "Quick Motion Templates"))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(LayerMotionTemplate.entries, key = { it.name }) { template ->
                VmChip(
                    label = if (isArabic) template.labelAr else template.labelEn,
                    selected = false,
                    onClick = { onCommitLayer(applyLayerMotionTemplate(layer, template)) }
                )
            }
        }

        // Section 2: Interactive Easing Curve Graphs
        DarkSectionHeader(tr("منحنى تسارع الحركة", "Easing Curve"))
        EasingCurvePickerRow(
            selected = layer.easing,
            onSelect = { onCommitLayer(layer.copy(easing = it)) }
        )

        // Section 3: Visual Keyframe Strip (LTR)
        DarkSectionHeader(tr("مسار الإطارات المفتاحية", "Keyframe Track"))
        KeyframeTimelineStrip(
            keyframes = sortedKeyframes,
            durationMs = durMs,
            playheadLocalMs = safeLocalMs,
            onJumpToLocalMs = { local -> onSeekToTimelineMs(layer.startMs + local) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tr("داخل الطبقة: ", "Layer time: ") + formatDuration(safeLocalMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            if (sortedKeyframes.isNotEmpty()) {
                TextButton(onClick = { onCommitLayer(layer.copy(keyframes = emptyList())) }) {
                    Text(tr("مسح الكل", "Clear all"))
                }
            }
        }

        // Quick Start / Here / End Keyframe Buttons
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = tr("تثبيت البداية", "Set Start"),
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = {
                    onCommitLayer(
                        upsertLayerKeyframe(layer, layer.startMs, offsetX, offsetY, scale, rotation, opacity)
                    )
                    onSeekToTimelineMs(layer.startMs)
                },
                modifier = Modifier.testTag("layer_keyframe_set_start")
            )
            VmButton(
                label = if (matchingKeyframe != null) {
                    tr("تحديث هنا", "Update Here")
                } else {
                    tr("إضافة عند ${formatDuration(safeLocalMs)}", "Add at ${formatDuration(safeLocalMs)}")
                },
                icon = VmIcons.Add,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = {
                    onCommitLayer(
                        upsertLayerKeyframe(
                            layer = layer,
                            timelineMs = currentTimelineMs,
                            offsetX = offsetX,
                            offsetY = offsetY,
                            scale = scale,
                            rotation = rotation,
                            opacity = opacity
                        )
                    )
                },
                modifier = Modifier.testTag("layer_keyframe_upsert_button")
            )
            VmButton(
                label = tr("تثبيت النهاية", "Set End"),
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = {
                    onCommitLayer(
                        upsertLayerKeyframe(layer, layer.endMs, offsetX, offsetY, scale, rotation, opacity)
                    )
                    onSeekToTimelineMs(layer.endMs)
                },
                modifier = Modifier.testTag("layer_keyframe_set_end")
            )
        }

        // Section 4: Precision Sliders (live-syncs immediately when editing an active keyframe)
        DarkSectionHeader(tr("خصائص الحركة (معاينة فورية)", "Keyframe Properties"))
        if (matchingKeyframe == null && sortedKeyframes.isNotEmpty()) {
            Text(
                text = tr(
                    "المؤشر بين إطارين: اضغط «إضافة» لتثبيت التغييرات هنا أو اضغط على أي معين (◆) لتعديله مباشرة.",
                    "Playhead is between keyframes: tap Add to save changes here, or tap any diamond (◆) to edit it live."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = vmColors.accentTeal,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        VmValueSlider(
            label = tr("الإزاحة الأفقية (X)", "Offset X"),
            value = offsetX,
            valueRange = -0.5f..0.5f,
            valueText = String.format(Locale.US, "%+.0f%%", offsetX * 100f),
            onValueChange = {
                offsetX = it
                syncLiveKeyframe(it, offsetY, scale, rotation, opacity)
            }
        )
        VmValueSlider(
            label = tr("الإزاحة العمودية (Y)", "Offset Y"),
            value = offsetY,
            valueRange = -0.5f..0.5f,
            valueText = String.format(Locale.US, "%+.0f%%", offsetY * 100f),
            onValueChange = {
                offsetY = it
                syncLiveKeyframe(offsetX, it, scale, rotation, opacity)
            }
        )
        VmValueSlider(
            label = tr("التكبير (Scale)", "Scale"),
            value = scale,
            valueRange = 0.25f..3.0f,
            valueText = String.format(Locale.US, "%.2f×", scale),
            onValueChange = {
                scale = it
                syncLiveKeyframe(offsetX, offsetY, it, rotation, opacity)
            }
        )
        VmValueSlider(
            label = tr("الدوران", "Rotation"),
            value = rotation,
            valueRange = -180f..180f,
            valueText = String.format(Locale.US, "%.0f°", rotation),
            onValueChange = {
                rotation = it
                syncLiveKeyframe(offsetX, offsetY, scale, it, opacity)
            }
        )
        VmValueSlider(
            label = tr("الشفافية (Opacity)", "Opacity"),
            value = opacity,
            valueRange = 0f..1f,
            valueText = "${(opacity * 100f).toInt()}%",
            onValueChange = {
                opacity = it
                syncLiveKeyframe(offsetX, offsetY, scale, rotation, it)
            }
        )

        VmButton(
            label = tr("إعادة ضبط القيم", "Reset sliders"),
            icon = VmIcons.Replay,
            variant = VmButtonVariant.Tonal,
            compact = true,
            onClick = {
                offsetX = 0f
                offsetY = 0f
                scale = 1.0f
                rotation = 0f
                opacity = 1.0f
                syncLiveKeyframe(0f, 0f, 1.0f, 0f, 1.0f)
            }
        )

        if (sortedKeyframes.isEmpty()) {
            VmStatusBanner(
                tone = VmStatusTone.Info,
                text = tr(
                    "لا توجد إطارات مفتاحية للطبقة بعد. أضف إطارين على الأقل لتتحرك الطبقة تلقائيًا.",
                    "No layer keyframes yet. Add at least two keyframes to animate this layer."
                )
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                sortedKeyframes.forEach { kf ->
                    val active = matchingKeyframe?.id == kf.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .clickable { onSeekToTimelineMs(layer.startMs + kf.timeMs) }
                            .padding(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xxs, bottom = VmSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = VmIcons.Layers,
                            contentDescription = null,
                            tint = vmColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(VmSpacing.xs))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatDuration(kf.timeMs),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "X %+.0f%% · Y %+.0f%% · %.2f× · %.0f° · %.0f%%",
                                    kf.offsetX * 100f,
                                    kf.offsetY * 100f,
                                    kf.scale,
                                    kf.rotation,
                                    kf.opacity * 100f
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onCommitLayer(removeLayerKeyframeById(layer, kf.id)) },
                            modifier = Modifier.testTag("layer_keyframe_delete_${kf.id}")
                        ) {
                            Icon(VmIcons.Delete, contentDescription = tr("حذف الإطار", "Delete keyframe"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyframeTimelineStrip(
    keyframes: List<Keyframe>,
    durationMs: Long,
    playheadLocalMs: Long,
    onJumpToLocalMs: (Long) -> Unit
) {
    val safeDur = durationMs.coerceAtLeast(100L).toFloat()
    val vmColors = VideoMixTheme.colors
    val latestKeyframes by rememberUpdatedState(keyframes)
    val latestOnJump by rememberUpdatedState(onJumpToLocalMs)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(DarkInspectorPalette.Surface)
                    .border(1.dp, DarkInspectorPalette.DividerSubtle, RoundedCornerShape(VmRadius.sm))
                    .pointerInput(safeDur) {
                        detectTapGestures { offset ->
                            val padX = 12.dp.toPx()
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val hitRadiusPx = 22.dp.toPx()
                            val tappedMarker = latestKeyframes.minByOrNull { kf ->
                                val cx = padX + (kf.timeMs.toFloat() / safeDur).coerceIn(0f, 1f) * usableW
                                abs(offset.x - cx)
                            }?.takeIf { kf ->
                                val cx = padX + (kf.timeMs.toFloat() / safeDur).coerceIn(0f, 1f) * usableW
                                abs(offset.x - cx) <= hitRadiusPx
                            }
                            if (tappedMarker != null) {
                                latestOnJump(tappedMarker.timeMs)
                            } else {
                                val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                                latestOnJump((frac * safeDur).toLong())
                            }
                        }
                    }
                    .testTag("keyframe_timeline_strip")
            ) {
                val trackY = size.height / 2f
                val padX = 12.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(padX, trackY - 2.dp.toPx()),
                    size = Size(usableW, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )

                val playFrac = (playheadLocalMs.toFloat() / safeDur).coerceIn(0f, 1f)
                val playX = padX + playFrac * usableW
                drawLine(
                    color = vmColors.accentTeal,
                    start = Offset(playX, 6.dp.toPx()),
                    end = Offset(playX, size.height - 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val r = 7.dp.toPx()
                keyframes.forEach { kf ->
                    val frac = (kf.timeMs.toFloat() / safeDur).coerceIn(0f, 1f)
                    val cx = padX + frac * usableW
                    val active = abs(kf.timeMs - playheadLocalMs) <= 150L
                    val diamond = Path().apply {
                        moveTo(cx, trackY - r)
                        lineTo(cx + r, trackY)
                        lineTo(cx, trackY + r)
                        lineTo(cx - r, trackY)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        color = if (active) vmColors.accentTeal else vmColors.warning
                    )
                    if (active) {
                        drawPath(
                            path = diamond,
                            color = Color.White,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("00:00", fontSize = 9.5.sp, color = DarkInspectorPalette.TextSecondary)
                Text(formatDuration(durationMs), fontSize = 9.5.sp, color = DarkInspectorPalette.TextSecondary)
            }
        }
    }
}

@Composable
private fun EasingCurvePickerRow(
    selected: AnimationEasing,
    onSelect: (AnimationEasing) -> Unit
) {
    val vmColors = VideoMixTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        AnimationEasing.entries.forEach { ease ->
            val isSelected = selected == ease
            val label = when (ease) {
                AnimationEasing.LINEAR -> tr("خطي", "Linear")
                AnimationEasing.EASE_IN_OUT -> tr("سلس", "Ease")
                AnimationEasing.EASE_OUT_BACK -> tr("ارتداد", "Bounce")
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 66.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(if (isSelected) DarkInspectorPalette.AccentSoft else DarkInspectorPalette.Surface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) vmColors.accentTeal else DarkInspectorPalette.DividerSubtle,
                        shape = RoundedCornerShape(VmRadius.sm)
                    )
                    .clickable { onSelect(ease) }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("easing_curve_${ease.name.lowercase(Locale.US)}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val baselineY = h - 3.dp.toPx()
                    val targetY = 6.dp.toPx()
                    val spanY = (baselineY - targetY).coerceAtLeast(1f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(0f, targetY),
                        end = Offset(w, targetY),
                        strokeWidth = 1.dp.toPx()
                    )
                    val path = Path()
                    val steps = 24
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps.toFloat()
                        val yVal = applyEasing(t, ease)
                        val x = t * w
                        val y = baselineY - yVal * spanY
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = if (isSelected) vmColors.accentTeal else DarkInspectorPalette.TextSecondary,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) DarkInspectorPalette.TextPrimary else DarkInspectorPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
