package com.example.deepseekwidget

import com.example.deepseekwidget.data.SecureKeyStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncIntervalModeTest {

    @Test
    fun testManualModeDisablesAutoSync() {
        assertFalse(SecureKeyStore.isAutoSyncEnabled(SecureKeyStore.SYNC_INTERVAL_MANUAL))
        assertFalse(SecureKeyStore.isAutoSyncEnabled(-1L))
    }

    @Test
    fun testPeriodicIntervalsEnableAutoSync() {
        listOf(15L, 30L, 60L, 120L).forEach { minutes ->
            assertTrue(SecureKeyStore.isAutoSyncEnabled(minutes))
        }
    }
}
