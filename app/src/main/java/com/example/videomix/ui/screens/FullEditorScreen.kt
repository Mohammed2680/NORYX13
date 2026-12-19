package com.example.videomix.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.videomix.data.MediaEngine
import com.example.videomix.data.PreferencesRepository
import com.example.videomix.data.PublishedMedia
import com.example.videomix.data.SrtParser
import com.example.videomix.data.VoiceRecorder
import com.example.videomix.domain.ArchivedDraft
import com.example.videomix.domain.AudioTrackItem
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransitionOverride
import com.example.videomix.domain.MediaProject
import com.example.videomix.domain.formatDuration
import com.example.videomix.domain.readableSize
import com.example.videomix.export.ExportJobStatus
import com.example.videomix.export.ExportManager
import com.example.videomix.ui.screens.export.ExportConfigDialog
import com.example.videomix.ui.screens.export.ExportStatusBanner
import com.example.videomix.ui.screens.export.ExportStatusSheet
import com.example.videomix.ui.screens.export.SaveProjectDialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmCenteredContainer
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmConfirmDialog
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmLoadingCard
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedLabel
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.l10n.trSync
import com.example.videomix.ui.theme.VideoMixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun FullEditorScreen(
    defaultBitrate: Int,
    mediaEngine: MediaEngine,
    prefs: PreferencesRepository,
    initialDraft: EditorDraft? = null,
    onBack: () -> Unit,
    onExported: (MediaProject) -> Unit,
    onOpenExportedProject: (MediaProject) -> Unit = {},
    onShare: (PublishedMedia) -> Unit,
    onShareProject: (MediaProject) -> Unit = {}
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val exportJobs by ExportManager.jobs.collectAsStateWithLifecycle()
    val fgExportRunning = exportJobs.any { it.status == ExportJobStatus.RUNNING }

    var draft by remember { mutableStateOf(initialDraft ?: EditorDraft()) }
    val undoStack = remember { mutableStateListOf<EditorDraft>() }
    val redoStack = remember { mutableStateListOf<EditorDraft>() }

    var showRestoreDialog by remember { mutableStateOf<EditorDraft?>(null) }
    var showHistoryDialog by remember { mutableStateOf<List<ArchivedDraft>?>(null) }
    var showNewProjectSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var eyedropperActive by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var transitionBoundaryIndex by remember { mutableStateOf<Int?>(null) }

    var enginePreviewFile by remember { mutableStateOf<File?>(null) }
    var enginePreviewActive by remember { mutableStateOf(false) }
    var previewBusy by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var progress by remember { mutableFloatStateOf(0f) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var exportSuccess by remember { mutableStateOf<Triple<PublishedMedia, String, Long>?>(null) }

    val voiceRecorder = remember { VoiceRecorder(context) }
    var isRecordingVoiceover by remember { mutableStateOf(false) }
    var voiceoverElapsedMs by remember { mutableLongStateOf(0L) }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val d = player.duration
                    if (d > 0) durationMs = d
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            voiceRecorder.cancel()
            enginePreviewFile?.let { runCatching { it.delete() } }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d > 0) durationMs = d
            delay(120L)
        }
    }

    LaunchedEffect(isRecordingVoiceover) {
        while (isRecordingVoiceover) {
            voiceoverElapsedMs = voiceRecorder.elapsedMs
            delay(200L)
        }
    }

    LaunchedEffect(Unit) {
        if (initialDraft == null) {
            val saved = prefs.loadActiveDraft()
            if (saved != null && saved.clips.isNotEmpty()) {
                showRestoreDialog = saved
            }
        }
    }

    val activeClip = draft.selectedClip
    val activeUriString = if (enginePreviewActive && enginePreviewFile != null) {
        Uri.fromFile(enginePreviewFile).toString()
    } else if (activeClip != null && !activeClip.isStillImage) {
        activeClip.uriString
    } else {
        null
    }

    LaunchedEffect(activeUriString) {
        if (!activeUriString.isNullOrBlank()) {
            runCatching {
                player.setMediaItem(MediaItem.fromUri(Uri.parse(activeUriString)))
                player.prepare()
            }
        } else {
            player.stop()
            player.clearMediaItems()
            positionMs = 0L
            durationMs = activeClip?.safeDurationMs ?: 0L
        }
    }

    LaunchedEffect(activeClip?.safeSpeed, enginePreviewActive) {
        if (!enginePreviewActive && activeClip != null && !activeClip.isStillImage) {
            runCatching { player.setPlaybackSpeed(activeClip.safeSpeed.toFloat().coerceIn(0.25f, 4f)) }
        } else {
            runCatching { player.setPlaybackSpeed(1f) }
        }
    }

    LaunchedEffect(draft) {
        if (draft.clips.isNotEmpty()) {
            delay(700L)
            prefs.saveActiveDraft(draft)
        }
    }

    val notify: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val invalidatePreview: () -> Unit = {
        enginePreviewActive = false
        enginePreviewFile?.let { runCatching { it.delete() } }
        enginePreviewFile = null
    }

    val commitDraft: (EditorDraft, Boolean) -> Unit = { next, recordHistory ->
        if (!exporting && !previewBusy) {
            if (recordHistory) {
                undoStack.add(draft)
                if (undoStack.size > 40) undoStack.removeAt(0)
                redoStack.clear()
            }
            draft = next
            invalidatePreview()
        }
    }

    val clipTimelineOffsetMs = remember(draft.clips, draft.selectedClipIndex) {
        var acc = 0L
        for (i in 0 until draft.selectedClipIndex.coerceIn(0, draft.clips.size)) {
            acc += draft.clips[i].outputDurationMs
        }
        acc
    }
    val currentClipOffsetMs = (positionMs - (activeClip?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L)
    val currentTimelineMs = clipTimelineOffsetMs + currentClipOffsetMs

    val seekToTimelineMs: (Long) -> Unit = { targetGlobalMs ->
        val safeGlobal = targetGlobalMs.coerceIn(0L, draft.outputDurationMs.coerceAtLeast(0L))
        var cursor = 0L
        var foundIdx = draft.selectedClipIndex
        var localOffset = 0L
        for (i in draft.clips.indices) {
            val dur = draft.clips[i].outputDurationMs
            if (safeGlobal < cursor + dur || i == draft.clips.lastIndex) {
                foundIdx = i
                localOffset = (safeGlobal - cursor).coerceAtLeast(0L)
                break
            }
            cursor += dur
        }
        val targetClip = draft.clips.getOrNull(foundIdx)
        if (targetClip != null) {
            val rawPos = if (targetClip.isStillImage) {
                0L
            } else {
                val effSpeed = (targetClip.safeSpeed * targetClip.speedRamp.averageFactor()).coerceIn(0.25, 4.0)
                (targetClip.safeTrimStartMs + (localOffset * effSpeed).toLong())
                    .coerceIn(targetClip.safeTrimStartMs, targetClip.safeTrimEndMs)
            }
            if (foundIdx != draft.selectedClipIndex) {
                draft = draft.copy(selectedClipIndex = foundIdx)
                invalidatePreview()
            }
            positionMs = rawPos
            runCatching { player.seekTo(rawPos) }
        }
    }

    val seekToClipOffsetMs: (Long) -> Unit = { offsetMs ->
        val clip = draft.selectedClip
        if (clip != null && !clip.isStillImage) {
            val target = (clip.safeTrimStartMs + offsetMs).coerceIn(clip.safeTrimStartMs, clip.safeTrimEndMs)
            positionMs = target
            runCatching { player.seekTo(target) }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val nextClips = draft.clips.toMutableList()
            val maxNew = (12 - nextClips.size).coerceAtLeast(0)
            if (maxNew == 0) {
                notify(trSync(isArabic, "وصلت إلى الحد الأقصى: 12 مقطعًا.", "The maximum of 12 clips has been reached."))
                return@launch
            }
            uris.take(maxNew).forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    val meta = mediaEngine.probeVideo(uri)
                    nextClips.add(
                        EditorClip(
                            id = "clip-${UUID.randomUUID().toString().take(8)}",
                            uriString = uri.toString(),
                            name = meta.displayName,
                            durationMs = meta.durationMs.coerceAtLeast(500L),
                            width = meta.width,
                            height = meta.height,
                            hasAudio = meta.hasAudio
                        )
                    )
                }
            }
            if (nextClips.size > draft.clips.size) {
                val newName = if (draft.clips.isEmpty()) nextClips.first().name.substringBeforeLast('.') else draft.name
                commitDraft(
                    draft.copy(name = newName, clips = nextClips, selectedClipIndex = nextClips.lastIndex),
                    true
                )
            }
        }
    }

    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val audioDur = mediaEngine.probeAudioDurationMs(uri)
            val newTrack = AudioTrackItem(
                uriString = uri.toString(),
                name = name,
                isVoiceover = false,
                volume = 0.75f,
                speed = 1.0f,
                offsetMs = currentTimelineMs.coerceAtLeast(0L),
                durationMs = audioDur
            )
            val nextTracks = draft.effectiveAudioTracks + newTrack
            commitDraft(
                draft.copy(
                    audioTracks = nextTracks,
                    musicUri = null,
                    musicName = null,
                    voiceoverUri = null,
                    voiceoverName = null
                ),
                true
            )
            notify(trSync(isArabic, "أُضيف مسار صوتي جديد إلى الخط الزمني.", "Audio track added to the timeline."))
        }
    }

    val srtImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }
                SrtParser.parse(raw, draft.captionAnimation)
            }.onSuccess { imported ->
                if (imported.isEmpty()) {
                    notify(trSync(isArabic, "ملف SRT فارغ أو غير صالح.", "SRT file was empty or invalid."))
                } else {
                    val merged = (draft.captions + imported).sortedBy { it.startMs }
                    commitDraft(draft.copy(captions = merged), true)
                    notify(
                        trSync(
                            isArabic,
                            "تم استيراد ${imported.size} ترجمة من ملف SRT.",
                            "Imported ${imported.size} captions from SRT."
                        )
                    )
                }
            }.onFailure {
                notify(trSync(isArabic, "تعذر قراءة ملف الترجمة.", "Failed to read subtitle file."))
            }
        }
    }

    val srtExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = SrtParser.format(draft.captions)
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }.onSuccess {
                notify(trSync(isArabic, "تم تصدير ملف SRT بنجاح.", "SRT file exported successfully."))
            }.onFailure {
                notify(trSync(isArabic, "تعذر حفظ ملف SRT.", "Failed to save SRT file."))
            }
        }
    }

    // Zero-permission Photo Picker for PIP / logo image overlays (Google Play policy compliant)
    val imageOverlayPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            commitDraft(draft.copy(overlayImageUri = uri.toString(), overlayImageName = name), true)
            notify(trSync(isArabic, "أُضيفت صورة الطبقة (PIP).", "Overlay image added."))
        }
    }

    // Zero-permission Photo Picker for Chroma Key background replacement image
    val chromaBgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val clip = draft.selectedClip ?: return@rememberLauncherForActivityResult
        val nextClips = draft.clips.toMutableList()
        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
        nextClips[idx] = clip.copy(chromaKey = clip.chromaKey.copy(backgroundImageUri = uri.toString()))
        commitDraft(draft.copy(clips = nextClips), true)
        notify(trSync(isArabic, "تم تعيين صورة خلفية الكروما.", "Chroma background image set."))
    }

    val startVoiceoverRecording: () -> Unit = {
        val result = voiceRecorder.start()
        if (result.isSuccess) {
            voiceoverElapsedMs = 0L
            isRecordingVoiceover = true
            notify(trSync(isArabic, "بدأ تسجيل التعليق الصوتي…", "Voiceover recording started…"))
        } else {
            notify(trSync(isArabic, "تعذر بدء التسجيل من الميكروفون.", "Could not start microphone recording."))
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceoverRecording()
        } else {
            notify(trSync(isArabic, "يرجى منح إذن الميكروفون لتسجيل التعليق الصوتي.", "Allow microphone permission to record voiceovers."))
        }
    }

    val toggleVoiceoverRecording: () -> Unit = {
        if (isRecordingVoiceover) {
            val savedFile = voiceRecorder.stop()
            isRecordingVoiceover = false
            voiceoverElapsedMs = 0L
            if (savedFile != null) {
                val voOffset = currentTimelineMs.coerceAtLeast(0L)
                scope.launch {
                    val voDur = mediaEngine.probeAudioDurationMs(Uri.fromFile(savedFile))
                    val voTrack = AudioTrackItem(
                        uriString = Uri.fromFile(savedFile).toString(),
                        name = savedFile.name,
                        isVoiceover = true,
                        volume = 1.0f,
                        speed = 1.0f,
                        offsetMs = voOffset,
                        durationMs = voDur,
                        voiceEffect = draft.voiceEffect
                    )
                    val nextTracks = draft.effectiveAudioTracks + voTrack
                    commitDraft(
                        draft.copy(
                            audioTracks = nextTracks,
                            musicUri = null,
                            musicName = null,
                            voiceoverUri = null,
                            voiceoverName = null
                        ),
                        true
                    )
                    notify(trSync(isArabic, "حُفظ التعليق الصوتي في المسار.", "Voiceover saved to timeline."))
                }
            } else {
                notify(trSync(isArabic, "التسجيل قصير جدًا أو فارغ.", "Recording was too short or empty."))
            }
        } else {
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                startVoiceoverRecording()
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val launchForegroundExport: () -> Unit = {
        val started = ExportManager.startExport(context, draft)
        if (started) {
            showExportDialog = false
            notify(
                trSync(
                    isArabic,
                    "بدأ التصدير في الخلفية مع إشعار تقدم مباشر.",
                    "Export started in the background with live progress notification."
                )
            )
        } else {
            notify(
                trSync(
                    isArabic,
                    "هناك عملية تصدير جارية حاليًا بالفعل.",
                    "An export is already running in the background."
                )
            )
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with foreground service export even if notification permission is declined
        launchForegroundExport()
    }

    val legacyStoragePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchForegroundExport()
        else notify(trSync(isArabic, "يرجى السماح بإذن التخزين لحفظ الفيديو.", "Please allow storage permission to save exports."))
    }

    val triggerExportWithPermissions: () -> Unit = {
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                PackageManager.PERMISSION_GRANTED -> {
                legacyStoragePerm.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED -> {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> launchForegroundExport()
        }
    }

    val startExport: () -> Unit = {
        if (draft.clips.isNotEmpty() && !previewBusy) {
            showExportDialog = true
        }
    }

    val startRenderPreview: () -> Unit = {
        if (draft.selectedClip != null && !previewBusy && !exporting) {
            val snapshot = draft
            previewBusy = true
            progress = 0f
            busyLabel = trSync(isArabic, "جارٍ تجهيز معاينة المقطع…", "Rendering clip preview…")
            activeJob = scope.launch {
                try {
                    val file = mediaEngine.renderClipPreview(snapshot) { progress = it }
                    enginePreviewFile?.let { runCatching { it.delete() } }
                    enginePreviewFile = file
                    enginePreviewActive = true
                } catch (_: CancellationException) {
                    notify(trSync(isArabic, "أُلغيت المعاينة.", "Preview cancelled."))
                } catch (error: Exception) {
                    notify(error.localizedMessage ?: trSync(isArabic, "تعذرت المعاينة.", "Preview render failed."))
                } finally {
                    previewBusy = false
                    activeJob = null
                }
            }
        }
    }

    val startExtractAudio: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null && !clip.isStillImage && !exporting && !previewBusy) {
            exporting = true
            progress = 0f
            busyLabel = trSync(isArabic, "يُستخرج الصوت…", "Extracting audio…")
            activeJob = scope.launch {
                try {
                    val result = mediaEngine.extractClipAudio(clip, defaultBitrate) { progress = it }
                    val media = result.outputs.first()
                    onExported(
                        MediaProject(
                            path = media.filePath,
                            contentUri = media.contentUri.toString(),
                            name = media.displayName,
                            createdAtEpochMs = System.currentTimeMillis(),
                            isAudio = true,
                            durationMs = clip.outputDurationMs,
                            sizeBytes = media.sizeBytes
                        )
                    )
                    exportSuccess = Triple(media, result.encoderLabel, result.elapsedMs)
                } catch (_: CancellationException) {
                    notify(trSync(isArabic, "أُلغي استخراج الصوت.", "Audio extraction cancelled."))
                } catch (error: Exception) {
                    notify(error.localizedMessage ?: trSync(isArabic, "تعذر استخراج الصوت.", "Audio extraction failed."))
                } finally {
                    exporting = false
                    activeJob = null
                }
            }
        }
    }

    val handleFreezeFrame: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null && !clip.isStillImage && draft.clips.size < 12) {
            scope.launch {
                val t = positionMs.coerceIn(clip.safeTrimStartMs, clip.safeTrimEndMs)
                runCatching {
                    mediaEngine.captureFreezeFrame(clip.uriString, t)
                }.onSuccess { png ->
                    val freezeDurMs = (draft.defaultImageDurationSec.coerceIn(1.0f, 15.0f) * 1000f).toLong()
                    val freezeClip = EditorClip(
                        id = "freeze-${UUID.randomUUID().toString().take(8)}",
                        uriString = Uri.fromFile(png).toString(),
                        name = trSync(isArabic, "إطار مجمد", "Freeze"),
                        durationMs = freezeDurMs,
                        width = clip.width,
                        height = clip.height,
                        hasAudio = false,
                        isStillImage = true
                    )
                    val nextClips = draft.clips.toMutableList()
                    val insertIdx = (draft.selectedClipIndex + 1).coerceAtMost(nextClips.size)
                    nextClips.add(insertIdx, freezeClip)
                    commitDraft(draft.copy(clips = nextClips, selectedClipIndex = insertIdx), true)
                    notify(
                        trSync(
                            isArabic,
                            "أُضيف إطار مجمد لمدة ${String.format(java.util.Locale.US, "%.1f", draft.defaultImageDurationSec)} ثانية.",
                            "Added a ${String.format(java.util.Locale.US, "%.1f", draft.defaultImageDurationSec)}s freeze frame."
                        )
                    )
                }.onFailure { err ->
                    notify(err.localizedMessage ?: trSync(isArabic, "تعذر التقاط الإطار.", "Failed to capture frame."))
                }
            }
        }
    }

    val handleReverseClip: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null && !clip.isStillImage && !exporting && !previewBusy) {
            if (clip.reversed && !clip.originalUriString.isNullOrBlank()) {
                val restored = clip.copy(
                    uriString = clip.originalUriString,
                    originalUriString = null,
                    reversed = false
                )
                val nextClips = draft.clips.toMutableList()
                val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                nextClips[idx] = restored
                commitDraft(draft.copy(clips = nextClips), true)
                notify(trSync(isArabic, "استُعيد الاتجاه الأصلي للمقطع.", "Original forward clip restored."))
            } else {
                exporting = true
                progress = 0f
                busyLabel = trSync(isArabic, "جارٍ عكس المقطع…", "Reversing clip…")
                activeJob = scope.launch {
                    try {
                        val reversedFile = mediaEngine.reverseClip(clip) { progress = it }
                        val meta = mediaEngine.probeVideo(Uri.fromFile(reversedFile))
                        val nextClip = clip.copy(
                            uriString = Uri.fromFile(reversedFile).toString(),
                            originalUriString = clip.uriString,
                            durationMs = meta.durationMs.coerceAtLeast(300L),
                            trimStartMs = 0L,
                            trimEndMs = meta.durationMs.coerceAtLeast(300L),
                            hasAudio = false,
                            reversed = true
                        )
                        val nextClips = draft.clips.toMutableList()
                        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                        nextClips[idx] = nextClip
                        draft = draft.copy(clips = nextClips)
                        invalidatePreview()
                        notify(trSync(isArabic, "تم عكس المقطع (حتى 20 ثانية، بلا صوت).", "Clip reversed (up to 20s, video-only)."))
                    } catch (_: CancellationException) {
                        notify(trSync(isArabic, "أُلغي عكس المقطع.", "Reverse cancelled."))
                    } catch (err: Exception) {
                        notify(err.localizedMessage ?: trSync(isArabic, "تعذر عكس المقطع.", "Failed to reverse clip."))
                    } finally {
                        exporting = false
                        activeJob = null
                    }
                }
            }
        }
    }

    BackHandler(enabled = exporting || previewBusy || isRecordingVoiceover) {
        if (isRecordingVoiceover) {
            voiceRecorder.cancel()
            isRecordingVoiceover = false
            notify(trSync(isArabic, "أُلغي تسجيل الصوت.", "Voiceover recording cancelled."))
        } else {
            notify(trSync(isArabic, "يرجى إلغاء المعالجة أولًا قبل الرجوع.", "Please cancel processing before going back."))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = VmSpacing.sm, vertical = VmSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    items(EditorPanel.entries) { panel ->
                        VmChip(
                            label = panel.localizedLabel(isArabic),
                            selected = draft.panel == panel,
                            enabled = !exporting,
                            icon = VmIcons.forPanel(panel),
                            onClick = {
                                draft = draft.copy(panel = panel)
                                scope.launch { listState.animateScrollToItem(2) }
                            }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = VmSpacing.md, end = VmSpacing.md, top = VmSpacing.xxs, bottom = VmSpacing.sm)
                ) {
                    if (exporting || previewBusy) {
                        VmLoadingCard(
                            title = busyLabel,
                            progress = progress,
                            cancelLabel = tr("إلغاء", "Cancel"),
                            onCancel = {
                                mediaEngine.cancelActive()
                                activeJob?.cancel()
                            }
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                        ) {
                            FilledTonalIconButton(
                                onClick = { showSaveDialog = true },
                                enabled = draft.clips.isNotEmpty(),
                                modifier = Modifier.testTag("full_editor_save_button")
                            ) {
                                Icon(VmIcons.Save, contentDescription = tr("حفظ المشروع", "Save project"))
                            }
                            VmButton(
                                label = tr("تصدير الفيديو", "Export video"),
                                icon = VmIcons.Export,
                                enabled = draft.clips.isNotEmpty(),
                                onClick = startExport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("full_editor_export_button")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        VmCenteredContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VmSpacing.xxs, vertical = VmSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, enabled = !exporting && !previewBusy) {
                        Icon(VmIcons.Back, contentDescription = tr("رجوع", "Back"))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draft.name.ifBlank { tr("محرر الفيديو", "Video editor") },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (draft.clips.isEmpty()) {
                                tr("استوديو التحرير متعدد المسارات", "Multi-track editing studio")
                            } else {
                                "${draft.clips.size} ${tr("مقاطع", "clips")} · ${formatDuration(draft.outputDurationMs)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(draft)
                                draft = undoStack.removeAt(undoStack.lastIndex)
                                invalidatePreview()
                            }
                        },
                        enabled = undoStack.isNotEmpty() && !exporting && !previewBusy
                    ) {
                        Icon(VmIcons.Undo, contentDescription = tr("تراجع", "Undo"))
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(draft)
                                draft = redoStack.removeAt(redoStack.lastIndex)
                                invalidatePreview()
                            }
                        },
                        enabled = redoStack.isNotEmpty() && !exporting && !previewBusy
                    ) {
                        Icon(VmIcons.Redo, contentDescription = tr("إعادة", "Redo"))
                    }
                    Box {
                        IconButton(onClick = { showOptionsMenu = true }) {
                            Icon(VmIcons.More, contentDescription = tr("خيارات المشروع", "Project options"))
                        }
                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(tr("حفظ المشروع", "Save project")) },
                                leadingIcon = { Icon(VmIcons.Save, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    if (draft.clips.isNotEmpty()) showSaveDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("مشروع جديد", "New project")) },
                                leadingIcon = { Icon(VmIcons.Add, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    showNewProjectSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("مسودات محفوظة", "Saved drafts")) },
                                leadingIcon = { Icon(VmIcons.History, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    val list = prefs.loadDraftHistory()
                                    if (list.isEmpty()) notify(trSync(isArabic, "لا توجد مسودات محفوظة.", "No saved drafts found."))
                                    else showHistoryDialog = list
                                }
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = VmSpacing.md, vertical = VmSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.md)
                ) {
                    if (exportJobs.isNotEmpty()) {
                        item {
                            ExportStatusBanner(
                                jobs = exportJobs,
                                onClick = { showExportSheet = true },
                                onCancelActive = { ExportManager.cancelActive(context) }
                            )
                        }
                    }

                    item {
                        EditorPreviewCard(
                            player = player,
                            hasClip = draft.selectedClip != null,
                            isPlaying = isPlaying,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            draft = draft,
                            previewBusy = previewBusy,
                            enginePreviewActive = enginePreviewActive,
                            onTogglePlay = { if (player.isPlaying) player.pause() else player.play() },
                            onSeekTo = { targetMs ->
                                positionMs = targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
                                player.seekTo(positionMs)
                            },
                            onStepMs = { delta ->
                                player.pause()
                                val nextPos = (player.currentPosition + delta)
                                    .coerceIn(0L, durationMs.coerceAtLeast(0L))
                                positionMs = nextPos
                                player.seekTo(nextPos)
                            },
                            onRenderPreview = startRenderPreview,
                            onRegionMoved = { l, t -> commitDraft(draft.copy(regionLeft = l, regionTop = t), false) },
                            eyedropperActive = eyedropperActive,
                            onEyedropperTap = { normX, normY ->
                                val clip = draft.selectedClip ?: return@EditorPreviewCard
                                eyedropperActive = false
                                scope.launch {
                                    val bmp = mediaEngine.getThumbnail(clip.uriString, positionMs, 360)
                                    if (bmp != null) {
                                        val px = (normX * (bmp.width - 1)).toInt().coerceIn(0, bmp.width - 1)
                                        val py = (normY * (bmp.height - 1)).toInt().coerceIn(0, bmp.height - 1)
                                        val sampledArgb = bmp.getPixel(px, py)
                                        val solidHex = (0xFF000000L or (sampledArgb.toLong() and 0x00FFFFFFL))
                                        val nextClips = draft.clips.toMutableList()
                                        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                                        nextClips[idx] = clip.copy(chromaKey = clip.chromaKey.copy(keyColorHex = solidHex))
                                        commitDraft(draft.copy(clips = nextClips), true)
                                        notify(
                                            trSync(
                                                isArabic,
                                                "تم التقاط اللون #${String.format("%06X", solidHex and 0xFFFFFFL)}.",
                                                "Sampled Chroma color #${String.format("%06X", solidHex and 0xFFFFFFL)}."
                                            )
                                        )
                                    } else {
                                        notify(trSync(isArabic, "تعذر قراءة بكسل الإطار.", "Could not sample frame pixel."))
                                    }
                                }
                            }
                        )
                    }

                    item {
                        EditorTimeline(
                            draft = draft,
                            playheadMs = positionMs,
                            mediaEngine = mediaEngine,
                            onSelectClip = { idx ->
                                draft = draft.copy(selectedClipIndex = idx)
                                invalidatePreview()
                            },
                            onSeekTimeline = seekToTimelineMs,
                            onTrimChanged = { start, end ->
                                val clip = draft.selectedClip ?: return@EditorTimeline
                                val updated = draft.clips.toMutableList()
                                val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                updated[idx] = clip.copy(trimStartMs = start, trimEndMs = end)
                                commitDraft(draft.copy(clips = updated), false)
                            },
                            onZoomChanged = { z -> draft = draft.copy(timelineZoom = z) },
                            onAudioTrackOffsetChange = { trackId, offsetMs ->
                                val migrated = draft.effectiveAudioTracks.map {
                                    if (it.id == trackId) it.copy(offsetMs = offsetMs.coerceAtLeast(0L)) else it
                                }
                                commitDraft(
                                    draft.copy(
                                        audioTracks = migrated,
                                        musicUri = null,
                                        musicName = null,
                                        voiceoverUri = null,
                                        voiceoverName = null
                                    ),
                                    false
                                )
                            },
                            onToggleAudioTrackMute = { trackId ->
                                val migrated = draft.effectiveAudioTracks.map {
                                    if (it.id == trackId) it.copy(muted = !it.muted) else it
                                }
                                commitDraft(
                                    draft.copy(
                                        audioTracks = migrated,
                                        musicUri = null,
                                        musicName = null,
                                        voiceoverUri = null,
                                        voiceoverName = null
                                    ),
                                    true
                                )
                            },
                            onAddVideo = { videoPicker.launch(arrayOf("video/*")) },
                            onEditTransition = { boundary -> transitionBoundaryIndex = boundary }
                        )
                    }

                    item {
                        EditorSettingsPanel(
                            draft = draft,
                            currentTimelineMs = currentTimelineMs,
                            currentClipOffsetMs = currentClipOffsetMs,
                            isRecordingVoiceover = isRecordingVoiceover,
                            voiceoverElapsedMs = voiceoverElapsedMs,
                            onDraftChange = { commitDraft(it, true) },
                            onSeekTimeline = seekToTimelineMs,
                            onSeekToClipMs = seekToClipOffsetMs,
                            onPickVideo = { videoPicker.launch(arrayOf("video/*")) },
                            onMoveClip = { delta ->
                                val idx = draft.selectedClipIndex
                                val target = idx + delta
                                if (target in draft.clips.indices) {
                                    val next = draft.clips.toMutableList().apply { add(target, removeAt(idx)) }
                                    commitDraft(
                                        draft.copy(
                                            clips = next,
                                            selectedClipIndex = target,
                                            transitionOverrides = draft.retainAdjacentTransitionOverrides(next)
                                        ),
                                        true
                                    )
                                }
                            },
                            onSplitClip = {
                                val clip = draft.selectedClip ?: return@EditorSettingsPanel
                                if (clip.selectedDurationMs < 500L || draft.clips.size >= 12) {
                                    notify(
                                        trSync(
                                            isArabic,
                                            "يحتاج التقسيم إلى مقطع أطول من نصف ثانية ومساحة لمسار إضافي.",
                                            "Splitting needs a clip longer than 0.5 seconds and one free slot."
                                        )
                                    )
                                } else {
                                    val playheadSplit = positionMs
                                        .takeIf { it in (clip.safeTrimStartMs + 250L)..(clip.safeTrimEndMs - 250L) }
                                    val splitPoint = playheadSplit ?: (clip.safeTrimStartMs + clip.selectedDurationMs / 2L)
                                    val left = clip.copy(trimEndMs = splitPoint)
                                    val right = clip.copy(
                                        id = "clip-${UUID.randomUUID().toString().take(8)}",
                                        trimStartMs = splitPoint
                                    )
                                    val nextId = draft.clips.getOrNull(draft.selectedClipIndex + 1)?.id
                                    val nextClips = draft.clips.toMutableList()
                                    nextClips[draft.selectedClipIndex] = left
                                    nextClips.add(draft.selectedClipIndex + 1, right)
                                    val updatedOverrides = draft.transitionOverridesAfterSplit(clip.id, right.id, nextId)
                                    commitDraft(
                                        draft.copy(
                                            clips = nextClips,
                                            selectedClipIndex = draft.selectedClipIndex + 1,
                                            transitionOverrides = draft.copy(transitionOverrides = updatedOverrides)
                                                .retainAdjacentTransitionOverrides(nextClips)
                                        ),
                                        true
                                    )
                                }
                            },
                            onDuplicateClip = {
                                val clip = draft.selectedClip ?: return@EditorSettingsPanel
                                if (draft.clips.size >= 12) {
                                    notify(trSync(isArabic, "وصلت إلى الحد الأقصى: 12 مقطعًا.", "Maximum 12 clips reached."))
                                } else {
                                    val copy = clip.copy(id = "clip-${UUID.randomUUID().toString().take(8)}")
                                    val nextClips = draft.clips.toMutableList()
                                    val insertIdx = (draft.selectedClipIndex + 1).coerceAtMost(nextClips.size)
                                    nextClips.add(insertIdx, copy)
                                    commitDraft(draft.copy(clips = nextClips, selectedClipIndex = insertIdx), true)
                                }
                            },
                            onFreezeFrame = handleFreezeFrame,
                            onReverseClip = handleReverseClip,
                            onRemoveClip = {
                                if (draft.clips.isNotEmpty()) {
                                    val next = draft.clips.toMutableList().apply {
                                        removeAt(draft.selectedClipIndex.coerceIn(0, lastIndex))
                                    }
                                    val nextIdx = if (next.isEmpty()) 0 else draft.selectedClipIndex.coerceIn(0, next.lastIndex)
                                    commitDraft(
                                        draft.copy(
                                            clips = next,
                                            selectedClipIndex = nextIdx,
                                            transitionOverrides = draft.retainAdjacentTransitionOverrides(next)
                                        ),
                                        true
                                    )
                                }
                            },
                            onPickMusic = { musicPicker.launch(arrayOf("audio/*")) },
                            onPickOverlayImage = {
                                imageOverlayPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickChromaBgImage = {
                                chromaBgPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            eyedropperActive = eyedropperActive,
                            onToggleEyedropper = {
                                eyedropperActive = !eyedropperActive
                                if (eyedropperActive) {
                                    player.pause()
                                }
                            },
                            onImportSrt = { srtImportLauncher.launch(arrayOf("*/*")) },
                            onExportSrt = {
                                val base = draft.name.ifBlank { "videomix" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                srtExportLauncher.launch("${base}_subtitles.srt")
                            },
                            onToggleVoiceoverRecording = toggleVoiceoverRecording,
                            onExtractAudio = startExtractAudio,
                            onRefreshPreview = startRenderPreview
                        )
                    }

                    if (draft.clips.isNotEmpty()) {
                        item {
                            Text(
                                text = tr(
                                    "مجلد الإخراج: Movies/VideMix (فيديو) · Music/VideMix (صوت)",
                                    "Output folder: Movies/VideMix (video) · Music/VideMix (audio)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectSheet) {
        NewProjectSheet(
            onDismiss = { showNewProjectSheet = false },
            onCreate = { configuredDraft ->
                showNewProjectSheet = false
                if (draft.clips.isNotEmpty()) prefs.archiveDraft(draft)
                undoStack.clear()
                redoStack.clear()
                draft = configuredDraft
                invalidatePreview()
            }
        )
    }

    if (showExportDialog) {
        ExportConfigDialog(
            draft = draft,
            exportRunning = fgExportRunning,
            onDraftChange = { commitDraft(it, false) },
            onStartExport = triggerExportWithPermissions,
            onDismiss = { showExportDialog = false }
        )
    }

    if (showSaveDialog) {
        SaveProjectDialog(
            initialName = draft.name,
            clipCount = draft.clips.size,
            durationMs = draft.outputDurationMs,
            onConfirmSave = { newName ->
                val savedDraft = draft.copy(name = newName)
                draft = savedDraft
                prefs.saveActiveDraft(savedDraft)
                prefs.archiveDraft(savedDraft)
                showSaveDialog = false
                notify(trSync(isArabic, "تم حفظ المشروع «$newName» بنجاح.", "Saved project \"$newName\"."))
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    if (showExportSheet) {
        ExportStatusSheet(
            jobs = exportJobs,
            onCancel = { ExportManager.cancelJob(context, it) },
            onRetry = { ExportManager.retryJob(context, it) },
            onDismissJob = { ExportManager.dismissJob(it) },
            onOpenProject = { proj ->
                showExportSheet = false
                onOpenExportedProject(proj)
            },
            onShareProject = { proj -> onShareProject(proj) },
            onDismiss = { showExportSheet = false }
        )
    }

    val pendingRestore = showRestoreDialog
    if (pendingRestore != null) {
        VmConfirmDialog(
            title = tr("استعادة مسودة المحرر؟", "Restore editor draft?"),
            message = tr(
                "عُثر على مشروع تحرير محفوظ محليًا. هل تريد متابعة العمل عليه؟",
                "A saved local editing draft was found. Continue working on it?"
            ),
            confirmLabel = tr("استعادة", "Restore"),
            dismissLabel = tr("مشروع جديد", "New project"),
            icon = VmIcons.History,
            onConfirm = {
                draft = pendingRestore
                showRestoreDialog = null
            },
            onDismiss = {
                prefs.clearActiveDraft()
                showRestoreDialog = null
            }
        )
    }

    val history = showHistoryDialog
    if (history != null) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = null },
            shape = RoundedCornerShape(VmRadius.xl),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("المسودات المحفوظة", "Saved drafts"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)) {
                    history.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (draft.clips.isNotEmpty()) prefs.archiveDraft(draft)
                                    draft = entry.draft
                                    undoStack.clear()
                                    redoStack.clear()
                                    invalidatePreview()
                                    showHistoryDialog = null
                                }
                                .padding(vertical = VmSpacing.xs)
                        ) {
                            Text(
                                text = entry.draft.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.draft.clips.size} ${tr("مقاطع", "clips")} · ${entry.savedAtIso.substringBefore('T')}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = null }) {
                    Text(tr("إغلاق", "Close"))
                }
            }
        )
    }

    val boundary = transitionBoundaryIndex
    if (boundary != null && boundary in 0 until draft.clips.lastIndex) {
        TransitionPickerSheet(
            boundaryIndex = boundary,
            initialSettings = draft.transitionForBoundary(boundary),
            onDismiss = { transitionBoundaryIndex = null },
            onApply = { settings, applyScope ->
                if (applyScope == TransitionApplyScope.ALL_BOUNDARIES) {
                    commitDraft(
                        draft.copy(
                            transition = settings.transition ?: draft.transition,
                            transitionSeconds = if (settings.isEnabled) settings.durationSeconds else 0.0,
                            transitionOverrides = emptyList()
                        ),
                        true
                    )
                } else {
                    val fromId = draft.clips[boundary].id
                    val toId = draft.clips[boundary + 1].id
                    val updated = draft.transitionOverrides
                        .filterNot { it.fromClipId == fromId && it.toClipId == toId }
                        .toMutableList()
                    updated.add(
                        EditorTransitionOverride(
                            fromClipId = fromId,
                            toClipId = toId,
                            transition = settings.transition,
                            durationSeconds = if (settings.isEnabled) settings.durationSeconds else 0.0
                        )
                    )
                    commitDraft(draft.copy(transitionOverrides = updated), true)
                }
                transitionBoundaryIndex = null
            }
        )
    }

    val success = exportSuccess
    if (success != null) {
        val (media, encoder, elapsedMs) = success
        AlertDialog(
            onDismissRequest = { exportSuccess = null },
            shape = RoundedCornerShape(VmRadius.xl),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = VmIcons.Success,
                    contentDescription = null,
                    tint = VideoMixTheme.colors.success,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = { Text(tr("اكتمل التصدير", "Export complete"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(media.filePath, style = MaterialTheme.typography.bodySmall)
                    Text("${readableSize(media.sizeBytes)} · ${formatDuration(elapsedMs)}")
                    Text(encoder, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        tr(
                            "حُفظ الملف في مجلد VideMix وأُضيف إلى أعمالك الأخيرة.",
                            "Saved in the VideMix folder and added to recent work."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onShare(media) }) {
                    Text(tr("مشاركة", "Share"))
                }
            },
            confirmButton = {
                VmButton(label = tr("تم", "Done"), compact = true, onClick = { exportSuccess = null })
            }
        )
    }
}
