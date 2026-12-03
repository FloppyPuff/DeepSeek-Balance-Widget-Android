package com.example.deepseekwidget

import com.example.deepseekwidget.data.PowerPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerPolicyTest {

    @Test
    fun `auto update check respects 24 hour cooldown and enabled flag`() {
        val t0 = 1_700_000_000_000L
        assertFalse(PowerPolicy.shouldRunAutoUpdateCheck(enabled = false, nowMs = t0, lastCheckedMs = 0L))
        assertTrue(PowerPolicy.shouldRunAutoUpdateCheck(enabled = true, nowMs = t0, lastCheckedMs = 0L))
        assertFalse(
            PowerPolicy.shouldRunAutoUpdateCheck(
                enabled = true,
                nowMs = t0 + PowerPolicy.AUTO_UPDATE_COOLDOWN_MS - 1L,
                lastCheckedMs = t0,
            ),
        )
        assertTrue(
            PowerPolicy.shouldRunAutoUpdateCheck(
                enabled = true,
                nowMs = t0 + PowerPolicy.AUTO_UPDATE_COOLDOWN_MS,
                lastCheckedMs = t0,
            ),
        )
    }

    @Test
    fun `periodic flex window scales reasonably and stays bounded`() {
        assertEquals(5L, PowerPolicy.computePeriodicFlexMinutes(15L))
        assertEquals(10L, PowerPolicy.computePeriodicFlexMinutes(30L))
        assertEquals(20L, PowerPolicy.computePeriodicFlexMinutes(60L))
        assertEquals(30L, PowerPolicy.computePeriodicFlexMinutes(120L))
    }

    @Test
    fun `broadcast widget sync skips manual, power save, burst, and fresh cache`() {
        val now = 1_700_000_000_000L
        // Manual interval (0) never triggers background broadcast sync
        assertFalse(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 0L,
                hasCachedData = false,
                isPowerSaveMode = false,
                nowMs = now,
                lastBroadcastAtMs = 0L,
                lastSyncAtMs = 0L,
            ),
        )
        // Battery saver pauses automatic broadcast sync
        assertFalse(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 60L,
                hasCachedData = false,
                isPowerSaveMode = true,
                nowMs = now,
                lastBroadcastAtMs = 0L,
                lastSyncAtMs = 0L,
            ),
        )
        // Burst broadcasts (e.g. onEnabled + onUpdate back-to-back) are deduped
        assertFalse(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 60L,
                hasCachedData = false,
                isPowerSaveMode = false,
                nowMs = now,
                lastBroadcastAtMs = now - 3_000L,
                lastSyncAtMs = 0L,
            ),
        )
        // Initial empty widget triggers immediately
        assertTrue(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 60L,
                hasCachedData = false,
                isPowerSaveMode = false,
                nowMs = now,
                lastBroadcastAtMs = 0L,
                lastSyncAtMs = 0L,
            ),
        )
        // Fresh cache within half-interval (e.g. synced 5 min ago for 60 min interval) skips
        assertFalse(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 60L,
                hasCachedData = true,
                isPowerSaveMode = false,
                nowMs = now,
                lastBroadcastAtMs = 0L,
                lastSyncAtMs = now - 5 * 60_000L,
            ),
        )
        // Stale cache >= half-interval (30 min for 60 min interval) allows sync
        assertTrue(
            PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = true,
                syncIntervalMinutes = 60L,
                hasCachedData = true,
                isPowerSaveMode = false,
                nowMs = now,
                lastBroadcastAtMs = 0L,
                lastSyncAtMs = now - 31 * 60_000L,
            ),
        )
    }
}
