package com.videomix.android.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.videomix.android.MainActivity
import com.videomix.android.R
import com.videomix.android.data.MediaEngine
import com.videomix.android.data.PreferencesRepository
import com.videomix.android.domain.MediaProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Play-Policy-compliant Foreground Service executing Media3 video exports
 * even when the user switches apps or navigates back to Home.
 */
class VideoExportService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeExportJob: Job? = null
    private var activeJobId: String? = null
    private var mediaEngine: MediaEngine? = null
    private var lastNotifyMs: Long = 0L
    private var lastNotifyPct: Int = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
        mediaEngine = MediaEngine(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val targetId = intent.getStringExtra(EXTRA_JOB_ID) ?: activeJobId
                val hadActiveJob = activeExportJob?.isActive == true
                mediaEngine?.cancelActive()
                activeExportJob?.cancel()
                if (targetId != null && hadActiveJob) {
                    ExportManager.markCancelled(targetId)
                    postFinishedNotification(
                        title = getString(R.string.app_name),
                        text = localizedStatus("تم إلغاء التصدير", "Export cancelled")
                    )
                }
                stopForegroundSafely()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID)
                if (jobId.isNullOrBlank()) {
                    startForegroundCompat(
                        NOTIFICATION_PROGRESS_ID,
                        buildProgressNotification(
                            jobId = "invalid",
                            projectName = getString(R.string.app_name),
                            pct = 0,
                            statusText = localizedStatus("جارٍ الإغلاق...", "Closing...")
                        )
                    )
                    stopForegroundSafely()
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (activeExportJob?.isActive == true && activeJobId != jobId) {
                    // Duplicate guard: ignore overlapping start commands
                    return START_NOT_STICKY
                }
                val draft = ExportManager.consumeDraft(jobId)
                if (draft == null) {
                    startForegroundCompat(
                        NOTIFICATION_PROGRESS_ID,
                        buildProgressNotification(
                            jobId = jobId,
                            projectName = getString(R.string.app_name),
                            pct = 0,
                            statusText = localizedStatus("تعذر بدء التصدير", "Unable to start export")
                        )
                    )
                    ExportManager.markFailed(
                        jobId,
                        localizedStatus("تعذر العثور على بيانات المشروع", "Project draft unavailable")
                    )
                    stopForegroundSafely()
                    stopSelf()
                    return START_NOT_STICKY
                }
                activeJobId = jobId
                lastNotifyPct = -1
                lastNotifyMs = 0L

                val initialNotif = buildProgressNotification(
                    jobId = jobId,
                    projectName = draft.name,
                    pct = 0,
                    statusText = localizedStatus("جارٍ تجهيز التصدير...", "Preparing export...")
                )
                startForegroundCompat(NOTIFICATION_PROGRESS_ID, initialNotif)

                ExportManager.registerCancelHandler {
                    mediaEngine?.cancelActive()
                    activeExportJob?.cancel()
                }

                activeExportJob = serviceScope.launch {
                    try {
                        val engine = mediaEngine ?: MediaEngine(applicationContext).also { mediaEngine = it }
                        val result = engine.exportEditorDraft(draft) { progress ->
                            ExportManager.updateProgress(jobId, progress)
                            val pct = (progress * 100f).toInt().coerceIn(0, 99)
                            val now = System.currentTimeMillis()
                            if (pct - lastNotifyPct >= 3 || now - lastNotifyMs >= 700L) {
                                lastNotifyPct = pct
                                lastNotifyMs = now
                                val statusText = localizedStatus(
                                    "جارٍ التصدير · $pct%",
                                    "Exporting · $pct%"
                                )
                                notifyProgress(
                                    buildProgressNotification(jobId, draft.name, pct, statusText)
                                )
                            }
                        }
                        val out = result.outputs.firstOrNull()
                        if (out != null) {
                            val project = MediaProject(
                                path = out.filePath,
                                contentUri = out.contentUri.toString(),
                                name = out.displayName,
                                createdAtEpochMs = System.currentTimeMillis(),
                                isAudio = out.isAudio,
                                durationMs = draft.outputDurationMs,
                                sizeBytes = out.sizeBytes
                            )
                            persistExportedProject(project)
                            ExportManager.markCompleted(jobId, project, result.encoderLabel)
                            postFinishedNotification(
                                title = draft.name,
                                text = localizedStatus(
                                    "اكتمل التصدير · ${out.displayName}",
                                    "Export complete · ${out.displayName}"
                                )
                            )
                        } else {
                            ExportManager.markFailed(
                                jobId,
                                localizedStatus("لم يتم إنشاء ملف إخراج", "No output file generated")
                            )
                            postFinishedNotification(
                                title = draft.name,
                                text = localizedStatus("فشل التصدير", "Export failed")
                            )
                        }
                    } catch (_: CancellationException) {
                        ExportManager.markCancelled(jobId)
                    } catch (err: Exception) {
                        val msg = err.message ?: localizedStatus("فشل التصدير", "Export failed")
                        ExportManager.markFailed(jobId, msg)
                        postFinishedNotification(
                            title = draft.name,
                            text = localizedStatus("فشل التصدير: $msg", "Export failed: $msg")
                        )
                    } finally {
                        ExportManager.registerCancelHandler(null)
                        activeJobId = null
                        stopForegroundSafely()
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ExportManager.registerCancelHandler(null)
        mediaEngine?.cancelActive()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun persistExportedProject(project: MediaProject) {
        val prefs = PreferencesRepository(applicationContext)
        val key = project.contentUri ?: project.path
        val updated = listOf(project) + prefs.loadProjects().filterNot {
            (it.contentUri ?: it.path) == key
        }
        prefs.saveProjects(updated)
    }

    private fun startForegroundCompat(notificationId: Int, notification: Notification) {
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM -> {
                    startForeground(
                        notificationId,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
                    )
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    startForeground(
                        notificationId,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                }
                else -> {
                    startForeground(notificationId, notification)
                }
            }
        }
    }

    private fun stopForegroundSafely() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS,
            "Video Export Progress",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ongoing progress notifications for background video rendering"
            setShowBadge(false)
        }
        val resultChannel = NotificationChannel(
            CHANNEL_RESULT,
            "Video Export Status",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when a video export finishes, fails, or is cancelled"
        }
        nm.createNotificationChannel(progressChannel)
        nm.createNotificationChannel(resultChannel)
    }

    private fun openAppPendingIntent(): PendingIntent {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelPendingIntent(jobId: String): PendingIntent {
        val cancelIntent = Intent(this, VideoExportService::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_JOB_ID, jobId)
        }
        return PendingIntent.getService(
            this,
            jobId.hashCode(),
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildProgressNotification(
        jobId: String,
        projectName: String,
        pct: Int,
        statusText: String
    ): Notification {
        val cancelLabel = localizedStatus("إلغاء", "Cancel")
        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_videomix)
            .setContentTitle(projectName)
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, pct == 0)
            .setContentIntent(openAppPendingIntent())
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                cancelLabel,
                cancelPendingIntent(jobId)
            )
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun notifyProgress(notification: Notification) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_PROGRESS_ID, notification)
    }

    private fun postFinishedNotification(title: String, text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(this, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_videomix)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(NOTIFICATION_RESULT_ID, notif)
    }

    private fun localizedStatus(ar: String, en: String): String {
        val isAr = PreferencesRepository(applicationContext).loadSettings().language == "ar"
        return if (isAr) ar else en
    }

    companion object {
        const val ACTION_START = "com.videomix.android.action.START_EXPORT"
        const val ACTION_CANCEL = "com.videomix.android.action.CANCEL_EXPORT"
        const val EXTRA_JOB_ID = "extra_job_id"

        private const val CHANNEL_PROGRESS = "videomix_export_progress"
        private const val CHANNEL_RESULT = "videomix_export_result"
        private const val NOTIFICATION_PROGRESS_ID = 4101
        private const val NOTIFICATION_RESULT_ID = 4102
    }
}
