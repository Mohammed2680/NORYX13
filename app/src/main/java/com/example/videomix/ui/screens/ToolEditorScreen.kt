package com.example.videomix.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.videomix.data.MediaEngine
import com.example.videomix.data.PublishedMedia
import com.example.videomix.data.VideoMetadata
import com.example.videomix.domain.CompressionLevel
import com.example.videomix.domain.MediaProject
import com.example.videomix.domain.ToolKind
import com.example.videomix.domain.formatDuration
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmCard
import com.example.videomix.ui.designsystem.VmCenteredContainer
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmLoadingCard
import com.example.videomix.ui.designsystem.VmSectionHeader
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.designsystem.VmTopBar
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedTitle
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.l10n.trSync
import com.example.videomix.ui.screens.tools.AudioExtractSettingsCard
import com.example.videomix.ui.screens.tools.CompressSettingsCard
import com.example.videomix.ui.screens.tools.CropRotateSettingsCard
import com.example.videomix.ui.screens.tools.MuteSettingsCard
import com.example.videomix.ui.screens.tools.ReplaceAudioSettingsCard
import com.example.videomix.ui.screens.tools.SpeedSettingsCard
import com.example.videomix.ui.screens.tools.SplitSettingsCard
import com.example.videomix.ui.screens.tools.ToolEmptyPickerCard
import com.example.videomix.ui.screens.tools.ToolFilmstripRow
import com.example.videomix.ui.screens.tools.ToolMergeListCard
import com.example.videomix.ui.screens.tools.ToolResultCard
import com.example.videomix.ui.screens.tools.ToolVideoPreviewCard
import com.example.videomix.ui.screens.tools.VoiceChangerSettingsCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

data class SelectedToolVideo(
    val uri: Uri,
    val metadata: VideoMetadata
)

