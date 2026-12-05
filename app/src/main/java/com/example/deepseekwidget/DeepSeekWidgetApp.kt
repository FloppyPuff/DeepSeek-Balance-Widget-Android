package com.example.deepseekwidget

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.WidgetSyncRepository
import com.example.deepseekwidget.work.BalanceSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 应用程序入口
 */
class DeepSeekWidgetApp : Application() {

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 冷启动关键路径优化：以下两项都会同步触发 AndroidKeyStore + EncryptedSharedPreferences 初始化
        // （Keystore/TEE 冷启动常达数百毫秒）以及 WorkManager 调度，故整体移出主线程，
        // 避免阻塞桌面小组件点击广播（ActionCallbackBroadcastReceiver）的分发与后续 Glance 会话。
        // 行为保持不变：仍为纯手动同步，不在此处发起任何网络请求。
        startupScope.launch {
            // 两项彼此独立：任一失败都不得阻断另一项（原先在 onCreate 中串行执行）
            runCatching { createNotificationChannels() }
            runCatching { initBackgroundSync() }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // localizedContext 的默认参数会读取 SecureKeyStore，故此处必须在非主线程调用
            val lCtx = LocaleHelper.localizedContext(this)
            val channel = NotificationChannel(
                WidgetSyncRepository.LOW_BALANCE_CHANNEL_ID,
                lCtx.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = lCtx.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun initBackgroundSync() {
        val interval = SecureKeyStore.getSyncIntervalMinutes(this)
        BalanceSyncWorker.schedulePeriodicSync(
            context = this,
            intervalMinutes = interval,
            existingWorkPolicy = ExistingPeriodicWorkPolicy.KEEP,
        )
    }
}
