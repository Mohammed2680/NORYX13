package com.videomix.android.play

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Non-intrusive Google Play In-App Review helper.
 *
 * Gates prompts behind a minimum completed export count and a cooldown window so the review
 * dialog never interrupts active editing or nags users.
 */
object PlayInAppReviewManager {
    private const val TAG = "PlayInAppReview"
    private const val PREFS_NAME = "videomix_play_review"
    private const val KEY_COMPLETED_EXPORTS = "completed_exports_count"
    private const val KEY_LAST_PROMPT_MS = "last_review_prompt_ms"

    const val DEFAULT_MIN_EXPORTS = 2
    const val DEFAULT_COOLDOWN_DAYS = 30L
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    /**
     * Pure gating rule used to decide whether a review prompt should be requested.
     */
    fun shouldPromptReview(
        completedExports: Int,
        lastPromptEpochMs: Long,
        nowEpochMs: Long,
        minExportsBeforePrompt: Int = DEFAULT_MIN_EXPORTS,
        cooldownDays: Long = DEFAULT_COOLDOWN_DAYS
    ): Boolean {
        if (completedExports < minExportsBeforePrompt) return false
        if (lastPromptEpochMs <= 0L) return true
        val cooldownMs = cooldownDays.coerceAtLeast(1L) * MILLIS_PER_DAY
        return (nowEpochMs - lastPromptEpochMs) >= cooldownMs
    }

    /**
     * Increments the successful export counter and returns the new total.
     */
    fun recordSuccessfulExport(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val next = prefs.getInt(KEY_COMPLETED_EXPORTS, 0) + 1
        prefs.edit().putInt(KEY_COMPLETED_EXPORTS, next).apply()
        return next
    }

    /**
     * Non-intrusive hook suitable for calling after a user completes a meaningful action
     * (such as exporting a video). Automatically respects export threshold and cooldown.
     */
    fun maybeRequestReview(
        activity: Activity,
        minExportsBeforePrompt: Int = DEFAULT_MIN_EXPORTS,
        cooldownDays: Long = DEFAULT_COOLDOWN_DAYS,
        nowEpochMs: Long = System.currentTimeMillis(),
        onComplete: () -> Unit = {}
    ) {
        val prefs = activity.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val completedExports = prefs.getInt(KEY_COMPLETED_EXPORTS, 0)
        val lastPromptMs = prefs.getLong(KEY_LAST_PROMPT_MS, 0L)

        if (!shouldPromptReview(completedExports, lastPromptMs, nowEpochMs, minExportsBeforePrompt, cooldownDays)) {
            onComplete()
            return
        }

        prefs.edit().putLong(KEY_LAST_PROMPT_MS, nowEpochMs).apply()
        requestReviewNow(activity, onComplete)
    }

    /**
     * Directly requests and launches the Play In-App Review flow if supported by the device.
     */
    fun requestReviewNow(
        activity: Activity,
        onComplete: () -> Unit = {}
    ) {
        runCatching {
            val manager: ReviewManager = ReviewManagerFactory.create(activity.applicationContext)
            manager.requestReviewFlow()
                .addOnSuccessListener { reviewInfo ->
                    if (activity.isFinishing || activity.isDestroyed) {
                        onComplete()
                        return@addOnSuccessListener
                    }
                    manager.launchReviewFlow(activity, reviewInfo)
                        .addOnCompleteListener { onComplete() }
                }
                .addOnFailureListener { error ->
                    Log.d(TAG, "In-app review unavailable: ${error.message}")
                    onComplete()
                }
        }.onFailure { error ->
            Log.d(TAG, "In-app review failed safely: ${error.message}")
            onComplete()
        }
    }
}
