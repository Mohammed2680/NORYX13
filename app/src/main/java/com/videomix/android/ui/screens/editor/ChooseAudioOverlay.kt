package com.videomix.android.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.videomix.android.data.DeviceAudioRepository
import com.videomix.android.data.DeviceAudioTrack
import com.videomix.android.domain.AudioPickMode
import com.videomix.android.domain.AudioTrackItem
import com.videomix.android.domain.SavedAudioEntry
import com.videomix.android.domain.formatDuration
import com.videomix.android.ui.designsystem.VmButton
import com.videomix.android.ui.designsystem.VmButtonVariant
import com.videomix.android.ui.designsystem.VmIcons
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSpacing
import com.videomix.android.ui.designsystem.VmStatusBanner
import com.videomix.android.ui.designsystem.VmStatusTone
import com.videomix.android.ui.l10n.tr
import com.videomix.android.ui.theme.VideoMixTheme

internal data class ChooseAudioItem(
    val entry: SavedAudioEntry,
    val formatLabel: String,
    val artist: String?,
    val inCurrentProject: Boolean
)

internal fun buildCombinedAudioItems(
    projectTracks: List<AudioTrackItem>,
    libraryTracks: List<SavedAudioEntry>,
    deviceTracks: List<DeviceAudioTrack>
): List<ChooseAudioItem> {
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<ChooseAudioItem>()

    projectTracks.forEach { track ->
        if (seen.add(track.uriString)) {
            val entry = SavedAudioEntry(
                uriString = track.uriString,
                name = DeviceAudioRepository.cleanDisplayTitle(track.name),
                durationMs = track.durationMs,
                isVoiceover = track.isVoiceover
            )
            result += ChooseAudioItem(
                entry = entry,
                formatLabel = DeviceAudioRepository.resolveAudioFormatLabel(
                    displayName = track.name,
                    uriString = track.uriString
                ),
                artist = null,
                inCurrentProject = true
            )
        }
    }

    libraryTracks.forEach { saved ->
        if (seen.add(saved.uriString)) {
            val cleanEntry = saved.copy(
                name = DeviceAudioRepository.cleanDisplayTitle(saved.name)
            )
            result += ChooseAudioItem(
                entry = cleanEntry,
                formatLabel = DeviceAudioRepository.resolveAudioFormatLabel(
                    displayName = saved.name,
                    uriString = saved.uriString
                ),
                artist = null,
                inCurrentProject = false
            )
        }
    }

    deviceTracks.forEach { device ->
        if (seen.add(device.entry.uriString)) {
            result += ChooseAudioItem(
                entry = device.entry,
                formatLabel = device.formatLabel,
                artist = device.artist,
                inCurrentProject = false
            )
        }
    }

    return result
}

/**
 * Full-screen in-window "Choose Audio" selector matching the dark studio layout:
 * - Clean header with Back arrow, title, and compact mode/target subtitle (no duplicate folder icon).
 * - Single control bar with Search field, one Folder button, and one Record button.
 * - Direct playable device audio list queried via MediaStore (MP3, M4A, AAC, WAV, OGG, etc.),
 *   merged with project & saved library tracks.
 * - Keeps the editor composition mounted so returning never resets timeline or clip state.
 */
