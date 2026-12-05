package com.example.deepseekwidget.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.core.MutablePreferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.deepseekwidget.R
import com.example.deepseekwidget.ui.DeepSeekBalanceWidget
import com.example.deepseekwidget.ui.MainActivity
import com.example.deepseekwidget.ui.WidgetMaskManager
import com.example.deepseekwidget.ui.WidgetPrefsKeys
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 小组件统一同步与状态写回仓库
 * 统一处理网络请求、状态机转换、低余额预警与所有 Widget 实例的批量广播更新
 */
class WidgetSyncRepository(private val context: Context) {

    companion object {
        const val LOW_BALANCE_CHANNEL_ID = "deepseek_low_balance_channel"
        const val NOTIFICATION_ID_LOW_BALANCE = 1001
        const val MIN_REFRESH_INTERVAL_MS = 3000L // 3 秒防抖

        // 加载态失效阈值：IS_LOADING 持久化在 DataStore，同步中途进程被杀会残留 true，
        // 导致小组件永远卡在「同步中」且刷新按钮被防抖永久拦截。阈值覆盖 OkHttp 最坏
        // 情况（10s 连接 + 10s 读超时）并留余量，超过即视为无效残留。
        const val LOADING_STALENESS_MS = 30_000L

        // 「同步中…」最短可见时长：网络快时一次往返仅 150–300ms，文字一闪而过，
        // 用户感知不到刷新已触发。小于该时长时补足等待，让加载反馈可被看见；
        // 网络慢于该值时 delay 为 0，不额外增加延迟。
        const val MIN_LOADING_VISIBLE_MS = 1_000L

        /**
         * 小组件加载态是否有效：距刷新动作开始不超过 [LOADING_STALENESS_MS]。
         * 供 provideGlance 渲染与 RefreshBalanceAction 防抖共用，保证两处口径一致。
         */
        fun isEffectiveLoading(isLoading: Boolean, loadingSinceMs: Long, nowMs: Long): Boolean =
            isLoading && (nowMs - loadingSinceMs <= LOADING_STALENESS_MS)

        /**
         * 是否放行一次手动刷新：加载中（且未失效）或仍在 3 秒防抖窗口内则拦截。
         * 供 [RefreshBalanceAction] 与单测共用，避免测试另写一份副本逻辑。
         */
        fun shouldAllowRefresh(
            isLoading: Boolean,
            loadingSinceMs: Long,
            lastRefreshAtMs: Long,
            nowMs: Long,
        ): Boolean {
            if (isEffectiveLoading(isLoading, loadingSinceMs, nowMs)) return false
            return nowMs - lastRefreshAtMs >= MIN_REFRESH_INTERVAL_MS
        }

        /**
         * 补足加载态最短可见时长，返回实际等待的毫秒数（网络已超时的返回 0）。
         * 耗时先按 0 截断：系统时间回拨时不至于算出超过 [MIN_LOADING_VISIBLE_MS] 的等待。
         * 纯计算，便于单测直接覆盖边界。
         */
        fun remainingMinLoadingMs(startedAtMs: Long, nowMs: Long): Long {
            val elapsed = (nowMs - startedAtMs).coerceAtLeast(0L)
            return (MIN_LOADING_VISIBLE_MS - elapsed).coerceAtLeast(0L)
        }
    }

    /**
     * 在结束加载态、写回最终状态之前调用：保证「同步中…」至少可见
     * [MIN_LOADING_VISIBLE_MS]。覆盖小组件手动刷新、主应用同步与 QS 磁贴三个入口，
     * 因为它们最终都汇入这里的 [syncWidget] / [syncAllWidgets]。
     */
    private suspend fun holdMinLoadingVisible(startedAtMs: Long) {
        val remain = remainingMinLoadingMs(startedAtMs, System.currentTimeMillis())
        if (remain > 0L) delay(remain)
    }

    private suspend fun updateAllWidgetStates(
        onUpdate: (prefs: MutablePreferences, glanceId: GlanceId) -> Unit,
    ) {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = runCatching {
            manager.getGlanceIds(DeepSeekBalanceWidget::class.java)
        }.getOrDefault(emptyList())

        glanceIds.forEach { id ->
            runCatching {
                updateAppWidgetState(context, id) { prefs ->
                    onUpdate(prefs, id)
                }
                DeepSeekBalanceWidget().update(context, id)
            }
        }
    }

    private fun localizedContext(): Context = LocaleHelper.localizedContext(context)

