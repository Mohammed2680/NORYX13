package com.videomix.android.domain

import com.videomix.android.data.FiveBandEqCore
import com.videomix.android.data.ReverbDspCore
import com.videomix.android.data.VoiceEffectDspCore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class ClipAudioSettingsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun eqPresetsContainAll15ReferencePresetsWithFiveBandsEach() {
        assertEquals(15, EqPreset.entries.size)
        val expected = listOf(
            EqPreset.NORMAL,
            EqPreset.AM_RADIO,
            EqPreset.ACOUSTIC,
            EqPreset.BASS_REDUCER,
            EqPreset.BASS_BOOSTER,
            EqPreset.TREBLE_BOOSTER,
            EqPreset.TREBLE_REDUCER,
            EqPreset.HIP_HOP,
            EqPreset.JAZZ,
            EqPreset.NATURAL,
            EqPreset.POP,
            EqPreset.RNB,
            EqPreset.ROCK,
            EqPreset.VOCAL,
            EqPreset.BGM_MODE
        )
        assertEquals(expected, EqPreset.entries)
        EqPreset.entries.forEach { preset ->
            assertEquals("Preset $preset must have 5 bands", 5, preset.gains.size)
        }
        assertTrue(AudioEqSettings.fromPreset(EqPreset.NORMAL).isNeutral)
        assertFalse(AudioEqSettings.fromPreset(EqPreset.BASS_BOOSTER).isNeutral)
        assertFalse(AudioEqSettings.fromPreset(EqPreset.AM_RADIO).isNeutral)
    }

    @Test
    fun reverbPresetsContainAll11ReferencePresets() {
        assertEquals(11, ReverbPreset.entries.size)
        val expected = listOf(
            ReverbPreset.NORMAL,
            ReverbPreset.BATHROOM,
            ReverbPreset.CATHEDRAL,
            ReverbPreset.CAVE,
            ReverbPreset.ARENA,
            ReverbPreset.CHURCH,
            ReverbPreset.CONCERT_HALL,
            ReverbPreset.ECHO_ROOM,
            ReverbPreset.DELAY_HALL,
            ReverbPreset.SPRING_REVERB,
            ReverbPreset.STUDIO
        )
        assertEquals(expected, ReverbPreset.entries)
        assertEquals(0f, ReverbPreset.NORMAL.wetMix, 0.0001f)
        ReverbPreset.entries.filter { it != ReverbPreset.NORMAL }.forEach { preset ->
            assertTrue("Reverb $preset should have wetMix > 0", preset.wetMix > 0f)
            assertTrue("Reverb $preset should have feedback > 0", preset.feedback > 0f)
        }
    }

    @Test
    fun voiceEffectsContainAll25ReferencePresets() {
        assertEquals(25, VoiceEffect.entries.size)
        val expected = listOf(
            VoiceEffect.NONE,
            VoiceEffect.TWO_FACES,
            VoiceEffect.ALIEN,
            VoiceEffect.CHIPMUNK,
            VoiceEffect.MICROPHONE,
            VoiceEffect.CONFUSING,
            VoiceEffect.GRUMBLING,
            VoiceEffect.MONSTER,
            VoiceEffect.BAD_BOY,
            VoiceEffect.HEAVY_ECHO,
            VoiceEffect.CUTTING_MACHINE,
            VoiceEffect.FUNNY,
            VoiceEffect.CHILD,
            VoiceEffect.MAN,
            VoiceEffect.CHEERFUL,
            VoiceEffect.RADIO,
            VoiceEffect.ROBOT,
            VoiceEffect.COMPUTER,
            VoiceEffect.BLACK_HOLE,
            VoiceEffect.HIGH_AND_LOW,
            VoiceEffect.WOMAN,
            VoiceEffect.TWO_VOICES,
            VoiceEffect.ROBOTIC_VOICE,
            VoiceEffect.MECHANICAL_VOICE,
            VoiceEffect.CRIMINAL
        )
        assertEquals(expected, VoiceEffect.entries)
    }

    @Test
    fun clipAudioSettingsAreIndependentPerClipAndPersistThroughJson() {
        val clipA = EditorClip(
            id = "clip-a",
            uriString = "content://media/video/1",
            name = "Interview.mp4",
            durationMs = 10_000L,
            audioSettings = ClipAudioSettings(
                muted = false,
                volume = 1.4f,
                fadeInSec = 0.8f,
                fadeOutSec = 1.2f,
                noiseReductionMode = NoiseReductionMode.SPECTRAL_DENOISE,
                pitchSemitones = -3f,
                eqPreset = EqPreset.VOCAL,
                eq = AudioEqSettings.fromPreset(EqPreset.VOCAL),
                reverbPreset = ReverbPreset.STUDIO,
                voiceEffect = VoiceEffect.MAN
            )
        )
        val clipB = EditorClip(
            id = "clip-b",
            uriString = "content://media/video/2",
            name = "B-Roll.mp4",
            durationMs = 6_000L,
            audioSettings = ClipAudioSettings(
                muted = true,
                volume = 0.3f,
                reverbPreset = ReverbPreset.CATHEDRAL,
                voiceEffect = VoiceEffect.ROBOT
            )
        )
        val draft = EditorDraft(id = "proj-1", clips = listOf(clipA, clipB), selectedClipIndex = 0)
        val encoded = json.encodeToString(draft)
        val decoded = json.decodeFromString<EditorDraft>(encoded)

        assertEquals(clipA.audioSettings, decoded.clips[0].audioSettings)
        assertEquals(clipB.audioSettings, decoded.clips[1].audioSettings)
        assertEquals(0f, decoded.clips[1].audioSettings.effectiveVolume, 0.0001f)
        assertEquals(1.4f, decoded.clips[0].audioSettings.effectiveVolume, 0.0001f)
        assertTrue(decoded.clips[0].audioSettings.hasActiveEffects())
    }

    @Test
    fun legacyEditorClipWithoutAudioSettingsDeserializesToDefaults() {
        val legacyJson = """{"id":"c1","uriString":"content://v/1","name":"old.mp4","durationMs":5000}"""
        val decoded = json.decodeFromString<EditorClip>(legacyJson)
        assertTrue(decoded.audioSettings.isDefault)
        assertEquals(EqPreset.NORMAL, decoded.audioSettings.eqPreset)
        assertEquals(ReverbPreset.NORMAL, decoded.audioSettings.reverbPreset)
        assertEquals(VoiceEffect.NONE, decoded.audioSettings.voiceEffect)
    }

    @Test
    fun voiceEffectDspCoreTransformsSignalForActiveEffectsAndPassesThroughNormal() {
        val sr = 48000
        val dry = FloatArray(1024) { i -> (0.5 * sin(2.0 * PI * 440.0 * i / sr)).toFloat() }

        val normalCore = VoiceEffectDspCore(VoiceEffect.NONE).apply { configure(sr, 1) }
        val normalBuf = FloatArray(1)
        var maxNormalDiff = 0f
        for (s in dry) {
            normalBuf[0] = s
            normalCore.processFrame(normalBuf, 1)
            maxNormalDiff = maxOf(maxNormalDiff, abs(normalBuf[0] - s))
        }
        assertEquals(0f, maxNormalDiff, 0.0001f)

        val robotCore = VoiceEffectDspCore(VoiceEffect.ROBOT).apply { configure(sr, 1) }
        val robotBuf = FloatArray(1)
        var maxRobotDiff = 0f
        for (s in dry) {
            robotBuf[0] = s
            robotCore.processFrame(robotBuf, 1)
            maxRobotDiff = maxOf(maxRobotDiff, abs(robotBuf[0] - s))
        }
        assertTrue("Robot voice DSP must noticeably transform PCM signal", maxRobotDiff > 0.1f)
    }

    @Test
    fun reverbDspCoreProducesTailAfterImpulseAndPassesThroughNormal() {
        val sr = 48000
        val normalCore = ReverbDspCore(ReverbPreset.NORMAL).apply { configure(sr, 1) }
        val buf = FloatArray(1)
        var tailNormalEnergy = 0f
        for (i in 0 until 8000) {
            buf[0] = if (i == 0) 0.9f else 0f
            normalCore.processFrame(buf, 1)
            if (i > 200) tailNormalEnergy += abs(buf[0])
        }
        assertEquals(0f, tailNormalEnergy, 0.0001f)

        val cathedralCore = ReverbDspCore(ReverbPreset.CATHEDRAL).apply { configure(sr, 1) }
        var tailCathedralEnergy = 0f
        for (i in 0 until 12000) {
            buf[0] = if (i == 0) 0.9f else 0f
            cathedralCore.processFrame(buf, 1)
            if (i > 1000) tailCathedralEnergy += abs(buf[0])
        }
        assertTrue("Cathedral reverb must produce non-zero delayed tail energy", tailCathedralEnergy > 0.05f)
    }

    @Test
    fun fiveBandEqCoreAltersGainWhenNonNeutral() {
        val sr = 48000
        val eqCore = FiveBandEqCore().apply {
            configure(sr, 1, AudioEqSettings.fromPreset(EqPreset.BASS_BOOSTER))
        }
        val buf = FloatArray(1)
        var inputEnergy = 0f
        var outputEnergy = 0f
        for (i in 0 until 4096) {
            val s = (0.25 * sin(2.0 * PI * 60.0 * i / sr)).toFloat()
            inputEnergy += abs(s)
            buf[0] = s
            eqCore.processFrame(buf, 1)
            outputEnergy += abs(buf[0])
        }
        assertTrue("Bass Booster must boost 60 Hz energy", outputEnergy > inputEnergy * 1.25f)
    }
}
