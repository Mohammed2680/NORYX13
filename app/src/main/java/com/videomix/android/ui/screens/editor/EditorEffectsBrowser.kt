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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.OpenSourceEffectsCatalog
import com.videomix.android.domain.BlurMode
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorEffect
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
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
    BASIC("التأثيرات الأساسية", "Basic Effects", listOf(EditorEffect.BLUR, EditorEffect.PIXELATE), 0xFF90A4AE, 0xFF546E7A),
    GITHUB_GLSL(
        "مكتبة جيت هاب (GPU)",
        "GitHub GLSL",
        OpenSourceEffectsCatalog.allEffects,
        0xFF00ACC1,
        0xFF6A1B9A
    ),
    MOTION(
        "هز وحركة",
        "Shake & Motion",
        listOf(
            EditorEffect.SHAKE,
            EditorEffect.HORROR_SHAKE,
            EditorEffect.OVERALL_ANIMATION,
            EditorEffect.SWING,
            EditorEffect.ZOOM,
            EditorEffect.POP_OUT,
            EditorEffect.MOVING_LAYOUT
        ),
        0xFF4FC3F7,
        0xFF0288D1
    ),
    MASKS(
        "أقنعة ومكبر",
        "Masks & Optics",
        listOf(
            EditorEffect.SHAPE_MASK,
            EditorEffect.LINEAR_MASK,
            EditorEffect.MAGNIFIER,
            EditorEffect.CUBE_3D,
            EditorEffect.VIGNETTE
        ),
        0xFFEC407A,
        0xFFAD1457
    ),
    COLOR(
        "اللون والضوء",
        "Color & Light",
        listOf(
            EditorEffect.COLOR_INVERT,
            EditorEffect.GOOD_VIBES,
            EditorEffect.COLOR_ISOLATION,
            EditorEffect.AUTO_HDR,
            EditorEffect.GLOW,
            EditorEffect.LIGHT_FLASH,
            EditorEffect.FADE
        ),
        0xFFAB47BC,
        0xFF5E35B1
    ),
    DISTORT(
        "تموج ومرايا",
        "Warp & Mirror",
        listOf(
            EditorEffect.RIPPLE,
            EditorEffect.FISHEYE,
            EditorEffect.MIRROR,
            EditorEffect.MIRROR_WARP,
            EditorEffect.WAVE_WARP,
            EditorEffect.SLICE
        ),
        0xFF26A69A,
        0xFF00695C
    ),
    DIGITAL(
        "رقمي وفيلم",
        "Digital & VHS",
        listOf(
            EditorEffect.GLITCH,
            EditorEffect.RGB_SPLIT,
            EditorEffect.VHS,
            EditorEffect.FILM_GRAIN,
            EditorEffect.OUTLINE,
            EditorEffect.SHARPEN
        ),
        0xFFFF7043,
        0xFFD84315
    )
}

private val EffectColorSwatches = listOf(
    0xFF8B5CF6L, 0xFFFFF59DL, 0xFF00E5FFL, 0xFFFF4081L,
    0xFF4CAF50L, 0xFFFF7043L, 0xFFFFFFFFL, 0xFF2196F3L
)

private val ScaleCapableEffects = setOf(
    EditorEffect.BLUR,
    EditorEffect.PIXELATE,
    EditorEffect.MAGNIFIER,
    EditorEffect.OUTLINE,
    EditorEffect.RIPPLE,
    EditorEffect.WAVE_WARP,
    EditorEffect.SLICE,
    EditorEffect.FISHEYE
) + OpenSourceEffectsCatalog.entries.filter { it.isScaleCapable }.map { it.effect }

private val SpeedCapableEffects = setOf(
    EditorEffect.SHAKE,
    EditorEffect.HORROR_SHAKE,
    EditorEffect.SWING,
    EditorEffect.POP_OUT,
    EditorEffect.OVERALL_ANIMATION,
    EditorEffect.MOVING_LAYOUT,
    EditorEffect.GLITCH,
    EditorEffect.RGB_SPLIT,
    EditorEffect.RIPPLE,
    EditorEffect.WAVE_WARP,
    EditorEffect.LIGHT_FLASH,
    EditorEffect.CUBE_3D,
    EditorEffect.VHS,
    EditorEffect.FILM_GRAIN
) + OpenSourceEffectsCatalog.entries.filter { it.isSpeedCapable }.map { it.effect }

