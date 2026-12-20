package com.videomix.android.data

import com.videomix.android.domain.CaptionAnimation
import com.videomix.android.domain.CaptionItem
import java.util.Locale

/**
 * Parses and formats standard SubRip (.srt) subtitle files.
 */
object SrtParser {

    private val timeLineRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )

    fun parse(rawContent: String, defaultAnimation: CaptionAnimation = CaptionAnimation.FADE_IN): List<CaptionItem> {
        val cleaned = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val blocks = cleaned.split(Regex("""\n{2,}"""))
        val items = mutableListOf<CaptionItem>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timeIdx = lines.indexOfFirst { timeLineRegex.containsMatchIn(it) }
            if (timeIdx < 0) continue
            val match = timeLineRegex.find(lines[timeIdx]) ?: continue

            val startMs = toMillis(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                match.groupValues[4]
            )
            val endMs = toMillis(
                match.groupValues[5],
                match.groupValues[6],
                match.groupValues[7],
                match.groupValues[8]
            )
            if (endMs <= startMs) continue

            val text = lines.drop(timeIdx + 1)
                .joinToString("\n")
                .replace(Regex("""<[^>]+>"""), "")
                .trim()
            if (text.isBlank()) continue

            items.add(
                CaptionItem(
                    text = text.take(160),
                    startMs = startMs,
                    endMs = endMs,
                    animation = defaultAnimation
                )
            )
        }
        return items.sortedBy { it.startMs }
    }

    fun format(captions: List<CaptionItem>): String {
        val sorted = captions.filter { it.text.isNotBlank() && it.endMs > it.startMs }.sortedBy { it.startMs }
        return buildString {
            sorted.forEachIndexed { index, cap ->
                append(index + 1)
                append('\n')
                append(formatTimestamp(cap.startMs))
                append(" --> ")
                append(formatTimestamp(cap.endMs))
                append('\n')
                append(cap.text.trim())
                append("\n\n")
            }
        }
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long {
        val hh = h.toLongOrNull() ?: 0L
        val mm = m.toLongOrNull() ?: 0L
        val ss = s.toLongOrNull() ?: 0L
        val millis = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return ((hh * 3600L) + (mm * 60L) + ss) * 1000L + millis
    }

    private fun formatTimestamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val h = safe / 3_600_000L
        val m = (safe % 3_600_000L) / 60_000L
        val s = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, millis)
    }
}
