package com.fourdm.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.TypeConverter
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter
    fun fromStatus(status: DownloadStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): DownloadStatus = DownloadStatus.valueOf(value)

    @TypeConverter
    fun fromConflictPolicy(policy: ConflictPolicy): String = policy.name

    @TypeConverter
    fun toConflictPolicy(value: String): ConflictPolicy =
        runCatching { ConflictPolicy.valueOf(value) }.getOrDefault(ConflictPolicy.RENAME)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = :status ORDER BY createdAt ASC LIMIT 1")
    suspend fun nextQueued(status: DownloadStatus): DownloadEntity?

    @Insert
    suspend fun insert(entity: DownloadEntity): Long

    @Query(
        "UPDATE downloads SET status = :status, errorMessage = :error, speedBytesPerSec = 0, " +
            "updatedAt = :now WHERE id = :id"
    )
    suspend fun updateStatus(id: Long, status: DownloadStatus, error: String?, now: Long)

    @Query(
        "UPDATE downloads SET downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, " +
            "speedBytesPerSec = :speed, etag = :etag, lastModified = :lastModified, updatedAt = :now " +
            "WHERE id = :id"
    )
    suspend fun updateProgress(
        id: Long,
        downloadedBytes: Long,
        totalBytes: Long,
        speed: Long,
        etag: String?,
        lastModified: String?,
        now: Long,
    )

    @Query(
        "UPDATE downloads SET status = 'PAUSED', speedBytesPerSec = 0, updatedAt = :now " +
            "WHERE status IN ('DOWNLOADING', 'QUEUED')"
    )
    suspend fun pauseInterrupted(now: Long)

    @Query("UPDATE downloads SET fileName = :fileName, filePath = :filePath WHERE id = :id")
    suspend fun updateFile(id: Long, fileName: String, filePath: String)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)
}
