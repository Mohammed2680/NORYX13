package com.example.videomix.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayServicesIntegrationTest {

    @Test
    fun admobTestIdsUseOfficialGoogleSamplePublisherPrefix() {
        val samplePublisher = "ca-app-pub-3940256099942544"
        assertTrue(AdMobManager.TEST_APP_ID.startsWith("$samplePublisher~"))
        assertTrue(AdMobManager.TEST_BANNER_ID.startsWith("$samplePublisher/"))
        assertTrue(AdMobManager.TEST_INTERSTITIAL_ID.startsWith("$samplePublisher/"))
        assertTrue(AdMobManager.TEST_REWARDED_ID.startsWith("$samplePublisher/"))
        assertTrue(AdMobManager.TEST_REWARDED_INTERSTITIAL_ID.startsWith("$samplePublisher/"))
        assertTrue(AdMobManager.TEST_NATIVE_ID.startsWith("$samplePublisher/"))
        assertTrue(AdMobManager.TEST_APP_OPEN_ID.startsWith("$samplePublisher/"))
        assertEquals("ca-app-pub-3940256099942544~3347511713", AdMobManager.TEST_APP_ID)
    }

    @Test
    fun reviewPromptRespectsMinimumExportsAndCooldownWindow() {
        val dayMs = 24L * 60L * 60L * 1000L
        val t0 = 1_700_000_000_000L

        assertFalse(
            "Should not prompt before minimum exports",
            PlayInAppReviewManager.shouldPromptReview(
                completedExports = 1,
                lastPromptEpochMs = 0L,
                nowEpochMs = t0,
                minExportsBeforePrompt = 2,
                cooldownDays = 30L
            )
        )

        assertTrue(
            "Should prompt once threshold met and never prompted before",
            PlayInAppReviewManager.shouldPromptReview(
                completedExports = 2,
                lastPromptEpochMs = 0L,
                nowEpochMs = t0,
                minExportsBeforePrompt = 2,
                cooldownDays = 30L
            )
        )

        assertFalse(
            "Should suppress prompt within cooldown window",
            PlayInAppReviewManager.shouldPromptReview(
                completedExports = 5,
                lastPromptEpochMs = t0,
                nowEpochMs = t0 + 10L * dayMs,
                minExportsBeforePrompt = 2,
                cooldownDays = 30L
            )
        )

        assertTrue(
            "Should allow prompt again after cooldown expires",
            PlayInAppReviewManager.shouldPromptReview(
                completedExports = 5,
                lastPromptEpochMs = t0,
                nowEpochMs = t0 + 31L * dayMs,
                minExportsBeforePrompt = 2,
                cooldownDays = 30L
            )
        )
    }
}