private val ColorCapableEffects = setOf(
    EditorEffect.GLOW,
    EditorEffect.OUTLINE,
    EditorEffect.GOOD_VIBES
) + OpenSourceEffectsCatalog.entries.filter { it.isColorCapable }.map { it.effect }

/**
 * Clean 2-column Visual Effects Browser (`تأثير`) with ZERO star/favorite overlays:
 * - Tapping any effect tile opens its dedicated Options sub-view where users can enable/disable it,
 *   add it as an independent timeline effect layer, and tune real parameters (intensity, radius/block size,
 *   animation speed, and accent color).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorEffectsBrowser(
    draft: EditorDraft,
    onDraftChange: (EditorDraft) -> Unit,
    onAddEffectAsLayer: (EditorEffect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    var selectedCategory by remember { mutableStateOf(EffectBrowserCategory.BASIC) }
    var sortAlpha by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var focusedEffect by remember { mutableStateOf<EditorEffect?>(null) }

    val activeFocused = focusedEffect
    if (activeFocused != null) {
        EffectOptionsSubView(
            effect = activeFocused,
            draft = draft,
            accentColor = accentCoral,
            onBack = { focusedEffect = null },
            onDraftChange = onDraftChange,
            onAddAsLayer = { onAddEffectAsLayer(activeFocused) },
            modifier = modifier
        )
        return
    }

    val displayedEffects = remember(selectedCategory, sortAlpha, searchQuery, isArabic) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val raw = if (q.isEmpty()) {
            selectedCategory.effects
        } else {
            val osMatches = OpenSourceEffectsCatalog.search(q) { it.localizedLabel(isArabic) }.map { it.effect }.toSet()
            EditorEffect.entries.filter { fx ->
                fx in osMatches ||
                    fx.localizedLabel(isArabic).lowercase(Locale.US).contains(q) ||
                    fx.name.lowercase(Locale.US).contains(q)
            }
        }
        if (sortAlpha) raw.sortedBy { it.localizedLabel(isArabic) } else raw
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("effects_browser"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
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
            if (draft.effects.isNotEmpty()) {
                Text(
                    text = tr("${draft.effects.size} مفعّل", "${draft.effects.size} active"),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentCoral,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = VmSpacing.xs)
                )
            }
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

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(tr("بحث في التأثيرات ومكتبة جيت هاب…", "Search effects & GitHub shaders…"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(VmIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(VmIcons.Close, contentDescription = tr("مسح البحث", "Clear search"), modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("effects_search_input")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxSize()
                    .testTag("effects_categories_list"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(EffectBrowserCategory.entries, key = { it.name }) { cat ->
                    val isSelected = selectedCategory == cat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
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

            LazyColumn(
                modifier = Modifier
                    .weight(0.56f)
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
                        displayedEffects.forEach { effect ->
                            val active = if (effect == EditorEffect.BLUR) {
                                draft.effects.contains(EditorEffect.BLUR) || draft.blurMode == BlurMode.FULL_FRAME
                            } else {
                                draft.effects.contains(effect)
                            }
                            EffectPreviewTile(
                                effect = effect,
                                label = effect.localizedLabel(isArabic),
                                active = active,
                                accentColor = accentCoral,
                                onClick = { focusedEffect = effect },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectOptionsSubView(
    effect: EditorEffect,
    draft: EditorDraft,
    accentColor: Color,
    onBack: () -> Unit,
    onDraftChange: (EditorDraft) -> Unit,
    onAddAsLayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val isActive = if (effect == EditorEffect.BLUR) {
        draft.effects.contains(EditorEffect.BLUR) || draft.blurMode == BlurMode.FULL_FRAME
    } else {
        draft.effects.contains(effect)
    }

    val toggleEffect: (Boolean) -> Unit = { enable ->
        val next = draft.effects.toMutableSet()
        if (enable) {
            next.add(effect)
            val nextBlur = if (effect == EditorEffect.BLUR && draft.blurMode == BlurMode.NONE) {
                BlurMode.FULL_FRAME
            } else draft.blurMode
            onDraftChange(draft.copy(effects = next, blurMode = nextBlur))
        } else {
            next.remove(effect)
            val nextBlur = if (effect == EditorEffect.BLUR && draft.blurMode == BlurMode.FULL_FRAME) {
                BlurMode.NONE
            } else draft.blurMode
            onDraftChange(draft.copy(effects = next, blurMode = nextBlur))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("effect_options_subview"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Header with Back button + Effect Title + Remove/Clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("effect_options_back")
            ) {
                Icon(
                    imageVector = VmIcons.Back,
                    contentDescription = tr("رجوع", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(VmRadius.xs))
                    .background(Brush.linearGradient(effectGradient(effect)))
            ) {
                EffectTileGlyph(effect = effect, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(VmSpacing.xs))
            Text(
                text = effect.localizedLabel(isArabic),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isActive) {
                IconButton(
                    onClick = { toggleEffect(false) },
                    modifier = Modifier.testTag("effect_options_remove")
                ) {
                    Icon(
                        imageVector = VmIcons.Delete,
                        contentDescription = tr("إزالة التأثير", "Remove effect"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        val openMeta = remember(effect) { OpenSourceEffectsCatalog.find(effect) }
        if (openMeta != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                    .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${openMeta.sourceRepo} · ${openMeta.license}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = if (isArabic) openMeta.descriptionAr else openMeta.descriptionEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Primary apply / add as independent timeline layer actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            VmButton(
                label = if (isActive) tr("مفعّل على الفيديو", "Active on Video") else tr("تطبيق على الفيديو", "Apply to Video"),
                icon = if (isActive) VmIcons.Check else VmIcons.MagicFx,
                variant = if (isActive) VmButtonVariant.Primary else VmButtonVariant.Tonal,
                compact = true,
                onClick = { toggleEffect(!isActive) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("effect_options_toggle_apply")
            )
            VmButton(
                label = tr("إضافة كطبقة", "Add as Layer"),
                icon = VmIcons.Layers,
                variant = VmButtonVariant.Secondary,
                compact = true,
                onClick = onAddAsLayer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("effect_options_add_layer")
            )
        }

        // Strength / Intensity slider
        VmValueSlider(
            label = tr("الشدة", "Strength"),
            value = draft.effectIntensity.toFloat(),
            valueRange = 0.05f..1f,
            valueText = "${(draft.effectIntensity * 100).toInt()}%",
            onValueChange = { nextVal ->
                val nextEffects = if (!isActive) draft.effects + effect else draft.effects
                val nextBlurStrength = if (effect == EditorEffect.BLUR) (nextVal * 30.0).coerceIn(2.0, 30.0) else draft.blurStrength
                onDraftChange(
                    draft.copy(
                        effects = nextEffects,
                        effectIntensity = nextVal.toDouble(),
                        blurStrength = nextBlurStrength
                    )
                )
            }
        )

        // Scale / Radius / Block size slider for supported effects
        if (effect in ScaleCapableEffects) {
            val scaleLabel = when (effect) {
                EditorEffect.BLUR -> tr("نصف قطر التمويه", "Blur Radius")
                EditorEffect.PIXELATE -> tr("حجم المربعات", "Block Size")
                EditorEffect.MAGNIFIER -> tr("تكبير العدسة", "Lens Scale")
                EditorEffect.OUTLINE -> tr("سُمك الحد", "Edge Thickness")
                EditorEffect.SLICE -> tr("عرض الشرائح", "Slice Width")
                else -> tr("المقياس / التكرار", "Scale")
            }
            VmValueSlider(
                label = scaleLabel,
                value = draft.effectBlockSize,
                valueRange = 0.1f..1f,
                valueText = "${(draft.effectBlockSize * 100).toInt()}%",
                onValueChange = { nextScale ->
                    val nextEffects = if (!isActive) draft.effects + effect else draft.effects
                    val nextBlur = if (effect == EditorEffect.BLUR) (nextScale * 30.0).coerceIn(2.0, 30.0) else draft.blurStrength
                    onDraftChange(
                        draft.copy(
                            effects = nextEffects,
                            effectBlockSize = nextScale,
                            blurStrength = nextBlur
                        )
                    )
                }
            )
        }

        // Speed slider for animated / kinetic effects
        if (effect in SpeedCapableEffects) {
            VmValueSlider(
                label = tr("السرعة", "Speed"),
                value = draft.effectSpeed,
                valueRange = 0.2f..3.0f,
                valueText = String.format(Locale.US, "%.1f×", draft.effectSpeed),
                onValueChange = { nextSpd ->
                    val nextEffects = if (!isActive) draft.effects + effect else draft.effects
                    onDraftChange(draft.copy(effects = nextEffects, effectSpeed = nextSpd))
                }
            )
        }

        // Accent color swatches for glow/outline/vibe effects
        if (effect in ColorCapableEffects) {
            Text(
                text = tr("لون التأثير", "Effect Color"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items(EffectColorSwatches) { hex ->
                    val selected = draft.effectAccentColorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                val nextEffects = if (!isActive) draft.effects + effect else draft.effects
                                onDraftChange(draft.copy(effects = nextEffects, effectAccentColorHex = hex))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) accentColor else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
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
        if (category == EffectBrowserCategory.BASIC) {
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
        } else {
            Icon(
                imageVector = when (category) {
                    EffectBrowserCategory.GITHUB_GLSL -> VmIcons.Sparkle
                    EffectBrowserCategory.MOTION -> VmIcons.ZoomIn
                    EffectBrowserCategory.MASKS -> VmIcons.AspectRatio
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

@Composable
private fun EffectPreviewTile(
    effect: EditorEffect,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 80.dp)
            .clickable(onClick = onClick)
            .testTag("effect_tile_${effect.name.lowercase(Locale.US)}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f)
                .clip(RoundedCornerShape(VmRadius.sm))
                .background(Brush.linearGradient(effectGradient(effect)))
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) accentColor else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(VmRadius.sm)
                )
        ) {
            EffectTileGlyph(effect = effect, modifier = Modifier.fillMaxSize())
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Check,
                        contentDescription = tr("مفعّل", "Active"),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EffectTileGlyph(effect: EditorEffect, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (effect) {
            EditorEffect.PIXELATE -> {
                val cols = 5
                val cw = w / cols
                val ch = h / cols
                for (r in 0 until cols) {
                    for (c in 0 until cols) {
                        if (c >= 2) {
                            val a = 0.14f + ((r + c * 3) % 5) * 0.09f
                            drawRect(Color.White.copy(alpha = a), Offset(c * cw, r * ch), Size(cw, ch))
                        }
                    }
                }
            }
            EditorEffect.BLUR -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.48f), Color.Transparent), Offset(cx, cy), w * 0.55f),
                    radius = w * 0.55f,
                    center = Offset(cx, cy)
                )
            }
            EditorEffect.SHAPE_MASK -> {
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = minOf(w, h) * 0.46f, center = Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.35f), radius = minOf(w, h) * 0.28f, center = Offset(cx, cy))
            }
            EditorEffect.LINEAR_MASK -> {
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent, Color.Black.copy(alpha = 0.58f))),
                    size = size
                )
            }
            EditorEffect.VIGNETTE -> {
                drawRect(
                    brush = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)), Offset(cx, cy), maxOf(w, h) * 0.62f),
                    size = size
                )
            }
            EditorEffect.MAGNIFIER -> {
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = minOf(w, h) * 0.28f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.5f)
                )
                drawLine(Color.White.copy(alpha = 0.8f), Offset(cx + minOf(w, h) * 0.2f, cy + minOf(w, h) * 0.2f), Offset(cx + minOf(w, h) * 0.38f, cy + minOf(w, h) * 0.38f), strokeWidth = 3.5f)
            }
            EditorEffect.VHS, EditorEffect.SLICE -> {
                var y = 6f
                while (y < h) {
                    drawLine(Color.Black.copy(alpha = 0.24f), Offset(0f, y), Offset(w, y), 2f)
                    y += 8f
                }
            }
            EditorEffect.MIRROR, EditorEffect.MIRROR_WARP -> {
                drawLine(Color.White.copy(alpha = 0.5f), Offset(cx, 0f), Offset(cx, h), 2.5f)
            }
            EditorEffect.CUBE_3D, EditorEffect.MOVING_LAYOUT -> {
                val pad = minOf(w, h) * 0.22f
                drawRect(Color.White.copy(alpha = 0.65f), Offset(pad, pad), Size(w - pad * 2f, h - pad * 2f), style = Stroke(2.5f))
                drawRect(Color.White.copy(alpha = 0.3f), Offset(pad + 8f, pad - 5f), Size(w - pad * 2f, h - pad * 2f), style = Stroke(2f))
            }
            EditorEffect.RIPPLE, EditorEffect.WAVE_WARP -> {
                drawCircle(Color.White.copy(alpha = 0.42f), minOf(w, h) * 0.18f, Offset(cx, cy), style = Stroke(2.2f))
                drawCircle(Color.White.copy(alpha = 0.28f), minOf(w, h) * 0.34f, Offset(cx, cy), style = Stroke(2f))
            }
            EditorEffect.OUTLINE -> {
                drawRect(Color.White.copy(alpha = 0.85f), Offset(6f, 6f), Size(w - 12f, h - 12f), style = Stroke(3f))
            }
            EditorEffect.HALFTONE -> {
                for (r in 0..3) {
                    for (c in 0..4) {
                        val rad = 2.5f + ((r + c) % 3) * 1.4f
                        drawCircle(Color.White.copy(alpha = 0.72f), rad, Offset((c + 0.5f) * w / 5f, (r + 0.5f) * h / 4f))
                    }
                }
            }
            EditorEffect.CROSSHATCH -> {
                var d = -h
                while (d < w + h) {
                    drawLine(Color.White.copy(alpha = 0.45f), Offset(d, 0f), Offset(d + h, h), 1.6f)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(d, h), Offset(d + h, 0f), 1.4f)
                    d += 14f
                }
            }
            EditorEffect.SWIRL -> {
                drawCircle(Color.White.copy(alpha = 0.65f), minOf(w, h) * 0.16f, Offset(cx, cy), style = Stroke(2.2f))
                drawCircle(Color.White.copy(alpha = 0.45f), minOf(w, h) * 0.30f, Offset(cx, cy), style = Stroke(2.2f))
                drawCircle(Color.White.copy(alpha = 0.25f), minOf(w, h) * 0.44f, Offset(cx, cy), style = Stroke(2.2f))
            }
            EditorEffect.KALEIDOSCOPE -> {
                val rad = minOf(w, h) * 0.46f
                for (i in 0 until 6) {
                    val a = i * 60.0 * Math.PI / 180.0
                    drawLine(Color.White.copy(alpha = 0.68f), Offset(cx, cy), Offset(cx + (kotlin.math.cos(a) * rad).toFloat(), cy + (kotlin.math.sin(a) * rad).toFloat()), 2f)
                }
            }
            EditorEffect.EMBOSS, EditorEffect.SKETCH -> {
                drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.18f, h * 0.72f), Offset(w * 0.5f, h * 0.22f), 3f)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.5f, h * 0.22f), Offset(w * 0.82f, h * 0.72f), 3f)
            }
            EditorEffect.POSTERIZE -> {
                drawRect(Color.White.copy(alpha = 0.25f), Offset.Zero, Size(w / 3f, h))
                drawRect(Color.White.copy(alpha = 0.50f), Offset(w / 3f, 0f), Size(w / 3f, h))
                drawRect(Color.White.copy(alpha = 0.75f), Offset(w * 2f / 3f, 0f), Size(w / 3f, h))
            }
            EditorEffect.SOLARIZE -> {
                drawCircle(Color.Black.copy(alpha = 0.42f), minOf(w, h) * 0.28f, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.75f), minOf(w, h) * 0.15f, Offset(cx, cy))
            }
            EditorEffect.ZOOM_BLUR -> {
                drawRect(
                    brush = Brush.radialGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.52f)), Offset(cx, cy), maxOf(w, h) * 0.6f),
                    size = size
                )
            }
            else -> Unit
        }
    }
}

private fun effectGradient(effect: EditorEffect): List<Color> = when (effect) {
    EditorEffect.BLUR -> listOf(Color(0xFF607D8B), Color(0xFFCFD8DC))
    EditorEffect.PIXELATE -> listOf(Color(0xFF455A64), Color(0xFF90A4AE))
    EditorEffect.SHAKE, EditorEffect.HORROR_SHAKE, EditorEffect.OVERALL_ANIMATION -> listOf(Color(0xFF1565C0), Color(0xFF4FC3F7))
    EditorEffect.COLOR_INVERT -> listOf(Color(0xFF4A148C), Color(0xFFE040FB))
    EditorEffect.GOOD_VIBES -> listOf(Color(0xFF00ACC1), Color(0xFF80DEEA))
    EditorEffect.SHAPE_MASK, EditorEffect.LINEAR_MASK -> listOf(Color(0xFFAD1457), Color(0xFFF48FB1))
    EditorEffect.MAGNIFIER -> listOf(Color(0xFF33691E), Color(0xFFAED581))
    EditorEffect.CUBE_3D, EditorEffect.MOVING_LAYOUT -> listOf(Color(0xFF311B92), Color(0xFF9575CD))
    EditorEffect.GLOW, EditorEffect.LIGHT_FLASH -> listOf(Color(0xFFF57F17), Color(0xFFFFEE58))
    EditorEffect.GLITCH, EditorEffect.RGB_SPLIT -> listOf(Color(0xFFD50000), Color(0xFF00E5FF))
    EditorEffect.VHS, EditorEffect.FILM_GRAIN -> listOf(Color(0xFF4E342E), Color(0xFFA1887F))
    EditorEffect.RIPPLE, EditorEffect.WAVE_WARP -> listOf(Color(0xFF00695C), Color(0xFF4DB6AC))
    EditorEffect.FISHEYE, EditorEffect.MIRROR, EditorEffect.MIRROR_WARP -> listOf(Color(0xFF283593), Color(0xFF7986CB))
    EditorEffect.AUTO_HDR, EditorEffect.SHARPEN -> listOf(Color(0xFF2E7D32), Color(0xFF81C784))
    EditorEffect.OUTLINE, EditorEffect.SLICE -> listOf(Color(0xFF37474F), Color(0xFFFF7043))
    EditorEffect.HALFTONE -> listOf(Color(0xFF1E293B), Color(0xFF38BDF8))
    EditorEffect.CROSSHATCH -> listOf(Color(0xFF3E2723), Color(0xFFD7CCC8))
    EditorEffect.SWIRL -> listOf(Color(0xFF6A1B9A), Color(0xFFEC407A))
    EditorEffect.KALEIDOSCOPE -> listOf(Color(0xFF00838F), Color(0xFF7C4DFF))
    EditorEffect.EMBOSS -> listOf(Color(0xFF546E7A), Color(0xFFB0BEC5))
    EditorEffect.SKETCH -> listOf(Color(0xFF424242), Color(0xFFE0E0E0))
    EditorEffect.SEPIA -> listOf(Color(0xFF5D4037), Color(0xFFD7A86E))
    EditorEffect.POSTERIZE -> listOf(Color(0xFF1D4ED8), Color(0xFFF59E0B))
    EditorEffect.SOLARIZE -> listOf(Color(0xFF701A75), Color(0xFF22D3EE))
    EditorEffect.ZOOM_BLUR -> listOf(Color(0xFF0F172A), Color(0xFF6366F1))
    else -> listOf(Color(0xFF424242), Color(0xFF757575))
}