    /**
     * 更新告警阈值并立即重算全量小组件预警红/蓝指示灯状态
     */
    suspend fun updateThreshold(newThreshold: Float) {
        SecureKeyStore.setLowBalanceThreshold(context, newThreshold)
        val thresholdDouble = newThreshold.toDouble()
        val cached = BalanceCache.get(context)

        updateAllWidgetStates { prefs, _ ->
            val currentTotal = prefs[WidgetPrefsKeys.TOTAL_BALANCE]?.toDoubleOrNull()
                ?: cached.data?.totalBalanceNumber
            if (currentTotal != null) {
                prefs[WidgetPrefsKeys.IS_LOW_BALANCE] = currentTotal < thresholdDouble
            }
        }
    }

    /**
     * 更新小组件底部明细标签语言并立即刷新所有桌面小组件
     */
    suspend fun updateWidgetLabelMode(mode: WidgetLabelMode) {
        SecureKeyStore.setWidgetLabelMode(context, mode)
        refreshWidgetLabels()
    }

    suspend fun refreshWidgetLabels() {
        val useEnglish = SecureKeyStore.resolveWidgetUseEnglish(context)
        updateAllWidgetStates { prefs, _ ->
            prefs[WidgetPrefsKeys.USE_ENGLISH_LABELS] = useEnglish
        }
    }

    /**
     * 仅更新所有桌面小组件的隐私脱敏状态，不触发网络余额刷新
     */
    suspend fun updatePrivacyMode(enabled: Boolean) {
        SecureKeyStore.setPrivacyModeEnabled(context, enabled)
        updateAllWidgetStates { prefs, id ->
            WidgetMaskManager.cancelAutoMask(id)
            prefs[WidgetPrefsKeys.IS_MASKED] = enabled
        }
    }

