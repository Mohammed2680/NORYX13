package com.videomix.android.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.videomix.android.domain.SavedAudioEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class DeviceAudioTrack(
    val entry: SavedAudioEntry,
    val formatLabel: String,
    val artist: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val isFromDeviceStore: Boolean = false
)

object DeviceAudioRepository {

    val SUPPORTED_EXTENSIONS: Set<String> = setOf(
        "mp3", "m4a", "aac", "wav", "ogg", "oga", "opus", "flac", "amr", "3gp", "m4b", "webm", "wma"
    )

    fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Pure helper to decide whether a MediaStore row should be included as a selectable local track.
     * Deliberately does NOT require IS_MUSIC == 1 so voice recordings, WhatsApp/Telegram clips,
     * downloaded MP3/M4A/AAC/WAV/OGG files, and VideoMix exports are all surfaced.
     */
    fun isSupportedAudioRow(
        displayName: String?,
        mimeType: String?,
        sizeBytes: Long
    ): Boolean {
        if (sizeBytes <= 0L) return false
        val ext = displayName?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.trim()
            .orEmpty()
        if (ext.isNotEmpty() && ext in SUPPORTED_EXTENSIONS) return true
        val mime = mimeType?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (mime.startsWith("audio/")) return true
        return false
    }

    /**
     * Resolves a concise uppercase format badge (MP3, M4A, AAC, WAV, OGG, etc.).
     * Never returns "<unknown>".
     */
    fun resolveAudioFormatLabel(
        displayName: String?,
        mimeType: String? = null,
        uriString: String? = null
    ): String {
        val nameExt = displayName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.trim()
            .orEmpty()
        if (nameExt in SUPPORTED_EXTENSIONS) {
            return normalizeExtLabel(nameExt)
        }

        val mime = mimeType?.lowercase(Locale.ROOT)?.trim().orEmpty()
        when {
            mime.contains("mpeg") || mime.contains("mp3") -> return "MP3"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("x-m4a") -> return "M4A"
            mime.contains("aac") -> return "AAC"
            mime.contains("wav") || mime.contains("x-wav") -> return "WAV"
            mime.contains("ogg") || mime.contains("vorbis") -> return "OGG"
            mime.contains("opus") -> return "OPUS"
            mime.contains("flac") -> return "FLAC"
            mime.contains("amr") -> return "AMR"
            mime.contains("3gpp") -> return "3GP"
            mime.contains("webm") -> return "WEBM"
        }

        val uriPathExt = uriString
            ?.substringBefore('?')
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.trim()
            .orEmpty()
        if (uriPathExt in SUPPORTED_EXTENSIONS) {
            return normalizeExtLabel(uriPathExt)
        }

        return "AUDIO"
    }

    private fun normalizeExtLabel(ext: String): String = when (ext) {
        "oga" -> "OGG"
        "m4b" -> "M4A"
        else -> ext.uppercase(Locale.ROOT)
    }

    /**
     * Removes missing or MediaStore placeholder "<unknown>" artist values.
     */
    fun sanitizeArtist(rawArtist: String?): String? {
        val cleaned = rawArtist?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase(Locale.ROOT)
        if (lower == "<unknown>" || lower == "unknown" || lower == "null") return null
        return cleaned
    }

    /**
     * Strips known audio file extensions from display names for cleaner list titles.
     */
    fun cleanDisplayTitle(rawName: String?, fallback: String = "Audio Track"): String {
        val trimmed = rawName?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallback
        val dot = trimmed.lastIndexOf('.')
        if (dot > 0) {
            val ext = trimmed.substring(dot + 1).lowercase(Locale.ROOT)
            if (ext in SUPPORTED_EXTENSIONS) {
                return trimmed.substring(0, dot).trim().ifEmpty { trimmed }
            }
        }
        return trimmed
    }

    suspend fun queryDeviceAudioTracks(context: Context): List<DeviceAudioTrack> =
        withContext(Dispatchers.IO) {
            if (!hasAudioPermission(context)) return@withContext emptyList()

            val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.DISPLAY_NAME)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.SIZE)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.DATE_ADDED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Audio.Media.RELATIVE_PATH)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.IS_TRASHED)
                }
            }.toTypedArray()

            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media._ID} DESC"

            val results = mutableListOf<DeviceAudioTrack>()
            val seenUris = HashSet<String>()

            runCatching {
                context.contentResolver.query(
                    collection,
                    projection,
                    null,
                    null,
                    sortOrder
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    val displayIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                    val titleIdx = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                    val durationIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                    val artistIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                    val dateIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                    val relPathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else -1
                    val trashedIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.IS_TRASHED)
                    } else -1

                    while (cursor.moveToNext()) {
                        if (trashedIdx >= 0 && cursor.getInt(trashedIdx) != 0) continue
                        val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                        val displayName = if (displayIdx >= 0) cursor.getString(displayIdx) else null
                        val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
                        val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                        val sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L

                        // Allow files where MediaStore hasn't populated SIZE yet if mime/ext matches
                        val validRow = if (sizeBytes > 0L) {
                            isSupportedAudioRow(displayName ?: title, mimeType, sizeBytes)
                        } else {
                            isSupportedAudioRow(displayName ?: title, mimeType, 1L)
                        }
                        if (!validRow) continue

                        val uri = ContentUris.withAppendedId(collection, id).toString()
                        if (!seenUris.add(uri)) continue

                        val durationMs = if (durationIdx >= 0) cursor.getLong(durationIdx).coerceAtLeast(0L) else 0L
                        val artist = if (artistIdx >= 0) sanitizeArtist(cursor.getString(artistIdx)) else null
                        val dateAddedMs = if (dateIdx >= 0) cursor.getLong(dateIdx) * 1000L else System.currentTimeMillis()
                        val relPath = if (relPathIdx >= 0) cursor.getString(relPathIdx).orEmpty().lowercase(Locale.ROOT) else ""

                        val rawName = displayName?.takeIf { it.isNotBlank() }
                            ?: title?.takeIf { it.isNotBlank() }
                            ?: "Audio_$id"
                        val cleanName = cleanDisplayTitle(rawName)
                        val formatLabel = resolveAudioFormatLabel(displayName ?: title, mimeType, uri)
                        val looksLikeVoiceover = relPath.contains("record") ||
                            cleanName.contains("voice", ignoreCase = true) ||
                            cleanName.contains("record", ignoreCase = true)

                        results += DeviceAudioTrack(
                            entry = SavedAudioEntry(
                                uriString = uri,
                                name = cleanName,
                                durationMs = durationMs,
                                isVoiceover = looksLikeVoiceover,
                                addedAtEpochMs = dateAddedMs
                            ),
                            formatLabel = formatLabel,
                            artist = artist,
                            mimeType = mimeType,
                            sizeBytes = sizeBytes,
                            isFromDeviceStore = true
                        )
                    }
                }
            }

            results
        }
}
