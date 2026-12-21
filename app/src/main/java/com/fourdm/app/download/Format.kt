package com.fourdm.app.download

import java.util.Locale

object Format {
    private val units = arrayOf("B", "KB", "MB", "GB", "TB")

    fun bytes(value: Long): String {
        if (value < 0L) return "—"
        if (value < 1024L) return "$value B"
        var size = value.toDouble()
        var unitIndex = 0
        while (size >= 1024.0 && unitIndex < units.lastIndex) {
            size /= 1024.0
            unitIndex++
        }
        return String.format(Locale.US, "%.1f %s", size, units[unitIndex])
    }

    fun speed(bytesPerSec: Long): String =
        if (bytesPerSec <= 0L) "—" else "${bytes(bytesPerSec)}/s"

    fun eta(remainingBytes: Long, speedBytesPerSec: Long): String? {
        if (remainingBytes <= 0L || speedBytesPerSec <= 0L) return null
        val totalSeconds = remainingBytes / speedBytesPerSec
        return duration(totalSeconds)
    }

    fun duration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
