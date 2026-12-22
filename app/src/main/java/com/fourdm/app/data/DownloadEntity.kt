package com.fourdm.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    FINISHED,
    FAILED,
}

enum class ConflictPolicy {
    RENAME,
    OVERWRITE,
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val url: String,
    val fileName: String,
    val filePath: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val speedBytesPerSec: Long = 0L,
    val etag: String? = null,
    val lastModified: String? = null,
    val cookie: String? = null,
    val userAgent: String? = null,
    val referer: String? = null,
    val mimeType: String? = null,
    @ColumnInfo(defaultValue = "RENAME")
    val conflictPolicy: ConflictPolicy = ConflictPolicy.RENAME,
    @ColumnInfo(defaultValue = "0")
    val wifiOnly: Boolean = false,
    @ColumnInfo(defaultValue = "1")
    val retryEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val useProxy: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val maxParts: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val speedLimitBytesPerSec: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
