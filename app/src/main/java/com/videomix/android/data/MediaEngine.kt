package com.videomix.android.data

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
import androidx.media3.effect.ScaleAndRotateTransformation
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
import com.videomix.android.domain.CanvasRatio
import com.videomix.android.domain.CompressionLevel
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.ToolKind
import com.videomix.android.domain.VoiceEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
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
    private val thumbDecodeSemaphore = Semaphore(2)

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

    suspend fun probeAudioDurationMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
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
            val safeMs = timeMs.coerceAtLeast(0L)
            val bucketMs = (safeMs / 150L) * 150L
            val cacheKey = "$uriString@$bucketMs"
            thumbCache.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return@withContext it }

            thumbDecodeSemaphore.withPermit {
                thumbCache.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return@withPermit it }
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, Uri.parse(uriString))
                    val targetUs = safeMs * 1000L
                    val frame: Bitmap = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: (if (safeMs > 0L) {
                            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                        } else null)
                        ?: return@withPermit null
                    val scale = if (frame.width > maxWidth) maxWidth.toFloat() / frame.width else 1f
                    val scaled = if (scale < 1f) {
                        Bitmap.createScaledBitmap(
                            frame,
                            (frame.width * scale).roundToInt().coerceAtLeast(1),
                            (frame.height * scale).roundToInt().coerceAtLeast(1),
                            true
                        ).also { if (it != frame && !frame.isRecycled) frame.recycle() }
                    } else {
                        frame
                    }
                    if (!scaled.isRecycled) {
                        thumbCache.put(cacheKey, scaled)
                        scaled
                    } else null
                } catch (_: OutOfMemoryError) {
                    thumbCache.evictAll()
                    null
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }

    suspend fun captureFreezeFrame(uriString: String, timeMs: Long): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "freeze_frames").apply { mkdirs() }
            val out = File(dir, "freeze_${System.currentTimeMillis()}.png")
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                val frame = retriever.getFrameAtTime(
                    timeMs.coerceAtLeast(0L) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                ) ?: retriever.getFrameAtTime(
                    timeMs.coerceAtLeast(0L) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: error("Unable to extract frame from video.")
                try {
                    FileOutputStream(out).use { fos ->
                        frame.compress(Bitmap.CompressFormat.PNG, 95, fos)
                    }
                } finally {
                    frame.recycle()
                }
                out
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
        speedFactor: Double = 1.0,
        rotationDegrees: Int = 0,
        flipHorizontal: Boolean = false,
        flipVertical: Boolean = false,
        cropRatio: CanvasRatio = CanvasRatio.ORIGINAL,
        voiceEffect: VoiceEffect = VoiceEffect.NONE,
        fadeInSec: Double = 0.0,
        fadeOutSec: Double = 0.0,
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

                ToolKind.SPEED -> {
                    val safeSpeed = speedFactor.coerceIn(0.25, 4.0)
                    val audioProcessors = MediaEffectsFactory.buildAudioProcessors(
                        speed = safeSpeed,
                        volume = audioGain,
                        totalDurationMs = (durationMs / safeSpeed).roundToLong(),
                        fadeInSec = fadeInSec,
                        fadeOutSec = fadeOutSec
                    )
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setEffects(Effects(audioProcessors, emptyList()))
                        .build()
                    val out = File(stagingDir, "VideoMix_speed_$stamp.mp4")
                    encoderLabel = "Speed ${String.format(Locale.US, "%.2f", safeSpeed)}× · Media3"
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.CROP_ROTATE -> {
                    val meta = probeVideo(videoUris.first())
                    val normalizedRot = ((rotationDegrees % 360) + 360) % 360
                    val baseW = if (normalizedRot == 90 || normalizedRot == 270) meta.height else meta.width
                    val baseH = if (normalizedRot == 90 || normalizedRot == 270) meta.width else meta.height
                    val tempDraft = EditorDraft(canvasRatio = cropRatio, outputHeight = even(baseH.coerceIn(480, 2160)))
                    val (targetW, targetH) = tempDraft.targetCanvasSize(baseW, baseH)
                    val videoEffects = mutableListOf<Effect>()
                    if (normalizedRot != 0 || flipHorizontal || flipVertical) {
                        videoEffects.add(
                            ScaleAndRotateTransformation.Builder()
                                .setRotationDegrees((-normalizedRot).toFloat())
                                .setScale(if (flipHorizontal) -1f else 1f, if (flipVertical) -1f else 1f)
                                .build()
                        )
                    }
                    videoEffects.add(
                        Presentation.createForWidthAndHeight(
                            targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                        )
                    )
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setEffects(Effects(emptyList(), videoEffects))
                        .build()
                    val out = File(stagingDir, "VideoMix_crop_$stamp.mp4")
                    encoderLabel = "H.264 ${targetW}×${targetH} · Media3"
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
                        outputFile = out,
                        onProgress = onProgress
                    )
                    stagedFiles.add(out)
                }

                ToolKind.VOICE_CHANGER -> {
                    val audioProcessors = MediaEffectsFactory.buildAudioProcessors(
                        speed = 1.0,
                        volume = audioGain,
                        voiceEffect = voiceEffect,
                        totalDurationMs = durationMs,
                        fadeInSec = fadeInSec,
                        fadeOutSec = fadeOutSec
                    )
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setEffects(Effects(audioProcessors, emptyList()))
                        .build()
                    val out = File(stagingDir, "VideoMix_voice_$stamp.mp4")
                    encoderLabel = "Voice FX (${voiceEffect.name}) · Media3"
                    runTransformer(
                        composition = Composition.Builder(EditedMediaItemSequence.Builder(item).build()).build(),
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
                    val audioProcessors = MediaEffectsFactory.buildAudioProcessors(
                        speed = 1.0,
                        volume = audioGain,
                        totalDurationMs = durationMs,
                        fadeInSec = fadeInSec,
                        fadeOutSec = fadeOutSec
                    )
                    val item = EditedMediaItem.Builder(MediaItem.fromUri(videoUris.first()))
                        .setRemoveVideo(true)
                        .setEffects(Effects(audioProcessors, emptyList()))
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
                                MediaEffectsFactory.buildAudioProcessors(
                                    speed = 1.0,
                                    volume = audioGain,
                                    totalDurationMs = videoMeta.durationMs,
                                    fadeInSec = fadeInSec,
                                    fadeOutSec = fadeOutSec
                                ),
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
            val videoBitrateBps = draft.computedVideoBitrateBps(canvasW, canvasH)
            val caps = CodecCapabilities.get()
            val useHevc = draft.exportCodec == ExportCodec.H265 && caps.supportsHevcEncoder
            val codecMime = if (useHevc) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
            val activeCodecDetail = if (useHevc) caps.h265 else caps.h264
            val hwTag = if (activeCodecDetail?.isHardwareAccelerated == true) "HW" else "SW"

            val composition = buildDraftComposition(draft, forceHeight = null)
            runTransformer(
                composition = composition,
                outputFile = out,
                videoBitrateBps = videoBitrateBps,
                videoMimeType = codecMime,
                onProgress = onProgress
            )
            val published = MediaOutputPublisher.publishAll(context, listOf(out))
            onProgress(1f)
            val codecLabel = if (useHevc) "H.265" else "H.264"
            return MediaEngineResult(
                outputs = published,
                encoderLabel = "$codecLabel ($hwTag) ${canvasW}×${canvasH} · ${draft.fps}fps",
                elapsedMs = System.currentTimeMillis() - started
            )
        } catch (oom: OutOfMemoryError) {
            runCatching { if (out.exists()) out.delete() }
            LayersOverlayRenderer.clearImageCache()
            throw IllegalStateException("Export ran out of memory. Try lowering resolution or disabling extra layers.", oom)
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        } finally {
            LayersOverlayRenderer.releaseVideoSamplers()
        }
    }

    suspend fun renderClipPreview(
        draft: EditorDraft,
        onProgress: (Float) -> Unit
    ): File {
        val clip = draft.selectedClip ?: throw IllegalArgumentException("Select a clip first.")
        val previewEnd = if (clip.isStillImage) {
            clip.safeDurationMs.coerceAtMost(2500L)
        } else {
            (clip.safeTrimStartMs + 2500L).coerceAtMost(clip.safeTrimEndMs)
        }
        val previewClip = if (clip.isStillImage) {
            clip.copy(durationMs = previewEnd)
        } else {
            clip.copy(trimEndMs = previewEnd)
        }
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
        } catch (oom: OutOfMemoryError) {
            runCatching { if (out.exists()) out.delete() }
            LayersOverlayRenderer.clearImageCache()
            throw IllegalStateException("Preview ran out of memory. Try reducing active video layers.", oom)
        } catch (error: Exception) {
            runCatching { if (out.exists()) out.delete() }
            throw error
        } finally {
            LayersOverlayRenderer.releaseVideoSamplers()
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
        val leftClip = if (leftSrc.isStillImage) {
            leftSrc.copy(durationMs = leftSrc.safeDurationMs.coerceAtMost(1400L))
        } else {
            leftSrc.copy(trimStartMs = (leftSrc.safeTrimEndMs - 1400L).coerceAtLeast(leftSrc.safeTrimStartMs))
        }
        val rightClip = if (rightSrc.isStillImage) {
            rightSrc.copy(durationMs = rightSrc.safeDurationMs.coerceAtMost(1400L))
        } else {
            rightSrc.copy(trimEndMs = (rightSrc.safeTrimStartMs + 1400L).coerceAtMost(rightSrc.safeTrimEndMs))
        }
        val previewDraft = draft.copy(
            clips = listOf(leftClip, rightClip),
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
        } finally {
            LayersOverlayRenderer.releaseVideoSamplers()
        }
    }

    suspend fun extractClipAudioAsTrackFile(
        clip: EditorClip,
        onProgress: (Float) -> Unit
    ): File {
        require(!clip.isStillImage) { "Freeze frames do not contain audio." }
        return extractAudioRangeToFile(
            uriString = clip.uriString,
            baseName = clip.name,
            trimStartMs = clip.safeTrimStartMs,
            trimEndMs = clip.safeTrimEndMs,
            speed = clip.safeSpeed,
            onProgress = onProgress
        )
    }

    suspend fun extractLayerAudioAsTrackFile(
        layer: EditorLayer,
        onProgress: (Float) -> Unit
    ): File {
        val uri = layer.mediaUri
        require(!uri.isNullOrBlank()) { "Video layer has no media source." }
        val speed = layer.clipSpeed.coerceIn(0.25f, 4.0f).toDouble()
        val windowSourceMs = ((layer.endMs - layer.startMs).coerceAtLeast(350L) * speed).roundToLong()
        val startMs = layer.sourceStartMs.coerceAtLeast(0L)
        val endMs = if (layer.sourceDurationMs > 0L) {
            (startMs + windowSourceMs).coerceAtMost(layer.sourceDurationMs)
        } else {
            startMs + windowSourceMs
        }.coerceAtLeast(startMs + 250L)
        return extractAudioRangeToFile(
            uriString = uri,
            baseName = layer.name,
            trimStartMs = startMs,
            trimEndMs = endMs,
            speed = speed,
            onProgress = onProgress
        )
    }

    private suspend fun extractAudioRangeToFile(
        uriString: String,
        baseName: String,
        trimStartMs: Long,
        trimEndMs: Long,
        speed: Double,
        onProgress: (Float) -> Unit
    ): File {
        val extractedDir = File(context.filesDir, "extracted_audio").apply { mkdirs() }
        val safeName = safeFileName(baseName).ifEmpty { "extracted_audio" }
        val out = File(extractedDir, "${safeName}_${System.currentTimeMillis()}.m4a")
        try {
            val item = EditedMediaItem.Builder(
                clippedMediaItem(Uri.parse(uriString), trimStartMs, trimEndMs)
            )
                .setRemoveVideo(true)
                .setEffects(
                    Effects(
                        MediaEffectsFactory.buildAudioProcessors(speed.coerceIn(0.25, 4.0), 1.0),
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
            onProgress(1f)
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
        require(!clip.isStillImage) { "Freeze frames do not contain audio." }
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

    suspend fun reverseClip(
        clip: EditorClip,
        targetFps: Int = 18,
        onProgress: (Float) -> Unit
    ): File = VideoReverser.reverseClipToMp4(
        context = context,
        uriString = clip.uriString,
        trimStartMs = clip.safeTrimStartMs,
        trimEndMs = clip.safeTrimEndMs,
        targetFps = targetFps,
        onProgress = onProgress
    )

    private fun buildDraftComposition(draft: EditorDraft, forceHeight: Int?): Composition {
        var cumulativeMs = 0L
        val videoItems = draft.clips.map { clip ->
            val offsetForClip = cumulativeMs
            cumulativeMs += clip.outputDurationMs

            val videoEffects: List<Effect> = MediaEffectsFactory.buildVideoEffects(
                context = context,
                draft = draft,
                clip = clip,
                sourceWidth = clip.width,
                sourceHeight = clip.height,
                forceHeight = forceHeight,
                clipOffsetMs = offsetForClip
            )
            val mediaItem = if (clip.isStillImage) {
                MediaItem.Builder()
                    .setUri(Uri.parse(clip.uriString))
                    .setImageDurationMs(clip.safeDurationMs.coerceIn(500L, 15_000L))
                    .build()
            } else {
                clippedMediaItem(Uri.parse(clip.uriString), clip.safeTrimStartMs, clip.safeTrimEndMs)
            }
            val clipAudio = clip.audioSettings
            val removeAudio = clip.isStillImage || !clip.hasAudio || clipAudio.muted || clipAudio.effectiveVolume <= 0.01f
            val effectiveClipSpeed = (clip.safeSpeed * clip.speedRamp.averageFactor()).coerceIn(0.125, 4.0)
            val pitchShiftFromSpeed = if (clip.keepPitch) 0f else {
                (12.0 * kotlin.math.ln(effectiveClipSpeed) / kotlin.math.ln(2.0)).toFloat()
            }
            val effectivePitchSemitones = (clipAudio.pitchSemitones + pitchShiftFromSpeed).coerceIn(-12f, 12f)
            val audioProcessors = if (removeAudio) {
                emptyList()
            } else {
                MediaEffectsFactory.buildAudioProcessors(
                    speed = effectiveClipSpeed,
                    volume = clipAudio.effectiveVolume.toDouble(),
                    voiceEffect = clipAudio.voiceEffect,
                    totalDurationMs = clip.outputDurationMs,
                    fadeInSec = clipAudio.fadeInSec.toDouble(),
                    fadeOutSec = clipAudio.fadeOutSec.toDouble(),
                    eq = clipAudio.eq,
                    noiseReduction = clipAudio.noiseReductionMode != com.videomix.android.domain.NoiseReductionMode.OFF,
                    noiseReductionMode = clipAudio.noiseReductionMode,
                    pitchSemitones = effectivePitchSemitones,
                    reverbPreset = clipAudio.reverbPreset,
                    volumeEnvelope = clipAudio.volumeEnvelope,
                    leftVolume = clipAudio.leftVolume,
                    rightVolume = clipAudio.rightVolume
                )
            }
            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(removeAudio)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence.Builder(videoItems).build())
        val totalMs = draft.outputDurationMs.coerceAtLeast(1000L)
        val activeTracks = draft.effectiveAudioTracks.filter { !it.muted && it.volume > 0.01f }

        // Compute voiceover windows for automatic audio ducking on background music tracks
        val duckWindows: List<Pair<Long, Long>> = if (draft.audioDucking) {
            activeTracks.filter { it.isVoiceover }.map { track ->
                val dur = if (track.durationMs > 0L) track.durationMs else totalMs
                track.offsetMs.coerceAtLeast(0L) to (track.offsetMs.coerceAtLeast(0L) + dur).coerceAtMost(totalMs)
            }
        } else {
            emptyList()
        }

        for (track in activeTracks) {
            val remainingMs = (totalMs - track.offsetMs.coerceAtLeast(0L)).coerceAtLeast(500L)
            val safeTrimStartMs = track.trimStartMs.coerceAtLeast(0L)
            val playSourceMs = if (track.durationMs > 0L) {
                minOf((track.durationMs * track.speed).roundToLong(), (remainingMs * track.speed).roundToLong())
            } else {
                (remainingMs * track.speed).roundToLong()
            }.coerceAtLeast(250L)
            val maxSourceMs = if (track.sourceDurationMs > 0L) {
                track.sourceDurationMs.coerceAtLeast(safeTrimStartMs + 250L)
            } else {
                safeTrimStartMs + playSourceMs
            }
            val rawEndMs = (safeTrimStartMs + playSourceMs).coerceAtMost(maxSourceMs).coerceAtLeast(safeTrimStartMs + 250L)

            val trackItem = EditedMediaItem.Builder(
                clippedMediaItem(Uri.parse(track.uriString), safeTrimStartMs, rawEndMs)
            )
                .setRemoveVideo(true)
                .setEffects(
                    Effects(
                        MediaEffectsFactory.buildAudioProcessors(
                            speed = track.speed.toDouble(),
                            volume = track.volume.toDouble(),
                            voiceEffect = if (track.isVoiceover) track.voiceEffect else VoiceEffect.NONE,
                            totalDurationMs = remainingMs,
                            fadeInSec = track.fadeInSec.toDouble(),
                            fadeOutSec = track.fadeOutSec.toDouble(),
                            eq = com.videomix.android.domain.AudioEqSettings(),
                            noiseReduction = false,
                            noiseReductionMode = com.videomix.android.domain.NoiseReductionMode.OFF,
                            duckWindowsMs = if (!track.isVoiceover) duckWindows else emptyList(),
                            leadingOffsetMs = track.offsetMs.coerceAtLeast(0L),
                            pitchSemitones = 0f,
                            reverbPreset = com.videomix.android.domain.ReverbPreset.NORMAL
                        ),
                        emptyList()
                    )
                )
                .build()
            sequences.add(EditedMediaItemSequence.Builder(trackItem).build())
        }

        // Mix audio from visible, unmuted overlapping VIDEO layers that actually contain audio
        val unmutedVideoLayers = draft.layers.filter {
            it.type == LayerType.VIDEO &&
                it.visible &&
                !it.muteVideoAudio &&
                !it.mediaUri.isNullOrBlank()
        }
        for (layer in unmutedVideoLayers) {
            val uri = Uri.parse(layer.mediaUri!!)
            val hasAudioTrack = runCatching {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(context, uri)
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                } finally {
                    runCatching { r.release() }
                }
            }.getOrDefault(false)
            if (!hasAudioTrack) continue

            val safeStart = layer.sourceStartMs.coerceAtLeast(0L)
            val safeSpeed = layer.clipSpeed.coerceIn(0.25f, 4.0f)
            val layerDurMs = (layer.endMs - layer.startMs).coerceAtLeast(250L)
            val neededSrcMs = (layerDurMs * safeSpeed).roundToLong().coerceAtLeast(250L)
            val availSrcMs = when {
                layer.sourceEndMs > safeStart -> layer.sourceEndMs - safeStart
                layer.sourceDurationMs > safeStart -> layer.sourceDurationMs - safeStart
                else -> neededSrcMs
            }.coerceAtLeast(250L)
            val rawEndMs = safeStart + minOf(availSrcMs, neededSrcMs)

            val layerAudioItem = EditedMediaItem.Builder(
                clippedMediaItem(uri, safeStart, rawEndMs)
            )
                .setRemoveVideo(true)
                .setEffects(
                    Effects(
                        MediaEffectsFactory.buildAudioProcessors(
                            speed = safeSpeed.toDouble(),
                            volume = 1.0,
                            voiceEffect = VoiceEffect.NONE,
                            totalDurationMs = layerDurMs,
                            leadingOffsetMs = layer.startMs.coerceAtLeast(0L)
                        ),
                        emptyList()
                    )
                )
                .build()
            sequences.add(EditedMediaItemSequence.Builder(layerAudioItem).build())
        }

        return Composition.Builder(sequences).build()
    }

    private suspend fun runTransformer(
        composition: Composition,
        outputFile: File,
        audioOnly: Boolean = false,
        videoBitrateBps: Int? = null,
        videoMimeType: String = MimeTypes.VIDEO_H264,
        onProgress: (Float) -> Unit
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        mainHandler.post {
            try {
                if (outputFile.exists()) outputFile.delete()
                val builder = Transformer.Builder(context)
                if (audioOnly) {
                    builder.setAudioMimeType(MimeTypes.AUDIO_AAC)
                } else {
                    builder.setVideoMimeType(videoMimeType)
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
