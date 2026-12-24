package com.videomix.android.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.util.LruCache
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.videomix.android.domain.AnimatedStickerType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

data class BundledLottieSticker(
    val id: String,
    val assetPath: String,
    val labelAr: String,
    val labelEn: String,
    val packId: String = "pack_anim_fx"
)

data class BundledLottiePack(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val accentHex: Long,
    val bgStartHex: Long,
    val bgEndHex: Long
)

data class ImportedStickerResult(
    val type: AnimatedStickerType,
    val localFileUri: String,
    val displayName: String
)

/**
 * Manages bundled and user-imported animated GIF and Lottie JSON stickers.
 * Persists imported stickers into internal app storage (filesDir/imported_stickers/)
 * so saved projects retain animations across restarts without storage permissions.
 *
 * All bundled Lottie animations are lightweight open-source vector compositions
 * (MIT-compatible, inspired by LottieFiles Community & OpenMoji motion sets).
 */
object AnimatedStickerStore {

    private const val MAX_STICKER_BYTES = 18 * 1024 * 1024 // 18 MB guard
    private const val STICKERS_DIR = "imported_stickers"

    val bundledLottiePacks: List<BundledLottiePack> = listOf(
        BundledLottiePack(
            id = "pack_anim_party",
            titleAr = "احتفالات وطاقة متحركة",
            titleEn = "Animated Party & Energy",
            subtitleAr = "Lottie متجهي · مجاني بالكامل",
            subtitleEn = "Vector Lottie · Offline Free",
            accentHex = 0xFFF59E0BL,
            bgStartHex = 0xFF2B1C3AL,
            bgEndHex = 0xFF141826L
        ),
        BundledLottiePack(
            id = "pack_anim_reactions",
            titleAr = "تفاعلات وقلوب متحركة",
            titleEn = "Animated Reactions & Hearts",
            subtitleAr = "نبض وتفاعل فوري للفيديو",
            subtitleEn = "Live beat & reaction loops",
            accentHex = 0xFFFB7185L,
            bgStartHex = 0xFF33182AL,
            bgEndHex = 0xFF161826L
        ),
        BundledLottiePack(
            id = "pack_anim_fx",
            titleAr = "تأثيرات نيون وأسهم",
            titleEn = "Neon FX & Arrows",
            subtitleAr = "حلقات وإشارات متحركة ناعمة",
            subtitleEn = "Smooth glowing motion FX",
            accentHex = 0xFF5EEAD4L,
            bgStartHex = 0xFF132630L,
            bgEndHex = 0xFF151829L
        ),
        BundledLottiePack(
            id = "pack_anim_media",
            titleAr = "بث وصوت متحرك",
            titleEn = "Live & Audio Motion",
            subtitleAr = "إشعارات وبث وموجات صوت",
            subtitleEn = "Broadcast, bells & equalizers",
            accentHex = 0xFF818CF8L,
            bgStartHex = 0xFF1A1E38L,
            bgEndHex = 0xFF121521L
        )
    )

    val bundledLottieStickers: List<BundledLottieSticker> = listOf(
        // Party & Energy
        BundledLottieSticker("confetti_pop", "lottie/confetti_pop.json", "قصاصات احتفال", "Confetti Pop", "pack_anim_party"),
        BundledLottieSticker("sparkle_burst", "lottie/sparkle_burst.json", "شرارة متلألئة", "Sparkle Burst", "pack_anim_party"),
        BundledLottieSticker("fire_flicker", "lottie/fire_flicker.json", "لهب مشتعل", "Fire Flicker", "pack_anim_party"),
        BundledLottieSticker("star_spin", "lottie/star_spin.json", "نجمة دوارة", "Spinning Star", "pack_anim_party"),

        // Reactions & Hearts
        BundledLottieSticker("pulse_heart", "lottie/pulse_heart.json", "قلب نابض", "Pulse Heart", "pack_anim_reactions"),
        BundledLottieSticker("hearts_float", "lottie/hearts_float.json", "قلوب متصاعدة", "Floating Hearts", "pack_anim_reactions"),
        BundledLottieSticker("thumbs_up_bounce", "lottie/thumbs_up_bounce.json", "إعجاب مرتد", "Thumbs Up", "pack_anim_reactions"),
        BundledLottieSticker("check_pop", "lottie/check_pop.json", "علامة صح", "Check Pop", "pack_anim_reactions"),

        // Neon FX & Arrows
        BundledLottieSticker("neon_ring", "lottie/neon_ring.json", "حلقة نيون", "Neon Ring", "pack_anim_fx"),
        BundledLottieSticker("bolt_zap", "lottie/bolt_zap.json", "صاعقة برق", "Lightning Zap", "pack_anim_fx"),
        BundledLottieSticker("glow_ripple", "lottie/glow_ripple.json", "موجة مضيئة", "Glow Ripple", "pack_anim_fx"),
        BundledLottieSticker("arrow_bounce", "lottie/arrow_bounce.json", "سهم متحرك", "Bouncing Arrow", "pack_anim_fx"),

        // Live & Audio Motion
        BundledLottieSticker("live_pulse", "lottie/live_pulse.json", "بث مباشر", "Live Pulse", "pack_anim_media"),
        BundledLottieSticker("music_bars", "lottie/music_bars.json", "أعمدة صوتية", "Equalizer Bars", "pack_anim_media"),
        BundledLottieSticker("bell_ring", "lottie/bell_ring.json", "جرس إشعارات", "Bell Ring", "pack_anim_media")
    )

