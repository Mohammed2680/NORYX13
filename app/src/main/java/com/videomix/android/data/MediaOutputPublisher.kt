package com.videomix.android.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.Locale

data class PublishedMedia(
    val filePath: String,
    val contentUri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val isAudio: Boolean
)

/**
 * Publishes staged exports into user-visible Movies/VideMix or Music/VideMix.
 * Uses MediaStore with IS_PENDING on Android 10+ (API 29+) and returns real
 * content:// URIs so playback, sharing, and Recent Work remain valid on Android 10-16.
 */
object MediaOutputPublisher {

    suspend fun publishAll(context: Context, stagedFiles: List<File>): List<PublishedMedia> =
        withContext(Dispatchers.IO) {
            if (stagedFiles.isEmpty()) return@withContext emptyList()
            val results = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                publishWithMediaStore(context, stagedFiles)
            } else {
                publishLegacy(context, stagedFiles)
            }
            // Delete private staged files only after public publishing succeeds.
            stagedFiles.forEach { file ->
                if (results.none { it.filePath == file.absolutePath }) {
                    runCatching { if (file.exists()) file.delete() }
                }
            }
            results
        }

    private fun publishWithMediaStore(context: Context, stagedFiles: List<File>): List<PublishedMedia> {
        val resolver = context.contentResolver
        val inserted = mutableListOf<Uri>()
        val results = mutableListOf<PublishedMedia>()

        try {
            for (source in stagedFiles) {
                require(source.isFile && source.length() > 0L) {
                    "Output file is missing or empty."
                }
                val mimeType = mimeTypeFor(source)
                val isAudio = mimeType.startsWith("audio/")
                val relativePath = if (isAudio) {
                    "${Environment.DIRECTORY_MUSIC}/VideMix/"
                } else {
                    "${Environment.DIRECTORY_MOVIES}/VideMix/"
                }
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    if (isAudio) {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    }
                } else {
                    throw IOException("MediaStore unavailable")
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val uri = resolver.insert(collection, values)
                    ?: throw IOException("MediaStore could not create export entry.")
                inserted.add(uri)

                val outStream = resolver.openOutputStream(uri, "w")
                    ?: throw IOException("MediaStore could not open output stream.")
                val size = source.length()
                outStream.use { target ->
                    FileInputStream(source).use { input ->
                        input.copyTo(target)
                    }
                }

                results.add(
                    PublishedMedia(
                        filePath = "$relativePath${source.name}",
                        contentUri = uri,
                        displayName = source.name,
                        sizeBytes = size,
                        isAudio = isAudio
                    )
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                for (uri in inserted) {
                    val updated = resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null
                    )
                    if (updated <= 0) {
                        throw IOException("MediaStore failed to finalize export.")
                    }
                }
            }
            return results
        } catch (error: Exception) {
            inserted.asReversed().forEach { uri ->
                runCatching { resolver.delete(uri, null, null) }
            }
            throw error
        }
    }

    @Suppress("DEPRECATION")
    private fun publishLegacy(context: Context, stagedFiles: List<File>): List<PublishedMedia> {
        val created = mutableListOf<File>()
        try {
            return stagedFiles.map { source ->
                require(source.isFile && source.length() > 0L) {
                    "Output file is missing or empty."
                }
                val mimeType = mimeTypeFor(source)
                val isAudio = mimeType.startsWith("audio/")
                val publicDirName = if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
                val root = Environment.getExternalStoragePublicDirectory(publicDirName)
                val dir = File(root, "VideMix")
                if (!dir.exists() && !dir.mkdirs()) {
                    throw IOException("Could not create VideMix folder.")
                }
                val target = File(dir, source.name)
                FileInputStream(source).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                created.add(target)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(target.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    target
                )
                PublishedMedia(
                    filePath = target.absolutePath,
                    contentUri = uri,
                    displayName = target.name,
                    sizeBytes = target.length(),
                    isAudio = isAudio
                )
            }
        } catch (error: Exception) {
            created.forEach { runCatching { it.delete() } }
            throw error
        }
    }

    fun mimeTypeFor(file: File): String {
        val ext = file.extension.lowercase(Locale.ROOT)
        return when (ext) {
            "mp4" -> "video/mp4"
            "m4a" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "mov" -> "video/quicktime"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        }
    }
}
