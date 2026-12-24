package com.videomix.android.ui.screens.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadialHubItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val angleDeg: Double,
    val accent: Boolean = false,
    val active: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Landscape-only KineMaster-inspired two-tier Radial Wheel Hub for GLOBAL_HUB mode:
 * - Main wheel: 4 spacious primary controls (Media, Layer, Audio, Flip Screen) + center Play/Pause.
 * - Layer sub-wheel: contrasting circular wheel with 5 layer tools (Media Layer, FX, Text,
 *   Sticker, Drawing) + center Back button, matching the reference landscape layout.
 * Duplicate Undo/Redo/Export buttons live solely in the top app bar.
 */
@Composable
fun EditorRadialWheel(
    isPlaying: Boolean,
    hasClip: Boolean,
    screenFlipped: Boolean,
    aspectRatioLabel: String,
    onTogglePlay: () -> Unit,
    onAddMedia: () -> Unit,
    onOpenAddLayer: () -> Unit,
    onAddAudio: () -> Unit,
    onAddText: () -> Unit,
    onAddSticker: () -> Unit,
    onAddEffect: () -> Unit,
    onAddDrawing: () -> Unit,
    onFlipScreen: () -> Unit,
    onOpenProjectSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mounted by remember { mutableStateOf(false) }
    var showLayerSubWheel by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mounted = true }
    val wheelScale by animateFloatAsState(
        targetValue = if (mounted) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "radial_wheel_scale"
    )

    val labelMedia = tr("الوسائط", "Media")
    val labelLayer = tr("طبقة", "Layer")
    val labelAudio = tr("الصوت", "Audio")
    val labelFlip = tr("قلب الشاشة", "Flip")

    val labelLayerMedia = tr("الوسائط", "Media")
    val labelFx = tr("تأثير", "FX")
    val labelText = tr("نص", "Text")
    val labelSticker = tr("ستيكر", "Sticker")
    val labelDraw = tr("كتابة يدوية", "Draw")

    val mainItems = remember(
        hasClip,
        screenFlipped,
        labelMedia,
        labelLayer,
        labelAudio,
        labelFlip,
        onAddMedia,
        onAddAudio,
        onFlipScreen
    ) {
        listOf(
            RadialHubItem("media", labelMedia, VmIcons.VideoLibrary, -90.0, accent = true, onClick = onAddMedia),
            RadialHubItem("audio", labelAudio, VmIcons.MusicNote, 0.0, onClick = onAddAudio),
            RadialHubItem(
                id = "flip_screen",
                label = labelFlip,
                icon = VmIcons.Flip,
                angleDeg = 90.0,
                active = screenFlipped,
                enabled = hasClip,
                onClick = onFlipScreen
            ),
            RadialHubItem("layer", labelLayer, VmIcons.Layers, 180.0, accent = true, onClick = {
                showLayerSubWheel = true
            })
        )
    }

    val layerItems = remember(
        labelLayerMedia,
        labelFx,
        labelText,
        labelSticker,
        labelDraw,
        onOpenAddLayer,
        onAddEffect,
        onAddText,
        onAddSticker,
        onAddDrawing
    ) {
        listOf(
            RadialHubItem("layer_media", labelLayerMedia, VmIcons.Image, -126.0, onClick = {
                showLayerSubWheel = false
                onOpenAddLayer()
            }),
            RadialHubItem("layer_fx", labelFx, VmIcons.MagicFx, -54.0, onClick = {
                showLayerSubWheel = false
                onAddEffect()
            }),
            RadialHubItem("layer_sticker", labelSticker, VmIcons.Sticker, 18.0, onClick = {
                showLayerSubWheel = false
                onAddSticker()
            }),
            RadialHubItem("layer_draw", labelDraw, VmIcons.Brush, 90.0, onClick = {
                showLayerSubWheel = false
                onAddDrawing()
            }),
            RadialHubItem("layer_text", labelText, VmIcons.Text, 162.0, onClick = {
                showLayerSubWheel = false
                onAddText()
            })
        )
    }

    val density = LocalDensity.current
    val surfaceLow = DarkInspectorPalette.Surface
    val surfaceHigh = DarkInspectorPalette.SurfaceRaised
    val outlineColor = DarkInspectorPalette.Divider
    val subWheelFill = DarkInspectorPalette.SurfaceRaised
    val onSubWheel = DarkInspectorPalette.TextPrimary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_radial_wheel"),
        shape = RoundedCornerShape(VmRadius.lg),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary,
        tonalElevation = 0.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs)
        ) {
            // Compact aspect ratio chip pinned in the top corner (does NOT steal vertical height from the wheel)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(VmRadius.pill))
                    .background(surfaceLow)
                    .border(1.dp, outlineColor, RoundedCornerShape(VmRadius.pill))
                    .clickable(onClick = onOpenProjectSettings)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("hub_project_settings_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = VmIcons.AspectRatio,
                    contentDescription = tr("إعدادات المشروع", "Project Settings"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = aspectRatioLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (showLayerSubWheel) {
                Text(
                    text = tr("إضافة طبقة", "Add Layer"),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                )
            } else if (screenFlipped) {
                Text(
                    text = tr("معكوس", "Mirror"),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                )
            }

            // Scale wheel strictly to available container height & width so it NEVER clips at the top or bottom
            val hasBoundedHeight = maxHeight.value.isFinite() && maxHeight > 0.dp
            val maxDimension = if (hasBoundedHeight) min(maxWidth, maxHeight) else maxWidth
            val wheelSizeDp = (maxDimension - 4.dp).coerceIn(112.dp, 200.dp)
            val isCompact = wheelSizeDp < 176.dp
            val centerSizeDp = when {
                wheelSizeDp < 140.dp -> 38.dp
                isCompact -> 44.dp
                else -> 52.dp
            }
            val nodeVisualSize = when {
                wheelSizeDp < 140.dp -> 26.dp
                isCompact -> 30.dp
                else -> 34.dp
            }
            val nodeIconSize = if (wheelSizeDp < 140.dp) 14.dp else 17.dp
            val orbitInset = when {
                wheelSizeDp < 140.dp -> 42.dp
                isCompact -> 52.dp
                else -> 66.dp
            }
            val orbitRadiusDp = ((wheelSizeDp - orbitInset) / 2f).coerceAtLeast(32.dp)
            val bgRadiusPx = with(density) { (wheelSizeDp / 2f - 2.dp).toPx() }
            val orbitRadiusPx = with(density) { orbitRadiusDp.toPx() }

            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = showLayerSubWheel,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.88f)) togetherWith
                            (fadeOut() + scaleOut(targetScale = 0.88f))
                    },
                    label = "radial_wheel_tier"
                ) { isLayerTier ->
                    val items = if (isLayerTier) layerItems else mainItems
                    val wheelFill = if (isLayerTier) subWheelFill else surfaceLow
                    val wheelBorder = if (isLayerTier) DarkInspectorPalette.Accent.copy(alpha = 0.55f) else outlineColor

                    Box(
                        modifier = Modifier
                            .size(wheelSizeDp)
                            .scale(wheelScale),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(wheelSizeDp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                color = wheelFill,
                                radius = bgRadiusPx.coerceAtMost(size.minDimension / 2f - 2f),
                                center = center
                            )
                            drawCircle(
                                color = wheelBorder,
                                radius = bgRadiusPx.coerceAtMost(size.minDimension / 2f - 2f),
                                center = center,
                                style = Stroke(width = 1.25.dp.toPx())
                            )
                            if (!isLayerTier) {
                                drawCircle(
                                    color = outlineColor.copy(alpha = 0.35f),
                                    radius = orbitRadiusPx,
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                        }

                        // Spacious radial nodes with icon + crisp single-line label inside each 48dp+ touch target
                        items.forEach { item ->
                            val rad = item.angleDeg * PI / 180.0
                            val ox = (cos(rad) * orbitRadiusPx).toFloat()
                            val oy = (sin(rad) * orbitRadiusPx).toFloat()

                            val nodeBg = when {
                                isLayerTier -> Color.Transparent
                                item.active -> MaterialTheme.colorScheme.primary
                                item.accent -> MaterialTheme.colorScheme.primaryContainer
                                else -> surfaceHigh
                            }
                            val iconTint = when {
                                !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f)
                                isLayerTier -> onSubWheel
                                item.active -> MaterialTheme.colorScheme.onPrimary
                                item.accent -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val labelColor = when {
                                !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                isLayerTier -> onSubWheel
                                item.active -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier
                                    .offset { IntOffset(ox.roundToInt(), oy.roundToInt()) }
                                    .widthIn(min = if (isCompact) 48.dp else 54.dp, max = if (isCompact) 62.dp else 74.dp)
                                    .clip(RoundedCornerShape(VmRadius.md))
                                    .clickable(enabled = item.enabled, onClick = item.onClick)
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                                    .testTag("hub_wheel_${item.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isLayerTier) (nodeVisualSize - 4.dp) else nodeVisualSize)
                                        .shadow(
                                            elevation = if (!isLayerTier && (item.active || item.accent)) 2.dp else 0.dp,
                                            shape = CircleShape
                                        )
                                        .clip(CircleShape)
                                        .background(nodeBg)
                                        .then(
                                            if (!isLayerTier) {
                                                Modifier.border(
                                                    width = if (item.active) 2.dp else 1.dp,
                                                    color = if (item.active) MaterialTheme.colorScheme.surface
                                                    else outlineColor,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(nodeIconSize)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isCompact) 9.sp else 10.sp,
                                        lineHeight = if (isCompact) 10.sp else 12.sp
                                    ),
                                    fontWeight = if (item.active || item.accent) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Central button: Back arrow on Layer Sub-Wheel, Play/Pause on Main Hub Wheel
                        Box(
                            modifier = Modifier
                                .size(centerSizeDp)
                                .shadow(elevation = 4.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isLayerTier -> MaterialTheme.colorScheme.surface
                                        hasClip -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (isLayerTier) DarkInspectorPalette.Accent.copy(alpha = 0.65f) else DarkInspectorPalette.Bg,
                                    shape = CircleShape
                                )
                                .clickable(enabled = isLayerTier || hasClip) {
                                    if (isLayerTier) {
                                        showLayerSubWheel = false
                                    } else {
                                        onTogglePlay()
                                    }
                                }
                                .testTag(if (isLayerTier) "hub_layer_back_button" else "hub_center_play_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLayerTier) {
                                Icon(
                                    imageVector = VmIcons.Back,
                                    contentDescription = tr("رجوع", "Back"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                                        contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play"),
                                        tint = if (hasClip) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(if (isCompact) 20.dp else 24.dp)
                                    )
                                    if (!isCompact) {
                                        Text(
                                            text = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasClip) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
