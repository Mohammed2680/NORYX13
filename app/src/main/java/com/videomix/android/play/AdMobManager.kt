package com.videomix.android.play

import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized Google AdMob configuration and background-safe initialization helper.
 *
 * All IDs below are Google's official sample/test IDs. Replace [TEST_APP_ID] (via
 * `manifestPlaceholders["admobAppId"]` in `app/build.gradle.kts`) and ad unit IDs with
 * production IDs from the AdMob console before publishing to Google Play.
 */
object AdMobManager {
    private const val TAG = "AdMobManager"

    // Official Google AdMob sample/test IDs
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
    const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

    private val initialized = AtomicBoolean(false)
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Initializes the Google Mobile Ads SDK once on a background thread so app startup
     * remains responsive and non-blocking.
     */
    fun initialize(
        context: Context,
        onInitialized: (() -> Unit)? = null
    ) {
        if (!initialized.compareAndSet(false, true)) {
            onInitialized?.invoke()
            return
        }
        val appContext = context.applicationContext
        initScope.launch {
            runCatching {
                MobileAds.initialize(appContext) { status ->
                    Log.d(TAG, "MobileAds initialized with ${status.adapterStatusMap.size} adapter(s)")
                    onInitialized?.invoke()
                }
            }.onFailure { error ->
                initialized.set(false)
                Log.w(TAG, "MobileAds initialization skipped: ${error.message}")
            }
        }
    }

    /**
     * Creates a banner [AdView] configured with the supplied ad unit ID (defaults to Google's
     * official test banner ID). Call [AdView.loadAd] when ready to display.
     */
    fun createBannerAdView(
        context: Context,
        adUnitId: String = TEST_BANNER_ID,
        adSize: AdSize = AdSize.BANNER
    ): AdView = AdView(context).apply {
        setAdSize(adSize)
        this.adUnitId = adUnitId
    }

    fun buildAdRequest(): AdRequest = AdRequest.Builder().build()
}
