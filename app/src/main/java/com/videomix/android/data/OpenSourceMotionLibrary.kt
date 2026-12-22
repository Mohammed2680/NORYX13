package com.videomix.android.data

import com.videomix.android.domain.MotionPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Curated offline Open-Source Motion & Animation Library inspired by verified GitHub projects:
 * - animate-css/animate.css (MIT) — heartBeat, rubberBand, jello, wobble, pulse, swing
 * - shivambind269-ai/EaseMotion-css (MIT) — floatDrift, slideReveal
 * - LottieFiles/motion-design-skill (MIT) — universal easing & choreography principles
 *
 * Shared pure math evaluator guarantees 1:1 parity between live Compose preview and Media3 GPU export.
 */
enum class MotionCategory(val labelAr: String, val labelEn: String) {
    ALL("الكل", "All"),
    CINEMATIC("كاميرا وزوم", "Camera & Zoom"),
    KINETIC("تفاعل واهتزاز", "Bounce & Shake"),
    FLOAT_3D("طفو و 3D", "Float & 3D"),
    REVEAL("انزلاق وظهور", "Reveal")
}

data class MotionSample(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val tx: Float = 0f,
    val ty: Float = 0f,
    val rotationZ: Float = 0f,
    val rotationY: Float = 0f
)

data class OpenSourceMotionMeta(
    val preset: MotionPreset,
    val category: MotionCategory,
    val sourceRepo: String,
    val license: String,
    val labelAr: String,
    val labelEn: String
)

object OpenSourceMotionLibrary {

    val entries: List<OpenSourceMotionMeta> = listOf(
        OpenSourceMotionMeta(MotionPreset.NONE, MotionCategory.ALL, "VideoMix", "Built-in", "ثابت", "None"),
        OpenSourceMotionMeta(MotionPreset.KEN_BURNS_IN, MotionCategory.CINEMATIC, "VideoMix", "MIT", "تقريب سينمائي", "Ken Burns In"),
        OpenSourceMotionMeta(MotionPreset.KEN_BURNS_OUT, MotionCategory.CINEMATIC, "VideoMix", "MIT", "إبعاد سينمائي", "Ken Burns Out"),
        OpenSourceMotionMeta(MotionPreset.PAN_LEFT, MotionCategory.CINEMATIC, "VideoMix", "MIT", "تحريك يسار", "Pan Left"),
        OpenSourceMotionMeta(MotionPreset.PAN_RIGHT, MotionCategory.CINEMATIC, "VideoMix", "MIT", "تحريك يمين", "Pan Right"),
        OpenSourceMotionMeta(MotionPreset.ZOOM_PUNCH, MotionCategory.CINEMATIC, "EaseMotion-css", "MIT", "ضربة تكبير", "Zoom Punch"),
        OpenSourceMotionMeta(MotionPreset.PULSE_ZOOM, MotionCategory.CINEMATIC, "animate-css/animate.css", "MIT", "نبض تكبير", "Pulse Zoom"),
        OpenSourceMotionMeta(MotionPreset.BOUNCE_POP, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "نبضة حركة", "Bounce Pop"),
        OpenSourceMotionMeta(MotionPreset.CAMERA_SHAKE, MotionCategory.KINETIC, "VideoMix", "MIT", "اهتزاز كاميرا", "Camera Shake"),
        OpenSourceMotionMeta(MotionPreset.HEARTBEAT, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "نبض القلب", "Heartbeat"),
        OpenSourceMotionMeta(MotionPreset.RUBBER_BAND, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "شريط مطاطي", "Rubber Band"),
        OpenSourceMotionMeta(MotionPreset.JELLO, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "اهتزاز جيلي", "Jello"),
        OpenSourceMotionMeta(MotionPreset.WOBBLE, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "تمايل", "Wobble"),
        OpenSourceMotionMeta(MotionPreset.SWING_PENDULUM, MotionCategory.KINETIC, "animate-css/animate.css", "MIT", "بندول متأرجح", "Swing"),
        OpenSourceMotionMeta(MotionPreset.SLOW_SPIN, MotionCategory.FLOAT_3D, "VideoMix", "MIT", "دوران بطيء", "Slow Spin"),
        OpenSourceMotionMeta(MotionPreset.FLOAT_DRIFT, MotionCategory.FLOAT_3D, "EaseMotion-css", "MIT", "طفو انسيابي", "Float Drift"),
        OpenSourceMotionMeta(MotionPreset.TILT_3D, MotionCategory.FLOAT_3D, "LottieFiles/motion", "MIT", "إمالة 3D", "3D Tilt"),
        OpenSourceMotionMeta(MotionPreset.SLIDE_REVEAL, MotionCategory.REVEAL, "EaseMotion-css", "MIT", "انزلاق كاشف", "Slide Reveal")
    )

    fun byCategory(category: MotionCategory): List<OpenSourceMotionMeta> =
        if (category == MotionCategory.ALL) entries
        else listOf(entries.first()) + entries.filter { it.category == category }

    fun search(query: String, category: MotionCategory = MotionCategory.ALL): List<OpenSourceMotionMeta> {
        val base = byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter { item ->
            item.labelAr.lowercase().contains(q) ||
                item.labelEn.lowercase().contains(q) ||
                item.sourceRepo.lowercase().contains(q) ||
                item.preset.name.lowercase().contains(q)
        }
    }

