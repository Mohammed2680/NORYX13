package com.videomix.android.export

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.videomix.android.data.CodecCapabilities
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.ExportCodec
import com.videomix.android.domain.MediaProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.roundToInt

enum class ExportJobStatus {
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class ExportJobState(
    val id: String,
    val projectName: String,
    val status: ExportJobStatus,
    val progress: Float = 0f,
    val startedAtMs: Long = System.currentTimeMillis(),
    val finishedAtMs: Long? = null,
    val encoderLabel: String? = null,
    val errorMessage: String? = null,
    val outputProject: MediaProject? = null,
    val estimatedSeconds: Int = 10
) {
    val etaSeconds: Int?
        get() {
            if (status != ExportJobStatus.RUNNING) return null
            if (progress < 0.05f) return estimatedSeconds
            val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000.0).coerceAtLeast(1.0)
            val totalEst = elapsedSec / progress.toDouble()
            return (totalEst - elapsedSec).roundToInt().coerceAtLeast(1)
        }
}

/**
 * Process-wide singleton coordinating background foreground-service exports,
 * duplicate-job protection, progress state, cancellation, and retry.
 *
 * Note: Media3 Transformer does not expose a native mid-encode pause/resume API,
 * so VideoMix honestly provides Cancel and Retry instead of a simulated Pause button.
 */
object ExportManager {
    private val _jobs = MutableStateFlow<List<ExportJobState>>(emptyList())
    val jobs: StateFlow<List<ExportJobState>> = _jobs.asStateFlow()

    private val _savedProjectTick = MutableStateFlow(0L)
    val savedProjectTick: StateFlow<Long> = _savedProjectTick.asStateFlow()

    private val draftsByJobId = mutableMapOf<String, EditorDraft>()

    @Volatile
    private var activeCancelHandler: (() -> Unit)? = null

    fun hasActiveExport(): Boolean =
        _jobs.value.any { it.status == ExportJobStatus.RUNNING }

    fun activeJob(): ExportJobState? =
        _jobs.value.firstOrNull { it.status == ExportJobStatus.RUNNING }

    fun estimateExportDurationSeconds(draft: EditorDraft): Int {
        val durationSec = (draft.outputDurationMs / 1000.0).coerceAtLeast(1.0)
        val first = draft.clips.firstOrNull()
        val (w, h) = if (first != null) draft.targetCanvasSize(first.width, first.height) else (1280 to 720)
        val pixelsFactor = ((w * h) / (1280.0 * 720.0)).coerceIn(0.45, 5.0)
        val fpsFactor = (draft.fps / 30.0).coerceIn(0.75, 2.2)
        val caps = CodecCapabilities.get()
        val useHevc = draft.exportCodec == ExportCodec.H265 && caps.supportsHevcEncoder
        val activeDetail = if (useHevc) caps.h265 else caps.h264
        val codecFactor = when {
            activeDetail?.isHardwareAccelerated == true -> if (useHevc) 0.95 else 0.70
            useHevc -> 2.1
            else -> 1.45
        }
        val effectsFactor = 1.0 +
            (if (draft.clips.any { it.chromaKey.enabled }) 0.35 else 0.0) +
            (if (draft.effects.isNotEmpty()) 0.12 else 0.0) +
            (if (draft.captions.isNotEmpty()) 0.08 else 0.0) +
            (if (draft.overlayText.isNotBlank()) 0.08 else 0.0)
        return (durationSec * pixelsFactor * fpsFactor * codecFactor * effectsFactor + 2.0)
            .roundToInt()
            .coerceIn(3, 1800)
    }

