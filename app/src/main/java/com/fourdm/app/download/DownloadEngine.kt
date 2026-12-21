package com.fourdm.app.download

import android.content.Context
import android.net.Uri
import com.fourdm.app.data.ConflictPolicy
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadRepository
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.storage.StorageAccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Minimal resumable HTTP download engine.
 *
 * Downloads are processed one at a time (FIFO). Each download uses a single HTTP
 * stream with Range/If-Range resume support. Progress is persisted to Room so an
 * interrupted download can continue after the app is closed.
 */
class DownloadEngine(
    private val context: Context,
    private val repository: DownloadRepository,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val activeCalls = ConcurrentHashMap<Long, Call>()

    fun downloadDirectory(): File = StorageAccess.downloadDirectory(context)

    fun cancel(id: Long) {
        // Mark the coroutine cancelled before unblocking the socket so the engine
        // treats the resulting IOException as a pause, not as a failure.
        activeJobs.remove(id)?.cancel()
        activeCalls.remove(id)?.cancel()
    }

    fun pauseAllActive() {
        val ids = activeJobs.keys.toList()
        ids.forEach { id ->
            scope.launch { repository.updateStatus(id, DownloadStatus.PAUSED, null) }
            cancel(id)
        }
    }

    /**
     * Processes queued downloads until the queue is empty.
     * Should be called from a single service worker.
     */
    suspend fun processQueue(onProgress: suspend (DownloadEntity) -> Unit) {
        while (true) {
            val task = repository.nextQueued() ?: return
            val job = scope.launch(Dispatchers.IO) {
                runDownload(task, onProgress)
            }
            activeJobs[task.id] = job
            try {
                job.join()
            } finally {
                activeJobs.remove(task.id)
            }
        }
    }

    private suspend fun runDownload(
        initial: DownloadEntity,
        onProgress: suspend (DownloadEntity) -> Unit,
    ) {
        var task = initial
        var raf: RandomAccessFile? = null
        var downloaded = task.downloadedBytes
        var total = task.totalBytes
        var etag = task.etag
        var lastModified = task.lastModified
        var speed = 0L

        try {
            val dir = downloadDirectory()
            if (!dir.exists()) dir.mkdirs()

            var file = File(task.filePath)
            if (downloaded > 0L && !file.exists()) {
                downloaded = 0L
                total = -1L
            }
            if (downloaded == 0L) {
                val parentDir = file.parentFile?.takeIf {
                    it.exists() || runCatching { it.mkdirs() }.getOrDefault(false)
                } ?: dir
                file = if (task.conflictPolicy == ConflictPolicy.OVERWRITE) {
                    File(parentDir, task.fileName)
                } else {
                    uniqueFile(parentDir, task.fileName)
                }
                if (file.absolutePath != task.filePath) {
                    task = task.copy(fileName = file.name, filePath = file.absolutePath)
                    repository.updateFile(task.id, task.fileName, task.filePath)
                }
            }

            repository.updateStatus(task.id, DownloadStatus.DOWNLOADING, null)

            val requestBuilder = Request.Builder()
                .url(task.url)
                .header(
                    "User-Agent",
                    task.userAgent?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT,
                )
            if (!task.cookie.isNullOrBlank()) {
                requestBuilder.header("Cookie", task.cookie)
            }
            if (!task.referer.isNullOrBlank()) {
                requestBuilder.header("Referer", task.referer)
            }
            if (downloaded > 0L) {
                requestBuilder.header("Range", "bytes=$downloaded-")
                val validator = etag ?: lastModified
                if (!validator.isNullOrBlank()) {
                    requestBuilder.header("If-Range", validator)
                }
            }

            val call = client.newCall(requestBuilder.build())
            activeCalls[task.id] = call
            val response = call.execute()
            response.use { resp ->
                if (!resp.isSuccessful) {
                    if (resp.code == 416 && downloaded > 0L && total > 0L && downloaded >= total) {
                        finish(task, downloaded, total, etag, lastModified, onProgress)
                        return
                    }
                    throw IOException("Server returned HTTP ${resp.code}")
                }

                val body = resp.body ?: throw IOException("Empty response body")
                val newEtag = resp.header("ETag")
                val newLastModified = resp.header("Last-Modified")

                if (resp.code == 206 && downloaded > 0L) {
                    parseContentRangeTotal(resp.header("Content-Range"))?.let { total = it }
                    etag = newEtag ?: etag
                    lastModified = newLastModified ?: lastModified
                } else {
                    downloaded = 0L
                    total = body.contentLength().takeIf { it >= 0L } ?: -1L
                    etag = newEtag
                    lastModified = newLastModified
                }

                val output = RandomAccessFile(file, "rw")
                raf = output
                if (downloaded == 0L) {
                    output.setLength(0L)
                } else {
                    output.setLength(downloaded)
                }
                output.seek(downloaded)

                val buffer = ByteArray(BUFFER_SIZE)
                val input = body.byteStream()
                var lastPersist = 0L
                var lastNotify = 0L
                var lastSampleTime = System.currentTimeMillis()
                var lastSampleBytes = downloaded

                while (currentCoroutineContext().isActive) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    downloaded += read

                    val now = System.currentTimeMillis()
                    if (now - lastSampleTime >= SAMPLE_INTERVAL_MS) {
                        val deltaBytes = downloaded - lastSampleBytes
                        val deltaTime = (now - lastSampleTime).coerceAtLeast(1L)
                        speed = deltaBytes * 1000L / deltaTime
                        lastSampleTime = now
                        lastSampleBytes = downloaded
                    }

                    if (now - lastPersist >= PERSIST_INTERVAL_MS) {
                        lastPersist = now
                        repository.updateProgress(
                            id = task.id,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            speed = speed,
                            etag = etag,
                            lastModified = lastModified,
                        )
                        if (now - lastNotify >= NOTIFY_INTERVAL_MS) {
                            lastNotify = now
                            onProgress(
                                task.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = total,
                                    speedBytesPerSec = speed,
                                    status = DownloadStatus.DOWNLOADING,
                                    etag = etag,
                                    lastModified = lastModified,
                                ),
                            )
                        }
                    }
                }

                if (!currentCoroutineContext().isActive) {
                    persistPaused(task.id, downloaded, total, etag, lastModified)
                    return
                }

                output.close()
                raf = null

                if (total > 0L && downloaded < total) {
                    throw IOException("Connection closed early ($downloaded of $total bytes)")
                }

                finish(task, downloaded, total, etag, lastModified, onProgress)
            }
        } catch (cancel: CancellationException) {
            withContext(NonCancellable) {
                runCatching { raf?.close() }
                persistPaused(task.id, downloaded, total, etag, lastModified)
            }
            throw cancel
        } catch (t: Throwable) {
            runCatching { raf?.close() }
            val cancelled = !currentCoroutineContext().isActive
            withContext(NonCancellable) {
                if (cancelled) {
                    persistPaused(task.id, downloaded, total, etag, lastModified)
                } else {
                    val latest = repository.getById(task.id)
                    if (latest != null) {
                        val message = t.message?.takeIf { it.isNotBlank() } ?: "Download failed"
                        repository.updateProgress(
                            id = task.id,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            speed = 0L,
                            etag = etag,
                            lastModified = lastModified,
                        )
                        repository.updateStatus(task.id, DownloadStatus.FAILED, message)
                        onProgress(
                            latest.copy(
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                speedBytesPerSec = 0L,
                                status = DownloadStatus.FAILED,
                                errorMessage = message,
                            ),
                        )
                    }
                }
            }
        } finally {
            activeCalls.remove(task.id)
            runCatching { raf?.close() }
        }
    }

    private suspend fun persistPaused(
        id: Long,
        downloaded: Long,
        total: Long,
        etag: String?,
        lastModified: String?,
    ) {
        val latest = repository.getById(id) ?: return
        repository.updateProgress(
            id = id,
            downloadedBytes = downloaded,
            totalBytes = total,
            speed = 0L,
            etag = etag,
            lastModified = lastModified,
        )
        if (latest.status != DownloadStatus.QUEUED) {
            repository.updateStatus(id, DownloadStatus.PAUSED, null)
        }
    }

    private suspend fun finish(
        task: DownloadEntity,
        downloaded: Long,
        total: Long,
        etag: String?,
        lastModified: String?,
        onProgress: suspend (DownloadEntity) -> Unit,
    ) {
        repository.updateProgress(
            id = task.id,
            downloadedBytes = downloaded,
            totalBytes = total,
            speed = 0L,
            etag = etag,
            lastModified = lastModified,
        )
        repository.updateStatus(task.id, DownloadStatus.FINISHED, null)
        onProgress(
            task.copy(
                downloadedBytes = downloaded,
                totalBytes = total,
                speedBytesPerSec = 0L,
                status = DownloadStatus.FINISHED,
                errorMessage = null,
                etag = etag,
                lastModified = lastModified,
            ),
        )
    }

    companion object {
        const val DEFAULT_USER_AGENT = "4DM/0.1.0 (Android)"

        private const val BUFFER_SIZE = 64 * 1024
        private const val SAMPLE_INTERVAL_MS = 500L
        private const val PERSIST_INTERVAL_MS = 500L
        private const val NOTIFY_INTERVAL_MS = 800L

        private val CONTENT_RANGE_TOTAL = Regex("bytes\\s+\\d+-\\d+/(\\d+)")
        private val CONTENT_DISPOSITION_FILENAME =
            Regex("(?i)filename\\*?=(?:\"([^\"]+)\"|([^;]+))")
        private const val INVALID_FILE_CHARS = "\\/:*?\"<>|"

        fun parseContentRangeTotal(header: String?): Long? {
            if (header == null) return null
            val match = CONTENT_RANGE_TOTAL.find(header) ?: return null
            return match.groupValues[1].toLongOrNull()
        }

        fun sanitizeFileName(raw: String): String {
            val decoded = runCatching { Uri.decode(raw) }.getOrDefault(raw)
            val base = decoded.substringAfterLast('/').substringAfterLast('\\').trim()
            val cleaned = buildString {
                for (char in base) {
                    when {
                        char.code < 32 || char in INVALID_FILE_CHARS -> append('_')
                        else -> append(char)
                    }
                }
            }.trim('.', ' ').take(180)
            return cleaned.ifBlank { "download.bin" }
        }

        fun fileNameFromUrl(url: String): String {
            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return "download.bin"
            val candidate = uri.lastPathSegment
                ?.substringBefore('?')
                ?.takeIf { it.isNotBlank() }
                ?: "download.bin"
            return sanitizeFileName(candidate)
        }

        fun fileNameFromContentDisposition(header: String?): String? {
            if (header.isNullOrBlank()) return null
            val match = CONTENT_DISPOSITION_FILENAME.find(header) ?: return null
            val raw = match.groupValues[1].ifBlank { match.groupValues[2] }.trim().trim('"')
            val withoutPrefix = raw.substringAfter("''", raw)
            return sanitizeFileName(withoutPrefix.ifBlank { raw })
        }

        fun uniqueFile(dir: File, name: String): File {
            var candidate = File(dir, name)
            if (!candidate.exists()) return candidate

            val dot = name.lastIndexOf('.')
            val base = if (dot > 0) name.substring(0, dot) else name
            val extension = if (dot > 0) name.substring(dot) else ""
            var index = 1
            while (candidate.exists() && index < 10_000) {
                candidate = File(dir, "$base ($index)$extension")
                index++
            }
            return candidate
        }
    }
}
