package com.fourdm.app.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import com.fourdm.app.data.ConflictPolicy
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadPartEntity
import com.fourdm.app.data.DownloadRepository
import com.fourdm.app.data.DownloadStatus
import com.fourdm.app.data.SettingsRepository
import com.fourdm.app.storage.StorageAccess
import java.net.InetSocketAddress
import java.net.Proxy
import kotlin.coroutines.resume
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Resumable HTTP download engine with optional multi-part transfers.
 *
 * A download is first probed with a one-byte Range request. When the server
 * supports byte ranges, the file is split into up to [MAX_PARTS] segments that
 * download in parallel. Part progress is persisted in Room, so paused or
 * interrupted downloads continue from the last saved offset. Servers without
 * Range support fall back to the original single-stream path.
 */
class DownloadEngine(
    private val context: Context,
    private val repository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val activeCalls = ConcurrentHashMap<Long, MutableSet<Call>>()
    private val wifiRequeue = ConcurrentHashMap.newKeySet<Long>()
    private val wifiRequiredActive = ConcurrentHashMap.newKeySet<Long>()

    fun downloadDirectory(): File = StorageAccess.downloadDirectory(context)

    fun cancel(id: Long) {
        // Mark the coroutine cancelled before unblocking the socket so the engine
        // treats the resulting IOException as a pause, not as a failure.
        activeJobs.remove(id)?.cancel()
        activeCalls.remove(id)?.forEach { call -> call.cancel() }
    }

    /** Called when the user explicitly pauses a download. */
    fun clearWifiRequeue(id: Long) {
        wifiRequeue.remove(id)
    }

    fun pauseAllActive() {
        val ids = activeJobs.keys.toList()
        ids.forEach { id ->
            scope.launch { repository.updateStatus(id, DownloadStatus.PAUSED, null) }
            cancel(id)
        }
    }

    /**
     * Processes queued downloads until the queue is empty. Up to five
     * downloads may run at once, and Wi-Fi-only work waits for a Wi-Fi
     * connection instead of failing.
     */
    suspend fun processQueue(onProgress: suspend (DownloadEntity) -> Unit) {
        val maxConcurrent = settingsRepository.maxConcurrentDownloads.first().coerceIn(1, 5)
        val globalWifiOnly = settingsRepository.wifiOnly.first()
        val globalLimiter = SpeedLimiter(settingsRepository.speedLimitBytesPerSec.first())

        val semaphore = Semaphore(maxConcurrent)
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                pauseWifiRequired()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities,
            ) {
                if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    pauseWifiRequired()
                }
            }
        }
        connectivity?.registerDefaultNetworkCallback(networkCallback)

        try {
            coroutineScope {
                while (true) {
                    semaphore.acquire()
                    val task = repository.nextQueued()
                    if (task == null) {
                        if (wifiRequeue.isNotEmpty()) {
                            semaphore.release()
                            awaitWifi()
                            delay(100)
                            continue
                        }
                        semaphore.release()
                        break
                    }

                    if (globalWifiOnly || task.wifiOnly) {
                        try {
                            awaitWifi()
                        } catch (cancel: CancellationException) {
                            semaphore.release()
                            throw cancel
                        }
                        if (repository.getById(task.id)?.status != DownloadStatus.QUEUED) {
                            semaphore.release()
                            continue
                        }
                    }

                    repository.updateStatus(task.id, DownloadStatus.DOWNLOADING, null)
                    val needsWifi = globalWifiOnly || task.wifiOnly
                    if (needsWifi) wifiRequiredActive.add(task.id)
                    val job = launch(
                        Dispatchers.IO,
                        start = kotlinx.coroutines.CoroutineStart.LAZY,
                    ) {
                        try {
                            if (needsWifi && !isWifiConnected()) {
                                wifiRequeue.add(task.id)
                                repository.updateStatus(task.id, DownloadStatus.QUEUED, null)
                                return@launch
                            }
                            runDownload(task, onProgress, globalLimiter)
                        } finally {
                            wifiRequiredActive.remove(task.id)
                            semaphore.release()
                            activeJobs.remove(task.id)
                        }
                    }
                    activeJobs[task.id] = job
                    job.start()
                }
            }
        } finally {
            connectivity?.let {
                runCatching { it.unregisterNetworkCallback(networkCallback) }
            }
        }
    }

    private fun pauseWifiRequired() {
        if (isWifiConnected()) return
        val ids = wifiRequiredActive.toList()
        ids.forEach { id -> wifiRequeue.add(id) }
        ids.forEach { id -> cancel(id) }
    }

    private fun isWifiConnected(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private suspend fun awaitWifi() {
        if (isWifiConnected()) return
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        suspendCancellableCoroutine { continuation ->
            val callback = object : ConnectivityManager.NetworkCallback() {
                private fun resumeIfWifi(network: Network) {
                    val capabilities = manager.getNetworkCapabilities(network)
                    if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                        runCatching { manager.unregisterNetworkCallback(this) }
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                }

                override fun onAvailable(network: Network) {
                    resumeIfWifi(network)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    capabilities: NetworkCapabilities,
                ) {
                    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        runCatching { manager.unregisterNetworkCallback(this) }
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                }
            }
            manager.registerDefaultNetworkCallback(callback)
            continuation.invokeOnCancellation {
                runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }
    }

    private fun registerCall(downloadId: Long, call: Call) {
        activeCalls
            .computeIfAbsent(downloadId) { ConcurrentHashMap.newKeySet() }
            .add(call)
    }

    private fun unregisterCall(downloadId: Long, call: Call) {
        val calls = activeCalls[downloadId] ?: return
        calls.remove(call)
        if (calls.isEmpty()) activeCalls.remove(downloadId, calls)
    }

    private suspend fun runDownload(
        initial: DownloadEntity,
        onProgress: suspend (DownloadEntity) -> Unit,
        globalLimiter: SpeedLimiter,
    ) {
        val task = prepareTask(initial)
        repository.updateStatus(task.id, DownloadStatus.DOWNLOADING, null)

        val limiter = if (task.speedLimitBytesPerSec > 0L) {
            SpeedLimiter(task.speedLimitBytesPerSec)
        } else {
            globalLimiter
        }
        val partLimit = task.maxParts.takeIf { it > 0 }
            ?: settingsRepository.maxParts.first()
        val proxyHost = settingsRepository.proxyHost.first()
        val proxyPort = settingsRepository.proxyPort.first()
        val taskClient = buildClient(
            if (task.useProxy && proxyHost.isNotBlank()) {
                Proxy(Proxy.Type.HTTP, InetSocketAddress(proxyHost, proxyPort))
            } else {
                null
            },
        )

        val existingParts = repository.getParts(task.id)
        if (existingParts.isNotEmpty()) {
            val total = task.totalBytes.takeIf { it > 0L }
                ?: (existingParts.maxOf { it.endByte } + 1L)
            runMultiPart(
                task = task,
                probe = RangeProbe(true, total, task.etag, task.lastModified),
                onProgress = onProgress,
                limiter = limiter,
                maxParts = partLimit,
                client = taskClient,
                existingParts = existingParts,
            )
            return
        }

        val probe = try {
            probe(task, taskClient)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            RangeProbe(false, task.totalBytes, task.etag, task.lastModified)
        }

        if (probe.rangeSupported && probe.total >= MIN_MULTIPART_BYTES) {
            runMultiPart(task, probe, onProgress, limiter, partLimit, taskClient)
        } else {
            runSingleStream(task, onProgress, limiter, taskClient)
        }
    }

    private suspend fun prepareTask(initial: DownloadEntity): DownloadEntity {
        var task = initial
        val dir = downloadDirectory()
        if (!dir.exists()) dir.mkdirs()

        var file = File(task.filePath)
        if (task.downloadedBytes > 0L &&
            (!file.exists() || file.length() < task.downloadedBytes)
        ) {
            task = task.copy(
                downloadedBytes = 0L,
                totalBytes = -1L,
                etag = null,
                lastModified = null,
                errorMessage = null,
            )
            repository.updateProgress(task.id, 0L, -1L, 0L, null, null)
            repository.deleteParts(task.id)
            file = File(task.filePath)
        }

        if (task.downloadedBytes == 0L) {
            val parentDir = file.parentFile?.takeIf {
                it.exists() || runCatching { it.mkdirs() }.getOrDefault(false)
            } ?: dir
            val target = if (task.conflictPolicy == ConflictPolicy.OVERWRITE) {
                File(parentDir, task.fileName)
            } else {
                uniqueFile(parentDir, task.fileName)
            }
            if (target.absolutePath != task.filePath) {
                task = task.copy(fileName = target.name, filePath = target.absolutePath)
                repository.updateFile(task.id, task.fileName, task.filePath)
            }
        }
        return task
    }

    private data class RangeProbe(
        val rangeSupported: Boolean,
        val total: Long,
        val etag: String?,
        val lastModified: String?,
    )

    private fun probe(task: DownloadEntity, client: OkHttpClient): RangeProbe {
        val call = client.newCall(
            baseRequest(task)
                .header("Range", "bytes=0-0")
                .build(),
        )
        registerCall(task.id, call)
        try {
            call.execute().use { response ->
                val etag = response.header("ETag") ?: task.etag
                val lastModified = response.header("Last-Modified") ?: task.lastModified
                val rangeTotal = parseContentRangeTotal(response.header("Content-Range"))
                return when (response.code) {
                    206 -> RangeProbe(
                        rangeSupported = true,
                        total = rangeTotal
                            ?: response.body?.contentLength()?.takeIf { it > 0L }
                            ?: -1L,
                        etag = etag,
                        lastModified = lastModified,
                    )

                    200 -> RangeProbe(
                        rangeSupported = false,
                        total = response.body?.contentLength()?.takeIf { it >= 0L } ?: -1L,
                        etag = etag,
                        lastModified = lastModified,
                    )

                    416 -> RangeProbe(
                        rangeSupported = true,
                        total = rangeTotal ?: task.totalBytes,
                        etag = etag,
                        lastModified = lastModified,
                    )

                    else -> throw IOException("Server returned HTTP ${response.code}")
                }
            }
        } finally {
            unregisterCall(task.id, call)
        }
    }

    private suspend fun runMultiPart(
        task: DownloadEntity,
        probe: RangeProbe,
        onProgress: suspend (DownloadEntity) -> Unit,
        limiter: SpeedLimiter,
        maxParts: Int,
        client: OkHttpClient,
        existingParts: List<DownloadPartEntity>? = null,
    ) {
        val total = probe.total
        if (total <= 0L) {
            runSingleStream(task, onProgress, limiter, client)
            return
        }

        val etag = probe.etag ?: task.etag
        val lastModified = probe.lastModified ?: task.lastModified
        val file = File(task.filePath)
        file.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }

        val raf = RandomAccessFile(file, "rw")
        val channel = raf.channel

        var parts = existingParts ?: repository.getParts(task.id)
        if (parts.isNotEmpty()) {
            val invalid = parts.maxOf { it.endByte } + 1L != total ||
                parts.any {
                    it.startByte < 0L ||
                        it.endByte < it.startByte ||
                        it.downloadedBytes < 0L
                }
            if (invalid) {
                repository.deleteParts(task.id)
                parts = emptyList()
            }
        }

        if (parts.isEmpty()) {
            if (task.downloadedBytes >= total) {
                raf.setLength(total)
                channel.close()
                raf.close()
                finish(task, total, total, etag, lastModified, onProgress)
                return
            }

            raf.setLength(total)
            val prefix = task.downloadedBytes.coerceIn(0L, total - 1L)
            val created = buildParts(task.id, total, prefix, maxParts)
            val ids = repository.insertParts(created)
            parts = created.mapIndexed { index, part -> part.copy(id = ids[index]) }
        } else if (file.length() < total) {
            raf.setLength(total)
        }

        val aggregate = AtomicLong(parts.sumOf { it.downloadedBytes })
        repository.updateProgress(task.id, aggregate.get(), total, 0L, etag, lastModified)

        val progressJob = scope.launch(Dispatchers.IO) {
            progressLoop(task, aggregate, total, etag, lastModified, onProgress)
        }

        try {
            coroutineScope {
                parts
                    .filter {
                        !it.completed &&
                            it.downloadedBytes < (it.endByte - it.startByte + 1L)
                    }
                    .map { part ->
                        async(Dispatchers.IO) {
                            downloadPart(task, part, total, channel, aggregate, limiter, client)
                        }
                    }
                    .awaitAll()
            }
            progressJob.cancelAndJoin()
            if (aggregate.get() < total) {
                throw IOException("Download incomplete")
            }
            repository.deleteParts(task.id)
            finish(task, total, total, etag, lastModified, onProgress)
        } catch (cancel: CancellationException) {
            progressJob.cancel()
            withContext(NonCancellable) {
                repository.updateProgress(task.id, aggregate.get(), total, 0L, etag, lastModified)
                persistPaused(task.id, aggregate.get(), total, etag, lastModified)
            }
            throw cancel
        } catch (t: Throwable) {
            progressJob.cancel()
            withContext(NonCancellable) {
                val latest = repository.getById(task.id)
                if (latest != null) {
                    val message = t.message?.takeIf { it.isNotBlank() } ?: "Download failed"
                    repository.updateProgress(task.id, aggregate.get(), total, 0L, etag, lastModified)
                    repository.updateStatus(task.id, DownloadStatus.FAILED, message)
                    onProgress(
                        latest.copy(
                            downloadedBytes = aggregate.get(),
                            totalBytes = total,
                            speedBytesPerSec = 0L,
                            status = DownloadStatus.FAILED,
                            errorMessage = message,
                        ),
                    )
                }
            }
        } finally {
            runCatching { channel.close() }
            runCatching { raf.close() }
        }
    }

    private fun buildParts(
        downloadId: Long,
        total: Long,
        prefix: Long,
        maxParts: Int,
    ): List<DownloadPartEntity> {
        val parts = mutableListOf<DownloadPartEntity>()
        if (prefix > 0L) {
            parts.add(
                DownloadPartEntity(
                    downloadId = downloadId,
                    partIndex = 0,
                    startByte = 0L,
                    endByte = prefix - 1L,
                    downloadedBytes = prefix,
                    completed = true,
                ),
            )
        }

        val remaining = total - prefix
        if (remaining <= 0L) return parts

        val reserved = if (prefix > 0L) 1 else 0
        val available = (maxParts.coerceIn(1, 32) - reserved).coerceAtLeast(1)
        val count = min(available, (remaining / MIN_PART_BYTES).toInt().coerceAtLeast(1))
        val chunk = remaining / count
        var start = prefix
        repeat(count) { index ->
            val end = if (index == count - 1) total - 1L else start + chunk - 1L
            parts.add(
                DownloadPartEntity(
                    downloadId = downloadId,
                    partIndex = parts.size,
                    startByte = start,
                    endByte = end,
                ),
            )
            start = end + 1L
        }
        return parts
    }

    private suspend fun downloadPart(
        task: DownloadEntity,
        part: DownloadPartEntity,
        total: Long,
        channel: FileChannel,
        aggregate: AtomicLong,
        limiter: SpeedLimiter,
        client: OkHttpClient,
    ) {
        val length = part.endByte - part.startByte + 1L
        var downloaded = part.downloadedBytes.coerceIn(0L, length)
        var attempt = 0
        var lastPersist = 0L

        while (currentCoroutineContext().isActive) {
            if (downloaded >= length) {
                repository.updatePart(part.id, downloaded, true)
                return
            }

            var call: Call? = null
            var completion: DisposableHandle? = null
            try {
                val requestStart = part.startByte + downloaded
                val builder = baseRequest(task)
                    .header("Range", "bytes=$requestStart-${part.endByte}")
                val validator = task.etag ?: task.lastModified
                if (!validator.isNullOrBlank()) {
                    builder.header("If-Range", validator)
                }

                val newCall = client.newCall(builder.build())
                call = newCall
                registerCall(task.id, newCall)
                completion = currentCoroutineContext()[Job]?.invokeOnCompletion {
                    newCall.cancel()
                }

                newCall.execute().use { response ->
                    val code = response.code
                    if (code == 416 && downloaded >= length) {
                        repository.updatePart(part.id, downloaded, true)
                        return
                    }
                    if (code != 206) {
                        throw IOException("Server returned HTTP $code for part ${part.partIndex + 1}")
                    }

                    val rangeStart = parseContentRangeStart(response.header("Content-Range"))
                    if (rangeStart != null && rangeStart != requestStart) {
                        throw IOException("Server returned an unexpected byte range")
                    }
                    val rangeTotal = parseContentRangeTotal(response.header("Content-Range"))
                    if (rangeTotal != null && rangeTotal != total) {
                        throw IOException("The file changed on the server")
                    }

                    val body = response.body ?: throw IOException("Empty response body")
                    val input = body.byteStream()
                    val buffer = ByteArray(BUFFER_SIZE)
                    var position = requestStart

                    while (currentCoroutineContext().isActive && downloaded < length) {
                        val requested = min(buffer.size.toLong(), length - downloaded).toInt()
                        val read = input.read(buffer, 0, requested)
                        if (read == -1) break
                        writeFully(channel, ByteBuffer.wrap(buffer, 0, read), position)
                        position += read
                        downloaded += read
                        aggregate.addAndGet(read.toLong())
                        limiter.acquire(read)

                        val now = System.currentTimeMillis()
                        if (now - lastPersist >= PERSIST_INTERVAL_MS) {
                            lastPersist = now
                            repository.updatePart(part.id, downloaded, false)
                        }
                    }

                    if (!currentCoroutineContext().isActive) {
                        withContext(NonCancellable) {
                            repository.updatePart(part.id, downloaded, false)
                        }
                        throw CancellationException()
                    }
                    if (downloaded < length) {
                        throw IOException("Connection closed early")
                    }
                    repository.updatePart(part.id, downloaded, true)
                    return
                }
            } catch (cancel: CancellationException) {
                withContext(NonCancellable) {
                    repository.updatePart(part.id, downloaded, false)
                }
                throw cancel
            } catch (t: Throwable) {
                if (!currentCoroutineContext().isActive) {
                    withContext(NonCancellable) {
                        repository.updatePart(part.id, downloaded, false)
                    }
                    throw CancellationException()
                }
                attempt++
                if (!task.retryEnabled || attempt >= MAX_PART_RETRIES) {
                    throw IOException(
                        "Part ${part.partIndex + 1} failed: ${t.message ?: "network error"}",
                        t,
                    )
                }
                delay(RETRY_BASE_MS * (1L shl (attempt - 1)).coerceAtMost(16_000L))
            } finally {
                completion?.dispose()
                call?.let { unregisterCall(task.id, it) }
            }
        }
        throw CancellationException()
    }

    private suspend fun progressLoop(
        task: DownloadEntity,
        aggregate: AtomicLong,
        total: Long,
        etag: String?,
        lastModified: String?,
        onProgress: suspend (DownloadEntity) -> Unit,
    ) {
        var lastTime = System.currentTimeMillis()
        var lastBytes = aggregate.get()
        var lastNotify = 0L

        while (currentCoroutineContext().isActive) {
            delay(PERSIST_INTERVAL_MS)
            val now = System.currentTimeMillis()
            val bytes = aggregate.get()
            val elapsed = (now - lastTime).coerceAtLeast(1L)
            val speed = ((bytes - lastBytes).coerceAtLeast(0L) * 1000L) / elapsed
            lastTime = now
            lastBytes = bytes

            repository.updateProgress(task.id, bytes, total, speed, etag, lastModified)
            if (now - lastNotify >= NOTIFY_INTERVAL_MS) {
                lastNotify = now
                onProgress(
                    task.copy(
                        downloadedBytes = bytes,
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

    private suspend fun runSingleStream(
        task: DownloadEntity,
        onProgress: suspend (DownloadEntity) -> Unit,
        limiter: SpeedLimiter,
        client: OkHttpClient,
        attempt: Int = 0,
    ) {
        var raf: RandomAccessFile? = null
        var call: Call? = null
        var downloaded = task.downloadedBytes
        var total = task.totalBytes
        var etag = task.etag
        var lastModified = task.lastModified
        var speed = 0L

        try {
            val file = File(task.filePath)
            if (total > 0L && downloaded >= total) {
                finish(task, downloaded, total, etag, lastModified, onProgress)
                return
            }

            val requestBuilder = baseRequest(task)
            if (downloaded > 0L) {
                requestBuilder.header("Range", "bytes=$downloaded-")
                val validator = etag ?: lastModified
                if (!validator.isNullOrBlank()) {
                    requestBuilder.header("If-Range", validator)
                }
            }

            val activeCall = client.newCall(requestBuilder.build())
            call = activeCall
            registerCall(task.id, activeCall)
            val response = activeCall.execute()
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
                    limiter.acquire(read)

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
            raf = null
            val cancelled = !currentCoroutineContext().isActive
            if (!cancelled &&
                t is IOException &&
                task.retryEnabled &&
                attempt < MAX_PART_RETRIES - 1
            ) {
                withContext(NonCancellable) {
                    repository.updateProgress(
                        id = task.id,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        speed = 0L,
                        etag = etag,
                        lastModified = lastModified,
                    )
                }
                try {
                    delay(RETRY_BASE_MS * (1L shl attempt).coerceAtMost(16_000L))
                } catch (cancel: CancellationException) {
                    withContext(NonCancellable) {
                        persistPaused(task.id, downloaded, total, etag, lastModified)
                    }
                    throw cancel
                }
                runSingleStream(
                    task = task.copy(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        etag = etag,
                        lastModified = lastModified,
                    ),
                    onProgress = onProgress,
                    limiter = limiter,
                    client = client,
                    attempt = attempt + 1,
                )
                return
            }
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
            runCatching { raf?.close() }
            call?.let { unregisterCall(task.id, it) }
        }
    }

    private fun buildClient(proxyConfig: Proxy?): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .apply {
                if (proxyConfig != null) proxy(proxyConfig)
            }
            .build()

    private fun baseRequest(task: DownloadEntity): Request.Builder {
        val builder = Request.Builder()
            .url(task.url)
            .header(
                "User-Agent",
                task.userAgent?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT,
            )
        if (!task.cookie.isNullOrBlank()) {
            builder.header("Cookie", task.cookie)
        }
        if (!task.referer.isNullOrBlank()) {
            builder.header("Referer", task.referer)
        }
        return builder
    }

    private fun writeFully(channel: FileChannel, buffer: ByteBuffer, position: Long) {
        var offset = position
        while (buffer.hasRemaining()) {
            val written = channel.write(buffer, offset)
            if (written <= 0) throw IOException("Could not write to the download file")
            offset += written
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
        if (wifiRequeue.remove(id)) {
            repository.updateStatus(id, DownloadStatus.QUEUED, null)
        } else if (latest.status != DownloadStatus.QUEUED) {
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
        private const val MIN_PART_BYTES = 1024L * 1024L
        private const val MIN_MULTIPART_BYTES = 2L * 1024L * 1024L
        private const val MAX_PART_RETRIES = 5
        private const val RETRY_BASE_MS = 1000L

        private val CONTENT_RANGE_TOTAL = Regex("bytes\\s+\\d+-\\d+/(\\d+)")
        private val CONTENT_RANGE_UNSATISFIED = Regex("bytes\\s+\\*/(\\d+)")
        private val CONTENT_RANGE_START = Regex("bytes\\s+(\\d+)-")
        private val CONTENT_DISPOSITION_FILENAME =
            Regex("(?i)filename\\*?=(?:\"([^\"]+)\"|([^;]+))")
        private const val INVALID_FILE_CHARS = "\\/:*?\"<>|"

        fun parseContentRangeTotal(header: String?): Long? {
            if (header == null) return null
            val match = CONTENT_RANGE_TOTAL.find(header)
                ?: CONTENT_RANGE_UNSATISFIED.find(header)
                ?: return null
            return match.groupValues[1].toLongOrNull()
        }

        fun parseContentRangeStart(header: String?): Long? {
            if (header == null) return null
            return CONTENT_RANGE_START.find(header)?.groupValues?.get(1)?.toLongOrNull()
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
