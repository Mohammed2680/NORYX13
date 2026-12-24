package com.videomix.android.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.videomix.android.R
import com.videomix.android.domain.OverlayFont
import kotlinx.serialization.Serializable
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Serializable
enum class FontScript {
    ARABIC, ENGLISH
}

@Serializable
enum class FontLibraryFilter {
    ALL, ARABIC, ENGLISH, LOCAL
}

data class BuiltinFontDef(
    val id: String,
    val displayName: String,
    val script: FontScript,
    val category: String,
    val resId: Int,
    val defaultWeight: FontWeight = FontWeight.Normal,
    val sampleArabic: String = "مرحباً بك في VideoMix",
    val sampleEnglish: String = "VideoMix"
) {
    val ref: String get() = "builtin:$id"
}

@Serializable
data class ImportedFontRecord(
    val id: String = "usr-${UUID.randomUUID().toString().take(8)}",
    val displayName: String,
    val fileName: String,
    val format: String = "TTF",
    val addedAtMs: Long = System.currentTimeMillis()
) {
    val ref: String get() = "local:$id"
}

data class ResolvedFont(
    val ref: String,
    val displayName: String,
    val fontFamily: FontFamily,
    val typeface: Typeface,
    val isMissingFallback: Boolean = false
)

/**
 * Thread-safe manager for VideoMix's built-in Arabic/English Google Fonts and user-imported
 * local .ttf/.otf font files persisted in app-internal storage (zero storage permissions).
 */
object FontManager {
    private const val DIR_NAME = "imported_fonts"
    private const val MAX_FONT_BYTES = 20L * 1024L * 1024L // 20 MB guard

    private val composeCache = ConcurrentHashMap<String, FontFamily>()
    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    val builtinFonts: List<BuiltinFontDef> = listOf(
        // Arabic Built-in Fonts (13)
        BuiltinFontDef("tajawal_regular", "Tajawal Regular", FontScript.ARABIC, "Regular", R.font.tajawal_regular, FontWeight.Normal),
        BuiltinFontDef("tajawal_medium", "Tajawal Medium", FontScript.ARABIC, "Modern", R.font.tajawal_medium, FontWeight.Medium),
        BuiltinFontDef("tajawal_bold", "Tajawal Bold", FontScript.ARABIC, "Bold", R.font.tajawal_bold, FontWeight.Bold),
        BuiltinFontDef("tajawal_extrabold", "Tajawal ExtraBold", FontScript.ARABIC, "Display", R.font.tajawal_extrabold, FontWeight.ExtraBold),
        BuiltinFontDef("cairo_regular", "Cairo", FontScript.ARABIC, "Modern", R.font.cairo_regular, FontWeight.Normal),
        BuiltinFontDef("amiri_regular", "Amiri Regular", FontScript.ARABIC, "Elegant", R.font.amiri_regular, FontWeight.Normal),
        BuiltinFontDef("amiri_bold", "Amiri Bold", FontScript.ARABIC, "Title", R.font.amiri_bold, FontWeight.Bold),
        BuiltinFontDef("almarai", "Almarai", FontScript.ARABIC, "Modern", R.font.almarai, FontWeight.Normal),
        BuiltinFontDef("noto_kufi_arabic", "Noto Kufi Arabic", FontScript.ARABIC, "Bold", R.font.noto_kufi_arabic, FontWeight.Medium),
        BuiltinFontDef("readex_pro", "Readex Pro", FontScript.ARABIC, "Modern", R.font.readex_pro, FontWeight.Normal),
        BuiltinFontDef("changa", "Changa", FontScript.ARABIC, "Display", R.font.changa, FontWeight.Medium),
        BuiltinFontDef("lateef", "Lateef", FontScript.ARABIC, "Elegant", R.font.lateef, FontWeight.Normal),
        BuiltinFontDef("lalezar", "Lalezar", FontScript.ARABIC, "Decorative", R.font.lalezar, FontWeight.Bold),
        // English Built-in Fonts (8)
        BuiltinFontDef("inter", "Inter", FontScript.ENGLISH, "Modern", R.font.inter, FontWeight.Normal),
        BuiltinFontDef("montserrat", "Montserrat", FontScript.ENGLISH, "Display", R.font.montserrat, FontWeight.Medium),
        BuiltinFontDef("poppins", "Poppins", FontScript.ENGLISH, "Modern", R.font.poppins, FontWeight.Normal),
        BuiltinFontDef("playfair_display", "Playfair Display", FontScript.ENGLISH, "Elegant", R.font.playfair_display, FontWeight.Normal),
        BuiltinFontDef("bebas_neue", "Bebas Neue", FontScript.ENGLISH, "Title", R.font.bebas_neue, FontWeight.Bold),
        BuiltinFontDef("oswald", "Oswald", FontScript.ENGLISH, "Bold", R.font.oswald, FontWeight.Medium),
        BuiltinFontDef("pacifico", "Pacifico", FontScript.ENGLISH, "Decorative", R.font.pacifico, FontWeight.Normal),
        BuiltinFontDef("space_grotesk", "Space Grotesk", FontScript.ENGLISH, "Regular", R.font.space_grotesk, FontWeight.Normal)
    )

