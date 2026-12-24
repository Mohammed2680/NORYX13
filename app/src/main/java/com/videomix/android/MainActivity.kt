package com.videomix.android

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.videomix.android.data.DeviceAudioRepository
import com.videomix.android.domain.AppThemePreference
import com.videomix.android.domain.EditorOrientationMode
import com.videomix.android.domain.MediaProject
import com.videomix.android.domain.ToolKind
import com.videomix.android.export.ExportManager
import com.videomix.android.play.AdMobManager
import com.videomix.android.play.PlayInAppReviewManager
import com.videomix.android.play.PlayInAppUpdateManager
import com.videomix.android.ui.designsystem.VmMotion
import com.videomix.android.ui.l10n.LocalIsArabic
import com.videomix.android.ui.screens.FullEditorScreen
import com.videomix.android.ui.screens.HomeScreen
import com.videomix.android.ui.screens.MediaPreviewScreen
import com.videomix.android.ui.screens.ToolEditorScreen
import com.videomix.android.ui.theme.VideoMixTheme
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object FullEditorRoute

@Serializable
data class ToolRoute(val routeKey: String)

@Serializable
data class PreviewRoute(
    val path: String,
    val contentUri: String?,
    val name: String,
    val createdAtEpochMs: Long,
    val isAudio: Boolean,
    val durationMs: Long,
    val sizeBytes: Long
)

class MainActivity : ComponentActivity() {
    private var inAppUpdateManager: PlayInAppUpdateManager? = null

