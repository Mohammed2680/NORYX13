package com.videomix.android.data

import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Pure-Kotlin GIF87a / GIF89a decoder producing raw ARGB_8888 frames, exact per-frame delays,
 * and transparency preservation. Zero external dependencies, works on minSdk 24+, and enables
 * deterministic timeline-synchronized frame lookup for both live preview and Media3 export.
 */
data class DecodedGifFrame(
    val pixels: IntArray,
    val delayMs: Long
)

data class DecodedGifSequence(
    val width: Int,
    val height: Int,
    val frames: List<DecodedGifFrame>,
    val totalDurationMs: Long
) {
    fun frameIndexAt(localMs: Long, loop: Boolean = true, speed: Float = 1.0f): Int {
        if (frames.isEmpty()) return -1
        if (frames.size == 1 || totalDurationMs <= 0L) return 0
        val scaled = (localMs.coerceAtLeast(0L) * speed.coerceIn(0.25f, 4.0f)).toLong()
        val target = if (loop) scaled % totalDurationMs else scaled.coerceAtMost(totalDurationMs - 1L)
        var acc = 0L
        for (i in frames.indices) {
            acc += frames[i].delayMs
            if (target < acc) return i
        }
        return frames.lastIndex
    }
}

object AnimatedGifDecoder {

    private const val MAX_FRAMES = 96
    private const val MAX_DIMENSION = 640
    private const val DEFAULT_DELAY_MS = 100L

