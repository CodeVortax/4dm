package com.fourdm.app.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fourdm.app.FourDmApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ScheduleManager.ACTION_START -> {
                runCatching { DownloadService.start(context) }
            }

            ScheduleManager.ACTION_STOP -> {
                (context.applicationContext as? FourDmApp)?.pauseAllDownloads()
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as? FourDmApp ?: return@launch
                        val settings = app.settingsRepository
                        ScheduleManager.schedule(
                            context = context,
                            enabled = settings.scheduleEnabled.first(),
                            start = settings.scheduleStart.first(),
                            stop = settings.scheduleStop.first(),
                        )
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
