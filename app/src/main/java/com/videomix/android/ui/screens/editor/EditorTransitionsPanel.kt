package com.videomix.android.ui.screens.editor

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.OpenSourceTransitionsLibrary
import com.videomix.android.data.TransitionLibraryCategory
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.EditorTransitionOverride
import com.videomix.android.domain.EditorTransitionSettings
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

/**
 * Searchable, categorized Open-Source Transitions browser (modeled after gl-transitions · MIT).
 * Clean separation with ZERO favorite stars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenSourceTransitionsBrowser(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit
) {
    val isArabic = LocalIsArabic.current
    var category by remember { mutableStateOf(TransitionLibraryCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(category, searchQuery) {
        OpenSourceTransitionsLibrary.filter(category, searchQuery)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transitions_browser"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        Text(
            text = tr("مكتبة الانتقالات المفتوحة (${OpenSourceTransitionsLibrary.all.size})", "Open-Source Transitions (${OpenSourceTransitionsLibrary.all.size})"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = { Icon(VmIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            placeholder = { Text(tr("ابحث في الانتقالات...", "Search transitions..."), style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transitions_search_input"),
            shape = RoundedCornerShape(VmRadius.sm)
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(TransitionLibraryCategory.entries, key = { it.name }) { cat ->
                VmChip(
                    label = if (isArabic) cat.titleAr else cat.titleEn,
                    selected = cat == category,
                    onClick = { category = cat },
                    modifier = Modifier.testTag("transition_cat_${cat.name.lowercase()}")
                )
            }
        }

        Text(tr("مدة الانتقال السريعة", "Duration Presets"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            OpenSourceTransitionsLibrary.durationPresets.forEach { presetSec ->
                VmChip(
                    label = String.format(Locale.US, "%.1fs", presetSec),
                    selected = abs(draft.transitionSeconds - presetSec) < 0.08,
                    onClick = {
                        onDraftChange(
                            draft.copy(
                                transitionSeconds = presetSec.toDouble(),
                                defaultTransitionDurationSec = presetSec
                            )
                        )
                    },
                    modifier = Modifier.testTag("transition_dur_${presetSec}")
                )
            }
        }

        VmValueSlider(
            label = tr("مدة الانتقال الافتراضية", "Default Transition Duration"),
            value = draft.transitionSeconds.toFloat().coerceIn(0.1f, 2.0f),
            valueRange = 0.1f..2.0f,
            valueText = String.format(Locale.US, "%.1fs", draft.transitionSeconds),
            onValueChange = {
                onDraftChange(draft.copy(transitionSeconds = it.toDouble(), defaultTransitionDurationSec = it))
            }
        )

        if (draft.clips.size >= 2) {
            VmButton(
                label = tr("تطبيق على الكل", "Apply to All"),
                icon = VmIcons.Check,
                variant = VmButtonVariant.Tonal,
                compact = true,
                onClick = {
                    val durationSec = draft.transitionSeconds.coerceIn(0.1, 2.0)
                    val overrides = (0 until draft.clips.lastIndex).map { i ->
                        EditorTransitionOverride(
                            fromClipId = draft.clips[i].id,
                            toClipId = draft.clips[i + 1].id,
                            transition = draft.transition,
                            durationSeconds = durationSec
                        )
                    }
                    onDraftChange(draft.copy(transitionOverrides = overrides))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transitions_apply_all")
            )
        }

        val rows = filtered.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    rowItems.forEach { spec ->
                        TransitionPreviewCard(
                            transition = spec.transition,
                            label = if (isArabic) spec.titleAr else spec.titleEn,
                            subtitle = spec.glslName,
                            selected = draft.transition == spec.transition,
                            onClick = {
                                onDraftChange(
                                    draft.copy(
                                        transition = spec.transition,
                                        transitionSeconds = spec.defaultDurationSec.toDouble(),
                                        defaultTransitionDurationSec = spec.defaultDurationSec
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transition_tile_${spec.id}")
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Text(
            text = OpenSourceTransitionsLibrary.SOURCE_ATTRIBUTION,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )

        VmStatusBanner(
            tone = VmStatusTone.Info,
            text = tr(
                "اضغط على الوصلة الدائرية بين أي مقطعين في الخط الزمني لتخصيص انتقال منفصل.",
                "Tap the connector circle between any two clips on the timeline to override per boundary."
            )
        )
    }
}

@Composable
fun TransitionPreviewCard(
    transition: EditorTransition,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    val infinite = rememberInfiniteTransition(label = "tx_${transition.name}")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350),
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
                .height(74.dp)
                .clip(RoundedCornerShape(topStart = VmRadius.sm, topEnd = VmRadius.sm))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(vmColors.heroStart, vmColors.heroAccentGlow)))
                    .graphicsLayer {
                        when (transition) {
                            EditorTransition.PUSH -> translationX = -progress * size.width
                            EditorTransition.CUBE_3D -> {
                                rotationY = -progress * 80f
                                translationX = -progress * size.width * 0.45f
                                cameraDistance = 12f * density
                            }
                            EditorTransition.FLIP_3D -> {
                                rotationY = progress * 180f
                                alpha = if (progress < 0.5f) 1f else 0f
                                cameraDistance = 12f * density
                            }
                            EditorTransition.GLITCH_MEMORIES -> {
                                translationX = sin(progress * 26f) * 8f
                            }
                            else -> Unit
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(VmIcons.Sun, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(vmColors.accentTeal, Color(0xFF28B5A5))))
                    .graphicsLayer {
                        when (transition) {
                            EditorTransition.FADE,
                            EditorTransition.DISSOLVE,
                            EditorTransition.BLUR,
                            EditorTransition.DREAMY,
                            EditorTransition.LIGHT_LEAK,
                            EditorTransition.DIP_BLACK,
                            EditorTransition.DIP_WHITE,
                            EditorTransition.FLASH -> alpha = progress
                            EditorTransition.SLIDE,
                            EditorTransition.PUSH -> translationX = (1f - progress) * size.width
                            EditorTransition.WIPE,
                            EditorTransition.DIRECTIONAL_WIPE -> scaleX = progress.coerceAtLeast(0.01f)
                            EditorTransition.WINDOW_SLICE -> {
                                alpha = (progress * 1.4f).coerceIn(0f, 1f)
                                scaleX = (0.35f + 0.65f * progress)
                            }
                            EditorTransition.SPLIT_HORIZONTAL -> scaleY = progress.coerceAtLeast(0.01f)
                            EditorTransition.ZOOM,
                            EditorTransition.CROSS_ZOOM -> {
                                alpha = progress
                                val s = if (transition == EditorTransition.CROSS_ZOOM) 1.55f - 0.55f * progress else 1.25f - 0.25f * progress
                                scaleX = s
                                scaleY = s
                            }
                            EditorTransition.SPIN,
                            EditorTransition.SWIRL -> {
                                alpha = progress
                                rotationZ = (1f - progress) * if (transition == EditorTransition.SWIRL) 160f else 75f
                                scaleX = 0.7f + 0.3f * progress
                                scaleY = 0.7f + 0.3f * progress
                            }
                            EditorTransition.CUBE_3D -> {
                                rotationY = (1f - progress) * 80f
                                translationX = (1f - progress) * size.width * 0.45f
                                cameraDistance = 12f * density
                            }
                            EditorTransition.DOORWAY -> {
                                val s = 0.6f + 0.4f * progress
                                scaleX = s
                                scaleY = s
                                alpha = progress
                            }
                            EditorTransition.PAGE_CURL -> {
                                translationX = (1f - progress) * size.width * 0.6f
                                rotationY = (1f - progress) * -55f
                                alpha = progress.coerceIn(0.1f, 1f)
                                cameraDistance = 10f * density
                            }
                            EditorTransition.FLIP_3D -> {
                                rotationY = (progress - 1f) * 180f
                                alpha = if (progress >= 0.5f) 1f else 0f
                                cameraDistance = 12f * density
                            }
                            EditorTransition.CIRCLE_CROP,
                            EditorTransition.RADIAL,
                            EditorTransition.HEART,
                            EditorTransition.RIPPLE -> {
                                alpha = (progress * 1.15f).coerceIn(0f, 1f)
                                scaleX = 0.4f + 0.6f * progress
                                scaleY = 0.4f + 0.6f * progress
                            }
                            EditorTransition.PIXELIZE -> alpha = progress
                            EditorTransition.GLITCH_MEMORIES -> {
                                alpha = progress
                                translationX = -sin(progress * 26f) * 10f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(VmIcons.Landscape, contentDescription = null, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(26.dp))
            }

            when (transition) {
                EditorTransition.FLASH, EditorTransition.DIP_WHITE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha((1f - abs(progress - 0.5f) * 2f).coerceIn(0f, 0.78f))
                            .background(Color.White)
                    )
                }
                EditorTransition.DIP_BLACK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha((1f - abs(progress - 0.5f) * 2f).coerceIn(0f, 0.92f))
                            .background(Color.Black)
                    )
                }
                EditorTransition.LIGHT_LEAK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha((1f - abs(progress - 0.5f) * 2f).coerceIn(0f, 0.7f))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFFB703), Color(0xFFFB7185), Color.Transparent)))
                    )
                }
                EditorTransition.RIPPLE -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = progress * (size.minDimension * 0.75f)
                        drawCircle(Color.White.copy(alpha = 0.65f * (1f - progress * 0.5f)), radius = r, style = Stroke(width = 3f))
                        if (r > 12f) drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.6f, style = Stroke(width = 2f))
                    }
                }
                EditorTransition.PIXELIZE -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 12.dp.toPx()
                        val a = (1f - abs(progress - 0.5f) * 2f) * 0.45f
                        var x = 0f
                        while (x < size.width) {
                            var y = 0f
                            while (y < size.height) {
                                if (((x / step).toInt() + (y / step).toInt()) % 2 == 0) {
                                    drawRect(Color.White.copy(alpha = a), Offset(x, y), Size(step, step))
                                }
                                y += step
                            }
                            x += step
                        }
                    }
                }
                EditorTransition.HEART -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = size.minDimension * (0.18f + 0.38f * progress)
                        val cx = size.width / 2f
                        val cy = size.height / 2f + s * 0.1f
                        val p = Path().apply {
                            moveTo(cx, cy + s * 0.7f)
                            cubicTo(cx - s * 1.2f, cy, cx - s * 0.7f, cy - s * 0.9f, cx, cy - s * 0.25f)
                            cubicTo(cx + s * 0.7f, cy - s * 0.9f, cx + s * 1.2f, cy, cx, cy + s * 0.7f)
                            close()
                        }
                        drawPath(p, Color.White.copy(alpha = 0.45f), style = Stroke(width = 2.5f))
                    }
                }
                EditorTransition.RADIAL -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.35f),
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = true
                        )
                    }
                }
                else -> Unit
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VmSpacing.xs, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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
