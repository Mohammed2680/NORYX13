package com.videomix.android.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.EditorTransitionSettings
import com.videomix.android.ui.designsystem.VmBottomSheet
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs

enum class TransitionApplyScope { THIS_BOUNDARY, ALL_BOUNDARIES }

private enum class TransitionCategory(val ar: String, val en: String) {
    FADE("تلاشي", "Fade"),
    MOVEMENT("حركة", "Movement"),
    GEOMETRIC("هندسي", "Geometric"),
    SPECIAL("خاص", "Special"),
    CREATIVE("إبداعي", "Creative")
}

private fun categoryOf(t: EditorTransition?): TransitionCategory = when (t) {
    EditorTransition.FADE, EditorTransition.DISSOLVE, null -> TransitionCategory.FADE
    EditorTransition.SLIDE, EditorTransition.PUSH -> TransitionCategory.MOVEMENT
    EditorTransition.WIPE -> TransitionCategory.GEOMETRIC
    EditorTransition.BLUR, EditorTransition.FLASH -> TransitionCategory.SPECIAL
    EditorTransition.ZOOM, EditorTransition.SPIN -> TransitionCategory.CREATIVE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitionPickerSheet(
    boundaryIndex: Int,
    initialSettings: EditorTransitionSettings,
    onDismiss: () -> Unit,
    onApply: (EditorTransitionSettings, TransitionApplyScope) -> Unit
) {
    val isArabic = LocalIsArabic.current

    var selected by remember {
        mutableStateOf(if (initialSettings.isEnabled) initialSettings.transition else null)
    }
    var category by remember { mutableStateOf(categoryOf(selected)) }
    var duration by remember {
        mutableDoubleStateOf(
            if (initialSettings.isEnabled) initialSettings.durationSeconds.coerceIn(0.1, 2.0) else 0.6
        )
    }
    var scope by remember { mutableStateOf(TransitionApplyScope.THIS_BOUNDARY) }

    val categoryItems = remember(category) {
        EditorTransition.entries.filter { categoryOf(it) == category }
    }

    VmBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("انتقال الوصلة ${boundaryIndex + 1}", "Transition · boundary ${boundaryIndex + 1}"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(VmIcons.Close, contentDescription = tr("إغلاق", "Close"))
                }
            }
            Text(
                text = "${tr("الاختيار الحالي", "Current selection")}: ${
                    selected?.localizedLabel(isArabic) ?: tr("بدون تأثير", "No effect")
                }",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                items(TransitionCategory.entries) { cat ->
                    VmChip(
                        label = if (isArabic) cat.ar else cat.en,
                        selected = cat == category,
                        onClick = { category = cat }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                categoryItems.forEach { t ->
                    TransitionPreviewTile(
                        transition = t,
                        label = t.localizedLabel(isArabic),
                        selected = t == selected,
                        onClick = { selected = t },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (categoryItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Text(tr("تطبيق على", "Apply to"), style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                VmChip(
                    label = tr("هذه الوصلة", "This boundary"),
                    selected = scope == TransitionApplyScope.THIS_BOUNDARY,
                    onClick = { scope = TransitionApplyScope.THIS_BOUNDARY }
                )
                VmChip(
                    label = tr("كل الوصلات", "All boundaries"),
                    selected = scope == TransitionApplyScope.ALL_BOUNDARIES,
                    onClick = { scope = TransitionApplyScope.ALL_BOUNDARIES }
                )
            }

            VmValueSlider(
                label = tr("مدة الانتقال", "Transition duration"),
                value = duration.toFloat(),
                valueRange = 0.1f..2.0f,
                valueText = String.format(Locale.US, "%.1fs", duration),
                enabled = selected != null,
                onValueChange = { duration = it.toDouble() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(tr("إلغاء", "Cancel"))
                }
                Spacer(Modifier.width(VmSpacing.xs))
                VmButton(
                    label = tr("بدون تأثير", "No effect"),
                    variant = VmButtonVariant.Secondary,
                    icon = VmIcons.Block,
                    compact = true,
                    onClick = { onApply(EditorTransitionSettings(null, 0.0), scope) }
                )
                Spacer(Modifier.width(VmSpacing.xs))
                VmButton(
                    label = tr("تطبيق", "Apply"),
                    icon = VmIcons.Check,
                    compact = true,
                    onClick = {
                        onApply(
                            EditorTransitionSettings(selected, if (selected == null) 0.0 else duration),
                            scope
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun TransitionPreviewTile(
    transition: EditorTransition,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    val infinite = rememberInfiniteTransition(label = "tx")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tx_p"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(vmColors.surfaceSunken)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else vmColors.cardBorderSubtle,
                shape = RoundedCornerShape(VmRadius.sm)
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(topStart = VmRadius.sm, topEnd = VmRadius.sm))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(vmColors.heroStart, vmColors.heroAccentGlow)))
                    .graphicsLayer {
                        if (transition == EditorTransition.PUSH) translationX = -progress * size.width
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(VmIcons.Sun, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(30.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(vmColors.accentTeal, Color(0xFF28B5A5))))
                    .graphicsLayer {
                        when (transition) {
                            EditorTransition.FADE, EditorTransition.DISSOLVE, EditorTransition.BLUR -> alpha = progress
                            EditorTransition.SLIDE, EditorTransition.PUSH -> translationX = (1f - progress) * size.width
                            EditorTransition.WIPE -> scaleX = progress.coerceAtLeast(0.01f)
                            EditorTransition.ZOOM -> {
                                alpha = progress
                                val s = 1.25f - 0.25f * progress
                                scaleX = s
                                scaleY = s
                            }
                            EditorTransition.SPIN -> {
                                alpha = progress
                                rotationZ = (1f - progress) * 70f
                            }
                            EditorTransition.FLASH -> alpha = progress
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(VmIcons.Landscape, contentDescription = null, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(30.dp))
            }
            if (transition == EditorTransition.FLASH) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha((1f - abs(progress - 0.5f) * 2f).coerceIn(0f, 0.6f))
                        .background(Color.White)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = VmIcons.Success,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(VmSizes.iconXs)
                )
            }
        }
    }
}
