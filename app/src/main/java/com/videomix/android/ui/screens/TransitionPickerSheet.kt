package com.videomix.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.data.OpenSourceTransitionsLibrary
import com.videomix.android.data.TransitionLibraryCategory
import com.videomix.android.domain.EditorTransitionSettings
import com.videomix.android.ui.designsystem.VmBottomSheet
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmValueSlider
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.screens.editor.TransitionPreviewCard
import java.util.Locale
import kotlin.math.abs

enum class TransitionApplyScope { THIS_BOUNDARY, ALL_BOUNDARIES }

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
    var category by remember {
        mutableStateOf(TransitionLibraryCategory.ALL)
    }
    var duration by remember {
        mutableDoubleStateOf(
            if (initialSettings.isEnabled) initialSettings.durationSeconds.coerceIn(0.1, 2.0) else 0.7
        )
    }
    var scope by remember { mutableStateOf(TransitionApplyScope.THIS_BOUNDARY) }

    val categoryItems = remember(category) {
        OpenSourceTransitionsLibrary.filter(category)
    }

    VmBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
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
                items(TransitionLibraryCategory.entries, key = { it.name }) { cat ->
                    VmChip(
                        label = if (isArabic) cat.titleAr else cat.titleEn,
                        selected = cat == category,
                        onClick = { category = cat }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                categoryItems.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        rowItems.forEach { spec ->
                            TransitionPreviewCard(
                                transition = spec.transition,
                                label = if (isArabic) spec.titleAr else spec.titleEn,
                                subtitle = spec.glslName,
                                selected = spec.transition == selected,
                                onClick = {
                                    selected = spec.transition
                                    duration = spec.defaultDurationSec.toDouble()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                OpenSourceTransitionsLibrary.durationPresets.forEach { presetSec ->
                    VmChip(
                        label = String.format(Locale.US, "%.1fs", presetSec),
                        selected = abs(duration - presetSec) < 0.08,
                        onClick = { duration = presetSec.toDouble() }
                    )
                }
            }

            VmValueSlider(
                label = tr("مدة الانتقال", "Transition duration"),
                value = duration.toFloat(),
                valueRange = 0.1f..2.0f,
                valueText = String.format(Locale.US, "%.1fs", duration),
                enabled = selected != null,
                onValueChange = { duration = it.toDouble() }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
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

            Text(
                text = OpenSourceTransitionsLibrary.SOURCE_ATTRIBUTION,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
