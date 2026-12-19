package com.example.videomix.ui.screens.editor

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.videomix.domain.AnimationEasing
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.EditorLayer
import com.example.videomix.domain.LayerInAnimation
import com.example.videomix.domain.LayerOutAnimation
import com.example.videomix.domain.LayerOverallAnimation
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmValueSlider
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import java.util.Locale

private val EffectColorSwatches = listOf(
    0xFFFFFFFFL, 0xFF000000L, 0xFF8B5CF6L, 0xFF06B6D4L,
    0xFFFFD166L, 0xFFFF5C8AL, 0xFF22C55EL, 0xFFEF4444L
)

@Composable
fun LayerEffectsControls(
    layer: EditorLayer,
    onUpdate: (EditorLayer) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val style = layer.style

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr("تأثيرات الطبقة (قابلة للدمج)", "Layer Effects (combinable)"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )

        // Visual effect preset
        Text(tr("فلتر/تأثير بصري", "Visual Effect"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            item {
                VmChip(
                    label = tr("بدون", "None"),
                    selected = style.visualEffect == null,
                    onClick = { onUpdate(layer.copy(style = style.copy(visualEffect = null))) }
                )
            }
            val supportedEffects = listOf(
                EditorEffect.VIGNETTE,
                EditorEffect.GLOW,
                EditorEffect.FILM_GRAIN,
                EditorEffect.VHS,
                EditorEffect.FADE
            )
            items(supportedEffects) { fx ->
                VmChip(
                    label = fx.localizedLabel(isArabic),
                    selected = style.visualEffect == fx,
                    onClick = { onUpdate(layer.copy(style = style.copy(visualEffect = fx))) }
                )
            }
        }
        if (style.visualEffect != null) {
            VmValueSlider(
                label = tr("شدة التأثير", "Effect Intensity"),
                value = style.effectIntensity,
                valueText = "${(style.effectIntensity * 100).toInt()}%",
                valueRange = 0.05f..1f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(effectIntensity = it))) }
            )
        }

        // Bold toggle for text
        if (layer.type == com.example.videomix.domain.LayerType.TEXT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("خط عريض (Bold)", "Bold"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = style.bold,
                    onCheckedChange = { onUpdate(layer.copy(style = style.copy(bold = it))) }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Borders / Outlines
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("الحدود / الإطار", "Border / Outline"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = style.borderEnabled,
                onCheckedChange = { onUpdate(layer.copy(style = style.copy(borderEnabled = it))) }
            )
        }
        if (style.borderEnabled) {
            VmValueSlider(
                label = tr("سماكة الإطار", "Border Width"),
                value = style.borderWidthDp,
                valueText = String.format(Locale.US, "%.1f", style.borderWidthDp),
                valueRange = 1f..14f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(borderWidthDp = it))) }
            )
            ColorSwatchRow(
                selectedHex = style.borderColorHex,
                onSelect = { onUpdate(layer.copy(style = style.copy(borderColorHex = it))) }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Shadow
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("الظل", "Shadow"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = style.shadowEnabled,
                onCheckedChange = { onUpdate(layer.copy(style = style.copy(shadowEnabled = it))) }
            )
        }
        if (style.shadowEnabled) {
            VmValueSlider(
                label = tr("شفافية الظل", "Shadow Opacity"),
                value = style.shadowOpacity,
                valueText = "${(style.shadowOpacity * 100).toInt()}%",
                valueRange = 0.1f..1f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(shadowOpacity = it))) }
            )
            VmValueSlider(
                label = tr("تمويه الظل", "Shadow Blur"),
                value = style.shadowBlur,
                valueText = "${style.shadowBlur.toInt()} px",
                valueRange = 0f..32f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(shadowBlur = it))) }
            )
            VmValueSlider(
                label = tr("مسافة الظل", "Shadow Distance"),
                value = style.shadowDistance,
                valueText = "${style.shadowDistance.toInt()} px",
                valueRange = 0f..24f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(shadowDistance = it))) }
            )
            ColorSwatchRow(
                selectedHex = style.shadowColorHex,
                onSelect = { onUpdate(layer.copy(style = style.copy(shadowColorHex = it))) }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Glow
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("التوهج", "Glow"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = style.glowEnabled,
                onCheckedChange = { onUpdate(layer.copy(style = style.copy(glowEnabled = it))) }
            )
        }
        if (style.glowEnabled) {
            VmValueSlider(
                label = tr("شدة التوهج", "Glow Intensity"),
                value = style.glowIntensity,
                valueText = "${(style.glowIntensity * 100).toInt()}%",
                valueRange = 0.1f..1f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(glowIntensity = it))) }
            )
            VmValueSlider(
                label = tr("نطاق التوهج", "Glow Radius"),
                value = style.glowRadius,
                valueText = "${style.glowRadius.toInt()} px",
                valueRange = 4f..44f,
                onValueChange = { onUpdate(layer.copy(style = style.copy(glowRadius = it))) }
            )
            ColorSwatchRow(
                selectedHex = style.glowColorHex,
                onSelect = { onUpdate(layer.copy(style = style.copy(glowColorHex = it))) }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Size Envelope
        Text(
            text = tr("منحنى الحجم عبر زمن الطبقة", "Size Envelope (Start → Mid → End)"),
            style = MaterialTheme.typography.labelLarge
        )
        VmValueSlider(
            label = tr("البداية", "Start"),
            value = style.sizeEnvelopeStart,
            valueText = String.format(Locale.US, "%.2f×", style.sizeEnvelopeStart),
            valueRange = 0.4f..2.0f,
            onValueChange = { onUpdate(layer.copy(style = style.copy(sizeEnvelopeStart = it))) }
        )
        VmValueSlider(
            label = tr("المنتصف", "Mid"),
            value = style.sizeEnvelopeMid,
            valueText = String.format(Locale.US, "%.2f×", style.sizeEnvelopeMid),
            valueRange = 0.4f..2.0f,
            onValueChange = { onUpdate(layer.copy(style = style.copy(sizeEnvelopeMid = it))) }
        )
        VmValueSlider(
            label = tr("النهاية", "End"),
            value = style.sizeEnvelopeEnd,
            valueText = String.format(Locale.US, "%.2f×", style.sizeEnvelopeEnd),
            valueRange = 0.4f..2.0f,
            onValueChange = { onUpdate(layer.copy(style = style.copy(sizeEnvelopeEnd = it))) }
        )
    }
}

