package com.videomix.android.ui.screens.editor

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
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

private data class ChooseAudioItem(
    val entry: SavedAudioEntry,
    val inCurrentProject: Boolean
)

/**
 * Full-screen in-window "Choose Audio" selector.
 * Keeps the editor composition mounted so returning from audio selection
 * never resets timeline state, selected clip, or editing settings.
 * External file/folder browsing is triggered strictly from the folder action here.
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
                previewPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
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

    val combinedItems = remember(libraryTracks, projectTracks) {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<ChooseAudioItem>()
        projectTracks.forEach { track ->
            if (seen.add(track.uriString)) {
                result += ChooseAudioItem(
                    entry = SavedAudioEntry(
                        uriString = track.uriString,
                        name = track.name,
                        durationMs = track.durationMs,
                        isVoiceover = track.isVoiceover
                    ),
                    inCurrentProject = true
                )
            }
        }
        libraryTracks.forEach { saved ->
            if (seen.add(saved.uriString)) {
                result += ChooseAudioItem(
                    entry = saved,
                    inCurrentProject = false
                )
            }
        }
        result
    }

    val filteredItems = remember(combinedItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) combinedItems
        else combinedItems.filter { it.entry.name.contains(q, ignoreCase = true) }
    }

    val modeTitle = when (mode) {
        AudioPickMode.ADD -> tr("إضافة صوت", "Add Audio")
        AudioPickMode.REPLACE -> tr("استبدال الصوت", "Replace Audio")
        AudioPickMode.CHANGE -> tr("تغيير الصوت", "Change Audio")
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
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Close, mode-specific Title, and Folder Browse action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(topInsets)
                    .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = dismissSafely,
                    modifier = Modifier.testTag("choose_audio_close_button")
                ) {
                    Icon(
                        imageVector = VmIcons.Close,
                        contentDescription = tr("إغلاق", "Close"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = VmSpacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr("اختيار الصوت", "Choose Audio"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!targetLabel.isNullOrBlank()) "$modeTitle · $targetLabel" else modeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        stopPreview()
                        onBrowseFolders()
                    },
                    modifier = Modifier.testTag("choose_audio_folder_button")
                ) {
                    Icon(
                        imageVector = VmIcons.Folder,
                        contentDescription = tr("تصفح المجلدات", "Browse folders"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = VmSpacing.md, vertical = VmSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("choose_audio_search_input"),
                    placeholder = {
                        Text(tr("ابحث في المقاطع الصوتية…", "Search audio tracks…"))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(VmRadius.md),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = VmIcons.Close,
                                    contentDescription = tr("مسح البحث", "Clear search")
                                )
                            }
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    if (showRecordAction) {
                        VmButton(
                            label = if (isRecording) {
                                tr(
                                    "إيقاف (${formatDuration(recordingElapsedMs)})",
                                    "Stop (${formatDuration(recordingElapsedMs)})"
                                )
                            } else {
                                tr("تسجيل صوت", "Record Audio")
                            },
                            icon = if (isRecording) VmIcons.Stop else VmIcons.Mic,
                            variant = if (isRecording) VmButtonVariant.Destructive else VmButtonVariant.Tonal,
                            compact = true,
                            onClick = {
                                stopPreview()
                                onToggleRecord()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("choose_audio_record_button")
                        )
                    }
                    VmButton(
                        label = tr("تصفح الملفات", "Browse Folders"),
                        icon = VmIcons.Folder,
                        variant = VmButtonVariant.Secondary,
                        compact = true,
                        onClick = {
                            stopPreview()
                            onBrowseFolders()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("choose_audio_browse_button")
                    )
                }

                if (isRecording) {
                    VmStatusBanner(
                        tone = VmStatusTone.Error,
                        icon = VmIcons.Mic,
                        text = tr(
                            "جارٍ تسجيل الصوت… ${formatDuration(recordingElapsedMs)} — اضغط إيقاف لتطبيقه مباشرة.",
                            "Recording audio… ${formatDuration(recordingElapsedMs)} — tap Stop to apply."
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(bottomInsets),
                contentPadding = PaddingValues(
                    horizontal = VmSpacing.md,
                    vertical = VmSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
            ) {
                if (filteredItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VmRadius.lg))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = VmSpacing.lg, vertical = VmSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = VmIcons.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        tr("لا توجد نتائج مطابقة للبحث.", "No matching audio tracks found.")
                                    } else {
                                        tr(
                                            "مكتبة الصوت فارغة حاليًا",
                                            "Your audio library is empty"
                                        )
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = tr(
                                        "اضغط على أيقونة المجلد لاختيار ملف صوتي من الجهاز أو ابدأ تسجيل صوت جديد.",
                                        "Tap the folder icon to browse audio files from your device or record a new clip."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(VmSpacing.xs))
                                VmButton(
                                    label = tr("فتح المجلدات", "Browse Folders"),
                                    icon = VmIcons.Folder,
                                    variant = VmButtonVariant.Primary,
                                    compact = true,
                                    onClick = {
                                        stopPreview()
                                        onBrowseFolders()
                                    }
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredItems,
                        key = { it.entry.uriString }
                    ) { item ->
                        val entry = item.entry
                        val isThisActive = previewingUri == entry.uriString
                        val isThisPlaying = isThisActive && isPreviewPlaying
                        val accent = if (entry.isVoiceover) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            vmColors.accentTeal
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VmRadius.md))
                                .background(
                                    if (isThisActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    width = if (isThisActive) 1.dp else 0.dp,
                                    color = if (isThisActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0f),
                                    shape = RoundedCornerShape(VmRadius.md)
                                )
                                .clickable {
                                    stopPreview()
                                    onSelectAudio(entry)
                                }
                                .padding(horizontal = VmSpacing.xs, vertical = VmSpacing.xs)
                                .testTag("choose_audio_item"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { togglePreview(entry.uriString) },
                                modifier = Modifier.testTag("choose_audio_preview_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isThisPlaying) VmIcons.Pause else VmIcons.Play,
                                        contentDescription = if (isThisPlaying) {
                                            tr("إيقاف المعاينة", "Pause preview")
                                        } else {
                                            tr("معاينة الصوت", "Preview audio")
                                        },
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(VmSpacing.xxs))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(
                                            when {
                                                entry.isVoiceover -> tr("تسجيل صوتي", "Voiceover")
                                                else -> tr("ملف صوتي", "Audio")
                                            }
                                        )
                                        if (entry.durationMs > 0L) {
                                            append(" · ")
                                            append(formatDuration(entry.durationMs))
                                        }
                                        if (item.inCurrentProject) {
                                            append(" · ")
                                            append(tr("في المشروع", "In project"))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(VmSpacing.xs))
                            Surface(
                                shape = RoundedCornerShape(VmRadius.pill),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = when (mode) {
                                        AudioPickMode.ADD -> tr("إضافة", "Add")
                                        AudioPickMode.REPLACE -> tr("استبدال", "Replace")
                                        AudioPickMode.CHANGE -> tr("اختيار", "Use")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(VmSpacing.xxs))
                        }
                    }
                }
            }
        }
    }
}