    fun refForLegacy(font: OverlayFont): String = when (font) {
        OverlayFont.TAJAWAL_REGULAR -> "builtin:tajawal_regular"
        OverlayFont.TAJAWAL_MEDIUM -> "builtin:tajawal_medium"
        OverlayFont.TAJAWAL_BOLD -> "builtin:tajawal_bold"
        OverlayFont.TAJAWAL -> "builtin:tajawal_extrabold"
        OverlayFont.CAIRO -> "builtin:cairo_regular"
        OverlayFont.AMIRI_REGULAR -> "builtin:amiri_regular"
        OverlayFont.AMIRI -> "builtin:amiri_bold"
    }

    private fun fontsDir(context: Context): File = File(context.filesDir, DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    fun fontFile(context: Context, record: ImportedFontRecord): File {
        val dir = fontsDir(context)
        val safeName = File(record.fileName).name
        val candidate = File(dir, safeName)
        return if (candidate.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            candidate
        } else {
            File(dir, "invalid_font")
        }
    }

    /**
     * Copies a user-picked .ttf or .otf document into app-internal storage, validates it via
     * Android's Typeface loader, and returns the persisted ImportedFontRecord.
     */
    fun importFont(context: Context, uri: Uri): Result<ImportedFontRecord> = runCatching {
        val rawName = queryDisplayName(context, uri)?.trim().orEmpty()
        val ext = rawName.substringAfterLast('.', "").lowercase()
        if (ext != "ttf" && ext != "otf") {
            throw IllegalArgumentException("Only .ttf and .otf font files are supported.")
        }
        val cleanBaseName = rawName.substringBeforeLast('.')
            .replace(Regex("[^\\p{L}\\p{N} _\\-]"), "")
            .trim()
            .take(40)
            .ifBlank { "Custom Font" }

        val id = "usr-${UUID.randomUUID().toString().take(8)}"
        val storedFileName = "${id}.${ext}"
        val targetFile = File(fontsDir(context), storedFileName)

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                var totalBytes = 0L
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FONT_BYTES) {
                            throw IllegalArgumentException("Font file exceeds 20 MB limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
                if (totalBytes < 256L) {
                    throw IllegalArgumentException("Font file is empty or invalid.")
                }
            } ?: throw IllegalArgumentException("Unable to read selected font file.")
        } catch (t: Throwable) {
            targetFile.delete()
            throw t
        }

        // Validate SFNT/TrueType/OpenType magic header + Android Typeface parsing
        val header = ByteArray(4)
        targetFile.inputStream().use { it.read(header) }
        val isTtf = (header[0] == 0x00.toByte() && header[1] == 0x01.toByte() && header[2] == 0x00.toByte() && header[3] == 0x00.toByte()) ||
            String(header, Charsets.US_ASCII) == "true" ||
            String(header, Charsets.US_ASCII) == "typ1"
        val isOtf = String(header, Charsets.US_ASCII) == "OTTO"
        if (!isTtf && !isOtf) {
            targetFile.delete()
            throw IllegalArgumentException("Corrupt or unrecognized font file header.")
        }

        val parsed = runCatching { Typeface.createFromFile(targetFile) }.getOrNull()
        if (parsed == null) {
            targetFile.delete()
            throw IllegalArgumentException("Android could not parse this font file.")
        }

        val record = ImportedFontRecord(
            id = id,
            displayName = cleanBaseName,
            fileName = storedFileName,
            format = ext.uppercase()
        )
        // Warm cache immediately
        typefaceCache[record.ref] = parsed
        composeCache[record.ref] = FontFamily(parsed)
        record
    }

