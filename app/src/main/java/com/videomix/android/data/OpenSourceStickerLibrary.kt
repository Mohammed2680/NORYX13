package com.videomix.android.data

/**
 * Curated offline Open-Source Sticker Library inspired by:
 * - Google Noto Emoji (Apache 2.0, github.com/googlefonts/noto-emoji)
 * - Microsoft Fluent Emoji (MIT, github.com/microsoft/fluentui-emoji)
 * - OpenMoji (CC BY-SA 4.0, github.com/hfg-gmuend/openmoji)
 *
 * Uses Unicode system Noto Color Emoji glyphs + ultra-crisp vector/pill badges
 * so every sticker renders 100% offline with zero network failures in both
 * Compose live preview and Media3 Canvas export.
 */
enum class StickerCategory(val labelAr: String, val labelEn: String, val iconEmoji: String) {
    BADGES("شارات ونصوص", "Badges", "🏷️"),
    SMILEYS("تعابير", "Smileys", "😄"),
    HEARTS("قلوب وحب", "Hearts", "❤️"),
    FX("شرارات وتأثيرات", "FX & Glow", "✨"),
    ARROWS("أسهم وإشارات", "Arrows", "➡️"),
    PARTY("احتفالات", "Party", "🎉"),
    MEDIA("موسيقى وميديا", "Media", "🎬"),
    NATURE("طبيعة وسفر", "Nature", "🌟"),
    OBJECTS("أشياء وأيقونات", "Objects", "🎯")
}

data class OpenSourceStickerItem(
    val key: String, // e.g. "emoji:🔥", "badge:جديد|EF4444", "star", "heart"
    val category: StickerCategory,
    val displayLabelAr: String,
    val displayLabelEn: String,
    val emoji: String? = null,
    val badgeText: String? = null,
    val badgeBgHex: Long = 0xFFEF4444,
    val badgeFgHex: Long = 0xFFFFFFFF,
    val isLegacyVector: Boolean = false
)

object OpenSourceStickerLibrary {

    const val EMOJI_PREFIX = "emoji:"
    const val BADGE_PREFIX = "badge:"

    fun parseEmojiKey(key: String): String? =
        if (key.startsWith(EMOJI_PREFIX)) key.removePrefix(EMOJI_PREFIX).takeIf { it.isNotBlank() } else null

    /**
     * Parses badge key encoded as "badge:<TEXT>|<BG_HEX_NO_HASH>"
     */
    fun parseBadgeKey(key: String): Pair<String, Long>? {
        if (!key.startsWith(BADGE_PREFIX)) return null
        val payload = key.removePrefix(BADGE_PREFIX)
        val parts = payload.split("|")
        val text = parts.getOrNull(0)?.trim().orEmpty()
        if (text.isEmpty()) return null
        val hexStr = parts.getOrNull(1)?.trim().orEmpty()
        val bg = runCatching {
            val rgb = hexStr.removePrefix("#").toLong(16)
            if (rgb <= 0xFFFFFFL) 0xFF000000L or rgb else rgb
        }.getOrDefault(0xFFEF4444L)
        return text to bg
    }

    private fun e(cat: StickerCategory, emoji: String, ar: String, en: String) =
        OpenSourceStickerItem(
            key = "$EMOJI_PREFIX$emoji",
            category = cat,
            displayLabelAr = ar,
            displayLabelEn = en,
            emoji = emoji
        )

    private fun b(text: String, bgHex: Long, ar: String, en: String) =
        OpenSourceStickerItem(
            key = "$BADGE_PREFIX$text|${java.lang.String.format(java.util.Locale.US, "%06X", bgHex and 0xFFFFFFL)}",
            category = StickerCategory.BADGES,
            displayLabelAr = ar,
            displayLabelEn = en,
            badgeText = text,
            badgeBgHex = bgHex
        )

    private fun v(key: String, cat: StickerCategory, ar: String, en: String, emoji: String) =
        OpenSourceStickerItem(
            key = key,
            category = cat,
            displayLabelAr = ar,
            displayLabelEn = en,
            emoji = emoji,
            isLegacyVector = true
        )

