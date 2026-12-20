package com.videomix.android

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.videomix.android.data.MediaEngine
import com.videomix.android.data.PreferencesRepository
import com.videomix.android.domain.AppSettings
import com.videomix.android.domain.AppThemePreference
import com.videomix.android.domain.ArchivedDraft
import com.videomix.android.domain.EditorDraft
import com.videomix.android.domain.MediaProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val prefs = PreferencesRepository(application)
    val mediaEngine = MediaEngine(application)

    private val _settings = MutableStateFlow(prefs.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _projects = MutableStateFlow(prefs.loadProjects())
    val projects: StateFlow<List<MediaProject>> = _projects.asStateFlow()

    private val _activeDraft = MutableStateFlow(prefs.loadActiveDraft())
    val activeDraft: StateFlow<EditorDraft?> = _activeDraft.asStateFlow()

    private val _draftHistory = MutableStateFlow(prefs.loadDraftHistory())
    val draftHistory: StateFlow<List<ArchivedDraft>> = _draftHistory.asStateFlow()

    var pendingOpenDraft: EditorDraft? = null
        private set

    var pendingAutoOpenGallery: Boolean = false
        private set

    fun stageDraftToOpen(draft: EditorDraft?, autoOpenGallery: Boolean = false) {
        pendingOpenDraft = draft
        pendingAutoOpenGallery = autoOpenGallery
    }

    fun consumePendingDraft(): EditorDraft? {
        val next = pendingOpenDraft
        pendingOpenDraft = null
        return next
    }

    fun consumePendingAutoOpenGallery(): Boolean {
        val next = pendingAutoOpenGallery
        pendingAutoOpenGallery = false
        return next
    }

    fun refreshDrafts() {
        _activeDraft.value = prefs.loadActiveDraft()
        _draftHistory.value = prefs.loadDraftHistory()
    }

    fun refreshProjects() {
        _projects.value = prefs.loadProjects()
    }

    fun duplicateDraft(draft: EditorDraft) {
        prefs.duplicateDraft(draft)
        refreshDrafts()
    }

    fun deleteArchivedDraft(draftId: String) {
        prefs.removeArchivedDraft(draftId)
        refreshDrafts()
    }

    fun clearActiveDraft() {
        prefs.clearActiveDraft()
        refreshDrafts()
    }

    fun setLanguage(lang: String) {
        val next = _settings.value.copy(language = if (lang == "en") "en" else "ar")
        _settings.value = next
        prefs.saveSettings(next)
    }

    fun setThemePreference(pref: AppThemePreference) {
        val next = _settings.value.copy(themePreference = pref)
        _settings.value = next
        prefs.saveSettings(next)
    }

    fun setDefaultBitrate(bitrate: Int) {
        val next = _settings.value.copy(defaultBitrate = bitrate.coerceIn(64, 320))
        _settings.value = next
        prefs.saveSettings(next)
    }

    fun addProject(project: MediaProject) {
        val key = project.contentUri ?: project.path
        val updated = listOf(project) + _projects.value.filterNot {
            (it.contentUri ?: it.path) == key
        }
        _projects.value = updated
        prefs.saveProjects(updated)
    }

    fun renameProject(project: MediaProject, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val key = project.contentUri ?: project.path
        val updated = _projects.value.map {
            if ((it.contentUri ?: it.path) == key) it.copy(name = trimmed) else it
        }
        _projects.value = updated
        prefs.saveProjects(updated)
    }

    fun removeProject(project: MediaProject) {
        val key = project.contentUri ?: project.path
        val updated = _projects.value.filterNot { (it.contentUri ?: it.path) == key }
        _projects.value = updated
        prefs.saveProjects(updated)
    }

    fun shareMedia(uriString: String?, mimeType: String, title: String) {
        if (uriString.isNullOrBlank()) return
        val ctx = getApplication<Application>()
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(chooser) }
    }

    override fun onCleared() {
        mediaEngine.cancelActive()
        mediaEngine.clearThumbCache()
        super.onCleared()
    }
}
