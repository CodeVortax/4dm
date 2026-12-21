package com.fourdm.app.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.fourdm.app.FourDmApp
import com.fourdm.app.MainActivity
import com.fourdm.app.R
import com.fourdm.app.data.DownloadEntity
import com.fourdm.app.data.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var worker: Job? = null
    private lateinit var engine: DownloadEngine
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        engine = (application as FourDmApp).downloadEngine
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PAUSE) {
            val id = intent.getLongExtra(EXTRA_ID, -1L)
            if (id > 0L) {
                (application as FourDmApp).pauseDownload(id)
            }
            return START_NOT_STICKY
        }

        startForegroundCompat(buildPreparingNotification())

        if (worker?.isActive != true) {
            worker = serviceScope.launch {
                try {
                    engine.processQueue(onProgress = { entity -> updateNotification(entity) })
                } finally {
                    withContext(NonCancellable) {
                        ServiceCompat.stopForeground(
                            this@DownloadService,
                            ServiceCompat.STOP_FOREGROUND_REMOVE,
                        )
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        worker?.cancel()
        engine.pauseAllActive()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildPreparingNotification(): android.app.Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Preparing download…")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent())
            .build()

    private fun updateNotification(entity: DownloadEntity) {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(entity.fileName)
            .setContentIntent(contentIntent())
            .setOnlyAlertOnce(true)

        when (entity.status) {
            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                val knownTotal = entity.totalBytes > 0L
                val percent = if (knownTotal) {
                    ((entity.downloadedBytes * 100L) / entity.totalBytes).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                val text = buildString {
                    if (knownTotal) append("$percent% • ")
                    append(Format.bytes(entity.downloadedBytes))
                    if (knownTotal) append(" / ${Format.bytes(entity.totalBytes)}")
                    if (entity.speedBytesPerSec > 0L) {
                        append(" • ${Format.speed(entity.speedBytesPerSec)}")
                    }
                }
                builder.setContentText(text)
                    .setProgress(100, percent, !knownTotal)
                    .setOngoing(true)
                    .setSilent(true)

                if (entity.status == DownloadStatus.DOWNLOADING) {
                    val pauseIntent = Intent(this, DownloadService::class.java).apply {
                        action = ACTION_PAUSE
                        putExtra(EXTRA_ID, entity.id)
                    }
                    val pausePending = PendingIntent.getService(
                        this,
                        entity.id.toInt(),
                        pauseIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    builder.addAction(
                        R.drawable.ic_stat_download,
                        "Pause",
                        pausePending,
                    )
                }
            }

            DownloadStatus.FINISHED -> {
                builder.setContentText("Download complete")
                    .setOngoing(false)
                    .setAutoCancel(true)
            }

            DownloadStatus.PAUSED -> {
                builder.setContentText("Paused")
                    .setOngoing(false)
                    .setAutoCancel(true)
            }

            DownloadStatus.FAILED -> {
                builder.setContentText(entity.errorMessage ?: "Download failed")
                    .setOngoing(false)
                    .setAutoCancel(true)
            }
        }

        val notification = builder.build()
        if (entity.status == DownloadStatus.DOWNLOADING || entity.status == DownloadStatus.QUEUED) {
            startForegroundCompat(notification)
        } else {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_PAUSE = "com.fourdm.app.action.PAUSE"
        private const val EXTRA_ID = "download_id"

        fun start(context: Context) {
            val intent = Intent(context, DownloadService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
