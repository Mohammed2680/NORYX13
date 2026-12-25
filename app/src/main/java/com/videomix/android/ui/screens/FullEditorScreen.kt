package com.videomix.android.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import com.videomix.android.ui.screens.editor.VmWorkspaceResizeHandle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.videomix.android.data.AnimatedStickerStore
import com.videomix.android.data.LiveClipAudioProcessor
import com.videomix.android.data.MediaEngine
import com.videomix.android.data.PreferencesRepository
import com.videomix.android.data.PublishedMedia
import com.videomix.android.data.SrtParser
import com.videomix.android.data.VoiceRecorder
import com.videomix.android.domain.AnimatedStickerType
import com.videomix.android.domain.ArchivedDraft
import com.videomix.android.domain.AudioPickMode
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.EditorTransitionOverride
import com.videomix.android.domain.MediaProject
import com.videomix.android.domain.NoiseReductionMode
import com.videomix.android.domain.SavedAudioEntry
import com.videomix.android.domain.formatDuration
import com.videomix.android.domain.readableSize
import com.videomix.android.export.ExportJobStatus
import com.videomix.android.export.ExportManager
import com.videomix.android.ui.screens.export.ExportConfigDialog
import com.videomix.android.ui.screens.export.ExportStatusBanner
import com.videomix.android.ui.screens.export.ExportStatusSheet
import com.videomix.android.ui.screens.export.SaveProjectDialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmCenteredContainer
import com.videomix.android.ui.designsystem.VmChip
import com.videomix.android.ui.designsystem.VmConfirmDialog
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmLoadingCard
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.l10n.localizedLabel
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.l10n.trSync
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

import android.graphics.BitmapFactory
import com.videomix.android.data.FontManager
import com.videomix.android.data.ImportedFontRecord
import com.videomix.android.domain.BrushStyle
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.EditorEffect
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.ImageDisplayMode
import com.videomix.android.domain.LayerDrawingStroke
import com.videomix.android.domain.LayerEffectStyle
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.MotionPreset
import com.videomix.android.domain.OverlayAnimation
import com.videomix.android.domain.OverlayExitAnimation
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.EditorOrientationMode
import com.videomix.android.domain.EditorSelectionMode
import com.videomix.android.domain.EditorSettings
import com.videomix.android.domain.computeAudioTrackPlaybackState
import com.videomix.android.domain.computePinchZoomAroundCentroid
import com.videomix.android.domain.computeVideoClipPlayerVolume
import com.videomix.android.domain.duplicateAudioTrackInDraft
import com.videomix.android.domain.extractClipAudioAsLayer
import com.videomix.android.domain.extractVideoLayerAudioAsLayer
import com.videomix.android.domain.removeAudioTrackFromDraft
import com.videomix.android.domain.slipLayerSource
import com.videomix.android.domain.slipLayerWindow
import com.videomix.android.domain.splitLayerAtTime
import kotlin.math.abs
import com.videomix.android.ui.screens.editor.ChooseAudioOverlay
import com.videomix.android.ui.screens.editor.EditorAddLayerSheet
import com.videomix.android.ui.screens.editor.EditorAudioTrackDarkPanel
import com.videomix.android.ui.screens.editor.EditorBottomToolbar
import com.videomix.android.ui.screens.editor.EditorFontLibrarySheet
import com.videomix.android.ui.screens.editor.EditorGlobalPortraitBar
import com.videomix.android.ui.screens.editor.EditorInspectorTab
import com.videomix.android.ui.screens.editor.EditorLandscapeInspector
import com.videomix.android.ui.screens.editor.EditorLayerContextPanel
import com.videomix.android.ui.screens.editor.EditorStudioHubPanel
import com.videomix.android.ui.screens.editor.EditorSettingsOverlay
import com.videomix.android.ui.screens.editor.EditorToolbarAction
import com.videomix.android.ui.screens.editor.LandscapeToolItem

private val MainClipPanels = listOf(
    EditorPanel.CLIPS,
    EditorPanel.AUDIO,
    EditorPanel.VOLUME_ENVELOPE,
    EditorPanel.EQ,
    EditorPanel.REVERB,
    EditorPanel.NOISE_REDUCER,
    EditorPanel.VOICE_CHANGER,
    EditorPanel.SPEED,
    EditorPanel.SPEED_CURVE,
    EditorPanel.PAN_ZOOM,
    EditorPanel.ROTATE_MIRROR,
    EditorPanel.COLOR,
    EditorPanel.ADJUST,
    EditorPanel.CLIP_GRAPHICS,
    EditorPanel.EFFECTS,
    EditorPanel.BACKGROUND,
    EditorPanel.VIGNETTE,
    EditorPanel.TEXT,
    EditorPanel.STICKERS,
    EditorPanel.DRAWING,
    EditorPanel.ANIMATION,
    EditorPanel.CHROMA_KEY,
    EditorPanel.TRANSITIONS,
    EditorPanel.CLIP_INFO
)

