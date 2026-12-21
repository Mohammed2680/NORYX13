package com.videomix.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAudioRepositoryTest {

    @Test
    fun isSupportedAudioRow_acceptsCommonLocalFormats() {
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("track.mp3", "audio/mpeg", 1024L))
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("voice.M4A", "audio/mp4", 2048L))
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("clip.aac", "audio/aac", 512L))
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("sfx.wav", "audio/x-wav", 4096L))
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("note.ogg", "application/ogg", 1024L))
        assertTrue(DeviceAudioRepository.isSupportedAudioRow("audio_no_ext", "audio/mpeg", 1024L))
        assertFalse(DeviceAudioRepository.isSupportedAudioRow("empty.mp3", "audio/mpeg", 0L))
        assertFalse(DeviceAudioRepository.isSupportedAudioRow("video.mp4", "video/mp4", 5000L))
    }

    @Test
    fun resolveAudioFormatLabel_mapsExtensionsAndMimeTypes() {
        assertEquals("MP3", DeviceAudioRepository.resolveAudioFormatLabel("song.mp3"))
        assertEquals("M4A", DeviceAudioRepository.resolveAudioFormatLabel("VideoMix_1797772019419.m4a"))
        assertEquals("AAC", DeviceAudioRepository.resolveAudioFormatLabel("clip.AAC"))
        assertEquals("WAV", DeviceAudioRepository.resolveAudioFormatLabel("master.wav"))
        assertEquals("OGG", DeviceAudioRepository.resolveAudioFormatLabel("voice.oga"))
        assertEquals("MP3", DeviceAudioRepository.resolveAudioFormatLabel("noext", mimeType = "audio/mpeg"))
        assertEquals("M4A", DeviceAudioRepository.resolveAudioFormatLabel("noext", mimeType = "audio/mp4"))
        assertEquals("OGG", DeviceAudioRepository.resolveAudioFormatLabel("noext", mimeType = "audio/ogg"))
        assertEquals("AUDIO", DeviceAudioRepository.resolveAudioFormatLabel("unknown", mimeType = null))
    }

    @Test
    fun sanitizeArtist_filtersUnknownPlaceholders() {
        assertNull(DeviceAudioRepository.sanitizeArtist(null))
        assertNull(DeviceAudioRepository.sanitizeArtist(""))
        assertNull(DeviceAudioRepository.sanitizeArtist("   "))
        assertNull(DeviceAudioRepository.sanitizeArtist("<unknown>"))
        assertNull(DeviceAudioRepository.sanitizeArtist("Unknown"))
        assertEquals("فلاح المسردي", DeviceAudioRepository.sanitizeArtist("فلاح المسردي"))
    }

    @Test
    fun cleanDisplayTitle_stripsAudioExtensionOnly() {
        assertEquals("VideoMix_1797772019419", DeviceAudioRepository.cleanDisplayTitle("VideoMix_1797772019419.m4a"))
        assertEquals("#تابعونا", DeviceAudioRepository.cleanDisplayTitle("#تابعونا.mp3"))
        assertEquals("clip.v1", DeviceAudioRepository.cleanDisplayTitle("clip.v1.wav"))
        assertEquals("track.final", DeviceAudioRepository.cleanDisplayTitle("track.final"))
    }
}
