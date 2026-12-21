package com.videomix.android.ui.screens.editor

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import java.util.Locale

private enum class EffectBrowserCategory(
    val labelAr: String,
    val labelEn: String,
    val effects: List<EditorEffect>,
    val accentStart: Long,
    val accentEnd: Long
) {
    FAVORITES("مفضل", "Favorites", emptyList(), 0xFFFFD60A, 0xFFFFA800),
    BASIC("التأثيرات الأساسية", "Basic Effects", listOf(EditorEffect.BLUR, EditorEffect.PIXELATE), 0xFF90A4AE, 0xFF546E7A),
    MOTION("هز وحركة", "Shake & Motion", listOf(EditorEffect.SHAKE, EditorEffect.HORROR_SHAKE, EditorEffect.SWING, EditorEffect.ZOOM, EditorEffect.POP_OUT), 0xFF4FC3F7, 0xFF0288D1),
    COLOR("اللون والضوء", "Color & Light", listOf(EditorEffect.COLOR_INVERT, EditorEffect.COLOR_ISOLATION, EditorEffect.AUTO_HDR, EditorEffect.GLOW, EditorEffect.LIGHT_FLASH, EditorEffect.VIGNETTE, EditorEffect.FADE), 0xFFAB47BC, 0xFF5E35B1),
    DISTORT("تموج ومرايا", "Warp & Mirror", listOf(EditorEffect.RIPPLE, EditorEffect.FISHEYE, EditorEffect.MIRROR, EditorEffect.MIRROR_WARP, EditorEffect.WAVE_WARP, EditorEffect.SLICE), 0xFF26A69A, 0xFF00695C),
    DIGITAL("رقمي وفيلم", "Digital & VHS", listOf(EditorEffect.GLITCH, EditorEffect.RGB_SPLIT, EditorEffect.VHS, EditorEffect.FILM_GRAIN, EditorEffect.OUTLINE, EditorEffect.SHARPEN), 0xFFFF7043, 0xFFD84315)
}

