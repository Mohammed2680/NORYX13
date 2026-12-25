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

    @Test
    fun layerMotionTemplate_generatesValidSortedKeyframesAndEasing() {
        val baseLayer = com.videomix.android.domain.EditorLayer(
            id = "l_motion_1",
            type = com.videomix.android.domain.LayerType.TEXT,
            name = "Title",
            startMs = 1000L,
            endMs = 5000L
        )
        com.videomix.android.ui.screens.editor.LayerMotionTemplate.entries.forEach { template ->
            val animated = com.videomix.android.ui.screens.editor.applyLayerMotionTemplate(baseLayer, template)
            assertEquals("Title", animated.name)
            assertEquals(1000L, animated.startMs)
            assertEquals(5000L, animated.endMs)
            assertTrue("Template $template must emit at least 2 keyframes", animated.keyframes.size >= 2)
            assertEquals(0L, animated.keyframes.first().timeMs)
            assertEquals(
                animated.keyframes.map { it.timeMs },
                animated.keyframes.map { it.timeMs }.sorted()
            )
            assertTrue(
                "Template $template keyframes must stay within layer duration",
                animated.keyframes.all { it.timeMs in 0L..4000L }
            )
        }
    }

    @Test
    fun sampleKeyframesAndLayerAnimation_obeyDistinctEasingCurvesAndOvershoot() {
        val kfs = listOf(
            com.videomix.android.domain.Keyframe(id = "k1", timeMs = 0L, offsetX = 0f, scale = 1.0f, rotation = 0f, opacity = 0.0f),
            com.videomix.android.domain.Keyframe(id = "k2", timeMs = 1000L, offsetX = 0.4f, scale = 2.0f, rotation = 90f, opacity = 1.0f)
        )

        // At t = 0.25 (250ms): LINEAR = 0.25, EASE_IN_OUT (smoothstep) = 0.15625, EASE_OUT_BACK > 0.25
        val lin25 = com.videomix.android.domain.sampleKeyframes(kfs, 250L, com.videomix.android.domain.AnimationEasing.LINEAR)
        val ease25 = com.videomix.android.domain.sampleKeyframes(kfs, 250L, com.videomix.android.domain.AnimationEasing.EASE_IN_OUT)
        val bounce25 = com.videomix.android.domain.sampleKeyframes(kfs, 250L, com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK)

        assertEquals(0.1f, lin25.offsetX, 0.001f)
        assertEquals(1.25f, lin25.scale, 0.001f)
        assertEquals(22.5f, lin25.rotation, 0.01f)
        assertTrue("EASE_IN_OUT must start slower than LINEAR at 25%", ease25.scale < lin25.scale)
        assertTrue("EASE_OUT_BACK must accelerate faster than LINEAR at 25%", bounce25.scale > lin25.scale)

        // At t = 0.65 (650ms): EASE_OUT_BACK must genuinely overshoot past target (scale > 2.0)
        val bounce65 = com.videomix.android.domain.sampleKeyframes(kfs, 650L, com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK)
        val lin65 = com.videomix.android.domain.sampleKeyframes(kfs, 650L, com.videomix.android.domain.AnimationEasing.LINEAR)
        assertTrue("EASE_OUT_BACK must overshoot above 2.0x scale at 65% (was ${bounce65.scale})", bounce65.scale > 2.0f)
        assertTrue("EASE_OUT_BACK overshoot must exceed LINEAR (${lin65.scale})", bounce65.scale > lin65.scale)

        // Verify sampleLayerAnimation propagates layer.easing into keyframe evaluation
        val layerLin = EditorLayer(
            id = "l_lin", name = "Linear", type = LayerType.TEXT,
            startMs = 1000L, endMs = 2000L,
            keyframes = kfs, easing = com.videomix.android.domain.AnimationEasing.LINEAR
        )
        val layerEase = layerLin.copy(id = "l_ease", easing = com.videomix.android.domain.AnimationEasing.EASE_IN_OUT)
        val layerBounce = layerLin.copy(id = "l_bounce", easing = com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK)

        val sLin = com.videomix.android.domain.sampleLayerAnimation(layerLin, 1250L)
        val sEase = com.videomix.android.domain.sampleLayerAnimation(layerEase, 1250L)
        val sBounce = com.videomix.android.domain.sampleLayerAnimation(layerBounce, 1250L)
        assertTrue("sampleLayerAnimation must respect EASE_IN_OUT vs LINEAR", sEase.scale < sLin.scale)
        assertTrue("sampleLayerAnimation must respect EASE_OUT_BACK vs LINEAR", sBounce.scale > sLin.scale)
    }

    @Test
    fun keyframePlaybackSweep_changesContinuouslyAndClampsOutsideBounds() {
        val layer = com.videomix.android.ui.screens.editor.applyLayerMotionTemplate(
            EditorLayer(id = "l_sweep", name = "Logo", type = LayerType.IMAGE, startMs = 2000L, endMs = 6000L),
            com.videomix.android.ui.screens.editor.LayerMotionTemplate.ZOOM_IN
        )

        val before = com.videomix.android.domain.sampleLayerAnimation(layer, 500L)
        val at0 = com.videomix.android.domain.sampleLayerAnimation(layer, 2000L)
        val at25 = com.videomix.android.domain.sampleLayerAnimation(layer, 3000L)
        val at50 = com.videomix.android.domain.sampleLayerAnimation(layer, 4000L)
        val at75 = com.videomix.android.domain.sampleLayerAnimation(layer, 5000L)
        val at100 = com.videomix.android.domain.sampleLayerAnimation(layer, 6000L)
        val after = com.videomix.android.domain.sampleLayerAnimation(layer, 9000L)

        // Clamped before start & after end
        assertEquals(at0.scale, before.scale, 0.0001f)
        assertEquals(at100.scale, after.scale, 0.0001f)
        // Strictly monotonic progression for ZOOM_IN
        assertTrue(at0.scale < at25.scale)
        assertTrue(at25.scale < at50.scale)
        assertTrue(at50.scale < at75.scale)
        assertTrue(at75.scale < at100.scale)
        assertEquals(0.72f, at0.scale, 0.001f)
        assertEquals(1.24f, at100.scale, 0.001f)
    }

    @Test
    fun multiLayerOperations_keepVideoAudioTextImageEffectFullyIndependent() {
        val videoLayer = EditorLayer(id = "v1", name = "Video PIP", type = LayerType.VIDEO, startMs = 0L, endMs = 6000L, mediaUri = "file://pip.mp4", zIndex = 0)
        val imageLayer = EditorLayer(id = "i1", name = "Logo", type = LayerType.IMAGE, startMs = 500L, endMs = 4500L, mediaUri = "file://logo.png", zIndex = 1)
        val textLayer = EditorLayer(id = "t1", name = "Title", type = LayerType.TEXT, startMs = 1000L, endMs = 5000L, text = "مرحبا", zIndex = 2)
        val fxLayer = EditorLayer(id = "f1", name = "Mosaic", type = LayerType.EFFECT, startMs = 1500L, endMs = 3500L, zIndex = 3)
        val audioTrack = com.videomix.android.domain.AudioTrackItem(id = "a1", uriString = "file://music.m4a", name = "Music", offsetMs = 0L, durationMs = 6000L, sourceDurationMs = 8000L)

        var draft = EditorDraft(
            clips = listOf(EditorClip(id = "c1", uriString = "file://main.mp4", name = "Main", durationMs = 8000L)),
            layers = listOf(videoLayer, imageLayer, textLayer, fxLayer),
            audioTracks = listOf(audioTrack)
        )

        // Mutate text layer with keyframes + lock image layer + mute video layer
        val animatedText = com.videomix.android.domain.upsertLayerKeyframe(
            layer = textLayer, timelineMs = 2000L, offsetX = 0.2f, offsetY = -0.1f, scale = 1.4f, rotation = 15f, opacity = 0.8f
        )
        draft = draft.copy(
            layers = draft.layers.map {
                when (it.id) {
                    "t1" -> animatedText
                    "i1" -> it.copy(locked = true, visible = false)
                    "v1" -> it.copy(muteVideoAudio = true)
                    else -> it
                }
            }
        )

        // Split text layer at 3000ms and verify siblings untouched
        val split = com.videomix.android.domain.splitLayerAtTime(animatedText, 3000L, newRightId = "t1_right")
        assertNotNull(split)
        val (tLeft, tRight) = split!!
        assertEquals(1000L, tLeft.startMs)
        assertEquals(3000L, tLeft.endMs)
        assertEquals(3000L, tRight.startMs)
        assertEquals(5000L, tRight.endMs)
        assertEquals(1, tLeft.keyframes.size)
        assertEquals(1000L, tLeft.keyframes.first().timeMs)

        // Sibling assertions
        assertEquals(videoLayer.startMs, draft.layers.first { it.id == "v1" }.startMs)
        assertTrue(draft.layers.first { it.id == "v1" }.muteVideoAudio)
        assertFalse(draft.layers.first { it.id == "i1" }.visible)
        assertTrue(draft.layers.first { it.id == "i1" }.locked)
        assertTrue(draft.layers.first { it.id == "f1" }.keyframes.isEmpty())
        assertEquals(1, draft.audioTracks.size)

        // Delete FX layer & confirm all other layers + audio survive intact
        draft = draft.copy(layers = draft.layers.filterNot { it.id == "f1" })
        assertEquals(3, draft.layers.size)
        assertEquals(1, draft.audioTracks.size)
    }

    @Test
    fun editorDraftJsonRoundTrip_preservesAllLayersKeyframesEasingBlendAndAudioTracks() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val clip = EditorClip(
            id = "c_save_1",
            uriString = "file://main.mp4",
            name = "Main.mp4",
            durationMs = 9000L,
            audioSettings = ClipAudioSettings(muted = true, volume = 1.0f)
        )
        val textLayer = com.videomix.android.ui.screens.editor.applyLayerMotionTemplate(
            EditorLayer(
                id = "l_save_txt",
                name = "Headline",
                type = LayerType.TEXT,
                text = "تجربة حفظ المشروع",
                startMs = 500L,
                endMs = 4500L,
                blendMode = com.videomix.android.domain.LayerBlendMode.SCREEN
            ),
            com.videomix.android.ui.screens.editor.LayerMotionTemplate.SPIN_REVEAL
        )
        val imgLayer = EditorLayer(
            id = "l_save_img",
            name = "StickerImg",
            type = LayerType.IMAGE,
            mediaUri = "file://sticker.png",
            startMs = 1000L,
            endMs = 3000L,
            locked = true,
            visible = false
        )
        val extractedAudio = com.videomix.android.domain.AudioTrackItem(
            id = "a_save_1",
            uriString = "file://extracted.m4a",
            name = "Extracted Audio",
            offsetMs = 0L,
            durationMs = 9000L,
            trimStartMs = 0L,
            sourceDurationMs = 9000L,
            volume = 1.15f
        )
        val original = EditorDraft(
            clips = listOf(clip),
            layers = listOf(textLayer, imgLayer),
            audioTracks = listOf(extractedAudio),
            selectedLayerId = textLayer.id
        )

        val encoded = json.encodeToString(EditorDraft.serializer(), original)
        val decoded = json.decodeFromString(EditorDraft.serializer(), encoded)

        assertEquals(1, decoded.clips.size)
        assertTrue(decoded.clips.first().audioSettings.muted)
        assertEquals(1, decoded.audioTracks.size)
        assertEquals(1.15f, decoded.audioTracks.first().volume, 0.001f)
        assertEquals(2, decoded.layers.size)
        val restoredTxt = decoded.layers.first { it.id == "l_save_txt" }
        assertEquals("تجربة حفظ المشروع", restoredTxt.text)
        assertEquals(com.videomix.android.domain.AnimationEasing.EASE_OUT_BACK, restoredTxt.easing)
        assertEquals(com.videomix.android.domain.LayerBlendMode.SCREEN, restoredTxt.blendMode)
        assertEquals(textLayer.keyframes.size, restoredTxt.keyframes.size)
        assertEquals(textLayer.keyframes.last().scale, restoredTxt.keyframes.last().scale, 0.001f)
        val restoredImg = decoded.layers.first { it.id == "l_save_img" }
        assertTrue(restoredImg.locked)
        assertFalse(restoredImg.visible)
    }

    @Test
    fun undoRedoAndKeyframeUpsertRemove_restoreExactDraftStates() {
        val baseLayer = EditorLayer(id = "l_ur", name = "Caption", type = LayerType.TEXT, startMs = 0L, endMs = 4000L)
        val state0 = EditorDraft(layers = listOf(baseLayer))
        val kfAdded = com.videomix.android.domain.upsertLayerKeyframe(
            baseLayer, timelineMs = 1000L, offsetX = 0.25f, offsetY = 0f, scale = 1.5f, rotation = 20f, opacity = 0.9f, newId = "kf_a"
        )
        val state1 = state0.copy(layers = listOf(kfAdded))
        // Updating within snap window (1000ms ± 150ms) must replace in place, not duplicate
        val kfUpdated = com.videomix.android.domain.upsertLayerKeyframe(
            kfAdded, timelineMs = 1080L, offsetX = -0.2f, offsetY = 0.1f, scale = 1.8f, rotation = -10f, opacity = 0.7f
        )
        assertEquals(1, kfUpdated.keyframes.size)
        assertEquals("kf_a", kfUpdated.keyframes.first().id)
        assertEquals(1.8f, kfUpdated.keyframes.first().scale, 0.001f)

        val state2 = state1.copy(layers = listOf(com.videomix.android.domain.removeLayerKeyframeById(kfUpdated, "kf_a")))
        assertTrue(state2.layers.first().keyframes.isEmpty())

        // Undo stack simulation matching FullEditorScreen
        val undoStack = mutableListOf(state0, state1)
        val redoStack = mutableListOf<EditorDraft>()
        var current = state2

        redoStack.add(current)
        current = undoStack.removeAt(undoStack.lastIndex)
        assertEquals(1, current.layers.first().keyframes.size)

        redoStack.add(current)
        current = undoStack.removeAt(undoStack.lastIndex)
        assertTrue(current.layers.first().keyframes.isEmpty())

        undoStack.add(current)
        current = redoStack.removeAt(redoStack.lastIndex)
        assertEquals(1, current.layers.first().keyframes.size)
        assertEquals(1.5f, current.layers.first().keyframes.first().scale, 0.001f)
    }

    @Test
    fun extractedAudio_remainsAudibleWhenOriginalVideoClipIsMuted() {
        val baseClip = EditorClip(
            id = "clip_src",
            uriString = "file://video.mp4",
            name = "630010.mp4",
            durationMs = 12_000L,
            hasAudio = true,
            audioSettings = ClipAudioSettings(muted = false, volume = 0.9f)
        )
        val initialDraft = EditorDraft(clips = listOf(baseClip))

        // Extract audio with auto-mute on source clip
        val (draftAfterExtract, extractedTrack) = com.videomix.android.domain.extractClipAudioAsLayer(
            draft = initialDraft,
            clipIndex = 0,
            extractedUri = "file:///data/user/0/com.videomix.android/files/extracted_audio/630010_1.m4a",
            displayName = "صوت مستخرج · 630010",
            durationMs = 12_000L,
            autoMuteSource = true
        )

        // Original clip IS muted (only original video audio silenced)
        val mutedClip = draftAfterExtract.clips.first()
        assertTrue(mutedClip.audioSettings.muted)
        assertEquals(
            0f,
            com.videomix.android.domain.computeVideoClipPlayerVolume(mutedClip, enginePreviewActive = false),
            0.0001f
        )

        // Extracted audio track IS NOT muted and plays audibly during preview
        assertFalse(extractedTrack.muted)
        assertTrue(com.videomix.android.domain.isExtractedAudioTrack(extractedTrack))
        val playback = com.videomix.android.domain.computeAudioTrackPlaybackState(
            track = extractedTrack,
            timelineMs = 2_500L,
            hostIsPlaying = true,
            enginePreviewActive = false
        )
        assertTrue(playback.shouldPlay)
        assertEquals(0.9f, playback.effectiveVolume, 0.001f)
        assertEquals(2_500L, playback.targetSourceMs)
    }

    @Test
    fun extractedAudio_remainsAudibleWhenVideoLayerIsMuted_andSiblingMuteIsIsolated() {
        val videoLayer = EditorLayer(
            id = "vid_layer",
            name = "OverlayClip.mp4",
            type = LayerType.VIDEO,
            mediaUri = "file://overlay.mp4",
            startMs = 1_000L,
            endMs = 9_000L,
            muteVideoAudio = false
        )
        val baseDraft = EditorDraft(
            clips = listOf(EditorClip(id = "c1", uriString = "file://bg.mp4", name = "BG", durationMs = 10_000L)),
            layers = listOf(videoLayer)
        )

        val pair = com.videomix.android.domain.extractVideoLayerAudioAsLayer(
            draft = baseDraft,
            layerId = videoLayer.id,
            extractedUri = "file:///extracted_audio/overlay.m4a",
            displayName = "Extracted · Overlay",
            durationMs = 8_000L,
            autoMuteSource = true
        )
        assertNotNull(pair)
        val (draftWithLayerAudio, extractedTrack) = pair!!
        assertTrue(draftWithLayerAudio.layers.first().muteVideoAudio)
        assertFalse(extractedTrack.muted)

        // Add a second independent track and mute ONLY the second track
        val mutedSibling = com.videomix.android.domain.AudioTrackItem(
            id = "music_muted",
            uriString = "file://music.mp3",
            name = "Background Music",
            offsetMs = 0L,
            durationMs = 10_000L,
            volume = 0.8f,
            muted = true
        )

        val extractedState = com.videomix.android.domain.computeAudioTrackPlaybackState(
            track = extractedTrack,
            timelineMs = 3_000L,
            hostIsPlaying = true,
            enginePreviewActive = false
        )
        val siblingState = com.videomix.android.domain.computeAudioTrackPlaybackState(
            track = mutedSibling,
            timelineMs = 3_000L,
            hostIsPlaying = true,
            enginePreviewActive = false
        )

        // Extracted track plays at offset 1000ms -> source 2000ms; muted sibling is silent
        assertTrue(extractedState.shouldPlay)
        assertEquals(1.0f, extractedState.effectiveVolume, 0.001f)
        assertEquals(2_000L, extractedState.targetSourceMs)
        assertFalse(siblingState.shouldPlay)
        assertEquals(0f, siblingState.effectiveVolume, 0.001f)
    }

    @Test
    fun audioTrackPlaybackState_respectsWindowTrimSpeedFadesAndEnginePreviewBypass() {
        val track = com.videomix.android.domain.AudioTrackItem(
            id = "trk_fx",
            uriString = "file:///extracted_audio/fx.m4a",
            name = "Extracted · Clip",
            offsetMs = 2_000L,
            durationMs = 6_000L,
            trimStartMs = 1_000L,
            sourceDurationMs = 12_000L,
            volume = 1.0f,
            speed = 1.5f,
            fadeInSec = 1.0f,
            fadeOutSec = 2.0f,
            muted = false
        )

        // Before track start -> silent
        val before = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 1_500L, true, false)
        assertFalse(before.shouldPlay)
        assertEquals(0f, before.effectiveVolume, 0.001f)

        // Halfway through 1.0s fade-in (localMs = 500ms) -> 0.5 volume & exact speed-scaled source position
        val fadeIn = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 2_500L, true, false)
        assertTrue(fadeIn.shouldPlay)
        assertEquals(0.5f, fadeIn.effectiveVolume, 0.001f)
        assertEquals(1_750L, fadeIn.targetSourceMs)

        // Halfway through 2.0s fade-out (localMs = 5000ms, remaining = 1000ms) -> 0.5 volume
        val fadeOut = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 7_000L, true, false)
        assertTrue(fadeOut.shouldPlay)
        assertEquals(0.5f, fadeOut.effectiveVolume, 0.001f)

        // After track end -> silent
        val after = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 8_500L, true, false)
        assertFalse(after.shouldPlay)
        assertEquals(0f, after.effectiveVolume, 0.001f)

        // Paused host -> shouldPlay = false while preserving effectiveVolume and exact seek target
        val paused = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 4_000L, false, false)
        assertFalse(paused.shouldPlay)
        assertEquals(1.0f, paused.effectiveVolume, 0.001f)
        assertEquals(4_000L, paused.targetSourceMs)

        // Pre-rendered Transformer preview active -> track player silenced (no double audio)
        val bypassed = com.videomix.android.domain.computeAudioTrackPlaybackState(track, 4_000L, true, true)
        assertFalse(bypassed.shouldPlay)
        assertEquals(0f, bypassed.effectiveVolume, 0.001f)
        assertEquals(
            1f,
            com.videomix.android.domain.computeVideoClipPlayerVolume(
                EditorClip(id = "c", uriString = "file://v.mp4", name = "V", durationMs = 5_000L, audioSettings = ClipAudioSettings(muted = true)),
                enginePreviewActive = true
            ),
            0.001f
        )
    }

    @Test
    fun extractedAudio_persistsVolumeMuteTrimAndOffsetAcrossSaveAndReopen() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val clip = EditorClip(
            id = "c_persist",
            uriString = "file://src.mp4",
            name = "Src.mp4",
            durationMs = 15_000L,
            hasAudio = true,
            audioSettings = ClipAudioSettings(muted = true, volume = 0.8f)
        )
        val extracted = com.videomix.android.domain.AudioTrackItem(
            id = "a_persist",
            uriString = "file:///data/user/0/com.videomix.android/files/extracted_audio/src.m4a",
            name = "صوت مستخرج · Src",
            volume = 0.72f,
            speed = 1.25f,
            offsetMs = 1_200L,
            durationMs = 9_500L,
            trimStartMs = 450L,
            sourceDurationMs = 14_000L,
            muted = false,
            fadeInSec = 0.5f,
            fadeOutSec = 1.0f
        )
        val draft = EditorDraft(clips = listOf(clip), audioTracks = listOf(extracted))

        val restored = json.decodeFromString(
            EditorDraft.serializer(),
            json.encodeToString(EditorDraft.serializer(), draft)
        )

        val restoredClip = restored.clips.first()
        val restoredTrack = restored.effectiveAudioTracks.first()
        assertTrue(restoredClip.audioSettings.muted)
        assertFalse(restoredTrack.muted)
        assertEquals(0.72f, restoredTrack.volume, 0.001f)
        assertEquals(1.25f, restoredTrack.speed, 0.001f)
        assertEquals(1_200L, restoredTrack.offsetMs)
        assertEquals(9_500L, restoredTrack.durationMs)
        assertEquals(450L, restoredTrack.trimStartMs)
        assertEquals(0.5f, restoredTrack.fadeInSec, 0.001f)
        assertEquals(1.0f, restoredTrack.fadeOutSec, 0.001f)

        // Immediately after reopening, extracted track is audible while video clip stays muted
        val reopenedState = com.videomix.android.domain.computeAudioTrackPlaybackState(
            track = restoredTrack,
            timelineMs = 4_000L,
            hostIsPlaying = true,
            enginePreviewActive = false
        )
        assertTrue(reopenedState.shouldPlay)
        assertEquals(0.72f, reopenedState.effectiveVolume, 0.001f)
    }
}


