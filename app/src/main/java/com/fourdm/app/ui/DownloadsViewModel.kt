package com.fourdm.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fourdm.app.BuildConfig
import com.fourdm.app.FourDmApp
import com.fourdm.app.data.Bookmark
import com.fourdm.app.data.BrowserQuickAction
import com.fourdm.app.data.ConflictPolicy
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.data.HistoryEntry
import com.fourdm.app.download.DownloadEngine
import com.fourdm.app.download.DownloadService
import com.fourdm.app.download.UpdateInfo
import com.fourdm.app.storage.StorageAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

enum class DownloadFilter {
    ALL,
    ACTIVE,
    FINISHED,
    FAILED,
}

data class NewDownloadRequest(
    val url: String,
    val suggestedFileName: String? = null,
    val mimeType: String? = null,
    val cookie: String? = null,
    val userAgent: String? = null,
    val referer: String? = null,
    val conflictPolicy: ConflictPolicy = ConflictPolicy.RENAME,
    val wifiOnly: Boolean = false,
    val retryEnabled: Boolean = true,
    val useProxy: Boolean = false,
    val maxParts: Int = 0,
    val speedLimitBytesPerSec: Long = 0L,
    val destinationDirectory: File? = null,
)

data class BrowserDownloadRequest(
    val url: String,
    val userAgent: String?,
    val cookie: String?,
    val referer: String?,
    val contentDisposition: String?,
    val mimeType: String?,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String) : UpdateState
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
            com.fourdm.app.data.SettingsRepository.THEME_LIGHT,
        )

    val conflictPolicy: StateFlow<ConflictPolicy> = app.settingsRepository.conflictPolicy
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConflictPolicy.RENAME)

    val browserQuickAction: StateFlow<BrowserQuickAction> = app.settingsRepository.browserQuickAction
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BrowserQuickAction.TABS)

    val bookmarks: StateFlow<List<Bookmark>> = app.settingsRepository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<HistoryEntry>> = app.settingsRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val saveLocationPath: StateFlow<String?> = app.settingsRepository.saveLocationPath
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val maxConcurrentDownloads: StateFlow<Int> = app.settingsRepository.maxConcurrentDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)

    val maxParts: StateFlow<Int> = app.settingsRepository.maxParts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 8)

    val speedLimitBytesPerSec: StateFlow<Long> = app.settingsRepository.speedLimitBytesPerSec
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val wifiOnly: StateFlow<Boolean> = app.settingsRepository.wifiOnly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val proxyHost: StateFlow<String> = app.settingsRepository.proxyHost
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val proxyPort: StateFlow<Int> = app.settingsRepository.proxyPort
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 8080)

    val scheduleEnabled: StateFlow<Boolean> = app.settingsRepository.scheduleEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val scheduleStart: StateFlow<String> = app.settingsRepository.scheduleStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "00:00")

    val scheduleStop: StateFlow<String> = app.settingsRepository.scheduleStop
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "00:00")

    private val _filter = MutableStateFlow(DownloadFilter.ALL)
    val filter: StateFlow<DownloadFilter> = _filter.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _pendingBrowserUrl = MutableStateFlow<String?>(null)
    val pendingBrowserUrl: StateFlow<String?> = _pendingBrowserUrl.asStateFlow()

    fun openInBrowser(url: String) {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            _pendingBrowserUrl.value = trimmed
        }
    }

    fun consumePendingBrowserUrl() {
        _pendingBrowserUrl.value = null
    }

    fun setFilter(filter: DownloadFilter) {
        _filter.value = filter
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { app.settingsRepository.setThemeMode(mode) }
    }

    fun setConflictPolicy(policy: ConflictPolicy) {
        viewModelScope.launch { app.settingsRepository.setConflictPolicy(policy) }
    }

    fun setBrowserQuickAction(action: BrowserQuickAction) {
        viewModelScope.launch { app.settingsRepository.setBrowserQuickAction(action) }
    }

    fun setSaveLocation(path: String?) {
        viewModelScope.launch { app.settingsRepository.setSaveLocation(path) }
    }

    fun setMaxConcurrentDownloads(value: Int) {
        viewModelScope.launch { app.settingsRepository.setMaxConcurrentDownloads(value) }
    }

    fun setMaxParts(value: Int) {
        viewModelScope.launch { app.settingsRepository.setMaxParts(value) }
    }

    fun setSpeedLimitBytesPerSec(value: Long) {
        viewModelScope.launch { app.settingsRepository.setSpeedLimitBytesPerSec(value) }
    }

    fun setWifiOnly(value: Boolean) {
        viewModelScope.launch { app.settingsRepository.setWifiOnly(value) }
    }

    fun setProxyHost(value: String) {
        viewModelScope.launch { app.settingsRepository.setProxyHost(value) }
    }

    fun setProxyPort(value: Int) {
        viewModelScope.launch { app.settingsRepository.setProxyPort(value) }
    }

    fun setScheduleEnabled(value: Boolean) {
        viewModelScope.launch { app.settingsRepository.setScheduleEnabled(value) }
    }

    fun setScheduleStart(value: String) {
        viewModelScope.launch { app.settingsRepository.setScheduleStart(value) }
    }

    fun setScheduleStop(value: String) {
        viewModelScope.launch { app.settingsRepository.setScheduleStop(value) }
    }

    fun toggleBookmark(url: String, title: String) {
        viewModelScope.launch { app.settingsRepository.toggleBookmark(url, title) }
    }

    fun removeBookmark(url: String) {
        viewModelScope.launch { app.settingsRepository.removeBookmark(url) }
    }

    fun recordVisit(url: String, title: String) {
        viewModelScope.launch { app.settingsRepository.recordVisit(url, title) }
    }

    fun removeHistory(url: String) {
        viewModelScope.launch { app.settingsRepository.removeHistory(url) }
    }

    fun clearHistory() {
        viewModelScope.launch { app.settingsRepository.clearHistory() }
    }

    fun addBrowserDownloads(requests: List<BrowserDownloadRequest>) {
        requests.forEach(::addBrowserDownload)
    }

    fun addDownload(url: String, conflictPolicy: ConflictPolicy) {
        enqueue(
            NewDownloadRequest(
                url = url,
                conflictPolicy = conflictPolicy,
            ),
        )
    }

    fun addDownload(request: NewDownloadRequest, startImmediately: Boolean) {
        enqueue(request, startImmediately)
    }

    fun addBrowserDownload(request: BrowserDownloadRequest) {
        val trimmed = request.url.trim()
        if (!isValidHttpUrl(trimmed)) return
        val fileName = DownloadEngine.fileNameFromContentDisposition(request.contentDisposition)
            ?: DownloadEngine.fileNameFromUrl(trimmed)
        enqueue(
            NewDownloadRequest(
                url = trimmed,
                suggestedFileName = fileName,
                mimeType = request.mimeType,
                cookie = request.cookie,
                userAgent = request.userAgent,
                referer = request.referer,
                conflictPolicy = conflictPolicy.value,
            ),
        )
    }

    private fun enqueue(request: NewDownloadRequest, startImmediately: Boolean = true) {
        val trimmed = request.url.trim()
        if (!isValidHttpUrl(trimmed)) return

        viewModelScope.launch(Dispatchers.IO) {
            val requestedDir = request.destinationDirectory
                ?: app.settingsRepository.saveLocationPath.first()?.let(::File)
            val dir = requestedDir
                ?.takeIf { it.exists() || runCatching { it.mkdirs() }.getOrDefault(false) }
                ?: StorageAccess.downloadDirectory(app)
            runCatching { dir.mkdirs() }
            val baseName = DownloadEngine.sanitizeFileName(
                request.suggestedFileName?.takeIf { it.isNotBlank() }
                    ?: DownloadEngine.fileNameFromUrl(trimmed),
            )
            val file = if (request.conflictPolicy == ConflictPolicy.OVERWRITE) {
                File(dir, baseName)
            } else {
                DownloadEngine.uniqueFile(dir, baseName)
            }
            val now = System.currentTimeMillis()
            val id = repository.insert(
                DownloadEntity(
                    url = trimmed,
                    fileName = file.name,
                    filePath = file.absolutePath,
                    mimeType = request.mimeType,
                    cookie = request.cookie,
                    userAgent = request.userAgent,
                    referer = request.referer,
                    conflictPolicy = request.conflictPolicy,
                    wifiOnly = request.wifiOnly,
                    retryEnabled = request.retryEnabled,
                    useProxy = request.useProxy,
                    maxParts = request.maxParts,
                    speedLimitBytesPerSec = request.speedLimitBytesPerSec,
                    status = if (startImmediately) DownloadStatus.QUEUED else DownloadStatus.PAUSED,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            if (id > 0L && startImmediately) {
                DownloadService.start(app)
            }
        }
    }

    fun pause(id: Long) = app.pauseDownload(id)

    fun resume(id: Long) = app.resumeDownload(id)

    fun retry(id: Long) = app.resumeDownload(id)

    fun delete(id: Long) = app.deleteDownload(id)

    fun checkForUpdates() {
        if (_updateState.value is UpdateState.Checking) return
        _updateState.value = UpdateState.Checking
        viewModelScope.launch {
            val result = app.updateChecker.check(BuildConfig.VERSION_NAME)
            _updateState.value = result.fold(
                onSuccess = { info ->
                    if (info == null) UpdateState.UpToDate else UpdateState.Available(info)
                },
                onFailure = { error ->
                    UpdateState.Failed(error.message ?: "Could not check for updates")
                },
            )
        }
    }

    fun dismissUpdateState() {
        if (_updateState.value !is UpdateState.Checking) {
            _updateState.value = UpdateState.Idle
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        val apkUrl = info.apkUrl ?: return
        enqueue(
            NewDownloadRequest(
                url = apkUrl,
                suggestedFileName = "4DM-${info.version}.apk",
                mimeType = "application/vnd.android.package-archive",
                conflictPolicy = ConflictPolicy.OVERWRITE,
            ),
        )
        _updateState.value = UpdateState.Idle
    }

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