    fun isGifHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 6) return false
        return bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == '8'.code.toByte() &&
            (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
            bytes[5] == 'a'.code.toByte()
    }

    fun decode(bytes: ByteArray, maxFrames: Int = MAX_FRAMES): DecodedGifSequence? {
        if (!isGifHeader(bytes) || bytes.size < 13) return null
        var pos = 6
        fun readU8(): Int = if (pos < bytes.size) bytes[pos++].toInt() and 0xFF else 0
        fun readU16(): Int {
            val lo = readU8()
            val hi = readU8()
            return lo or (hi shl 8)
        }
        fun readColorTable(count: Int): IntArray {
            val table = IntArray(count)
            for (i in 0 until count) {
                val r = readU8()
                val g = readU8()
                val b = readU8()
                table[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            return table
        }
        fun readSubBlocks(): ByteArray {
            val out = ByteArrayOutputStream()
            while (pos < bytes.size) {
                val len = readU8()
                if (len == 0) break
                val avail = min(len, bytes.size - pos)
                out.write(bytes, pos, avail)
                pos += avail
            }
            return out.toByteArray()
        }

        val logicalW = readU16()
        val logicalH = readU16()
        if (logicalW <= 0 || logicalH <= 0 || logicalW > 4096 || logicalH > 4096) return null

        val packed = readU8()
        readU8() // bgColorIndex
        readU8() // pixelAspectRatio

        val hasGlobalCT = (packed and 0x80) != 0
        val globalCTSize = 1 shl ((packed and 0x07) + 1)
        val globalCT = if (hasGlobalCT) readColorTable(globalCTSize) else IntArray(0)

        var delayMs = DEFAULT_DELAY_MS
        var disposalMethod = 0
        var hasTransparency = false
        var transparentIndex = -1

        val canvas = IntArray(logicalW * logicalH)
        var previousCanvas = IntArray(logicalW * logicalH)
        val frames = mutableListOf<DecodedGifFrame>()

        while (pos < bytes.size && frames.size < maxFrames) {
            when (readU8()) {
                0x3B -> break // Trailer
                0x21 -> { // Extension
                    val label = readU8()
                    if (label == 0xF9) { // Graphic Control Extension
                        val blockSize = readU8()
                        if (blockSize >= 4) {
                            val gcPacked = readU8()
                            disposalMethod = (gcPacked shr 2) and 0x07
                            hasTransparency = (gcPacked and 0x01) != 0
                            val delayCs = readU16()
                            delayMs = if (delayCs <= 1) DEFAULT_DELAY_MS else (delayCs * 10L)
                            transparentIndex = readU8()
                            // Skip trailing bytes in GCE
                            val extra = blockSize - 4
                            if (extra > 0) pos = min(pos + extra, bytes.size)
                        }
                        readSubBlocks()
                    } else {
                        readSubBlocks()
                    }
                }
                0x2C -> { // Image Descriptor
                    val left = readU16()
                    val top = readU16()
                    val imgW = readU16()
                    val imgH = readU16()
                    val imgPacked = readU8()
                    val hasLocalCT = (imgPacked and 0x80) != 0
                    val interlace = (imgPacked and 0x40) != 0
                    val localCTSize = 1 shl ((imgPacked and 0x07) + 1)
                    val colorTable = if (hasLocalCT) readColorTable(localCTSize) else globalCT

                    val minCodeSize = readU8()
                    val lzwData = readSubBlocks()
                    if (imgW <= 0 || imgH <= 0 || minCodeSize !in 2..11 || colorTable.isEmpty()) {
                        delayMs = DEFAULT_DELAY_MS
                        disposalMethod = 0
                        hasTransparency = false
                        transparentIndex = -1
                        continue
                    }

                    val indices = decodeLzw(lzwData, minCodeSize, imgW * imgH)
                    if (disposalMethod == 3) {
                        previousCanvas = canvas.copyOf()
                    }

                    // Render decoded image descriptor onto logical canvas
                    val passOffsets = intArrayOf(0, 4, 2, 1)
                    val passSteps = intArrayOf(8, 8, 4, 2)
                    var srcIdx = 0
                    if (interlace) {
                        for (pass in 0..3) {
                            var y = passOffsets[pass]
                            while (y < imgH) {
                                val cy = top + y
                                if (cy in 0 until logicalH) {
                                    for (x in 0 until imgW) {
                                        val cx = left + x
                                        val ci = if (srcIdx < indices.size) indices[srcIdx] else 0
                                        srcIdx++
                                        if (cx in 0 until logicalW && (!hasTransparency || ci != transparentIndex)) {
                                            if (ci in colorTable.indices) {
                                                canvas[cy * logicalW + cx] = colorTable[ci]
                                            }
                                        }
                                    }
                                } else {
                                    srcIdx += imgW
                                }
                                y += passSteps[pass]
                            }
                        }
                    } else {
                        for (y in 0 until imgH) {
                            val cy = top + y
                            for (x in 0 until imgW) {
                                val cx = left + x
                                val ci = if (srcIdx < indices.size) indices[srcIdx] else 0
                                srcIdx++
                                if (cy in 0 until logicalH && cx in 0 until logicalW) {
                                    if (!hasTransparency || ci != transparentIndex) {
                                        if (ci in colorTable.indices) {
                                            canvas[cy * logicalW + cx] = colorTable[ci]
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val snapshot = if (logicalW > MAX_DIMENSION || logicalH > MAX_DIMENSION) {
                        downsampleNearest(canvas, logicalW, logicalH, MAX_DIMENSION)
                    } else {
                        canvas.copyOf()
                    }
                    frames.add(DecodedGifFrame(pixels = snapshot, delayMs = delayMs.coerceIn(20L, 5000L)))

                    // Apply disposal method for next frame
                    when (disposalMethod) {
                        2 -> { // Restore to transparent background within sub-rect
                            for (y in top until min(top + imgH, logicalH)) {
                                if (y < 0) continue
                                for (x in left until min(left + imgW, logicalW)) {
                                    if (x >= 0) canvas[y * logicalW + x] = 0
                                }
                            }
                        }
                        3 -> { // Restore to previous canvas
                            previousCanvas.copyInto(canvas)
                        }
                    }
                    delayMs = DEFAULT_DELAY_MS
                    disposalMethod = 0
                    hasTransparency = false
                    transparentIndex = -1
                }
                else -> break
            }
        }

        if (frames.isEmpty()) return null
        val (outW, outH) = scaledDimensions(logicalW, logicalH, MAX_DIMENSION)
        val totalMs = frames.sumOf { it.delayMs }.coerceAtLeast(1L)
        return DecodedGifSequence(outW, outH, frames, totalMs)
    }

    private fun scaledDimensions(w: Int, h: Int, maxDim: Int): Pair<Int, Int> {
        if (w <= maxDim && h <= maxDim) return w to h
        return if (w >= h) {
            maxDim to (h * maxDim / w).coerceAtLeast(1)
        } else {
            (w * maxDim / h).coerceAtLeast(1) to maxDim
        }
    }

    private fun downsampleNearest(src: IntArray, w: Int, h: Int, maxDim: Int): IntArray {
        val (nw, nh) = scaledDimensions(w, h, maxDim)
        val dst = IntArray(nw * nh)
        for (y in 0 until nh) {
            val sy = (y * h) / nh
            for (x in 0 until nw) {
                val sx = (x * w) / nw
                dst[y * nw + x] = src[sy * w + sx]
            }
        }
        return dst
    }

    private fun decodeLzw(data: ByteArray, minCodeSize: Int, pixelCount: Int): IntArray {
        val out = IntArray(pixelCount)
        val clearCode = 1 shl minCodeSize
        val endCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var available = clearCode + 2
        val maxStack = 4096

        val prefix = IntArray(maxStack)
        val suffix = IntArray(maxStack)
        val stack = IntArray(maxStack + 1)

        for (i in 0 until clearCode) {
            prefix[i] = 0
            suffix[i] = i
        }

        var bitPos = 0
        val totalBits = data.size * 8
        fun nextCode(): Int {
            if (bitPos + codeSize > totalBits) return endCode
            var code = 0
            var shift = 0
            var remaining = codeSize
            while (remaining > 0) {
                val byteIdx = bitPos ushr 3
                val bitOff = bitPos and 7
                val bitsInByte = min(8 - bitOff, remaining)
                val mask = (1 shl bitsInByte) - 1
                code = code or (((data[byteIdx].toInt() ushr bitOff) and mask) shl shift)
                shift += bitsInByte
                bitPos += bitsInByte
                remaining -= bitsInByte
            }
            return code
        }

        var top = 0
        var first = 0
        var oldCode = -1
        var outIdx = 0

        while (outIdx < pixelCount) {
            if (top == 0) {
                val code = nextCode()
                if (code == endCode) break
                if (code == clearCode) {
                    codeSize = minCodeSize + 1
                    available = clearCode + 2
                    oldCode = -1
                    continue
                }
                if (oldCode == -1) {
                    if (code >= maxStack) break
                    out[outIdx++] = suffix[code]
                    oldCode = code
                    first = code
                    continue
                }
                val inCode = code
                var cur = code
                if (cur >= available) {
                    stack[top++] = first
                    cur = oldCode
                }
                while (cur >= clearCode && cur < maxStack && top < maxStack) {
                    stack[top++] = suffix[cur]
                    cur = prefix[cur]
                }
                if (cur >= maxStack) break
                first = suffix[cur]
                stack[top++] = first
                if (available < maxStack) {
                    prefix[available] = oldCode
                    suffix[available] = first
                    available++
                    if ((available and (available - 1)) == 0 && available < maxStack && codeSize < 12) {
                        codeSize++
                    }
                }
                oldCode = inCode
            }
            top--
            out[outIdx++] = stack[top]
        }
        return out
    }
}
