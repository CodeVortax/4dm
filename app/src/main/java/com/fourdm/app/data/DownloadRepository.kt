package com.fourdm.app.data

import kotlinx.coroutines.flow.Flow

class DownloadRepository(
    private val dao: DownloadDao,
    private val partDao: DownloadPartDao,
) {
    fun observeAll(): Flow<List<DownloadEntity>> = dao.observeAll()

    suspend fun getById(id: Long): DownloadEntity? = dao.getById(id)

    suspend fun insert(entity: DownloadEntity): Long = dao.insert(entity)

    suspend fun nextQueued(): DownloadEntity? = dao.nextQueued(DownloadStatus.QUEUED)

    suspend fun updateStatus(id: Long, status: DownloadStatus, error: String? = null) {
        dao.updateStatus(id, status, error, System.currentTimeMillis())
    }

    suspend fun updateProgress(
        id: Long,
        downloadedBytes: Long,
        totalBytes: Long,
        speed: Long,
        etag: String?,
        lastModified: String?,
    ) {
        dao.updateProgress(
            id = id,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            speed = speed,
            etag = etag,
            lastModified = lastModified,
            now = System.currentTimeMillis(),
        )
    }

    suspend fun pauseInterrupted() {
        dao.pauseInterrupted(System.currentTimeMillis())
    }

    suspend fun updateFile(id: Long, fileName: String, filePath: String) {
        dao.updateFile(id, fileName, filePath)
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun getParts(downloadId: Long): List<DownloadPartEntity> =
        partDao.getForDownload(downloadId)

    suspend fun insertParts(parts: List<DownloadPartEntity>): List<Long> =
        partDao.insertAll(parts)

    suspend fun updatePart(id: Long, downloadedBytes: Long, completed: Boolean) {
        partDao.updateProgress(id, downloadedBytes, completed)
    }

    suspend fun deleteParts(downloadId: Long) {
        partDao.deleteForDownload(downloadId)
    }
}