    private val updateResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) {
            Log.d(TAG, "In-app update flow cancelled or failed (resultCode=${result.resultCode})")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        // Non-blocking background initialization of AdMob SDK (uses test IDs during development)
        AdMobManager.initialize(applicationContext)

        // Safe Play In-App Update check scaffolding (no-op on emulators/sideloaded installs)
        inAppUpdateManager = PlayInAppUpdateManager(this).also { manager ->
            manager.checkForUpdate(
                onFlexibleDownloaded = {
                    Log.d(TAG, "Flexible update downloaded and ready for install")
                }
            )
        }

        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val projects by vm.projects.collectAsStateWithLifecycle()
            val activeDraft by vm.activeDraft.collectAsStateWithLifecycle()
            val draftHistory by vm.draftHistory.collectAsStateWithLifecycle()
            val savedExportTick by ExportManager.savedProjectTick.collectAsStateWithLifecycle()

            val initialAudioPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* Permission result is observed on resume inside audio views */ }

            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (!DeviceAudioRepository.hasAudioPermission(this@MainActivity) &&
                    !vm.prefs.hasRequestedInitialAudioPermission()
                ) {
                    vm.prefs.markInitialAudioPermissionRequested()
                    initialAudioPermissionLauncher.launch(DeviceAudioRepository.requiredAudioPermission())
                }
            }

            androidx.compose.runtime.LaunchedEffect(savedExportTick) {
                vm.refreshProjects()
            }

            val isArabic = settings.language == "ar"
            val darkTheme = when (settings.themePreference) {
                AppThemePreference.SYSTEM -> isSystemInDarkTheme()
                AppThemePreference.LIGHT -> false
                AppThemePreference.DARK -> true
            }
            val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalIsArabic provides isArabic,
                LocalLayoutDirection provides layoutDirection
            ) {
                VideoMixTheme(darkTheme = darkTheme) {
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val isInFullEditor = navBackStackEntry?.destination?.hasRoute<FullEditorRoute>() == true
                    val dirMultiplier = if (isArabic) -1 else 1

                    androidx.compose.runtime.LaunchedEffect(isInFullEditor) {
                        if (isInFullEditor) {
                            applyOrientationMode(vm.prefs.loadEditorSettings().orientationMode)
                        } else {
                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }

                    androidx.compose.runtime.DisposableEffect(isInFullEditor, darkTheme) {
                        val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                        val useLightBars = !isInFullEditor && !darkTheme
                        insetsController.isAppearanceLightStatusBars = useLightBars
                        insetsController.isAppearanceLightNavigationBars = useLightBars
                        onDispose { }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = {
                            fadeIn(VmMotion.standardTween()) + slideInHorizontally(
                                animationSpec = VmMotion.standardTween(),
                                initialOffsetX = { (it * 0.08f * dirMultiplier).toInt() }
                            )
                        },
                        exitTransition = {
                            fadeOut(VmMotion.fastTween())
                        },
                        popEnterTransition = {
                            fadeIn(VmMotion.standardTween())
                        },
                        popExitTransition = {
                            fadeOut(VmMotion.fastTween()) + slideOutHorizontally(
                                animationSpec = VmMotion.standardTween(),
                                targetOffsetX = { (it * 0.08f * dirMultiplier).toInt() }
                            )
                        }
                    ) {
                        composable<HomeRoute> {
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                vm.refreshDrafts()
                            }
                            HomeScreen(
                                settings = settings,
                                projects = projects,
                                activeDraft = activeDraft,
                                draftHistory = draftHistory,
                                onOpenFullEditor = {
                                    vm.stageDraftToOpen(null, autoOpenGallery = false)
                                    navController.navigate(FullEditorRoute)
                                },
                                onCreateProject = { configuredDraft ->
                                    vm.stageDraftToOpen(configuredDraft, autoOpenGallery = true)
                                    navController.navigate(FullEditorRoute)
                                },
                                onResumeDraft = { draft ->
                                    vm.stageDraftToOpen(draft, autoOpenGallery = false)
                                    navController.navigate(FullEditorRoute)
                                },
                                onDiscardActiveDraft = vm::clearActiveDraft,
                                onDuplicateDraft = vm::duplicateDraft,
                                onDeleteDraft = vm::deleteArchivedDraft,
                                onOpenTool = { kind -> navController.navigate(ToolRoute(kind.routeKey)) },
                                onOpenProject = { project ->
                                    navController.navigate(
                                        PreviewRoute(
                                            path = project.path,
                                            contentUri = project.contentUri,
                                            name = project.name,
                                            createdAtEpochMs = project.createdAtEpochMs,
                                            isAudio = project.isAudio,
                                            durationMs = project.durationMs,
                                            sizeBytes = project.sizeBytes
                                        )
                                    )
                                },
                                onShareProject = { project ->
                                    val mime = if (project.isAudio) "audio/*" else "video/*"
                                    vm.shareMedia(project.contentUri, mime, project.name)
                                },
                                onRenameProject = vm::renameProject,
                                onDeleteProject = vm::removeProject,
                                onChangeLanguage = vm::setLanguage,
                                onChangeTheme = vm::setThemePreference
                            )
                        }

                        composable<FullEditorRoute> {
                            val initialDraft = androidx.compose.runtime.remember { vm.consumePendingDraft() }
                            val autoOpenGallery = androidx.compose.runtime.remember { vm.consumePendingAutoOpenGallery() }
                            com.videomix.android.ui.theme.VideoMixEditorDarkTheme {
                                FullEditorScreen(
                                    defaultBitrate = settings.defaultBitrate,
                                    mediaEngine = vm.mediaEngine,
                                    prefs = vm.prefs,
                                    initialDraft = initialDraft,
                                    autoOpenGallery = autoOpenGallery,
                                    onBack = {
                                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        vm.refreshDrafts()
                                        navController.popBackStack()
                                    },
                                onOrientationModeChanged = { mode ->
                                    if (navController.currentBackStackEntry?.destination?.hasRoute<FullEditorRoute>() == true) {
                                        applyOrientationMode(mode)
                                    }
                                },
                                onExported = { exported ->
                                    vm.addProject(exported)
                                    PlayInAppReviewManager.recordSuccessfulExport(this@MainActivity)
                                    PlayInAppReviewManager.maybeRequestReview(this@MainActivity)
                                },
                                onOpenExportedProject = { project ->
                                    navController.navigate(
                                        PreviewRoute(
                                            path = project.path,
                                            contentUri = project.contentUri,
                                            name = project.name,
                                            createdAtEpochMs = project.createdAtEpochMs,
                                            isAudio = project.isAudio,
                                            durationMs = project.durationMs,
                                            sizeBytes = project.sizeBytes
                                        )
                                    )
                                },
                                onShare = { media ->
                                    val mime = if (media.isAudio) "audio/*" else "video/*"
                                    vm.shareMedia(media.contentUri.toString(), mime, media.displayName)
                                },
                                    onShareProject = { project ->
                                        val mime = if (project.isAudio) "audio/*" else "video/*"
                                        vm.shareMedia(project.contentUri, mime, project.name)
                                    }
                                )
                            }
                        }

                        composable<ToolRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<ToolRoute>()
                            val kind = ToolKind.fromRouteKey(route.routeKey)
                            ToolEditorScreen(
                                kind = kind,
                                defaultBitrate = settings.defaultBitrate,
                                mediaEngine = vm.mediaEngine,
                                onBack = { navController.popBackStack() },
                                onExported = { exported ->
                                    vm.addProject(exported)
                                    PlayInAppReviewManager.recordSuccessfulExport(this@MainActivity)
                                    PlayInAppReviewManager.maybeRequestReview(this@MainActivity)
                                },
                                onShare = { media ->
                                    val mime = if (media.isAudio) "audio/*" else "video/*"
                                    vm.shareMedia(media.contentUri.toString(), mime, media.displayName)
                                }
                            )
                        }

                        composable<PreviewRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<PreviewRoute>()
                            val project = MediaProject(
                                path = route.path,
                                contentUri = route.contentUri,
                                name = route.name,
                                createdAtEpochMs = route.createdAtEpochMs,
                                isAudio = route.isAudio,
                                durationMs = route.durationMs,
                                sizeBytes = route.sizeBytes
                            )
                            MediaPreviewScreen(
                                project = project,
                                onBack = { navController.popBackStack() },
                                onShare = { item ->
                                    val mime = if (item.isAudio) "audio/*" else "video/*"
                                    vm.shareMedia(item.contentUri, mime, item.name)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inAppUpdateManager?.resumeIfInProgress(
            launcher = updateResultLauncher,
            onFlexibleDownloaded = {
                Log.d(TAG, "Flexible update waiting to complete install")
            }
        )
    }

    override fun onDestroy() {
        inAppUpdateManager?.dispose()
        inAppUpdateManager = null
        super.onDestroy()
    }

    private fun applyOrientationMode(mode: EditorOrientationMode) {
        requestedOrientation = when (mode) {
            EditorOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            EditorOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            EditorOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
