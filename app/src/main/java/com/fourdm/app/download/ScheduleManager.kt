package com.fourdm.app.download

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ScheduleManager {
    const val ACTION_START = "com.fourdm.app.schedule.START"
    const val ACTION_STOP = "com.fourdm.app.schedule.STOP"

    private const val REQUEST_START = 4101
    private const val REQUEST_STOP = 4102

    fun schedule(
        context: Context,
        enabled: Boolean,
        start: String,
        stop: String,
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        cancel(context, ACTION_START, REQUEST_START)
        cancel(context, ACTION_STOP, REQUEST_STOP)
        if (!enabled) return

        scheduleDaily(alarmManager, context, ACTION_START, start, REQUEST_START)
        scheduleDaily(alarmManager, context, ACTION_STOP, stop, REQUEST_STOP)
    }

    private fun scheduleDaily(
        alarmManager: AlarmManager,
        context: Context,
        action: String,
        time: String,
        requestCode: Int,
    ) {
        val trigger = nextTrigger(time) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ScheduleReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                trigger,
                AlarmManager.INTERVAL_DAY,
                pending,
            )
        }
    }

    private fun cancel(context: Context, action: String, requestCode: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ScheduleReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching { alarmManager.cancel(pending) }
    }

    fun nextTrigger(time: String): Long? {
        val parts = time.split(':')
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }
}
