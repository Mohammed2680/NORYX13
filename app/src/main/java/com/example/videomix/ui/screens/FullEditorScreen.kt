package com.example.videomix.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.videomix.domain.ArchivedDraft
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.EditorPanel
import com.example.videomix.domain.EditorTransitionOverride
import com.example.videomix.domain.MediaProject
import com.example.videomix.domain.formatDuration
import com.example.videomix.domain.readableSize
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun FullEditorScreen(
    defaultBitrate: Int,
    mediaEngine: MediaEngine,
    prefs: PreferencesRepository,
    onBack: () -> Unit,
    onExported: (MediaProject) -> Unit,
    onShare: (PublishedMedia) -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf(EditorDraft()) }
    val undoStack = remember { mutableStateListOf<EditorDraft>() }
    val redoStack = remember { mutableStateListOf<EditorDraft>() }

    var showRestoreDialog by remember { mutableStateOf<EditorDraft?>(null) }
    var showHistoryDialog by remember { mutableStateOf<List<ArchivedDraft>?>(null) }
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
    var pendingExportAfterPerm by remember { mutableStateOf(false) }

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
            enginePreviewFile?.let { runCatching { it.delete() } }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d > 0) durationMs = d
            delay(160L)
        }
    }

    LaunchedEffect(Unit) {
        val saved = prefs.loadActiveDraft()
        if (saved != null && saved.clips.isNotEmpty()) {
            showRestoreDialog = saved
        }
    }

    val activeUriString = if (enginePreviewActive && enginePreviewFile != null) {
        Uri.fromFile(enginePreviewFile).toString()
    } else {
        draft.selectedClip?.uriString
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

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val nextClips = draft.clips.toMutableList()
            val maxNew = (8 - nextClips.size).coerceAtLeast(0)
            if (maxNew == 0) {
                notify(trSync(isArabic, "وصلت إلى الحد الأقصى: 8 مقاطع.", "The maximum of 8 clips has been reached."))
                return@launch
            }
            val existing = nextClips.map { it.uriString }.toSet()
            uris.take(maxNew).forEach { uri ->
                if (!existing.contains(uri.toString())) {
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
            commitDraft(draft.copy(musicUri = uri.toString(), musicName = name), true)
            notify(trSync(isArabic, "أُضيف مسار الموسيقى إلى المشروع.", "Music track added to the project."))
        }
    }

    val runExportInternal: () -> Unit = {
        if (draft.clips.isNotEmpty() && !exporting && !previewBusy) {
            val snapshot = draft
            exporting = true
            progress = 0f
            busyLabel = trSync(isArabic, "يُصدّر الفيديو…", "Exporting video…")
            activeJob = scope.launch {
                try {
                    val result = mediaEngine.exportEditorDraft(snapshot) { progress = it }
                    val media = result.outputs.first()
                    onExported(
                        MediaProject(
                            path = media.filePath,
                            contentUri = media.contentUri.toString(),
                            name = media.displayName,
                            createdAtEpochMs = System.currentTimeMillis(),
                            isAudio = false,
                            durationMs = snapshot.outputDurationMs,
                            sizeBytes = media.sizeBytes
                        )
                    )
                    exportSuccess = Triple(media, result.encoderLabel, result.elapsedMs)
                } catch (_: CancellationException) {
                    notify(trSync(isArabic, "أُلغي التصدير.", "Export cancelled."))
                } catch (error: Exception) {
                    notify(error.localizedMessage ?: trSync(isArabic, "تعذّر تصدير الفيديو.", "Video export failed."))
                } finally {
                    exporting = false
                    activeJob = null
                }
            }
        }
    }

    val legacyStoragePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingExportAfterPerm = false
        if (granted) runExportInternal()
        else notify(trSync(isArabic, "يرجى السماح بإذن التخزين لحفظ الفيديو.", "Please allow storage permission to save exports."))
    }

    val startExport: () -> Unit = {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingExportAfterPerm = true
            legacyStoragePerm.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            runExportInternal()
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
        if (clip != null && !exporting && !previewBusy) {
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

    BackHandler(enabled = exporting || previewBusy) {
        notify(trSync(isArabic, "يرجى إلغاء المعالجة أولًا قبل الرجوع.", "Please cancel processing before going back."))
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
                                onClick = {
                                    prefs.saveActiveDraft(draft)
                                    notify(trSync(isArabic, "حُفظت المسودة على الجهاز.", "Draft saved on this device."))
                                },
                                enabled = draft.clips.isNotEmpty()
                            ) {
                                Icon(VmIcons.Save, contentDescription = tr("حفظ المسودة", "Save draft"))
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
                            text = tr("محرر الفيديو", "Video editor"),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (draft.clips.isEmpty()) {
                                tr("استوديو التحرير متعدد المقاطع", "Multi-clip editing studio")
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
                                text = { Text(tr("حفظ المسودة", "Save draft")) },
                                leadingIcon = { Icon(VmIcons.Save, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    if (draft.clips.isNotEmpty()) {
                                        prefs.saveActiveDraft(draft)
                                        notify(trSync(isArabic, "حُفظت المسودة على الجهاز.", "Draft saved on this device."))
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("مشروع جديد", "New project")) },
                                leadingIcon = { Icon(VmIcons.Add, contentDescription = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    if (draft.clips.isNotEmpty()) prefs.archiveDraft(draft)
                                    undoStack.clear()
                                    redoStack.clear()
                                    draft = EditorDraft()
                                    invalidatePreview()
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
                            onRenderPreview = startRenderPreview,
                            onRegionMoved = { l, t -> commitDraft(draft.copy(regionLeft = l, regionTop = t), false) }
                        )
                    }

                    item {
                        EditorTimeline(
                            draft = draft,
                            mediaEngine = mediaEngine,
                            onSelectClip = { idx ->
                                draft = draft.copy(selectedClipIndex = idx)
                                invalidatePreview()
                            },
                            onTrimChanged = { start, end ->
                                val clip = draft.selectedClip ?: return@EditorTimeline
                                val updated = draft.clips.toMutableList()
                                val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                                updated[idx] = clip.copy(trimStartMs = start, trimEndMs = end)
                                commitDraft(draft.copy(clips = updated), false)
                            },
                            onAddVideo = { videoPicker.launch(arrayOf("video/*")) },
                            onEditTransition = { boundary -> transitionBoundaryIndex = boundary }
                        )
                    }

                    item {
                        EditorSettingsPanel(
                            draft = draft,
                            onDraftChange = { commitDraft(it, true) },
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
                                if (clip.selectedDurationMs < 500L || draft.clips.size >= 8) {
                                    notify(
                                        trSync(
                                            isArabic,
                                            "يحتاج التقسيم إلى مقطع أطول من نصف ثانية ومساحة لمسار إضافي.",
                                            "Splitting needs a clip longer than 0.5 seconds and one free slot."
                                        )
                                    )
                                } else {
                                    val mid = clip.safeTrimStartMs + clip.selectedDurationMs / 2L
                                    val left = clip.copy(trimEndMs = mid)
                                    val right = clip.copy(
                                        id = "clip-${UUID.randomUUID().toString().take(8)}",
                                        trimStartMs = mid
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
