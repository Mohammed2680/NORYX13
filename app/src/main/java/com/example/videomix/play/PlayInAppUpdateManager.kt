package com.example.videomix.play

import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.isFlexibleUpdateAllowed
import com.google.android.play.core.ktx.isImmediateUpdateAllowed

/**
 * Clean scaffolding around Google Play In-App Updates supporting both
 * [AppUpdateType.FLEXIBLE] and [AppUpdateType.IMMEDIATE] update flows.
 *
 * Safe on emulators and sideloaded builds where the Play Store is unavailable.
 */
class PlayInAppUpdateManager(
    context: Context
) {
    private val appUpdateManager: AppUpdateManager =
        AppUpdateManagerFactory.create(context.applicationContext)

    private var installStateListener: InstallStateUpdatedListener? = null

    sealed interface UpdateCheckResult {
        data class Available(
            val info: AppUpdateInfo,
            val recommendedType: Int
        ) : UpdateCheckResult

        data object DownloadedReadyToInstall : UpdateCheckResult
        data object UpToDate : UpdateCheckResult
        data class Unavailable(val cause: Throwable?) : UpdateCheckResult
    }

    /**
     * Checks Google Play for an available update and registers a flexible download listener
     * when [onFlexibleDownloaded] is provided.
     */
    fun checkForUpdate(
        preferredType: Int = AppUpdateType.FLEXIBLE,
        onFlexibleDownloaded: (() -> Unit)? = null,
        onResult: (UpdateCheckResult) -> Unit = {}
    ) {
        if (onFlexibleDownloaded != null) {
            registerInstallListener(onFlexibleDownloaded)
        }

        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        onResult(UpdateCheckResult.DownloadedReadyToInstall)
                    }

                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                        val resolvedType = resolveUpdateType(info, preferredType)
                        if (resolvedType != null) {
                            onResult(UpdateCheckResult.Available(info, resolvedType))
                        } else {
                            onResult(UpdateCheckResult.UpToDate)
                        }
                    }

                    else -> {
                        onResult(UpdateCheckResult.UpToDate)
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.d(TAG, "In-app update check skipped: ${error.message}")
                onResult(UpdateCheckResult.Unavailable(error))
            }
    }

    /**
     * Starts an in-app update using the modern Activity Result API introduced in app-update 2.1.0.
     */
    fun startUpdateFlow(
        info: AppUpdateInfo,
        updateType: Int,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ): Boolean = runCatching {
        val options = AppUpdateOptions.defaultOptions(updateType)
        appUpdateManager.startUpdateFlowForResult(info, launcher, options)
    }.onFailure { error ->
        Log.w(TAG, "Could not launch in-app update flow: ${error.message}")
    }.getOrDefault(false)

    /**
     * Resumes an interrupted immediate update or notifies if a flexible update finished downloading.
     */
    fun resumeIfInProgress(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onFlexibleDownloaded: () -> Unit
    ) {
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        onFlexibleDownloaded()
                    }

                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        startUpdateFlow(info, AppUpdateType.IMMEDIATE, launcher)
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.d(TAG, "Resume update check skipped: ${error.message}")
            }
    }

    /**
     * Triggers restart/install once a flexible update reaches [InstallStatus.DOWNLOADED].
     */
    fun completeFlexibleUpdate() {
        appUpdateManager.completeUpdate()
    }

    fun registerInstallListener(onFlexibleDownloaded: () -> Unit) {
        unregisterInstallListener()
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                onFlexibleDownloaded()
            }
        }
        installStateListener = listener
        appUpdateManager.registerListener(listener)
    }

    fun unregisterInstallListener() {
        installStateListener?.let { appUpdateManager.unregisterListener(it) }
        installStateListener = null
    }

    fun dispose() {
        unregisterInstallListener()
    }

    private fun resolveUpdateType(info: AppUpdateInfo, preferredType: Int): Int? = when {
        preferredType == AppUpdateType.IMMEDIATE && info.isImmediateUpdateAllowed -> AppUpdateType.IMMEDIATE
        preferredType == AppUpdateType.FLEXIBLE && info.isFlexibleUpdateAllowed -> AppUpdateType.FLEXIBLE
        info.isFlexibleUpdateAllowed -> AppUpdateType.FLEXIBLE
        info.isImmediateUpdateAllowed -> AppUpdateType.IMMEDIATE
        else -> null
    }

    companion object {
        private const val TAG = "PlayInAppUpdate"
    }
}
