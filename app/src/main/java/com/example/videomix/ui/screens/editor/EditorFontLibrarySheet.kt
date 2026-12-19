package com.example.videomix.ui.screens.editor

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videomix.data.FontLibraryFilter
import com.example.videomix.data.FontManager
import com.example.videomix.data.FontScript
import com.example.videomix.data.ImportedFontRecord
import com.example.videomix.ui.designsystem.VmBadge
import com.example.videomix.ui.designsystem.VmBottomSheet
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.l10n.tr

@Composable
fun EditorFontLibrarySheet(
    selectedFontRef: String,
    sampleText: String,
    importedFonts: List<ImportedFontRecord>,
    onSelectFont: (fontRef: String) -> Unit,
    onImportFontClick: () -> Unit,
    onRenameImportedFont: (ImportedFontRecord, String) -> Unit,
    onDeleteImportedFont: (ImportedFontRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(FontLibraryFilter.ALL) }
    var renameTarget by remember { mutableStateOf<ImportedFontRecord?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val missingCurrent = remember(selectedFontRef, importedFonts) {
        FontManager.isFontMissing(context, selectedFontRef, importedFonts)
    }

    val filteredBuiltins = remember(activeFilter) {
        when (activeFilter) {
            FontLibraryFilter.ALL -> FontManager.builtinFonts
            FontLibraryFilter.ARABIC -> FontManager.builtinFonts.filter { it.script == FontScript.ARABIC }
            FontLibraryFilter.ENGLISH -> FontManager.builtinFonts.filter { it.script == FontScript.ENGLISH }
            FontLibraryFilter.LOCAL -> emptyList()
        }
    }
    val showLocal = activeFilter == FontLibraryFilter.ALL || activeFilter == FontLibraryFilter.LOCAL

    VmBottomSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("مكتبة الخطوط", "Font Library"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "${FontManager.builtinFonts.size} خطًا مدمجًا + ${importedFonts.size} محلي",
                            "${FontManager.builtinFonts.size} built-in + ${importedFonts.size} local"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VmButton(
                    label = tr("استيراد خط", "Import"),
                    icon = VmIcons.Upload,
                    compact = true,
                    onClick = onImportFontClick,
                    modifier = Modifier.testTag("import_font_button")
                )
            }

            if (missingCurrent) {
                Spacer(modifier = Modifier.height(VmSpacing.xs))
                VmStatusBanner(
                    text = tr(
                        "الخط المحلي المحدد لهذا المشروع مفقود أو تم حذفه. تم استخدام خط بديل مؤقتًا.",
                        "The imported font used here is missing or deleted. A fallback font is active."
                    ),
                    tone = VmStatusTone.Warning
                )
            }

            Spacer(modifier = Modifier.height(VmSpacing.sm))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    VmChip(
                        label = tr("الكل", "All"),
                        selected = activeFilter == FontLibraryFilter.ALL,
                        onClick = { activeFilter = FontLibraryFilter.ALL }
                    )
                }
                item {
                    VmChip(
                        label = tr("خطوط عربية", "Arabic"),
                        selected = activeFilter == FontLibraryFilter.ARABIC,
                        onClick = { activeFilter = FontLibraryFilter.ARABIC }
                    )
                }
                item {
                    VmChip(
                        label = tr("خطوط إنجليزية", "English"),
                        selected = activeFilter == FontLibraryFilter.ENGLISH,
                        onClick = { activeFilter = FontLibraryFilter.ENGLISH }
                    )
                }
                item {
                    VmChip(
                        label = tr("محلية (${importedFonts.size})", "Local (${importedFonts.size})"),
                        selected = activeFilter == FontLibraryFilter.LOCAL,
                        onClick = { activeFilter = FontLibraryFilter.LOCAL }
                    )
                }
            }

            Spacer(modifier = Modifier.height(VmSpacing.sm))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                contentPadding = PaddingValues(bottom = VmSpacing.md)
            ) {
                if (showLocal && importedFonts.isNotEmpty()) {
                    item {
                        Text(
                            text = tr("الخطوط المستوردة (.ttf / .otf)", "Imported local fonts (.ttf / .otf)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(importedFonts, key = { it.id }) { rec ->
                        val resolved = remember(rec.ref, importedFonts) {
                            FontManager.resolve(context, rec.ref, importedFonts)
                        }
                        val selected = selectedFontRef == rec.ref
                        FontPreviewRow(
                            displayName = rec.displayName,
                            category = rec.format,
                            badge = if (resolved.isMissingFallback) tr("مفقود", "Missing") else tr("محلي", "Local"),
                            previewText = sampleText.ifBlank { "مرحباً · VideoMix" },
                            fontFamily = resolved.fontFamily,
                            fontWeight = FontWeight.Normal,
                            selected = selected,
                            onSelect = {
                                onSelectFont(rec.ref)
                                onDismiss()
                            },
                            trailingActions = {
                                IconButton(
                                    onClick = {
                                        renameTarget = rec
                                        renameInput = rec.displayName
                                    }
                                ) {
                                    Icon(
                                        imageVector = VmIcons.Edit,
                                        contentDescription = tr("إعادة تسمية", "Rename"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteImportedFont(rec) }
                                ) {
                                    Icon(
                                        imageVector = VmIcons.Delete,
                                        contentDescription = tr("حذف الخط", "Delete font"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }
                } else if (activeFilter == FontLibraryFilter.LOCAL && importedFonts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VmRadius.md))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(VmSpacing.lg),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = VmIcons.Font,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tr("لا توجد خطوط محلية مستوردة بعد", "No imported local fonts yet"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = tr(
                                        "اضغط «استيراد خط» لاختيار ملفات .ttf أو .otf من جهازك.",
                                        "Tap Import to add .ttf or .otf fonts from your device."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (filteredBuiltins.isNotEmpty()) {
                    item {
                        Text(
                            text = when (activeFilter) {
                                FontLibraryFilter.ARABIC -> tr("خطوط عربية احترافية", "Arabic Typefaces")
                                FontLibraryFilter.ENGLISH -> tr("خطوط إنجليزية احترافية", "English Typefaces")
                                else -> tr("الخطوط المدمجة", "Built-in Typefaces")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(filteredBuiltins, key = { it.id }) { def ->
                        val resolved = remember(def.ref) {
                            FontManager.resolve(context, def.ref, importedFonts)
                        }
                        val previewStr = if (sampleText.isNotBlank()) {
                            sampleText
                        } else if (def.script == FontScript.ARABIC) {
                            def.sampleArabic
                        } else {
                            def.sampleEnglish
                        }
                        FontPreviewRow(
                            displayName = def.displayName,
                            category = def.category,
                            badge = if (def.script == FontScript.ARABIC) "AR" else "EN",
                            previewText = previewStr,
                            fontFamily = resolved.fontFamily,
                            fontWeight = def.defaultWeight,
                            selected = selectedFontRef == def.ref,
                            onSelect = {
                                onSelectFont(def.ref)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    val target = renameTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(tr("إعادة تسمية الخط", "Rename Font")) },
            text = {
                VmTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = tr("اسم الخط", "Font name"),
                    leadingIcon = VmIcons.Font
                )
            },
            confirmButton = {
                VmButton(
                    label = tr("حفظ", "Save"),
                    compact = true,
                    enabled = renameInput.isNotBlank(),
                    onClick = {
                        onRenameImportedFont(target, renameInput.trim())
                        renameTarget = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(tr("إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun FontPreviewRow(
    displayName: String,
    category: String,
    badge: String,
    previewText: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontWeight: FontWeight,
    selected: Boolean,
    onSelect: () -> Unit,
    trailingActions: (@Composable () -> Unit)? = null
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.surfaceContainerLow
    val border = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(VmRadius.md))
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onSelect)
            .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                VmBadge(
                    text = badge,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = previewText,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = VmIcons.Check,
                contentDescription = tr("محدد", "Selected"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        trailingActions?.invoke()
    }
}
