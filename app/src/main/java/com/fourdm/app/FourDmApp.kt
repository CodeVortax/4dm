package com.fourdm.app

import android.app.Application
import com.fourdm.app.data.DownloadRepository
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.data.FourDmDatabase
import com.fourdm.app.data.SettingsRepository
import com.fourdm.app.download.DownloadEngine
import com.fourdm.app.download.DownloadService
import com.fourdm.app.download.UpdateChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class FourDmApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FourDmDatabase by lazy { FourDmDatabase.create(this) }
    val repository: DownloadRepository by lazy {
        DownloadRepository(database.downloadDao(), database.downloadPartDao())
    }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val downloadEngine: DownloadEngine by lazy {
        DownloadEngine(this, repository, settingsRepository)
    }
    val updateChecker: UpdateChecker by lazy { UpdateChecker() }

    override fun onCreate() {
        super.onCreate()
        appScope.launch { repository.pauseInterrupted() }
    }

    fun pauseAllDownloads() {
        appScope.launch { repository.pauseInterrupted() }
        downloadEngine.pauseAllActive()
    }

    fun pauseDownload(id: Long) {
        downloadEngine.clearWifiRequeue(id)
        appScope.launch { repository.updateStatus(id, DownloadStatus.PAUSED, null) }
        downloadEngine.cancel(id)
    }

    fun resumeDownload(id: Long) {
        appScope.launch {
            repository.updateStatus(id, DownloadStatus.QUEUED, null)
            DownloadService.start(this@FourDmApp)
        }
    }

    fun deleteDownload(id: Long) {
        downloadEngine.cancel(id)
        appScope.launch {
            val entity = repository.getById(id)
            if (entity != null) {
                runCatching { File(entity.filePath).delete() }
                repository.delete(id)
            }
        }
    }
}