    /**
     * 执行单组件同步刷新
     * @return Result<BalanceData> 同步结果
     */
    suspend fun syncWidget(glanceId: GlanceId): Result<BalanceData> {
        // 加载态起始时间：RefreshBalanceAction 在调用前刚写入 IS_LOADING = true
        val loadingStartedAt = System.currentTimeMillis()
        val apiKey = SecureKeyStore.getApiKey(context)
        if (apiKey.isNullOrBlank()) {
            runCatching {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetPrefsKeys.IS_LOADING] = false
                    prefs[WidgetPrefsKeys.HAS_ERROR] = true
                }
                DeepSeekBalanceWidget().update(context, glanceId)
            }
            return Result.failure(IllegalStateException("API Key not configured"))
        }

        val result = DeepSeekApiClient.fetchBalance(apiKey)
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val threshold = SecureKeyStore.getLowBalanceThreshold(context).toDouble()

        result.onSuccess { data ->
            BalanceCache.save(context, data, timeStr)
            SecureKeyStore.recordWidgetAutoSyncTime(context)
        }.onFailure { err ->
            BalanceCache.markError(context, err.localizedMessage ?: "Sync Failed")
        }

        // 网络快于最短可见时长时补足等待，再结束加载态（余额同样在补足后一次性呈现，
        // 避免「同步中」与旧余额同框造成的观感割裂）
        holdMinLoadingVisible(loadingStartedAt)

        runCatching {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[WidgetPrefsKeys.IS_LOADING] = false
                prefs[WidgetPrefsKeys.LAST_REFRESH_TIMESTAMP] = System.currentTimeMillis()
                prefs[WidgetPrefsKeys.USE_ENGLISH_LABELS] = SecureKeyStore.resolveWidgetUseEnglish(context)

                result.onSuccess { data ->
                    prefs[WidgetPrefsKeys.TOTAL_BALANCE] = data.totalBalance
                    prefs[WidgetPrefsKeys.CURRENCY_SYMBOL] = data.currencySymbol
                    prefs[WidgetPrefsKeys.GRANTED_BALANCE] = data.grantedBalance
                    prefs[WidgetPrefsKeys.TOPPED_UP_BALANCE] = data.toppedUpBalance
                    prefs[WidgetPrefsKeys.UPDATED_AT] = timeStr
                    prefs[WidgetPrefsKeys.HAS_ERROR] = false
                    prefs[WidgetPrefsKeys.IS_AVAILABLE] = data.isAvailable
                    val isLow = data.isLowBalance(threshold)
                    prefs[WidgetPrefsKeys.IS_LOW_BALANCE] = isLow

                    checkAndNotifyLowBalance(data, threshold)
                }.onFailure { error ->
                    prefs[WidgetPrefsKeys.HAS_ERROR] = true
                }
            }
            DeepSeekBalanceWidget().update(context, glanceId)
        }
        return result
    }

    /**
     * 批量同步所有已放置在桌面的组件
     */
    suspend fun syncAllWidgets(): Result<BalanceData> {
        // 主应用同步与 QS 磁贴都经由本方法：同样记录加载态起点，保证「同步中…」可见时长
        val loadingStartedAt = System.currentTimeMillis()
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = runCatching {
            manager.getGlanceIds(DeepSeekBalanceWidget::class.java)
        }.getOrDefault(emptyList())

        val apiKey = SecureKeyStore.getApiKey(context)
        if (apiKey.isNullOrBlank()) {
            glanceIds.forEach { id ->
                runCatching {
                    updateAppWidgetState(context, id) { prefs ->
                        prefs[WidgetPrefsKeys.IS_LOADING] = false
                    }
                    DeepSeekBalanceWidget().update(context, id)
                }
            }
            return Result.failure(IllegalStateException("API Key not configured"))
        }

        // 统一网络拉取一次，分发至所有小组件实例
        val result = DeepSeekApiClient.fetchBalance(apiKey)
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val threshold = SecureKeyStore.getLowBalanceThreshold(context).toDouble()

        result.onSuccess { data ->
            BalanceCache.save(context, data, timeStr)
            SecureKeyStore.recordWidgetAutoSyncTime(context)
            checkAndNotifyLowBalance(data, threshold)
        }.onFailure { err ->
            BalanceCache.markError(context, err.localizedMessage ?: "Sync Failed")
        }

        // 补足最短可见时长后再分发结果：主应用 isLoading 与本方法同步返回，
        // 因此预览卡的「同步中…」也会随之延长到可感知的时长
        holdMinLoadingVisible(loadingStartedAt)

        glanceIds.forEach { id ->
            runCatching {
                updateAppWidgetState(context, id) { prefs ->
                    prefs[WidgetPrefsKeys.IS_LOADING] = false
                    prefs[WidgetPrefsKeys.LAST_REFRESH_TIMESTAMP] = System.currentTimeMillis()
                    prefs[WidgetPrefsKeys.USE_ENGLISH_LABELS] = SecureKeyStore.resolveWidgetUseEnglish(context)

                    result.onSuccess { data ->
                        prefs[WidgetPrefsKeys.TOTAL_BALANCE] = data.totalBalance
                        prefs[WidgetPrefsKeys.CURRENCY_SYMBOL] = data.currencySymbol
                        prefs[WidgetPrefsKeys.GRANTED_BALANCE] = data.grantedBalance
                        prefs[WidgetPrefsKeys.TOPPED_UP_BALANCE] = data.toppedUpBalance
                        prefs[WidgetPrefsKeys.UPDATED_AT] = timeStr
                        prefs[WidgetPrefsKeys.HAS_ERROR] = false
                        prefs[WidgetPrefsKeys.IS_AVAILABLE] = data.isAvailable
                        prefs[WidgetPrefsKeys.IS_LOW_BALANCE] = data.isLowBalance(threshold)
                    }.onFailure { error ->
                        prefs[WidgetPrefsKeys.HAS_ERROR] = true
                    }
                }
                DeepSeekBalanceWidget().update(context, id)
            }
        }

        return result
    }

    private fun checkAndNotifyLowBalance(data: BalanceData, threshold: Double) {
        val isLow = data.isLowBalance(threshold)
        if (isLow) {
            if (SecureKeyStore.isLowBalanceNotificationEnabled(context)) {
                val lastNotifiedTime = SecureKeyStore.getLastNotifiedLowBalanceTime(context)
                val now = System.currentTimeMillis()
                val oneDayMs = 24 * 60 * 60 * 1000L
                val shouldNotify = (lastNotifiedTime == 0L) || (now - lastNotifiedTime > oneDayMs)
                if (shouldNotify) {
                    sendLowBalanceNotification(data.currencySymbol, data.totalBalance)
                    SecureKeyStore.recordLowBalanceNotified(context, data.totalBalance)
                }
            }
        } else {
            // 余额正常或回升（例如充值后），重置通知记录，下次再次跌破时能及时响应
            SecureKeyStore.clearLowBalanceNotified(context)
        }
    }

    private fun sendLowBalanceNotification(symbol: String, balance: String) {
        val lCtx = localizedContext()
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                LOW_BALANCE_CHANNEL_ID,
                lCtx.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = lCtx.getString(R.string.notification_channel_desc)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.createChooser(this, null).flags
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, LOW_BALANCE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_refresh_minimal)
            .setContentTitle(lCtx.getString(R.string.notification_low_balance_title))
            .setContentText(lCtx.getString(R.string.notification_low_balance_body, symbol, balance))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID_LOW_BALANCE, notification)
    }
}
