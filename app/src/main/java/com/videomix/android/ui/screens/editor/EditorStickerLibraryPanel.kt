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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.OpenSourceStickerItem
import com.videomix.android.data.OpenSourceStickerLibrary
import com.videomix.android.data.StickerCategory
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

/**
 * Rich offline Open-Source Sticker Library (100+ stickers inspired by Noto Emoji,
 * Microsoft Fluent Emoji, and OpenMoji) + crisp vector pill badges + bundled Lottie stickers.
 * Cleanly has ZERO star/favorite overlays and supports live Arabic/English search.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorStickerLibraryPanel(
    selectedStickerKey: String?,
    selectedAnimatedUri: String?,
    onSelectStaticSticker: (String) -> Unit,
    onSelectBundledLottie: (String) -> Unit,
    onImportAnimatedSticker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    val accentCoral = VideoMixTheme.colors.accentRose
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<StickerCategory?>(StickerCategory.BADGES) }

    val results = remember(searchQuery, selectedCategory) {
        if (searchQuery.isNotBlank()) {
            OpenSourceStickerLibrary.search(searchQuery, category = null)
        } else {
            OpenSourceStickerLibrary.byCategory(selectedCategory ?: StickerCategory.BADGES)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sticker_library_panel"),
        verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(tr("ابحث في مكتبة الملصقات...", "Search stickers...")) },
            leadingIcon = { Icon(VmIcons.Sparkle, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sticker_search_input")
        )

        if (searchQuery.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                items(StickerCategory.entries, key = { it.name }) { cat ->
                    VmChip(
                        label = "${cat.iconEmoji} ${if (isArabic) cat.labelAr else cat.labelEn}",
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }

        // Grid of 100+ offline open-source stickers & crisp pill badges
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            item {
                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("لا توجد ملصقات مطابقة للبحث", "No matching stickers found"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        maxItemsInEachRow = 4
                    ) {
                        results.forEach { item ->
                            val isSelected = selectedAnimatedUri == null && selectedStickerKey == item.key
                            StickerGridCell(
                                item = item,
                                selected = isSelected,
                                accentColor = accentCoral,
                                onClick = { onSelectStaticSticker(item.key) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

        Text(
            text = tr("ملصقات متحركة (Lottie)", "Animated Lottie Stickers"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
            items(AnimatedStickerStore.bundledLottieStickers, key = { it.id }) { bundled ->
                val uri = AnimatedStickerStore.assetUriFor(bundled)
                VmChip(
                    label = if (isArabic) bundled.labelAr else bundled.labelEn,
                    selected = selectedAnimatedUri == uri,
                    icon = VmIcons.Sparkle,
                    onClick = { onSelectBundledLottie(uri) }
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
                .testTag("sticker_import_button")
        )

        Text(
            text = tr(
                "مصادر مفتوحة المصدر: Google Noto Emoji (Apache 2.0) · Fluent Emoji (MIT) · OpenMoji (CC BY-SA 4.0)",
                "Open-source assets: Google Noto Emoji (Apache 2.0) · Fluent Emoji (MIT) · OpenMoji (CC BY-SA 4.0)"
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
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
