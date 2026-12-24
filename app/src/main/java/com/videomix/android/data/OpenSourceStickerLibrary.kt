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
        e(StickerCategory.OBJECTS, "🎮", "ألعاب", "Gaming"),
        e(StickerCategory.OBJECTS, "📸", "صورة فورية", "Polaroid"),
        e(StickerCategory.OBJECTS, "🎞️", "شريط فيلم", "Film Strip"),
        e(StickerCategory.OBJECTS, "📼", "كاسيت", "VHS Tape"),
        e(StickerCategory.OBJECTS, "📎", "مشبك ورق", "Paperclip"),
        e(StickerCategory.OBJECTS, "📝", "ملاحظة", "Scrapbook Note"),
        e(StickerCategory.OBJECTS, "💌", "رسالة حب", "Love Letter"),
        e(StickerCategory.OBJECTS, "🧵", "شريط", "Ribbon"),
        e(StickerCategory.OBJECTS, "🎀", "فيونكة", "Bow"),

        // Extra Summer & Travel (Noto Emoji / Fluent Emoji / OpenMoji)
        e(StickerCategory.NATURE, "🍉", "بطيخ", "Watermelon"),
        e(StickerCategory.NATURE, "🍦", "آيس كريم", "Ice Cream"),
        e(StickerCategory.NATURE, "🍹", "عصير صيفي", "Summer Drink"),
        e(StickerCategory.NATURE, "🏖️", "شاطئ", "Beach"),
        e(StickerCategory.NATURE, "🕶️", "نظارة شمس", "Sunglasses"),
        e(StickerCategory.NATURE, "🌺", "زهرة صيفية", "Hibiscus"),
        e(StickerCategory.NATURE, "🍓", "فراولة", "Strawberry"),
        e(StickerCategory.NATURE, "🍭", "حلوى", "Lollipop"),

        // Extra Celebration & Birthday
        e(StickerCategory.PARTY, "🧁", "كب كيك", "Cupcake"),
        e(StickerCategory.PARTY, "🕯️", "شمعة", "Candle"),
        e(StickerCategory.PARTY, "🎀", "ربطة هدية", "Gift Bow"),
        e(StickerCategory.PARTY, "🎵", "أغنية عيد", "Party Tune"),
        e(StickerCategory.PARTY, "🌟", "نجمة حفل", "Party Star"),
        e(StickerCategory.PARTY, "🥂", "احتفال", "Toast"),

        // Extra Social Arabic Callouts
        b("قريباً", 0xFF6366F1L, "قريباً", "Coming Soon"),
        b("شاهد الآن", 0xFF0D9488L, "شاهد الآن", "Watch Now"),
        b("ممتاز", 0xFF16A34AL, "ممتاز", "Awesome"),
        b("مبروك", 0xFFCA8A04L, "مبروك", "Congrats")
    )

    val staticPacks: List<StickerPackDef> = listOf(
        StickerPackDef(
            id = "pack_classic",
            titleAr = "الملصقات الكلاسيكية",
            titleEn = "Classic Stickers",
            subtitleAr = "تعابير وأيقونات جاهزة",
            subtitleEn = "Everyday emoji reactions",
            previewTokens = listOf("😀", "🎉", "❤️", "⚡", "👑", "🔥"),
            bgStartHex = 0xFF0F1219L,
            bgEndHex = 0xFF1E2233L,
            accentHex = 0xFF818CF8L,
            sourceCredit = "Noto Emoji · OpenMoji",
            categories = listOf(StickerCategory.SMILEYS)
        ),
        StickerPackDef(
            id = "pack_summer",
            titleAr = "حلوى الصيف والسفر",
            titleEn = "Summer & Travel Pop",
            subtitleAr = "أجواء البحر والعطلات",
            subtitleEn = "Beach, fruit & travel vibes",
            previewTokens = listOf("☀️", "🏖️", "🍉", "🍦", "🌴", "✈️"),
            bgStartHex = 0xFF164E63L,
            bgEndHex = 0xFF0F766EL,
            accentHex = 0xFF5EEAD4L,
            sourceCredit = "Fluent Emoji · Noto",
            categories = listOf(StickerCategory.NATURE)
        ),
        StickerPackDef(
            id = "pack_birthday",
            titleAr = "زينة عيد الميلاد والاحتفال",
            titleEn = "Birthday & Party Decor",
            subtitleAr = "كيك وبالونات وألعاب نارية",
            subtitleEn = "Cakes, balloons & confetti",
            previewTokens = listOf("🎂", "🎈", "🎁", "🧁", "🎉", "🏆"),
            bgStartHex = 0xFF451A2EL,
            bgEndHex = 0xFF2E1A3BL,
            accentHex = 0xFFFBBF24L,
            sourceCredit = "OpenMoji · Noto",
            categories = listOf(StickerCategory.PARTY)
        ),
        StickerPackDef(
            id = "pack_camera",
            titleAr = "كاميرا جيب رقمية",
            titleEn = "Pocket Film Camera",
            subtitleAr = "تصوير وصوت وميديا",
            subtitleEn = "Retro film, audio & media",
            previewTokens = listOf("📷", "🎬", "🎞️", "🎧", "🎤", "🎵"),
            bgStartHex = 0xFF1E293BL,
            bgEndHex = 0xFF334155L,
            accentHex = 0xFF38BDF8L,
            sourceCredit = "OpenMoji (CC BY-SA 4.0)",
            categories = listOf(StickerCategory.MEDIA)
        ),
        StickerPackDef(
            id = "pack_scrapbook",
            titleAr = "قصاصات ورقية وشارات",
            titleEn = "Scrapbook & Badges",
            subtitleAr = "عناوين عربية وإنجليزية حادة",
            subtitleEn = "Crisp vector callout pills",
            previewTokens = listOf("جديد", "حصري", "مباشر", "PRO"),
            isBadgePreview = true,
            bgStartHex = 0xFF1E1B4BL,
            bgEndHex = 0xFF312E81L,
            accentHex = 0xFFA5B4FCL,
            sourceCredit = "VideoMix Open Vector",
            categories = listOf(StickerCategory.BADGES)
        ),
        StickerPackDef(
            id = "pack_hearts",
            titleAr = "قلوب وحب",
            titleEn = "Hearts & Love",
            subtitleAr = "قلوب متجهية وإيموجي",
            subtitleEn = "Hearts, roses & affection",
            previewTokens = listOf("❤️", "💖", "💕", "🫶", "🌹", "💘"),
            bgStartHex = 0xFF4C1D35L,
            bgEndHex = 0xFF281226L,
            accentHex = 0xFFFB7185L,
            sourceCredit = "Noto Emoji (Apache 2.0)",
            categories = listOf(StickerCategory.HEARTS)
        ),
        StickerPackDef(
            id = "pack_fx",
            titleAr = "شرارات وتأثيرات",
            titleEn = "Sparkles & Glow FX",
            subtitleAr = "نجوم وبرق وتاج متجهي",
            subtitleEn = "Vector glow & comic bursts",
            previewTokens = listOf("✨", "💥", "💎", "🌈", "⭐", "💯"),
            bgStartHex = 0xFF172554L,
            bgEndHex = 0xFF3B0764L,
            accentHex = 0xFF67E8F9L,
            sourceCredit = "VideoMix · Fluent MIT",
            categories = listOf(StickerCategory.FX)
        ),
        StickerPackDef(
            id = "pack_arrows",
            titleAr = "أسهم وإشارات",
            titleEn = "Arrows & Pointers",
            subtitleAr = "توجيه الانتباه داخل الفيديو",
            subtitleEn = "Directional callouts & pins",
            previewTokens = listOf("➡️", "⬅️", "⬆️", "⬇️", "👆", "📍"),
            bgStartHex = 0xFF0C2A3EL,
            bgEndHex = 0xFF14213DL,
            accentHex = 0xFF38BDF8L,
            sourceCredit = "OpenMoji (CC BY-SA 4.0)",
            categories = listOf(StickerCategory.ARROWS)
        ),
        StickerPackDef(
            id = "pack_objects",
            titleAr = "قصاصات وأيقونات",
            titleEn = "Notes & Everyday Icons",
            subtitleAr = "مشابك ورسائل وأدوات يومية",
            subtitleEn = "Notes, clips, ribbons & props",
            previewTokens = listOf("📝", "📎", "🎀", "🎯", "💡", "🎮"),
            bgStartHex = 0xFF1F2937L,
            bgEndHex = 0xFF0F172AL,
            accentHex = 0xFF34D399L,
            sourceCredit = "Fluent Emoji (MIT)",
            categories = listOf(StickerCategory.OBJECTS)
        )
    )

    fun stickersForPack(pack: StickerPackDef): List<OpenSourceStickerItem> =
        allStickers.filter { it.category in pack.categories }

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

data class StickerPackDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val previewTokens: List<String>,
    val isBadgePreview: Boolean = false,
    val bgStartHex: Long,
    val bgEndHex: Long,
    val accentHex: Long,
    val sourceCredit: String,
    val categories: List<StickerCategory>
)