@Composable
fun ChooseAudioOverlay(
    mode: AudioPickMode,
    targetLabel: String? = null,
    libraryTracks: List<SavedAudioEntry>,
    projectTracks: List<AudioTrackItem> = emptyList(),
    isRecording: Boolean = false,
    recordingElapsedMs: Long = 0L,
    showRecordAction: Boolean = true,
    onSelectAudio: (SavedAudioEntry) -> Unit,
    onBrowseFolders: () -> Unit,
    onToggleRecord: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vmColors = VideoMixTheme.colors

    var searchQuery by remember { mutableStateOf("") }
    var previewingUri by remember { mutableStateOf<String?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    val requiredPermission = remember { DeviceAudioRepository.requiredAudioPermission() }
    var hasAudioPermission by remember {
        mutableStateOf(DeviceAudioRepository.hasAudioPermission(context))
    }
    var deviceTracks by remember { mutableStateOf<List<DeviceAudioTrack>>(emptyList()) }
    var isLoadingDeviceAudio by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted || DeviceAudioRepository.hasAudioPermission(context)
        refreshTrigger += 1
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAudioPermission = DeviceAudioRepository.hasAudioPermission(context)
                refreshTrigger += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasAudioPermission, refreshTrigger) {
        if (hasAudioPermission) {
            isLoadingDeviceAudio = deviceTracks.isEmpty()
            deviceTracks = DeviceAudioRepository.queryDeviceAudioTracks(context)
            isLoadingDeviceAudio = false
        } else {
            deviceTracks = emptyList()
            isLoadingDeviceAudio = false
        }
    }

    val previewPlayer = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(previewPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPreviewPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isPreviewPlaying = false
                    previewingUri = null
                }
            }
        }
        previewPlayer.addListener(listener)
        onDispose {
            previewPlayer.removeListener(listener)
            previewPlayer.release()
        }
    }

    val stopPreview: () -> Unit = {
        runCatching { previewPlayer.stop() }
        previewingUri = null
        isPreviewPlaying = false
    }

    val dismissSafely: () -> Unit = {
        stopPreview()
        onDismiss()
    }

    val togglePreview: (String) -> Unit = { uriString ->
        if (previewingUri == uriString) {
            if (previewPlayer.isPlaying) {
                previewPlayer.pause()
            } else {
                previewPlayer.play()
            }
        } else {
            runCatching {
                previewPlayer.stop()
                previewPlayer.setMediaItem(MediaItem.fromUri(uriString.toUri()))
                previewPlayer.prepare()
                previewPlayer.play()
                previewingUri = uriString
            }.onFailure {
                previewingUri = null
                isPreviewPlaying = false
            }
        }
    }

    BackHandler(onBack = dismissSafely)

    val combinedItems = remember(projectTracks, libraryTracks, deviceTracks) {
        buildCombinedAudioItems(
            projectTracks = projectTracks,
            libraryTracks = libraryTracks,
            deviceTracks = deviceTracks
        )
    }

    val filteredItems = remember(combinedItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) combinedItems
        else combinedItems.filter {
            it.entry.name.contains(q, ignoreCase = true) ||
                it.formatLabel.contains(q, ignoreCase = true) ||
                (it.artist?.contains(q, ignoreCase = true) == true)
        }
    }

    val modeTitle = when (mode) {
        AudioPickMode.ADD -> tr("إضافة صوت", "Add Audio")
        AudioPickMode.REPLACE -> tr("استبدال الصوت", "Replace Audio")
        AudioPickMode.CHANGE -> tr("تغيير الصوت", "Change Audio")
    }

    val actionGradient = remember(vmColors.trimRail, vmColors.accentPrimary) {
        Brush.linearGradient(
            colors = listOf(vmColors.trimRail, vmColors.accentPrimary)
        )
    }

    val topInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val bottomInsets = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("choose_audio_overlay"),
        color = DarkInspectorPalette.Bg,
        contentColor = DarkInspectorPalette.TextPrimary
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean header: Back arrow, title, and compact context subtitle (no duplicate folder button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkInspectorPalette.Bg)
                    .windowInsetsPadding(topInsets)
                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = dismissSafely,
                    modifier = Modifier.testTag("choose_audio_close_button")
                ) {
                    Icon(
                        imageVector = VmIcons.Back,
                        contentDescription = tr("رجوع", "Back"),
                        tint = DarkInspectorPalette.TextPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = VmSpacing.xs),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = tr("اختر الصوت", "Choose Audio"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DarkInspectorPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!targetLabel.isNullOrBlank()) "$modeTitle · $targetLabel" else modeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkInspectorPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = DarkInspectorPalette.Divider)

            // Single control row: Search bar + one Folder button + one Record button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VmSpacing.md, vertical = VmSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                AudioBrowserControlRow(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    actionGradient = actionGradient,
                    showRecordAction = showRecordAction,
                    isRecording = isRecording,
                    onBrowseFolders = {
                        stopPreview()
                        onBrowseFolders()
                    },
                    onToggleRecord = {
                        stopPreview()
                        onToggleRecord()
                    }
                )

                if (isRecording) {
                    VmStatusBanner(
                        tone = VmStatusTone.Error,
                        icon = VmIcons.Mic,
                        text = tr(
                            "جارٍ تسجيل الصوت… ${formatDuration(recordingElapsedMs)} — اضغط إيقاف لتطبيقه مباشرة.",
                            "Recording audio… ${formatDuration(recordingElapsedMs)} — tap Stop to apply."
                        )
                    )
                } else if (!hasAudioPermission && combinedItems.isNotEmpty()) {
                    // Non-blocking prompt when project/saved tracks show but device audio permission isn't granted
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VmRadius.md))
                            .background(DarkInspectorPalette.Surface)
                            .border(1.dp, DarkInspectorPalette.Divider, RoundedCornerShape(VmRadius.md))
                            .padding(horizontal = VmSpacing.sm, vertical = VmSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                    ) {
                        Icon(
                            imageVector = VmIcons.Info,
                            contentDescription = null,
                            tint = DarkInspectorPalette.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(
                                "اسمح بالوصول لعرض ملفات الصوت في جهازك",
                                "Allow audio access to list device tracks"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkInspectorPalette.TextSecondary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        VmButton(
                            label = tr("سماح", "Allow"),
                            variant = VmButtonVariant.Tonal,
                            compact = true,
                            onClick = { audioPermissionLauncher.launch(requiredPermission) }
                        )
                    }
                }
            }

            // Direct playable audio list
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(bottomInsets),
                contentPadding = PaddingValues(
                    horizontal = VmSpacing.sm,
                    vertical = VmSpacing.xs
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isLoadingDeviceAudio && combinedItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = VmSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = DarkInspectorPalette.Accent,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = tr("جارٍ تحميل ملفات الصوت…", "Loading device audio…"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkInspectorPalette.TextSecondary
                                )
                            }
                        }
                    }
                } else if (filteredItems.isEmpty()) {
                    item {
                        EmptyAudioLibraryCard(
                            isSearching = searchQuery.isNotBlank(),
                            needsPermission = !hasAudioPermission,
                            showRecordAction = showRecordAction,
                            isRecording = isRecording,
                            onRequestPermission = { audioPermissionLauncher.launch(requiredPermission) },
                            onBrowseFolders = {
                                stopPreview()
                                onBrowseFolders()
                            },
                            onToggleRecord = {
                                stopPreview()
                                onToggleRecord()
                            }
                        )
                    }
                } else {
                    items(
                        items = filteredItems,
                        key = { it.entry.uriString }
                    ) { item ->
                        AudioTrackRow(
                            item = item,
                            isActive = previewingUri == item.entry.uriString,
                            isPlaying = previewingUri == item.entry.uriString && isPreviewPlaying,
                            onSelect = {
                                stopPreview()
                                onSelectAudio(item.entry)
                            },
                            onTogglePreview = { togglePreview(item.entry.uriString) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AudioBrowserControlRow(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    actionGradient: Brush,
    showRecordAction: Boolean,
    isRecording: Boolean,
    onBrowseFolders: () -> Unit,
    onToggleRecord: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = VideoMixTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Compact rounded search pill matching the reference screenshot
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(DarkInspectorPalette.Surface)
                .border(
                    width = 1.dp,
                    color = DarkInspectorPalette.Divider,
                    shape = RoundedCornerShape(VmRadius.md)
                )
                .padding(horizontal = VmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            Icon(
                imageVector = VmIcons.Search,
                contentDescription = null,
                tint = DarkInspectorPalette.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = tr("بحث في المسارات...", "Search tracks..."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkInspectorPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = DarkInspectorPalette.TextPrimary
                    ),
                    cursorBrush = SolidColor(DarkInspectorPalette.Accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("choose_audio_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = VmIcons.Close,
                        contentDescription = tr("مسح البحث", "Clear search"),
                        tint = DarkInspectorPalette.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Single Folder Picker trigger (gradient rounded square)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(actionGradient)
                .clickable(
                    role = Role.Button,
                    onClick = onBrowseFolders
                )
                .testTag("choose_audio_folder_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = VmIcons.CreateNewFolder,
                contentDescription = tr("تصفح المجلدات", "Browse folders"),
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Single Record Audio trigger (gradient rounded square, red Stop while recording)
        if (showRecordAction) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(VmRadius.md))
                    .then(
                        if (isRecording) {
                            Modifier.background(MaterialTheme.colorScheme.error)
                        } else {
                            Modifier.background(actionGradient)
                        }
                    )
                    .clickable(
                        role = Role.Button,
                        onClick = onToggleRecord
                    )
                    .testTag("choose_audio_record_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording) VmIcons.Stop else VmIcons.Mic,
                    contentDescription = if (isRecording) {
                        tr("إيقاف التسجيل", "Stop recording")
                    } else {
                        tr("تسجيل صوت", "Record audio")
                    },
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
internal fun AudioTrackRow(
    item: ChooseAudioItem,
    isActive: Boolean,
    isPlaying: Boolean,
    isSelected: Boolean = false,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    val entry = item.entry
    val inProjectLabel = tr("في المشروع", "In project")
    val metaParts = remember(item, inProjectLabel) {
        buildList {
            add(item.formatLabel)
            if (entry.durationMs > 0L) add(formatDuration(entry.durationMs))
            item.artist?.let { add(it) }
            if (item.inCurrentProject) add(inProjectLabel)
        }
    }
    val metaText = metaParts.joinToString(" · ")
    val highlighted = isActive || isSelected

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VmRadius.md))
            .background(
                when {
                    isSelected -> DarkInspectorPalette.AccentSoft
                    isActive -> DarkInspectorPalette.SurfaceRaised
                    else -> DarkInspectorPalette.Surface
                }
            )
            .border(
                width = if (highlighted) 1.2.dp else 0.6.dp,
                color = if (highlighted) DarkInspectorPalette.Accent.copy(alpha = 0.7f) else DarkInspectorPalette.DividerSubtle,
                shape = RoundedCornerShape(VmRadius.md)
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs)
            .testTag("choose_audio_item"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
    ) {
        // Audio badge icon (rounded square, matching dark studio)
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(VmRadius.md))
                .background(
                    if (highlighted) DarkInspectorPalette.AccentSoft
                    else DarkInspectorPalette.SurfaceRaised
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) VmIcons.Check else if (entry.isVoiceover) VmIcons.Mic else VmIcons.MusicNote,
                contentDescription = null,
                tint = if (highlighted) DarkInspectorPalette.Accent
                else DarkInspectorPalette.TextPrimary,
                modifier = Modifier.size(21.dp)
            )
        }

        // Title + format/duration metadata
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DarkInspectorPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaText,
                style = MaterialTheme.typography.labelSmall,
                color = DarkInspectorPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Outlined circular preview Play/Pause button (48dp touch target)
        IconButton(
            onClick = onTogglePreview,
            modifier = Modifier.testTag("choose_audio_preview_button")
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPlaying) DarkInspectorPalette.Accent
                        else Color.Transparent
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isActive) DarkInspectorPalette.Accent
                        else DarkInspectorPalette.TextSecondary.copy(alpha = 0.7f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) VmIcons.Pause else VmIcons.Play,
                    contentDescription = if (isPlaying) {
                        tr("إيقاف المعاينة", "Pause preview")
                    } else {
                        tr("معاينة الصوت", "Preview audio")
                    },
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun EmptyAudioLibraryCard(
    isSearching: Boolean,
    needsPermission: Boolean,
    showRecordAction: Boolean,
    isRecording: Boolean,
    onRequestPermission: () -> Unit,
    onBrowseFolders: () -> Unit,
    onToggleRecord: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.md)
            .clip(RoundedCornerShape(VmRadius.lg))
            .background(DarkInspectorPalette.Surface)
            .border(1.dp, DarkInspectorPalette.Divider, RoundedCornerShape(VmRadius.lg))
            .padding(horizontal = VmSpacing.lg, vertical = VmSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            Icon(
                imageVector = if (isSearching) VmIcons.Search else VmIcons.MusicNote,
                contentDescription = null,
                tint = DarkInspectorPalette.Accent,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = when {
                    isSearching -> tr("لا توجد نتائج مطابقة للبحث", "No matching audio tracks found")
                    needsPermission -> tr("إذن الوصول إلى الصوت مطلوب", "Audio permission needed")
                    else -> tr("لا توجد ملفات صوتية على الجهاز", "No audio files found")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkInspectorPalette.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    isSearching -> tr(
                        "جرّب كلمة بحث أخرى أو افتح المجلدات لاختيار ملف صوتي.",
                        "Try another keyword or open the folder picker to choose a file."
                    )
                    needsPermission -> tr(
                        "اسمح بالوصول لعرض ملفات MP3 وM4A وAAC وWAV وOGG تلقائيًا، أو اختر ملفًا من المجلدات.",
                        "Allow access to list local MP3, M4A, AAC, WAV, and OGG tracks, or pick from folders."
                    )
                    else -> tr(
                        "استخدم أيقونة المجلد لاختيار ملف من الجهاز أو ابدأ تسجيل صوت جديد.",
                        "Use the folder picker to choose a file or record a new audio clip."
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = DarkInspectorPalette.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(VmSpacing.xs))
            if (needsPermission && !isSearching) {
                VmButton(
                    label = tr("السماح بالوصول إلى الصوت", "Grant Audio Access"),
                    icon = VmIcons.MusicNote,
                    variant = VmButtonVariant.Primary,
                    compact = true,
                    onClick = onRequestPermission
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VmButton(
                    label = tr("فتح المجلدات", "Browse Folders"),
                    icon = VmIcons.CreateNewFolder,
                    variant = if (needsPermission && !isSearching) VmButtonVariant.Secondary else VmButtonVariant.Primary,
                    compact = true,
                    onClick = onBrowseFolders
                )
                if (showRecordAction) {
                    VmButton(
                        label = if (isRecording) tr("إيقاف", "Stop") else tr("تسجيل", "Record"),
                        icon = if (isRecording) VmIcons.Stop else VmIcons.Mic,
                        variant = if (isRecording) VmButtonVariant.Destructive else VmButtonVariant.Tonal,
                        compact = true,
                        onClick = onToggleRecord
                    )
                }
            }
        }
    }
}