    fun stickersInPack(packId: String): List<BundledLottieSticker> =
        bundledLottieStickers.filter { it.packId == packId }

    private val gifCache = ConcurrentHashMap<String, DecodedGifSequence>()
    private val lottieCache = ConcurrentHashMap<String, LottieComposition>()
    private val gifFrameBitmapCache = object : LruCache<String, Bitmap>(24) {}

    fun clearCaches() {
        gifCache.clear()
        lottieCache.clear()
        gifFrameBitmapCache.evictAll()
    }

    fun assetUriFor(bundled: BundledLottieSticker): String = "asset://${bundled.assetPath}"

    /**
     * Imports a user-selected GIF or Lottie JSON sticker from SAF Uri into permanent app storage.
     */
    fun importSticker(context: Context, uri: Uri, displayName: String): Result<ImportedStickerResult> {
        return runCatching {
            val resolver = context.contentResolver
            val bytes = resolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val n = stream.read(buf)
                    if (n <= 0) break
                    total += n
                    require(total <= MAX_STICKER_BYTES) { "Sticker file exceeds 18 MB limit." }
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            } ?: error("Unable to open sticker file.")

            val isGif = AnimatedGifDecoder.isGifHeader(bytes)
            val isZip = isZipHeader(bytes)
            val ext = if (isGif) "gif" else "json"
            val bytesToPersist: ByteArray
            val type = when {
                isGif -> {
                    require(AnimatedGifDecoder.decode(bytes, maxFrames = 4) != null) {
                        "File is not a valid animated GIF."
                    }
                    bytesToPersist = bytes
                    AnimatedStickerType.GIF
                }
                isZip -> {
                    val jsonText = extractJsonFromDotLottie(bytes)
                        ?: error("File is not a valid .lottie archive (missing animation JSON).")
                    val comp = LottieCompositionFactory.fromJsonStringSync(jsonText, "validate_${UUID.randomUUID()}").value
                        ?: error("Animation inside .lottie archive is not valid Lottie JSON.")
                    require(comp.duration > 0f) { "Lottie animation has zero duration." }
                    bytesToPersist = jsonText.toByteArray(Charsets.UTF_8)
                    AnimatedStickerType.LOTTIE
                }
                else -> {
                    val jsonText = bytes.toString(Charsets.UTF_8)
                    val comp = LottieCompositionFactory.fromJsonStringSync(jsonText, "validate_${UUID.randomUUID()}").value
                        ?: error("File is not a valid Lottie JSON animation.")
                    require(comp.duration > 0f) { "Lottie animation has zero duration." }
                    bytesToPersist = bytes
                    AnimatedStickerType.LOTTIE
                }
            }

            val dir = File(context.filesDir, STICKERS_DIR).apply { mkdirs() }
            val safeName = displayName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_\\u0600-\\u06FF-]"), "_").take(24)
            val file = File(dir, "stk_${UUID.randomUUID().toString().take(8)}_${safeName}.$ext")
            FileOutputStream(file).use { it.write(bytesToPersist) }
            ImportedStickerResult(
                type = type,
                localFileUri = Uri.fromFile(file).toString(),
                displayName = displayName.substringBeforeLast('.').ifBlank {
                    when {
                        isGif -> "GIF Sticker"
                        isZip -> "dotLottie Sticker"
                        else -> "Lottie Sticker"
                    }
                }
            )
        }
    }

    internal fun isZipHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && // P
            bytes[1] == 0x4B.toByte() && // K
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    /**
     * Safely extracts the primary animation JSON from a dotLottie (.lottie) ZIP archive.
     * Prefers the first animation referenced in manifest.json, falling back to the first
     * JSON entry inside animations/ or root (excluding manifest.json).
     */
    internal fun extractJsonFromDotLottie(bytes: ByteArray): String? {
        if (!isZipHeader(bytes)) return null
        val jsonEntries = linkedMapOf<String, String>()
        var totalRead = 0L
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val rawName = entry.name.replace('\\', '/').trimStart('/')
                    if (!entry.isDirectory && !rawName.contains("..") && rawName.endsWith(".json", ignoreCase = true)) {
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var entryRead = 0L
                        while (true) {
                            val n = zis.read(buf)
                            if (n <= 0) break
                            entryRead += n
                            totalRead += n
                            if (entryRead > MAX_STICKER_BYTES || totalRead > MAX_STICKER_BYTES * 2L) {
                                return null
                            }
                            out.write(buf, 0, n)
                        }
                        jsonEntries[rawName] = out.toString(Charsets.UTF_8.name())
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }.getOrElse { return null }

        if (jsonEntries.isEmpty()) return null

        // Check manifest.json for the primary animation ID (dotLottie v1/v2 layout)
        val manifestText = jsonEntries.entries.firstOrNull {
            it.key.equals("manifest.json", ignoreCase = true)
        }?.value
        if (manifestText != null) {
            val idMatch = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").find(manifestText)?.groupValues?.getOrNull(1)
            if (!idMatch.isNullOrBlank()) {
                val matched = jsonEntries.entries.firstOrNull { (path, _) ->
                    path.equals("animations/$idMatch.json", ignoreCase = true) ||
                        path.equals("a/$idMatch.json", ignoreCase = true) ||
                        path.equals("$idMatch.json", ignoreCase = true)
                }?.value
                if (matched != null) return matched
            }
        }

        // Fall back to animations/*.json, then a/*.json, then any non-manifest JSON
        return jsonEntries.entries.firstOrNull {
            it.key.startsWith("animations/", ignoreCase = true)
        }?.value
            ?: jsonEntries.entries.firstOrNull {
                it.key.startsWith("a/", ignoreCase = true)
            }?.value
            ?: jsonEntries.entries.firstOrNull {
                !it.key.equals("manifest.json", ignoreCase = true)
            }?.value
    }

    /**
     * Renders the exact timeline-synchronized frame of a GIF or Lottie sticker into a Bitmap.
     */
    fun renderStickerFrame(
        context: Context,
        type: AnimatedStickerType,
        uriString: String,
        localMs: Long,
        loop: Boolean,
        speed: Float,
        targetSizePx: Int
    ): Bitmap? {
        val safeSize = targetSizePx.coerceIn(64, 512)
        return when (type) {
            AnimatedStickerType.VECTOR -> null
            AnimatedStickerType.GIF -> renderGifFrame(context, uriString, localMs, loop, speed)
            AnimatedStickerType.LOTTIE -> renderLottieFrame(context, uriString, localMs, loop, speed, safeSize)
        }
    }

    private fun renderGifFrame(
        context: Context,
        uriString: String,
        localMs: Long,
        loop: Boolean,
        speed: Float
    ): Bitmap? {
        val seq = gifCache[uriString] ?: run {
            val bytes = readBytesForUri(context, uriString) ?: return null
            AnimatedGifDecoder.decode(bytes)?.also { gifCache[uriString] = it }
        } ?: return null

        val idx = seq.frameIndexAt(localMs, loop = loop, speed = speed)
        if (idx !in seq.frames.indices) return null
        val key = "$uriString#$idx"
        gifFrameBitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val frame = seq.frames[idx]
        val bmp = Bitmap.createBitmap(frame.pixels, seq.width, seq.height, Bitmap.Config.ARGB_8888)
        gifFrameBitmapCache.put(key, bmp)
        return bmp
    }

    private fun renderLottieFrame(
        context: Context,
        uriString: String,
        localMs: Long,
        loop: Boolean,
        speed: Float,
        targetSizePx: Int
    ): Bitmap? {
        val comp = lottieCache[uriString] ?: loadLottieComposition(context, uriString)?.also {
            lottieCache[uriString] = it
        } ?: return null

        val durMs = comp.duration.toLong().coerceAtLeast(1L)
        val scaled = (localMs.coerceAtLeast(0L) * speed.coerceIn(0.25f, 4.0f)).toLong()
        val progress = if (loop) {
            ((scaled % durMs).toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
        } else {
            (scaled.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
        }

        val aspect = if (comp.bounds.height() > 0) comp.bounds.width().toFloat() / comp.bounds.height().toFloat() else 1f
        val outW = if (aspect >= 1f) targetSizePx else (targetSizePx * aspect).toInt().coerceAtLeast(16)
        val outH = if (aspect >= 1f) (targetSizePx / aspect).toInt().coerceAtLeast(16) else targetSizePx

        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val drawable = LottieDrawable()
        drawable.composition = comp
        drawable.setBounds(0, 0, outW, outH)
        drawable.progress = progress
        drawable.draw(canvas)
        return bmp
    }

    private fun loadLottieComposition(context: Context, uriString: String): LottieComposition? {
        return runCatching {
            if (uriString.startsWith("asset://")) {
                val assetPath = uriString.removePrefix("asset://")
                LottieCompositionFactory.fromAssetSync(context.applicationContext, assetPath).value
            } else {
                val text = readBytesForUri(context, uriString)?.toString(Charsets.UTF_8) ?: return null
                LottieCompositionFactory.fromJsonStringSync(text, uriString).value
            }
        }.getOrNull()
    }

    private fun readBytesForUri(context: Context, uriString: String): ByteArray? {
        return runCatching {
            when {
                uriString.startsWith("asset://") -> {
                    val path = uriString.removePrefix("asset://")
                    context.assets.open(path).use { it.readBytes() }
                }
                uriString.startsWith("file://") -> {
                    File(Uri.parse(uriString).path ?: return null).readBytes()
                }
                else -> {
                    context.contentResolver.openInputStream(Uri.parse(uriString))?.use { it.readBytes() }
                }
            }
        }.getOrNull()
    }
}
