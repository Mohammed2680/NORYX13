package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * On-device video reverser that reads frames in reverse chronological order via
 * MediaMetadataRetriever and encodes a real H.264 MP4 using MediaCodec Surface input
 * (avoids YUV color-format fragmentation across Android chipsets) + MediaMuxer.
 */
object VideoReverser {

    private const val MAX_DIMENSION = 960
    private const val MAX_CLIP_DURATION_MS = 20_000L
    private const val DEFAULT_FPS = 18

    suspend fun reverseClipToMp4(
        context: Context,
        uriString: String,
        trimStartMs: Long,
        trimEndMs: Long,
        targetFps: Int = DEFAULT_FPS,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val safeStart = trimStartMs.coerceAtLeast(0L)
        val rawDuration = (trimEndMs - safeStart).coerceAtLeast(300L)
        val safeDuration = rawDuration.coerceAtMost(MAX_CLIP_DURATION_MS)
        val safeEnd = safeStart + safeDuration
        val fps = targetFps.coerceIn(10, 24)
        val frameCount = ((safeDuration / 1000.0) * fps).roundToInt().coerceIn(2, 360)

        val retriever = MediaMetadataRetriever()
        val outFile = File(context.cacheDir, "vm_rev_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 640
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 360
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val (srcW, srcH) = if (rot == 90 || rot == 270) rawH to rawW else rawW to rawH

            val scale = minOf(1f, MAX_DIMENSION.toFloat() / maxOf(srcW, srcH).coerceAtLeast(1))
            val outW = even((srcW * scale).roundToInt().coerceAtLeast(160))
            val outH = even((srcH * scale).roundToInt().coerceAtLeast(160))
            val bitrate = (outW * outH * fps * 0.11f).roundToInt().coerceIn(800_000, 8_000_000)

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var writtenVideoFrames = 0L
            val bufferInfo = MediaCodec.BufferInfo()
            val frameStepMs = safeDuration.toDouble() / frameCount.coerceAtLeast(1)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            fun drain(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Muxer format changed twice")
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val data = encoder.getOutputBuffer(outIdx)
                            if (data != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                                data.position(bufferInfo.offset)
                                data.limit(bufferInfo.offset + bufferInfo.size)
                                bufferInfo.presentationTimeUs = (writtenVideoFrames * 1_000_000L) / fps.toLong()
                                muxer.writeSampleData(trackIndex, data, bufferInfo)
                                writtenVideoFrames++
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for (i in 0 until frameCount) {
                coroutineContext.ensureActive()
                val sampleMs = (safeEnd - i * frameStepMs).toLong().coerceIn(safeStart, safeEnd)
                val timeUs = sampleMs * 1000L
                val rawBmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST,
                        outW,
                        outH
                    )
                } else {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                }

                val canvas: Canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    canvas.drawColor(Color.BLACK)
                    if (rawBmp != null) {
                        val dst = fitRect(rawBmp.width, rawBmp.height, outW, outH)
                        canvas.drawBitmap(rawBmp, null, dst, paint)
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                    rawBmp?.recycle()
                }

                drain(endOfStream = false)
                onProgress(((i + 1).toFloat() / frameCount).coerceIn(0f, 0.98f))
            }

            drain(endOfStream = true)
            onProgress(1f)
            outFile
        } catch (e: Exception) {
            runCatching { if (outFile.exists()) outFile.delete() }
            throw e
        } finally {
            runCatching { retriever.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun even(v: Int): Int = if (v % 2 == 0) v else (v - 1).coerceAtLeast(2)

    private fun fitRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int): RectF {
        val srcAspect = if (srcH > 0) srcW.toFloat() / srcH else 1f
        val dstAspect = if (dstH > 0) dstW.toFloat() / dstH else 1f
        return if (srcAspect > dstAspect) {
            val h = dstW / srcAspect
            val top = (dstH - h) / 2f
            RectF(0f, top, dstW.toFloat(), top + h)
        } else {
            val w = dstH * srcAspect
            val left = (dstW - w) / 2f
            RectF(left, 0f, left + w, dstH.toFloat())
        }
    }
}
