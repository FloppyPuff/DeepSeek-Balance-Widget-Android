package com.example.deepseekwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.PowerManager
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.work.ExistingPeriodicWorkPolicy
import com.example.deepseekwidget.data.BalanceCache
import com.example.deepseekwidget.data.PowerPolicy
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.WidgetSyncRepository
import com.example.deepseekwidget.work.BalanceSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 桌面小组件广播接收器
 */
class DeepSeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeepSeekBalanceWidget()

    companion object {
        @Volatile
        private var lastBroadcastSyncAtMs: Long = 0L
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        triggerWidgetSync(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        // 第一个小组件实例被放置：置位庆祝标记，主应用回到前台时撒花
        SecureKeyStore.markWidgetCelebrationPending(context)
        val interval = SecureKeyStore.getSyncIntervalMinutes(context)
        if (SecureKeyStore.isAutoSyncEnabled(interval) && SecureKeyStore.isConfigured(context)) {
            BalanceSyncWorker.schedulePeriodicSync(
                context = context,
                intervalMinutes = interval,
                existingWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
            )
        }
        triggerWidgetSync(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        BalanceSyncWorker.cancelPeriodicSync(context)
    }

    private fun triggerWidgetSync(context: Context) {
        val appContext = context.applicationContext ?: context
        val isConfigured = SecureKeyStore.isConfigured(appContext)
        val intervalMinutes = SecureKeyStore.getSyncIntervalMinutes(appContext)
        val hasCachedData = BalanceCache.get(appContext).data != null
        val isPowerSave = runCatching {
            appContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        }.getOrDefault(false)
        val now = System.currentTimeMillis()
        val lastSyncAt = SecureKeyStore.getLastWidgetAutoSyncTime(appContext)

        if (!PowerPolicy.shouldTriggerBroadcastSync(
                isConfigured = isConfigured,
                syncIntervalMinutes = intervalMinutes,
                hasCachedData = hasCachedData,
                isPowerSaveMode = isPowerSave,
                nowMs = now,
                lastBroadcastAtMs = lastBroadcastSyncAtMs,
                lastSyncAtMs = lastSyncAt,
            )
        ) {
            return
        }

        lastBroadcastSyncAtMs = now
        val pendingResult = runCatching { goAsync() }.getOrNull()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetSyncRepository(appContext).syncAllWidgets()
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
