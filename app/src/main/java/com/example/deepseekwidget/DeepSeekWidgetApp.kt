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

/**
 * 应用程序入口
 */
class DeepSeekWidgetApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        initBackgroundSync()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
