package com.videomix.android.data

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Lightweight AAC (.m4a) voiceover recorder using platform MediaRecorder.
 * Caller must ensure RECORD_AUDIO permission is granted before calling [start].
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    val currentOutputFile: File?
        get() = outputFile

    val elapsedMs: Long
        get() = if (recorder != null) (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L) else 0L

    fun start(): Result<File> = runCatching {
        cancel()
        val dir = File(context.cacheDir, "voiceovers").apply { mkdirs() }
        val file = File(dir, "voiceover_${System.currentTimeMillis()}.m4a")

        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = instance
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            file
        } catch (t: Throwable) {
            runCatching { instance.reset() }
            runCatching { instance.release() }
            file.delete()
            throw t
        }
    }

    fun stop(): File? {
        val instance = recorder ?: return null
        val file = outputFile
        recorder = null
        return try {
            instance.stop()
            if (file != null && file.exists() && file.length() > 0L) file else null
        } catch (_: Throwable) {
            file?.delete()
            null
        } finally {
            runCatching { instance.reset() }
            runCatching { instance.release() }
            outputFile = null
            startedAtMs = 0L
        }
    }

    fun cancel() {
        val instance = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        startedAtMs = 0L
        if (instance != null) {
            runCatching { instance.stop() }
            runCatching { instance.reset() }
            runCatching { instance.release() }
        }
        file?.delete()
    }
}
