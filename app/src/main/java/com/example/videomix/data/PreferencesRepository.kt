package com.example.videomix.data

import android.content.Context
import com.example.videomix.domain.AppSettings
import com.example.videomix.domain.AppThemePreference
import com.example.videomix.domain.ArchivedDraft
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.MediaProject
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
            else -> AppThemePreference.SYSTEM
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
        val current = loadDraftHistory().toMutableList()
        current.add(0, ArchivedDraft(savedAtIso = timestamp, draft = draft))
        val trimmed = current.take(5)
        prefs.edit()
            .putString(KEY_DRAFT_HISTORY, json.encodeToString(trimmed))
            .remove(KEY_ACTIVE_DRAFT)
            .apply()
    }

    fun replaceDraftHistory(history: List<ArchivedDraft>) {
        prefs.edit()
            .putString(KEY_DRAFT_HISTORY, json.encodeToString(history.take(5)))
            .apply()
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "themeMode"
        private const val KEY_BITRATE = "bitrate"
        private const val KEY_PROJECTS = "projects_v2"
        private const val KEY_ACTIVE_DRAFT = "videomix_full_editor_draft_v2"
        private const val KEY_DRAFT_HISTORY = "videomix_full_editor_drafts_v2"
    }
}
