package com.example.videomix.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.videomix.domain.BlurMode
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorEffect
import com.example.videomix.domain.OverlayFont
import com.example.videomix.domain.formatDuration
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.AmiriFontFamily
import com.example.videomix.ui.theme.CairoFontFamily
import com.example.videomix.ui.theme.TajawalFontFamily
import com.example.videomix.ui.theme.VideoMixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditorPreviewCard(
    player: ExoPlayer?,
    hasClip: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    draft: EditorDraft,
    previewBusy: Boolean,
    enginePreviewActive: Boolean,
    onTogglePlay: () -> Unit,
    onRenderPreview: () -> Unit,
    onRegionMoved: (left: Double, top: Double) -> Unit
) {
    val density = LocalDensity.current
    val vmColors = VideoMixTheme.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(VmSizes.previewHeight)
                .clip(RoundedCornerShape(VmRadius.lg))
                .background(vmColors.studioCanvas)
                .border(1.dp, vmColors.studioCanvasBorder, RoundedCornerShape(VmRadius.lg))
        ) {
            val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            if (!hasClip || player == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Movie,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(VmSpacing.sm))
                    Text(
                        text = tr("اختر فيديو لبدء التحرير", "Select a video to start editing"),
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = player
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
                )

                // Live visual approximations when engine preview isn't active
                if (!enginePreviewActive) {
                    val color = draft.color
                    val brightnessAlpha = (abs(color.brightness) * 0.35).toFloat().coerceIn(0f, 0.45f)
                    if (brightnessAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (color.brightness >= 0) Color.White.copy(alpha = brightnessAlpha)
                                    else Color.Black.copy(alpha = brightnessAlpha)
                                )
                        )
                    }
                    if (abs(color.temperature) > 0.05) {
                        val tintColor = if (color.temperature > 0) Color(0xFFFFA726) else Color(0xFF42A5F5)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tintColor.copy(alpha = (abs(color.temperature) * 0.14).toFloat()))
                        )
                    }
                    if (draft.effects.contains(EditorEffect.VIGNETTE)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (draft.effectIntensity * 0.58).toFloat())
                                    ),
                                    radius = size.maxDimension * 0.7f
                                )
                            )
                        }
                    }
                    if (draft.effects.contains(EditorEffect.FADE)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = (draft.effectIntensity * 0.18).toFloat()))
                        )
                    }
                    if (draft.blurMode == BlurMode.FULL_FRAME) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFE8ECF8).copy(alpha = (draft.blurStrength / 30.0 * 0.25).toFloat()))
                        )
                    }
                }

                // Draggable selected blur region box
                if (draft.blurMode == BlurMode.SELECTED_REGION) {
                    val rw = containerW * draft.regionWidth.toFloat()
                    val rh = containerH * draft.regionHeight.toFloat()
                    val rl = containerW * draft.regionLeft.toFloat()
                    val rt = containerH * draft.regionTop.toFloat()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(rl.roundToInt(), rt.roundToInt()) }
                            .size(
                                width = with(density) { rw.toDp() },
                                height = with(density) { rh.toDp() }
                            )
                            .clip(RoundedCornerShape(VmRadius.sm))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            .border(2.dp, Color.White, RoundedCornerShape(VmRadius.sm))
                            .pointerInput(draft.regionWidth, draft.regionHeight, containerW, containerH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextL = ((rl + dragAmount.x) / containerW)
                                        .toDouble()
                                        .coerceIn(0.0, 1.0 - draft.regionWidth)
                                    val nextT = ((rt + dragAmount.y) / containerH)
                                        .toDouble()
                                        .coerceIn(0.0, 1.0 - draft.regionHeight)
                                    onRegionMoved(nextL, nextT)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VmIcons.Drag,
                            contentDescription = tr("سحب منطقة التمويه", "Drag blur region"),
                            tint = Color.White
                        )
                    }
                }

                // Live sticker & text overlay approximation
                if (!enginePreviewActive && (draft.stickerKey.isNotBlank() || draft.overlayText.isNotBlank())) {
                    val yAlign = when {
                        draft.overlayY < 0.35 -> Alignment.TopCenter
                        draft.overlayY > 0.65 -> Alignment.BottomCenter
                        else -> Alignment.Center
                    }
                    Column(
                        modifier = Modifier
                            .align(yAlign)
                            .padding(vertical = VmSpacing.lg, horizontal = VmSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (draft.stickerKey.isNotBlank()) {
                            val tint = when (draft.stickerKey) {
                                "star" -> vmColors.stickerStar
                                "heart" -> vmColors.stickerHeart
                                "sparkle" -> vmColors.stickerSparkle
                                "bolt" -> vmColors.stickerBolt
                                else -> Color.White
                            }
                            Icon(
                                imageVector = VmIcons.forSticker(draft.stickerKey),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size((30 * draft.overlayScale).dp)
                            )
                            if (draft.overlayText.isNotBlank()) Spacer(modifier = Modifier.height(VmSpacing.xxs))
                        }
                        if (draft.overlayText.isNotBlank()) {
                            val fontFamily = when (draft.overlayFont) {
                                OverlayFont.TAJAWAL -> TajawalFontFamily
                                OverlayFont.CAIRO -> CairoFontFamily
                                OverlayFont.AMIRI -> AmiriFontFamily
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VmRadius.xs))
                                    .background(vmColors.overlayTextBg)
                                    .padding(horizontal = VmSpacing.sm, vertical = 6.dp)
                            ) {
                                Text(
                                    text = draft.overlayText,
                                    color = Color.White,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (15 * draft.overlayScale).coerceIn(11.0, 28.0).sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Mode pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(VmSpacing.sm)
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(vmColors.scrimDark)
                        .padding(horizontal = VmSpacing.sm, vertical = 4.dp)
                ) {
                    Text(
                        text = if (enginePreviewActive) {
                            tr("معاينة من المحرك", "Engine preview")
                        } else {
                            tr("معاينة مباشرة", "Live preview")
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                // Play/Pause button (48dp touch target)
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(VmSpacing.xs)
                        .clip(CircleShape)
                        .background(vmColors.scrimDark)
                ) {
                    Icon(
                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                        contentDescription = tr("تشغيل", "Play"),
                        tint = Color.White
                    )
                }

                // Timer pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(VmSpacing.sm)
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(vmColors.scrimDark)
                        .padding(horizontal = VmSpacing.sm, vertical = 4.dp)
                ) {
                    Text(
                        text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(VmSpacing.xxs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            Text(
                text = tr(
                    "المعاينة المباشرة تقريبية. «تجربة» يعالج أول 2.5 ثانية من المقطع المحدد.",
                    "Live preview is approximate. Render processes the first 2.5s of the selected clip."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRenderPreview,
                enabled = hasClip && !previewBusy
            ) {
                if (previewBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = VmIcons.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(VmSizes.iconSm)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("تجربة", "Render"))
            }
        }
    }
}
