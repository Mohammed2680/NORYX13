package com.example.videomix.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.videomix.domain.CompressionLevel
import com.example.videomix.domain.EditorClip
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.ToolKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class VideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean,
    val fileSizeBytes: Long,
    val displayName: String
)

data class MediaEngineResult(
    val outputs: List<PublishedMedia>,
    val encoderLabel: String,
    val elapsedMs: Long
)

@OptIn(UnstableApi::class)
class MediaEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val thumbCache = object : LruCache<String, Bitmap>(48) {}

    @Volatile
    private var activeTransformer: Transformer? = null

    fun cancelActive() {
        mainHandler.post {
            activeTransformer?.cancel()
            activeTransformer = null
        }
    }

    fun clearThumbCache() {
        thumbCache.evictAll()
    }

    suspend fun probeVideo(uri: Uri): VideoMetadata = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1280
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 720
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            val (width, height) = if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH
            val (name, size) = queryDisplayNameAndSize(uri)
            VideoMetadata(
                durationMs = durationMs,
                width = width.coerceAtLeast(2),
                height = height.coerceAtLeast(2),
                hasAudio = hasAudio,
                fileSizeBytes = size,
                displayName = name
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> = withContext(Dispatchers.IO) {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "VideoMix"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        if (size <= 0L && uri.scheme == "file") {
            size = uri.path?.let { File(it).length() } ?: 0L
        }
        name to size.coerceAtLeast(0L)
    }

    suspend fun getThumbnail(uriString: String, timeMs: Long, maxWidth: Int = 260): Bitmap? =
        withContext(Dispatchers.IO) {
            val bucketMs = (timeMs / 150L) * 150L
            val cacheKey = "$uriString@$bucketMs"
            thumbCache.get(cacheKey)?.let { return@withContext it }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                val frame = retriever.getFrameAtTime(
                    bucketMs.coerceAtLeast(0L) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: return@withContext null
                val scale = if (frame.width > maxWidth) maxWidth.toFloat() / frame.width else 1f
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * scale).roundToInt().coerceAtLeast(1),
                        (frame.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    ).also { if (it != frame) frame.recycle() }
                } else {
                    frame
                }
                thumbCache.put(cacheKey, scaled)
                scaled
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun runSingleTool(
        kind: ToolKind,
        videoUris: List<Uri>,
        durationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long,
        splitSeconds: Int,
        audioBitrateKbps: Int,
        audioGain: Double,
        outputName: String,
        replacementAudioUri: Uri?,
        compressionLevel: CompressionLevel,
        onProgress: (Float) -> Unit
    ): MediaEngineResult {
        require(videoUris.isNotEmpty()) { "Please select a video file first." }
        val started = System.currentTimeMillis()
        val stagingDir = File(context.cacheDir, "videomix_staging").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val stagedFiles = mutableListOf<File>()
        var encoderLabel = "H.264 · Media3 Transformer"

        try {
            when (kind) {
                ToolKind.TRIM -> {
                    val safeStart = trimStartMs.coerceIn(0L, (durationMs - 100L).coerceAtLeast(0L))
                    val safeEnd = if (trimEndMs > safeStart) trimEndMs.coerceAtMost(durationMs) else durationMs
                    val item = EditedMediaItem.Builder(
                        clippedMediaItem(videoUris.first(), safeStart, safeEnd)
                    ).build()
                    val out = File(stagingDir, "VideoMix_trim_$stamp.mp4")
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.SPLIT -> {
                    val safeDuration = durationMs.coerceAtLeast(1000L)
                    val intervalMs = splitSeconds.coerceIn(1, 3600) * 1000L
                    val count = ceil(safeDuration.toDouble() / intervalMs).toInt().coerceAtLeast(1)
                    for (i in 0 until count) {
                        val start = i * intervalMs
                        val end = (start + intervalMs).coerceAtMost(safeDuration)
                        val item = EditedMediaItem.Builder(
                            clippedMediaItem(videoUris.first(), start, end)
                        ).build()
                        val out = File(
                            stagingDir,
                            String.format(Locale.US, "VideoMix_part_%d_%02d.mp4", stamp, i + 1)
                        )
                        runTransformer(
                            composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                            outputFile = out,
                            onProgress = { partProgress ->
                                onProgress(((i + partProgress) / count).coerceIn(0f, 0.99f))
                            }
                        )
                        stagedFiles.add(out)
                    }
                }

                ToolKind.MERGE -> {
                    require(videoUris.size >= 2) { "Please select at least two videos to merge." }
                    val firstMeta = probeVideo(videoUris.first())
                    val targetW = even(firstMeta.width.coerceAtLeast(2))
                    val targetH = even(firstMeta.height.coerceAtLeast(2))
                    val presentation = Presentation.createForWidthAndHeight(
                        targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT
                    )
                    val items = videoUris.map { uri ->
                        EditedMediaItem.Builder(MediaItem.fromUri(uri))
                            .setEffects(Effects(emptyList(), listOf(presentation)))
                            .build()
                    }
                    val seq = EditedMediaItemSequence.Builder(items).build()
                    val out = File(stagingDir, "VideoMix_merged_$stamp.mp4")
                    runTransformer(
                        composition = Composition.Builder(seq).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.MUTE -> {
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setRemoveAudio(true)
                        .build()
                    val out = File(stagingDir, "VideoMix_silent_$stamp.mp4")
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.MP3 -> {
                    val safeName = safeFileName(outputName).ifEmpty { "VideoMix" }
                    val out = File(stagingDir, "${safeName}_$stamp.m4a")
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setRemoveVideo(true)
                        .build()
                    encoderLabel = "AAC · ${audioBitrateKbps} kbps target · Media3"
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        audioOnly = true,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.REPLACE_AUDIO -> {
                    requireNotNull(replacementAudioUri) { "Please select a replacement audio file first." }
                    val videoMeta = probeVideo(videoUris.first())
                    val audioItem = EditedMediaItem.Builder(
                        clippedMediaItem(replacementAudioUri, 0L, videoMeta.durationMs.coerceAtLeast(1000L))
                    )
                        .setRemoveVideo(true)
                        .setEffects(
                            Effects(
                                MediaEffectsFactory.buildAudioProcessors(1.0, audioGain),
                                emptyList()
                            )
                        )
                        .build()
                    val videoItem = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setRemoveAudio(true)
                        .build()
                    val videoSeq = EditedMediaItemSequence.Builder(videoItem).build()
                    val audioSeq = EditedMediaItemSequence.Builder(audioItem).build()
                    val out = File(stagingDir, "VideoMix_audio_$stamp.mp4")
                    runTransformer(
                        composition = Composition.Builder(listOf(videoSeq, audioSeq)).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.COMPRESS -> {
                    val meta = probeVideo(videoUris.first())
                    val totalBitrateBps = if (meta.durationMs > 0 && meta.fileSizeBytes > 0) {
                        ((meta.fileSizeBytes * 8.0 * 1000.0) / meta.durationMs).roundToInt()
                    } else {
                        2_400_000
                    }
                    val targetVideoBps = (totalBitrateBps * compressionLevel.targetBitrateFactor)
                        .roundToInt()
                        .coerceIn(300_000, 12_000_000)
                    val targetW = even(meta.width)
                    val targetH = even(meta.height)
                    val presentation = Presentation.createForWidthAndHeight(
                        targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT
                    )
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setEffects(Effects(emptyList(), listOf(presentation)))
                        .build()
                    val safeName = safeFileName(outputName).ifEmpty { "VideoMix_compressed" }
                    val out = File(stagingDir, "${safeName}_$stamp.mp4")
                    encoderLabel = "H.264 ${(targetVideoBps / 1000)} kbps · Media3"
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        videoBitrateBps = targetVideoBps,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }
            }

            val published = MediaOutputPublisher.publishAll(context, stagedFiles)
            onProgress(1f)
            return MediaEngineResult(
                outputs = published,
                encoderLabel = encoderLabel,
                elapsedMs = System.currentTimeMillis() - started
            )
        } catch (error: Exception) {
            stagedFiles.forEach { runCatching { if (it.exists()) it.delete() } }
            throw error
        }
    }

    suspend fun exportEditorDraft(
        draft: EditorDraft,
        onProgress: (Float) -> Unit
    ): MediaEngineResult {
        require(draft.clips.isNotEmpty()) { "Add at least one video clip to export." }
        val started = System.currentTimeMillis()
        val stagingDir = File(context.cacheDir, "videomix_staging").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val safeName = safeFileName(draft.name).ifEmpty { "VideoMix" }
        val out = File(stagingDir, "${safeName}_$stamp.mp4")

        try {
            val firstClip = draft.clips.first()
            val (canvasW, canvasH) = draft.targetCanvasSize(firstClip.width, firstClip.height)
            val videoBitrateBps = (canvasW * canvasH * draft.fps * draft.quality.bitsPerPixel)
                .roundToInt()
                .coerceIn(600_000, 20_000_000)

            val composition = buildDraftComposition(draft, forceHeight = null)
            runTransformer(
                composition = composition,
                outputFile = out,
                videoBitrateBps = videoBitrateBps,
                onProgress = onProgress
            )
            val published = MediaOutputPublisher.publishAll(context, listOf(out))
            onProgress(1f)
            return MediaEngineResult(
                outputs = published,
                encoderLabel = "H.264 ${canvasW}×${canvasH} · ${draft.fps}fps",
                elapsedMs = System.currentTimeMillis() - started
            )
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        }
    }

    suspend fun renderClipPreview(
        draft: EditorDraft,
        onProgress: (Float) -> Unit
    ): File {
        val clip = draft.selectedClip ?: throw IllegalArgumentException("Select a clip first.")
        val previewEnd = (clip.safeTrimStartMs + 2500L).coerceAtMost(clip.safeTrimEndMs)
        val previewClip = clip.copy(trimEndMs = previewEnd)
        val previewDraft = draft.copy(
            clips = listOf(previewClip),
            selectedClipIndex = 0,
            outputHeight = 540,
            fps = 24
        )
        val out = File(context.cacheDir, "vm_preview_${System.currentTimeMillis()}.mp4")
        val composition = buildDraftComposition(previewDraft, forceHeight = 540)
        try {
            runTransformer(
                composition = composition,
                outputFile = out,
                videoBitrateBps = 1_500_000,
                onProgress = onProgress
            )
            return out
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        }
    }

    suspend fun renderTransitionPreview(
        draft: EditorDraft,
        boundaryIndex: Int,
        onProgress: (Float) -> Unit
    ): File {
        require(boundaryIndex in 0 until draft.clips.lastIndex) { "Invalid transition boundary." }
        val leftSrc = draft.clips[boundaryIndex]
        val rightSrc = draft.clips[boundaryIndex + 1]
        val leftStart = (leftSrc.safeTrimEndMs - 1400L).coerceAtLeast(leftSrc.safeTrimStartMs)
        val rightEnd = (rightSrc.safeTrimStartMs + 1400L).coerceAtMost(rightSrc.safeTrimEndMs)
        val previewDraft = draft.copy(
            clips = listOf(
                leftSrc.copy(trimStartMs = leftStart),
                rightSrc.copy(trimEndMs = rightEnd)
            ),
            selectedClipIndex = 0,
            outputHeight = 540,
            fps = 24
        )
        val out = File(context.cacheDir, "vm_transition_${System.currentTimeMillis()}.mp4")
        try {
            runTransformer(
                composition = buildDraftComposition(previewDraft, forceHeight = 540),
                outputFile = out,
                videoBitrateBps = 1_500_000,
                onProgress = onProgress
            )
            return out
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        }
    }

    suspend fun extractClipAudio(
        clip: EditorClip,
        bitrateKbps: Int,
        onProgress: (Float) -> Unit
    ): MediaEngineResult {
        val started = System.currentTimeMillis()
        val stagingDir = File(context.cacheDir, "videomix_staging").apply { mkdirs() }
        val safeName = safeFileName(clip.name).ifEmpty { "VideoMix_audio" }
        val out = File(stagingDir, "${safeName}_${System.currentTimeMillis()}.m4a")
        try {
            val item = EditedMediaItem.Builder(
                clippedMediaItem(Uri.parse(clip.uriString), clip.safeTrimStartMs, clip.safeTrimEndMs)
            )
                .setRemoveVideo(true)
                .setEffects(
                    Effects(
                        MediaEffectsFactory.buildAudioProcessors(clip.safeSpeed, 1.0),
                        emptyList()
                    )
                )
                .build()
            runTransformer(
                composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                outputFile = out,
                audioOnly = true,
                onProgress = onProgress
            )
            val published = MediaOutputPublisher.publishAll(context, listOf(out))
            onProgress(1f)
            return MediaEngineResult(
                outputs = published,
                encoderLabel = "AAC · ${bitrateKbps} kbps target · Media3",
                elapsedMs = System.currentTimeMillis() - started
            )
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        }
    }

    private fun buildDraftComposition(draft: EditorDraft, forceHeight: Int?): Composition {
        val videoItems = draft.clips.map { clip ->
            val videoEffects: List<Effect> = MediaEffectsFactory.buildVideoEffects(
                context = context,
                draft = draft,
                sourceWidth = clip.width,
                sourceHeight = clip.height,
                forceHeight = forceHeight
            )
            val audioProcessors = MediaEffectsFactory.buildAudioProcessors(
                speed = clip.safeSpeed,
                volume = if (draft.muteOriginal) 0.0 else draft.originalVolume
            )
            EditedMediaItem.Builder(
                clippedMediaItem(Uri.parse(clip.uriString), clip.safeTrimStartMs, clip.safeTrimEndMs)
            )
                .setRemoveAudio(draft.muteOriginal || !clip.hasAudio || draft.originalVolume <= 0.01)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence.Builder(videoItems).build())

        if (!draft.musicUri.isNullOrBlank() && draft.musicVolume > 0.01) {
            val totalMs = draft.outputDurationMs.coerceAtLeast(1000L)
            val musicItem = EditedMediaItem.Builder(
                clippedMediaItem(Uri.parse(draft.musicUri), 0L, (totalMs * draft.musicSpeed).roundToLong())
            )
                .setRemoveVideo(true)
                .setEffects(
                    Effects(
                        MediaEffectsFactory.buildAudioProcessors(draft.musicSpeed, draft.musicVolume),
                        emptyList()
                    )
                )
                .build()
            sequences.add(EditedMediaItemSequence.Builder(musicItem).build())
        }
        return Composition.Builder(sequences).build()
    }

    private suspend fun runTransformer(
        composition: Composition,
        outputFile: File,
        audioOnly: Boolean = false,
        videoBitrateBps: Int? = null,
        onProgress: (Float) -> Unit
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        mainHandler.post {
            try {
                if (outputFile.exists()) outputFile.delete()
                val builder = Transformer.Builder(context)
                if (audioOnly) {
                    builder.setAudioMimeType(MimeTypes.AUDIO_AAC)
                } else {
                    builder.setVideoMimeType(MimeTypes.VIDEO_H264)
                    builder.setAudioMimeType(MimeTypes.AUDIO_AAC)
                }
                if (videoBitrateBps != null) {
                    val encoderSettings = VideoEncoderSettings.Builder()
                        .setBitrate(videoBitrateBps)
                        .build()
                    val encoderFactory = DefaultEncoderFactory.Builder(context)
                        .setRequestedVideoEncoderSettings(encoderSettings)
                        .build()
                    builder.setEncoderFactory(encoderFactory)
                }

                val progressHolder = ProgressHolder()
                var finished = false
                lateinit var poller: Runnable
                val transformer = builder
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            finished = true
                            mainHandler.removeCallbacks(poller)
                            activeTransformer = null
                            if (continuation.isActive) continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            finished = true
                            mainHandler.removeCallbacks(poller)
                            activeTransformer = null
                            if (continuation.isActive) {
                                continuation.resumeWithException(exportException)
                            }
                        }
                    })
                    .build()

                poller = object : Runnable {
                    override fun run() {
                        if (finished) return
                        val state = transformer.getProgress(progressHolder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                        }
                        mainHandler.postDelayed(this, 200L)
                    }
                }

                activeTransformer = transformer
                transformer.start(composition, outputFile.absolutePath)
                mainHandler.post(poller)

                continuation.invokeOnCancellation {
                    finished = true
                    mainHandler.post {
                        mainHandler.removeCallbacks(poller)
                        transformer.cancel()
                        if (activeTransformer === transformer) activeTransformer = null
                    }
                }
            } catch (error: Exception) {
                activeTransformer = null
                if (continuation.isActive) {
                    continuation.resumeWithException(error)
                }
            }
        }
    }

    private fun clippedMediaItem(uri: Uri, startMs: Long, endMs: Long): MediaItem =
        MediaItem.Builder()
            .setUri(uri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0L))
                    .setEndPositionMs(endMs.coerceAtLeast(startMs + 100L))
                    .build()
            )
            .build()

    private fun safeFileName(raw: String): String =
        raw.substringBeforeLast('.')
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(40)

    private fun even(value: Int): Int = if (value % 2 == 0) value else (value - 1).coerceAtLeast(2)
}
