package com.debts.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.lifecycleScope
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.messaging.FirebaseMessaging
import com.debts.android.printing.NoryxPrintManager
import kotlinx.coroutines.launch
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * MainActivity - تطبيق نوريكس
 *
 * المسؤوليات:
 * - WebView
 * - Firebase Web Authentication
 * - Google Sign-In
 * - Google Drive Backup / Restore
 * - Biometric Authentication
 * - File Picker
 * - Android <-> JavaScript Bridge
 */
private const val REMOTE_REFRESH_MAX_ATTEMPTS = 15
private const val REMOTE_REFRESH_RETRY_MS = 400L
class MainActivity : FragmentActivity() {

    private lateinit var webView: WebView
    private var logoAnimationFinished = false
    private var pendingAppStartAfterLogo = false
    private var savedStateForInit: Bundle? = null
    private var pendingNotificationPermissionAfterLogo = false
    private var cachingWebViewClient: CachingWebViewClient? = null

    /*
     * لوحة تشخيص مؤقتة (Debug فقط) تعرض رسائل [SYNC] القادمة من WebView
     * Console مباشرة على الشاشة، لأن Logcat/adb غير متاحين حالياً في
     * بيئة التطوير. null إلا إذا كان بناء Debug فعلياً (انظر
     * setupSyncDebugOverlay). لا علاقة لها بأي منطق مزامنة أو Firebase —
     * عرض نصي فقط لما يُطبَع أصلاً عبر console.log.
     */
    private var syncDebugLogView: TextView? = null
    private var syncDebugScrollView: ScrollView? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    // Google Play In-App Updates are isolated from WebView, SQLite, Firebase,
    // and the native sync pipeline. Priority 4-5 is mandatory (IMMEDIATE);
    // priority 0-3 is optional (FLEXIBLE).
    private val appUpdateManager: AppUpdateManager by lazy {
        AppUpdateManagerFactory.create(this)
    }
    private var updateCheckInProgress = false
    private var updateFlowInProgress = false
    private var pendingUpdateType: Int? = null
    private var pendingUpdatePriority = 0
    private var skipNextUpdateCheckOnResume = false
    private var activityResumed = false
    private var updateReadyDialog: AlertDialog? = null

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> mainHandler.post {
                if (activityResumed) showFlexibleUpdateReadyDialog()
            }
            InstallStatus.FAILED, InstallStatus.CANCELED -> mainHandler.post {
                Log.w("DebtixAppUpdate", "Flexible update stopped with status ${state.installStatus()}")
            }
        }
    }

    private val appUpdateResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        handleUpdateFlowResult(result.resultCode)
    }

    private val sessionPrefs by lazy {
        getSharedPreferences("debtix_session", Context.MODE_PRIVATE)
    }

    /**
     * نفس نسخة الجسر المستخدمة مع WebView (addJavascriptInterface)، محفوظة
     * هنا أيضاً كحقل لإتاحة استدعاء getOfflineLoginStatus() منها Natively
     * (قبل تحميل أي صفحة)، دون الحاجة لإنشاء نسخة أخرى أو انتظار WebView.
     */
    private val androidBridge by lazy {
        AndroidBridge(this, webView)
    }

    private val driveExecutor = Executors.newSingleThreadExecutor()

    /**
     * يمنع تشغيل البصمة أكثر من مرة.
     *
     * مهم جداً:
     * onWindowFocusChanged قد يُستدعى أكثر من مرة أثناء تشغيل Activity.
     */
    private var biometricLockTriggered = false

    /**
     * للتأكد من أن WebView أصبح جاهزاً قبل إرسال أي callback إليه.
     */
        private var webViewReady = false
    private var currentWebRoute: String? = null
    private var notificationOpenDashboard = false
    private var webViewStateRestored = false
    private var forceReloadRestoredWebView = false
    private var remoteRefreshScheduled = false
    private var remoteRefreshAttempts = 0
    /**
     * Delivers "cloud data was applied" to the visible page. Trade pages keep
     * in-memory caches and listen to diouni:remote-update/debtix:remote-update,
     * which the native path previously never dispatched; the refresh was also
     * dropped while the page was still loading. Now both events are dispatched
     * together with refreshCurrentPageData, and a loading page is retried
     * instead of silently skipped.
     */
    private val remoteRefreshRunnable = Runnable {
        if (!webViewReady || isFinishing || isDestroyed) {
            remoteRefreshScheduled = false
            remoteRefreshAttempts = 0
            return@Runnable
        }
        if (webView.progress < 100 && remoteRefreshAttempts < REMOTE_REFRESH_MAX_ATTEMPTS) {
            remoteRefreshAttempts++
            mainHandler.postDelayed(remoteRefreshRunnableRef(), REMOTE_REFRESH_RETRY_MS)
            return@Runnable
        }
        remoteRefreshScheduled = false
        remoteRefreshAttempts = 0
        val script = """
            (function(){
              try {
                var d = {native:true, source:'native-sync', at:Date.now()};
                try { window.dispatchEvent(new CustomEvent('diouni:remote-update', {detail:d})); } catch(e) {}
                try { window.dispatchEvent(new CustomEvent('debtix:remote-update', {detail:d})); } catch(e) {}
                if (typeof window.refreshCurrentPageData === 'function') window.refreshCurrentPageData({});
              } catch(e) { console.error('native-remote-refresh', e); }
            })();
        """.trimIndent()
        try { webView.evaluateJavascript(script, null) } catch (_: Throwable) {}
    }
    private fun remoteRefreshRunnableRef(): Runnable = remoteRefreshRunnable
    private fun scheduleRemoteRefresh() {
        if (!webViewReady || remoteRefreshScheduled) return
        remoteRefreshScheduled = true
        remoteRefreshAttempts = 0
        mainHandler.post(remoteRefreshRunnable)
    }
    private val syncRemoteReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != RealtimeSyncService.ACTION_REMOTE_APPLIED) return
            if (!webViewReady) return
            val restorationStarted = intent.getBooleanExtra("restorationStarted", false)
            val restorationComplete = intent.getBooleanExtra("restorationComplete", false)
            val restorationFailed = intent.getBooleanExtra("restorationFailed", false)
            val payload = JSONObject()
                .put("batched", intent.getBooleanExtra("batched", false))
                .put("initialComplete", intent.getBooleanExtra("initialComplete", false))
                .put("restorationStarted", restorationStarted)
                .put("restorationComplete", restorationComplete)
                .put("restorationFailed", restorationFailed)
                .put("restoreProgress", intent.getIntExtra("restoreProgress", -1))
                .toString()
            if (restorationStarted) executeJavascriptSafely("window.onNativeRestorationStarted", payload)
            if (restorationComplete) executeJavascriptSafely("window.onNativeRestorationCompleted", payload)
            if (restorationFailed) executeJavascriptSafely("window.onNativeRestorationFailed", payload)
            scheduleRemoteRefresh()
        }
    }

    /** يحدّث نقطة الجرس فور وصول إشعار FCM بينما تكون واجهة WebView مفتوحة. */
    private val notificationStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != NotificationBadgeStore.ACTION_STATE_CHANGED || !webViewReady) return
            executeJavascriptSafely("window.refreshNotificationBadge", "{}")
            executeJavascriptSafely("window.refreshNotificationInbox", "{}")
        }
    }

    /** يطلب إذن إشعارات النظام على Android 13 وما بعده فقط. */
    private fun requestNotificationPermissionIfNeeded() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    @Deprecated("Deprecated in Android API; required for Bluetooth permission flow compatibility")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NoryxPrintManager.REQUEST_BLUETOOTH_PERMISSIONS) {
            androidBridge.onRequestPermissionsResult(requestCode, grantResults)
        }
    }

    /**
     * حماية من إرسال أكثر من عملية File Picker في نفس الوقت.
     */
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null

    /**
     * عملية Drive المعلقة.
     */
    private var pendingDriveAction:
            ((String?, String?) -> Unit)? = null

    // ============================================================
    // Google Drive
    // ============================================================

    private val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    private val driveAuthorizationLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            val callback = pendingDriveAction
            pendingDriveAction = null
            if (result.resultCode != Activity.RESULT_OK) {
                callback?.invoke(null, "لم تتم الموافقة على صلاحية الوصول إلى Google Drive")
                return@registerForActivityResult
            }
            try {
                val authorizationResult = Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(result.data)
                callback?.invoke(authorizationResult.accessToken, null)
            } catch (error: Exception) {
                callback?.invoke(null, error.localizedMessage ?: "تعذر إكمال صلاحية Google Drive")
            }
        }

    /** Requests only drive.file when the user starts a Drive action. */
    private fun requestDriveAccess(onReady: (String?, String?) -> Unit) {
        pendingDriveAction = onReady
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(this)
            .authorize(request)
            .addOnSuccessListener { authorizationResult ->
                if (authorizationResult.hasResolution()) {
                    val pendingIntent = authorizationResult.pendingIntent
                    if (pendingIntent == null) {
                        pendingDriveAction = null
                        onReady(null, "تعذر عرض شاشة صلاحية Google Drive")
                    } else {
                        driveAuthorizationLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(
                                pendingIntent.intentSender
                            ).build()
                        )
                    }
                } else {
                    pendingDriveAction = null
                    onReady(authorizationResult.accessToken, null)
                }
            }
            .addOnFailureListener { error ->
                pendingDriveAction = null
                onReady(null, error.localizedMessage ?: "تعذر طلب صلاحية Google Drive")
            }
    }

    // ============================================================
    // Google Authentication - Firebase
    // ============================================================

    /**
     * Web Client ID الخاص بـ Firebase.
     *
     * هذا Client ID عام ويمكن وضعه داخل التطبيق.
     *
     * لا تضع client_secret داخل التطبيق.
     */
    private val GOOGLE_WEB_CLIENT_ID =
        "97332781212-34d23t185nccaq2bmcjh6kmagndtf2op.apps.googleusercontent.com"


    private val credentialManager by lazy { CredentialManager.create(this) }

    private fun beginFirebaseGoogleSignIn() {
        lifecycleScope.launch {
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(GOOGLE_WEB_CLIENT_ID)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(this@MainActivity, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential = try {
                        GoogleIdTokenCredential.createFrom(credential.data)
                    } catch (_: GoogleIdTokenParsingException) {
                        notifyGoogleSignInResult(JSONObject().put("status", "error").put("message", "تعذر قراءة بيانات حساب Google"))
                        return@launch
                    }
                    notifyGoogleSignInResult(
                        JSONObject()
                            .put("status", "success")
                            .put("idToken", googleCredential.idToken)
                    )
                } else {
                    notifyGoogleSignInResult(JSONObject().put("status", "error").put("message", "لم يتم اختيار حساب Google صالح"))
                }
            } catch (error: Exception) {
                notifyGoogleSignInResult(
                    JSONObject()
                        .put("status", "error")
                        .put("message", error.localizedMessage ?: "تعذر بدء تسجيل الدخول بحساب Google")
                )
            }
        }
    }


    /**
     * تسجيل الدخول بجوجل.
     *
     * يتم signOut من عميل Google فقط قبل فتح المنتقي
     * حتى يظهر اختيار الحساب كل مرة.
     *
     * هذا لا يسجل خروج Firebase.
     */
    fun googleAuthSignIn() {

        if (
            GOOGLE_WEB_CLIENT_ID.isBlank() ||
            GOOGLE_WEB_CLIENT_ID.startsWith("REPLACE_WITH_")
        ) {

            notifyGoogleSignInResult(

                JSONObject()
                    .put("status", "error")
                    .put(
                        "message",
                        "Google Web Client ID غير مضبوط"
                    )
            )

            return
        }


                beginFirebaseGoogleSignIn()
    }


    private fun notifyGoogleSignInResult(
        json: JSONObject
    ) {

        executeJavascriptSafely(
            "window.onGoogleSignInResult",
            json.toString()
        )
    }


    // ============================================================
    // Google Drive
    // ============================================================

    private fun getDriveAccessTokenWithRecovery(
        accessToken: String,
        onResult: (String?, String?) -> Unit
    ) {
        onResult(accessToken, null)
    }


    private fun notifyDriveResult(
        eventJsonBuilder: JSONObject
    ) {

        executeJavascriptSafely(
            "window.onDriveBackupEvent",
            eventJsonBuilder.toString()
        )
    }


    fun driveBackupNow(
        jsonContent: String,
        filename: String
    ) {

        notifyDriveResult(
            JSONObject()
                .put("status", "signing_in")
        )


        requestDriveAccess { token, errorMsg ->

            if (token.isNullOrBlank()) {

                notifyDriveResult(

                    JSONObject()
                        .put("status", "error")
                        .put(
                            "message",
                            errorMsg
                                ?: "تعذر تسجيل الدخول بحساب Google"
                        )
                )

                return@requestDriveAccess
            }


            notifyDriveResult(
                JSONObject()
                    .put("status", "uploading")
            )


            getDriveAccessTokenWithRecovery(
                token.orEmpty()
            ) { token, tokenError ->

                if (token.isNullOrBlank()) {

                    notifyDriveResult(

                        JSONObject()
                            .put("status", "error")
                            .put(
                                "message",
                                tokenError
                                    ?: "تعذر الحصول على صلاحية Google Drive"
                            )
                    )

                    return@getDriveAccessTokenWithRecovery
                }


                driveExecutor.execute {

                    try {

                        val success =
                            DriveBackupHelper.uploadBackup(
                                token,
                                filename,
                                jsonContent
                            )


                        if (success) {

                            notifyDriveResult(
                                JSONObject()
                                    .put("status", "success")
                            )

                        } else {

                            notifyDriveResult(

                                JSONObject()
                                    .put("status", "error")
                                    .put(
                                        "message",
                                        "فشل رفع النسخة الاحتياطية"
                                    )
                            )
                        }


                    } catch (e: Exception) {

                        notifyDriveResult(

                            JSONObject()
                                .put("status", "error")
                                .put(
                                    "message",
                                    e.message
                                        ?: "خطأ غير متوقع"
                                )
                        )
                    }
                }
            }
        }
    }


    fun driveListBackupsNow(
        namePrefix: String
    ) {

        requestDriveAccess { token, errorMsg ->

            if (token.isNullOrBlank()) {

                notifyDriveResult(

                    JSONObject()
                        .put("status", "error")
                        .put(
                            "message",
                            errorMsg
                                ?: "تعذر تسجيل الدخول بحساب Google"
                        )
                )

                return@requestDriveAccess
            }


            getDriveAccessTokenWithRecovery(
                token.orEmpty()
            ) { token, tokenError ->

                if (token.isNullOrBlank()) {

                    notifyDriveResult(

                        JSONObject()
                            .put("status", "error")
                            .put(
                                "message",
                                tokenError
                                    ?: "تعذر الحصول على صلاحية Google Drive"
                            )
                    )

                    return@getDriveAccessTokenWithRecovery
                }


                driveExecutor.execute {

                    try {

                        val files =
                            DriveBackupHelper.listBackups(
                                token,
                                namePrefix
                            )

                        val array =
                            org.json.JSONArray()

                        for (file in files) {

                            array.put(

                                JSONObject()
                                    .put("id", file.id)
                                    .put("name", file.name)
                                    .put(
                                        "modifiedTime",
                                        file.modifiedTime
                                    )
                            )
                        }


                        notifyDriveResult(

                            JSONObject()
                                .put("status", "listed")
                                .put("files", array)
                        )


                    } catch (e: Exception) {

                        notifyDriveResult(

                            JSONObject()
                                .put("status", "error")
                                .put(
                                    "message",
                                    e.message
                                        ?: "خطأ غير متوقع"
                                )
                        )
                    }
                }
            }
        }
    }


    fun driveRestoreNow(
        fileId: String
    ) {

        requestDriveAccess { token, errorMsg ->

            if (token.isNullOrBlank()) {

                notifyDriveResult(

                    JSONObject()
                        .put("status", "error")
                        .put(
                            "message",
                            errorMsg
                                ?: "تعذر تسجيل الدخول بحساب Google"
                        )
                )

                return@requestDriveAccess
            }


            notifyDriveResult(

                JSONObject()
                    .put("status", "downloading")
            )


            getDriveAccessTokenWithRecovery(
                token.orEmpty()
            ) { token, tokenError ->

                if (token.isNullOrBlank()) {

                    notifyDriveResult(

                        JSONObject()
                            .put("status", "error")
                            .put(
                                "message",
                                tokenError
                                    ?: "تعذر الحصول على صلاحية Google Drive"
                            )
                    )

                    return@getDriveAccessTokenWithRecovery
                }


                driveExecutor.execute {

                    try {

                        val content =
                            DriveBackupHelper.downloadBackup(
                                token,
                                fileId
                            )


                        if (content == null) {

                            notifyDriveResult(

                                JSONObject()
                                    .put("status", "error")
                                    .put(
                                        "message",
                                        "فشل تنزيل النسخة الاحتياطية"
                                    )
                            )

                        } else {

                            notifyDriveResult(

                                JSONObject()
                                    .put("status", "downloaded")
                                    .put(
                                        "content",
                                        content
                                    )
                            )
                        }


                    } catch (e: Exception) {

                        notifyDriveResult(

                            JSONObject()
                                .put("status", "error")
                                .put(
                                    "message",
                                    e.message
                                        ?: "خطأ غير متوقع"
                                )
                        )
                    }
                }
            }
        }
    }


    // ============================================================
    // Contact Picker
    // ============================================================

    /**
     * Uses the system contact picker and receives only the contact selected by
     * the user. No READ_CONTACTS permission is requested.
     */
    private val contactPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val contactUri = result.data?.data ?: return@registerForActivityResult
            try {
                // Pick the phone row itself. This keeps the URI grant provided by
                // the system picker and does not require READ_CONTACTS. It also
                // lets Android present the user's multiple phone numbers directly.
                contentResolver.query(
                    contactUri,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val phoneIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val name = if (nameIndex >= 0 && !cursor.isNull(nameIndex)) cursor.getString(nameIndex).orEmpty() else ""
                    val phone = if (phoneIndex >= 0 && !cursor.isNull(phoneIndex)) cursor.getString(phoneIndex).orEmpty().trim() else ""
                    if (name.isNotBlank() || phone.isNotBlank()) dispatchContactToWeb(name, phone)
                }
            } catch (_: Exception) {
                // Cancelled or unreadable contacts must leave manual entry untouched.
            }
        }

    @android.webkit.JavascriptInterface
    fun chooseContactFromWeb() {
        runOnUiThread {
            try {
                contactPickerLauncher.launch(
                    Intent(
                        Intent.ACTION_PICK,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                    )
                )
            } catch (_: Exception) {
                // Manual entry remains available if the system picker is unavailable.
            }
        }
    }

    private fun dispatchContactToWeb(name: String, phone: String) {
        val payload = JSONObject().put("name", name).put("phone", phone).toString()
        runOnUiThread {
            if (!::webView.isInitialized) return@runOnUiThread
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('debtix:contactpicked',{detail:$payload}));",
                null
            )
        }
    }

    // ============================================================
    // File Picker
    // ============================================================

    private val fileChooserLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            val callback =
                fileChooserCallback

            fileChooserCallback = null

            if (callback == null) {
                return@registerForActivityResult
            }


            val data = result.data

            val uris: Array<Uri>? =

                if (
                    result.resultCode ==
                    Activity.RESULT_OK &&
                    data != null
                ) {

                    val clipData =
                        data.clipData

                    if (clipData != null) {

                        Array(
                            clipData.itemCount
                        ) { index ->

                            clipData
                                .getItemAt(index)
                                .uri
                        }

                    } else {

                        data.data?.let {
                            arrayOf(it)
                        }
                    }

                } else {

                    null
                }


            callback.onReceiveValue(uris)
        }


    // ============================================================
    // Activity
    // ============================================================

    /**
     * Firebase Console notification messages are displayed by Android while
     * the app is in the background, so FirebaseMessagingService is not called
     * until the user opens the notification. Archive its payload at that point.
     */
    private fun archiveFirebaseNotificationIntent(source: Intent?) {
        NotificationBadgeStore.recordNotificationIntent(this, source)
    }

    /**
     * Subscribes every installed app instance to the broadcast topic used by
     * the developer messaging function. FCM makes this operation idempotent,
     * so calling it again after process recreation is safe.
     */
    private fun subscribeToDebtixNotifications() {
        FirebaseMessaging.getInstance()
            .subscribeToTopic("debtix_all_users")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("DebtixFCM", "Subscribed to debtix_all_users")
                } else {
                    Log.e("DebtixFCM", "Topic subscription failed", task.exception)
                }
            }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)
        savedStateForInit = savedInstanceState
        savedInstanceState?.let { state ->
            pendingUpdateType = state.getInt("debtix_pending_update_type", -1).takeIf { it >= 0 }
            pendingUpdatePriority = state.getInt("debtix_pending_update_priority", 0)
            updateFlowInProgress = state.getBoolean("debtix_update_flow_in_progress", false)
            skipNextUpdateCheckOnResume = state.getBoolean("debtix_skip_update_check_on_resume", false)
        }
        notificationOpenDashboard = intent?.getStringExtra("debtix_notification_route") == "dashboard.html"
        // Use the same explicit edge-to-edge contract as the QR screen. The
        // existing root listener below remains the single inset consumer.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // خلفية نافذة كحلية فورا: لا ومضة بيضاء ولا ايقونة نظام مختلفة
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.parseColor("#04163f")))

        // Keep the 12-hour local + Google Drive backup alarm alive. The
        // receiver is also registered for boot/package replacement, so this
        // call only refreshes the schedule when the app is opened.
        setContentView(
            R.layout.activity_main
        )
        setupFirstLogo(savedInstanceState)

        configureSystemBarAppearance()
        applySystemBarInsets()
        // لا تظهر نافذة اذن فوق حركة الشعار الاول
        if (logoAnimationFinished) requestNotificationPermissionIfNeeded()
        else pendingNotificationPermissionAfterLogo = true
        webView =
            findViewById(R.id.webView)
        webView.setBackgroundColor(getColor(R.color.primary))


        // التهيئة الثقيلة تؤجل حتى اكتمال حركة الشعار حتى لا تقطعها
        // على الخيط الرئيسي؛ تنفذ فورا عند اعادة انشاء الشاشة.
        if (logoAnimationFinished) initializeAppAfterLogo()
    }

    private var appInitializedAfterLogo = false

    private fun initializeAppAfterLogo() {
        if (appInitializedAfterLogo) return
        appInitializedAfterLogo = true
        try { AutoBackupReceiver.schedule(applicationContext) }
        catch (e: Exception) { Log.w("DebtixAutoBackup", "schedule-failed", e) }
        subscribeToDebtixNotifications()
        archiveFirebaseNotificationIntent(intent)
        setupWebView()
        forceReloadRestoredWebView = packageWasUpdatedSinceLastOpen()
        if (savedStateForInit != null) {
            webViewStateRestored = try {
                webView.restoreState(savedStateForInit) != null
            } catch (_: Exception) {
                false
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(syncRemoteReceiver, IntentFilter(RealtimeSyncService.ACTION_REMOTE_APPLIED), Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(notificationStateReceiver, IntentFilter(NotificationBadgeStore.ACTION_STATE_CHANGED), Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(syncRemoteReceiver, IntentFilter(RealtimeSyncService.ACTION_REMOTE_APPLIED))
            @Suppress("DEPRECATION")
            registerReceiver(notificationStateReceiver, IntentFilter(NotificationBadgeStore.ACTION_STATE_CHANGED))
        }

        // Native-first sync orchestration is independent of the current WebView page.
        RealtimeSyncService.start(this)

        setupSyncDebugOverlay()

        webViewReady = true
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleSystemBack()
            }
        })
        appUpdateManager.registerListener(installStateUpdatedListener)
    }



    /**
     * الشعار الاول الجديد بديلا عن الشعار القديم في موضعه، لا طبقة فوق
     * التطبيق: WebView مخفي ولا تحمل صفحته الاولى (وفيها الشعار القديم)
     * الا بعد اكتمال الحركة، ثم يختفي الشعار ويظهر WebView في الموضع
     * نفسه. عند اعادة انشاء الشاشة لا تعاد الحركة.
     */
    private fun setupFirstLogo(savedInstanceState: Bundle?) {
        val logo = findViewById<NoryxLogoSplashView>(R.id.noryxLogo)
        val web = findViewById<WebView>(R.id.webView)
        if (savedInstanceState != null) {
            logoAnimationFinished = true
            logo.visibility = android.view.View.GONE
            web.visibility = android.view.View.VISIBLE
            return
        }
        web.visibility = android.view.View.GONE
        logo.visibility = android.view.View.VISIBLE
        logo.onAnimationFinished = {
            logoAnimationFinished = true
            initializeAppAfterLogo()
            logo.visibility = android.view.View.GONE
            web.visibility = android.view.View.VISIBLE
            if (pendingNotificationPermissionAfterLogo) {
                pendingNotificationPermissionAfterLogo = false
                requestNotificationPermissionIfNeeded()
            }
            if (pendingAppStartAfterLogo) {
                pendingAppStartAfterLogo = false
                startAppRespectingBiometricLock()
            }
        }
    }

    /**
     * ألوان مساحات شريط الحالة والتنقل المفروضة في وضع Edge-to-Edge،
     * مع أيقونات نظام بيضاء واضحة فوق خلفية التطبيق الداكنة.
     */
    private fun configureSystemBarAppearance() {
        val root = findViewById<FrameLayout>(R.id.mainRoot)
        root.setBackgroundColor(getColor(R.color.primary))

        WindowInsetsControllerCompat(window, root).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    /**
     * يحجز مساحات شريط الحالة والتنقل وفتحة الكاميرا في الحاوية الرئيسية
     * فقط، ثم يمنع وصول المسافات نفسها إلى WebView للمرة الثانية.
     */
    private fun applySystemBarInsets() {
        val root = findViewById<FrameLayout>(R.id.mainRoot)
        val insetTypes =
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout()

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, windowInsets ->
            val bars = windowInsets.getInsets(insetTypes)
            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom,
            )

            WindowInsetsCompat.Builder(windowInsets)
                .setInsets(insetTypes, Insets.NONE)
                .build()
        }

        ViewCompat.requestApplyInsets(root)
    }

    /*
     * يبني لوحة تشخيص صغيرة أسفل الشاشة عبر addContentView() — يعني
     * إضافة View فوق ما يعرضه activity_main.xml الحالي دون الحاجة لقراءة
     * أو تعديل ذلك الملف إطلاقاً، فلا خطر على تصميم الشاشة الأساسي. تظهر
     * فقط إذا كان هذا بناء Debug فعلياً (نفس فحص isDebugBuild المستخدم
     * أصلاً في onConsoleMessage أدناه — لم أُكرِّر منطقاً جديداً). زر
     * "مسح" يُفرِّغ النص المعروض فقط، ولا يمسح أي بيانات فعلية.
     */
    private fun setupSyncDebugOverlay() {

        val isDebugBuild =
            (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (!isDebugBuild) return

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val logView =
            TextView(this).apply {
                setTextColor(Color.parseColor("#00FF66"))
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setPadding(dp(8), dp(8), dp(8), dp(8))
                text = "— SYNC Debug — بانتظار رسائل [SYNC] —"
            }

        val scroll =
            ScrollView(this).apply {
                addView(
                    logView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

        val clearBtn =
            Button(this).apply {
                text = "مسح"
                textSize = 12f
                setOnClickListener {
                    logView.text = ""
                }
            }

        val titleView =
            TextView(this).apply {
                text = "SYNC Debug"
                setTextColor(Color.WHITE)
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(8), 0, 0, 0)
            }

        val headerRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(
                    titleView,
                    LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                )
                addView(clearBtn)
            }

        val panel =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#CC000000"))
                addView(
                    headerRow,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
                addView(
                    scroll,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                    )
                )
            }

        val panelParams =
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(260)
            ).apply {
                gravity = Gravity.BOTTOM
            }

        // Keep the panel alive and connected to the existing log pipeline,
        // but hide only its visual rendering from the user.
        panel.visibility = android.view.View.GONE
        addContentView(panel, panelParams)

        syncDebugLogView = logView
        syncDebugScrollView = scroll

    }


    /*
     * يُلحِق سطراً جديداً بلوحة تشخيص [SYNC] (مع وقت قصير)، ثم يُمرِّر
     * تلقائياً للأسفل حتى يبقى آخر سطر مرئياً دائماً، كما طلبت. no-op
     * تماماً إن لم تكن اللوحة مُهيَّأة (بناء Release، أو قبل onCreate).
     * يُنفَّذ دائماً على UI Thread (mainHandler) لأن onConsoleMessage قد
     * لا يُضمَن استدعاؤه عليه دوماً حسب إصدار WebView.
     */
    private fun appendSyncDebugLine(message: String) {

        val logView = syncDebugLogView ?: return
        val scroll = syncDebugScrollView

        mainHandler.post {

            val time =
                java.text.SimpleDateFormat(
                    "HH:mm:ss",
                    java.util.Locale.US
                ).format(java.util.Date())

            logView.append("\n[$time] $message")

            scroll?.post {
                scroll.fullScroll(android.view.View.FOCUS_DOWN)
            }

        }

    }


    private fun setupWebView() {

        val settings =
            webView.settings


        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true

        settings.cacheMode =
            WebSettings.LOAD_DEFAULT


        @Suppress("DEPRECATION")
        settings.allowFileAccessFromFileURLs = true

        @Suppress("DEPRECATION")
        settings.allowUniversalAccessFromFileURLs = true


        /*
         * مهم:
         * لا تستخدم setDataDirectorySuffix هنا.
         * نريد أن تبقى جلسة Firebase WebView محفوظة
         * على نفس التطبيق.
         */


        webView.addJavascriptInterface(
            androidBridge,
            "Android"
        )
        webView.addJavascriptInterface(this, "DebtixNative")


        cachingWebViewClient = CachingWebViewClient(this)
        webView.webViewClient = cachingWebViewClient!!


        webView.webChromeClient =
            object : WebChromeClient() {

                /*
                 * أداة تشخيص مؤقتة وآمنة: تُمرِّر رسائل console.log/warn/error
                 * الصادرة من JavaScript داخل WebView (خصوصاً سجلّ [SYNC] في
                 * sync.js) إلى Logcat عبر Tag ثابت "SYNC"، فقط في نسخة Debug
                 * (نتحقق من علامة android:debuggable الفعلية على مستوى
                 * ApplicationInfo مباشرة — نفس العلامة التي يضبطها module.toml
                 * عبر debuggable=true/false لكل buildType — بدل الاعتماد على
                 * صنف BuildConfig المولَّد آلياً، تجنّباً لأي عدم يقين حول
                 * توليده في أدوات هذا المشروع تحديداً)، وفقط للرسائل التي
                 * تبدأ بـ "[SYNC]" حتى لا يمتلئ Logcat بضجيج غير متعلّق. لا
                 * تُعدِّل أي منطق مزامنة أو Firebase — قراءة فقط لما يُطبَع
                 * أصلاً عبر console.log.
                 */
                override fun onConsoleMessage(
                    consoleMessage: ConsoleMessage?
                ): Boolean {

                    val isDebugBuild =
                        (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

                    if (
                        isDebugBuild &&
                        consoleMessage?.message()?.startsWith("[SYNC]") == true
                    ) {

                        Log.d(
                            "SYNC",
                            consoleMessage.message()
                        )

                        // عرض نفس الرسالة على لوحة التشخيص داخل التطبيق
                        // (انظر setupSyncDebugOverlay) — نفس النص المُرسَل
                        // لـLogcat أعلاه بالضبط، بلا أي معالجة إضافية.
                        appendSyncDebugLine(consoleMessage.message())

                    }

                    return super.onConsoleMessage(consoleMessage)

                }

                override fun onShowFileChooser(
                    webViewRef: WebView?,
                    filePathCallback:
                        ValueCallback<Array<Uri>>?,
                    fileChooserParams:
                        FileChooserParams?
                ): Boolean {


                    /*
                     * إلغاء أي طلب قديم.
                     */
                    fileChooserCallback
                        ?.onReceiveValue(null)


                    fileChooserCallback =
                        filePathCallback


                    val intent =

                        try {

                            fileChooserParams
                                ?.createIntent()

                                ?: Intent(
                                    Intent.ACTION_GET_CONTENT
                                ).apply {

                                    type = "*/*"

                                    addCategory(
                                        Intent.CATEGORY_OPENABLE
                                    )
                                }

                        } catch (e: Exception) {

                            Intent(
                                Intent.ACTION_GET_CONTENT
                            ).apply {

                                type = "*/*"

                                addCategory(
                                    Intent.CATEGORY_OPENABLE
                                )
                            }
                        }


                    return try {

                        fileChooserLauncher.launch(
                            intent
                        )

                        true

                    } catch (e: Exception) {

                        fileChooserCallback = null

                        Toast.makeText(
                            this@MainActivity,
                            "تعذر فتح منتقي الملفات",
                            Toast.LENGTH_SHORT
                        ).show()

                        false
                    }
                }
            }
    }


    // ============================================================
    // Biometric
    // ============================================================

    /**
     * مهم جداً:
     *
     * لا نستدعي BiometricPrompt مباشرة من onCreate.
     *
     * ننتظر:
     * 1. Activity أصبحت مرئية.
     * 2. Window حصلت على Focus.
     * 3. تأخير بسيط 350ms حتى تستقر FragmentManager.
     *
     * هذا يعالج مشكلة:
     * "أول ضغطة/محاولة تفشل والثانية تعمل".
     */
    override fun onWindowFocusChanged(
        hasFocus: Boolean
    ) {

        super.onWindowFocusChanged(
            hasFocus
        )


        if (
            hasFocus &&
            !biometricLockTriggered &&
            !isFinishing &&
            !isDestroyed
        ) {

            biometricLockTriggered = true

            val uid = sessionPrefs.getString("current_uid", null)
            val biometricPromptRequired = !uid.isNullOrBlank() &&
                uid != "guest" &&
                getSharedPreferences("debtix_user_$uid", Context.MODE_PRIVATE)
                    .getBoolean("biometric_enabled", false)


            // لا تبدا البصمة ولا تحمل الصفحة الاولى بالشعار القديم
            // اثناء حركة الشعار الجديد؛ تنفذ فور اكتمالها
            if (!logoAnimationFinished) {
                pendingAppStartAfterLogo = true
            } else {
                mainHandler.postDelayed(
                    {
                        if (!isFinishing && !isDestroyed) {
                            startAppRespectingBiometricLock()
                        }
                    },
                    if (biometricPromptRequired) 350L else 0L
                )
            }
        }
    }


    /**
     * يتحقق هل يوجد مستخدم سابق على الجهاز
     * وهل قام بتفعيل الدخول بالبصمة.
     */
    private fun startAppRespectingBiometricLock() {
        val storedUid = sessionPrefs.getString("current_uid", null)
        val hasStoredUser = !storedUid.isNullOrBlank() && storedUid != "guest"

        // Offline credentials are checked natively before a page is opened.
        // If the user explicitly logged out, offline_last_uid is the candidate;
        // activation still requires a valid credential and, when configured,
        // successful biometric/device-credential authentication.
        if (!isNetworkAvailable()) {
            val candidateUid = if (hasStoredUser) storedUid!! else androidBridge.getOfflineLastUid()
            if (candidateUid.isBlank()) {
                loadLoginPage()
                return
            }
            beginOfflineSession(candidateUid, forceBiometric = false) { success, _ ->
                if (success) {
                    Toast.makeText(this, "تم تسجيل الدخول بدون إنترنت", Toast.LENGTH_SHORT).show()
                    loadDashboardOffline()
                } else {
                    loadLoginPage()
                }
            }
            return
        }

        if (!hasStoredUser) {
            loadLoginPage()
            return
        }

        val userPrefs = getSharedPreferences("debtix_user_$storedUid", Context.MODE_PRIVATE)
        val biometricEnabled = userPrefs.getBoolean("biometric_enabled", false)

        if (!biometricEnabled) {
            loadRestoredAppPage()
            return
        }

        val availability = BiometricHelper.checkAvailability(this)
        if (availability != BiometricHelper.Availability.AVAILABLE) {
            userPrefs.edit().putBoolean("biometric_enabled", false).apply()
            loadLoginPage()
            return
        }

        BiometricHelper.authenticate(
            activity = this,
            onSuccess = { loadRestoredAppPage() },
            onFailure = { _, _ -> loadLoginPage(biometricRetry = true) }
        )
    }

    /**
     * Entry point used by login.html after a Firebase network failure or an
     * explicit biometric tap. The candidate is chosen natively, never supplied
     * by page text, and the credential is revalidated before activation.
     */
    fun startOfflineLoginFromWeb(forceBiometric: Boolean) {
        mainHandler.post {
            if (isFinishing || isDestroyed) return@post

            val currentUid = androidBridge.getCurrentUser()
            val candidateUid = if (currentUid.isNotBlank() && currentUid != "guest") {
                currentUid
            } else {
                androidBridge.getOfflineLastUid()
            }

            if (candidateUid.isBlank()) {
                notifyOfflineLoginResult("no_credentials")
                return@post
            }

            beginOfflineSession(candidateUid, forceBiometric) { success, status ->
                notifyOfflineLoginResult(if (success) "success" else status)
            }
        }
    }

    /** Validates the local grant, then applies the account's biometric setting before activation. */
    private fun beginOfflineSession(
        uid: String,
        forceBiometric: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) {
        val credentialStatus = try {
            JSONObject(androidBridge.getOfflineLoginStatus(uid)).optString("status", "error")
        } catch (_: Exception) {
            "error"
        }
        if (credentialStatus != "ok") {
            onComplete(false, if (credentialStatus == "none") "no_credentials" else "error")
            return
        }

        val mustAuthenticate = forceBiometric || androidBridge.isBiometricEnabledForUid(uid)
        val activateAfterAuth: () -> Unit = {
            val activated = !isFinishing && !isDestroyed && androidBridge.activateOfflineSession(uid)
            onComplete(activated, if (activated) "success" else "error")
        }

        if (!mustAuthenticate) {
            activateAfterAuth()
            return
        }

        if (BiometricHelper.checkAvailability(this) != BiometricHelper.Availability.AVAILABLE) {
            onComplete(false, "biometric_unavailable")
            return
        }

        mainHandler.postDelayed({
            if (isFinishing || isDestroyed) {
                onComplete(false, "error")
                return@postDelayed
            }
            BiometricHelper.authenticate(
                activity = this,
                onSuccess = activateAfterAuth,
                onFailure = { _, errorCode ->
                    val cancelled = errorCode == androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == androidx.biometric.BiometricPrompt.ERROR_CANCELED
                    onComplete(false, if (cancelled) "cancelled" else "error")
                }
            )
        }, 150L)
    }

    private fun notifyOfflineLoginResult(status: String) {
        executeJavascriptSafely("window.onOfflineLoginResult", status, rawString = true)
    }


    /**
     * فحص توفر الإنترنت الفعلي (اتصال بالإنترنت وليس فقط شبكة متصلة
     * بلا إنترنت فعلي)، عبر ConnectivityManager القياسي في أندرويد —
     * بدون أي مكتبة إضافية.
     */
    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * تحميل dashboard.html مباشرة عند نجاح Offline Login، دون المرور
     * بـ login.html (التي لا يمكنها تحميل Firebase SDK بدون إنترنت أصلاً).
     * يسبق هذا المسار تفعيلٌ محلي موثّق للاعتماد. لا يستدعي setCurrentUser
     * لأن مساره يبدأ خدمات المزامنة؛ تفعيل Offline يثبت نطاق البيانات محلياً
     * فقط، مع إبقاء مصدر المزامنة ومنطقه دون تعديل.
     */
    private fun loadDashboardOffline() {
        loadPageIfNeeded("file:///android_asset/dashboard.html")
    }

    private fun loadPageIfNeeded(url: String) {
        if (!webViewReady) return
        if (currentWebRoute == url || webView.url == url) return
        currentWebRoute = url
        webView.loadUrl(url)
    }

    @Suppress("DEPRECATION")
    private fun packageWasUpdatedSinceLastOpen(): Boolean {
        val packageInfo = try {
            packageManager.getPackageInfo(packageName, 0)
        } catch (_: Exception) {
            return false
        }
        val preferences = getSharedPreferences("noryx_webview_asset_revision", MODE_PRIVATE)
        val currentUpdateTime = packageInfo.lastUpdateTime
        val previousUpdateTime = preferences.getLong("last_package_update_time", 0L)
        val wasUpdated = if (previousUpdateTime > 0L) {
            previousUpdateTime != currentUpdateTime
        } else {
            packageInfo.firstInstallTime > 0L && currentUpdateTime > packageInfo.firstInstallTime
        }
        preferences.edit().putLong("last_package_update_time", currentUpdateTime).apply()
        return wasUpdated
    }

    /**
     * يفتح آخر صفحة مصادق عليها دون المرور بصفحة Login عند إعادة إنشاء
     * Activity. المسار محصور في قائمة صفحات assets المعروفة؛ أي قيمة غير
     * صالحة أو قديمة تعود إلى Dashboard، مع الحفاظ على query string للتفاصيل.
     */
    private fun loadRestoredAppPage() {
        if (!webViewReady) return
        if (webViewStateRestored && !webView.url.isNullOrBlank()) {
            val restoredUrl = webView.url.orEmpty()
            webViewStateRestored = false
            currentWebRoute = restoredUrl
            if (forceReloadRestoredWebView && restoredUrl.startsWith("file:///android_asset/")) {
                forceReloadRestoredWebView = false
                webView.reload()
            }
            return
        }
        forceReloadRestoredWebView = false

        val storedRoute = try { androidBridge.getLastNavigationPage().trim() } catch (_: Exception) { "" }
        val page = storedRoute.substringBefore("?")
        val allowedPages = setOf(
            "dashboard.html", "customers.html", "customer.html", "new-debt.html",
            "payment.html", "reports.html", "trade.html", "settings.html", "settings-invoice.html",
            "settings-printing.html",
            "settings-payment-methods.html", "finance.html", "finance-income.html",
            "finance-expenses.html", "finance-savings.html", "finance-ledger.html",
            "invoices.html", "notifications.html", "settings-devices.html", "about.html"
        )
        val route = if (notificationOpenDashboard) { notificationOpenDashboard = false; "dashboard.html" } else if (page in allowedPages) storedRoute else "dashboard.html"
        // Returning users open the validated route directly so the separate
        // index.html/logo.png splash document is not shown a second time.
        // The destination page still runs its normal Firebase Auth guard;
        // current_uid is only used here to select the returning-user route,
        // never as a replacement for Firebase session validation.
        loadPageIfNeeded("file:///android_asset/$route")
    }

    /**
     * تحميل login.html.
     */
    private fun loadLoginPage(
        biometricRetry: Boolean = false,
        forceManualLogin: Boolean = false
    ) {

        if (!webViewReady) {
            return
        }


        val url = when {

            forceManualLogin ->

                "file:///android_asset/login.html?forceManualLogin=1"


            biometricRetry ->

                "file:///android_asset/login.html?biometricRetry=1"


            else ->

                "file:///android_asset/login.html"
        }


        loadPageIfNeeded(url)
    }


    /**
     * هذه الدالة يستدعيها JavaScript:
     *
     * Android.authenticateBiometric()
     *
     * وتعيد النتيجة:
     *
     * success
     * cancelled
     * error
     */
    fun authenticateBiometricFromWeb() {

        if (
            isFinishing ||
            isDestroyed
        ) {
            return
        }


        val availability =
            BiometricHelper.checkAvailability(
                this
            )


        if (
            availability !=
            BiometricHelper.Availability.AVAILABLE
        ) {

            notifyBiometricAuthResult(
                "error"
            )

            return
        }


        /*
         * تأخير بسيط هنا أيضاً.
         *
         * هذا مهم إذا تم استدعاء الدالة
         * مباشرة بعد تحميل login.html.
         */
        mainHandler.postDelayed(
            {

                if (
                    isFinishing ||
                    isDestroyed
                ) {
                    return@postDelayed
                }


                BiometricHelper.authenticate(

                    activity = this,

                    onSuccess = {

                        /*
                         * نجاح البصمة.
                         */
                        notifyBiometricAuthResult(
                            "success"
                        )
                    },

                    onFailure = { _, errorCode ->

                        if (
                            errorCode ==
                            androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED ||

                            errorCode ==
                            androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON ||

                            errorCode ==
                            androidx.biometric.BiometricPrompt.ERROR_CANCELED
                        ) {

                            notifyBiometricAuthResult(
                                "cancelled"
                            )

                        } else {

                            notifyBiometricAuthResult(
                                "error"
                            )
                        }
                    }
                )

            },
            150L
        )
    }


    private fun notifyBiometricAuthResult(
        status: String
    ) {

        executeJavascriptSafely(
            "window.onBiometricAuthResult",
            status,
            rawString = true
        )
    }


    // ============================================================
    // JavaScript Helper
    // ============================================================

    /**
     * إرسال callback إلى JavaScript بأمان.
     *
     * يمنع مشاكل:
     * - WebView غير جاهز
     * - Activity مغلقة
     * - وجود علامات اقتباس داخل JSON
     */
    private fun executeJavascriptSafely(
        functionName: String,
        payload: String,
        rawString: Boolean = false
    ) {

        if (
            !webViewReady ||
            isFinishing ||
            isDestroyed
        ) {
            return
        }

        // A remote refresh arriving while a new HTML document is still being
        // committed can repaint the destination between its initial DOM and
        // its own data initialization. The destination performs its normal
        // first read after load, so skip only this optional refresh window.
        if (functionName == "window.refreshCurrentPageData" && webView.progress < 100) {
            return
        }


        val escaped =
            if (rawString) {

                JSONObject.quote(
                    payload
                )

            } else {

                JSONObject.quote(
                    payload
                )
            }


        mainHandler.post {

            if (
                !webViewReady ||
                isFinishing ||
                isDestroyed
            ) {
                return@post
            }

            if (functionName == "window.refreshCurrentPageData" && webView.progress < 100) {
                return@post
            }


            try {

                webView.evaluateJavascript(

                    "$functionName && " +
                            "$functionName($escaped)",

                    null
                )

            } catch (e: Exception) {

                e.printStackTrace()
            }
        }
    }


    // ============================================================
    // Google Play In-App Updates (Native only)
    // ============================================================

    private fun isInstalledFromGooglePlay(): Boolean {
        return try {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(packageName)
            }
            installer == "com.android.vending"
        } catch (error: Throwable) {
            Log.d("DebtixAppUpdate", "Unable to identify installer", error)
            false
        }
    }

    private fun checkForPlayUpdate(resumeInProgressOnly: Boolean = false) {
        if (isFinishing || isDestroyed || updateCheckInProgress || !activityResumed || !isInstalledFromGooglePlay()) return
        updateCheckInProgress = true
        try {
            appUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    updateCheckInProgress = false
                    if (isFinishing || isDestroyed || !activityResumed) return@addOnSuccessListener

                    // Google Play requires an immediate flow to be resumed whenever
                    // the app returns while the developer-triggered update is active.
                    if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        startPlayUpdate(info, AppUpdateType.IMMEDIATE, info.updatePriority())
                        return@addOnSuccessListener
                    }

                    // While a Play result is still pending, do not launch a new
                    // offer from UPDATE_AVAILABLE; the result callback decides
                    // whether this was a cancellation or a completed flow.
                    if (resumeInProgressOnly) return@addOnSuccessListener

                    when (info.installStatus()) {
                        InstallStatus.DOWNLOADING,
                        InstallStatus.PENDING,
                        InstallStatus.INSTALLING -> return@addOnSuccessListener
                        InstallStatus.DOWNLOADED -> {
                            showFlexibleUpdateReadyDialog()
                            return@addOnSuccessListener
                        }
                    }

                    if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return@addOnSuccessListener

                    val priority = info.updatePriority()
                    val type = if (priority >= 4) AppUpdateType.IMMEDIATE else AppUpdateType.FLEXIBLE
                    if (!info.isUpdateTypeAllowed(type)) {
                        if (type == AppUpdateType.IMMEDIATE) {
                            Log.e("DebtixAppUpdate", "Required immediate update is not allowed; opening the official Play listing")
                            openOfficialPlayPage()
                            finish()
                        } else {
                            Log.d("DebtixAppUpdate", "Optional flexible update is not available for this release")
                        }
                        return@addOnSuccessListener
                    }

                    startPlayUpdate(info, type, priority)
                }
                .addOnFailureListener { error ->
                    updateCheckInProgress = false
                    Log.d("DebtixAppUpdate", "Google Play update check skipped", error)
                }
        } catch (error: Throwable) {
            updateCheckInProgress = false
            Log.d("DebtixAppUpdate", "Google Play In-App Updates unavailable", error)
        }
    }

    private fun startPlayUpdate(info: AppUpdateInfo, type: Int, priority: Int) {
        if (isFinishing || isDestroyed || !activityResumed) return
        pendingUpdateType = type
        pendingUpdatePriority = priority
        updateFlowInProgress = true
        try {
            val started = appUpdateManager.startUpdateFlowForResult(
                info,
                appUpdateResultLauncher,
                AppUpdateOptions.newBuilder(type).build()
            )
            if (!started) {
                updateFlowInProgress = false
                if (type == AppUpdateType.IMMEDIATE) {
                    Log.e("DebtixAppUpdate", "Unable to start required immediate update")
                    openOfficialPlayPage()
                    finish()
                } else {
                    pendingUpdateType = null
                    pendingUpdatePriority = 0
                    Log.w("DebtixAppUpdate", "Unable to start optional flexible update")
                }
            }
        } catch (error: Throwable) {
            updateFlowInProgress = false
            Log.e("DebtixAppUpdate", "Unable to start Google Play update", error)
            if (type == AppUpdateType.IMMEDIATE) {
                openOfficialPlayPage()
                finish()
            } else {
                pendingUpdateType = null
                pendingUpdatePriority = 0
            }
        }
    }

    private fun handleUpdateFlowResult(resultCode: Int) {
        val type = pendingUpdateType
        val priority = pendingUpdatePriority
        val mandatory = type == AppUpdateType.IMMEDIATE || priority >= 4
        updateFlowInProgress = false
        pendingUpdateType = null
        pendingUpdatePriority = 0

        if (resultCode == Activity.RESULT_OK) {
            Log.d("DebtixAppUpdate", "Google Play update flow accepted")
            return
        }

        if (resultCode == Activity.RESULT_CANCELED) {
            Log.d("DebtixAppUpdate", "Google Play update flow canceled")
            if (mandatory) {
                finish()
            } else {
                // Activity Result callbacks can arrive either just before or just
                // after onResume. Skip only the return from Play, not the next open.
                skipNextUpdateCheckOnResume = !activityResumed
            }
            return
        }

        Log.w("DebtixAppUpdate", "Google Play update flow failed with result=$resultCode")
        if (mandatory) {
            finish()
        } else {
            skipNextUpdateCheckOnResume = !activityResumed
        }
    }

    private fun showFlexibleUpdateReadyDialog() {
        if (!activityResumed || isFinishing || isDestroyed || updateReadyDialog?.isShowing == true) return
        updateReadyDialog = AlertDialog.Builder(this)
            .setTitle(R.string.update_downloaded_title)
            .setMessage(R.string.update_downloaded_message)
            .setPositiveButton(R.string.update_complete) { dialog, _ ->
                dialog.dismiss()
                completeFlexibleUpdate()
            }
            .setNegativeButton(R.string.update_later) { dialog, _ -> dialog.dismiss() }
            .setOnDismissListener { updateReadyDialog = null }
            .create()
            .also { it.show() }
    }

    private fun completeFlexibleUpdate() {
        try {
            appUpdateManager.completeUpdate()
                .addOnFailureListener { error ->
                    Log.e("DebtixAppUpdate", "Unable to complete flexible update", error)
                    if (activityResumed && !isFinishing && !isDestroyed) {
                        Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show()
                    }
                }
        } catch (error: Throwable) {
            Log.e("DebtixAppUpdate", "Unable to complete flexible update", error)
            if (activityResumed && !isFinishing && !isDestroyed) {
                Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openOfficialPlayPage() {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        try { startActivity(market) } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }

    // ============================================================
    // Lifecycle
    // ============================================================

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!webViewReady || !::webView.isInitialized || isFinishing || isDestroyed) return
        executeJavascriptSafely("window.onNativeSystemThemeChanged", "{}")
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
        if (updateFlowInProgress) {
            checkForPlayUpdate(resumeInProgressOnly = true)
        } else if (skipNextUpdateCheckOnResume) {
            skipNextUpdateCheckOnResume = false
        } else {
            checkForPlayUpdate()
        }
        if (!::webView.isInitialized) return

        webView.onResume()
        if (!webViewReady || isFinishing || isDestroyed) return

        mainHandler.post {
            if (!webViewReady || isFinishing || isDestroyed) return@post
            try {
                webView.evaluateJavascript(
                    "window.rememberCurrentRoute && window.rememberCurrentRoute();" +
                        "window.restoreBottomNavAfterLifecycle && window.restoreBottomNavAfterLifecycle();",
                    null
                )
            } catch (_: Exception) {}
        }
    }

    override fun onPause() {
        activityResumed = false
        if (::webView.isInitialized) webView.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::webView.isInitialized) {
            try { webView.saveState(outState) } catch (_: Exception) {}
        }
        outState.putInt("debtix_pending_update_type", pendingUpdateType ?: -1)
        outState.putInt("debtix_pending_update_priority", pendingUpdatePriority)
        outState.putBoolean("debtix_update_flow_in_progress", updateFlowInProgress)
        outState.putBoolean("debtix_skip_update_check_on_resume", skipNextUpdateCheckOnResume)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        archiveFirebaseNotificationIntent(intent)
        if (intent?.getStringExtra("debtix_notification_route") == "dashboard.html") {
            notificationOpenDashboard = true
            if (webViewReady) loadPageIfNeeded("file:///android_asset/dashboard.html")
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(remoteRefreshRunnable)
        remoteRefreshScheduled = false
        try { appUpdateManager.unregisterListener(installStateUpdatedListener) } catch (_: Exception) {}
        updateReadyDialog?.dismiss()
        updateReadyDialog = null
        try { unregisterReceiver(syncRemoteReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(notificationStateReceiver) } catch (_: Exception) {}
        try {

            fileChooserCallback
                ?.onReceiveValue(null)

            fileChooserCallback = null

        } catch (_: Exception) {
        }


        try {

            driveExecutor.shutdownNow()

        } catch (_: Exception) {
        }


        try {

            mainHandler.removeCallbacksAndMessages(
                null
            )

        } catch (_: Exception) {
        }


        webViewReady = false

        if (::webView.isInitialized) {
            try {
                cachingWebViewClient?.close()
                webView.stopLoading()
                webView.removeJavascriptInterface("Android")
                webView.webChromeClient = null
                webView.destroy()
            } catch (_: Exception) {
            } finally {
                cachingWebViewClient = null
            }
        }

        super.onDestroy()
    }


    // ============================================================
    // Back
    // ============================================================

    private fun handleSystemBack() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            finish()
        }
    }

}
