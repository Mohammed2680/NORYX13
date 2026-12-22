package com.videomix.android

import com.videomix.android.data.MotionCategory
import com.videomix.android.data.OpenSourceClipGraphicsLibrary
import com.videomix.android.data.OpenSourceEffectsCatalog
import com.videomix.android.data.OpenSourceMotionLibrary
import com.videomix.android.data.OpenSourceStickerLibrary
import com.videomix.android.data.StickerCategory
import com.videomix.android.domain.ClipGraphicPreset
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.ColorFilterCatalog
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.MotionPreset
import com.videomix.android.domain.VolumeEnvelopePoint
import com.videomix.android.domain.sampleVolumeEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFeaturesUnitTest {

    @Test
    fun colorFilterCatalog_containsAll17Categories() {
        assertEquals(17, ColorFilterCatalog.categories.size)
        assertTrue(ColorFilterCatalog.allPresets.isNotEmpty())
        assertEquals("none", ColorFilterCatalog.findById("unknown_id").id)
    }

    @Test
    fun colorFilterCatalog_combineWithAdjustments_scalesByIntensity() {
        val base = ColorAdjustments(brightness = 0.1, contrast = 1.0, saturation = 1.0)
        // Zero intensity returns base unchanged
        assertEquals(base, ColorFilterCatalog.combineWithAdjustments(base, "nn01", 0.0))
        // None filter returns base unchanged
        assertEquals(base, ColorFilterCatalog.combineWithAdjustments(base, "none", 1.0))
        // Full intensity combines nn01 (neo noir: dark, high contrast, low saturation)
        val combinedFull = ColorFilterCatalog.combineWithAdjustments(base, "nn01", 1.0)
        val combinedHalf = ColorFilterCatalog.combineWithAdjustments(base, "nn01", 0.5)
        assertTrue(combinedFull.contrast > combinedHalf.contrast)
        assertTrue(combinedHalf.contrast > base.contrast)
        assertTrue(combinedFull.saturation < combinedHalf.saturation)
        assertTrue(combinedFull.brightness < base.brightness)
    }

    @Test
    fun sampleVolumeEnvelope_interpolatesAndClampsProperly() {
        assertEquals(1.0f, sampleVolumeEnvelope(emptyList(), 0.5f), 0.0001f)

        val points = listOf(
            VolumeEnvelopePoint(timeFraction = 0.0f, volume = 0.0f),
            VolumeEnvelopePoint(timeFraction = 0.5f, volume = 2.0f),
            VolumeEnvelopePoint(timeFraction = 1.0f, volume = 0.5f)
        )
        assertEquals(0.0f, sampleVolumeEnvelope(points, -0.2f), 0.0001f)
        assertEquals(1.0f, sampleVolumeEnvelope(points, 0.25f), 0.0001f)
        assertEquals(2.0f, sampleVolumeEnvelope(points, 0.5f), 0.0001f)
        assertEquals(1.25f, sampleVolumeEnvelope(points, 0.75f), 0.0001f)
        assertEquals(0.5f, sampleVolumeEnvelope(points, 1.5f), 0.0001f)
    }

    @Test
    fun openSourceStickerLibrary_parsesKeysAndSearches() {
        assertTrue(OpenSourceStickerLibrary.allStickers.size >= 100)
        assertEquals(9, StickerCategory.entries.size)

        // Emoji key parsing
        assertEquals("🔥", OpenSourceStickerLibrary.parseEmojiKey("emoji:🔥"))
        assertNull(OpenSourceStickerLibrary.parseEmojiKey("star"))

        // Badge key parsing
        val parsedBadge = OpenSourceStickerLibrary.parseBadgeKey("badge:جديد|E11D48")
        assertNotNull(parsedBadge)
        assertEquals("جديد", parsedBadge!!.first)
        assertEquals(0xFFE11D48L, parsedBadge.second)
        assertNull(OpenSourceStickerLibrary.parseBadgeKey("emoji:❤️"))

        // Search and category filtering
        val badgeResults = OpenSourceStickerLibrary.byCategory(StickerCategory.BADGES)
        assertTrue(badgeResults.size >= 12)
        val searchResults = OpenSourceStickerLibrary.search("جديد", StickerCategory.BADGES)
        assertTrue(searchResults.any { it.badgeText == "جديد" })
    }

    @Test
    fun editorPanelsAndClipGraphics_areSeparatedAndComplete() {
        assertEquals(31, ClipGraphicPreset.entries.size)
        val panels = EditorPanel.entries.toSet()
        val expected = setOf(
            EditorPanel.ADJUST,
            EditorPanel.ROTATE_MIRROR,
            EditorPanel.CLIP_GRAPHICS,
            EditorPanel.SPEED,
            EditorPanel.SPEED_CURVE,
            EditorPanel.PAN_ZOOM,
            EditorPanel.VIGNETTE,
            EditorPanel.VOLUME_ENVELOPE,
            EditorPanel.EQ,
            EditorPanel.REVERB,
            EditorPanel.VOICE_CHANGER,
            EditorPanel.NOISE_REDUCER,
            EditorPanel.CLIP_INFO
        )
        assertTrue(panels.containsAll(expected))
    }

    @Test
    fun openSourceEffectsCatalog_contains10ShadersWithLicensesAndSearch() {
        assertEquals(10, OpenSourceEffectsCatalog.entries.size)
        assertEquals(10, OpenSourceEffectsCatalog.allEffects.size)
        assertTrue(OpenSourceEffectsCatalog.entries.all { it.license == "MIT" || it.license == "Apache 2.0" })
        val halftoneMatches = OpenSourceEffectsCatalog.search("halftone") { it.name }
        assertTrue(halftoneMatches.any { it.sourceRepo == "glslify/glsl-halftone" })
        val gpuImageMatches = OpenSourceEffectsCatalog.search("gpuimage") { it.name }
        assertTrue(gpuImageMatches.size >= 4)
    }

    @Test
    fun openSourceMotionLibrary_evaluatesRealTransformsAndFilters() {
        assertEquals(18, OpenSourceMotionLibrary.entries.size)
        assertEquals(5, MotionCategory.entries.size)
        assertTrue(OpenSourceMotionLibrary.search("heart").any { it.preset == MotionPreset.HEARTBEAT })

        val hb = OpenSourceMotionLibrary.evaluate(MotionPreset.HEARTBEAT, 0.2f, 65L)
        assertTrue(hb.scaleX > 1.05f && hb.scaleY > 1.05f)

        val rb = OpenSourceMotionLibrary.evaluate(MotionPreset.RUBBER_BAND, 0.3f, 200L)
        assertTrue(kotlin.math.abs(rb.scaleX - rb.scaleY) > 0.01f)

        val tilt = OpenSourceMotionLibrary.evaluate(MotionPreset.TILT_3D, 0.5f, 400L)
        assertTrue(kotlin.math.abs(tilt.rotationY) > 1.0f)

        val punchStart = OpenSourceMotionLibrary.evaluate(MotionPreset.ZOOM_PUNCH, 0f, 0L)
        val punchEnd = OpenSourceMotionLibrary.evaluate(MotionPreset.ZOOM_PUNCH, 1f, 600L)
        assertTrue(punchStart.scaleX > punchEnd.scaleX)

        val slideStart = OpenSourceMotionLibrary.evaluate(MotionPreset.SLIDE_REVEAL, 0f, 0L)
        val slideEnd = OpenSourceMotionLibrary.evaluate(MotionPreset.SLIDE_REVEAL, 1f, 900L)
        assertTrue(slideStart.tx < -0.15f && kotlin.math.abs(slideEnd.tx) < 0.01f)
    }

    @Test
    fun openSourceClipGraphicsLibrary_filtersAndTags12NewTemplates() {
        assertEquals(31, OpenSourceClipGraphicsLibrary.entries.size)
        assertEquals(12, OpenSourceClipGraphicsLibrary.entries.count { it.isNewTemplate })
        val newsResults = OpenSourceClipGraphicsLibrary.filter(null, "عاجل", isArabic = true, sortAlpha = false)
        assertTrue(newsResults.contains(ClipGraphicPreset.BREAKING_NEWS))
        val comicResults = OpenSourceClipGraphicsLibrary.filter(null, "comic", isArabic = false, sortAlpha = true)
        assertTrue(comicResults.contains(ClipGraphicPreset.COMIC_POP))
    }
}
