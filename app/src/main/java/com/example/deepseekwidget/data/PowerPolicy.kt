package com.example.deepseekwidget.data

import kotlin.math.max

/**
 * 功耗与网络唤醒节流策略（纯 Kotlin 可单测）
 */
object PowerPolicy {
    const val AUTO_UPDATE_COOLDOWN_MS = 24L * 60L * 60L * 1000L
    const val BROADCAST_BURST_DEBOUNCE_MS = 15_000L
    const val MIN_PERIODIC_RETRY_BACKOFF_MINUTES = 15L

    fun computePeriodicFlexMinutes(intervalMinutes: Long): Long {
        val valid = intervalMinutes.coerceAtLeast(15L)
        return (valid / 3L).coerceIn(5L, 30L)
    }

    fun shouldRunAutoUpdateCheck(
        enabled: Boolean,
        nowMs: Long,
        lastCheckedMs: Long,
    ): Boolean {
        if (!enabled) return false
        if (lastCheckedMs <= 0L) return true
        return (nowMs - lastCheckedMs) >= AUTO_UPDATE_COOLDOWN_MS
    }

    fun shouldTriggerBroadcastSync(
        isConfigured: Boolean,
        syncIntervalMinutes: Long,
        hasCachedData: Boolean,
        isPowerSaveMode: Boolean,
        nowMs: Long,
        lastBroadcastAtMs: Long,
        lastSyncAtMs: Long,
    ): Boolean {
        if (!isConfigured || syncIntervalMinutes <= 0L) return false
        if (isPowerSaveMode) return false
        if (lastBroadcastAtMs > 0L && (nowMs - lastBroadcastAtMs) < BROADCAST_BURST_DEBOUNCE_MS) {
            return false
        }
        if (!hasCachedData) return true
        val minBroadcastIntervalMs = max(syncIntervalMinutes * 60_000L / 2L, 120_000L)
        return lastSyncAtMs <= 0L || (nowMs - lastSyncAtMs) >= minBroadcastIntervalMs
    }
}