@Composable
fun ToolEditorScreen(
    kind: ToolKind,
    defaultBitrate: Int,
    mediaEngine: MediaEngine,
    onBack: () -> Unit,
    onExported: (MediaProject) -> Unit,
    onShare: (PublishedMedia) -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var videos by remember { mutableStateOf<List<SelectedToolVideo>>(emptyList()) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioName by remember { mutableStateOf<String?>(null) }

    var startSecText by remember { mutableStateOf("0.00") }
    var endSecText by remember { mutableStateOf("0.00") }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var splitSecText by remember { mutableStateOf("30") }
    var bitrate by remember { mutableIntStateOf(defaultBitrate) }
    var outputName by remember { mutableStateOf("") }
    var compressionLevel by remember { mutableStateOf(CompressionLevel.BALANCED) }
    var muteEnabled by remember { mutableStateOf(true) }
    var audioGain by remember { mutableFloatStateOf(1f) }
    var speedFactor by remember { mutableFloatStateOf(1.5f) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var flipHorizontal by remember { mutableStateOf(false) }
    var flipVertical by remember { mutableStateOf(false) }
    var cropRatio by remember { mutableStateOf(com.example.videomix.domain.CanvasRatio.ORIGINAL) }
    var voiceEffect by remember { mutableStateOf(com.example.videomix.domain.VoiceEffect.DEEP) }
    var fadeInSec by remember { mutableFloatStateOf(0f) }
    var fadeOutSec by remember { mutableFloatStateOf(0f) }

    var processing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var outputs by remember { mutableStateOf<List<PublishedMedia>>(emptyList()) }
    var encoderLabel by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var pendingExportAfterPermission by remember { mutableStateOf(false) }

    val primaryVideo = videos.firstOrNull()
    val totalDurationMs = remember(videos) { videos.sumOf { it.metadata.durationMs } }
    val primaryDurationMs = primaryVideo?.metadata?.durationMs ?: 0L

    val player = remember { ExoPlayer.Builder(context).build() }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) isPlaying = false
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(primaryVideo?.uri) {
        val uri = primaryVideo?.uri
        if (uri != null) {
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            currentPosMs = 0L
        } else {
            player.stop()
            player.clearMediaItems()
        }
    }

    LaunchedEffect(speedFactor, kind) {
        if (kind == ToolKind.SPEED) {
            runCatching { player.setPlaybackSpeed(speedFactor.coerceIn(0.25f, 4f)) }
        } else {
            runCatching { player.setPlaybackSpeed(1f) }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            currentPosMs = player.currentPosition.coerceAtLeast(0L)
            delay(150L)
        }
    }

    BackHandler(enabled = processing) {
        scope.launch {
            snackbarHostState.showSnackbar(
                trSync(isArabic, "يرجى إلغاء المعالجة أولًا قبل الرجوع.", "Please cancel processing before going back.")
            )
        }
    }

    val loadPickedUris: (List<Uri>) -> Unit = { uris ->
        scope.launch {
            val loaded = uris.mapNotNull { uri ->
                runCatching {
                    SelectedToolVideo(uri = uri, metadata = mediaEngine.probeVideo(uri))
                }.getOrNull()
            }
            if (loaded.isEmpty()) {
                errorMsg = trSync(isArabic, "تعذر قراءة ملف الفيديو المختار.", "Could not read the selected video file.")
            } else {
                val merged = if (kind == ToolKind.MERGE && videos.isNotEmpty()) {
                    val existing = videos.map { it.uri.toString() }.toSet()
                    videos + loaded.filterNot { existing.contains(it.uri.toString()) }
                } else {
                    if (kind == ToolKind.MERGE) loaded else listOf(loaded.first())
                }
                videos = merged
                outputs = emptyList()
                errorMsg = null
                val dur = merged.first().metadata.durationMs
                trimStartMs = 0L
                trimEndMs = dur
                startSecText = "0.00"
                endSecText = String.format(Locale.US, "%.2f", dur / 1000.0)
            }
        }
    }

    val singleVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            loadPickedUris(listOf(uri))
        }
    }

    val multiVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            loadPickedUris(uris)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
                audioUri = uri
                audioName = name
                errorMsg = null
            }
        }
    }

    val runExportInternal: () -> Unit = {
        val currentVideos = videos
        if (!processing && currentVideos.isNotEmpty()) {
            processing = true
            progress = 0f
            errorMsg = null
            outputs = emptyList()
            encoderLabel = null

            val splitSec = splitSecText.toIntOrNull()?.coerceIn(1, 3600) ?: 30
            activeJob = scope.launch {
                try {
                    val result = mediaEngine.runSingleTool(
                        kind = kind,
                        videoUris = currentVideos.map { it.uri },
                        durationMs = if (kind == ToolKind.MERGE) totalDurationMs else primaryDurationMs,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        splitSeconds = splitSec,
                        audioBitrateKbps = bitrate,
                        audioGain = audioGain.toDouble(),
                        outputName = outputName.trim(),
                        replacementAudioUri = audioUri,
                        compressionLevel = compressionLevel,
                        speedFactor = speedFactor.toDouble(),
                        rotationDegrees = rotationDegrees,
                        flipHorizontal = flipHorizontal,
                        flipVertical = flipVertical,
                        cropRatio = cropRatio,
                        voiceEffect = voiceEffect,
                        fadeInSec = fadeInSec.toDouble(),
                        fadeOutSec = fadeOutSec.toDouble(),
                        onProgress = { progress = it }
                    )
                    outputs = result.outputs
                    encoderLabel = result.encoderLabel
                    progress = 1f
                    result.outputs.forEachIndexed { idx, media ->
                        val outDur = when (kind) {
                            ToolKind.TRIM -> (trimEndMs - trimStartMs).coerceAtLeast(0L)
                            ToolKind.SPLIT -> {
                                val interval = splitSec * 1000L
                                (primaryDurationMs - idx * interval).coerceIn(0L, interval)
                            }
                            ToolKind.MERGE -> totalDurationMs
                            else -> primaryDurationMs
                        }
                        onExported(
                            MediaProject(
                                path = media.filePath,
                                contentUri = media.contentUri.toString(),
                                name = media.displayName,
                                createdAtEpochMs = System.currentTimeMillis(),
                                isAudio = media.isAudio,
                                durationMs = outDur,
                                sizeBytes = media.sizeBytes
                            )
                        )
                    }
                } catch (_: CancellationException) {
                    errorMsg = null
                    progress = 0f
                } catch (error: Exception) {
                    errorMsg = error.localizedMessage ?: trSync(isArabic, "تعذرت معالجة الملف.", "Could not process the media file.")
                } finally {
                    processing = false
                    activeJob = null
                }
            }
        }
    }

    val legacyStoragePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingExportAfterPermission = false
        if (granted) {
            runExportInternal()
        } else {
            errorMsg = trSync(isArabic, "يرجى السماح بإذن التخزين لحفظ الملف.", "Please allow storage permission to save exports.")
        }
    }

    val startExport: () -> Unit = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingExportAfterPermission = true
            legacyStoragePerm.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            runExportInternal()
        }
    }

    val pickVideoAction: () -> Unit = {
        if (kind.isMultiSelect) multiVideoPicker.launch(arrayOf("video/*"))
        else singleVideoPicker.launch(arrayOf("video/*"))
    }

    val canExport = !processing &&
        videos.isNotEmpty() &&
        (kind != ToolKind.MERGE || videos.size >= 2) &&
        (kind != ToolKind.REPLACE_AUDIO || audioUri != null) &&
        (kind != ToolKind.MUTE || muteEnabled)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            VmTopBar(
                title = kind.localizedTitle(isArabic),
                onBack = onBack,
                backContentDescription = tr("رجوع", "Back"),
                backEnabled = !processing,
                actions = {
                    if (videos.isNotEmpty() && !processing) {
                        IconButton(onClick = pickVideoAction) {
                            Icon(VmIcons.Swap, contentDescription = tr("تغيير الملف", "Change media"))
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(VmSpacing.md),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
            ) {
                if (videos.isEmpty()) {
                    item {
                        ToolEmptyPickerCard(
                            title = kind.localizedTitle(isArabic),
                            icon = VmIcons.forTool(kind),
                            isMerge = kind == ToolKind.MERGE,
                            onPick = pickVideoAction
                        )
                    }
                } else {
                    item {
                        ToolVideoPreviewCard(
                            player = player,
                            isPlaying = isPlaying,
                            currentPosMs = currentPosMs,
                            durationMs = if (kind == ToolKind.MERGE) totalDurationMs else primaryDurationMs,
                            displayTitle = if (videos.size > 1) {
                                "${videos.size} ${tr("مقاطع", "clips")}"
                            } else {
                                primaryVideo?.metadata?.displayName.orEmpty()
                            },
                            onTogglePlay = {
                                if (player.isPlaying) {
                                    player.pause()
                                } else {
                                    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
                                    player.play()
                                }
                            },
                            onSeek = { targetMs ->
                                currentPosMs = targetMs
                                player.seekTo(targetMs)
                            }
                        )
                    }

                    if (kind == ToolKind.MERGE) {
                        item {
                            ToolMergeListCard(
                                videos = videos,
                                onAddMore = pickVideoAction,
                                onMoveUp = { idx ->
                                    if (idx > 0) {
                                        videos = videos.toMutableList().apply {
                                            add(idx - 1, removeAt(idx))
                                        }
                                    }
                                },
                                onMoveDown = { idx ->
                                    if (idx < videos.lastIndex) {
                                        videos = videos.toMutableList().apply {
                                            add(idx + 1, removeAt(idx))
                                        }
                                    }
                                },
                                onRemove = { idx ->
                                    if (videos.size > 1) {
                                        videos = videos.toMutableList().apply { removeAt(idx) }
                                    }
                                }
                            )
                        }
                    } else if (primaryVideo != null) {
                        item {
                            VmCard {
                                Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                    VmSectionHeader(
                                        title = if (kind == ToolKind.TRIM) {
                                            tr("نطاق القص", "Trim range")
                                        } else {
                                            tr("الخط الزمني", "Timeline")
                                        },
                                        countBadge = if (kind == ToolKind.TRIM) {
                                            formatDuration((trimEndMs - trimStartMs).coerceAtLeast(0L))
                                        } else null
                                    )
                                    ToolFilmstripRow(
                                        uriString = primaryVideo.uri.toString(),
                                        durationMs = primaryDurationMs,
                                        mediaEngine = mediaEngine
                                    )
                                    if (kind == ToolKind.TRIM && primaryDurationMs > 200L) {
                                        val maxSec = (primaryDurationMs / 1000f).coerceAtLeast(0.2f)
                                        val curStart = (trimStartMs / 1000f).coerceIn(0f, maxSec - 0.1f)
                                        val curEnd = (trimEndMs / 1000f).coerceIn(curStart + 0.1f, maxSec)
                                        RangeSlider(
                                            value = curStart..curEnd,
                                            onValueChange = { range ->
                                                trimStartMs = (range.start * 1000f).toLong().coerceIn(0L, primaryDurationMs - 100L)
                                                trimEndMs = (range.endInclusive * 1000f).toLong().coerceIn(trimStartMs + 100L, primaryDurationMs)
                                                startSecText = String.format(Locale.US, "%.2f", trimStartMs / 1000.0)
                                                endSecText = String.format(Locale.US, "%.2f", trimEndMs / 1000.0)
                                            },
                                            valueRange = 0f..maxSec
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                                            VmTextField(
                                                value = startSecText,
                                                onValueChange = { raw ->
                                                    startSecText = raw
                                                    raw.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 }?.let { sec ->
                                                        trimStartMs = (sec * 1000).toLong()
                                                            .coerceIn(0L, (trimEndMs - 100L).coerceAtLeast(0L))
                                                    }
                                                },
                                                label = tr("البداية (ث)", "Start (s)"),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f)
                                            )
                                            VmTextField(
                                                value = endSecText,
                                                onValueChange = { raw ->
                                                    endSecText = raw
                                                    raw.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }?.let { sec ->
                                                        trimEndMs = (sec * 1000).toLong()
                                                            .coerceIn((trimStartMs + 100L).coerceAtMost(primaryDurationMs), primaryDurationMs)
                                                    }
                                                },
                                                label = tr("النهاية (ث)", "End (s)"),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (kind) {
                        ToolKind.SPLIT -> item {
                            SplitSettingsCard(
                                splitSecText = splitSecText,
                                durationMs = primaryDurationMs,
                                onSplitSecChange = { splitSecText = it }
                            )
                        }
                        ToolKind.MP3 -> item {
                            AudioExtractSettingsCard(
                                bitrate = bitrate,
                                outputName = outputName,
                                onBitrateChange = { bitrate = it },
                                onOutputNameChange = { outputName = it }
                            )
                        }
                        ToolKind.COMPRESS -> item {
                            CompressSettingsCard(
                                sourceSizeBytes = primaryVideo?.metadata?.fileSizeBytes ?: 0L,
                                compressionLevel = compressionLevel,
                                outputName = outputName,
                                onLevelChange = { compressionLevel = it },
                                onOutputNameChange = { outputName = it }
                            )
                        }
                        ToolKind.MUTE -> item {
                            MuteSettingsCard(
                                muteEnabled = muteEnabled,
                                onMuteChange = { muteEnabled = it }
                            )
                        }
                        ToolKind.REPLACE_AUDIO -> item {
                            ReplaceAudioSettingsCard(
                                audioName = audioName,
                                audioGain = audioGain,
                                onPickAudio = { audioPicker.launch(arrayOf("audio/*")) },
                                onGainChange = { audioGain = it }
                            )
                        }
                        ToolKind.SPEED -> item {
                            SpeedSettingsCard(
                                speedFactor = speedFactor,
                                fadeInSec = fadeInSec,
                                fadeOutSec = fadeOutSec,
                                onSpeedChange = { speedFactor = it },
                                onFadeInChange = { fadeInSec = it },
                                onFadeOutChange = { fadeOutSec = it }
                            )
                        }
                        ToolKind.CROP_ROTATE -> item {
                            CropRotateSettingsCard(
                                rotationDegrees = rotationDegrees,
                                flipHorizontal = flipHorizontal,
                                flipVertical = flipVertical,
                                cropRatio = cropRatio,
                                onRotate90 = { rotationDegrees = (rotationDegrees + 90) % 360 },
                                onToggleFlipH = { flipHorizontal = !flipHorizontal },
                                onToggleFlipV = { flipVertical = !flipVertical },
                                onRatioChange = { cropRatio = it }
                            )
                        }
                        ToolKind.VOICE_CHANGER -> item {
                            VoiceChangerSettingsCard(
                                voiceEffect = voiceEffect,
                                audioGain = audioGain,
                                fadeInSec = fadeInSec,
                                fadeOutSec = fadeOutSec,
                                onVoiceEffectChange = { voiceEffect = it },
                                onGainChange = { audioGain = it },
                                onFadeInChange = { fadeInSec = it },
                                onFadeOutChange = { fadeOutSec = it }
                            )
                        }
                        else -> Unit
                    }

                    val err = errorMsg
                    if (err != null) {
                        item {
                            VmStatusBanner(
                                tone = VmStatusTone.Error,
                                text = err
                            )
                        }
                    }

                    if (processing) {
                        item {
                            VmLoadingCard(
                                title = tr("جارٍ المعالجة على جهازك", "Processing on your device"),
                                subtitle = tr("لا تغلق التطبيق حتى يكتمل الحفظ", "Keep the app open until export finishes"),
                                progress = progress,
                                cancelLabel = tr("إلغاء العملية", "Cancel operation"),
                                onCancel = {
                                    mediaEngine.cancelActive()
                                    activeJob?.cancel()
                                }
                            )
                        }
                    }

                    if (outputs.isNotEmpty()) {
                        item {
                            ToolResultCard(
                                kind = kind,
                                outputs = outputs,
                                sourceSizeBytes = primaryVideo?.metadata?.fileSizeBytes ?: 0L,
                                encoderLabel = encoderLabel,
                                onShare = onShare
                            )
                        }
                    }

                    item {
                        VmButton(
                            label = if (processing) {
                                tr("جارٍ التصدير…", "Exporting…")
                            } else {
                                when (kind) {
                                    ToolKind.TRIM -> tr("حفظ المقطع", "Save trimmed video")
                                    ToolKind.COMPRESS -> tr("ضغط وحفظ الفيديو", "Compress and save")
                                    ToolKind.SPLIT -> tr("بدء التقسيم", "Split video")
                                    ToolKind.MERGE -> tr("دمج الفيديوهات", "Merge videos")
                                    ToolKind.SPEED -> tr("حفظ بالسرعة الجديدة", "Save speed video")
                                    ToolKind.CROP_ROTATE -> tr("حفظ بعد التدوير والقص", "Save cropped video")
                                    ToolKind.MP3 -> tr("استخراج الصوت", "Extract audio")
                                    ToolKind.MUTE -> tr("حفظ نسخة صامتة", "Save silent copy")
                                    ToolKind.REPLACE_AUDIO -> tr("استبدال الصوت وحفظ", "Replace audio & save")
                                    ToolKind.VOICE_CHANGER -> tr("حفظ بالصوت الجديد", "Save voice effect")
                                }
                            },
                            icon = VmIcons.Upload,
                            enabled = canExport,
                            loading = processing,
                            onClick = startExport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_tool_button")
                        )
                    }
                }
            }
        }
    }
}
