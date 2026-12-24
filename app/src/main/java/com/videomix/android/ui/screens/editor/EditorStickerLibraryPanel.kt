package com.videomix.android.ui.screens.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.BundledLottiePack
import com.videomix.android.data.BundledLottieSticker
import com.videomix.android.data.OpenSourceStickerItem
import com.videomix.android.data.OpenSourceStickerLibrary
import com.videomix.android.data.StickerPackDef
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.coroutines.delay

private enum class StickerPackFilter {
    ALL,
    ANIMATED,
    STATIC,
    MOST_ITEMS
}

private sealed class StickerPackRowItem(val id: String, val itemCount: Int, val isAnimated: Boolean) {
    data class Animated(val pack: BundledLottiePack, val items: List<BundledLottieSticker>) :
        StickerPackRowItem(pack.id, items.size, isAnimated = true)

    data class Static(val pack: StickerPackDef, val items: List<OpenSourceStickerItem>) :
        StickerPackRowItem(pack.id, items.size, isAnimated = false)
}

/**
 * Pack-list browser for static & animated open-source stickers:
 * - Clean header with back navigation, centered title, and filter/sort icon (`الكل`, `متحرك`, `ثابت`, `حسب العدد`)
 * - Rounded gradient collage thumbnails for static packs & live Lottie previews for animated packs
 * - Zero premium crown badges and zero favorite stars
 * - All stickers work 100% offline in live preview and Media3 export
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorStickerLibraryPanel(
    selectedStickerKey: String?,
    selectedAnimatedUri: String?,
    onSelectStaticSticker: (String) -> Unit,
    onSelectBundledLottie: (String) -> Unit,
    onImportAnimatedSticker: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentIndigo = VideoMixTheme.colors.accentPrimary
    val accentTeal = VideoMixTheme.colors.accentTeal
    val accentRose = VideoMixTheme.colors.accentRose

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(StickerPackFilter.ALL) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var activePackId by remember { mutableStateOf<String?>(null) }

    val allPacks = remember {
        val animated = AnimatedStickerStore.bundledLottiePacks.map { pack ->
            StickerPackRowItem.Animated(pack, AnimatedStickerStore.stickersInPack(pack.id))
        }
        val staticList = OpenSourceStickerLibrary.staticPacks.map { pack ->
            StickerPackRowItem.Static(pack, OpenSourceStickerLibrary.stickersForPack(pack))
        }
        // Classic static pack first (like reference), then animated packs, then remaining static packs
        val classic = staticList.firstOrNull { it.pack.id == "pack_classic" }
        val restStatic = staticList.filterNot { it.pack.id == "pack_classic" }
        buildList {
            if (classic != null) add(classic)
            addAll(animated)
            addAll(restStatic)
        }
    }

    val activePack = remember(activePackId, allPacks) {
        activePackId?.let { id -> allPacks.firstOrNull { it.id == id } }
    }

    if (activePack != null) {
        BackHandler { activePackId = null }
    }

    val filteredPacks = remember(allPacks, filterMode) {
        val base = when (filterMode) {
            StickerPackFilter.ALL -> allPacks
            StickerPackFilter.ANIMATED -> allPacks.filter { it.isAnimated }
            StickerPackFilter.STATIC -> allPacks.filter { !it.isAnimated }
            StickerPackFilter.MOST_ITEMS -> allPacks.sortedByDescending { it.itemCount }
        }
        base
    }

    // Search results across BOTH static stickers and animated Lottie stickers when user types a query
    val staticSearchResults = remember(searchQuery, activePack) {
        if (searchQuery.isBlank()) {
            (activePack as? StickerPackRowItem.Static)?.items.orEmpty()
        } else {
            val q = searchQuery.trim().lowercase()
            val pool = if (activePack is StickerPackRowItem.Static) activePack.items else OpenSourceStickerLibrary.allStickers
            pool.filter { item ->
                item.displayLabelAr.lowercase().contains(q) ||
                    item.displayLabelEn.lowercase().contains(q) ||
                    (item.badgeText?.lowercase()?.contains(q) == true) ||
                    (item.emoji?.contains(q) == true)
            }
        }
    }

    val animatedSearchResults = remember(searchQuery, activePack) {
        if (searchQuery.isBlank()) {
            (activePack as? StickerPackRowItem.Animated)?.items.orEmpty()
        } else {
            val q = searchQuery.trim().lowercase()
            val pool = if (activePack is StickerPackRowItem.Animated) activePack.items else AnimatedStickerStore.bundledLottieStickers
            pool.filter { item ->
                item.labelAr.lowercase().contains(q) ||
                    item.labelEn.lowercase().contains(q) ||
                    item.id.lowercase().contains(q)
            }
        }
    }

    val headerTitle = when (activePack) {
        is StickerPackRowItem.Animated -> if (isArabic) activePack.pack.titleAr else activePack.pack.titleEn
        is StickerPackRowItem.Static -> if (isArabic) activePack.pack.titleAr else activePack.pack.titleEn
        null -> tr("ملصقات", "Stickers")
    }

    // Shared animation clock driving live Lottie previews inside the picker (only active while visible)
    var animClockMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(activePack, filterMode, searchQuery) {
        val needsLiveTick = activePack is StickerPackRowItem.Animated ||
            (activePack == null && filterMode != StickerPackFilter.STATIC) ||
            (searchQuery.isNotBlank() && animatedSearchResults.isNotEmpty())
        if (needsLiveTick) {
            while (true) {
                delay(66L) // ~15 fps smooth lightweight thumbnail preview
                animClockMs = (animClockMs + 66L) % 60_000L
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sticker_library_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        // Header row matching reference screenshot (`<` | `ملصقات` | Sort/Filter icon)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activePack != null || onBack != null) {
                IconButton(
                    onClick = {
                        if (activePack != null) {
                            activePackId = null
                            searchQuery = ""
                        } else {
                            onBack?.invoke()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sticker_header_back")
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }

            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = { sortMenuExpanded = true },
                    enabled = activePack == null,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sticker_filter_sort_button")
                ) {
                    Icon(
                        imageVector = VmIcons.Sort,
                        contentDescription = tr("تصفية وترتيب الحزم", "Filter & sort packs"),
                        tint = if (activePack != null) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                        } else if (filterMode != StickerPackFilter.ALL) {
                            accentTeal
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    listOf(
                        StickerPackFilter.ALL to tr("الكل (ثابت ومتحرك)", "All (Static & Animated)"),
                        StickerPackFilter.ANIMATED to tr("ملصقات متحركة (Lottie)", "Animated (Lottie)"),
                        StickerPackFilter.STATIC to tr("ملصقات ثابتة", "Static Packs"),
                        StickerPackFilter.MOST_ITEMS to tr("الأكثر عدداً", "Most Stickers")
                    ).forEach { (mode, label) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (filterMode == mode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (filterMode == mode) accentTeal else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                filterMode = mode
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    if (activePack == null) {
                        tr("ابحث في الملصقات الثابتة والمتحركة...", "Search static & animated stickers...")
                    } else {
                        tr("ابحث داخل هذه الحزمة...", "Search in this pack...")
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = VmIcons.Sparkle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accentIndigo
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sticker_search_input")
        )

        // Content area: adaptive Pack List Browser OR Split-Pane Master-Detail (matching reference video frame_06)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useSplitPane = maxWidth >= 300.dp && activePack != null && searchQuery.isBlank()
            if (useSplitPane) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact side pack list allowing 1-tap switching between packs
                    LazyColumn(
                        modifier = Modifier
                            .width(106.dp)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f))
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredPacks, key = { "side_${it.id}" }) { rowItem ->
                            val isSelectedPack = rowItem.id == activePackId
                            CompactSidePackItem(
                                rowItem = rowItem,
                                isArabic = isArabic,
                                selected = isSelectedPack,
                                animClockMs = animClockMs,
                                accentTeal = accentTeal,
                                accentIndigo = accentIndigo,
                                onClick = { activePackId = rowItem.id }
                            )
                        }
                    }

                    // Generous sticker grid for the active pack (static or live animated Lottie)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        if (animatedSearchResults.isNotEmpty()) {
                            item {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 3
                                ) {
                                    animatedSearchResults.forEach { bundled ->
                                        val uri = AnimatedStickerStore.assetUriFor(bundled)
                                        LottieStickerGridCell(
                                            sticker = bundled,
                                            isArabic = isArabic,
                                            selected = selectedAnimatedUri == uri,
                                            animClockMs = animClockMs,
                                            accentColor = accentTeal,
                                            onClick = { onSelectBundledLottie(uri) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                        if (staticSearchResults.isNotEmpty()) {
                            item {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 3
                                ) {
                                    staticSearchResults.forEach { item ->
                                        val isSelected = selectedAnimatedUri == null && selectedStickerKey == item.key
                                        StickerGridCell(
                                            item = item,
                                            selected = isSelected,
                                            accentColor = accentRose,
                                            onClick = { onSelectStaticSticker(item.key) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activePack == null && searchQuery.isBlank()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredPacks, key = { it.id }) { rowItem ->
                        StickerPackRow(
                            rowItem = rowItem,
                            isArabic = isArabic,
                            animClockMs = animClockMs,
                            accentTeal = accentTeal,
                            accentIndigo = accentIndigo,
                            onClick = { activePackId = rowItem.id }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.16f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            } else {
                // Narrow screen pack detail OR live search across all static & animated stickers
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    if (animatedSearchResults.isNotEmpty()) {
                        if (searchQuery.isNotBlank() && activePack == null) {
                            item {
                                Text(
                                    text = tr("ملصقات متحركة (Lottie)", "Animated Stickers (Lottie)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTeal
                                )
                            }
                        }
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 4
                            ) {
                                animatedSearchResults.forEach { bundled ->
                                    val uri = AnimatedStickerStore.assetUriFor(bundled)
                                    LottieStickerGridCell(
                                        sticker = bundled,
                                        isArabic = isArabic,
                                        selected = selectedAnimatedUri == uri,
                                        animClockMs = animClockMs,
                                        accentColor = accentTeal,
                                        onClick = { onSelectBundledLottie(uri) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (staticSearchResults.isNotEmpty()) {
                        if (searchQuery.isNotBlank() && activePack == null) {
                            item {
                                Text(
                                    text = tr("ملصقات ثابتة", "Static Stickers"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentIndigo
                                )
                            }
                        }
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                maxItemsInEachRow = 4
                            ) {
                                staticSearchResults.forEach { item ->
                                    val isSelected = selectedAnimatedUri == null && selectedStickerKey == item.key
                                    StickerGridCell(
                                        item = item,
                                        selected = isSelected,
                                        accentColor = accentRose,
                                        onClick = { onSelectStaticSticker(item.key) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (animatedSearchResults.isEmpty() && staticSearchResults.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("لا توجد ملصقات مطابقة للبحث", "No matching stickers found"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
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
                .testTag("sticker_import_button")
        )

        Text(
            text = tr(
                "مصادر مفتوحة المصدر: Google Noto Emoji (Apache 2.0) · Fluent Emoji (MIT) · OpenMoji (CC BY-SA 4.0) · Lottie",
                "Open-source packs: Google Noto Emoji (Apache 2.0) · Fluent Emoji (MIT) · OpenMoji (CC BY-SA 4.0) · Lottie"
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactSidePackItem(
    rowItem: StickerPackRowItem,
    isArabic: Boolean,
    selected: Boolean,
    animClockMs: Long,
    accentTeal: Color,
    accentIndigo: Color,
    onClick: () -> Unit
) {
    val title = when (rowItem) {
        is StickerPackRowItem.Animated -> if (isArabic) rowItem.pack.titleAr else rowItem.pack.titleEn
        is StickerPackRowItem.Static -> if (isArabic) rowItem.pack.titleAr else rowItem.pack.titleEn
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) accentIndigo.copy(alpha = 0.22f)
                else Color.Transparent
            )
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) accentIndigo else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 6.dp)
            .testTag("sticker_side_pack_${rowItem.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        when (rowItem) {
            is StickerPackRowItem.Animated -> AnimatedPackThumbnail(
                pack = rowItem.pack,
                items = rowItem.items,
                animClockMs = animClockMs,
                badgeColor = accentTeal
            )
            is StickerPackRowItem.Static -> StaticPackThumbnail(pack = rowItem.pack)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StickerPackRow(
    rowItem: StickerPackRowItem,
    isArabic: Boolean,
    animClockMs: Long,
    accentTeal: Color,
    accentIndigo: Color,
    onClick: () -> Unit
) {
    val title = when (rowItem) {
        is StickerPackRowItem.Animated -> if (isArabic) rowItem.pack.titleAr else rowItem.pack.titleEn
        is StickerPackRowItem.Static -> if (isArabic) rowItem.pack.titleAr else rowItem.pack.titleEn
    }
    val typeLabel = if (rowItem.isAnimated) {
        tr("متحرك · Lottie", "Animated · Lottie")
    } else {
        tr("ثابت", "Static")
    }
    val countLabel = if (isArabic) {
        "${rowItem.itemCount} ملصق · $typeLabel"
    } else {
        "${rowItem.itemCount} stickers · $typeLabel"
    }
    val accent = when (rowItem) {
        is StickerPackRowItem.Animated -> Color(rowItem.pack.accentHex)
        is StickerPackRowItem.Static -> Color(rowItem.pack.accentHex)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("sticker_pack_row_${rowItem.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Rounded pack preview thumbnail (zero crowns, zero stars)
        when (rowItem) {
            is StickerPackRowItem.Animated -> {
                AnimatedPackThumbnail(
                    pack = rowItem.pack,
                    items = rowItem.items,
                    animClockMs = animClockMs,
                    badgeColor = accentTeal
                )
            }
            is StickerPackRowItem.Static -> {
                StaticPackThumbnail(pack = rowItem.pack)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (rowItem.isAnimated) accentTeal.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(VmRadius.pill))
                .background(
                    if (rowItem.isAnimated) accent.copy(alpha = 0.16f)
                    else accentIndigo.copy(alpha = 0.12f)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (rowItem.isAnimated) tr("متحرك", "GIF/FX") else "${rowItem.itemCount}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = if (rowItem.isAnimated) accent else accentIndigo
            )
        }
    }
}

@Composable
private fun StaticPackThumbnail(pack: StickerPackDef) {
    Box(
        modifier = Modifier
            .size(width = 78.dp, height = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(pack.bgStartHex), Color(pack.bgEndHex))
                )
            )
            .border(
                width = 1.dp,
                color = Color(pack.accentHex).copy(alpha = 0.28f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 5.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (pack.isBadgePreview) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniPillChip(pack.previewTokens.getOrElse(0) { "جديد" }, Color(0xFFE11D48))
                    MiniPillChip(pack.previewTokens.getOrElse(1) { "PRO" }, Color(0xFF0D9488))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniPillChip(pack.previewTokens.getOrElse(2) { "LIVE" }, Color(0xFF7C3AED))
                    MiniPillChip(pack.previewTokens.getOrElse(3) { "VIP" }, Color(0xFF0284C7))
                }
            }
        } else {
            val tokens = pack.previewTokens.take(6)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tokens.take(3).forEach { emoji ->
                        Text(text = emoji, fontSize = 13.sp, maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tokens.drop(3).take(3).forEach { emoji ->
                        Text(text = emoji, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPillChip(text: String, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            fontSize = 7.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun AnimatedPackThumbnail(
    pack: BundledLottiePack,
    items: List<BundledLottieSticker>,
    animClockMs: Long,
    badgeColor: Color
) {
    val context = LocalContext.current
    val previewPair = items.take(2)
    Box(
        modifier = Modifier
            .size(width = 78.dp, height = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(pack.bgStartHex), Color(pack.bgEndHex))
                )
            )
            .border(
                width = 1.dp,
                color = Color(pack.accentHex).copy(alpha = 0.42f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            previewPair.forEachIndexed { idx, sticker ->
                val uri = remember(sticker.assetPath) { AnimatedStickerStore.assetUriFor(sticker) }
                val bmp: Bitmap? = remember(uri, animClockMs / 100L) {
                    AnimatedStickerStore.renderStickerFrame(
                        context = context,
                        type = AnimatedStickerType.LOTTIE,
                        uriString = uri,
                        localMs = animClockMs + idx * 350L,
                        loop = true,
                        speed = 1f,
                        targetSizePx = 72
                    )
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = sticker.labelEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(32.dp)
                    )
                } else {
                    Icon(
                        imageVector = VmIcons.Sparkle,
                        contentDescription = sticker.labelEn,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LottieStickerGridCell(
    sticker: BundledLottieSticker,
    isArabic: Boolean,
    selected: Boolean,
    animClockMs: Long,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uri = remember(sticker.assetPath) { AnimatedStickerStore.assetUriFor(sticker) }
    val bmp: Bitmap? = remember(uri, animClockMs / 66L) {
        AnimatedStickerStore.renderStickerFrame(
            context = context,
            type = AnimatedStickerType.LOTTIE,
            uriString = uri,
            localMs = animClockMs,
            loop = true,
            speed = 1f,
            targetSizePx = 112
        )
    }

    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(
                if (selected) accentColor.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(VmRadius.sm)
            )
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("lottie_sticker_item_${sticker.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = if (isArabic) sticker.labelAr else sticker.labelEn,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = VmIcons.Sparkle,
                    contentDescription = if (isArabic) sticker.labelAr else sticker.labelEn,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = if (isArabic) sticker.labelAr else sticker.labelEn,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StickerGridCell(
    item: OpenSourceStickerItem,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .aspectRatio(1.0f)
            .clip(RoundedCornerShape(VmRadius.sm))
            .background(
                if (selected) accentColor.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(VmRadius.sm)
            )
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("sticker_item_${item.key.hashCode()}"),
        contentAlignment = Alignment.Center
    ) {
        if (item.badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(VmRadius.pill))
                    .background(Color(item.badgeBgHex))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(item.badgeFgHex),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (item.isLegacyVector) {
            val tint = when (item.key) {
                "star" -> Color(0xFFFFD166)
                "heart" -> Color(0xFFFF5C8A)
                "sparkle" -> Color(0xFF67E8F9)
                "bolt" -> Color(0xFFFDE047)
                "crown" -> Color(0xFFFBBF24)
                "flame" -> Color(0xFFFB923C)
                "arrow" -> Color(0xFF38BDF8)
                "badge" -> Color(0xFF34D399)
                else -> Color.White
            }
            Icon(
                imageVector = VmIcons.forSticker(item.key),
                contentDescription = item.displayLabelEn,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Text(
                text = item.emoji.orEmpty(),
                fontSize = 26.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
