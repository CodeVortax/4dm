package com.fourdm.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface DownloadPartDao {
    @Query("SELECT * FROM download_parts WHERE downloadId = :downloadId ORDER BY partIndex ASC")
    suspend fun getForDownload(downloadId: Long): List<DownloadPartEntity>

    @Insert
    suspend fun insertAll(parts: List<DownloadPartEntity>): List<Long>

    @Query(
        "UPDATE download_parts SET downloadedBytes = :downloadedBytes, completed = :completed " +
            "WHERE id = :id"
    )
    suspend fun updateProgress(id: Long, downloadedBytes: Long, completed: Boolean)

    @Query("DELETE FROM download_parts WHERE downloadId = :downloadId")
    suspend fun deleteForDownload(downloadId: Long)
}