    /**
     * Enqueues and launches the foreground export service.
     * Returns false if another export is already running or the draft has no clips.
     */
    fun startExport(context: Context, draft: EditorDraft): Boolean {
        if (draft.clips.isEmpty()) return false
        if (hasActiveExport()) return false

        val jobId = "exp-${UUID.randomUUID().toString().take(8)}"
        val snapshot = draft.copy(name = draft.name.trim().ifEmpty { "VideoMix" })
        draftsByJobId[jobId] = snapshot

        val estSec = estimateExportDurationSeconds(snapshot)
        val job = ExportJobState(
            id = jobId,
            projectName = snapshot.name,
            status = ExportJobStatus.RUNNING,
            progress = 0f,
            estimatedSeconds = estSec
        )
        _jobs.update { current -> (listOf(job) + current).take(8) }

        val intent = Intent(context.applicationContext, VideoExportService::class.java).apply {
            action = VideoExportService.ACTION_START
            putExtra(VideoExportService.EXTRA_JOB_ID, jobId)
        }
        ContextCompat.startForegroundService(context.applicationContext, intent)
        return true
    }

    fun retryJob(context: Context, jobId: String): Boolean {
        if (hasActiveExport()) return false
        val draft = draftsByJobId[jobId] ?: return false
        dismissJob(jobId)
        return startExport(context, draft)
    }

    fun consumeDraft(jobId: String): EditorDraft? = draftsByJobId[jobId]

    fun registerCancelHandler(handler: (() -> Unit)?) {
        activeCancelHandler = handler
    }

    fun cancelActive(context: Context) {
        val active = activeJob() ?: return
        cancelJob(context, active.id)
    }

    fun cancelJob(context: Context, jobId: String) {
        activeCancelHandler?.invoke()
        val intent = Intent(context.applicationContext, VideoExportService::class.java).apply {
            action = VideoExportService.ACTION_CANCEL
            putExtra(VideoExportService.EXTRA_JOB_ID, jobId)
        }
        runCatching { context.applicationContext.startService(intent) }
        markCancelled(jobId)
    }

    fun updateProgress(jobId: String, progress: Float) {
        _jobs.update { list ->
            list.map { job ->
                if (job.id == jobId && job.status == ExportJobStatus.RUNNING) {
                    job.copy(progress = progress.coerceIn(0f, 0.99f))
                } else {
                    job
                }
            }
        }
    }

    fun markCompleted(jobId: String, project: MediaProject, encoderLabel: String) {
        _jobs.update { list ->
            list.map { job ->
                if (job.id == jobId) {
                    job.copy(
                        status = ExportJobStatus.COMPLETED,
                        progress = 1f,
                        finishedAtMs = System.currentTimeMillis(),
                        encoderLabel = encoderLabel,
                        outputProject = project,
                        errorMessage = null
                    )
                } else {
                    job
                }
            }
        }
        _savedProjectTick.update { it + 1L }
    }

    fun markFailed(jobId: String, message: String) {
        _jobs.update { list ->
            list.map { job ->
                if (job.id == jobId && job.status == ExportJobStatus.RUNNING) {
                    job.copy(
                        status = ExportJobStatus.FAILED,
                        finishedAtMs = System.currentTimeMillis(),
                        errorMessage = message
                    )
                } else {
                    job
                }
            }
        }
    }

    fun markCancelled(jobId: String) {
        _jobs.update { list ->
            list.map { job ->
                if (job.id == jobId && job.status == ExportJobStatus.RUNNING) {
                    job.copy(
                        status = ExportJobStatus.CANCELLED,
                        finishedAtMs = System.currentTimeMillis()
                    )
                } else {
                    job
                }
            }
        }
    }

    fun dismissJob(jobId: String) {
        _jobs.update { list -> list.filterNot { it.id == jobId && it.status != ExportJobStatus.RUNNING } }
        if (_jobs.value.none { it.id == jobId }) {
            draftsByJobId.remove(jobId)
        }
    }

    fun clearFinished() {
        val activeIds = _jobs.value.filter { it.status == ExportJobStatus.RUNNING }.map { it.id }.toSet()
        _jobs.update { list -> list.filter { it.status == ExportJobStatus.RUNNING } }
        draftsByJobId.keys.retainAll(activeIds)
    }
}
