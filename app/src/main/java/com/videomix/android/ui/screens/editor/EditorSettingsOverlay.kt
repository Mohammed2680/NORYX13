package com.videomix.android.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorOrientationMode
import com.videomix.android.domain.EditorSettings
import com.videomix.android.domain.ImageDisplayMode
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import java.util.Locale

/**
 * Full-screen in-window Editor & Project Settings screen.
 * Rendered inside the Activity window (not a separate Dialog/Popup window) so opening
 * or closing it never changes system bar visibility or shifts edge-to-edge insets.
 */
@Composable
fun EditorSettingsOverlay(
    editorSettings: EditorSettings,
    draft: EditorDraft,
    onUpdateSettings: (EditorSettings) -> Unit,
    onChangeImageDisplayMode: (ImageDisplayMode) -> Unit,
    onChangeCanvasRatio: (CanvasRatio) -> Unit,
    onChangeFps: (Int) -> Unit,
    onToggleFlipScreen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = LocalIsArabic.current
    var videoExpanded by remember { mutableStateOf(false) }
    var audioExpanded by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val topInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val bottomInsets = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("editor_settings_overlay"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Stable edge-to-edge header with X close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(topInsets)
                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = VmIcons.Close,
                        contentDescription = tr("إغلاق", "Close")
                    )
                }
                Text(
                    text = tr("إعدادات المشروع والمحرر", "Editor & Project Settings"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(48.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(bottomInsets),
                contentPadding = PaddingValues(
                    start = VmSpacing.md,
                    end = VmSpacing.md,
                    top = VmSpacing.md,
                    bottom = VmSpacing.xl
                ),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
            ) {
                // ── GENERAL SECTION ──
                item {
                    SettingsCard(title = tr("شائع", "General")) {
                        SettingsSwitchRow(
                            label = tr("التقط إلى الشاشة", "Snap to screen"),
                            checked = editorSettings.snapToScreen,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(snapToScreen = it))
                            },
                            testTag = "settings_snap_screen"
                        )
                        SettingsSwitchRow(
                            label = tr("التقط إلى الجدول الزمني", "Snap to timeline"),
                            checked = editorSettings.snapToTimeline,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(snapToTimeline = it))
                            },
                            testTag = "settings_snap_timeline"
                        )
                        SettingsSwitchRow(
                            label = tr("تثبيت تلقائي للطبقات الجديدة", "Auto-pin new layers"),
                            checked = editorSettings.autoPinNewLayers,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(autoPinNewLayers = it))
                            },
                            testTag = "settings_auto_pin_layers"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                Text(
                                    text = tr("اتجاه", "Orientation"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VmRadius.pill))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "New",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = VmIcons.ScreenRotation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr("تدوير تلقائي", "Auto-rotate"),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = editorSettings.orientationMode == EditorOrientationMode.AUTO,
                                    onCheckedChange = { auto ->
                                        onUpdateSettings(
                                            editorSettings.copy(
                                                orientationMode = if (auto) EditorOrientationMode.AUTO
                                                else EditorOrientationMode.PORTRAIT
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_auto_rotate_switch")
                                )
                            }
                        }

                        // Orientation visual cards matching reference screenshots
                        if (editorSettings.orientationMode == EditorOrientationMode.AUTO) {
                            OrientationCard(
                                label = tr("تدوير تلقائي", "Auto-rotate"),
                                selected = true,
                                onClick = { },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("orientation_card_auto")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MiniPhoneGlyph(isLandscape = false, highlighted = true)
                                    Icon(
                                        imageVector = VmIcons.ScreenRotation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    MiniPhoneGlyph(isLandscape = true, highlighted = true)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                            ) {
                                OrientationCard(
                                    label = tr("عمودي", "Portrait"),
                                    selected = editorSettings.orientationMode == EditorOrientationMode.PORTRAIT,
                                    onClick = {
                                        onUpdateSettings(editorSettings.copy(orientationMode = EditorOrientationMode.PORTRAIT))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("orientation_card_portrait")
                                ) {
                                    MiniPhoneGlyph(
                                        isLandscape = false,
                                        highlighted = editorSettings.orientationMode == EditorOrientationMode.PORTRAIT
                                    )
                                }
                                OrientationCard(
                                    label = tr("أفقي", "Landscape"),
                                    selected = editorSettings.orientationMode == EditorOrientationMode.LANDSCAPE,
                                    onClick = {
                                        onUpdateSettings(editorSettings.copy(orientationMode = EditorOrientationMode.LANDSCAPE))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("orientation_card_landscape")
                                ) {
                                    MiniPhoneGlyph(
                                        isLandscape = true,
                                        highlighted = editorSettings.orientationMode == EditorOrientationMode.LANDSCAPE
                                    )
                                }
                            }
                        }
                    }
                }

                // ── PROJECT SECTION ──
                item {
                    SettingsCard(title = tr("مشروع", "Project")) {
                        Text(
                            text = tr("وضع عرض الصور", "Photo display mode"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                        ) {
                            listOf(
                                Triple(ImageDisplayMode.FIT, tr("توافق", "Fit"), VmIcons.FitScreen),
                                Triple(ImageDisplayMode.FILL, tr("ملء", "Fill"), VmIcons.AspectRatio),
                                Triple(ImageDisplayMode.AUTO, tr("تلقائي", "Auto"), VmIcons.Image)
                            ).forEach { (mode, label, icon) ->
                                val selected = draft.imageDisplayMode == mode
                                DisplayModeTile(
                                    label = label,
                                    icon = icon,
                                    selected = selected,
                                    onClick = { onChangeImageDisplayMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("display_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(VmSpacing.xxs))
                        SettingsSliderRow(
                            label = tr("مدة الصورة الافتراضية", "Default photo duration"),
                            valueText = String.format(Locale.US, "%.1fs", editorSettings.defaultPhotoDurationSec),
                            value = editorSettings.defaultPhotoDurationSec,
                            valueRange = 1.0f..15.0f,
                            onValueChange = {
                                onUpdateSettings(editorSettings.copy(defaultPhotoDurationSec = it))
                            }
                        )

                        SettingsSliderRow(
                            label = tr("مدة الانتقال الافتراضية", "Default transition duration"),
                            valueText = String.format(Locale.US, "%.1fs", editorSettings.defaultTransitionDurationSec),
                            value = editorSettings.defaultTransitionDurationSec,
                            valueRange = 0.2f..4.0f,
                            onValueChange = {
                                onUpdateSettings(editorSettings.copy(defaultTransitionDurationSec = it))
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Text(
                            text = tr("نسبة أبعاد المشروع", "Canvas aspect ratio"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                            items(CanvasRatio.entries) { ratio ->
                                VmChip(
                                    label = ratio.localizedLabel(isArabic),
                                    selected = draft.canvasRatio == ratio,
                                    onClick = { onChangeCanvasRatio(ratio) }
                                )
                            }
                        }
                    }
                }

                // ── COLLAPSIBLE VIDEO SECTION ──
                item {
                    CollapsibleSettingsCard(
                        title = tr("فيديو", "Video"),
                        expanded = videoExpanded,
                        onToggle = { videoExpanded = !videoExpanded },
                        testTag = "settings_section_video"
                    ) {
                        Text(
                            text = tr("معدل الإطارات الافتراضي (FPS)", "Default frame rate (FPS)"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                            listOf(24, 30, 60).forEach { fps ->
                                VmChip(
                                    label = "$fps fps",
                                    selected = draft.fps == fps,
                                    onClick = { onChangeFps(fps) }
                                )
                            }
                        }
                        SettingsSwitchRow(
                            label = tr("قلب شاشة المقطع الأساسي (Mirror)", "Mirror main clip screen"),
                            checked = draft.selectedClip?.flipHorizontal == true,
                            onCheckedChange = { onToggleFlipScreen() },
                            enabled = draft.selectedClip != null,
                            testTag = "settings_flip_screen"
                        )
                    }
                }

                // ── COLLAPSIBLE AUDIO SECTION ──
                item {
                    CollapsibleSettingsCard(
                        title = tr("الصوت", "Audio"),
                        expanded = audioExpanded,
                        onToggle = { audioExpanded = !audioExpanded },
                        testTag = "settings_section_audio"
                    ) {
                        SettingsSwitchRow(
                            label = tr("خفض تلقائي للموسيقى عند الكلام", "Auto-duck music on voice"),
                            checked = editorSettings.autoDuckAudio,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(autoDuckAudio = it))
                            },
                            testTag = "settings_auto_duck"
                        )
                        SettingsSwitchRow(
                            label = tr("تلاشي صوتي تلقائي للمقاطع الجديدة", "Auto fade-in/out for new audio"),
                            checked = editorSettings.defaultAudioFade,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(defaultAudioFade = it))
                            },
                            testTag = "settings_default_audio_fade"
                        )
                        SettingsSwitchRow(
                            label = tr("كتم الفيديو تلقائياً بعد استخراج الصوت", "Auto-mute video after extracting audio"),
                            checked = editorSettings.autoMuteAfterAudioExtract,
                            onCheckedChange = {
                                onUpdateSettings(editorSettings.copy(autoMuteAfterAudioExtract = it))
                            },
                            testTag = "settings_auto_mute_extract"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr("اتجاه شريط التوقيت والقص", "Timeline & trim direction"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tr("يسار ← يمين (LTR)", "Left → Right (LTR)"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(VmRadius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(VmSpacing.md),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun CollapsibleSettingsCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(VmRadius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = VmSpacing.md, vertical = VmSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) VmIcons.ExpandLess else VmIcons.ExpandMore,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = VmSpacing.md, end = VmSpacing.md, bottom = VmSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier
                .weight(1f)
                .padding(end = VmSpacing.sm)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DisplayModeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val tint = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(VmRadius.md))
            .clickable(onClick = onClick)
            .padding(vertical = VmSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(bg)
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(VmRadius.md)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun OrientationCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    graphic: @Composable () -> Unit
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val bgColor = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(VmRadius.lg))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(VmRadius.lg))
            .clickable(onClick = onClick)
            .padding(VmSpacing.md)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = VmIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
        ) {
            graphic()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniPhoneGlyph(
    isLandscape: Boolean,
    highlighted: Boolean
) {
    val frameColor = if (highlighted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val fillColor = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    else Color.Transparent
    val w = if (isLandscape) 66.dp else 44.dp
    val h = if (isLandscape) 42.dp else 66.dp

    Box(
        modifier = Modifier
            .size(width = w, height = h)
            .clip(RoundedCornerShape(8.dp))
            .background(fillColor)
            .border(1.5.dp, frameColor, RoundedCornerShape(8.dp))
            .padding(5.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(frameColor.copy(alpha = if (highlighted) 0.3f else 0.12f))
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(frameColor.copy(alpha = if (highlighted) 0.7f else 0.2f))
            )
        }
    }
}