    val allStickers: List<OpenSourceStickerItem> = listOf(
        // Badges & Text Callouts (crisp vector pill stickers rendered identically in preview & export)
        b("جديد", 0xFFE11D48L, "جديد", "New AR"),
        b("حصري", 0xFF7C3AEDL, "حصري", "Exclusive"),
        b("تابعنا", 0xFF0284C7L, "تابعنا", "Follow"),
        b("لايك", 0xFF2563EBL, "لايك", "Like"),
        b("مباشر", 0xFFDC2626L, "مباشر", "Live AR"),
        b("خصم 50%", 0xFFEA580CL, "خصم 50%", "50% Off"),
        b("شكراً", 0xFF059669L, "شكراً", "Thanks"),
        b("أحبك", 0xFFDB2777L, "أحبك", "Love AR"),
        b("NEW", 0xFFEF4444L, "NEW", "NEW"),
        b("HOT", 0xFFF97316L, "HOT", "HOT"),
        b("TOP", 0xFFD97706L, "TOP", "TOP"),
        b("LIVE", 0xFFDC2626L, "LIVE", "LIVE"),
        b("VIP", 0xFF9333EAL, "VIP", "VIP"),
        b("PRO", 0xFF0D9488L, "PRO", "PRO"),
        b("WOW", 0xFFEC4899L, "WOW", "WOW"),
        b("SUBSCRIBE", 0xFFE11D48L, "اشترك", "Subscribe"),

        // Smileys & Reactions (Noto / OpenMoji Unicode)
        e(StickerCategory.SMILEYS, "😀", "مبتسم", "Grin"),
        e(StickerCategory.SMILEYS, "😂", "ضحك", "Laugh"),
        e(StickerCategory.SMILEYS, "🥰", "حب", "In Love"),
        e(StickerCategory.SMILEYS, "😎", "رائع", "Cool"),
        e(StickerCategory.SMILEYS, "🤩", "مذهل", "Star Eyes"),
        e(StickerCategory.SMILEYS, "🥳", "حفلة", "Party Face"),
        e(StickerCategory.SMILEYS, "😍", "إعجاب", "Heart Eyes"),
        e(StickerCategory.SMILEYS, "🤔", "تفكير", "Thinking"),
        e(StickerCategory.SMILEYS, "😱", "صدمة", "Shock"),
        e(StickerCategory.SMILEYS, "😭", "بكاء", "Cry"),
        e(StickerCategory.SMILEYS, "😡", "غاضب", "Angry"),
        e(StickerCategory.SMILEYS, "🤫", "هدوء", "Shush"),
        e(StickerCategory.SMILEYS, "👍", "ممتاز", "Thumbs Up"),
        e(StickerCategory.SMILEYS, "👏", "تصفيق", "Clap"),
        e(StickerCategory.SMILEYS, "🙌", "هتاف", "Hands Up"),
        e(StickerCategory.SMILEYS, "🔥", "نار", "Fire"),

        // Hearts & Love
        v("heart", StickerCategory.HEARTS, "قلب متجهي", "Vector Heart", "❤️"),
        e(StickerCategory.HEARTS, "💖", "قلب لامع", "Sparkle Heart"),
        e(StickerCategory.HEARTS, "💕", "قلبان", "Two Hearts"),
        e(StickerCategory.HEARTS, "💘", "سهم حب", "Cupid Heart"),
        e(StickerCategory.HEARTS, "💜", "قلب بنفسجي", "Purple Heart"),
        e(StickerCategory.HEARTS, "💙", "قلب أزرق", "Blue Heart"),
        e(StickerCategory.HEARTS, "💛", "قلب ذهبي", "Gold Heart"),
        e(StickerCategory.HEARTS, "🖤", "قلب أسود", "Black Heart"),
        e(StickerCategory.HEARTS, "🤍", "قلب أبيض", "White Heart"),
        e(StickerCategory.HEARTS, "🫶", "يد قلب", "Heart Hands"),
        e(StickerCategory.HEARTS, "🌹", "وردة", "Rose"),
        e(StickerCategory.HEARTS, "💋", "قبلة", "Kiss"),

        // Sparkles & FX (includes classic vector keys!)
        v("star", StickerCategory.FX, "نجمة متجهية", "Vector Star", "⭐"),
        v("sparkle", StickerCategory.FX, "بريق متجهي", "Vector Sparkle", "✨"),
        v("bolt", StickerCategory.FX, "برق متجهي", "Vector Bolt", "⚡"),
        v("crown", StickerCategory.FX, "تاج متجهي", "Vector Crown", "👑"),
        v("flame", StickerCategory.FX, "لهب متجهي", "Vector Flame", "🔥"),
        v("badge", StickerCategory.FX, "شارة", "Vector Badge", "🛡️"),
        e(StickerCategory.FX, "💫", "دوران نجمي", "Dizzy"),
        e(StickerCategory.FX, "💥", "انفجار", "Boom"),
        e(StickerCategory.FX, "🌟", "نجمة مضيئة", "Glow Star"),
        e(StickerCategory.FX, "💎", "ماسة", "Diamond"),
        e(StickerCategory.FX, "🌈", "قوس قزح", "Rainbow"),
        e(StickerCategory.FX, "💯", "100%", "Hundred"),

        // Arrows & Pointers
        v("arrow", StickerCategory.ARROWS, "سهم متجهي", "Vector Arrow", "➡️"),
        e(StickerCategory.ARROWS, "⬅️", "يسار", "Left"),
        e(StickerCategory.ARROWS, "⬆️", "أعلى", "Up"),
        e(StickerCategory.ARROWS, "⬇️", "أسفل", "Down"),
        e(StickerCategory.ARROWS, "↗️", "أعلى يمين", "Up Right"),
        e(StickerCategory.ARROWS, "↘️", "أسفل يمين", "Down Right"),
        e(StickerCategory.ARROWS, "🔁", "تكرار", "Repeat"),
        e(StickerCategory.ARROWS, "👆", "إشارة أعلى", "Point Up"),
        e(StickerCategory.ARROWS, "👇", "إشارة أسفل", "Point Down"),
        e(StickerCategory.ARROWS, "👉", "إشارة يمين", "Point Right"),
        e(StickerCategory.ARROWS, "👈", "إشارة يسار", "Point Left"),
        e(StickerCategory.ARROWS, "📍", "موقع", "Pin"),

        // Celebration & Party
        e(StickerCategory.PARTY, "🎉", "احتفال", "Party Popper"),
        e(StickerCategory.PARTY, "🎊", "زينة", "Confetti"),
        e(StickerCategory.PARTY, "🎈", "بالون", "Balloon"),
        e(StickerCategory.PARTY, "🎁", "هدية", "Gift"),
        e(StickerCategory.PARTY, "🎂", "كيكة", "Cake"),
        e(StickerCategory.PARTY, "🏆", "كأس", "Trophy"),
        e(StickerCategory.PARTY, "🥇", "ميدالية ذهبية", "Gold Medal"),
        e(StickerCategory.PARTY, "🎆", "ألعاب نارية", "Fireworks"),
        e(StickerCategory.PARTY, "🎇", "شرارة", "Sparkler"),
        e(StickerCategory.PARTY, "🥂", "نخب", "Cheers"),

        // Music & Media
        e(StickerCategory.MEDIA, "🎬", "كلاكيت", "Clapper"),
        e(StickerCategory.MEDIA, "🎵", "نغمة", "Music Note"),
        e(StickerCategory.MEDIA, "🎶", "نغمات", "Notes"),
        e(StickerCategory.MEDIA, "🎧", "سماعة", "Headphones"),
        e(StickerCategory.MEDIA, "🎤", "ميكروفون", "Mic"),
        e(StickerCategory.MEDIA, "📷", "كاميرا", "Camera"),
        e(StickerCategory.MEDIA, "🎥", "تصوير", "Movie Cam"),
        e(StickerCategory.MEDIA, "▶️", "تشغيل", "Play"),
        e(StickerCategory.MEDIA, "🔔", "جرس", "Bell"),
        e(StickerCategory.MEDIA, "📢", "مكبر", "Megaphone"),

        // Nature & Travel
        e(StickerCategory.NATURE, "☀️", "شمس", "Sun"),
        e(StickerCategory.NATURE, "🌙", "قمر", "Moon"),
        e(StickerCategory.NATURE, "🌸", "زهرة", "Blossom"),
        e(StickerCategory.NATURE, "🦋", "فراشة", "Butterfly"),
        e(StickerCategory.NATURE, "🌊", "موجة", "Wave"),
        e(StickerCategory.NATURE, "🌴", "نخلة", "Palm"),
        e(StickerCategory.NATURE, "✈️", "طائرة", "Plane"),
        e(StickerCategory.NATURE, "🚀", "صاروخ", "Rocket"),
        e(StickerCategory.NATURE, "🌍", "أرض", "Earth"),
        e(StickerCategory.NATURE, "☕", "قهوة", "Coffee"),

        // Objects & Icons
        e(StickerCategory.OBJECTS, "🎯", "هدف", "Target"),
        e(StickerCategory.OBJECTS, "💡", "فكرة", "Idea"),
        e(StickerCategory.OBJECTS, "⏰", "ساعة", "Alarm"),
        e(StickerCategory.OBJECTS, "📌", "دبوس", "Pushpin"),
        e(StickerCategory.OBJECTS, "✅", "صح", "Check"),
        e(StickerCategory.OBJECTS, "❌", "خطأ", "Cross"),
        e(StickerCategory.OBJECTS, "⚠️", "تحذير", "Warning"),
        e(StickerCategory.OBJECTS, "💬", "رسالة", "Speech"),
        e(StickerCategory.OBJECTS, "🛍️", "تسوق", "Shopping"),
        e(StickerCategory.OBJECTS, "🎮", "ألعاب", "Gaming")
    )

    fun byCategory(category: StickerCategory): List<OpenSourceStickerItem> =
        allStickers.filter { it.category == category }

    fun search(query: String, category: StickerCategory? = null): List<OpenSourceStickerItem> {
        val q = query.trim().lowercase()
        return allStickers.filter { item ->
            val catOk = category == null || item.category == category
            val qOk = q.isEmpty() ||
                item.displayLabelAr.lowercase().contains(q) ||
                item.displayLabelEn.lowercase().contains(q) ||
                (item.badgeText?.lowercase()?.contains(q) == true) ||
                (item.emoji?.contains(q) == true)
            catOk && qOk
        }
    }
}