    fun deleteImportedFont(context: Context, record: ImportedFontRecord) {
        composeCache.remove(record.ref)
        typefaceCache.remove(record.ref)
        runCatching {
            val f = fontFile(context, record)
            if (f.exists()) f.delete()
        }
    }

    fun resolve(
        context: Context,
        fontRef: String?,
        importedFonts: List<ImportedFontRecord>
    ): ResolvedFont {
        val safeRef = fontRef?.takeIf { it.isNotBlank() } ?: "builtin:tajawal_extrabold"
        if (safeRef.startsWith("builtin:")) {
            val id = safeRef.removePrefix("builtin:")
            val def = builtinFonts.firstOrNull { it.id == id } ?: builtinFonts.first()
            val family = composeCache.getOrPut(def.ref) {
                FontFamily(Font(def.resId, weight = def.defaultWeight))
            }
            val tf = typefaceCache.getOrPut(def.ref) {
                runCatching { ResourcesCompat.getFont(context, def.resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
            return ResolvedFont(
                ref = def.ref,
                displayName = def.displayName,
                fontFamily = family,
                typeface = tf,
                isMissingFallback = false
            )
        }
        if (safeRef.startsWith("local:")) {
            val id = safeRef.removePrefix("local:")
            val rec = importedFonts.firstOrNull { it.id == id }
            if (rec != null) {
                val file = fontFile(context, rec)
                if (file.exists() && file.length() > 0L) {
                    val tf = typefaceCache.getOrPut(rec.ref) {
                        runCatching { Typeface.createFromFile(file) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                    }
                    val family = composeCache.getOrPut(rec.ref) {
                        FontFamily(tf)
                    }
                    return ResolvedFont(
                        ref = rec.ref,
                        displayName = rec.displayName,
                        fontFamily = family,
                        typeface = tf,
                        isMissingFallback = false
                    )
                }
            }
            // Referenced local font was deleted or missing — honest fallback flag!
            val fallback = builtinFonts.first { it.id == "tajawal_extrabold" }
            val family = composeCache.getOrPut(fallback.ref) {
                FontFamily(Font(fallback.resId, weight = fallback.defaultWeight))
            }
            val tf = typefaceCache.getOrPut(fallback.ref) {
                runCatching { ResourcesCompat.getFont(context, fallback.resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
            return ResolvedFont(
                ref = safeRef,
                displayName = rec?.displayName ?: id,
                fontFamily = family,
                typeface = tf,
                isMissingFallback = true
            )
        }
        return resolve(context, "builtin:tajawal_extrabold", importedFonts)
    }

    fun isFontMissing(
        context: Context,
        fontRef: String?,
        importedFonts: List<ImportedFontRecord>
    ): Boolean {
        if (fontRef.isNullOrBlank() || !fontRef.startsWith("local:")) return false
        val id = fontRef.removePrefix("local:")
        val rec = importedFonts.firstOrNull { it.id == id } ?: return true
        val file = fontFile(context, rec)
        return !file.exists() || file.length() == 0L
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    }.getOrNull()
}
