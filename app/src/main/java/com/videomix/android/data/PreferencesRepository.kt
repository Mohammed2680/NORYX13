package com.videomix.android.data

import android.content.Context
import com.videomix.android.domain.AppSettings
import com.videomix.android.domain.AppThemePreference
import com.videomix.android.domain.ArchivedDraft
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.EditorSettings
import com.videomix.android.domain.MediaProject
import com.videomix.android.domain.SavedAudioEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PreferencesRepository(context: Context) {
    private val prefs = context.getSharedPreferences("videomix_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadSettings(): AppSettings {
        val rawTheme = prefs.getString(KEY_THEME_MODE, null)
        val theme = when (rawTheme) {
            AppThemePreference.LIGHT.name -> AppThemePreference.LIGHT
            AppThemePreference.DARK.name -> AppThemePreference.DARK
            AppThemePreference.SYSTEM.name -> AppThemePreference.SYSTEM
            else -> AppThemePreference.DARK
        }
        return AppSettings(
            language = prefs.getString(KEY_LANGUAGE, "ar") ?: "ar",
            themePreference = theme,
            defaultBitrate = prefs.getInt(KEY_BITRATE, 192).coerceIn(64, 320)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, settings.language)
            .putString(KEY_THEME_MODE, settings.themePreference.name)
            .putInt(KEY_BITRATE, settings.defaultBitrate)
            .apply()
    }

    fun loadProjects(): List<MediaProject> {
        val stored = prefs.getString(KEY_PROJECTS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<MediaProject>>(stored)
        }.getOrDefault(emptyList())
    }

    fun saveProjects(projects: List<MediaProject>) {
        prefs.edit()
            .putString(KEY_PROJECTS, json.encodeToString(projects))
            .apply()
    }

    fun loadActiveDraft(): EditorDraft? {
        val stored = prefs.getString(KEY_ACTIVE_DRAFT, null) ?: return null
        return runCatching {
            json.decodeFromString<EditorDraft>(stored)
        }.getOrNull()
    }

    fun saveActiveDraft(draft: EditorDraft) {
        prefs.edit()
            .putString(KEY_ACTIVE_DRAFT, json.encodeToString(draft))
            .apply()
    }

    fun clearActiveDraft() {
        prefs.edit().remove(KEY_ACTIVE_DRAFT).apply()
    }

    fun loadDraftHistory(): List<ArchivedDraft> {
        val stored = prefs.getString(KEY_DRAFT_HISTORY, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<ArchivedDraft>>(stored)
        }.getOrDefault(emptyList())
    }

    fun archiveDraft(draft: EditorDraft) {
        if (draft.clips.isEmpty()) return
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val current = loadDraftHistory().filterNot { it.draft.id == draft.id }.toMutableList()
        current.add(0, ArchivedDraft(savedAtIso = timestamp, draft = draft))
        val trimmed = current.take(12)
        prefs.edit()
            .putString(KEY_DRAFT_HISTORY, json.encodeToString(trimmed))
            .remove(KEY_ACTIVE_DRAFT)
            .apply()
    }

    fun replaceDraftHistory(history: List<ArchivedDraft>) {
        prefs.edit()
            .putString(KEY_DRAFT_HISTORY, json.encodeToString(history.take(12)))
            .apply()
    }

    fun removeArchivedDraft(draftId: String) {
        val updated = loadDraftHistory().filterNot { it.draft.id == draftId }
        replaceDraftHistory(updated)
    }

    fun duplicateDraft(source: EditorDraft): ArchivedDraft {
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val copy = source.copy(
            id = "proj-${java.util.UUID.randomUUID().toString().take(8)}",
            name = "${source.name} (Copy)"
        )
        val entry = ArchivedDraft(savedAtIso = timestamp, draft = copy)
        val updated = listOf(entry) + loadDraftHistory()
        replaceDraftHistory(updated)
        return entry
    }

    fun loadImportedFonts(): List<ImportedFontRecord> {
        val stored = prefs.getString(KEY_IMPORTED_FONTS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<ImportedFontRecord>>(stored)
        }.getOrDefault(emptyList())
    }

    fun saveImportedFonts(fonts: List<ImportedFontRecord>) {
        prefs.edit()
            .putString(KEY_IMPORTED_FONTS, json.encodeToString(fonts))
            .apply()
    }

    fun loadEditorSettings(): EditorSettings {
        val stored = prefs.getString(KEY_EDITOR_SETTINGS, null) ?: return EditorSettings()
        return runCatching {
            json.decodeFromString<EditorSettings>(stored)
        }.getOrDefault(EditorSettings())
    }

    fun saveEditorSettings(settings: EditorSettings) {
        prefs.edit()
            .putString(KEY_EDITOR_SETTINGS, json.encodeToString(settings))
            .apply()
    }

    fun loadSavedAudioLibrary(): List<SavedAudioEntry> {
        val stored = prefs.getString(KEY_AUDIO_LIBRARY, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<SavedAudioEntry>>(stored)
        }.getOrDefault(emptyList())
    }

    fun rememberAudioEntry(entry: SavedAudioEntry) {
        val current = loadSavedAudioLibrary().filterNot { it.uriString == entry.uriString }
        val updated = (listOf(entry) + current).take(50)
        prefs.edit()
            .putString(KEY_AUDIO_LIBRARY, json.encodeToString(updated))
            .apply()
    }

    fun hasRequestedInitialAudioPermission(): Boolean =
        prefs.getBoolean(KEY_INITIAL_AUDIO_PERMISSION_REQUESTED, false)

    fun markInitialAudioPermissionRequested() {
        prefs.edit()
            .putBoolean(KEY_INITIAL_AUDIO_PERMISSION_REQUESTED, true)
            .apply()
    }

    fun loadFavoriteEffects(): Set<String> =
        prefs.getStringSet(KEY_FAVORITE_EFFECTS, emptySet())?.toSet() ?: emptySet()

    fun saveFavoriteEffects(effectNames: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_FAVORITE_EFFECTS, effectNames.toSet())
            .apply()
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "themeMode"
        private const val KEY_BITRATE = "bitrate"
        private const val KEY_PROJECTS = "projects_v2"
        private const val KEY_ACTIVE_DRAFT = "videomix_full_editor_draft_v2"
        private const val KEY_DRAFT_HISTORY = "videomix_full_editor_drafts_v2"
        private const val KEY_IMPORTED_FONTS = "videomix_imported_fonts_v1"
        private const val KEY_EDITOR_SETTINGS = "videomix_editor_settings_v1"
        private const val KEY_AUDIO_LIBRARY = "videomix_saved_audio_library_v1"
        private const val KEY_INITIAL_AUDIO_PERMISSION_REQUESTED = "videomix_initial_audio_perm_requested_v1"
        private const val KEY_FAVORITE_EFFECTS = "videomix_favorite_effects_v1"
    }
}