    /**
     * Evaluates transform offset/scale/rotation for [preset] at clip [progress] (0..1) and elapsed [timeMs].
     */
    fun evaluate(preset: MotionPreset, progress: Float, timeMs: Long): MotionSample {
        val p = progress.coerceIn(0f, 1f)
        val sec = (timeMs.coerceAtLeast(0L) / 1000f)
        return when (preset) {
            MotionPreset.NONE -> MotionSample()
            MotionPreset.KEN_BURNS_IN -> MotionSample(
                scaleX = 1.0f + 0.20f * p,
                scaleY = 1.0f + 0.20f * p,
                tx = 0.03f * p,
                ty = 0.02f * p
            )
            MotionPreset.KEN_BURNS_OUT -> MotionSample(
                scaleX = 1.22f - 0.22f * p,
                scaleY = 1.22f - 0.22f * p,
                tx = -0.02f * (1f - p)
            )
            MotionPreset.PAN_LEFT -> MotionSample(
                scaleX = 1.20f,
                scaleY = 1.20f,
                tx = 0.14f - 0.28f * p
            )
            MotionPreset.PAN_RIGHT -> MotionSample(
                scaleX = 1.20f,
                scaleY = 1.20f,
                tx = -0.14f + 0.28f * p
            )
            MotionPreset.BOUNCE_POP -> {
                val t = (timeMs / 650f).coerceIn(0f, 1f)
                val s = if (t < 1f) 0.84f + 0.24f * sin(t * PI.toFloat() * 0.82f) else 1f
                MotionSample(scaleX = s, scaleY = s)
            }
            MotionPreset.CAMERA_SHAKE -> MotionSample(
                scaleX = 1.07f,
                scaleY = 1.07f,
                tx = 0.018f * sin(sec * 17f),
                ty = 0.015f * sin(sec * 23f + 1.2f)
            )
            MotionPreset.SLOW_SPIN -> MotionSample(
                scaleX = 1.14f,
                scaleY = 1.14f,
                rotationZ = sin(p * PI.toFloat() * 2f) * 5.5f
            )
            MotionPreset.HEARTBEAT -> {
                val phase = (sec * 1.1f) % 1f
                val beat = when {
                    phase < 0.14f -> sin(phase / 0.14f * PI.toFloat()) * 0.16f
                    phase in 0.22f..0.38f -> sin((phase - 0.22f) / 0.16f * PI.toFloat()) * 0.12f
                    else -> 0f
                }
                val s = 1.04f + beat
                MotionSample(scaleX = s, scaleY = s)
            }
            MotionPreset.RUBBER_BAND -> {
                val phase = (sec * 0.9f) % 1f
                val wave = sin(phase * PI.toFloat() * 4f) * (1f - phase)
                MotionSample(
                    scaleX = (1.06f + wave * 0.16f).coerceIn(0.85f, 1.30f),
                    scaleY = (1.06f - wave * 0.14f).coerceIn(0.85f, 1.30f)
                )
            }
            MotionPreset.JELLO -> {
                val phase = (sec * 1.0f) % 1f
                val decay = (1f - phase) * sin(phase * PI.toFloat() * 5f)
                MotionSample(
                    scaleX = 1.08f + decay * 0.08f,
                    scaleY = 1.08f - decay * 0.06f,
                    rotationZ = decay * 4.5f
                )
            }
            MotionPreset.WOBBLE -> {
                val wave = sin(sec * 3.8f)
                MotionSample(
                    scaleX = 1.08f,
                    scaleY = 1.08f,
                    tx = 0.032f * wave,
                    rotationZ = wave * 3.6f
                )
            }
            MotionPreset.PULSE_ZOOM -> {
                val s = 1.06f + 0.07f * sin(sec * 3.0f)
                MotionSample(scaleX = s, scaleY = s)
            }
            MotionPreset.FLOAT_DRIFT -> MotionSample(
                scaleX = 1.09f,
                scaleY = 1.09f,
                tx = 0.024f * sin(sec * 1.4f),
                ty = 0.020f * cos(sec * 1.9f),
                rotationZ = 1.4f * sin(sec * 1.2f)
            )
            MotionPreset.TILT_3D -> MotionSample(
                scaleX = 1.10f,
                scaleY = 1.10f,
                rotationZ = 2.0f * sin(sec * 1.6f),
                rotationY = 11f * sin(sec * 1.8f)
            )
            MotionPreset.ZOOM_PUNCH -> {
                val t = (timeMs / 480f).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                val s = 1.45f - 0.45f * eased
                MotionSample(scaleX = s, scaleY = s)
            }
            MotionPreset.SWING_PENDULUM -> MotionSample(
                scaleX = 1.12f,
                scaleY = 1.12f,
                rotationZ = 5.5f * sin(sec * 2.5f)
            )
            MotionPreset.SLIDE_REVEAL -> {
                val t = (timeMs / 750f).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                MotionSample(
                    scaleX = 1.12f,
                    scaleY = 1.12f,
                    tx = -0.22f * (1f - eased)
                )
            }
        }
    }
}