/**
 * Screenshot-matched 2-column Visual Effects Browser (`تأثير`):
 * - Start column: scrollable category list with stylized square thumbnails & titles
 * - End column: preview card grid for the selected category with live favorite star toggles
 * - Sort icon in header switches between All / Active-first / Alphabetical
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorEffectsBrowser(
    draft: EditorDraft,
    favoriteEffects: Set<String>,
    onToggleFavorite: (EditorEffect) -> Unit,
    onDraftChange: (EditorDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    var selectedCategory by remember { mutableStateOf(EffectBrowserCategory.BASIC) }
    var sortAlpha by remember { mutableStateOf(false) }

    val displayedEffects = remember(selectedCategory, favoriteEffects, sortAlpha, isArabic) {
        val raw = if (selectedCategory == EffectBrowserCategory.FAVORITES) {
            EditorEffect.entries.filter { favoriteEffects.contains(it.name) }
        } else {
            selectedCategory.effects
        }
        if (sortAlpha) raw.sortedBy { it.localizedLabel(isArabic) } else raw
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("effects_browser"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        // Header row: title + sort/filter icon matching screenshots 225209..225239
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("تأثير", "Effects"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { sortAlpha = !sortAlpha },
                modifier = Modifier.testTag("effects_sort_button")
            ) {
                Icon(
                    imageVector = VmIcons.Sort,
                    contentDescription = tr("ترتيب التأثيرات", "Sort effects"),
                    tint = if (sortAlpha) accentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        // 2-column split matching reference screenshots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            // Start column: Categories list
            LazyColumn(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxSize()
                    .testTag("effects_categories_list"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(EffectBrowserCategory.entries, key = { it.name }) { cat ->
                    val isSelected = selectedCategory == cat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                else Color.Transparent
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("effect_cat_${cat.name.lowercase(Locale.US)}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EffectCategoryThumb(
                            category = cat,
                            modifier = Modifier.size(40.dp)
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

            // End column: Effect preview tiles grid for selected category
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxSize()
                    .padding(start = VmSpacing.xs, top = 4.dp)
            ) {
                if (displayedEffects.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = VmIcons.StarOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr("اضغط على النجمة لإضافة تأثيرات للمفضلة", "Tap a star to favorite effects"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                maxItemsInEachRow = 2
                            ) {
                                displayedEffects.forEach { effect ->
                                    val active = if (effect == EditorEffect.BLUR) {
                                        draft.effects.contains(EditorEffect.BLUR) || draft.blurMode != BlurMode.NONE
                                    } else {
                                        draft.effects.contains(effect)
                                    }
                                    val isFav = favoriteEffects.contains(effect.name)
                                    EffectPreviewTile(
                                        effect = effect,
                                        label = effect.localizedLabel(isArabic),
                                        active = active,
                                        isFavorite = isFav,
                                        accentColor = accentCoral,
                                        onClick = {
                                            val next = draft.effects.toMutableSet()
                                            if (active) {
                                                next.remove(effect)
                                                val nextBlur = if (effect == EditorEffect.BLUR) BlurMode.NONE else draft.blurMode
                                                onDraftChange(draft.copy(effects = next, blurMode = nextBlur))
                                            } else {
                                                next.add(effect)
                                                val nextBlur = if (effect == EditorEffect.BLUR && draft.blurMode == BlurMode.NONE) {
                                                    BlurMode.FULL_FRAME
                                                } else draft.blurMode
                                                onDraftChange(draft.copy(effects = next, blurMode = nextBlur))
                                            }
                                        },
                                        onToggleFavorite = { onToggleFavorite(effect) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Intensity slider when any effect is active
        if (draft.effects.isNotEmpty()) {
            VmValueSlider(
                label = tr("شدة التأثير", "Effect Intensity"),
                value = draft.effectIntensity.toFloat(),
                valueRange = 0f..1f,
                valueText = "${(draft.effectIntensity * 100).toInt()}%",
                onValueChange = { onDraftChange(draft.copy(effectIntensity = it.toDouble())) }
            )
        }
    }
}

@Composable
private fun EffectCategoryThumb(
    category: EffectBrowserCategory,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(category.accentStart), Color(category.accentEnd))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when (category) {
            EffectBrowserCategory.FAVORITES -> {
                Icon(
                    imageVector = VmIcons.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            EffectBrowserCategory.BASIC -> {
                // Stylized mosaic preview matching screenshot 225209
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 4
                    val cw = size.width / cols
                    val ch = size.height / cols
                    for (r in 0 until cols) {
                        for (c in 0 until cols) {
                            val shade = 0.25f + ((r * 3 + c * 5) % 7) * 0.08f
                            drawRect(
                                color = Color.White.copy(alpha = shade),
                                topLeft = Offset(c * cw, r * ch),
                                size = Size(cw, ch)
                            )
                        }
                    }
                }
            }
            else -> {
                Icon(
                    imageVector = when (category) {
                        EffectBrowserCategory.MOTION -> VmIcons.ZoomIn
                        EffectBrowserCategory.COLOR -> VmIcons.Palette
                        EffectBrowserCategory.DISTORT -> VmIcons.Blur
                        EffectBrowserCategory.DIGITAL -> VmIcons.MagicFx
                        else -> VmIcons.Sparkle
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EffectPreviewTile(
    effect: EditorEffect,
    label: String,
    active: Boolean,
    isFavorite: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick)
            .testTag("effect_tile_${effect.name.lowercase(Locale.US)}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(
                    Brush.linearGradient(effectGradient(effect))
                )
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) accentColor else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(VmRadius.sm)
                )
        ) {
            if (effect == EditorEffect.PIXELATE) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 5
                    val cw = size.width / cols
                    val ch = size.height / cols
                    for (r in 0 until cols) {
                        for (c in 0 until cols) {
                            if (c >= 2) {
                                val alpha = 0.12f + ((r + c * 3) % 5) * 0.09f
                                drawRect(
                                    color = Color.White.copy(alpha = alpha),
                                    topLeft = Offset(c * cw, r * ch),
                                    size = Size(cw, ch)
                                )
                            }
                        }
                    }
                }
            }
            // Active check indicator
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor),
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
            // Favorite star toggle (48dp touch area via IconButton)
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("effect_fav_${effect.name.lowercase(Locale.US)}")
            ) {
                Icon(
                    imageVector = if (isFavorite) VmIcons.Star else VmIcons.StarOutline,
                    contentDescription = tr("مفضل", "Favorite"),
                    tint = if (isFavorite) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun effectGradient(effect: EditorEffect): List<Color> = when (effect) {
    EditorEffect.BLUR -> listOf(Color(0xFF607D8B), Color(0xFFCFD8DC))
    EditorEffect.PIXELATE -> listOf(Color(0xFF455A64), Color(0xFF90A4AE))
    EditorEffect.SHAKE, EditorEffect.HORROR_SHAKE -> listOf(Color(0xFF1565C0), Color(0xFF4FC3F7))
    EditorEffect.COLOR_INVERT -> listOf(Color(0xFF4A148C), Color(0xFFE040FB))
    EditorEffect.GLOW, EditorEffect.LIGHT_FLASH -> listOf(Color(0xFFF57F17), Color(0xFFFFEE58))
    EditorEffect.GLITCH, EditorEffect.RGB_SPLIT -> listOf(Color(0xFFD50000), Color(0xFF00E5FF))
    EditorEffect.VHS, EditorEffect.FILM_GRAIN -> listOf(Color(0xFF4E342E), Color(0xFFA1887F))
    EditorEffect.RIPPLE, EditorEffect.WAVE_WARP -> listOf(Color(0xFF00695C), Color(0xFF4DB6AC))
    EditorEffect.FISHEYE, EditorEffect.MIRROR, EditorEffect.MIRROR_WARP -> listOf(Color(0xFF283593), Color(0xFF7986CB))
    EditorEffect.AUTO_HDR, EditorEffect.SHARPEN -> listOf(Color(0xFF2E7D32), Color(0xFF81C784))
    EditorEffect.OUTLINE, EditorEffect.SLICE -> listOf(Color(0xFF37474F), Color(0xFFFF7043))
    else -> listOf(Color(0xFF424242), Color(0xFF757575))
}
