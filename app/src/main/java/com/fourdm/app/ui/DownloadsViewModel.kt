package com.fourdm.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fourdm.app.FourDmApp
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.download.DownloadEngine
import com.fourdm.app.download.DownloadService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class DownloadFilter {
    ALL,
    ACTIVE,
    FINISHED,
    FAILED,
}

class DownloadsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FourDmApp
    private val repository = app.repository

    val downloads: StateFlow<List<DownloadEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val themeMode: StateFlow<String> = app.settingsRepository.themeMode
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            com.fourdm.app.data.SettingsRepository.THEME_SYSTEM,
        )

    private val _filter = MutableStateFlow(DownloadFilter.ALL)
    val filter: StateFlow<DownloadFilter> = _filter.asStateFlow()

    fun setFilter(filter: DownloadFilter) {
        _filter.value = filter
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { app.settingsRepository.setThemeMode(mode) }
    }

    fun addDownload(url: String) {
        val trimmed = url.trim()
        if (!isValidHttpUrl(trimmed)) return

        viewModelScope.launch(Dispatchers.IO) {
            val dir = app.downloadEngine.downloadDirectory()
            if (!dir.exists()) dir.mkdirs()
            val baseName = DownloadEngine.fileNameFromUrl(trimmed)
            val file = DownloadEngine.uniqueFile(dir, baseName)
            val now = System.currentTimeMillis()
            val id = repository.insert(
                DownloadEntity(
                    url = trimmed,
                    fileName = file.name,
                    filePath = file.absolutePath,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            if (id > 0L) {
                DownloadService.start(app)
            }
        }
    }

    fun pause(id: Long) = app.pauseDownload(id)

    fun resume(id: Long) = app.resumeDownload(id)

    fun retry(id: Long) = app.resumeDownload(id)

    fun delete(id: Long) = app.deleteDownload(id)

    companion object {
        fun isValidHttpUrl(raw: String): Boolean {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return false
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }
    }
}
