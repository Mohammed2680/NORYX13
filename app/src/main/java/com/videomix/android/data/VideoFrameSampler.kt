package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlin.math.roundToInt

/**
 * Memory-safe, reusable video frame sampler backed by MediaMetadataRetriever.
 * Enables genuine moving video overlays and moving video Chroma Key backgrounds
 * without exhausting hardware MediaCodec decoder instances on mid-range Android devices.
 */
class VideoFrameSampler(
    private val context: Context,
    private val uriString: String,
    private val maxDimension: Int = 480,
    cacheCapacity: Int = 6
) {
    private val lock = Any()
    private var retriever: MediaMetadataRetriever? = null
    private var durationMs: Long = 0L
    private var initialized: Boolean = false
    private val cache = object : LruCache<Long, Bitmap>(cacheCapacity.coerceAtLeast(2)) {}

    private fun ensureInit() {
        if (initialized) return
        initialized = true
        runCatching {
            val r = MediaMetadataRetriever()
            r.setDataSource(context.applicationContext, Uri.parse(uriString))
            durationMs = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            retriever = r
        }
    }

    fun getDurationMs(): Long {
        synchronized(lock) {
            ensureInit()
            return durationMs
        }
    }

    /**
     * Extracts a scaled frame at [timeMs]. When [loop] is true, wraps cleanly over durationMs.
     * Results are bucketed to 40ms (~25 FPS) to eliminate redundant seeks while keeping motion smooth.
     */
    fun frameAt(timeMs: Long, loop: Boolean = false, exactScrub: Boolean = false): Bitmap? {
        synchronized(lock) {
            ensureInit()
            val r = retriever ?: return null
            val targetMs = if (loop && durationMs > 0L) {
                ((timeMs.coerceAtLeast(0L)) % durationMs)
            } else {
                val cap = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                timeMs.coerceIn(0L, cap)
            }
            val bucketMs = (targetMs / 40L) * 40L
            cache.get(bucketMs)?.let { if (!it.isRecycled) return it }

            val raw = try {
                val mode = if (exactScrub) {
                    MediaMetadataRetriever.OPTION_CLOSEST
                } else {
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                }
                r.getFrameAtTime(bucketMs * 1000L, mode)
                    ?: r.getFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
            } catch (_: OutOfMemoryError) {
                cache.evictAll()
                return null
            } catch (_: Exception) {
                return null
            } ?: return null

            val scaled = try {
                val maxSide = maxOf(raw.width, raw.height)
                if (maxSide > maxDimension && maxSide > 0) {
                    val factor = maxDimension.toFloat() / maxSide.toFloat()
                    val nw = (raw.width * factor).roundToInt().coerceAtLeast(2)
                    val nh = (raw.height * factor).roundToInt().coerceAtLeast(2)
                    Bitmap.createScaledBitmap(raw, nw, nh, true).also {
                        if (it !== raw && !raw.isRecycled) raw.recycle()
                    }
                } else {
                    raw
                }
            } catch (_: OutOfMemoryError) {
                cache.evictAll()
                if (!raw.isRecycled) raw.recycle()
                return null
            } catch (_: Exception) {
                return null
            }
            if (scaled.isRecycled) return null
            cache.put(bucketMs, scaled)
            return scaled
        }
    }

    fun release() {
        synchronized(lock) {
            cache.evictAll()
            runCatching { retriever?.release() }
            retriever = null
        }
    }
}