@Composable
fun FullEditorScreen(
    defaultBitrate: Int,
    mediaEngine: MediaEngine,
    prefs: PreferencesRepository,
    initialDraft: EditorDraft? = null,
    autoOpenGallery: Boolean = false,
    onBack: () -> Unit,
    onExported: (MediaProject) -> Unit,
    onOpenExportedProject: (MediaProject) -> Unit = {},
    onShare: (PublishedMedia) -> Unit,
    onShareProject: (MediaProject) -> Unit = {},
    onOrientationModeChanged: (EditorOrientationMode) -> Unit = {}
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
    var textSubTab by remember { mutableIntStateOf(0) }
    var autoGalleryLaunched by remember { mutableStateOf(false) }
    var landscapeShowToolGrid by remember { mutableStateOf(true) }
    var landscapeInlineTrimOpen by remember { mutableStateOf(false) }
    var isTimelineExpanded by remember { mutableStateOf(false) }
    var portraitShowPanelDetail by remember { mutableStateOf(false) }
    var portraitPreviewFractionOverride by rememberSaveable { mutableStateOf<Float?>(null) }
    var landscapeTimelineFractionOverride by rememberSaveable { mutableStateOf<Float?>(null) }

    // Layers, Drawing & Font Library state
    var importedFonts by remember { mutableStateOf(prefs.loadImportedFonts()) }
    var showAddLayerSheet by remember { mutableStateOf(false) }
    var showFontLibrarySheet by remember { mutableStateOf(false) }
    var fontLibraryTargetLayerId by remember { mutableStateOf<String?>(null) }
    var drawingModeActive by remember { mutableStateOf(false) }
    var activeBrushStyle by remember { mutableStateOf(BrushStyle.PEN) }
    var activeBrushColorHex by remember { mutableLongStateOf(0xFFFF5C8AL) }
    var activeBrushSize by remember { mutableFloatStateOf(0.014f) }
    var activeBrushOpacity by remember { mutableFloatStateOf(1.0f) }
    var activeEraser by remember { mutableStateOf(false) }
    var activeDrawingShape by remember { mutableStateOf(com.videomix.android.domain.DrawingShape.FREEHAND) }
    var landscapeClipSubTool by remember { mutableStateOf<String?>(null) }
    val strokeRedoStack = remember { mutableStateListOf<LayerDrawingStroke>() }
    var pinchSnapshotDraft by remember { mutableStateOf<EditorDraft?>(null) }

    // 3-Level Contextual State Machine: GLOBAL_HUB / MAIN_CLIP / LAYER (persisted across rotation)
    val selectionModeSaver = remember {
        Saver<EditorSelectionMode, String>(
            save = { mode ->
                when (mode) {
                    EditorSelectionMode.GlobalHub -> "hub"
                    is EditorSelectionMode.MainClip -> "clip:${mode.clipIndex}"
                    is EditorSelectionMode.Layer -> "layer:${mode.layerId}"
                    is EditorSelectionMode.AudioTrack -> "audio:${mode.trackId}"
                }
            },
            restore = { raw ->
                when {
                    raw.startsWith("clip:") -> EditorSelectionMode.MainClip(raw.removePrefix("clip:").toIntOrNull() ?: 0)
                    raw.startsWith("layer:") -> EditorSelectionMode.Layer(raw.removePrefix("layer:"))
                    raw.startsWith("audio:") -> EditorSelectionMode.AudioTrack(raw.removePrefix("audio:"))
                    else -> EditorSelectionMode.GlobalHub
                }
            }
        )
    }
    var selectionMode by rememberSaveable(stateSaver = selectionModeSaver) {
        mutableStateOf<EditorSelectionMode>(EditorSelectionMode.GlobalHub)
    }
    var showProjectSettingsDialog by remember { mutableStateOf(false) }
    var editorSettings by remember { mutableStateOf(prefs.loadEditorSettings()) }
    var isExpandedPreview by rememberSaveable { mutableStateOf(false) }
    var replaceLayerTargetId by remember { mutableStateOf<String?>(null) }
    var audioPickMode by remember { mutableStateOf<AudioPickMode?>(null) }
    var audioReplaceTargetId by remember { mutableStateOf<String?>(null) }
    var savedAudioLibrary by remember { mutableStateOf(prefs.loadSavedAudioLibrary()) }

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

    val liveClipAudioProcessor = remember { LiveClipAudioProcessor() }
    val player = remember {
        @androidx.annotation.OptIn(UnstableApi::class)
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(liveClipAudioProcessor))
                .build()
        }
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by rememberSaveable { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    // Independent live playback pool for extracted audio, music, and voiceover tracks.
    // Completely decoupled from the main video clip's mute state and AudioProcessor.
    val audioTrackPlayers = remember { mutableMapOf<String, ExoPlayer>() }
    val audioTrackUris = remember { mutableMapOf<String, String>() }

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
            audioTrackPlayers.values.forEach { runCatching { it.release() } }
            audioTrackPlayers.clear()
            audioTrackUris.clear()
            voiceRecorder.cancel()
            enginePreviewFile?.let { runCatching { it.delete() } }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            liveClipAudioProcessor.updatePlayerPositionMs(positionMs)
            val d = player.duration
            if (d > 0) durationMs = d
            delay(80L)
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
                if (positionMs > 0L) player.seekTo(positionMs)
            }
        } else {
            player.stop()
            player.clearMediaItems()
            positionMs = 0L
            durationMs = activeClip?.safeDurationMs ?: 0L
        }
    }

    LaunchedEffect(
        activeClip?.id,
        activeClip?.safeSpeed,
        activeClip?.safeTrimStartMs,
        activeClip?.selectedDurationMs,
        activeClip?.audioSettings,
        enginePreviewActive
    ) {
        if (!enginePreviewActive && activeClip != null && !activeClip.isStillImage) {
            val clipAudio = activeClip.audioSettings
            val fx = clipAudio.voiceEffect
            val effSpeed = (activeClip.safeSpeed.toFloat() * fx.speedFactor).coerceIn(0.25f, 4.0f)
            val semitoneFactor = Math.pow(2.0, (clipAudio.pitchSemitones.coerceIn(-12f, 12f) / 12.0)).toFloat()
            val speedPitchShift = if (activeClip.keepPitch) 1.0f else effSpeed
            val effPitch = (fx.pitchFactor * semitoneFactor * speedPitchShift).coerceIn(0.5f, 2.0f)
            liveClipAudioProcessor.updateConfig(
                settings = clipAudio,
                clipDurationMs = activeClip.selectedDurationMs,
                clipTrimStartMs = activeClip.safeTrimStartMs,
                clipPlaybackSpeed = effSpeed,
                bypass = false
            )
            liveClipAudioProcessor.updatePlayerPositionMs(positionMs)
            runCatching {
                player.volume = computeVideoClipPlayerVolume(activeClip, enginePreviewActive = false)
                player.playbackParameters = PlaybackParameters(effSpeed, effPitch)
            }
        } else {
            // Bypass live DSP when playing a pre-rendered Transformer preview (prevents double-processing)
            liveClipAudioProcessor.updateConfig(
                settings = com.videomix.android.domain.ClipAudioSettings(),
                clipDurationMs = 0L,
                clipTrimStartMs = 0L,
                clipPlaybackSpeed = 1f,
                bypass = true
            )
            runCatching {
                player.volume = computeVideoClipPlayerVolume(activeClip, enginePreviewActive)
                player.playbackParameters = PlaybackParameters(1f, 1f)
            }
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

    val applyDraftImmediate: (EditorDraft, Boolean) -> Unit = { next, recordHistory ->
        if (recordHistory) {
            undoStack.add(draft)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        draft = next
        invalidatePreview()
    }

    val commitDraft: (EditorDraft, Boolean) -> Unit = { next, recordHistory ->
        if (!exporting && !previewBusy) {
            applyDraftImmediate(next, recordHistory)
        }
    }

    val clipTimelineOffsetMs = remember(draft.clips, draft.selectedClipIndex) {
        var acc = 0L
        for (i in 0 until draft.selectedClipIndex.coerceIn(0, draft.clips.size)) {
            acc += draft.clips[i].outputDurationMs
        }
        acc
    }
    val currentClipSpeed = (activeClip?.safeSpeed ?: 1.0).coerceIn(0.25, 4.0)
    val currentClipOffsetMs = ((positionMs - (activeClip?.safeTrimStartMs ?: 0L)).coerceAtLeast(0L) / currentClipSpeed).toLong()
    val currentTimelineMs = clipTimelineOffsetMs + currentClipOffsetMs

    val activeAudioTracks = draft.effectiveAudioTracks
    val latestAudioTracks by rememberUpdatedState(activeAudioTracks)
    val latestClipTimelineOffsetMs by rememberUpdatedState(clipTimelineOffsetMs)
    val latestClipTrimStartMs by rememberUpdatedState(activeClip?.safeTrimStartMs ?: 0L)
    val latestClipSpeed by rememberUpdatedState(currentClipSpeed)
    val latestHostIsPlaying by rememberUpdatedState(isPlaying)
    val latestEnginePreviewActive by rememberUpdatedState(enginePreviewActive)

    // Real-time independent sync of volume, mute, fade, speed, pitch, play/pause, and seek.
    // NEVER reads activeClip.audioSettings.muted or any video layer mute flag.
    val syncAudioTracksAt: (Long, Boolean) -> Unit = { globalMs, forceSeekWhenPaused ->
        val tracks = latestAudioTracks
        val playing = latestHostIsPlaying
        val preview = latestEnginePreviewActive
        tracks.forEach { track ->
            val tp = audioTrackPlayers[track.id] ?: return@forEach
            val state = computeAudioTrackPlaybackState(
                track = track,
                timelineMs = globalMs,
                hostIsPlaying = playing,
                enginePreviewActive = preview
            )
            runCatching {
                if (abs(tp.volume - state.effectiveVolume) > 0.005f) {
                    tp.volume = state.effectiveVolume
                }
                val curParams = tp.playbackParameters
                if (abs(curParams.speed - state.playbackSpeed) > 0.01f ||
                    abs(curParams.pitch - state.pitchFactor) > 0.01f
                ) {
                    tp.playbackParameters = PlaybackParameters(state.playbackSpeed, state.pitchFactor)
                }
                val endedAndShouldReplay = state.shouldPlay && tp.playbackState == Player.STATE_ENDED
                val drift = abs(tp.currentPosition - state.targetSourceMs)
                if (endedAndShouldReplay || drift > 220L || (forceSeekWhenPaused && !playing && drift > 60L)) {
                    tp.seekTo(state.targetSourceMs)
                }
                if (state.shouldPlay) {
                    if (!tp.isPlaying) tp.play()
                } else {
                    if (tp.isPlaying) tp.pause()
                }
            }
        }
    }

    // Keep per-track ExoPlayer instances created/released in lockstep with draft.effectiveAudioTracks.
    // handleAudioFocus = false ensures multiple audio tracks play simultaneously with video.
    val trackIdentityKey = remember(activeAudioTracks) {
        activeAudioTracks.map { it.id to it.uriString }
    }
    LaunchedEffect(trackIdentityKey) {
        val activeIds = activeAudioTracks.map { it.id }.toSet()
        val staleIds = audioTrackPlayers.keys.filter { it !in activeIds }
        staleIds.forEach { staleId ->
            audioTrackPlayers.remove(staleId)?.let { runCatching { it.release() } }
            audioTrackUris.remove(staleId)
        }
        activeAudioTracks.forEach { track ->
            val existingUri = audioTrackUris[track.id]
            if (existingUri != track.uriString) {
                audioTrackPlayers.remove(track.id)?.let { runCatching { it.release() } }
                val parsedUri = if (track.uriString.startsWith("/")) {
                    Uri.fromFile(File(track.uriString))
                } else {
                    Uri.parse(track.uriString)
                }
                val trackId = track.id
                val trackPlayer = ExoPlayer.Builder(context)
                    .setAudioAttributes(AudioAttributes.DEFAULT, false)
                    .build()
                    .apply {
                        repeatMode = Player.REPEAT_MODE_OFF
                        addListener(object : Player.Listener {
                            override fun onPlaybackStateChanged(playbackState: Int) {
                                if (playbackState == Player.STATE_READY) {
                                    val livePos = player.currentPosition.coerceAtLeast(0L)
                                    val liveGlobal = latestClipTimelineOffsetMs +
                                        ((livePos - latestClipTrimStartMs).coerceAtLeast(0L) / latestClipSpeed).toLong()
                                    syncAudioTracksAt(liveGlobal, true)
                                }
                            }

                            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                                val trackLabel = latestAudioTracks.firstOrNull { it.id == trackId }?.name.orEmpty()
                                android.util.Log.e("VideoMixAudio", "Track playback failed [$trackId:$trackLabel]", error)
                                notify(
                                    trSync(
                                        isArabic,
                                        "تعذر تشغيل المسار الصوتي: ${trackLabel.ifBlank { trackId }}",
                                        "Unable to play audio track: ${trackLabel.ifBlank { trackId }}"
                                    )
                                )
                            }
                        })
                        setMediaItem(MediaItem.fromUri(parsedUri))
                        prepare()
                    }
                audioTrackPlayers[track.id] = trackPlayer
                audioTrackUris[track.id] = track.uriString
            }
        }
    }

    LaunchedEffect(activeAudioTracks, isPlaying, enginePreviewActive, currentTimelineMs, trackIdentityKey) {
        syncAudioTracksAt(currentTimelineMs, true)
    }

    LaunchedEffect(isPlaying, enginePreviewActive) {
        while (isPlaying && !enginePreviewActive) {
            val livePos = player.currentPosition.coerceAtLeast(0L)
            val liveGlobalMs = latestClipTimelineOffsetMs +
                ((livePos - latestClipTrimStartMs).coerceAtLeast(0L) / latestClipSpeed).toLong()
            syncAudioTracksAt(liveGlobalMs, false)
            delay(80L)
        }
    }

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
            liveClipAudioProcessor.updatePlayerPositionMs(rawPos)
            runCatching { player.seekTo(rawPos) }
            syncAudioTracksAt(safeGlobal, true)
        }
    }

    val seekToClipOffsetMs: (Long) -> Unit = { offsetMs ->
        val clip = draft.selectedClip
        if (clip != null && !clip.isStillImage) {
            val target = (clip.safeTrimStartMs + offsetMs).coerceIn(clip.safeTrimStartMs, clip.safeTrimEndMs)
            positionMs = target
            liveClipAudioProcessor.updatePlayerPositionMs(target)
            runCatching { player.seekTo(target) }
            val nextGlobal = clipTimelineOffsetMs + (offsetMs / clip.safeSpeed.coerceIn(0.25, 4.0)).toLong()
            syncAudioTracksAt(nextGlobal, true)
        }
    }

    val importMediaUris: (List<Uri>, Boolean) -> Unit = { uris, replaceCurrent ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val isImageUri: (Uri) -> Boolean = { u ->
                    val mime = context.contentResolver.getType(u)
                    mime?.startsWith("image/") == true
                }
                val buildClipFromUri: suspend (Uri) -> EditorClip? = { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        if (isImageUri(uri)) {
                            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream, null, opts)
                            }
                            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
                            val durMs = (draft.defaultImageDurationSec.coerceIn(1.0f, 15.0f) * 1000f).toLong()
                            EditorClip(
                                id = "img-${UUID.randomUUID().toString().take(8)}",
                                uriString = uri.toString(),
                                name = name,
                                durationMs = durMs,
                                width = opts.outWidth.coerceAtLeast(720),
                                height = opts.outHeight.coerceAtLeast(720),
                                hasAudio = false,
                                isStillImage = true
                            )
                        } else {
                            val meta = mediaEngine.probeVideo(uri)
                            EditorClip(
                                id = "clip-${UUID.randomUUID().toString().take(8)}",
                                uriString = uri.toString(),
                                name = meta.displayName,
                                durationMs = meta.durationMs.coerceAtLeast(500L),
                                width = meta.width,
                                height = meta.height,
                                hasAudio = meta.hasAudio,
                                isStillImage = false
                            )
                        }
                    }.getOrNull()
                }

                if (replaceCurrent && draft.selectedClip != null) {
                    val replacement = buildClipFromUri(uris.first())
                    if (replacement != null) {
                        val old = draft.selectedClip!!
                        val nextClips = draft.clips.toMutableList()
                        val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                        nextClips[idx] = replacement.copy(id = old.id)
                        commitDraft(draft.copy(clips = nextClips), true)
                        notify(trSync(isArabic, "تم استبدال المقطع بنجاح.", "Media replaced."))
                    }
                    return@launch
                }

                val nextClips = draft.clips.toMutableList()
                val maxNew = (12 - nextClips.size).coerceAtLeast(0)
                if (maxNew == 0) {
                    notify(trSync(isArabic, "وصلت إلى الحد الأقصى: 12 مقطعًا.", "The maximum of 12 clips has been reached."))
                    return@launch
                }
                uris.take(maxNew).forEach { uri ->
                    buildClipFromUri(uri)?.let { nextClips.add(it) }
                }
                if (nextClips.size > draft.clips.size) {
                    val newName = if (draft.clips.isEmpty()) nextClips.first().name.substringBeforeLast('.') else draft.name
                    commitDraft(
                        draft.copy(name = newName, clips = nextClips, selectedClipIndex = nextClips.lastIndex),
                        true
                    )
                    val addedCount = nextClips.size - draft.clips.size
                    notify(
                        trSync(
                            isArabic,
                            "تم استيراد $addedCount ملف إلى الخط الزمني.",
                            "Imported $addedCount item(s) to the timeline."
                        )
                    )
                }
            }
        }
    }

    // Zero-permission Photo Picker for multiple videos & images (auto-launched after Create Project)
    val mediaGalleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        importMediaUris(uris, false)
    }

    val addImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) importMediaUris(listOf(uri), false)
    }

    val replaceMediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) importMediaUris(listOf(uri), true)
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        importMediaUris(uris, false)
    }

    // Immediately launch Android media gallery right after Create Project -> FullEditorRoute
    LaunchedEffect(autoOpenGallery) {
        if (autoOpenGallery && !autoGalleryLaunched) {
            autoGalleryLaunched = true
            mediaGalleryPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
        }
    }

    val openChooseAudio: (AudioPickMode, String?) -> Unit = { mode, targetTrackId ->
        savedAudioLibrary = prefs.loadSavedAudioLibrary()
        audioReplaceTargetId = targetTrackId
        audioPickMode = mode
    }

    val applyPickedAudio: (SavedAudioEntry, AudioPickMode, String?) -> Unit = { entry, mode, targetTrackId ->
        prefs.rememberAudioEntry(entry)
        savedAudioLibrary = prefs.loadSavedAudioLibrary()
        val currentTracks = draft.effectiveAudioTracks
        val shouldReplace = (mode == AudioPickMode.REPLACE || mode == AudioPickMode.CHANGE) &&
            targetTrackId != null &&
            currentTracks.any { it.id == targetTrackId }
        val nextTracks = if (shouldReplace) {
            currentTracks.map { existing ->
                if (existing.id == targetTrackId) {
                    existing.copy(
                        uriString = entry.uriString,
                        name = entry.name,
                        durationMs = entry.durationMs,
                        isVoiceover = entry.isVoiceover
                    )
                } else {
                    existing
                }
            }
        } else {
            val newTrack = AudioTrackItem(
                uriString = entry.uriString,
                name = entry.name,
                isVoiceover = entry.isVoiceover,
                volume = if (entry.isVoiceover) 1.0f else 0.75f,
                speed = 1.0f,
                offsetMs = currentTimelineMs.coerceAtLeast(0L),
                durationMs = entry.durationMs,
                voiceEffect = if (entry.isVoiceover) draft.voiceEffect else com.videomix.android.domain.VoiceEffect.NONE
            )
            currentTracks + newTrack
        }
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
        audioPickMode = null
        audioReplaceTargetId = null
        notify(
            if (shouldReplace) {
                trSync(isArabic, "تم استبدال المسار الصوتي مع الحفاظ على التعديلات.", "Audio track replaced while preserving edits.")
            } else {
                trSync(isArabic, "أُضيف مسار صوتي جديد إلى الخط الزمني.", "Audio track added to the timeline.")
            }
        )
    }

    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val activeMode = audioPickMode ?: AudioPickMode.ADD
        val activeTargetId = audioReplaceTargetId
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val audioDur = mediaEngine.probeAudioDurationMs(uri)
            applyPickedAudio(
                SavedAudioEntry(
                    uriString = uri.toString(),
                    name = name,
                    durationMs = audioDur,
                    isVoiceover = false
                ),
                activeMode,
                activeTargetId
            )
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

    // Zero-permission Photo Picker for Chroma Key background replacement image (video layers / main video clip only)
    val chromaBgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val targetLayer = draft.selectedLayer
        if (targetLayer != null && targetLayer.type == LayerType.VIDEO) {
            val nextLayers = draft.layers.map {
                if (it.id == targetLayer.id) {
                    it.copy(chromaKey = it.chromaKey.copy(backgroundImageUri = uri.toString(), backgroundVideoUri = null))
                } else it
            }
            commitDraft(draft.copy(layers = nextLayers), true)
            notify(trSync(isArabic, "تم تعيين صورة خلفية لطبقة الفيديو.", "Chroma background image set for video layer."))
        } else if (targetLayer == null && draft.selectedClip?.isStillImage == false) {
            val clip = draft.selectedClip!!
            val nextClips = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
            nextClips[idx] = clip.copy(
                chromaKey = clip.chromaKey.copy(backgroundImageUri = uri.toString(), backgroundVideoUri = null)
            )
            commitDraft(draft.copy(clips = nextClips), true)
            notify(trSync(isArabic, "تم تعيين صورة خلفية الكروما.", "Chroma background image set."))
        } else {
            notify(trSync(isArabic, "الكروما متاحة لطبقات ومقاطع الفيديو فقط.", "Chroma Key is only available for video layers and clips."))
        }
    }

    // Zero-permission Photo Picker for Chroma Key moving video background replacement (video layers / main video clip only)
    val chromaBgVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val targetLayer = draft.selectedLayer
        if (targetLayer != null && targetLayer.type == LayerType.VIDEO) {
            val nextLayers = draft.layers.map {
                if (it.id == targetLayer.id) {
                    it.copy(chromaKey = it.chromaKey.copy(backgroundVideoUri = uri.toString(), backgroundImageUri = null))
                } else it
            }
            commitDraft(draft.copy(layers = nextLayers), true)
            notify(trSync(isArabic, "تم تعيين فيديو خلفية لطبقة الفيديو.", "Chroma moving video background set for video layer."))
        } else if (targetLayer == null && draft.selectedClip?.isStillImage == false) {
            val clip = draft.selectedClip!!
            val nextClips = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
            nextClips[idx] = clip.copy(
                chromaKey = clip.chromaKey.copy(backgroundVideoUri = uri.toString(), backgroundImageUri = null)
            )
            commitDraft(draft.copy(clips = nextClips), true)
            notify(trSync(isArabic, "تم تعيين فيديو متحرك لخلفية الكروما.", "Chroma moving video background set."))
        } else {
            notify(trSync(isArabic, "الكروما متاحة لطبقات ومقاطع الفيديو فقط.", "Chroma Key is only available for video layers and clips."))
        }
    }

    // Zero-permission Photo Picker for adding a real overlapping VIDEO layer
    val layerVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val meta = runCatching { mediaEngine.probeVideo(uri) }.getOrNull()
            val srcDur = (meta?.durationMs ?: 4500L).coerceAtLeast(500L)
            val totalDur = draft.outputDurationMs.coerceAtLeast(srcDur)
            val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
            val end = (start + srcDur).coerceAtMost(totalDur).coerceAtLeast(start + 500L)
            val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
            val layer = EditorLayer(
                name = name.substringBeforeLast('.').take(18).ifBlank { trSync(isArabic, "فيديو", "Video") },
                type = LayerType.VIDEO,
                startMs = start,
                endMs = end,
                zIndex = nextZ,
                scale = 0.7f,
                mediaUri = uri.toString(),
                sourceStartMs = 0L,
                sourceEndMs = srcDur,
                sourceDurationMs = srcDur,
                clipSpeed = 1f
            )
            commitDraft(
                draft.copy(
                    layers = draft.layers + layer,
                    selectedLayerId = layer.id
                ),
                true
            )
            selectionMode = EditorSelectionMode.Layer(layer.id)
            notify(trSync(isArabic, "أُضيفت طبقة فيديو متراكبة.", "Overlapping video layer added."))
            listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2)
        }
    }

    // Zero-permission SAF picker for importing external animated GIF or Lottie JSON stickers
    val animatedStickerImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val (displayName, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val result = withContext(Dispatchers.IO) {
                AnimatedStickerStore.importSticker(context, uri, displayName)
            }
            result.onSuccess { imported ->
                val selectedSticker = draft.selectedLayer?.takeIf { it.type == LayerType.STICKER }
                if (selectedSticker != null) {
                    val updated = selectedSticker.copy(
                        name = imported.displayName.take(18),
                        animatedStickerType = imported.type,
                        animatedStickerUri = imported.localFileUri,
                        animatedStickerLoop = true,
                        animatedStickerSpeed = 1f
                    )
                    val nextLayers = draft.layers.map { if (it.id == updated.id) updated else it }
                    commitDraft(draft.copy(layers = nextLayers, selectedLayerId = updated.id), true)
                } else {
                    val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
                    val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
                    val end = (start + 4500L).coerceAtMost(totalDur)
                    val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
                    val layer = EditorLayer(
                        name = imported.displayName.take(18),
                        type = LayerType.STICKER,
                        startMs = start,
                        endMs = end,
                        zIndex = nextZ,
                        animatedStickerType = imported.type,
                        animatedStickerUri = imported.localFileUri,
                        animatedStickerLoop = true,
                        animatedStickerSpeed = 1f
                    )
                    commitDraft(
                        draft.copy(
                            layers = draft.layers + layer,
                            selectedLayerId = layer.id
                        ),
                        true
                    )
                    selectionMode = EditorSelectionMode.Layer(layer.id)
                }
                notify(
                    trSync(
                        isArabic,
                        "تم استيراد ملصق متحرك: ${imported.displayName}",
                        "Imported animated sticker: ${imported.displayName}"
                    )
                )
            }.onFailure { err ->
                notify(
                    err.localizedMessage
                        ?: trSync(isArabic, "تعذر استيراد الملصق المتحرك.", "Could not import animated sticker.")
                )
            }
        }
    }

    // Zero-permission Photo Picker for adding an independent IMAGE layer
    val layerImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
            val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
            val end = (start + 4500L).coerceAtMost(totalDur)
            val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
            val layer = EditorLayer(
                name = name.substringBeforeLast('.').take(18).ifBlank { trSync(isArabic, "صورة", "Image") },
                type = LayerType.IMAGE,
                startMs = start,
                endMs = end,
                zIndex = nextZ,
                mediaUri = uri.toString()
            )
            commitDraft(
                draft.copy(
                    layers = draft.layers + layer,
                    selectedLayerId = layer.id
                ),
                true
            )
            selectionMode = EditorSelectionMode.Layer(layer.id)
            notify(trSync(isArabic, "أُضيفت طبقة صورة جديدة.", "Image layer added."))
        }
    }

    // Zero-permission Photo Picker for replacing an existing VIDEO layer's media
    val replaceLayerVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = replaceLayerTargetId
        replaceLayerTargetId = null
        if (uri == null || targetId == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val meta = runCatching { mediaEngine.probeVideo(uri) }.getOrNull()
            val srcDur = (meta?.durationMs ?: 4500L).coerceAtLeast(500L)
            val nextLayers = draft.layers.map { l ->
                if (l.id == targetId && l.type == LayerType.VIDEO) {
                    l.copy(
                        name = name.substringBeforeLast('.').take(18).ifBlank { l.name },
                        mediaUri = uri.toString(),
                        sourceStartMs = 0L,
                        sourceEndMs = srcDur,
                        sourceDurationMs = srcDur
                    )
                } else l
            }
            commitDraft(draft.copy(layers = nextLayers), true)
            notify(trSync(isArabic, "تم استبدال فيديو الطبقة.", "Video layer replaced."))
        }
    }

    // Zero-permission Photo Picker for replacing an existing IMAGE layer's media
    val replaceLayerImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = replaceLayerTargetId
        replaceLayerTargetId = null
        if (uri == null || targetId == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val (name, _) = mediaEngine.queryDisplayNameAndSize(uri)
            val nextLayers = draft.layers.map { l ->
                if (l.id == targetId && l.type == LayerType.IMAGE) {
                    l.copy(
                        name = name.substringBeforeLast('.').take(18).ifBlank { l.name },
                        mediaUri = uri.toString()
                    )
                } else l
            }
            commitDraft(draft.copy(layers = nextLayers), true)
            notify(trSync(isArabic, "تم استبدال صورة الطبقة.", "Image layer replaced."))
        }
    }

    // Zero-permission SAF picker for importing local .ttf / .otf fonts
    val fontImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val added = mutableListOf<ImportedFontRecord>()
            var lastError: String? = null
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    FontManager.importFont(context, uri)
                        .onSuccess { added.add(it) }
                        .onFailure { lastError = it.localizedMessage }
                }
            }
            if (added.isNotEmpty()) {
                val updated = importedFonts + added
                importedFonts = updated
                prefs.saveImportedFonts(updated)
                val firstRef = added.first().ref
                val targetId = fontLibraryTargetLayerId
                if (targetId != null) {
                    val nextLayers = draft.layers.map {
                        if (it.id == targetId) it.copy(fontRef = firstRef) else it
                    }
                    commitDraft(draft.copy(layers = nextLayers), true)
                } else {
                    commitDraft(draft.copy(overlayFontRef = firstRef), true)
                }
                notify(
                    trSync(
                        isArabic,
                        "تم استيراد ${added.size} خط محلي بنجاح.",
                        "Imported ${added.size} local font(s)."
                    )
                )
            } else if (lastError != null) {
                notify(
                    trSync(
                        isArabic,
                        "تعذر استيراد الخط: $lastError",
                        "Font import failed: $lastError"
                    )
                )
            }
        }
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
                val activeMode = audioPickMode ?: AudioPickMode.ADD
                val activeTargetId = audioReplaceTargetId
                scope.launch {
                    val voDur = mediaEngine.probeAudioDurationMs(Uri.fromFile(savedFile))
                    val voEntry = SavedAudioEntry(
                        uriString = Uri.fromFile(savedFile).toString(),
                        name = savedFile.name,
                        durationMs = voDur,
                        isVoiceover = true
                    )
                    applyPickedAudio(voEntry, activeMode, activeTargetId)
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
        val clipIdx = draft.selectedClipIndex
        if (clip != null && !clip.isStillImage && !exporting && !previewBusy) {
            if (!clip.hasAudio) {
                notify(trSync(isArabic, "هذا المقطع لا يحتوي على مسار صوتي لاستخراجه.", "This clip has no audio stream to extract."))
            } else {
                exporting = true
                progress = 0f
                busyLabel = trSync(isArabic, "جارٍ استخراج الصوت كطبقة…", "Extracting audio as layer…")
                activeJob = scope.launch {
                    try {
                        val audioFile = mediaEngine.extractClipAudioAsTrackFile(clip) { progress = it }
                        val audioUri = Uri.fromFile(audioFile)
                        val probedDur = mediaEngine.probeAudioDurationMs(audioUri)
                        val labelBase = clip.name.substringBeforeLast('.').ifBlank { trSync(isArabic, "مقطع", "Clip") }
                        val displayName = trSync(isArabic, "صوت مستخرج · $labelBase", "Extracted · $labelBase")
                        val shouldAutoMute = editorSettings.autoMuteAfterAudioExtract
                        val (nextDraft, newTrack) = extractClipAudioAsLayer(
                            draft = draft,
                            clipIndex = clipIdx,
                            extractedUri = audioUri.toString(),
                            displayName = displayName,
                            durationMs = if (probedDur > 0L) probedDur else clip.outputDurationMs,
                            autoMuteSource = shouldAutoMute
                        )
                        applyDraftImmediate(nextDraft, true)
                        selectionMode = EditorSelectionMode.AudioTrack(newTrack.id)
                        notify(
                            if (shouldAutoMute) {
                                trSync(
                                    isArabic,
                                    "تم استخراج الصوت كطبقة مستقلة أسفل المقطع وكتم الصوت الأصلي.",
                                    "Audio extracted as a timeline layer and source clip muted."
                                )
                            } else {
                                trSync(
                                    isArabic,
                                    "تم استخراج الصوت كطبقة مستقلة أسفل المقطع.",
                                    "Audio extracted as a timeline layer."
                                )
                            }
                        )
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
    }

    val handleExtractAudioFromLayer: (EditorLayer) -> Unit = { layer ->
        if (layer.type == LayerType.VIDEO && !layer.mediaUri.isNullOrBlank() && !exporting && !previewBusy) {
            exporting = true
            progress = 0f
            busyLabel = trSync(isArabic, "جارٍ استخراج صوت الطبقة…", "Extracting layer audio…")
            activeJob = scope.launch {
                try {
                    val audioFile = mediaEngine.extractLayerAudioAsTrackFile(layer) { progress = it }
                    val audioUri = Uri.fromFile(audioFile)
                    val probedDur = mediaEngine.probeAudioDurationMs(audioUri)
                    val labelBase = layer.name.substringBeforeLast('.').ifBlank { trSync(isArabic, "طبقة فيديو", "Video layer") }
                    val displayName = trSync(isArabic, "صوت مستخرج · $labelBase", "Extracted · $labelBase")
                    val shouldAutoMute = editorSettings.autoMuteAfterAudioExtract
                    val extracted = extractVideoLayerAudioAsLayer(
                        draft = draft,
                        layerId = layer.id,
                        extractedUri = audioUri.toString(),
                        displayName = displayName,
                        durationMs = probedDur,
                        autoMuteSource = shouldAutoMute
                    )
                    if (extracted != null) {
                        applyDraftImmediate(extracted.first, true)
                        selectionMode = EditorSelectionMode.AudioTrack(extracted.second.id)
                        notify(
                            if (shouldAutoMute) {
                                trSync(
                                    isArabic,
                                    "تم استخراج صوت الطبقة كمسار صوتي مستقل وكتم الطبقة الأصلية.",
                                    "Layer audio extracted as a timeline track and source layer muted."
                                )
                            } else {
                                trSync(
                                    isArabic,
                                    "تم استخراج صوت الطبقة كمسار صوتي مستقل.",
                                    "Layer audio extracted as a timeline track."
                                )
                            }
                        )
                    }
                } catch (_: CancellationException) {
                    notify(trSync(isArabic, "أُلغي استخراج الصوت.", "Audio extraction cancelled."))
                } catch (error: Exception) {
                    notify(error.localizedMessage ?: trSync(isArabic, "تعذر استخراج صوت الطبقة.", "Failed to extract layer audio."))
                } finally {
                    exporting = false
                    activeJob = null
                }
            }
        }
    }

    val handleDeleteAudioTrack: (String) -> Unit = { trackId ->
        val deletingSelected = (selectionMode as? EditorSelectionMode.AudioTrack)?.trackId == trackId
        commitDraft(removeAudioTrackFromDraft(draft, trackId), true)
        if (deletingSelected) selectionMode = EditorSelectionMode.GlobalHub
        notify(trSync(isArabic, "تم حذف المسار الصوتي.", "Audio track deleted."))
    }

    val handleDuplicateAudioTrack: (String) -> Unit = { trackId ->
        val duplicated = duplicateAudioTrackInDraft(draft, trackId)
        if (duplicated != null) {
            commitDraft(duplicated.first, true)
            selectionMode = EditorSelectionMode.AudioTrack(duplicated.second.id)
            notify(trSync(isArabic, "تم تكرار المسار الصوتي.", "Audio track duplicated."))
        }
    }

    val handleUpdateAudioTrack: (AudioTrackItem) -> Unit = { updated ->
        val nextTracks = draft.effectiveAudioTracks.map { if (it.id == updated.id) updated else it }
        commitDraft(
            draft.copy(
                audioTracks = nextTracks,
                musicUri = null,
                musicName = null,
                voiceoverUri = null,
                voiceoverName = null
            ),
            false
        )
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

    val deselectToHub: () -> Unit = {
        selectionMode = EditorSelectionMode.GlobalHub
        drawingModeActive = false
        eyedropperActive = false
        draft = draft.copy(selectedLayerId = null)
    }

    BackHandler(
        enabled = !exporting && !previewBusy && !isRecordingVoiceover &&
            selectionMode !is EditorSelectionMode.GlobalHub
    ) {
        deselectToHub()
    }

    val handleSplitClip: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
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
        }
    }

    val handleDuplicateClip: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
            if (draft.clips.size >= 12) {
                notify(trSync(isArabic, "وصلت إلى الحد الأقصى: 12 مقطعًا.", "Maximum 12 clips reached."))
            } else {
                val copy = clip.copy(id = "clip-${UUID.randomUUID().toString().take(8)}")
                val nextClips = draft.clips.toMutableList()
                val insertIdx = (draft.selectedClipIndex + 1).coerceAtMost(nextClips.size)
                nextClips.add(insertIdx, copy)
                commitDraft(draft.copy(clips = nextClips, selectedClipIndex = insertIdx), true)
            }
        }
    }

    val handleRemoveClip: () -> Unit = {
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
            if (next.isEmpty()) {
                selectionMode = EditorSelectionMode.GlobalHub
            } else if (selectionMode is EditorSelectionMode.MainClip) {
                selectionMode = EditorSelectionMode.MainClip(nextIdx)
            }
        }
    }

    val handleCutClip: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
            if (!clip.isStillImage && clip.selectedDurationMs > 900L && positionMs in (clip.safeTrimStartMs + 300L)..(clip.safeTrimEndMs - 300L)) {
                val updated = draft.clips.toMutableList()
                val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                updated[idx] = clip.copy(trimEndMs = positionMs)
                commitDraft(draft.copy(clips = updated), true)
                notify(trSync(isArabic, "تم قص المقطع عند موضع المؤشر.", "Trimmed tail at playhead."))
            } else {
                handleRemoveClip()
            }
        }
    }

    val handleTrimLeftClip: () -> Unit = {
        val clip = draft.selectedClip
        val trimmed = clip?.let { trimClipLeftOfPlayhead(it, positionMs) }
        if (trimmed != null) {
            val updated = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
            updated[idx] = trimmed
            commitDraft(draft.copy(clips = updated), true)
            notify(trSync(isArabic, "تم قص الجزء قبل المؤشر.", "Trimmed left of playhead."))
        }
    }

    val handleTrimRightClip: () -> Unit = {
        val clip = draft.selectedClip
        val trimmed = clip?.let { trimClipRightOfPlayhead(it, positionMs) }
        if (trimmed != null) {
            val updated = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
            updated[idx] = trimmed
            commitDraft(draft.copy(clips = updated), true)
            notify(trSync(isArabic, "تم قص الجزء بعد المؤشر.", "Trimmed right of playhead."))
        }
    }

    val updateSelectedClip: ((EditorClip) -> EditorClip) -> Unit = { transform ->
        val clip = draft.selectedClip
        if (clip != null) {
            val nextClips = draft.clips.toMutableList()
            val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
            nextClips[idx] = transform(clip)
            commitDraft(draft.copy(clips = nextClips), true)
        }
    }

    val handleToggleFlipScreen: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
            val willFlip = !clip.flipHorizontal
            updateSelectedClip { it.copy(flipHorizontal = willFlip) }
            notify(
                if (willFlip) {
                    trSync(isArabic, "تم قلب الشاشة أفقيًا (Mirror) — مختلف عن عكس التشغيل.", "Screen flipped horizontally (Mirror) — separate from Reverse Playback.")
                } else {
                    trSync(isArabic, "تمت استعادة الاتجاه الأفقي للشاشة.", "Screen horizontal orientation restored.")
                }
            )
        }
    }

    val addNewLayer: (LayerType) -> Unit = addLayer@{ type ->
        val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
        val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val end = (start + 4500L).coerceAtMost(totalDur)
        val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val count = draft.layers.count { it.type == type } + 1
        val layer = when (type) {
            LayerType.TEXT -> EditorLayer(
                name = trSync(isArabic, "نص $count", "Text $count"),
                type = LayerType.TEXT,
                startMs = start,
                endMs = end,
                zIndex = nextZ,
                text = draft.overlayText.ifBlank { trSync(isArabic, "نص جديد", "New Text") },
                fontRef = draft.overlayFontRef ?: FontManager.refForLegacy(draft.overlayFont),
                textColorHex = draft.overlayTextColorHex,
                lineSpacing = draft.overlayLineSpacing
            )
            LayerType.LINE -> EditorLayer(
                name = trSync(isArabic, "خط $count", "Line $count"),
                type = LayerType.LINE,
                startMs = start,
                endMs = end,
                zIndex = nextZ,
                lineColorHex = 0xFFFFFFFFL,
                lineThickness = 6f,
                lineLength = 0.55f
            )
            LayerType.EFFECT -> {
                val defaultFx = EditorEffect.BLUR
                val cat = com.videomix.android.domain.EffectLayerSpecs.categoryForEffect(defaultFx)
                val fxLabel = defaultFx.localizedLabel(isArabic)
                EditorLayer(
                    name = "${if (isArabic) cat.labelAr else cat.labelEn} - $fxLabel",
                    type = LayerType.EFFECT,
                    startMs = start,
                    endMs = end,
                    zIndex = nextZ,
                    effectCategoryId = cat.id,
                    effectParams = com.videomix.android.domain.EffectLayerSpecs.defaultParamsFor(defaultFx),
                    effectWidthFraction = 0.44f,
                    effectHeightFraction = 0.40f,
                    style = LayerEffectStyle(visualEffect = defaultFx, effectIntensity = 0.7f)
                )
            }
            LayerType.STICKER -> EditorLayer(
                name = trSync(isArabic, "ملصق $count", "Sticker $count"),
                type = LayerType.STICKER,
                startMs = start,
                endMs = end,
                zIndex = nextZ,
                stickerKey = "star"
            )
            LayerType.DRAWING -> EditorLayer(
                name = trSync(isArabic, "رسم $count", "Drawing $count"),
                type = LayerType.DRAWING,
                startMs = start,
                endMs = end,
                zIndex = nextZ
            )
            LayerType.IMAGE -> return@addLayer
            LayerType.VIDEO -> return@addLayer
        }
        commitDraft(
            draft.copy(
                layers = draft.layers + layer,
                selectedLayerId = layer.id
            ),
            true
        )
        selectionMode = EditorSelectionMode.Layer(layer.id)
        if (type == LayerType.DRAWING) {
            strokeRedoStack.clear()
            drawingModeActive = true
            player.pause()
        }
        scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
    }

    val addEffectAsLayer: (EditorEffect) -> Unit = { fx ->
        val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
        val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val end = (start + 4500L).coerceAtMost(totalDur)
        val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val cat = com.videomix.android.domain.EffectLayerSpecs.categoryForEffect(fx)
        val fxLabel = fx.localizedLabel(isArabic)
        val layer = EditorLayer(
            name = "${if (isArabic) cat.labelAr else cat.labelEn} - $fxLabel",
            type = LayerType.EFFECT,
            startMs = start,
            endMs = end,
            zIndex = nextZ,
            effectCategoryId = cat.id,
            effectParams = com.videomix.android.domain.EffectLayerSpecs.defaultParamsFor(fx),
            effectWidthFraction = 0.44f,
            effectHeightFraction = 0.40f,
            style = LayerEffectStyle(
                visualEffect = fx,
                effectIntensity = draft.effectIntensity.toFloat().coerceIn(0.1f, 1f),
                effectScale = draft.effectBlockSize,
                effectSpeed = draft.effectSpeed,
                effectColorHex = draft.effectAccentColorHex
            )
        )
        commitDraft(
            draft.copy(
                layers = draft.layers + layer,
                selectedLayerId = layer.id
            ),
            true
        )
        selectionMode = EditorSelectionMode.Layer(layer.id)
        scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
    }

    val addStaticStickerWithKey: (String) -> Unit = { key ->
        val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
        val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val end = (start + 4500L).coerceAtMost(totalDur)
        val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val count = draft.layers.count { it.type == LayerType.STICKER } + 1
        val layer = EditorLayer(
            name = trSync(isArabic, "ملصق $count", "Sticker $count"),
            type = LayerType.STICKER,
            startMs = start,
            endMs = end,
            zIndex = nextZ,
            stickerKey = key,
            animatedStickerType = AnimatedStickerType.VECTOR
        )
        commitDraft(
            draft.copy(
                layers = draft.layers + layer,
                selectedLayerId = layer.id
            ),
            true
        )
        selectionMode = EditorSelectionMode.Layer(layer.id)
        scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
    }

    val addLottieStickerWithUri: (String) -> Unit = { uri ->
        val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
        val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
        val end = (start + 4500L).coerceAtMost(totalDur)
        val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val count = draft.layers.count { it.type == LayerType.STICKER } + 1
        val layer = EditorLayer(
            name = trSync(isArabic, "ملصق متحرك $count", "Animated Sticker $count"),
            type = LayerType.STICKER,
            startMs = start,
            endMs = end,
            zIndex = nextZ,
            animatedStickerType = AnimatedStickerType.LOTTIE,
            animatedStickerUri = uri,
            animatedStickerLoop = true
        )
        commitDraft(
            draft.copy(
                layers = draft.layers + layer,
                selectedLayerId = layer.id
            ),
            true
        )
        selectionMode = EditorSelectionMode.Layer(layer.id)
        scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
    }

    val captureCurrentFrameToGallery: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
            scope.launch {
                val savedUri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val bmp = if (clip.isStillImage) {
                            com.videomix.android.data.OverlayRenderer.decodeScaledBitmap(
                                context,
                                Uri.parse(clip.uriString),
                                1920
                            )
                        } else {
                            val mmr = android.media.MediaMetadataRetriever()
                            try {
                                mmr.setDataSource(context, Uri.parse(clip.uriString))
                                val timeUs = (positionMs.coerceAtLeast(0L)) * 1000L
                                mmr.getFrameAtTime(timeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            } finally {
                                runCatching { mmr.release() }
                            }
                        } ?: return@runCatching null

                        val filename = "VideoMix_Frame_${System.currentTimeMillis()}.jpg"
                        val values = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, filename)
                            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VideoMix")
                                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                            }
                        }
                        val resolver = context.contentResolver
                        val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            ?: return@runCatching null
                        resolver.openOutputStream(uri)?.use { out ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, out)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            values.clear()
                            values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                            resolver.update(uri, values, null, null)
                        }
                        uri
                    }.getOrNull()
                }
                if (savedUri != null) {
                    snackbarHostState.showSnackbar(trSync(isArabic, "تم حفظ الإطار في المعرض", "Frame saved to gallery"))
                } else {
                    snackbarHostState.showSnackbar(trSync(isArabic, "تعذّر حفظ الإطار", "Could not save frame"))
                }
            }
        }
    }

    val duplicateLayer: (EditorLayer) -> Unit = { source ->
        val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val copy = source.copy(
            id = "lyr-${UUID.randomUUID().toString().take(8)}",
            name = "${source.name} +",
            zIndex = nextZ,
            x = (source.x + 0.04f).coerceIn(0.05f, 0.95f),
            y = (source.y + 0.04f).coerceIn(0.05f, 0.95f)
        )
        commitDraft(draft.copy(layers = draft.layers + copy, selectedLayerId = copy.id), true)
        notify(trSync(isArabic, "تم تكرار الطبقة بنجاح.", "Layer duplicated."))
    }

    val duplicateClipAsLayer: () -> Unit = {
        val clip = draft.selectedClip
        if (clip != null) {
            val totalDur = draft.outputDurationMs.coerceAtLeast(4500L)
            val start = currentTimelineMs.coerceIn(0L, (totalDur - 500L).coerceAtLeast(0L))
            val clipDur = clip.outputDurationMs.coerceAtLeast(500L)
            val end = (start + clipDur).coerceAtMost(totalDur).coerceAtLeast(start + 500L)
            val nextZ = (draft.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
            val layer = if (clip.isStillImage) {
                EditorLayer(
                    name = "${clip.name.substringBeforeLast('.').take(12)} (Layer)",
                    type = LayerType.IMAGE,
                    startMs = start,
                    endMs = end,
                    zIndex = nextZ,
                    x = 0.54f,
                    y = 0.46f,
                    scale = 0.8f,
                    mediaUri = clip.uriString
                )
            } else {
                EditorLayer(
                    name = "${clip.name.substringBeforeLast('.').take(12)} (Video)",
                    type = LayerType.VIDEO,
                    startMs = start,
                    endMs = end,
                    zIndex = nextZ,
                    x = 0.54f,
                    y = 0.46f,
                    scale = 0.72f,
                    mediaUri = clip.uriString,
                    sourceStartMs = clip.safeTrimStartMs,
                    sourceEndMs = clip.safeTrimEndMs,
                    sourceDurationMs = clip.safeDurationMs,
                    clipSpeed = clip.safeSpeed.toFloat(),
                    muteVideoAudio = true
                )
            }
            commitDraft(
                draft.copy(
                    layers = draft.layers + layer,
                    selectedLayerId = layer.id
                ),
                true
            )
            selectionMode = EditorSelectionMode.Layer(layer.id)
            notify(
                if (clip.isStillImage) {
                    trSync(isArabic, "تم تكرار الصورة كطبقة مستقلة.", "Image duplicated as independent layer.")
                } else {
                    trSync(isArabic, "تم تكرار المقطع كطبقة فيديو حقيقية (مع حفظ المصدر والقص والسرعة).", "Clip duplicated as a real video layer (preserving source, trim & speed).")
                }
            )
            scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
        }
    }

    val updateLayer: (EditorLayer) -> Unit = { nextLayer ->
        val nextLayers = draft.layers.map { if (it.id == nextLayer.id) nextLayer else it }
        commitDraft(draft.copy(layers = nextLayers, selectedLayerId = nextLayer.id), false)
    }

    val moveLayerZOrder: (String, Int) -> Unit = { id, delta ->
        val sorted = draft.layers.sortedBy { it.zIndex }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == id }
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (idx >= 0 && target != idx) {
            val item = sorted.removeAt(idx)
            sorted.add(target, item)
            val reindexed = sorted.mapIndexed { order, l -> l.copy(zIndex = order) }
            commitDraft(draft.copy(layers = reindexed), true)
        }
    }

    val handleReplaceLayer: (EditorLayer) -> Unit = { layer ->
        when (layer.type) {
            LayerType.VIDEO -> {
                replaceLayerTargetId = layer.id
                replaceLayerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
            LayerType.IMAGE -> {
                replaceLayerTargetId = layer.id
                replaceLayerImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            LayerType.STICKER -> {
                animatedStickerImportLauncher.launch(
                    arrayOf("image/gif", "application/json", "text/plain", "application/octet-stream", "*/*")
                )
            }
            else -> Unit
        }
    }

    val handleSplitLayer: (EditorLayer) -> Unit = { layer ->
        val split = splitLayerAtTime(layer, currentTimelineMs)
        if (split == null) {
            notify(
                trSync(
                    isArabic,
                    "ضع مؤشر التشغيل داخل مدة الطبقة (بعيدًا عن الحواف بـ 0.2ث) للتقسيم.",
                    "Move the playhead inside the layer (>0.2s from edges) to split."
                )
            )
        } else {
            val (left, right) = split
            val nextLayers = draft.layers.flatMap { if (it.id == layer.id) listOf(left, right) else listOf(it) }
            commitDraft(draft.copy(layers = nextLayers, selectedLayerId = right.id), true)
            selectionMode = EditorSelectionMode.Layer(right.id)
            notify(trSync(isArabic, "تم تقسيم الطبقة عند موضع المؤشر.", "Layer split at playhead."))
        }
    }

    val handleSlipLayerWindow: (EditorLayer, Long) -> Unit = { layer, deltaMs ->
        val shifted = slipLayerWindow(layer, deltaMs, draft.outputDurationMs)
        val nextLayers = draft.layers.map { if (it.id == layer.id) shifted else it }
        commitDraft(draft.copy(layers = nextLayers), true)
    }

    val handleSlipLayerSource: (EditorLayer, Long) -> Unit = { layer, deltaSourceMs ->
        val slipped = slipLayerSource(layer, deltaSourceMs)
        val nextLayers = draft.layers.map { if (it.id == layer.id) slipped else it }
        commitDraft(draft.copy(layers = nextLayers), true)
    }

    val handleDeleteLayer: (String) -> Unit = { id ->
        val next = draft.layers.filterNot { it.id == id }
        if (draft.selectedLayer?.id == id) drawingModeActive = false
        val deletingSelected = (selectionMode as? EditorSelectionMode.Layer)?.layerId == id
        commitDraft(
            draft.copy(layers = next, selectedLayerId = if (deletingSelected) null else draft.selectedLayerId),
            true
        )
        if (deletingSelected) selectionMode = EditorSelectionMode.GlobalHub
    }

    val selectedLayer = draft.selectedLayer
    val chromaKeyAvailable = selectedLayer?.type == LayerType.VIDEO ||
        (selectedLayer == null && draft.selectedClip?.isStillImage == false)
    val activeTargetLabel: String? = remember(selectedLayer, isArabic) {
        selectedLayer?.let { l ->
            val typeName = when (l.type) {
                LayerType.VIDEO -> trSync(isArabic, "طبقة فيديو", "Video Layer")
                LayerType.IMAGE -> trSync(isArabic, "طبقة صورة", "Image Layer")
                LayerType.TEXT -> trSync(isArabic, "طبقة نص", "Text Layer")
                LayerType.STICKER -> trSync(isArabic, "ملصق", "Sticker")
                LayerType.DRAWING -> trSync(isArabic, "طبقة رسم", "Drawing")
                LayerType.LINE -> trSync(isArabic, "خط", "Line")
                LayerType.EFFECT -> trSync(isArabic, "طبقة تأثير", "Effect Layer")
            }
            "$typeName · ${l.name}"
        }
    }

    val activeChromaSettings = remember(selectedLayer, draft.selectedClip) {
        when {
            selectedLayer?.type == LayerType.VIDEO -> selectedLayer.chromaKey
            selectedLayer == null && draft.selectedClip?.isStillImage == false -> draft.selectedClip!!.chromaKey
            else -> null
        }
    }

    val updateVideoChromaTarget: ((com.videomix.android.domain.ChromaKeySettings) -> com.videomix.android.domain.ChromaKeySettings) -> Unit = { transform ->
        val layer = draft.selectedLayer
        if (layer != null && layer.type == LayerType.VIDEO) {
            val nextLayers = draft.layers.map {
                if (it.id == layer.id) it.copy(chromaKey = transform(it.chromaKey)) else it
            }
            commitDraft(draft.copy(layers = nextLayers), true)
        } else if (layer == null && draft.selectedClip?.isStillImage == false) {
            updateSelectedClip { it.copy(chromaKey = transform(it.chromaKey)) }
        } else {
            notify(trSync(isArabic, "الكروما متاحة لطبقات ومقاطع الفيديو فقط.", "Chroma Key requires a video layer or video clip."))
        }
    }

    val selectVideoTargetForChroma: () -> Unit = {
        val firstVideoLayer = draft.layers.firstOrNull { it.type == LayerType.VIDEO }
        when {
            firstVideoLayer != null -> {
                draft = draft.copy(selectedLayerId = firstVideoLayer.id, panel = EditorPanel.CHROMA_KEY)
            }
            draft.selectedClip?.isStillImage == false -> {
                draft = draft.copy(selectedLayerId = null, panel = EditorPanel.CHROMA_KEY)
            }
            else -> {
                layerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        }
    }

    val selectPanelAndScroll: (EditorPanel) -> Unit = { panel ->
        if (panel == EditorPanel.CHROMA_KEY && !chromaKeyAvailable) {
            notify(
                trSync(
                    isArabic,
                    "الكروما متاحة لطبقات ومقاطع الفيديو فقط. حدد طبقة فيديو أولًا.",
                    "Chroma Key is only available for video layers and clips."
                )
            )
        } else {
            draft = draft.copy(panel = panel)
            scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
        }
    }

    val toolbarActions = remember(
        draft,
        isArabic,
        isRecordingVoiceover,
        eyedropperActive,
        drawingModeActive,
        activeEraser,
        activeBrushStyle,
        strokeRedoStack.size,
        chromaKeyAvailable,
        activeChromaSettings
    ) {
        val sel = draft.selectedClip
        val selLayer = draft.selectedLayer
        when (draft.panel) {
            EditorPanel.CLIPS -> {
                if (selLayer?.type == LayerType.VIDEO) {
                    listOf(
                        EditorToolbarAction("add_video_lyr", trSync(isArabic, "+ طبقة فيديو", "+ Video Layer"), VmIcons.VideoLibrary) {
                            layerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        EditorToolbarAction("lyr_mute", if (selLayer.muteVideoAudio) trSync(isArabic, "صوت مفعل", "Unmute") else trSync(isArabic, "كتم الطبقة", "Mute"), if (selLayer.muteVideoAudio) VmIcons.VolumeOff else VmIcons.VolumeOn, active = selLayer.muteVideoAudio) {
                            updateLayer(selLayer.copy(muteVideoAudio = !selLayer.muteVideoAudio))
                        },
                        EditorToolbarAction("lyr_chroma", trSync(isArabic, "الكروما", "Chroma Key"), VmIcons.Eyedropper, active = selLayer.chromaKey.enabled) {
                            selectPanelAndScroll(EditorPanel.CHROMA_KEY)
                        },
                        EditorToolbarAction("lyr_dup", trSync(isArabic, "نسخ", "Duplicate"), VmIcons.Copy) { duplicateLayer(selLayer) },
                        EditorToolbarAction("lyr_del", trSync(isArabic, "حذف", "Delete"), VmIcons.Delete) {
                            val next = draft.layers.filterNot { it.id == selLayer.id }
                            commitDraft(draft.copy(layers = next, selectedLayerId = next.lastOrNull()?.id), true)
                        }
                    )
                } else {
                    listOf(
                        EditorToolbarAction("add_video", trSync(isArabic, "فيديو/صور", "Media"), VmIcons.VideoLibrary) {
                            mediaGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        EditorToolbarAction("add_image", trSync(isArabic, "صورة", "Image"), VmIcons.Image) {
                            addImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        EditorToolbarAction("split", trSync(isArabic, "تقسيم", "Split"), VmIcons.Split, enabled = sel != null && !sel.isStillImage) { handleSplitClip() },
                        EditorToolbarAction("cut", trSync(isArabic, "قص", "Cut"), VmIcons.Cut, enabled = sel != null) { handleCutClip() },
                        EditorToolbarAction("duplicate", trSync(isArabic, "نسخ", "Duplicate"), VmIcons.Copy, enabled = sel != null && draft.clips.size < 12) { handleDuplicateClip() },
                        EditorToolbarAction("rotate", trSync(isArabic, "تدوير", "Rotate"), VmIcons.Rotate, enabled = sel != null) {
                            updateSelectedClip { it.copy(rotationDegrees = (it.safeRotation + 90) % 360) }
                        },
                        EditorToolbarAction("flip_h", trSync(isArabic, "قلب", "Flip"), VmIcons.Flip, enabled = sel != null, active = sel?.flipHorizontal == true) {
                            updateSelectedClip { it.copy(flipHorizontal = !it.flipHorizontal) }
                        },
                        EditorToolbarAction("freeze", trSync(isArabic, "تجميد", "Freeze"), VmIcons.Freeze, enabled = sel != null && !sel.isStillImage && draft.clips.size < 12) { handleFreezeFrame() },
                        EditorToolbarAction("reverse", trSync(isArabic, "عكس", "Reverse"), VmIcons.Replay, enabled = sel != null && !sel.isStillImage, active = sel?.reversed == true) { handleReverseClip() },
                        EditorToolbarAction("replace", trSync(isArabic, "استبدال", "Replace"), VmIcons.Swap, enabled = sel != null) {
                            replaceMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        EditorToolbarAction("clip_audio", trSync(isArabic, "صوت المقطع", "Clip Audio"), VmIcons.AudioWave, enabled = sel != null && !sel.isStillImage, active = sel?.audioSettings?.isDefault == false) {
                            selectPanelAndScroll(EditorPanel.AUDIO)
                        },
                        EditorToolbarAction("delete", trSync(isArabic, "حذف", "Delete"), VmIcons.Delete, enabled = sel != null) { handleRemoveClip() }
                    )
                }
            }
            EditorPanel.AUDIO -> listOf(
                EditorToolbarAction(
                    "clip_mute",
                    if (sel?.audioSettings?.muted == true) trSync(isArabic, "إلغاء كتم", "Unmute Clip") else trSync(isArabic, "كتم المقطع", "Mute Clip"),
                    if (sel?.audioSettings?.muted == true) VmIcons.VolumeOff else VmIcons.VolumeOn,
                    enabled = sel != null && !sel.isStillImage && sel.hasAudio,
                    active = sel?.audioSettings?.muted == true
                ) {
                    updateSelectedClip { it.copy(audioSettings = it.audioSettings.copy(muted = !it.audioSettings.muted)) }
                },
                EditorToolbarAction(
                    "clip_noise",
                    trSync(isArabic, "تقليل ضوضاء", "Denoise"),
                    VmIcons.Customize,
                    enabled = sel != null && !sel.isStillImage && sel.hasAudio,
                    active = sel != null && sel.audioSettings.noiseReductionMode != NoiseReductionMode.OFF
                ) {
                    updateSelectedClip { clip ->
                        val nextMode = when (clip.audioSettings.noiseReductionMode) {
                            NoiseReductionMode.OFF -> NoiseReductionMode.BASIC_GATE
                            NoiseReductionMode.BASIC_GATE -> NoiseReductionMode.SPECTRAL_DENOISE
                            NoiseReductionMode.SPECTRAL_DENOISE -> NoiseReductionMode.OFF
                        }
                        clip.copy(audioSettings = clip.audioSettings.copy(noiseReductionMode = nextMode))
                    }
                },
                EditorToolbarAction("add_track", trSync(isArabic, "إضافة صوت", "Add Sound"), VmIcons.MusicNote) { openChooseAudio(AudioPickMode.ADD, null) },
                EditorToolbarAction("voiceover", if (isRecordingVoiceover) trSync(isArabic, "إيقاف", "Stop") else trSync(isArabic, "تسجيل", "Record"), if (isRecordingVoiceover) VmIcons.Stop else VmIcons.Mic, active = isRecordingVoiceover) { toggleVoiceoverRecording() },
                EditorToolbarAction("extract", trSync(isArabic, "استخراج", "Extract"), VmIcons.AudioWave, enabled = sel != null && !sel.isStillImage) { startExtractAudio() },
                EditorToolbarAction("ducking", trSync(isArabic, "خفض تلقائي", "Ducking"), VmIcons.AudioFile, active = draft.audioDucking) {
                    commitDraft(draft.copy(audioDucking = !draft.audioDucking), true)
                }
            )
            EditorPanel.TEXT -> listOf(
                EditorToolbarAction("title_tab", trSync(isArabic, "عنوان وخطوط", "Title & Fonts"), VmIcons.Text, active = textSubTab == 0) {
                    textSubTab = 0
                    selectPanelAndScroll(EditorPanel.TEXT)
                },
                EditorToolbarAction("fonts_lib", trSync(isArabic, "مكتبة الخطوط", "Fonts"), VmIcons.Font) {
                    fontLibraryTargetLayerId = selLayer?.takeIf { it.type == LayerType.TEXT }?.id
                    showFontLibrarySheet = true
                },
                EditorToolbarAction("add_text_layer", trSync(isArabic, "طبقة نص", "+ Text Layer"), VmIcons.Add) {
                    addNewLayer(LayerType.TEXT)
                },
                EditorToolbarAction("srt_tab", trSync(isArabic, "ترجمة", "Subtitles"), VmIcons.Subtitles, active = textSubTab == 1) {
                    textSubTab = 1
                    selectPanelAndScroll(EditorPanel.TEXT)
                },
                EditorToolbarAction("import_srt", trSync(isArabic, "استيراد SRT", "Import SRT"), VmIcons.Upload) { srtImportLauncher.launch(arrayOf("*/*")) },
                EditorToolbarAction("export_srt", trSync(isArabic, "تصدير SRT", "Export SRT"), VmIcons.Export, enabled = draft.captions.isNotEmpty()) {
                    val base = draft.name.ifBlank { "videomix" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    srtExportLauncher.launch("${base}_subtitles.srt")
                },
                EditorToolbarAction("shadow", trSync(isArabic, "ظل", "Shadow"), VmIcons.Sparkle, active = draft.overlayTextShadow) {
                    commitDraft(draft.copy(overlayTextShadow = !draft.overlayTextShadow), true)
                }
            )
            EditorPanel.OVERLAYS -> listOf(
                EditorToolbarAction("add_layer_menu", trSync(isArabic, "إضافة طبقة", "Add Layer"), VmIcons.Add) { showAddLayerSheet = true },
                EditorToolbarAction("add_vid_layer", trSync(isArabic, "فيديو", "Video"), VmIcons.VideoLibrary) {
                    layerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                EditorToolbarAction("add_img_layer", trSync(isArabic, "صورة", "Image"), VmIcons.Image) {
                    layerImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                EditorToolbarAction("add_line", trSync(isArabic, "خط", "Line"), VmIcons.Line) { addNewLayer(LayerType.LINE) },
                EditorToolbarAction("dup_as_layer", trSync(isArabic, "تكرار كطبقة", "Dup as Layer"), VmIcons.Copy, enabled = sel != null) { duplicateClipAsLayer() },
                EditorToolbarAction("lyr_up", trSync(isArabic, "للأمام", "Forward"), VmIcons.MoveUp, enabled = selLayer != null) {
                    selLayer?.let { moveLayerZOrder(it.id, +1) }
                },
                EditorToolbarAction("lyr_down", trSync(isArabic, "للخلف", "Backward"), VmIcons.MoveDown, enabled = selLayer != null) {
                    selLayer?.let { moveLayerZOrder(it.id, -1) }
                }
            )
            EditorPanel.ANIMATION -> listOf(
                EditorToolbarAction("zoom_in", trSync(isArabic, "تقريب", "Zoom In"), VmIcons.ZoomIn, active = sel?.motionPreset == MotionPreset.KEN_BURNS_IN, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.KEN_BURNS_IN) }
                },
                EditorToolbarAction("zoom_out", trSync(isArabic, "إبعاد", "Zoom Out"), VmIcons.ZoomOut, active = sel?.motionPreset == MotionPreset.KEN_BURNS_OUT, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.KEN_BURNS_OUT) }
                },
                EditorToolbarAction("pan_left", trSync(isArabic, "تحريك يسار", "Pan L"), VmIcons.Back, active = sel?.motionPreset == MotionPreset.PAN_LEFT, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.PAN_LEFT) }
                },
                EditorToolbarAction("pan_right", trSync(isArabic, "تحريك يمين", "Pan R"), VmIcons.Forward, active = sel?.motionPreset == MotionPreset.PAN_RIGHT, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.PAN_RIGHT) }
                },
                EditorToolbarAction("bounce", trSync(isArabic, "ارتداد", "Bounce"), VmIcons.Bolt, active = sel?.motionPreset == MotionPreset.BOUNCE_POP, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.BOUNCE_POP) }
                },
                EditorToolbarAction("shake", trSync(isArabic, "اهتزاز", "Shake"), VmIcons.Warning, active = sel?.motionPreset == MotionPreset.CAMERA_SHAKE, enabled = sel != null) {
                    updateSelectedClip { it.copy(motionPreset = MotionPreset.CAMERA_SHAKE) }
                },
                EditorToolbarAction("typewriter", trSync(isArabic, "آلة كاتبة", "Typewriter"), VmIcons.Text, active = draft.overlayAnimation == OverlayAnimation.TYPEWRITER) {
                    commitDraft(draft.copy(overlayAnimation = OverlayAnimation.TYPEWRITER), true)
                }
            )
            EditorPanel.EFFECTS -> listOf(
                EditorToolbarAction("add_fx_layer", trSync(isArabic, "طبقة تأثير", "+ FX Layer"), VmIcons.MagicFx) { addNewLayer(LayerType.EFFECT) },
                EditorToolbarAction("trans_jump", trSync(isArabic, "انتقالات", "Transitions"), VmIcons.Swap) { selectPanelAndScroll(EditorPanel.TRANSITIONS) },
                EditorToolbarAction("blur", trSync(isArabic, "تمويه", "Blur"), VmIcons.Blur) { selectPanelAndScroll(EditorPanel.BACKGROUND) },
                EditorToolbarAction("render_fx", trSync(isArabic, "معاينة", "Render"), VmIcons.PlayCircle, enabled = sel != null && !previewBusy) { startRenderPreview() }
            )
            EditorPanel.CHROMA_KEY -> listOf(
                EditorToolbarAction(
                    "ck_toggle",
                    if (activeChromaSettings?.enabled == true) trSync(isArabic, "إيقاف", "Disable") else trSync(isArabic, "تفعيل", "Enable"),
                    VmIcons.Sparkle,
                    enabled = chromaKeyAvailable,
                    active = activeChromaSettings?.enabled == true
                ) {
                    updateVideoChromaTarget { it.copy(enabled = !it.enabled) }
                },
                EditorToolbarAction(
                    "green",
                    trSync(isArabic, "خضراء", "Green"),
                    VmIcons.Check,
                    enabled = chromaKeyAvailable,
                    active = activeChromaSettings?.enabled == true && activeChromaSettings.keyColorHex == 0xFF00C853L
                ) {
                    updateVideoChromaTarget { it.copy(enabled = true, keyColorHex = 0xFF00C853L) }
                },
                EditorToolbarAction(
                    "blue",
                    trSync(isArabic, "زرقاء", "Blue"),
                    VmIcons.Check,
                    enabled = chromaKeyAvailable,
                    active = activeChromaSettings?.enabled == true && activeChromaSettings.keyColorHex == 0xFF0070F3L
                ) {
                    updateVideoChromaTarget { it.copy(enabled = true, keyColorHex = 0xFF0070F3L) }
                },
                EditorToolbarAction(
                    "eyedropper",
                    trSync(isArabic, "القطّارة", "Eyedropper"),
                    VmIcons.Eyedropper,
                    enabled = chromaKeyAvailable,
                    active = eyedropperActive
                ) {
                    eyedropperActive = !eyedropperActive
                    if (eyedropperActive) player.pause()
                },
                EditorToolbarAction(
                    "chroma_bg_vid",
                    trSync(isArabic, "فيديو خلفية", "BG Video"),
                    VmIcons.VideoLibrary,
                    enabled = chromaKeyAvailable
                ) {
                    chromaBgVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                EditorToolbarAction(
                    "chroma_bg",
                    trSync(isArabic, "صورة خلفية", "BG Image"),
                    VmIcons.Image,
                    enabled = chromaKeyAvailable
                ) {
                    chromaBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                EditorToolbarAction(
                    "render_ck",
                    trSync(isArabic, "معاينة", "Render"),
                    VmIcons.PlayCircle,
                    enabled = sel != null && !previewBusy
                ) { startRenderPreview() }
            )
            EditorPanel.STICKERS -> listOf(
                EditorToolbarAction("add_sticker", trSync(isArabic, "+ ملصق", "+ Sticker"), VmIcons.Sticker) { addNewLayer(LayerType.STICKER) },
                EditorToolbarAction("import_sticker", trSync(isArabic, "استيراد GIF/Lottie", "Import GIF/Lottie"), VmIcons.Upload) {
                    animatedStickerImportLauncher.launch(
                        arrayOf("image/gif", "application/json", "text/plain", "application/octet-stream", "*/*")
                    )
                },
                EditorToolbarAction("dup_sticker", trSync(isArabic, "تكرار", "Duplicate"), VmIcons.Copy, enabled = selLayer?.type == LayerType.STICKER) {
                    selLayer?.let { duplicateLayer(it) }
                },
                EditorToolbarAction("del_sticker", trSync(isArabic, "حذف", "Delete"), VmIcons.Delete, enabled = selLayer?.type == LayerType.STICKER) {
                    selLayer?.let { target ->
                        val next = draft.layers.filterNot { it.id == target.id }
                        commitDraft(draft.copy(layers = next, selectedLayerId = next.lastOrNull()?.id), true)
                    }
                }
            )
            EditorPanel.DRAWING -> listOf(
                EditorToolbarAction(
                    "draw_toggle",
                    if (drawingModeActive) trSync(isArabic, "إنهاء", "Done") else trSync(isArabic, "رسم", "Draw"),
                    if (drawingModeActive) VmIcons.Check else VmIcons.Brush,
                    active = drawingModeActive
                ) {
                    val existing = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                        ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
                    if (existing == null) {
                        addNewLayer(LayerType.DRAWING)
                    } else {
                        drawingModeActive = !drawingModeActive
                        draft = draft.copy(selectedLayerId = existing.id)
                        if (drawingModeActive) player.pause()
                    }
                },
                EditorToolbarAction("pen_tool", trSync(isArabic, "قلم", "Pen"), VmIcons.Edit, active = !activeEraser && activeBrushStyle == BrushStyle.PEN) {
                    activeEraser = false; activeBrushStyle = BrushStyle.PEN
                },
                EditorToolbarAction("neon_tool", trSync(isArabic, "نيون", "Neon"), VmIcons.Sparkle, active = !activeEraser && activeBrushStyle == BrushStyle.NEON) {
                    activeEraser = false; activeBrushStyle = BrushStyle.NEON
                },
                EditorToolbarAction("eraser_tool", trSync(isArabic, "ممحاة", "Eraser"), VmIcons.Eraser, active = activeEraser) {
                    activeEraser = !activeEraser
                },
                EditorToolbarAction("stroke_undo", trSync(isArabic, "تراجع", "Undo"), VmIcons.Undo, enabled = selLayer?.type == LayerType.DRAWING && selLayer.strokes.isNotEmpty()) {
                    val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING } ?: return@EditorToolbarAction
                    if (target.strokes.isNotEmpty()) {
                        strokeRedoStack.add(target.strokes.last())
                        updateLayer(target.copy(strokes = target.strokes.dropLast(1)))
                    }
                },
                EditorToolbarAction("stroke_redo", trSync(isArabic, "إعادة", "Redo"), VmIcons.Redo, enabled = selLayer?.type == LayerType.DRAWING && strokeRedoStack.isNotEmpty()) {
                    val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING } ?: return@EditorToolbarAction
                    if (strokeRedoStack.isNotEmpty()) {
                        val restored = strokeRedoStack.removeAt(strokeRedoStack.lastIndex)
                        updateLayer(target.copy(strokes = target.strokes + restored))
                    }
                }
            )
            EditorPanel.TRANSITIONS -> listOf(
                EditorToolbarAction("trans_fade", trSync(isArabic, "تلاشي", "Fade"), VmIcons.Blur, active = draft.transition == com.videomix.android.domain.EditorTransition.FADE) {
                    commitDraft(draft.copy(transition = com.videomix.android.domain.EditorTransition.FADE), true)
                },
                EditorToolbarAction("trans_dissolve", trSync(isArabic, "ذوبان", "Dissolve"), VmIcons.Sparkle, active = draft.transition == com.videomix.android.domain.EditorTransition.DISSOLVE) {
                    commitDraft(draft.copy(transition = com.videomix.android.domain.EditorTransition.DISSOLVE), true)
                },
                EditorToolbarAction("trans_slide", trSync(isArabic, "انزلاق", "Slide"), VmIcons.Forward, active = draft.transition == com.videomix.android.domain.EditorTransition.SLIDE) {
                    commitDraft(draft.copy(transition = com.videomix.android.domain.EditorTransition.SLIDE), true)
                },
                EditorToolbarAction("trans_zoom", trSync(isArabic, "تكبير", "Zoom"), VmIcons.ZoomIn, active = draft.transition == com.videomix.android.domain.EditorTransition.ZOOM) {
                    commitDraft(draft.copy(transition = com.videomix.android.domain.EditorTransition.ZOOM), true)
                },
                EditorToolbarAction("trans_edit_all", trSync(isArabic, "عرض الكل", "All"), VmIcons.Swap) {
                    selectPanelAndScroll(EditorPanel.TRANSITIONS)
                }
            )
            EditorPanel.COLOR -> listOf(
                EditorToolbarAction("reset", trSync(isArabic, "أصلي", "Original"), VmIcons.Replay, active = draft.color == ColorAdjustments()) {
                    commitDraft(draft.copy(color = ColorAdjustments()), true)
                },
                EditorToolbarAction("cinema", trSync(isArabic, "سينمائي", "Cinematic"), VmIcons.Studio) {
                    commitDraft(draft.copy(color = ColorAdjustments(contrast = 1.12, saturation = 0.88, exposure = -0.05, temperature = -0.08, highlights = -0.08, shadows = 0.12)), true)
                },
                EditorToolbarAction("warm", trSync(isArabic, "دافئ", "Warm"), VmIcons.Sun) {
                    commitDraft(draft.copy(color = ColorAdjustments(contrast = 1.04, saturation = 1.08, exposure = 0.08, temperature = 0.42, tint = 0.08)), true)
                },
                EditorToolbarAction("bw", trSync(isArabic, "أبيض وأسود", "B&W"), VmIcons.Palette) {
                    commitDraft(draft.copy(color = ColorAdjustments(contrast = 1.15, saturation = 0.0)), true)
                },
                EditorToolbarAction("render_col", trSync(isArabic, "معاينة", "Render"), VmIcons.PlayCircle, enabled = sel != null && !previewBusy) { startRenderPreview() }
            )
            EditorPanel.BACKGROUND -> listOf(
                EditorToolbarAction("fit_fill", if (draft.imageDisplayMode == ImageDisplayMode.AUTO) trSync(isArabic, "ملء الإطار", "Fill") else trSync(isArabic, "تلقائي", "Auto Fit"), VmIcons.AspectRatio, active = draft.imageDisplayMode == ImageDisplayMode.FILL) {
                    val next = if (draft.imageDisplayMode == ImageDisplayMode.AUTO) ImageDisplayMode.FILL else ImageDisplayMode.AUTO
                    commitDraft(draft.copy(imageDisplayMode = next), true)
                },
                EditorToolbarAction("bg_blur", trSync(isArabic, "تمويه خلفية", "Blur BG"), VmIcons.Blur, active = draft.blurMode == com.videomix.android.domain.BlurMode.BLURRED_CANVAS) {
                    val next = if (draft.blurMode == com.videomix.android.domain.BlurMode.BLURRED_CANVAS) com.videomix.android.domain.BlurMode.NONE else com.videomix.android.domain.BlurMode.BLURRED_CANVAS
                    commitDraft(draft.copy(blurMode = next), true)
                },
                EditorToolbarAction("bg_black", trSync(isArabic, "أسود", "Black"), VmIcons.ThemeDark, active = draft.backgroundColorHex == 0xFF000000L) {
                    commitDraft(draft.copy(backgroundColorHex = 0xFF000000L), true)
                },
                EditorToolbarAction("bg_white", trSync(isArabic, "أبيض", "White"), VmIcons.ThemeLight, active = draft.backgroundColorHex == 0xFFFFFFFFL) {
                    commitDraft(draft.copy(backgroundColorHex = 0xFFFFFFFFL), true)
                }
            )
            EditorPanel.ADJUST -> listOf(
                EditorToolbarAction("reset_adj", trSync(isArabic, "إعادة ضبط", "Reset"), VmIcons.Replay) {
                    commitDraft(draft.copy(color = ColorAdjustments()), true)
                },
                EditorToolbarAction("render_adj", trSync(isArabic, "معاينة", "Render"), VmIcons.PlayCircle, enabled = sel != null && !previewBusy) { startRenderPreview() }
            )
            EditorPanel.ROTATE_MIRROR -> listOf(
                EditorToolbarAction("rot_cw", "+90°", VmIcons.Rotate, enabled = sel != null) {
                    updateSelectedClip { it.copy(rotationDegrees = (it.safeRotation + 90) % 360) }
                },
                EditorToolbarAction("flip_h", trSync(isArabic, "أفقي", "Mirror H"), VmIcons.Flip, enabled = sel != null, active = sel?.flipHorizontal == true) {
                    updateSelectedClip { it.copy(flipHorizontal = !it.flipHorizontal) }
                },
                EditorToolbarAction("flip_v", trSync(isArabic, "عمودي", "Mirror V"), VmIcons.Flip, enabled = sel != null, active = sel?.flipVertical == true) {
                    updateSelectedClip { it.copy(flipVertical = !it.flipVertical) }
                }
            )
            EditorPanel.CLIP_GRAPHICS -> listOf(
                EditorToolbarAction("clear_gfx", trSync(isArabic, "إزالة", "Clear"), VmIcons.Close, enabled = sel != null && sel.clipGraphic != com.videomix.android.domain.ClipGraphicPreset.NONE) {
                    updateSelectedClip { it.copy(clipGraphic = com.videomix.android.domain.ClipGraphicPreset.NONE) }
                }
            )
            EditorPanel.SPEED -> listOf(
                EditorToolbarAction("spd_1x", "1x", VmIcons.Speed, enabled = sel != null, active = sel?.speed == 1.0) {
                    updateSelectedClip { it.copy(speed = 1.0) }
                },
                EditorToolbarAction("spd_2x", "2x", VmIcons.Speed, enabled = sel != null, active = sel?.speed == 2.0) {
                    updateSelectedClip { it.copy(speed = 2.0) }
                }
            )
            EditorPanel.SPEED_CURVE -> listOf(
                EditorToolbarAction("curve_reset", trSync(isArabic, "عادي", "Reset"), VmIcons.Replay, enabled = sel != null) {
                    updateSelectedClip { it.copy(speedRamp = com.videomix.android.domain.SpeedRampPreset.UNIFORM) }
                }
            )
            EditorPanel.PAN_ZOOM -> listOf(
                EditorToolbarAction("pz_reset", trSync(isArabic, "إعادة ضبط", "Reset"), VmIcons.Replay, enabled = sel != null) {
                    updateSelectedClip { it.copy(cropZoom = 1f, endCropZoom = 1f, panX = 0f, panY = 0f, endPanX = 0f, endPanY = 0f, panZoomLinked = true) }
                }
            )
            EditorPanel.VIGNETTE -> listOf(
                EditorToolbarAction("vig_toggle", trSync(isArabic, "لمحة", "Vignette"), VmIcons.Blur, active = draft.vignetteEnabled) {
                    commitDraft(draft.copy(vignetteEnabled = !draft.vignetteEnabled), true)
                }
            )
            EditorPanel.VOLUME_ENVELOPE -> listOf(
                EditorToolbarAction("env_reset", trSync(isArabic, "إعادة ضبط", "Reset"), VmIcons.Replay, enabled = sel != null) {
                    updateSelectedClip { it.copy(audioSettings = it.audioSettings.copy(volumeEnvelope = emptyList())) }
                }
            )
            EditorPanel.EQ -> listOf(
                EditorToolbarAction("eq_reset", trSync(isArabic, "عادي", "Normal"), VmIcons.Replay, enabled = sel != null) {
                    updateSelectedClip { it.copy(audioSettings = it.audioSettings.copy(eqPreset = com.videomix.android.domain.EqPreset.NORMAL, eq = com.videomix.android.domain.AudioEqSettings())) }
                }
            )
            EditorPanel.REVERB -> listOf(
                EditorToolbarAction("rev_off", trSync(isArabic, "إيقاف", "Off"), VmIcons.Close, enabled = sel != null) {
                    updateSelectedClip { it.copy(audioSettings = it.audioSettings.copy(reverbPreset = com.videomix.android.domain.ReverbPreset.NORMAL)) }
                }
            )
            EditorPanel.VOICE_CHANGER -> listOf(
                EditorToolbarAction("vc_off", trSync(isArabic, "طبيعي", "Normal"), VmIcons.Close, enabled = sel != null) {
                    updateSelectedClip { it.copy(audioSettings = it.audioSettings.copy(voiceEffect = com.videomix.android.domain.VoiceEffect.NONE)) }
                }
            )
            EditorPanel.NOISE_REDUCER -> listOf(
                EditorToolbarAction("nr_toggle", trSync(isArabic, "تفعيل", "Toggle"), VmIcons.VolumeOff, enabled = sel != null, active = sel?.audioSettings?.noiseReductionMode != com.videomix.android.domain.NoiseReductionMode.OFF) {
                    updateSelectedClip { c ->
                        c.copy(
                            audioSettings = c.audioSettings.copy(
                                noiseReductionMode = if (c.audioSettings.noiseReductionMode == com.videomix.android.domain.NoiseReductionMode.OFF) {
                                    com.videomix.android.domain.NoiseReductionMode.BASIC_GATE
                                } else com.videomix.android.domain.NoiseReductionMode.OFF
                            )
                        )
                    }
                }
            )
            EditorPanel.CLIP_INFO -> listOf(
                EditorToolbarAction("save_frame_info", trSync(isArabic, "حفظ إطار", "Save Frame"), VmIcons.Freeze, enabled = sel != null) {
                    captureCurrentFrameToGallery()
                }
            )
        }
    }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val containerHeightDp = with(density) { containerSize.height.toDp() }
    val useLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        (containerWidthDp > containerHeightDp && containerWidthDp >= 600.dp)

    // Reusable UI blocks so Portrait & Landscape share identical behavior with zero duplication
    val previewCardBlock: @Composable (Dp, Boolean, Boolean, Boolean) -> Unit = { stageH, expanded, showTransport, fillHeight ->
        EditorPreviewCard(
            player = player,
            hasClip = draft.selectedClip != null,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            draft = draft,
            previewBusy = previewBusy,
            enginePreviewActive = enginePreviewActive,
            stageHeight = stageH,
            isExpandedPreview = expanded,
            fillAvailableHeight = fillHeight,
            minimalOverlay = true,
            showTransportBar = showTransport,
            onToggleExpandPreview = { isExpandedPreview = !isExpandedPreview },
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
                eyedropperActive = false
                val layerTarget = draft.selectedLayer?.takeIf { it.type == LayerType.VIDEO && !it.mediaUri.isNullOrBlank() }
                val clipTarget = if (draft.selectedLayer == null) draft.selectedClip?.takeIf { !it.isStillImage } else null
                val sampleUri = layerTarget?.mediaUri ?: clipTarget?.uriString
                val sampleTimeMs = layerTarget?.videoSourceTimeMs(currentTimelineMs) ?: positionMs
                if (sampleUri.isNullOrBlank()) {
                    notify(trSync(isArabic, "الكروما متاحة لطبقات ومقاطع الفيديو فقط.", "Eyedropper requires a video layer or video clip."))
                    return@EditorPreviewCard
                }
                scope.launch {
                    val bmp = mediaEngine.getThumbnail(sampleUri, sampleTimeMs, 360)
                    if (bmp != null) {
                        val px = (normX * (bmp.width - 1)).toInt().coerceIn(0, bmp.width - 1)
                        val py = (normY * (bmp.height - 1)).toInt().coerceIn(0, bmp.height - 1)
                        val sampledArgb = bmp.getPixel(px, py)
                        val solidHex = (0xFF000000L or (sampledArgb.toLong() and 0x00FFFFFFL))
                        if (layerTarget != null) {
                            val nextLayers = draft.layers.map {
                                if (it.id == layerTarget.id) it.copy(chromaKey = it.chromaKey.copy(enabled = true, keyColorHex = solidHex)) else it
                            }
                            commitDraft(draft.copy(layers = nextLayers), true)
                        } else if (clipTarget != null) {
                            val nextClips = draft.clips.toMutableList()
                            val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                            nextClips[idx] = clipTarget.copy(chromaKey = clipTarget.chromaKey.copy(enabled = true, keyColorHex = solidHex))
                            commitDraft(draft.copy(clips = nextClips), true)
                        }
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
            },
            importedFonts = importedFonts,
            drawingModeActive = drawingModeActive,
            activeBrushStyle = activeBrushStyle,
            activeBrushColorHex = activeBrushColorHex,
            activeBrushSize = activeBrushSize,
            activeBrushOpacity = activeBrushOpacity,
            activeEraser = activeEraser,
            activeDrawingShape = activeDrawingShape,
            onSelectLayer = { id ->
                drawingModeActive = false
                draft = draft.copy(selectedLayerId = id)
                selectionMode = EditorSelectionMode.Layer(id)
            },
            onMoveLayer = { id, nx, ny ->
                val nextLayers = draft.layers.map {
                    if (it.id == id && !it.locked) it.copy(x = nx, y = ny) else it
                }
                commitDraft(draft.copy(layers = nextLayers, selectedLayerId = id), false)
                selectionMode = EditorSelectionMode.Layer(id)
            },
            onTransformLayer = { id, nextScale, nextRotation ->
                val nextLayers = draft.layers.map {
                    if (it.id == id && !it.locked) it.copy(scale = nextScale, rotation = nextRotation) else it
                }
                commitDraft(draft.copy(layers = nextLayers, selectedLayerId = id), false)
            },
            onToggleFlipLayer = { id ->
                val nextLayers = draft.layers.map {
                    if (it.id == id && !it.locked) it.copy(flipHorizontal = !it.flipHorizontal) else it
                }
                commitDraft(draft.copy(layers = nextLayers, selectedLayerId = id), true)
            },
            onFlipScreen = handleToggleFlipScreen,
            onCommitStroke = { stroke ->
                val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                    ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
                if (target != null) {
                    strokeRedoStack.clear()
                    val updated = target.copy(strokes = target.strokes + stroke)
                    val nextLayers = draft.layers.map { if (it.id == target.id) updated else it }
                    commitDraft(draft.copy(layers = nextLayers, selectedLayerId = target.id), true)
                }
            },
            onPinchZoom = { cx, cy, panDx, panDy, zoomFactor ->
                if (pinchSnapshotDraft == null) pinchSnapshotDraft = draft
                val targetLayer = if (selectionMode is EditorSelectionMode.Layer) draft.selectedLayer else null
                if (targetLayer != null && !targetLayer.locked) {
                    val res = computePinchZoomAroundCentroid(
                        currentX = targetLayer.x,
                        currentY = targetLayer.y,
                        currentScale = targetLayer.scale,
                        centroidX = cx,
                        centroidY = cy,
                        panDeltaX = panDx,
                        panDeltaY = panDy,
                        zoomFactor = zoomFactor,
                        minScale = 0.25f,
                        maxScale = 3.5f
                    )
                    val nextLayers = draft.layers.map {
                        if (it.id == targetLayer.id) it.copy(x = res.x, y = res.y, scale = res.scale) else it
                    }
                    commitDraft(draft.copy(layers = nextLayers), false)
                } else {
                    val clip = draft.selectedClip ?: return@EditorPreviewCard
                    val nextZoom = (clip.safeCropZoom * zoomFactor).coerceIn(0.5f, 3.5f)
                    val nextPanX = (clip.panX + panDx).coerceIn(-0.6f, 0.6f)
                    val nextPanY = (clip.panY + panDy).coerceIn(-0.6f, 0.6f)
                    val nextClips = draft.clips.toMutableList()
                    val idx = draft.selectedClipIndex.coerceIn(0, nextClips.lastIndex)
                    nextClips[idx] = clip.copy(cropZoom = nextZoom, panX = nextPanX, panY = nextPanY)
                    commitDraft(draft.copy(clips = nextClips), false)
                }
            },
            onPinchZoomEnd = {
                val snap = pinchSnapshotDraft
                pinchSnapshotDraft = null
                if (snap != null && snap != draft) {
                    undoStack.add(snap)
                    if (undoStack.size > 40) undoStack.removeAt(0)
                    redoStack.clear()
                    prefs.saveActiveDraft(draft)
                }
            },
            onResetTransform = {
                val targetLayer = draft.selectedLayer
                if (targetLayer != null && !targetLayer.locked) {
                    val nextLayers = draft.layers.map {
                        if (it.id == targetLayer.id) it.copy(x = 0.5f, y = 0.5f, scale = 1f, rotation = 0f) else it
                    }
                    commitDraft(draft.copy(layers = nextLayers), true)
                } else if (draft.selectedClip != null) {
                    updateSelectedClip {
                        it.copy(cropZoom = 1f, panX = 0f, panY = 0f, rotationDegrees = 0, flipHorizontal = false, flipVertical = false)
                    }
                }
                notify(trSync(isArabic, "تمت إعادة تعيين الموضع والحجم.", "Transform reset."))
            }
        )
    }

    val timelineBlock: @Composable (Dp?) -> Unit = { maxTracksH ->
        EditorTimeline(
            draft = draft,
            selectionMode = selectionMode,
            playheadMs = positionMs,
            mediaEngine = mediaEngine,
            maxTracksHeight = maxTracksH,
            onSelectClip = { idx ->
                val nextPanel = if (draft.panel in MainClipPanels) draft.panel else EditorPanel.CLIPS
                drawingModeActive = false
                landscapeShowToolGrid = true
                portraitShowPanelDetail = false
                draft = draft.copy(selectedClipIndex = idx, selectedLayerId = null, panel = nextPanel)
                selectionMode = EditorSelectionMode.MainClip(idx)
                invalidatePreview()
            },
            onSeekTimeline = seekToTimelineMs,
            onTrimChanged = { start, end ->
                val clip = draft.selectedClip ?: return@EditorTimeline
                val updated = draft.clips.toMutableList()
                if (updated.isEmpty()) return@EditorTimeline
                val idx = draft.selectedClipIndex.coerceIn(0, updated.lastIndex)
                val safeEnd = end.coerceIn(1L, clip.safeDurationMs)
                val safeStart = start.coerceIn(0L, (safeEnd - 1L).coerceAtLeast(0L))
                updated[idx] = clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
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
            onAudioTrackWindowChange = { trackId, offsetMs, durationMs, trimStartMs ->
                val migrated = draft.effectiveAudioTracks.map {
                    if (it.id == trackId) {
                        it.copy(
                            offsetMs = offsetMs.coerceAtLeast(0L),
                            durationMs = durationMs.coerceAtLeast(350L),
                            trimStartMs = trimStartMs.coerceAtLeast(0L)
                        )
                    } else it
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
            onSelectAudioTrack = { trackId ->
                drawingModeActive = false
                draft = draft.copy(selectedLayerId = null)
                selectionMode = EditorSelectionMode.AudioTrack(trackId)
            },
            onDeleteAudioTrack = handleDeleteAudioTrack,
            onAddVideo = {
                mediaGalleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onEditTransition = { boundary -> transitionBoundaryIndex = boundary },
            onSelectLayer = { layerId ->
                drawingModeActive = false
                draft = draft.copy(selectedLayerId = layerId)
                selectionMode = EditorSelectionMode.Layer(layerId)
                if (!useLandscape) {
                    scope.launch { listState.animateScrollToItem(if (exportJobs.isNotEmpty()) 3 else 2) }
                }
            },
            onMoveLayerWindow = { layerId, nextStart, nextEnd ->
                val nextLayers = draft.layers.map {
                    if (it.id == layerId) it.copy(startMs = nextStart, endMs = nextEnd) else it
                }
                commitDraft(draft.copy(layers = nextLayers), false)
            },
            onDeselectAll = deselectToHub,
            onStepMs = { delta ->
                player.pause()
                seekToTimelineMs((currentTimelineMs + delta).coerceIn(0L, draft.outputDurationMs.coerceAtLeast(0L)))
            },
            compactLandscape = useLandscape,
            showLandscapeRail = !(useLandscape && isExpandedPreview),
            showInlineTrim = landscapeInlineTrimOpen,
            onToggleInlineTrim = { landscapeInlineTrimOpen = !landscapeInlineTrimOpen },
            kineMasterMode = true,
            isTimelineExpanded = isTimelineExpanded,
            onToggleExpandTimeline = { isTimelineExpanded = !isTimelineExpanded },
            onJumpPrevClip = {
                player.pause()
                val cur = currentTimelineMs
                var acc = 0L
                var target = 0L
                for (c in draft.clips) {
                    val start = acc
                    acc += c.outputDurationMs
                    if (start < cur - 150L) target = start
                }
                seekToTimelineMs(target)
            },
            onJumpNextClip = {
                player.pause()
                val cur = currentTimelineMs
                var acc = 0L
                var target = draft.outputDurationMs
                for (c in draft.clips) {
                    acc += c.outputDurationMs
                    if (acc > cur + 150L) {
                        target = acc
                        break
                    }
                }
                seekToTimelineMs(target)
            }
        )
    }

    val contextPanelBlock: @Composable (Boolean) -> Unit = { allowRadialWheel ->
        val activeMode = selectionMode
        val selectedContextLayer = (activeMode as? EditorSelectionMode.Layer)?.let { mode ->
            draft.layers.firstOrNull { it.id == mode.layerId }
        }
        when {
            activeMode is EditorSelectionMode.Layer && selectedContextLayer != null -> {
                EditorLayerContextPanel(
                    draft = draft,
                    layer = selectedContextLayer,
                    currentTimelineMs = currentTimelineMs,
                    onSeekTimeline = seekToTimelineMs,
                    importedFonts = importedFonts,
                    drawingModeActive = drawingModeActive,
                    activeBrushStyle = activeBrushStyle,
                    activeBrushColorHex = activeBrushColorHex,
                    activeBrushSize = activeBrushSize,
                    activeBrushOpacity = activeBrushOpacity,
                    activeEraser = activeEraser,
                    canUndoStroke = selectedContextLayer.type == LayerType.DRAWING && selectedContextLayer.strokes.isNotEmpty(),
                    canRedoStroke = selectedContextLayer.type == LayerType.DRAWING && strokeRedoStack.isNotEmpty(),
                    eyedropperActive = eyedropperActive,
                    onDone = deselectToHub,
                    onDraftChange = { commitDraft(it, true) },
                    onUpdateLayer = updateLayer,
                    onReplaceLayer = handleReplaceLayer,
                    onSplitLayer = handleSplitLayer,
                    onSlipWindow = handleSlipLayerWindow,
                    onSlipSource = handleSlipLayerSource,
                    onDuplicateLayer = duplicateLayer,
                    onDeleteLayer = handleDeleteLayer,
                    onMoveLayerZOrder = moveLayerZOrder,
                    onOpenFontLibraryForLayer = { l ->
                        fontLibraryTargetLayerId = l.id
                        showFontLibrarySheet = true
                    },
                    onToggleDrawingMode = { active ->
                        drawingModeActive = active
                        if (active) player.pause()
                    },
                    onChangeBrushStyle = { activeBrushStyle = it },
                    onChangeBrushColor = { activeBrushColorHex = it },
                    onChangeBrushSize = { activeBrushSize = it },
                    onChangeBrushOpacity = { activeBrushOpacity = it },
                    onChangeEraser = { activeEraser = it },
                    activeDrawingShape = activeDrawingShape,
                    onChangeDrawingShape = { activeDrawingShape = it },
                    onUndoStroke = {
                        if (selectedContextLayer.type == LayerType.DRAWING && selectedContextLayer.strokes.isNotEmpty()) {
                            strokeRedoStack.add(selectedContextLayer.strokes.last())
                            updateLayer(selectedContextLayer.copy(strokes = selectedContextLayer.strokes.dropLast(1)))
                        }
                    },
                    onRedoStroke = {
                        if (selectedContextLayer.type == LayerType.DRAWING && strokeRedoStack.isNotEmpty()) {
                            val restored = strokeRedoStack.removeAt(strokeRedoStack.lastIndex)
                            updateLayer(selectedContextLayer.copy(strokes = selectedContextLayer.strokes + restored))
                        }
                    },
                    onClearStrokes = {
                        if (selectedContextLayer.type == LayerType.DRAWING) {
                            strokeRedoStack.clear()
                            updateLayer(selectedContextLayer.copy(strokes = emptyList()))
                        }
                    },
                    onImportAnimatedSticker = {
                        animatedStickerImportLauncher.launch(
                            arrayOf("image/gif", "application/json", "text/plain", "application/octet-stream", "*/*")
                        )
                    },
                    onToggleEyedropper = {
                        eyedropperActive = !eyedropperActive
                        if (eyedropperActive) player.pause()
                    },
                    onPickChromaBgImage = {
                        chromaBgPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickChromaBgVideo = {
                        chromaBgVideoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onRefreshPreview = startRenderPreview,
                    onExtractAudioFromLayer = handleExtractAudioFromLayer,
                    onSaveLayerFrame = captureCurrentFrameToGallery,
                    onOpenCaptions = {
                        draft = draft.copy(panel = EditorPanel.TEXT)
                        textSubTab = 1
                        if (draft.clips.isNotEmpty()) {
                            selectionMode = EditorSelectionMode.MainClip(draft.selectedClipIndex.coerceIn(0, draft.clips.lastIndex))
                            landscapeShowToolGrid = false
                            portraitShowPanelDetail = true
                        }
                    }
                )
            }

            activeMode is EditorSelectionMode.AudioTrack -> {
                val selTrack = draft.effectiveAudioTracks.firstOrNull { it.id == activeMode.trackId }
                if (selTrack != null) {
                    EditorAudioTrackDarkPanel(
                        track = selTrack,
                        totalDurationMs = draft.outputDurationMs,
                        onDone = deselectToHub,
                        onUpdateTrack = handleUpdateAudioTrack,
                        onReplaceTrack = { targetId ->
                            audioReplaceTargetId = targetId
                            audioPickMode = AudioPickMode.REPLACE
                        },
                        onDuplicateTrack = handleDuplicateAudioTrack,
                        onDeleteTrack = handleDeleteAudioTrack
                    )
                }
            }

            activeMode is EditorSelectionMode.MainClip && draft.selectedClip != null -> {
                EditorSettingsPanel(
                    draft = if (draft.panel in MainClipPanels) draft else draft.copy(panel = EditorPanel.CLIPS),
                    currentTimelineMs = currentTimelineMs,
                    currentClipOffsetMs = currentClipOffsetMs,
                    isRecordingVoiceover = isRecordingVoiceover,
                    voiceoverElapsedMs = voiceoverElapsedMs,
                    textSubTab = textSubTab,
                    onDraftChange = { commitDraft(it, true) },
                    onSeekTimeline = seekToTimelineMs,
                    onSeekToClipMs = seekToClipOffsetMs,
                    onPickVideo = {
                        mediaGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onPickImageClip = {
                        addImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onReplaceClipMedia = {
                        replaceMediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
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
                            selectionMode = EditorSelectionMode.MainClip(target)
                        }
                    },
                    onSplitClip = handleSplitClip,
                    onCutClip = handleCutClip,
                    onDuplicateClip = handleDuplicateClip,
                    onDuplicateClipAsLayer = duplicateClipAsLayer,
                    onFreezeFrame = handleFreezeFrame,
                    onReverseClip = handleReverseClip,
                    onRemoveClip = handleRemoveClip,
                    onPickMusic = { openChooseAudio(AudioPickMode.ADD, null) },
                    onReplaceAudioTrack = { trackId -> openChooseAudio(AudioPickMode.REPLACE, trackId) },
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
                    onPickChromaBgVideo = {
                        chromaBgVideoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onImportAnimatedSticker = {
                        animatedStickerImportLauncher.launch(
                            arrayOf("image/gif", "application/json", "text/plain", "application/octet-stream", "*/*")
                        )
                    },
                    eyedropperActive = eyedropperActive,
                    onToggleEyedropper = {
                        eyedropperActive = !eyedropperActive
                        if (eyedropperActive) player.pause()
                    },
                    onImportSrt = { srtImportLauncher.launch(arrayOf("*/*")) },
                    onExportSrt = {
                        val base = draft.name.ifBlank { "videomix" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        srtExportLauncher.launch("${base}_subtitles.srt")
                    },
                    onToggleVoiceoverRecording = toggleVoiceoverRecording,
                    onExtractAudio = startExtractAudio,
                    onRefreshPreview = startRenderPreview,
                    importedFonts = importedFonts,
                    onOpenFontLibrary = {
                        fontLibraryTargetLayerId = null
                        showFontLibrarySheet = true
                    },
                    onOpenFontLibraryForLayer = { layer ->
                        fontLibraryTargetLayerId = layer.id
                        showFontLibrarySheet = true
                    },
                    onAddTextLayer = { addNewLayer(LayerType.TEXT) },
                    onOpenAddLayer = { showAddLayerSheet = true },
                    onSelectLayer = { id ->
                        draft = draft.copy(selectedLayerId = id)
                        if (id != null) selectionMode = EditorSelectionMode.Layer(id)
                    },
                    onUpdateLayer = updateLayer,
                    onDuplicateLayer = duplicateLayer,
                    onDeleteLayer = handleDeleteLayer,
                    onMoveLayerZOrder = moveLayerZOrder,
                    drawingModeActive = drawingModeActive,
                    activeBrushStyle = activeBrushStyle,
                    activeBrushColorHex = activeBrushColorHex,
                    activeBrushSize = activeBrushSize,
                    activeBrushOpacity = activeBrushOpacity,
                    activeEraser = activeEraser,
                    canUndoStroke = (draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                        ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING })?.strokes?.isNotEmpty() == true,
                    canRedoStroke = strokeRedoStack.isNotEmpty(),
                    onToggleDrawingMode = { active ->
                        drawingModeActive = active
                        if (active) player.pause()
                    },
                    onChangeBrushStyle = { activeBrushStyle = it },
                    onChangeBrushColor = { activeBrushColorHex = it },
                    onChangeBrushSize = { activeBrushSize = it },
                    onChangeBrushOpacity = { activeBrushOpacity = it },
                    onChangeEraser = { activeEraser = it },
                    onUndoStroke = {
                        val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                            ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
                        if (target != null && target.strokes.isNotEmpty()) {
                            strokeRedoStack.add(target.strokes.last())
                            updateLayer(target.copy(strokes = target.strokes.dropLast(1)))
                        }
                    },
                    onRedoStroke = {
                        val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                            ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
                        if (target != null && strokeRedoStack.isNotEmpty()) {
                            val restored = strokeRedoStack.removeAt(strokeRedoStack.lastIndex)
                            updateLayer(target.copy(strokes = target.strokes + restored))
                        }
                    },
                    onClearStrokes = {
                        val target = draft.selectedLayer?.takeIf { it.type == LayerType.DRAWING }
                            ?: draft.layers.lastOrNull { it.type == LayerType.DRAWING }
                        if (target != null) {
                            strokeRedoStack.clear()
                            updateLayer(target.copy(strokes = emptyList()))
                        }
                    },
                    onAddStickerLayer = { addNewLayer(LayerType.STICKER) },
                    onAddDrawingLayer = { addNewLayer(LayerType.DRAWING) },
                    onAddEffectLayer = { addNewLayer(LayerType.EFFECT) },
                    onAddVideoLayer = {
                        layerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onSelectVideoTarget = selectVideoTargetForChroma,
                    onOpenChromaForLayer = { selectPanelAndScroll(EditorPanel.CHROMA_KEY) },
                    activeDrawingShape = activeDrawingShape,
                    onChangeDrawingShape = { activeDrawingShape = it },
                    playheadProgress = draft.selectedClip?.let { clip ->
                        val span = clip.selectedDurationMs.coerceAtLeast(1L).toFloat()
                        ((positionMs - clip.safeTrimStartMs).toFloat() / span).coerceIn(0f, 1f)
                    } ?: 0f,
                    onApplyColorToAll = {
                        scope.launch {
                            snackbarHostState.showSnackbar(trSync(isArabic, "تم تطبيق الضبط على جميع المقاطع", "Adjustments applied to all clips"))
                        }
                    },
                    onApplyFilterToAll = {
                        scope.launch {
                            snackbarHostState.showSnackbar(trSync(isArabic, "تم تطبيق الفلتر على جميع المقاطع", "Filter applied to all clips"))
                        }
                    },
                    onAddEffectAsLayer = addEffectAsLayer,
                    onAddStaticStickerWithKey = addStaticStickerWithKey,
                    onAddLottieStickerWithUri = addLottieStickerWithUri
                )
            }

            allowRadialWheel -> {
                // 100% original VideoMix Studio Hub Bento panel (replaces legacy circular wheel)
                EditorStudioHubPanel(
                    isPlaying = isPlaying,
                    hasClip = draft.selectedClip != null,
                    screenFlipped = draft.selectedClip?.flipHorizontal == true,
                    aspectRatioLabel = draft.canvasRatio.localizedLabel(isArabic),
                    onTogglePlay = { if (player.isPlaying) player.pause() else player.play() },
                    onAddMedia = {
                        mediaGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onOpenAddLayer = { showAddLayerSheet = true },
                    onAddAudio = { openChooseAudio(AudioPickMode.ADD, null) },
                    onAddText = { addNewLayer(LayerType.TEXT) },
                    onAddSticker = { addNewLayer(LayerType.STICKER) },
                    onAddEffect = { addNewLayer(LayerType.EFFECT) },
                    onAddDrawing = { addNewLayer(LayerType.DRAWING) },
                    onFlipScreen = handleToggleFlipScreen,
                    onOpenProjectSettings = { showProjectSettingsDialog = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    val topBarInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    val handleUndo: () -> Unit = {
        if (undoStack.isNotEmpty()) {
            redoStack.add(draft)
            val restored = undoStack.removeAt(undoStack.lastIndex)
            draft = restored
            val selId = (selectionMode as? EditorSelectionMode.Layer)?.layerId
            if (selId != null && restored.layers.none { it.id == selId }) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            val selAudioId = (selectionMode as? EditorSelectionMode.AudioTrack)?.trackId
            if (selAudioId != null && restored.effectiveAudioTracks.none { it.id == selAudioId }) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            if (restored.clips.isEmpty() && selectionMode is EditorSelectionMode.MainClip) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            invalidatePreview()
        }
    }

    val handleRedo: () -> Unit = {
        if (redoStack.isNotEmpty()) {
            undoStack.add(draft)
            val restored = redoStack.removeAt(redoStack.lastIndex)
            draft = restored
            val selId = (selectionMode as? EditorSelectionMode.Layer)?.layerId
            if (selId != null && restored.layers.none { it.id == selId }) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            val selAudioId = (selectionMode as? EditorSelectionMode.AudioTrack)?.trackId
            if (selAudioId != null && restored.effectiveAudioTracks.none { it.id == selAudioId }) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            if (restored.clips.isEmpty() && selectionMode is EditorSelectionMode.MainClip) {
                selectionMode = EditorSelectionMode.GlobalHub
            }
            invalidatePreview()
        }
    }

    val topBarBlock: @Composable () -> Unit = {
        val exportAccent = VideoMixTheme.colors.heroStart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(topBarInsets)
                .padding(horizontal = VmSpacing.xs, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !exporting && !previewBusy) {
                Icon(VmIcons.Back, contentDescription = tr("رجوع", "Back"))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { showProjectSettingsDialog = true }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = draft.canvasRatio.localizedLabel(isArabic),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = { showProjectSettingsDialog = true },
                modifier = Modifier.testTag("full_editor_settings_button")
            ) {
                Icon(VmIcons.Settings, contentDescription = tr("الإعدادات", "Settings"))
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .clickable(enabled = draft.clips.isNotEmpty() && !exporting && !previewBusy, onClick = startExport)
                    .testTag("full_editor_export_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(if (draft.clips.isNotEmpty() && !exporting && !previewBusy) exportAccent else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Upload,
                        contentDescription = tr("تصدير الفيديو", "Export video"),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    val landscapeSideRailBlock: @Composable () -> Unit = {
        val railInsets = WindowInsets.statusBars
            .union(WindowInsets.displayCutout)
            .union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.Bottom)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(railInsets)
                    .width(48.dp)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    IconButton(
                        onClick = { showOptionsMenu = !showOptionsMenu },
                        modifier = Modifier.testTag("landscape_rail_more_button")
                    ) {
                        Icon(VmIcons.More, contentDescription = tr("خيارات المشروع", "Project options"))
                    }
                    IconButton(
                        onClick = handleUndo,
                        enabled = undoStack.isNotEmpty() && !exporting && !previewBusy
                    ) {
                        Icon(VmIcons.Undo, contentDescription = tr("تراجع", "Undo"))
                    }
                    IconButton(
                        onClick = handleRedo,
                        enabled = redoStack.isNotEmpty() && !exporting && !previewBusy
                    ) {
                        Icon(VmIcons.Redo, contentDescription = tr("إعادة", "Redo"))
                    }
                }
                if (isExpandedPreview) {
                    // Dock slim timeline controls (↕, |<, >|) at bottom of left rail when preview expands vertically
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(Color(0xFF0F121D))
                            .border(1.dp, Color(0xFF262A3C), RoundedCornerShape(VmRadius.md))
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(
                            onClick = { isTimelineExpanded = !isTimelineExpanded },
                            modifier = Modifier.testTag("expanded_rail_timeline_expand")
                        ) {
                            Icon(
                                imageVector = if (isTimelineExpanded) VmIcons.CollapseTimeline else VmIcons.ExpandTimeline,
                                contentDescription = if (isTimelineExpanded) tr("تصغير المسار", "Collapse timeline") else tr("توسيع المسار", "Expand timeline"),
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                player.pause()
                                val cur = currentTimelineMs
                                var acc = 0L
                                var target = 0L
                                for (c in draft.clips) {
                                    val start = acc
                                    acc += c.outputDurationMs
                                    if (start < cur - 150L) target = start
                                }
                                seekToTimelineMs(target)
                            },
                            modifier = Modifier.testTag("expanded_rail_jump_prev")
                        ) {
                            Icon(
                                imageVector = VmIcons.StepBack,
                                contentDescription = tr("المقطع السابق", "Previous clip"),
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                player.pause()
                                val cur = currentTimelineMs
                                var acc = 0L
                                var target = draft.outputDurationMs
                                for (c in draft.clips) {
                                    acc += c.outputDurationMs
                                    if (acc > cur + 150L) {
                                        target = acc
                                        break
                                    }
                                }
                                seekToTimelineMs(target)
                            },
                            modifier = Modifier.testTag("expanded_rail_jump_next")
                        ) {
                            Icon(
                                imageVector = VmIcons.StepForward,
                                contentDescription = tr("المقطع التالي", "Next clip"),
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val portraitBottomInsets = WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(3f)
                    .then(if (!useLandscape) Modifier.windowInsetsPadding(portraitBottomInsets) else Modifier)
            ) {
                if (exporting || previewBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = VmSpacing.md, vertical = VmSpacing.xs)
                    ) {
                        VmLoadingCard(
                            title = busyLabel,
                            progress = progress,
                            cancelLabel = tr("إلغاء", "Cancel"),
                            onCancel = {
                                mediaEngine.cancelActive()
                                activeJob?.cancel()
                            }
                        )
                    }
                }
                if (!useLandscape && selectionMode is EditorSelectionMode.MainClip) {
                    val selClip = draft.selectedClip
                    val openPortraitPanel: (EditorPanel) -> Unit = { panel ->
                        draft = draft.copy(panel = panel)
                        portraitShowPanelDetail = true
                    }
                    val portraitSingleActions = remember(
                        selClip,
                        draft.clips.size,
                        draft.panel,
                        draft.vignetteEnabled,
                        portraitShowPanelDetail,
                        isArabic
                    ) {
                        listOf(
                            EditorToolbarAction("audio", trSync(isArabic, "المازج", "Mixer"), VmIcons.AudioWave, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.AUDIO) { openPortraitPanel(EditorPanel.AUDIO) },
                            EditorToolbarAction("speed", trSync(isArabic, "سرعه", "Speed"), VmIcons.Speed, enabled = selClip != null && !selClip.isStillImage, active = portraitShowPanelDetail && draft.panel == EditorPanel.SPEED) { openPortraitPanel(EditorPanel.SPEED) },
                            EditorToolbarAction("curve", trSync(isArabic, "المنحنى", "Curve"), VmIcons.Curve, enabled = selClip != null && !selClip.isStillImage, active = portraitShowPanelDetail && draft.panel == EditorPanel.SPEED_CURVE) { openPortraitPanel(EditorPanel.SPEED_CURVE) },
                            EditorToolbarAction("reverse", trSync(isArabic, "عكس", "Reverse"), VmIcons.Replay, enabled = selClip != null && !selClip.isStillImage, active = selClip?.reversed == true) { handleReverseClip() },
                            EditorToolbarAction("pan_zoom", trSync(isArabic, "تحريك وزوم", "Pan"), VmIcons.AspectRatio, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.PAN_ZOOM) { openPortraitPanel(EditorPanel.PAN_ZOOM) },
                            EditorToolbarAction("rotate_mirror", trSync(isArabic, "تناوب", "Rotate"), VmIcons.Rotate, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.ROTATE_MIRROR) { openPortraitPanel(EditorPanel.ROTATE_MIRROR) },
                            EditorToolbarAction("filter", trSync(isArabic, "فلتر", "Filter"), VmIcons.Palette, active = portraitShowPanelDetail && draft.panel == EditorPanel.COLOR) { openPortraitPanel(EditorPanel.COLOR) },
                            EditorToolbarAction("adjust", trSync(isArabic, "ضبط", "Adjust"), VmIcons.Sun, active = portraitShowPanelDetail && draft.panel == EditorPanel.ADJUST) { openPortraitPanel(EditorPanel.ADJUST) },
                            EditorToolbarAction("graphics", trSync(isArabic, "رسومات", "Graphics"), VmIcons.MagicFx, active = portraitShowPanelDetail && draft.panel == EditorPanel.CLIP_GRAPHICS) { openPortraitPanel(EditorPanel.CLIP_GRAPHICS) },
                            EditorToolbarAction("fx", trSync(isArabic, "تأثير", "Effect"), VmIcons.Sparkle, active = portraitShowPanelDetail && draft.panel == EditorPanel.EFFECTS) { openPortraitPanel(EditorPanel.EFFECTS) },
                            EditorToolbarAction("bg", trSync(isArabic, "خلفية", "BG"), VmIcons.FitScreen, active = portraitShowPanelDetail && draft.panel == EditorPanel.BACKGROUND) { openPortraitPanel(EditorPanel.BACKGROUND) },
                            EditorToolbarAction("vignette", trSync(isArabic, "لمحة", "Vignette"), VmIcons.Blur, active = draft.vignetteEnabled || (portraitShowPanelDetail && draft.panel == EditorPanel.VIGNETTE)) { openPortraitPanel(EditorPanel.VIGNETTE) },
                            EditorToolbarAction("envelope", trSync(isArabic, "مظروف", "Envelope"), VmIcons.Curve, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.VOLUME_ENVELOPE) { openPortraitPanel(EditorPanel.VOLUME_ENVELOPE) },
                            EditorToolbarAction("eq", "EQ", VmIcons.AudioWave, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.EQ) { openPortraitPanel(EditorPanel.EQ) },
                            EditorToolbarAction("reverb", trSync(isArabic, "تردد", "Reverb"), VmIcons.Sparkle, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.REVERB) { openPortraitPanel(EditorPanel.REVERB) },
                            EditorToolbarAction("noise", trSync(isArabic, "ضوضاء", "Denoise"), VmIcons.VolumeOff, enabled = selClip != null, active = selClip?.audioSettings?.noiseReductionMode != com.videomix.android.domain.NoiseReductionMode.OFF) { openPortraitPanel(EditorPanel.NOISE_REDUCER) },
                            EditorToolbarAction("voice", trSync(isArabic, "الصوت", "Voice"), VmIcons.VoiceFx, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.VOICE_CHANGER) { openPortraitPanel(EditorPanel.VOICE_CHANGER) },
                            EditorToolbarAction("stickers", trSync(isArabic, "ملصقات", "Stickers"), VmIcons.Sticker, active = portraitShowPanelDetail && draft.panel == EditorPanel.STICKERS) { openPortraitPanel(EditorPanel.STICKERS) },
                            EditorToolbarAction("text", trSync(isArabic, "نص", "Text"), VmIcons.Text, active = portraitShowPanelDetail && draft.panel == EditorPanel.TEXT) { openPortraitPanel(EditorPanel.TEXT) },
                            EditorToolbarAction("draw", trSync(isArabic, "رسم", "Draw"), VmIcons.Brush, active = portraitShowPanelDetail && draft.panel == EditorPanel.DRAWING) { openPortraitPanel(EditorPanel.DRAWING) },
                            EditorToolbarAction("motion", trSync(isArabic, "حركة", "Motion"), VmIcons.ZoomIn, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.ANIMATION) { openPortraitPanel(EditorPanel.ANIMATION) },
                            EditorToolbarAction("chroma", trSync(isArabic, "كروما", "Chroma"), VmIcons.Eyedropper, enabled = selClip != null && !selClip.isStillImage, active = portraitShowPanelDetail && draft.panel == EditorPanel.CHROMA_KEY) { openPortraitPanel(EditorPanel.CHROMA_KEY) },
                            EditorToolbarAction("trans", trSync(isArabic, "انتقالات", "Trans"), VmIcons.Swap, enabled = draft.clips.size >= 2, active = portraitShowPanelDetail && draft.panel == EditorPanel.TRANSITIONS) { openPortraitPanel(EditorPanel.TRANSITIONS) },
                            EditorToolbarAction("extract", trSync(isArabic, "استخراج", "Extract"), VmIcons.AudioFile, enabled = selClip != null && !selClip.isStillImage) { startExtractAudio() },
                            EditorToolbarAction("save_frame", trSync(isArabic, "حفظ إطار", "Frame"), VmIcons.Freeze, enabled = selClip != null) { captureCurrentFrameToGallery() },
                            EditorToolbarAction("dup", trSync(isArabic, "تكرار", "Copy"), VmIcons.Copy, enabled = selClip != null && draft.clips.size < 12) { handleDuplicateClip() },
                            EditorToolbarAction("dup_layer", trSync(isArabic, "كطبقة", "As Layer"), VmIcons.Layers, enabled = selClip != null) { duplicateClipAsLayer() },
                            EditorToolbarAction("freeze", trSync(isArabic, "تجميد", "Freeze"), VmIcons.Freeze, enabled = selClip != null && !selClip.isStillImage && draft.clips.size < 12) { handleFreezeFrame() },
                            EditorToolbarAction("split", trSync(isArabic, "تقسيم", "Split"), VmIcons.Split, enabled = selClip != null && !selClip.isStillImage) { handleSplitClip() },
                            EditorToolbarAction("info", trSync(isArabic, "معلومات", "Info"), VmIcons.Info, enabled = selClip != null, active = portraitShowPanelDetail && draft.panel == EditorPanel.CLIP_INFO) { openPortraitPanel(EditorPanel.CLIP_INFO) },
                            EditorToolbarAction("del", trSync(isArabic, "حذف", "Delete"), VmIcons.Delete, enabled = selClip != null) { handleRemoveClip() }
                        )
                    }
                    EditorBottomToolbar(
                        selectedPanel = if (draft.panel in MainClipPanels) draft.panel else EditorPanel.CLIPS,
                        actions = emptyList(),
                        enabled = !exporting,
                        chromaKeyAvailable = selClip?.isStillImage == false,
                        activeTargetLabel = null,
                        onSelectPanel = selectPanelAndScroll,
                        onAddLayerClick = null,
                        onClearLayerSelection = {
                            if (portraitShowPanelDetail) {
                                portraitShowPanelDetail = false
                            } else {
                                deselectToHub()
                            }
                        },
                        allowedPanels = MainClipPanels,
                        clearLabel = tr("رجوع", "Back"),
                        compactSingleRow = true,
                        singleRowActions = portraitSingleActions
                    )
                }
                // Portrait-only docked bottom bar for GLOBAL_HUB (NO radial wheel on vertical screens!)
                AnimatedVisibility(
                    visible = !useLandscape && selectionMode is EditorSelectionMode.GlobalHub,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    EditorGlobalPortraitBar(
                        hasClip = draft.selectedClip != null,
                        screenFlipped = draft.selectedClip?.flipHorizontal == true,
                        aspectRatioLabel = draft.canvasRatio.localizedLabel(isArabic),
                        onAddMedia = {
                            mediaGalleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onOpenAddLayer = { showAddLayerSheet = true },
                        onAddText = { addNewLayer(LayerType.TEXT) },
                        onAddSticker = { addNewLayer(LayerType.STICKER) },
                        onAddEffect = { addNewLayer(LayerType.EFFECT) },
                        onAddDrawing = { addNewLayer(LayerType.DRAWING) },
                        onAddAudio = { openChooseAudio(AudioPickMode.ADD, null) },
                        onFlipScreen = handleToggleFlipScreen,
                        onOpenProjectSettings = { showProjectSettingsDialog = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useLandscape) {
                // LANDSCAPE (KineMaster-style): Compact left rail + large center preview + side inspector/radial menu + top-corner Export/Play + bottom timeline
                val landscapeAvailableWidth = maxWidth
                val landscapeAvailableHeight = maxHeight
                val landscapeStageHeight = (landscapeAvailableHeight * 0.62f).coerceIn(170.dp, 360.dp)
                val sidePaneWidth = (landscapeAvailableWidth * 0.31f).coerceIn(228.dp, 286.dp)
                val landscapeContentInsets = WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom)
                val sel = draft.selectedClip
                val isStillClip = sel?.isStillImage == true
                val openPanelDetail: (EditorPanel) -> Unit = { panel ->
                    draft = draft.copy(panel = panel)
                    landscapeShowToolGrid = false
                }
                val landscapeQuickActions = remember(sel, landscapeInlineTrimOpen, landscapeClipSubTool, positionMs, isArabic) {
                    val canSplitHere = sel != null && !sel.isStillImage && sel.selectedDurationMs >= 500L && draft.clips.size < 12
                    listOf(
                        LandscapeToolItem("replace", trSync(isArabic, "استبدال", "Replace"), VmIcons.Swap, enabled = sel != null, hasSubpage = false) {
                            replaceMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        LandscapeToolItem(
                            id = "split",
                            label = trSync(isArabic, "قص / تقسيم", "Trim/Split"),
                            icon = VmIcons.Cut,
                            enabled = sel != null && !sel.isStillImage,
                            active = landscapeClipSubTool == "trim_split",
                            badgeDot = canSplitHere,
                            hasSubpage = false
                        ) {
                            landscapeClipSubTool = "trim_split"
                            landscapeShowToolGrid = false
                        },
                        LandscapeToolItem("trim", trSync(isArabic, "انزلاق", "Slip"), VmIcons.Drag, enabled = sel != null && !sel.isStillImage, active = landscapeInlineTrimOpen, hasSubpage = false) {
                            landscapeInlineTrimOpen = !landscapeInlineTrimOpen
                        }
                    )
                }
                val landscapeClipTools = remember(
                    sel,
                    isStillClip,
                    draft.clips.size,
                    draft.panel,
                    draft.vignetteEnabled,
                    landscapeClipSubTool,
                    landscapeShowToolGrid,
                    isArabic
                ) {
                    val noiseEnabled = sel?.audioSettings?.noiseReductionMode != com.videomix.android.domain.NoiseReductionMode.OFF
                    val speedText = sel?.let { if (!it.isStillImage && kotlin.math.abs(it.safeSpeed - 1.0) > 0.01) String.format(java.util.Locale.US, "%.2f×", it.safeSpeed) else null }
                    val audioVolText = sel?.let {
                        val aud = it.audioSettings
                        when {
                            aud.muted -> trSync(isArabic, "مكتوم", "Muted")
                            kotlin.math.abs(aud.volume - 1f) > 0.02f -> "${(aud.volume * 100).toInt()}%"
                            else -> null
                        }
                    }
                    buildList {
                        if (!isStillClip) {
                            // 1–4: Mixer, Speed, Curve, Reverse (exact KineMaster order)
                            add(
                                LandscapeToolItem(
                                    id = "audio",
                                    label = trSync(isArabic, "المازج", "Mixer"),
                                    icon = VmIcons.AudioWave,
                                    enabled = sel != null,
                                    active = (draft.panel == EditorPanel.AUDIO && landscapeClipSubTool == null && !landscapeShowToolGrid) || sel?.audioSettings?.muted == true,
                                    valueText = audioVolText,
                                    tab = EditorInspectorTab.AUDIO_AI
                                ) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.AUDIO)
                                }
                            )
                            add(
                                LandscapeToolItem(
                                    id = "speed",
                                    label = trSync(isArabic, "سرعه", "Speed"),
                                    icon = VmIcons.Speed,
                                    enabled = sel != null,
                                    active = draft.panel == EditorPanel.SPEED && landscapeClipSubTool == null && !landscapeShowToolGrid,
                                    valueText = speedText,
                                    tab = EditorInspectorTab.TRANSFORM_MOTION
                                ) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.SPEED)
                                }
                            )
                            add(
                                LandscapeToolItem(
                                    id = "curve",
                                    label = trSync(isArabic, "المنحنى", "Curve"),
                                    icon = VmIcons.Curve,
                                    enabled = sel != null,
                                    active = draft.panel == EditorPanel.SPEED_CURVE && landscapeClipSubTool == null && !landscapeShowToolGrid,
                                    tab = EditorInspectorTab.TRANSFORM_MOTION
                                ) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.SPEED_CURVE)
                                }
                            )
                            add(
                                LandscapeToolItem(
                                    id = "reverse",
                                    label = trSync(isArabic, "عكس", "Reverse"),
                                    icon = VmIcons.Replay,
                                    enabled = sel != null,
                                    active = sel?.reversed == true,
                                    hasSubpage = false,
                                    tab = EditorInspectorTab.TRANSFORM_MOTION
                                ) {
                                    handleReverseClip()
                                }
                            )
                        }

                        // 5–10: Pan & Zoom, Rotate/Mirror, Filter, Adjust, Clip Graphics, FX
                        add(
                            LandscapeToolItem("pan_zoom", trSync(isArabic, "تحريك وزوم", "Pan & Zoom"), VmIcons.AspectRatio, enabled = sel != null, active = draft.panel == EditorPanel.PAN_ZOOM && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.TRANSFORM_MOTION) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.PAN_ZOOM)
                            }
                        )
                        add(
                            LandscapeToolItem("rotate_mirror", trSync(isArabic, "تناوب / انعكاس", "Rotate / Mirror"), VmIcons.Rotate, enabled = sel != null, active = draft.panel == EditorPanel.ROTATE_MIRROR && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.TRANSFORM_MOTION) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.ROTATE_MIRROR)
                            }
                        )
                        add(
                            LandscapeToolItem("filter", trSync(isArabic, "فلتر", "Filter"), VmIcons.Palette, active = draft.panel == EditorPanel.COLOR && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.COLOR)
                            }
                        )
                        add(
                            LandscapeToolItem("adjust", trSync(isArabic, "ضبط", "Adjust"), VmIcons.Sun, active = draft.panel == EditorPanel.ADJUST && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.ADJUST)
                            }
                        )
                        add(
                            LandscapeToolItem("clip_graphics", trSync(isArabic, "رسومات كليب", "Clip Graphics"), VmIcons.MagicFx, active = draft.panel == EditorPanel.CLIP_GRAPHICS && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.CLIP_GRAPHICS)
                            }
                        )
                        add(
                            LandscapeToolItem("fx", trSync(isArabic, "تأثيرات FX", "FX Effects"), VmIcons.Sparkle, active = draft.panel == EditorPanel.EFFECTS && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.EFFECTS)
                            }
                        )
                        if (!isStillClip) {
                            add(
                                LandscapeToolItem("chroma", trSync(isArabic, "مفتاح الصفاء", "Chroma Key"), VmIcons.Eyedropper, enabled = sel != null, active = draft.panel == EditorPanel.CHROMA_KEY && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.CHROMA_KEY)
                                }
                            )
                        }
                        // Background & Vignette inline switch
                        add(
                            LandscapeToolItem("background", trSync(isArabic, "خلفية", "Background"), VmIcons.FitScreen, active = draft.panel == EditorPanel.BACKGROUND && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.BACKGROUND)
                            }
                        )
                        add(
                            LandscapeToolItem(
                                id = "vignette",
                                label = trSync(isArabic, "لمحة", "Vignette"),
                                icon = VmIcons.Blur,
                                active = draft.vignetteEnabled || (draft.panel == EditorPanel.VIGNETTE && !landscapeShowToolGrid),
                                toggleChecked = draft.vignetteEnabled,
                                onToggleChange = { checked -> commitDraft(draft.copy(vignetteEnabled = checked), true) },
                                hasSubpage = false,
                                tab = EditorInspectorTab.COLOR_FX
                            ) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.VIGNETTE)
                            }
                        )

                        // Audio processing stack (exact KineMaster order, video clips only)
                        if (!isStillClip) {
                            add(
                                LandscapeToolItem("volume_envelope", trSync(isArabic, "مظروف الحجم", "Volume Envelope"), VmIcons.Curve, enabled = sel != null, active = draft.panel == EditorPanel.VOLUME_ENVELOPE && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.AUDIO_AI) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.VOLUME_ENVELOPE)
                                }
                            )
                            add(
                                LandscapeToolItem("eq", "EQ", VmIcons.AudioWave, enabled = sel != null, active = draft.panel == EditorPanel.EQ && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.AUDIO_AI) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.EQ)
                                }
                            )
                            add(
                                LandscapeToolItem("reverb", trSync(isArabic, "تردد", "Reverb"), VmIcons.Sparkle, enabled = sel != null, active = draft.panel == EditorPanel.REVERB && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.AUDIO_AI) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.REVERB)
                                }
                            )
                            add(
                                LandscapeToolItem(
                                    id = "noise_reducer",
                                    label = trSync(isArabic, "مزيل الضوضاء", "Noise Reducer"),
                                    icon = VmIcons.VolumeOff,
                                    enabled = sel != null,
                                    active = noiseEnabled || (draft.panel == EditorPanel.NOISE_REDUCER && !landscapeShowToolGrid),
                                    toggleChecked = noiseEnabled,
                                    onToggleChange = { checked ->
                                        updateSelectedClip { c ->
                                            c.copy(
                                                audioSettings = c.audioSettings.copy(
                                                    noiseReductionMode = if (checked) com.videomix.android.domain.NoiseReductionMode.BASIC_GATE
                                                    else com.videomix.android.domain.NoiseReductionMode.OFF
                                                )
                                            )
                                        }
                                    },
                                    hasSubpage = false,
                                    tab = EditorInspectorTab.AUDIO_AI
                                ) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.NOISE_REDUCER)
                                }
                            )
                            add(
                                LandscapeToolItem("voice_changer", trSync(isArabic, "مغير الصوت", "Voice Changer"), VmIcons.VoiceFx, enabled = sel != null, active = draft.panel == EditorPanel.VOICE_CHANGER && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.AUDIO_AI) {
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.VOICE_CHANGER)
                                }
                            )
                            add(
                                LandscapeToolItem("cc_captions", trSync(isArabic, "آلي التسميات التوضيحية", "Auto Captions"), VmIcons.Subtitles, enabled = sel != null, tab = EditorInspectorTab.AUDIO_AI) {
                                    textSubTab = 1
                                    landscapeClipSubTool = null
                                    openPanelDetail(EditorPanel.TEXT)
                                }
                            )
                            add(
                                LandscapeToolItem("extract_audio", trSync(isArabic, "استخراج الصوت", "Extract Audio"), VmIcons.AudioFile, enabled = sel != null, hasSubpage = false, tab = EditorInspectorTab.AUDIO_AI) {
                                    startExtractAudio()
                                }
                            )
                        }

                        // Extra motion & overlay quick tools
                        add(
                            LandscapeToolItem("motion", trSync(isArabic, "رسوم متحركة", "Animation"), VmIcons.ZoomIn, enabled = sel != null, active = draft.panel == EditorPanel.ANIMATION && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.TRANSFORM_MOTION) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.ANIMATION)
                            }
                        )
                        add(
                            LandscapeToolItem("transitions", trSync(isArabic, "انتقالات", "Transitions"), VmIcons.Swap, enabled = draft.clips.size >= 2, active = draft.panel == EditorPanel.TRANSITIONS && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.TRANSFORM_MOTION) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.TRANSITIONS)
                            }
                        )
                        if (!isStillClip) {
                            add(
                                LandscapeToolItem("freeze", trSync(isArabic, "تجميد", "Freeze Frame"), VmIcons.Freeze, enabled = sel != null && draft.clips.size < 12, hasSubpage = false, tab = EditorInspectorTab.TRANSFORM_MOTION) {
                                    handleFreezeFrame()
                                }
                            )
                        }
                        add(
                            LandscapeToolItem("stickers", trSync(isArabic, "ملصقات", "Stickers"), VmIcons.Sticker, active = draft.panel == EditorPanel.STICKERS && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.STICKERS)
                            }
                        )
                        add(
                            LandscapeToolItem("text", trSync(isArabic, "نص", "Text"), VmIcons.Text, active = draft.panel == EditorPanel.TEXT && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.TEXT)
                            }
                        )
                        add(
                            LandscapeToolItem("drawing", trSync(isArabic, "رسم", "Drawing"), VmIcons.Brush, active = draft.panel == EditorPanel.DRAWING && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.COLOR_FX) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.DRAWING)
                            }
                        )

                        // Bottom management actions (exact KineMaster end-of-list order)
                        add(
                            LandscapeToolItem("save_frame", trSync(isArabic, "حفظ المقطع", "Save Frame"), VmIcons.Save, enabled = sel != null, hasSubpage = false, tab = EditorInspectorTab.MANAGE_FILE) {
                                captureCurrentFrameToGallery()
                            }
                        )
                        add(
                            LandscapeToolItem("duplicate", trSync(isArabic, "تكرار الفيديو", "Duplicate"), VmIcons.Copy, enabled = sel != null && draft.clips.size < 12, hasSubpage = false, tab = EditorInspectorTab.MANAGE_FILE) {
                                handleDuplicateClip()
                            }
                        )
                        add(
                            LandscapeToolItem("dup_as_layer", trSync(isArabic, "تكرار كطبقة", "Duplicate as Layer"), VmIcons.Layers, enabled = sel != null, hasSubpage = false, tab = EditorInspectorTab.MANAGE_FILE) {
                                duplicateClipAsLayer()
                            }
                        )
                        add(
                            LandscapeToolItem("clip_info", trSync(isArabic, "معلومات", "Info"), VmIcons.Info, enabled = sel != null, active = draft.panel == EditorPanel.CLIP_INFO && landscapeClipSubTool == null && !landscapeShowToolGrid, tab = EditorInspectorTab.MANAGE_FILE) {
                                landscapeClipSubTool = null
                                openPanelDetail(EditorPanel.CLIP_INFO)
                            }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.zIndex(3f)) {
                        landscapeSideRailBlock()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(landscapeContentInsets)
                    ) {
                        if (exportJobs.isNotEmpty()) {
                            Box(modifier = Modifier.padding(horizontal = VmSpacing.xs).zIndex(3f)) {
                                ExportStatusBanner(
                                    jobs = exportJobs,
                                    onClick = { showExportSheet = true },
                                    onCancelActive = { ExportManager.cancelActive(context) }
                                )
                            }
                        }
                        val sidePaneContent: @Composable () -> Unit = {
                            val currentMode = selectionMode
                            val selLayer = (currentMode as? EditorSelectionMode.Layer)?.let { m ->
                                draft.layers.firstOrNull { it.id == m.layerId }
                            }
                            when {
                                currentMode is EditorSelectionMode.Layer && selLayer != null -> {
                                    // Render the unified dark layer/FX panel directly without double-wrapping header
                                    contextPanelBlock(false)
                                }
                                currentMode is EditorSelectionMode.AudioTrack &&
                                    draft.effectiveAudioTracks.any { it.id == currentMode.trackId } -> {
                                    // Render the unified dark audio track panel directly without double-wrapping header
                                    contextPanelBlock(false)
                                }
                                currentMode is EditorSelectionMode.MainClip && sel != null -> {
                                    val inspectorTitle = when {
                                        landscapeShowToolGrid -> sel.name.substringBeforeLast('.').take(18).ifBlank { tr("أدوات المقطع", "Clip Tools") }
                                        landscapeClipSubTool == "trim_split" -> tr("قص / تقسيم", "Trim / Split")
                                        landscapeClipSubTool == "speed" -> tr("سرعه", "Speed")
                                        landscapeClipSubTool == "curve" -> tr("المنحنى", "Curve")
                                        landscapeClipSubTool == "pan_zoom" -> tr("تحريك وزوم", "Pan & Zoom")
                                        else -> draft.panel.localizedLabel(isArabic)
                                    }
                                    EditorLandscapeInspector(
                                        title = inspectorTitle,
                                        showToolGrid = landscapeShowToolGrid,
                                        tools = landscapeClipTools,
                                        quickActions = landscapeQuickActions,
                                        onDelete = { handleRemoveClip() },
                                        onBack = {
                                            landscapeClipSubTool = null
                                            landscapeShowToolGrid = true
                                            landscapeInlineTrimOpen = false
                                            deselectToHub()
                                        },
                                        onToggleGrid = {
                                            landscapeClipSubTool = null
                                            landscapeShowToolGrid = true
                                        }
                                    ) {
                                        when (landscapeClipSubTool) {
                                            "trim_split" -> com.videomix.android.ui.screens.editor.TrimSplitPanelContent(
                                                canTrimLeft = trimClipLeftOfPlayhead(sel, positionMs) != null,
                                                canTrimRight = trimClipRightOfPlayhead(sel, positionMs) != null,
                                                canSplit = sel.selectedDurationMs >= 500L && draft.clips.size < 12,
                                                onTrimLeft = handleTrimLeftClip,
                                                onTrimRight = handleTrimRightClip,
                                                onSplit = handleSplitClip,
                                                showFreezeFrame = true,
                                                canFreezeFrame = !sel.isStillImage && draft.clips.size < 12,
                                                onFreezeFrame = handleFreezeFrame
                                            )
                                            "speed" -> com.videomix.android.ui.screens.editor.SpeedControlSection(
                                                clip = sel,
                                                onUpdateClip = { next -> updateSelectedClip { next } }
                                            )
                                            "curve" -> com.videomix.android.ui.screens.editor.SpeedCurveGridSection(
                                                clip = sel,
                                                onUpdateClip = { next -> updateSelectedClip { next } }
                                            )
                                            "pan_zoom" -> com.videomix.android.ui.screens.editor.PanZoomPanelContent(
                                                clip = sel,
                                                onUpdateClip = { next -> updateSelectedClip { next } }
                                            )
                                            else -> contextPanelBlock(false)
                                        }
                                    }
                                }
                                else -> {
                                    contextPanelBlock(true)
                                }
                            }
                        }

                        val exportAndPlayRail: @Composable (Boolean) -> Unit = { spaceBetween ->
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(52.dp)
                                    .padding(end = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = if (spaceBetween) {
                                    Arrangement.SpaceBetween
                                } else {
                                    Arrangement.spacedBy(VmSpacing.xxs, Alignment.Top)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(VmRadius.sm))
                                        .clickable(
                                            enabled = draft.clips.isNotEmpty() && !exporting && !previewBusy,
                                            onClick = startExport
                                        )
                                        .testTag("landscape_export_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(VmRadius.sm))
                                            .background(
                                                if (draft.clips.isNotEmpty() && !exporting && !previewBusy) VideoMixTheme.colors.heroStart
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = VmIcons.Upload,
                                            contentDescription = tr("تصدير الفيديو", "Export video"),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                FilledTonalIconButton(
                                    onClick = { if (player.isPlaying) player.pause() else player.play() },
                                    enabled = draft.selectedClip != null,
                                    modifier = Modifier.testTag("landscape_play_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                                        contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play")
                                    )
                                }
                            }
                        }

                        if (isExpandedPreview) {
                            BackHandler { isExpandedPreview = false }
                            val expandedRightWidth = (landscapeAvailableWidth * 0.44f).coerceIn(270.dp, 380.dp)
                            val expandedTimelineMaxH = (landscapeAvailableHeight * if (isTimelineExpanded) 0.44f else 0.30f).coerceIn(104.dp, 220.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xxs),
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clipToBounds()
                                        .zIndex(0f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    previewCardBlock(landscapeAvailableHeight, true, false, true)
                                }
                                Column(
                                    modifier = Modifier
                                        .width(expandedRightWidth)
                                        .fillMaxHeight()
                                        .zIndex(2f),
                                    verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clipToBounds()
                                                .zIndex(2f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            sidePaneContent()
                                        }
                                        Box(modifier = Modifier.zIndex(3f)) {
                                            exportAndPlayRail(true)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clipToBounds()
                                            .zIndex(3f)
                                    ) {
                                        timelineBlock(expandedTimelineMaxH)
                                    }
                                }
                            }
                        } else {
                            // NORMAL LANDSCAPE (exact KineMaster spatial order regardless of RTL/LTR language):
                            // Export/Play rail on the LEFT (next to Undo/Redo rail), Video Preview CENTER,
                            // Vertical KineMaster Tool Inspector Panel on the RIGHT, Resizable Timeline at the BOTTOM.
                            val appLayoutDirection = LocalLayoutDirection.current
                            val defaultTimelineFraction = if (isTimelineExpanded) 0.48f else 0.34f
                            val effectiveTimelineFraction = (landscapeTimelineFractionOverride ?: defaultTimelineFraction)
                                .coerceIn(0.22f, 0.54f)
                            val normalTimelineMaxH = (landscapeAvailableHeight * effectiveTimelineFraction).coerceIn(112.dp, 300.dp)
                            val landscapeDensity = LocalDensity.current
                            val landscapeHeightPx = with(landscapeDensity) { landscapeAvailableHeight.toPx() }.coerceAtLeast(1f)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xxs),
                                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.zIndex(3f)) {
                                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                                            exportAndPlayRail(true)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clipToBounds()
                                            .zIndex(0f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                                            previewCardBlock(landscapeStageHeight, false, false, true)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(sidePaneWidth)
                                            .fillMaxHeight()
                                            .padding(start = 2.dp)
                                            .clipToBounds()
                                            .zIndex(2f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                                            sidePaneContent()
                                        }
                                    }
                                }
                            }
                            VmWorkspaceResizeHandle(
                                onDragDeltaPx = { deltaPx ->
                                    val deltaFrac = -deltaPx / landscapeHeightPx
                                    landscapeTimelineFractionOverride = (effectiveTimelineFraction + deltaFrac).coerceIn(0.22f, 0.54f)
                                },
                                onReset = { landscapeTimelineFractionOverride = null },
                                tag = "landscape_timeline_resize_handle"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clipToBounds()
                                    .zIndex(3f)
                                    .padding(horizontal = VmSpacing.xs, vertical = 2.dp)
                            ) {
                                timelineBlock(normalTimelineMaxH)
                            }
                        }
                    }
                }
            } else {
                // PORTRAIT: Flexible weighted Column isolating preview (z0), transport (z3), scrollable timeline (z2), and dark detail panel (z2)
                val shouldShowPortraitDetail = selectionMode is EditorSelectionMode.Layer ||
                    selectionMode is EditorSelectionMode.AudioTrack ||
                    (selectionMode is EditorSelectionMode.MainClip && portraitShowPanelDetail)
                val portraitAvailableHeight = maxHeight
                val isTallCanvas = draft.canvasRatio == CanvasRatio.PORTRAIT ||
                    draft.canvasRatio == CanvasRatio.PORTRAIT_THREE_FOUR ||
                    draft.canvasRatio == CanvasRatio.PORTRAIT_FOUR_FIVE ||
                    (draft.canvasRatio == CanvasRatio.ORIGINAL && (draft.selectedClip?.let { it.height > it.width } == true))
                val portraitTimelineMaxH = when {
                    shouldShowPortraitDetail -> (portraitAvailableHeight * 0.26f).coerceIn(144.dp, 200.dp)
                    isTimelineExpanded -> (portraitAvailableHeight * 0.50f).coerceIn(220.dp, 420.dp)
                    else -> (portraitAvailableHeight * 0.36f).coerceIn(148.dp, 280.dp)
                }
                val defaultPreviewWeight = when {
                    shouldShowPortraitDetail -> 0.34f
                    isTimelineExpanded -> 0.38f
                    isTallCanvas -> 0.56f
                    else -> 0.46f
                }
                val maxPreviewWeight = if (shouldShowPortraitDetail) 0.48f else 0.68f
                val previewWeight = (portraitPreviewFractionOverride ?: defaultPreviewWeight)
                    .coerceIn(0.24f, maxPreviewWeight)
                val portraitDensity = LocalDensity.current
                val portraitHeightPx = with(portraitDensity) { portraitAvailableHeight.toPx() }.coerceAtLeast(1f)

                VmCenteredContainer(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = VmSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(modifier = Modifier.zIndex(3f)) {
                            topBarBlock()
                        }
                        if (exportJobs.isNotEmpty()) {
                            Box(modifier = Modifier.zIndex(3f)) {
                                ExportStatusBanner(
                                    jobs = exportJobs,
                                    onClick = { showExportSheet = true },
                                    onCancelActive = { ExportManager.cancelActive(context) }
                                )
                            }
                        }
                        // Preview Stage strictly clipped & behind toolbars/panels
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(previewWeight)
                                .heightIn(min = 148.dp)
                                .clipToBounds()
                                .zIndex(0f),
                            contentAlignment = Alignment.Center
                        ) {
                            previewCardBlock(portraitAvailableHeight * previewWeight, false, false, true)
                        }
                        // Tactile drag handle to resize preview area and timeline freely (double-tap resets)
                        VmWorkspaceResizeHandle(
                            onDragDeltaPx = { deltaPx ->
                                val deltaFrac = deltaPx / portraitHeightPx
                                portraitPreviewFractionOverride = (previewWeight + deltaFrac).coerceIn(0.24f, maxPreviewWeight)
                            },
                            onReset = { portraitPreviewFractionOverride = null },
                            tag = "portrait_workspace_resize_handle"
                        )
                        // Slim Portrait transport bar directly above timeline
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(3f)
                                .padding(horizontal = VmSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { isTimelineExpanded = !isTimelineExpanded },
                                modifier = Modifier.testTag("portrait_timeline_expand")
                            ) {
                                Icon(
                                    imageVector = if (isTimelineExpanded) VmIcons.CollapseTimeline else VmIcons.ExpandTimeline,
                                    contentDescription = tr("توسيع المسار", "Expand timeline")
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        player.pause()
                                        seekToTimelineMs(0L)
                                    },
                                    enabled = draft.selectedClip != null
                                ) {
                                    Icon(VmIcons.StepBack, contentDescription = tr("البداية", "Previous"))
                                }
                                IconButton(
                                    onClick = { if (player.isPlaying) player.pause() else player.play() },
                                    enabled = draft.selectedClip != null,
                                    modifier = Modifier.testTag("portrait_play_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                                        contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play"),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        player.pause()
                                        seekToTimelineMs(draft.outputDurationMs)
                                    },
                                    enabled = draft.selectedClip != null
                                ) {
                                    Icon(VmIcons.StepForward, contentDescription = tr("النهاية", "Next"))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = handleUndo,
                                    enabled = undoStack.isNotEmpty() && !exporting && !previewBusy
                                ) {
                                    Icon(VmIcons.Undo, contentDescription = tr("تراجع", "Undo"))
                                }
                                IconButton(
                                    onClick = handleRedo,
                                    enabled = redoStack.isNotEmpty() && !exporting && !previewBusy
                                ) {
                                    Icon(VmIcons.Redo, contentDescription = tr("إعادة", "Redo"))
                                }
                            }
                        }
                        // Bounded vertically-scrollable multi-track Timeline (isolated from preview & detail panel)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (shouldShowPortraitDetail) {
                                        Modifier.heightIn(min = 136.dp, max = portraitTimelineMaxH)
                                    } else {
                                        Modifier.weight(1f - previewWeight).clipToBounds()
                                    }
                                )
                                .clipToBounds()
                                .zIndex(2f)
                        ) {
                            timelineBlock(portraitTimelineMaxH)
                        }
                        // Independent scrollable detail/layer inspector panel
                        if (shouldShowPortraitDetail) {
                            val isLayerMode = selectionMode is EditorSelectionMode.Layer ||
                                selectionMode is EditorSelectionMode.AudioTrack
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight((1f - previewWeight).coerceAtLeast(0.32f))
                                    .heightIn(min = 160.dp)
                                    .clipToBounds()
                                    .zIndex(2f)
                                    .then(
                                        if (isLayerMode) Modifier
                                        else Modifier.verticalScroll(rememberScrollState())
                                    )
                                    .padding(bottom = VmSpacing.xxs)
                            ) {
                                contextPanelBlock(false)
                            }
                        }
                    }
                }
            }
        }
    }

    // In-window 3-dot overflow menu (never spawns a separate Popup window -> zero system bar shifts!)
    AnimatedVisibility(
        visible = showOptionsMenu,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        BackHandler { showOptionsMenu = false }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showOptionsMenu = false }
        ) {
            Surface(
                modifier = Modifier
                    .align(if (useLandscape) Alignment.TopStart else Alignment.TopEnd)
                    .windowInsetsPadding(
                        if (useLandscape) {
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Start)
                        } else {
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.End)
                        }
                    )
                    .padding(
                        top = if (useLandscape) 12.dp else 54.dp,
                        start = if (useLandscape) 54.dp else 0.dp,
                        end = if (useLandscape) 0.dp else VmSpacing.sm,
                        bottom = 0.dp
                    )
                    .width(210.dp)
                    .testTag("editor_in_window_overflow_menu"),
                shape = RoundedCornerShape(VmRadius.lg),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp
            ) {
                Column(modifier = Modifier.padding(vertical = VmSpacing.xxs)) {
                    listOf(
                        Triple(VmIcons.Save, tr("حفظ المشروع", "Save project")) {
                            showOptionsMenu = false
                            if (draft.clips.isNotEmpty()) showSaveDialog = true
                        },
                        Triple(VmIcons.Add, tr("مشروع جديد", "New project")) {
                            showOptionsMenu = false
                            showNewProjectSheet = true
                        },
                        Triple(VmIcons.History, tr("مسودات محفوظة", "Saved drafts")) {
                            showOptionsMenu = false
                            val list = prefs.loadDraftHistory()
                            if (list.isEmpty()) notify(trSync(isArabic, "لا توجد مسودات محفوظة.", "No saved drafts found."))
                            else showHistoryDialog = list
                        },
                        Triple(VmIcons.Settings, tr("الإعدادات", "Settings")) {
                            showOptionsMenu = false
                            showProjectSettingsDialog = true
                        },
                        Triple(VmIcons.Back, tr("خروج من المحرر", "Exit editor")) {
                            showOptionsMenu = false
                            if (!exporting && !previewBusy) onBack()
                        }
                    ).forEach { (icon, label, action) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = action)
                                .padding(horizontal = VmSpacing.md, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    // In-window Expanded Fullscreen Preview Overlay (Portrait mode only; Landscape expands vertically inline)
    val isPortraitEditor = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE &&
        !(with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >
            with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } &&
            with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp)
    AnimatedVisibility(
        visible = isExpandedPreview && isPortraitEditor,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        BackHandler { isExpandedPreview = false }
        val safeBottomInsets = WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("expanded_preview_overlay")
        ) {
            val fullStageH = (maxHeight - 108.dp).coerceAtLeast(220.dp)
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    previewCardBlock(fullStageH, true, false, true)
                }
                Surface(
                    color = Color(0xFF111318),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(safeBottomInsets)
                            .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                            Icon(
                                imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                                contentDescription = if (isPlaying) tr("إيقاف", "Pause") else tr("تشغيل", "Play"),
                                tint = Color.White
                            )
                        }
                        Text(
                            text = formatDuration(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Slider(
                            value = positionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                            onValueChange = { target ->
                                val ms = target.toLong().coerceIn(0L, durationMs.coerceAtLeast(0L))
                                positionMs = ms
                                player.seekTo(ms)
                            },
                            valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        IconButton(
                            onClick = { isExpandedPreview = false },
                            modifier = Modifier.testTag("expanded_preview_collapse_button")
                        ) {
                            Icon(
                                imageVector = VmIcons.CollapsePreview,
                                contentDescription = tr("تصغير المعاينة", "Collapse preview"),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // In-window full-screen Editor & Project Settings screen
    AnimatedVisibility(
        visible = showProjectSettingsDialog,
        enter = fadeIn() + slideInVertically { it / 8 },
        exit = fadeOut() + slideOutVertically { it / 8 }
    ) {
        EditorSettingsOverlay(
            editorSettings = editorSettings,
            draft = draft,
            onUpdateSettings = { updated ->
                val orientationChanged = updated.orientationMode != editorSettings.orientationMode
                editorSettings = updated
                prefs.saveEditorSettings(updated)
                if (orientationChanged) {
                    onOrientationModeChanged(updated.orientationMode)
                }
            },
            onChangeImageDisplayMode = { mode ->
                commitDraft(draft.copy(imageDisplayMode = mode), true)
            },
            onChangeCanvasRatio = { ratio ->
                commitDraft(draft.copy(canvasRatio = ratio), true)
            },
            onChangeFps = { fps ->
                commitDraft(draft.copy(fps = fps), true)
            },
            onToggleFlipScreen = handleToggleFlipScreen,
            onDismiss = { showProjectSettingsDialog = false }
        )
    }

    // In-window "Choose Audio" screen (never resets editor state or triggers external picker directly)
    AnimatedVisibility(
        visible = audioPickMode != null,
        enter = fadeIn() + slideInVertically { it / 8 },
        exit = fadeOut() + slideOutVertically { it / 8 }
    ) {
        val currentMode = audioPickMode ?: AudioPickMode.ADD
        val targetName = audioReplaceTargetId?.let { targetId ->
            draft.effectiveAudioTracks.firstOrNull { it.id == targetId }?.name
        }
        ChooseAudioOverlay(
            mode = currentMode,
            targetLabel = targetName,
            libraryTracks = savedAudioLibrary,
            projectTracks = draft.effectiveAudioTracks,
            isRecording = isRecordingVoiceover,
            recordingElapsedMs = voiceoverElapsedMs,
            onSelectAudio = { entry -> applyPickedAudio(entry, currentMode, audioReplaceTargetId) },
            onBrowseFolders = { musicPicker.launch(arrayOf("audio/*")) },
            onToggleRecord = toggleVoiceoverRecording,
            onDismiss = {
                audioPickMode = null
                audioReplaceTargetId = null
            }
        )
    }
    } // end root Box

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
                mediaGalleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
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

    if (showAddLayerSheet) {
        EditorAddLayerSheet(
            canDuplicateClipAsLayer = draft.selectedClip != null,
            onDismiss = { showAddLayerSheet = false },
            onAddTextLayer = { addNewLayer(LayerType.TEXT) },
            onAddLineLayer = { addNewLayer(LayerType.LINE) },
            onAddImageLayer = {
                layerImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onAddVideoLayer = {
                layerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onAddEffectLayer = { addNewLayer(LayerType.EFFECT) },
            onAddDrawingLayer = { addNewLayer(LayerType.DRAWING) },
            onAddStickerLayer = { addNewLayer(LayerType.STICKER) },
            onAddAudioTrack = {
                audioReplaceTargetId = null
                audioPickMode = AudioPickMode.ADD
            },
            onDuplicateAsLayer = duplicateClipAsLayer
        )
    }

    if (showFontLibrarySheet) {
        val targetLayer = fontLibraryTargetLayerId?.let { id -> draft.layers.firstOrNull { it.id == id } }
        val activeRef = targetLayer?.fontRef
            ?: draft.overlayFontRef
            ?: FontManager.refForLegacy(draft.overlayFont)
        val previewSample = targetLayer?.text?.takeIf { it.isNotBlank() }
            ?: draft.overlayText.takeIf { it.isNotBlank() }
            ?: ""
        EditorFontLibrarySheet(
            selectedFontRef = activeRef,
            sampleText = previewSample,
            importedFonts = importedFonts,
            onSelectFont = { chosenRef ->
                if (targetLayer != null) {
                    val nextLayers = draft.layers.map {
                        if (it.id == targetLayer.id) it.copy(fontRef = chosenRef) else it
                    }
                    commitDraft(draft.copy(layers = nextLayers), true)
                } else {
                    commitDraft(draft.copy(overlayFontRef = chosenRef), true)
                }
            },
            onImportFontClick = {
                fontImportLauncher.launch(
                    arrayOf(
                        "font/ttf",
                        "font/otf",
                        "application/x-font-ttf",
                        "application/x-font-opentype",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            },
            onRenameImportedFont = { rec, newName ->
                val updated = importedFonts.map { if (it.id == rec.id) it.copy(displayName = newName) else it }
                importedFonts = updated
                prefs.saveImportedFonts(updated)
                notify(trSync(isArabic, "تمت إعادة تسمية الخط.", "Font renamed."))
            },
            onDeleteImportedFont = { rec ->
                FontManager.deleteImportedFont(context, rec)
                val updated = importedFonts.filterNot { it.id == rec.id }
                importedFonts = updated
                prefs.saveImportedFonts(updated)
                notify(trSync(isArabic, "تم حذف الخط المحلي.", "Imported font removed."))
            },
            onDismiss = { showFontLibrarySheet = false }
        )
    }

}
