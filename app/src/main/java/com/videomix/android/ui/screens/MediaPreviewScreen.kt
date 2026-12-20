package com.videomix.android.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.videomix.android.domain.MediaProject
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.readableSize
import com.videomix.android.ui.designsystem.VmAudioWaveform
import com.videomix.android.ui.designsystem.VmBadge
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmCard
import com.videomix.android.ui.designsystem.VmCenteredContainer
import com.videomix.android.ui.designsystem.VmEmptyState
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmTopBar
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun MediaPreviewScreen(
    project: MediaProject,
    onBack: () -> Unit,
    onShare: (MediaProject) -> Unit
) {
    val context = LocalContext.current
    val vmColors = VideoMixTheme.colors
    val uriString = remember(project) {
        project.contentUri ?: Uri.fromFile(File(project.path)).toString()
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isEnded by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(project.durationMs.coerceAtLeast(0L)) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    val speeds = remember { listOf(0.75f, 1.0f, 1.5f, 2.0f) }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(player, uriString) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = player.duration
                    if (d > 0) durationMs = d
                    isEnded = false
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                    isEnded = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorMessage = error.localizedMessage ?: "Playback failed"
            }
        }
        player.addListener(listener)
        runCatching {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            player.prepare()
        }.onFailure {
            errorMessage = it.localizedMessage
        }
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(playbackSpeed) {
        player.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d > 0) durationMs = d
            delay(150L)
        }
    }

    val togglePlay: () -> Unit = {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
                positionMs = 0L
                isEnded = false
            }
            player.play()
        }
    }

    val cycleSpeed: () -> Unit = {
        val nextIndex = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
        playbackSpeed = speeds[nextIndex]
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            VmTopBar(
                title = project.name,
                subtitle = buildString {
                    append(if (project.isAudio) tr("ملف صوتي", "Audio file") else tr("ملف فيديو", "Video file"))
                    if (project.sizeBytes > 0L) {
                        append(" · ")
                        append(readableSize(project.sizeBytes))
                    }
                },
                onBack = onBack,
                backContentDescription = tr("رجوع", "Back"),
                actions = {
                    if (errorMessage == null) {
                        IconButton(onClick = { onShare(project) }) {
                            Icon(VmIcons.Share, contentDescription = tr("مشاركة", "Share"))
                        }
                    }
                }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        VmCenteredContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(VmSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                if (errorMessage != null) {
                    VmCard {
                        VmEmptyState(
                            icon = VmIcons.Error,
                            iconTint = MaterialTheme.colorScheme.error,
                            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                            title = tr("تعذر فتح الملف", "Unable to open file"),
                            message = tr(
                                "تأكد أن الملف ما زال موجودًا على جهازك وبصيغة مدعومة.",
                                "Check that the file still exists on your device and uses a supported format."
                            ),
                            action = {
                                VmButton(
                                    label = tr("العودة", "Go back"),
                                    variant = VmButtonVariant.Secondary,
                                    onClick = onBack
                                )
                            }
                        )
                    }
                } else if (project.isAudio) {
                    VmCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .background(vmColors.accentTeal.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = VmIcons.AudioWave,
                                    contentDescription = null,
                                    tint = vmColors.accentTeal,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(VmSpacing.md))
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(VmSpacing.xs))
                            Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                VmBadge(
                                    text = formatDuration(durationMs),
                                    containerColor = vmColors.accentTeal.copy(alpha = 0.12f),
                                    contentColor = vmColors.accentTeal
                                )
                                if (project.sizeBytes > 0L) {
                                    VmBadge(
                                        text = readableSize(project.sizeBytes),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(VmSpacing.lg))
                            VmAudioWaveform(
                                height = 54.dp,
                                color = vmColors.accentTeal,
                                animating = isPlaying
                            )
                            Spacer(modifier = Modifier.height(VmSpacing.sm))
                            Slider(
                                value = if (durationMs > 0) positionMs.coerceIn(0L, durationMs).toFloat() else 0f,
                                onValueChange = { value ->
                                    positionMs = value.toLong()
                                    player.seekTo(positionMs)
                                    isEnded = false
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                                enabled = durationMs > 0
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDuration(positionMs), style = MaterialTheme.typography.labelMedium)
                                Text(formatDuration(durationMs), style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(modifier = Modifier.height(VmSpacing.md))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.md)
                            ) {
                                VmButton(
                                    label = String.format(Locale.US, "%.2g×", playbackSpeed),
                                    variant = VmButtonVariant.Secondary,
                                    icon = VmIcons.Speed,
                                    compact = true,
                                    onClick = cycleSpeed
                                )
                                FilledIconButton(
                                    onClick = togglePlay,
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isPlaying -> VmIcons.Pause
                                            isEnded -> VmIcons.Replay
                                            else -> VmIcons.Play
                                        },
                                        contentDescription = tr("تشغيل", "Play"),
                                        modifier = Modifier.size(VmSizes.iconXl)
                                    )
                                }
                                VmButton(
                                    label = tr("مشاركة", "Share"),
                                    variant = VmButtonVariant.Tonal,
                                    icon = VmIcons.Share,
                                    compact = true,
                                    onClick = { onShare(project) }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(VmRadius.lg))
                                .background(vmColors.studioCanvas)
                        ) {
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
                        }

                        VmCard {
                            Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                Slider(
                                    value = if (durationMs > 0) positionMs.coerceIn(0L, durationMs).toFloat() else 0f,
                                    onValueChange = { value ->
                                        positionMs = value.toLong()
                                        player.seekTo(positionMs)
                                        isEnded = false
                                    },
                                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                                    enabled = durationMs > 0
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledIconButton(onClick = togglePlay) {
                                        Icon(
                                            imageVector = when {
                                                isPlaying -> VmIcons.Pause
                                                isEnded -> VmIcons.Replay
                                                else -> VmIcons.Play
                                            },
                                            contentDescription = tr("تشغيل", "Play")
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(VmSpacing.sm))
                                    Text(
                                        text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    VmButton(
                                        label = String.format(Locale.US, "%.2g×", playbackSpeed),
                                        variant = VmButtonVariant.Secondary,
                                        compact = true,
                                        onClick = cycleSpeed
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
