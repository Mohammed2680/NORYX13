package com.videomix.android.data

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import androidx.media3.common.MimeTypes

data class CodecDetail(
    val mimeType: String,
    val encoderName: String,
    val isHardwareAccelerated: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxFpsAt1080p: Int
)

data class DeviceVideoCapabilities(
    val supportsHevcEncoder: Boolean,
    val maxSupportedHeight: Int,
    val h264: CodecDetail?,
    val h265: CodecDetail?
) {
    fun supportsResolution(height: Int): Boolean = height <= maxSupportedHeight || height <= 1080
    fun supportsFps(fps: Int): Boolean {
        val maxFps = maxOf(h264?.maxFpsAt1080p ?: 30, h265?.maxFpsAt1080p ?: 30)
        return fps <= maxFps || fps <= 30
    }
}

/**
 * Inspects real hardware and software video encoders available on this Android device.
 */
object CodecCapabilities {

    @Volatile
    private var cached: DeviceVideoCapabilities? = null

    fun get(): DeviceVideoCapabilities {
        cached?.let { return it }
        val computed = inspect()
        cached = computed
        return computed
    }

    private fun inspect(): DeviceVideoCapabilities {
        var bestH264: CodecDetail? = null
        var bestH265: CodecDetail? = null

        runCatching {
            val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            for (info in infos) {
                if (!info.isEncoder) continue
                val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    val lower = info.name.lowercase()
                    !lower.startsWith("omx.google.") && !lower.startsWith("c2.android.")
                }

                for (type in info.supportedTypes) {
                    val isAvc = type.equals(MimeTypes.VIDEO_H264, ignoreCase = true)
                    val isHevc = type.equals(MimeTypes.VIDEO_H265, ignoreCase = true)
                    if (!isAvc && !isHevc) continue

                    val videoCaps: MediaCodecInfo.VideoCapabilities? =
                        runCatching { info.getCapabilitiesForType(type)?.videoCapabilities }.getOrNull()
                    val maxW = videoCaps?.supportedWidths?.upper ?: 1920
                    val maxH = videoCaps?.supportedHeights?.upper ?: 1080
                    val maxFps1080 = runCatching {
                        if (videoCaps != null && videoCaps.isSizeSupported(1920, 1080)) {
                            videoCaps.getSupportedFrameRatesFor(1920, 1080).upper.toInt()
                        } else {
                            30
                        }
                    }.getOrDefault(30).coerceIn(24, 120)

                    val candidate = CodecDetail(
                        mimeType = type,
                        encoderName = info.name,
                        isHardwareAccelerated = isHw,
                        maxWidth = maxW,
                        maxHeight = maxH,
                        maxFpsAt1080p = maxFps1080
                    )

                    if (isAvc) {
                        if (bestH264 == null || (candidate.isHardwareAccelerated && !bestH264!!.isHardwareAccelerated) ||
                            (candidate.isHardwareAccelerated == bestH264!!.isHardwareAccelerated && candidate.maxHeight > bestH264!!.maxHeight)
                        ) {
                            bestH264 = candidate
                        }
                    } else if (isHevc) {
                        if (bestH265 == null || (candidate.isHardwareAccelerated && !bestH265!!.isHardwareAccelerated) ||
                            (candidate.isHardwareAccelerated == bestH265!!.isHardwareAccelerated && candidate.maxHeight > bestH265!!.maxHeight)
                        ) {
                            bestH265 = candidate
                        }
                    }
                }
            }
        }

        val maxH = maxOf(bestH264?.maxHeight ?: 1080, bestH265?.maxHeight ?: 0).coerceIn(720, 4320)
        return DeviceVideoCapabilities(
            supportsHevcEncoder = bestH265 != null,
            maxSupportedHeight = maxH,
            h264 = bestH264,
            h265 = bestH265
        )
    }
}
