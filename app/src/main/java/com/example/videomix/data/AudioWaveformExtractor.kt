package com.example.videomix.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

/**
 * Extracts real normalized PCM amplitude bars [0.05f..1f] from video/audio URIs
 * using MediaExtractor + MediaCodec with in-memory LRU caching.
 */
object AudioWaveformExtractor {

    private val cache = object : LruCache<String, List<Float>>(32) {}

    suspend fun extractPeaks(
        context: Context,
        uriString: String,
        barCount: Int = 64
    ): List<Float> = withContext(Dispatchers.IO) {
        val key = "$uriString#$barCount"
        cache.get(key)?.let { return@withContext it }

        val peaks = runCatching { decodePeaks(context, Uri.parse(uriString), barCount) }
            .getOrElse { emptyList() }
        if (peaks.isNotEmpty()) {
            cache.put(key, peaks)
        }
        peaks
    }

    private fun decodePeaks(context: Context, uri: Uri, barCount: Int): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return emptyList()
            extractor.selectTrack(audioTrack)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1_000L)
            } else {
                30_000_000L
            }

            // Sample up to 64 evenly distributed short windows across the track for speed
            val bucketCount = barCount.coerceIn(16, 128)
            val windowStepUs = max(1_000L, durationUs / bucketCount)
            val result = FloatArray(bucketCount)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var maxOverall = 0.01f

            for (b in 0 until bucketCount) {
                val seekUs = b * windowStepUs
                extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var localPeak = 0f
                var decodedBuffers = 0
                var attempts = 0
                while (decodedBuffers < 3 && attempts < 14) {
                    attempts++
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size >= 2) {
                            val le = outBuf.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                            le.position(info.offset)
                            le.limit((info.offset + info.size).coerceAtMost(le.capacity()))
                            while (le.remaining() >= 2) {
                                val v = abs(le.short.toInt()) / 32768f
                                if (v > localPeak) localPeak = v
                            }
                            decodedBuffers++
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                    }
                }
                result[b] = localPeak
                if (localPeak > maxOverall) maxOverall = localPeak
            }

            return result.map { v -> (v / maxOverall).coerceIn(0.08f, 1f) }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
