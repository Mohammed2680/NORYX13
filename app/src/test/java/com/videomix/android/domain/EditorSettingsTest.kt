package com.videomix.android.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorSettingsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun editorSettingsDefaultsMatchSpecification() {
        val defaults = EditorSettings()
        assertTrue(defaults.snapToScreen)
        assertTrue(defaults.snapToTimeline)
        assertFalse(defaults.autoPinNewLayers)
        assertEquals(EditorOrientationMode.AUTO, defaults.orientationMode)
        assertEquals(4.5f, defaults.defaultPhotoDurationSec, 0.001f)
        assertEquals(1.5f, defaults.defaultTransitionDurationSec, 0.001f)
    }

    @Test
    fun editorSettingsRoundTripsThroughJson() {
        val custom = EditorSettings(
            snapToScreen = false,
            snapToTimeline = true,
            autoPinNewLayers = true,
            orientationMode = EditorOrientationMode.LANDSCAPE,
            defaultPhotoDurationSec = 6.0f,
            defaultTransitionDurationSec = 2.0f,
            autoDuckAudio = true,
            defaultAudioFade = true
        )
        val encoded = json.encodeToString(custom)
        val decoded = json.decodeFromString<EditorSettings>(encoded)
        assertEquals(custom, decoded)
    }

    @Test
    fun imageDisplayModeIncludesFitFillAndAuto() {
        val entries = ImageDisplayMode.entries
        assertEquals(listOf(ImageDisplayMode.FIT, ImageDisplayMode.FILL, ImageDisplayMode.AUTO), entries)
    }

    @Test
    fun audioPickModesCoverAddReplaceAndChange() {
        assertEquals(
            listOf(AudioPickMode.ADD, AudioPickMode.REPLACE, AudioPickMode.CHANGE),
            AudioPickMode.entries
        )
    }

    @Test
    fun savedAudioEntryRoundTripsThroughJson() {
        val entry = SavedAudioEntry(
            uriString = "content://media/external/audio/media/42",
            name = "background_beat.mp3",
            durationMs = 18_500L,
            isVoiceover = false,
            addedAtEpochMs = 1700000000000L
        )
        val encoded = json.encodeToString(entry)
        val decoded = json.decodeFromString<SavedAudioEntry>(encoded)
        assertEquals(entry, decoded)
    }
}
