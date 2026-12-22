package com.videomix.android.data

import com.videomix.android.domain.ClipGraphicPreset

/**
 * Curated offline Open-Source Clip Graphics Library cataloging all 31 frame/title/broadcast templates.
 * Design templates inspired by open-source broadcast/motion ecosystems (MIT / CC0 style).
 * Every preset renders identically in live Compose preview and Media3 Canvas export.
 */
data class OpenSourceClipGraphicMeta(
    val preset: ClipGraphicPreset,
    val sourceLabel: String,
    val license: String,
    val isNewTemplate: Boolean = false
)

object OpenSourceClipGraphicsLibrary {

    private val openTemplates = setOf(
        ClipGraphicPreset.BREAKING_NEWS,
        ClipGraphicPreset.CYBERPUNK_HUD,
        ClipGraphicPreset.VHS_CAMCORDER,
        ClipGraphicPreset.PODCAST_WAVE,
        ClipGraphicPreset.MAGAZINE_COVER,
        ClipGraphicPreset.SOCIAL_STORY,
        ClipGraphicPreset.NEON_CORNERS,
        ClipGraphicPreset.COMIC_POP,
        ClipGraphicPreset.GOLD_WEDDING,
        ClipGraphicPreset.TRAVEL_STAMP,
        ClipGraphicPreset.QUOTE_CARD,
        ClipGraphicPreset.SPORTS_SCORE
    )

    val entries: List<OpenSourceClipGraphicMeta> = ClipGraphicPreset.entries.map { preset ->
        if (preset in openTemplates) {
            OpenSourceClipGraphicMeta(
                preset = preset,
                sourceLabel = "Open Motion Graphics",
                license = "MIT",
                isNewTemplate = true
            )
        } else {
            OpenSourceClipGraphicMeta(
                preset = preset,
                sourceLabel = "VideoMix Core",
                license = "Built-in",
                isNewTemplate = false
            )
        }
    }

    fun filter(
        category: String?,
        query: String,
        isArabic: Boolean,
        sortAlpha: Boolean
    ): List<ClipGraphicPreset> {
        val q = query.trim().lowercase()
        val base = ClipGraphicPreset.entries.filter { preset ->
            val catOk = category == null ||
                preset == ClipGraphicPreset.NONE ||
                (if (isArabic) preset.categoryAr else preset.categoryEn) == category
            val qOk = q.isEmpty() ||
                preset.labelAr.lowercase().contains(q) ||
                preset.labelEn.lowercase().contains(q) ||
                preset.categoryAr.lowercase().contains(q) ||
                preset.categoryEn.lowercase().contains(q) ||
                preset.name.lowercase().contains(q)
            catOk && qOk
        }
        return if (sortAlpha) {
            val none = base.filter { it == ClipGraphicPreset.NONE }
            val rest = base.filter { it != ClipGraphicPreset.NONE }
                .sortedBy { if (isArabic) it.labelAr else it.labelEn }
            none + rest
        } else base
    }
}
