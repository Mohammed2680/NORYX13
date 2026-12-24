package com.videomix.android

import com.videomix.android.data.ChromaKeyProcessor
import com.videomix.android.data.MotionCategory
import com.videomix.android.data.OpenSourceClipGraphicsLibrary
import com.videomix.android.data.OpenSourceEffectsCatalog
import com.videomix.android.data.OpenSourceMotionLibrary
import com.videomix.android.data.OpenSourceStickerLibrary
import com.videomix.android.data.OpenSourceTransitionsLibrary
import com.videomix.android.data.StickerCategory
import com.videomix.android.data.TransitionLibraryCategory
import com.videomix.android.domain.ChromaKeySettings
import com.videomix.android.domain.ClipAudioSettings
import com.videomix.android.domain.ClipGraphicPreset
import com.videomix.android.domain.ColorAdjustments
import com.videomix.android.domain.ColorFilterCatalog
import com.videomix.android.domain.EditorClip
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorLayer
import com.videomix.android.domain.EditorPanel
import com.videomix.android.domain.EditorTransition
import com.videomix.android.domain.EditorTransitionOverride
import com.videomix.android.domain.EffectLayerSpecs
import com.videomix.android.domain.LayerCropSettings
import com.videomix.android.domain.LayerEffectStyle
import com.videomix.android.domain.LayerMaskShape
import com.videomix.android.domain.LayerType
import com.videomix.android.domain.MotionPreset
import com.videomix.android.domain.VolumeEnvelopePoint
import com.videomix.android.domain.sampleVolumeEnvelope
import com.videomix.android.ui.screens.editor.resolveActiveTransition
import com.videomix.android.ui.screens.safeCoerceFloat
import com.videomix.android.ui.screens.safeCoerceLong
import com.videomix.android.ui.screens.snapMsToPlayhead
import com.videomix.android.ui.screens.trimClipLeftOfPlayhead
import com.videomix.android.ui.screens.trimClipRightOfPlayhead
import com.videomix.android.ui.screens.trimLayerLeftOfPlayhead
import com.videomix.android.ui.screens.trimLayerRightOfPlayhead
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
    fun stickerPacksAndAnimatedLottiePacks_areCompleteAndMapped() {
        val staticPacks = OpenSourceStickerLibrary.staticPacks
        assertTrue(staticPacks.size >= 9)
        assertTrue(staticPacks.all { OpenSourceStickerLibrary.stickersForPack(it).isNotEmpty() })

        val lottiePacks = com.videomix.android.data.AnimatedStickerStore.bundledLottiePacks
        val lottieStickers = com.videomix.android.data.AnimatedStickerStore.bundledLottieStickers
        assertEquals(4, lottiePacks.size)
        assertTrue(lottieStickers.size >= 15)
        val packIds = lottiePacks.map { it.id }.toSet()
        assertTrue(lottieStickers.all { it.packId in packIds && it.assetPath.startsWith("lottie/") && it.assetPath.endsWith(".json") })
        assertTrue(lottiePacks.all { com.videomix.android.data.AnimatedStickerStore.stickersInPack(it.id).isNotEmpty() })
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

    @Test
    fun openSourceTransitionsLibrary_contains28GlTransitionsWithFilteringAndAttribution() {
        assertEquals(28, OpenSourceTransitionsLibrary.all.size)
        assertEquals(28, EditorTransition.entries.size)
        assertEquals(listOf(0.5f, 1.0f, 1.5f, 2.0f), OpenSourceTransitionsLibrary.durationPresets)
        assertTrue(OpenSourceTransitionsLibrary.SOURCE_ATTRIBUTION.contains("MIT"))
        assertTrue(
            OpenSourceTransitionsLibrary.all.all {
                it.license == "MIT" && it.sourceRepo.contains("gl-transitions")
            }
        )

        val nonAllCategories = TransitionLibraryCategory.entries.filter { it != TransitionLibraryCategory.ALL }
        assertTrue(nonAllCategories.all { cat -> OpenSourceTransitionsLibrary.filter(cat).isNotEmpty() })

        val threeD = OpenSourceTransitionsLibrary.filter(TransitionLibraryCategory.THREE_D)
        assertTrue(threeD.any { it.transition == EditorTransition.CUBE_3D })
        assertTrue(threeD.any { it.transition == EditorTransition.DOORWAY })

        val cubeQuery = OpenSourceTransitionsLibrary.filter(TransitionLibraryCategory.ALL, "cube")
        assertTrue(cubeQuery.any { it.transition == EditorTransition.CUBE_3D })

        val heartArQuery = OpenSourceTransitionsLibrary.filter(TransitionLibraryCategory.ALL, "قلب")
        assertTrue(heartArQuery.any { it.transition == EditorTransition.HEART })
    }

    @Test
    fun timelineHelpers_snapAndTrimWithMinimumDurationAndStillImageGuards() {
        val (snapped, didSnap) = snapMsToPlayhead(candidateMs = 2080L, playheadMs = 2000L, thresholdMs = 120L)
        assertEquals(2000L, snapped)
        assertTrue(didSnap)

        val (unsnapped, didUnsnap) = snapMsToPlayhead(candidateMs = 2250L, playheadMs = 2000L, thresholdMs = 120L)
        assertEquals(2250L, unsnapped)
        assertFalse(didUnsnap)

        val videoClip = EditorClip(id = "c1", uriString = "file://a.mp4", name = "A", durationMs = 5000L)
        assertEquals(1500L, trimClipLeftOfPlayhead(videoClip, 1500L)?.trimStartMs)
        assertNull(trimClipLeftOfPlayhead(videoClip, 4800L)) // leaves < 350ms
        assertEquals(3000L, trimClipRightOfPlayhead(videoClip, 3000L)?.trimEndMs)
        assertNull(trimClipRightOfPlayhead(videoClip, 200L)) // leaves < 350ms

        val stillClip = videoClip.copy(id = "img1", isStillImage = true)
        assertNull(trimClipLeftOfPlayhead(stillClip, 1500L))
        assertNull(trimClipRightOfPlayhead(stillClip, 3000L))

        val layer = EditorLayer(id = "l1", name = "Text", type = LayerType.TEXT, startMs = 1000L, endMs = 4000L)
        assertEquals(1800L, trimLayerLeftOfPlayhead(layer, 1800L, totalDurationMs = 5000L)?.startMs)
        assertNull(trimLayerLeftOfPlayhead(layer, 3800L, totalDurationMs = 5000L))
        assertEquals(3200L, trimLayerRightOfPlayhead(layer, 3200L, totalDurationMs = 5000L)?.endMs)
        assertNull(trimLayerRightOfPlayhead(layer, 1200L, totalDurationMs = 5000L))
    }

    @Test
    fun chromaKeyProcessor_showMaskAndDetailCurveAffectOutputAndHash() {
        val src = intArrayOf(
            0xFF00C853.toInt(), // exact key green
            0xFF80C090.toInt(), // semi-matched green edge (dist ~ 0.25 in CbCr)
            0xFFE53935.toInt()  // red foreground
        )
        val maskOut = IntArray(src.size)
        val maskSettings = ChromaKeySettings(enabled = true, showMask = true, detailCurve = 0.5f)
        ChromaKeyProcessor.applyChromaKeyPixels(src, maskOut, maskSettings)
        for (px in maskOut) {
            val a = (px ushr 24) and 0xFF
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            assertEquals(255, a)
            assertEquals(r, g)
            assertEquals(g, b)
        }

        val lowCurveOut = IntArray(src.size)
        val highCurveOut = IntArray(src.size)
        val lowSettings = ChromaKeySettings(
            enabled = true,
            similarity = 0.10f,
            smoothness = 0.30f,
            detailCurve = 0.2f
        )
        val highSettings = lowSettings.copy(detailCurve = 0.8f)
        ChromaKeyProcessor.applyChromaKeyPixels(src, lowCurveOut, lowSettings)
        ChromaKeyProcessor.applyChromaKeyPixels(src, highCurveOut, highSettings)
        val lowAlpha = (lowCurveOut[1] ushr 24) and 0xFF
        val highAlpha = (highCurveOut[1] ushr 24) and 0xFF
        assertTrue("Expected higher detailCurve alpha ($highAlpha) > lower ($lowAlpha)", highAlpha > lowAlpha)

        assertNotEquals(
            ChromaKeyProcessor.settingsHash(lowSettings),
            ChromaKeyProcessor.settingsHash(highSettings)
        )
        assertNotEquals(
            ChromaKeyProcessor.settingsHash(lowSettings),
            ChromaKeyProcessor.settingsHash(lowSettings.copy(showMask = true))
        )
    }

    @Test
    fun clipAudioSettings_stereoBalanceAndJsonBackwardCompatibility() {
        val defaults = ClipAudioSettings()
        assertEquals(1.0f, defaults.leftVolume, 0.0001f)
        assertEquals(1.0f, defaults.rightVolume, 0.0001f)
        assertTrue(defaults.isDefault)
        assertFalse(defaults.hasActiveEffects())

        val panned = ClipAudioSettings(volume = 1.5f, leftVolume = 0.4f, rightVolume = 1.0f)
        assertEquals(0.6f, panned.effectiveLeftGain, 0.0001f)
        assertEquals(1.5f, panned.effectiveRightGain, 0.0001f)
        assertFalse(panned.isDefault)
        assertTrue(panned.hasActiveEffects())

        val json = Json { ignoreUnknownKeys = true }
        val legacyAudio = json.decodeFromString<ClipAudioSettings>("""{"volume":1.2,"muted":false}""")
        assertEquals(1.0f, legacyAudio.leftVolume, 0.0001f)
        assertEquals(1.0f, legacyAudio.rightVolume, 0.0001f)

        val legacyChroma = json.decodeFromString<ChromaKeySettings>("""{"enabled":true,"similarity":0.4}""")
        assertFalse(legacyChroma.showMask)
        assertEquals(0.5f, legacyChroma.detailCurve, 0.0001f)
    }

    @Test
    fun layerCropSettings_clampsBoundsAndDecodesLegacyLayerJson() {
        val defaultCrop = LayerCropSettings()
        assertFalse(defaultCrop.isActive)
        val bounds = defaultCrop.safeBounds()
        assertEquals(0f, bounds[0], 0.0001f)
        assertEquals(0f, bounds[1], 0.0001f)
        assertEquals(1f, bounds[2], 0.0001f)
        assertEquals(1f, bounds[3], 0.0001f)

        val extreme = LayerCropSettings(enabled = true, left = 0.8f, right = 0.8f, top = 0.6f, bottom = 0.6f)
        assertTrue(extreme.isActive)
        val safe = extreme.safeBounds()
        assertTrue("Remaining width must be >= 0.10", safe[2] - safe[0] >= 0.099f)
        assertTrue("Remaining height must be >= 0.10", safe[3] - safe[1] >= 0.099f)

        val maskedOnly = LayerCropSettings(enabled = true, maskEnabled = true, maskShape = LayerMaskShape.HEART)
        assertTrue(maskedOnly.isActive)

        val json = Json { ignoreUnknownKeys = true }
        val legacyLayer = json.decodeFromString<EditorLayer>("""{"name":"Old","type":"IMAGE"}""")
        assertFalse(legacyLayer.crop.enabled)
        assertEquals(LayerMaskShape.ROUNDED, legacyLayer.crop.maskShape)
    }

    @Test
    fun resolveActiveTransition_tracksBoundaryOverridesAndProgress() {
        val clipA = EditorClip(id = "c1", uriString = "file://a.mp4", name = "A", durationMs = 4000L)
        val clipB = EditorClip(id = "c2", uriString = "file://b.mp4", name = "B", durationMs = 4000L)
        val clipC = EditorClip(id = "c3", uriString = "file://c.mp4", name = "C", durationMs = 4000L)

        // Single clip never triggers transition
        assertNull(resolveActiveTransition(EditorDraft(clips = listOf(clipA)), 2000L))

        val draft = EditorDraft(
            clips = listOf(clipA, clipB, clipC),
            transition = EditorTransition.FADE,
            transitionSeconds = 1.0,
            defaultTransitionDurationSec = 1.0f,
            transitionOverrides = listOf(
                EditorTransitionOverride(
                    fromClipId = "c2",
                    toClipId = "c3",
                    transition = EditorTransition.CUBE_3D,
                    durationSeconds = 0.8
                )
            )
        )

        // Far from boundary
        assertNull(resolveActiveTransition(draft, 1500L))

        // Exact cut between A and B (4000ms) -> default FADE at 50%
        val firstCut = resolveActiveTransition(draft, 4000L)
        assertNotNull(firstCut)
        assertEquals(0, firstCut!!.boundaryIndex)
        assertEquals(EditorTransition.FADE, firstCut.transition)
        assertEquals(0.5f, firstCut.progress, 0.01f)

        // Exact cut between B and C (8000ms) -> overridden CUBE_3D at 50%
        val secondCut = resolveActiveTransition(draft, 8000L)
        assertNotNull(secondCut)
        assertEquals(1, secondCut!!.boundaryIndex)
        assertEquals(EditorTransition.CUBE_3D, secondCut.transition)
        assertEquals(800L, secondCut.durationMs)
        assertEquals(0.5f, secondCut.progress, 0.01f)
    }

    @Test
    fun timelineDragSafety_guardsInvertedRangesNaNAndEdgeLayers() {
        // Inverted min/max ranges must never throw IllegalArgumentException
        assertEquals(500L, safeCoerceLong(value = 200L, minVal = 500L, maxVal = 100L))
        assertEquals(250L, safeCoerceLong(value = 250L, minVal = 100L, maxVal = 500L))

        // Non-finite floats must safely fall back to finite bounds
        assertEquals(10f, safeCoerceFloat(Float.NaN, 10f, 50f), 0.0001f)
        assertEquals(10f, safeCoerceFloat(Float.POSITIVE_INFINITY, 10f, 50f), 0.0001f)
        assertEquals(0f, safeCoerceFloat(Float.NaN, Float.NaN, Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(20f, safeCoerceFloat(5f, 20f, 10f), 0.0001f)

        // Layers extending beyond totalDurationMs must return null safely without throwing
        val edgeLayer = EditorLayer(
            id = "edge",
            name = "Edge",
            type = LayerType.TEXT,
            startMs = 6000L,
            endMs = 7000L
        )
        assertNull(trimLayerLeftOfPlayhead(edgeLayer, playheadMs = 2000L, totalDurationMs = 4000L))
        assertNull(trimLayerRightOfPlayhead(edgeLayer, playheadMs = 2000L, totalDurationMs = 4000L))
    }

    @Test
    fun effectLayerSpecs_coversMosaicBlurParamsBoxAndLegacyJson() {
        // Mosaic block size strictly follows 5..20 range from reference screenshots
        val mosaicSpecs = EffectLayerSpecs.paramSpecsFor(com.videomix.android.domain.EditorEffect.PIXELATE)
        assertEquals(1, mosaicSpecs.size)
        assertEquals(EffectLayerSpecs.PARAM_BLOCK_SIZE, mosaicSpecs[0].key)
        assertEquals(5f, mosaicSpecs[0].min, 0.001f)
        assertEquals(20f, mosaicSpecs[0].max, 0.001f)
        assertTrue(
            EffectLayerSpecs.mosaicCellPx(20f, 1080f) > EffectLayerSpecs.mosaicCellPx(5f, 1080f)
        )

        // Default params and custom overrides resolve cleanly per layer
        val fxLayer = EditorLayer(
            id = "fx1",
            name = "Basic - Mosaic",
            type = LayerType.EFFECT,
            effectCategoryId = "basic",
            effectParams = mapOf(EffectLayerSpecs.PARAM_BLOCK_SIZE to 20f),
            effectWidthFraction = 0.5f,
            effectHeightFraction = 0.4f,
            effectShape = LayerMaskShape.ROUNDED,
            style = LayerEffectStyle(visualEffect = com.videomix.android.domain.EditorEffect.PIXELATE)
        )
        assertEquals(20f, EffectLayerSpecs.resolveParam(fxLayer, EffectLayerSpecs.PARAM_BLOCK_SIZE, 10f), 0.001f)
        val box = EffectLayerSpecs.computeBox(
            fxLayer,
            com.videomix.android.domain.LayerAnimSample(),
            canvasW = 1000f,
            canvasH = 2000f
        )
        assertEquals(500f, box.centerX, 0.1f)
        assertEquals(1000f, box.centerY, 0.1f)
        assertEquals(500f, box.width, 0.1f)
        assertEquals(800f, box.height, 0.1f)

        // Shader ID mapping covers Pixelate and Blur distinctly
        assertEquals(2, EffectLayerSpecs.shaderEffectId(com.videomix.android.domain.EditorEffect.PIXELATE))
        assertEquals(1, EffectLayerSpecs.shaderEffectId(com.videomix.android.domain.EditorEffect.BLUR))
        assertEquals(1, EffectLayerSpecs.maskShapeId(LayerMaskShape.ROUNDED))

        // Timeline label format matches "<Category> - <EffectName>"
        val label = EffectLayerSpecs.formatTimelineLabel(fxLayer, "فسيفساء", isArabic = true)
        assertEquals("التأثيرات الأساسية - فسيفساء", label)

        // Legacy layer JSON without FX properties must decode cleanly with safe defaults
        val json = Json { ignoreUnknownKeys = true }
        val legacy = json.decodeFromString<EditorLayer>("""{"name":"OldFX","type":"EFFECT"}""")
        assertEquals("basic", legacy.effectCategoryId)
        assertTrue(legacy.effectParams.isEmpty())
        assertEquals(LayerMaskShape.RECTANGLE, legacy.effectShape)
        assertFalse(legacy.isPinned)
    }

    @Test
    fun splitScreenPresets_applySafeBoundsAndToggleCrop() {
        val base = EditorLayer(
            id = "vid1",
            name = "Overlay",
            type = LayerType.VIDEO,
            x = 0.5f,
            y = 0.5f,
            scale = 1f,
            rotation = 25f
        )
        val presets = com.videomix.android.ui.screens.editor.DarkSplitScreenPresets
        assertTrue(presets.size >= 5)

        val leftHalf = presets.first { it.id == "left" }
        val appliedLeft = com.videomix.android.ui.screens.editor.applySplitScreenPreset(base, leftHalf)
        assertEquals(0.25f, appliedLeft.x, 0.001f)
        assertEquals(0f, appliedLeft.rotation, 0.001f)
        assertTrue(appliedLeft.crop.enabled)
        assertEquals(0.5f, appliedLeft.crop.right, 0.001f)

        val fullFrame = presets.first { it.id == "full" }
        val appliedFull = com.videomix.android.ui.screens.editor.applySplitScreenPreset(appliedLeft, fullFrame)
        assertEquals(0.5f, appliedFull.x, 0.001f)
        assertFalse(appliedFull.crop.enabled)
        assertEquals(0f, appliedFull.crop.right, 0.001f)

        presets.forEach { p ->
            val out = com.videomix.android.ui.screens.editor.applySplitScreenPreset(base, p)
            assertTrue(out.x in 0.05f..0.95f)
            assertTrue(out.y in 0.05f..0.95f)
            assertTrue(out.scale in 0.25f..3.5f)
        }
    }

    @Test
    fun extractClipAudioAsLayer_createsTrackAtClipOffsetAndMutesClip() {
        val c1 = EditorClip(id = "c1", uriString = "file://a.mp4", name = "Intro.mp4", durationMs = 4000L)
        val c2 = EditorClip(
            id = "c2",
            uriString = "file://b.mp4",
            name = "Main.mp4",
            durationMs = 6000L,
            audioSettings = ClipAudioSettings(volume = 1.2f, muted = false)
        )
        val draft = EditorDraft(
            clips = listOf(c1, c2),
            selectedClipIndex = 1,
            transition = EditorTransition.FADE,
            transitionSeconds = 0.5
        )
        val expectedOffset = com.videomix.android.domain.clipTimelineOffsetMs(draft, 1)
        assertEquals(3500L, expectedOffset)

        val (updated, track) = com.videomix.android.domain.extractClipAudioAsLayer(
            draft = draft,
            clipIndex = 1,
            extractedUri = "file:///data/extracted/main.m4a",
            displayName = "Extracted Main",
            durationMs = 5900L
        )
        assertEquals(1, updated.audioTracks.size)
        assertEquals(track.id, updated.audioTracks.first().id)
        assertEquals(3500L, track.offsetMs)
        assertEquals(5900L, track.durationMs)
        assertEquals(0L, track.trimStartMs)
        assertEquals(5900L, track.sourceDurationMs)
        assertEquals(1.2f, track.volume, 0.001f)
        assertFalse(track.muted)
        assertTrue(updated.clips[1].audioSettings.muted)
        assertFalse(updated.clips[0].audioSettings.muted)

        val dup = com.videomix.android.domain.duplicateAudioTrackInDraft(updated, track.id)
        assertNotNull(dup)
        assertEquals(2, dup!!.first.audioTracks.size)

        val afterDelete = com.videomix.android.domain.removeAudioTrackFromDraft(dup.first, track.id)
        assertEquals(1, afterDelete.audioTracks.size)
        assertEquals(dup.second.id, afterDelete.audioTracks.first().id)
    }

    @Test
    fun extractVideoLayerAudioAsLayer_createsTrackAtLayerStartAndMutesLayer() {
        val clip = EditorClip(id = "c1", uriString = "file://a.mp4", name = "Base.mp4", durationMs = 10000L)
        val videoLayer = EditorLayer(
            id = "vl1",
            name = "Overlay.mp4",
            type = LayerType.VIDEO,
            startMs = 2000L,
            endMs = 6000L,
            mediaUri = "file://overlay.mp4",
            muteVideoAudio = false
        )
        val draft = EditorDraft(clips = listOf(clip), layers = listOf(videoLayer))
        val res = com.videomix.android.domain.extractVideoLayerAudioAsLayer(
            draft = draft,
            layerId = "vl1",
            extractedUri = "file:///data/extracted/overlay.m4a",
            displayName = "Extracted Overlay",
            durationMs = 4200L
        )
        assertNotNull(res)
        val (updated, track) = res!!
        assertEquals(2000L, track.offsetMs)
        assertEquals(4000L, track.durationMs)
        assertEquals(0L, track.trimStartMs)
        assertEquals(4200L, track.sourceDurationMs)
        assertTrue(updated.layers.first().muteVideoAudio)
        assertEquals(1, updated.audioTracks.size)

        val unmutedRes = com.videomix.android.domain.extractVideoLayerAudioAsLayer(
            draft = draft,
            layerId = "vl1",
            extractedUri = "file:///data/extracted/overlay2.m4a",
            displayName = "Extracted Overlay 2",
            durationMs = 4200L,
            autoMuteSource = false
        )
        assertNotNull(unmutedRes)
        assertFalse(unmutedRes!!.first.layers.first().muteVideoAudio)
    }

    @Test
    fun audioTrackTrimAndExpand_obeyStrictLtrRules() {
        val track = com.videomix.android.domain.AudioTrackItem(
            id = "a1",
            uriString = "file:///audio.m4a",
            name = "Extracted Audio",
            offsetMs = 2000L,
            durationMs = 4000L,
            trimStartMs = 0L,
            sourceDurationMs = 5000L
        )

        // Right-to-left on right handle trims/shrinks duration
        val trimmedRight = com.videomix.android.domain.trimAudioTrackRight(track, deltaMs = -1500L, totalMs = 10000L)
        assertEquals(2000L, trimmedRight.offsetMs)
        assertEquals(2500L, trimmedRight.durationMs)

        // Left-to-right on right handle expands up to sourceDurationMs (5000ms)
        val expandedRight = com.videomix.android.domain.trimAudioTrackRight(trimmedRight, deltaMs = 4000L, totalMs = 10000L)
        assertEquals(2000L, expandedRight.offsetMs)
        assertEquals(5000L, expandedRight.durationMs)

        // Left-to-right on left handle trims start and shrinks duration
        val trimmedLeft = com.videomix.android.domain.trimAudioTrackLeft(track, deltaMs = 1000L, totalMs = 10000L)
        assertEquals(3000L, trimmedLeft.offsetMs)
        assertEquals(3000L, trimmedLeft.durationMs)
        assertEquals(1000L, trimmedLeft.trimStartMs)

        // Right-to-left on left handle expands start back to trimStartMs = 0ms
        val expandedLeft = com.videomix.android.domain.trimAudioTrackLeft(trimmedLeft, deltaMs = -2000L, totalMs = 10000L)
        assertEquals(2000L, expandedLeft.offsetMs)
        assertEquals(4000L, expandedLeft.durationMs)
        assertEquals(0L, expandedLeft.trimStartMs)
    }
}
