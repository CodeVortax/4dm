package com.fourdm.app.download

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A small shared token window used by every connection of a download. */
internal class SpeedLimiter(private val bytesPerSecond: Long) {
    private val mutex = Mutex()
    private var windowStart = System.currentTimeMillis()
    private var consumed = 0L

    suspend fun acquire(bytes: Int) {
        if (bytesPerSecond <= 0L || bytes <= 0) return
        mutex.withLock {
            val now = System.currentTimeMillis()
            if (now - windowStart >= WINDOW_MS) {
                windowStart = now
                consumed = 0L
            }
            consumed += bytes
            val allowance = (bytesPerSecond * WINDOW_MS / 1000L).coerceAtLeast(1L)
            if (consumed > allowance) {
                val wait = (WINDOW_MS - (now - windowStart)).coerceAtLeast(1L)
                delay(wait)
                windowStart = System.currentTimeMillis()
                consumed = 0L
            }
        }
    }

    private companion object {
        const val WINDOW_MS = 200L
    }
}