@Composable
fun LayerAnimationsControls(
    layer: EditorLayer,
    onUpdate: (EditorLayer) -> Unit
) {
    val isArabic = LocalIsArabic.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr("حركات الدخول والوسط والخروج", "Layer Animations (In / Overall / Out)"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )

        // In Animation
        Text(tr("حركة الدخول (In)", "In Animation"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(LayerInAnimation.entries) { anim ->
                VmChip(
                    label = anim.localizedLabel(isArabic),
                    selected = layer.inAnimation == anim,
                    onClick = { onUpdate(layer.copy(inAnimation = anim)) }
                )
            }
        }
        if (layer.inAnimation != LayerInAnimation.NONE) {
            VmValueSlider(
                label = tr("مدة الدخول", "In Duration"),
                value = layer.inDurationSec,
                valueText = String.format(Locale.US, "%.1fs", layer.inDurationSec),
                valueRange = 0.2f..2.5f,
                onValueChange = { onUpdate(layer.copy(inDurationSec = it)) }
            )
        }

        // Overall Animation
        Text(tr("حركة مستمرة (Overall)", "Overall Animation"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(LayerOverallAnimation.entries) { anim ->
                VmChip(
                    label = anim.localizedLabel(isArabic),
                    selected = layer.overallAnimation == anim,
                    onClick = { onUpdate(layer.copy(overallAnimation = anim)) }
                )
            }
        }
        if (layer.overallAnimation != LayerOverallAnimation.NONE) {
            VmValueSlider(
                label = tr("سرعة الحركة", "Overall Speed"),
                value = layer.overallSpeed,
                valueText = String.format(Locale.US, "%.2f×", layer.overallSpeed),
                valueRange = 0.3f..2.5f,
                onValueChange = { onUpdate(layer.copy(overallSpeed = it)) }
            )
            Text(tr("اتجاه الحركة (Direction)", "Animation Direction"), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                items(com.example.videomix.domain.AnimationDirection.entries) { dir ->
                    VmChip(
                        label = dir.localizedLabel(isArabic),
                        selected = layer.animationDirection == dir,
                        onClick = { onUpdate(layer.copy(animationDirection = dir)) }
                    )
                }
            }
        }

        // Out Animation
        Text(tr("حركة الخروج (Out)", "Out Animation"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(LayerOutAnimation.entries) { anim ->
                VmChip(
                    label = anim.localizedLabel(isArabic),
                    selected = layer.outAnimation == anim,
                    onClick = { onUpdate(layer.copy(outAnimation = anim)) }
                )
            }
        }
        if (layer.outAnimation != LayerOutAnimation.NONE) {
            VmValueSlider(
                label = tr("مدة الخروج", "Out Duration"),
                value = layer.outDurationSec,
                valueText = String.format(Locale.US, "%.1fs", layer.outDurationSec),
                valueRange = 0.2f..2.5f,
                onValueChange = { onUpdate(layer.copy(outDurationSec = it)) }
            )
        }

        // Easing Curve
        Text(tr("منحنى السلاسة (Easing)", "Easing Curve"), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(AnimationEasing.entries) { ease ->
                VmChip(
                    label = ease.localizedLabel(isArabic),
                    selected = layer.easing == ease,
                    onClick = { onUpdate(layer.copy(easing = ease)) }
                )
            }
        }
    }
}

@Composable
internal fun ColorSwatchRow(
    selectedHex: Long,
    colors: List<Long> = EffectColorSwatches,
    onSelect: (Long) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
        items(colors) { hex ->
            val selected = hex == selectedHex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 32.dp else 26.dp)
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
    Spacer(modifier = Modifier.height(2.dp))
}
