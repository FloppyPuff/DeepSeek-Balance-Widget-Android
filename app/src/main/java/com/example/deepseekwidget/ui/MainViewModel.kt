package com.example.deepseekwidget.ui

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.AppLanguage
import com.example.deepseekwidget.data.BalanceCache
import com.example.deepseekwidget.data.BalanceData
import com.example.deepseekwidget.data.DeepSeekApiClient
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.PowerPolicy
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.WidgetLabelMode
import com.example.deepseekwidget.data.WidgetSyncRepository
import com.example.deepseekwidget.work.BalanceSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.deepseekwidget.data.ThemeMode
import com.example.deepseekwidget.data.UpdateCheckState
import com.example.deepseekwidget.data.UpdateChecker
import com.example.deepseekwidget.ui.haptics.LinenHapticType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val apiKey: String = "",
    val maskedKey: String? = null,
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val balanceData: BalanceData? = null,
    val lastUpdatedAt: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val lowBalanceThreshold: Float = 5.0f,
    val customThresholdInput: String = "5",
    val syncIntervalMinutes: Long = SecureKeyStore.SYNC_INTERVAL_MANUAL,
    val previewIs2x2: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoCheckUpdateEnabled: Boolean = true,
    val isPrivacyModeEnabled: Boolean = false,
    val isLowBalanceNotificationEnabled: Boolean = true,
    val useEnglishWidgetLabels: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val widgetLabelMode: WidgetLabelMode = WidgetLabelMode.FOLLOW_APP,
    val isHapticFeedbackEnabled: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _hapticEvents = Channel<LinenHapticType>(Channel.BUFFERED)
    val hapticEvents = _hapticEvents.receiveAsFlow()

    // 低频庆祝事件：仅在「首次绑定 API Key 成功」时触发主应用彩带。
    // 常规下拉刷新是高频工具型操作，撒花属于过重反馈，故不在此触发。
    private val _celebrationEvents = Channel<Unit>(Channel.CONFLATED)
    val celebrationEvents = _celebrationEvents.receiveAsFlow()

    // 同步结束事件（true = 成功）：驱动顶部形态变换胶囊把「同步中」收束为对勾/叹号
    private val _syncCompletions = Channel<Boolean>(Channel.CONFLATED)
    val syncCompletions = _syncCompletions.receiveAsFlow()

    private val syncRepository = WidgetSyncRepository(application)

    private fun lCtx(): Context = LocaleHelper.localizedContext(getApplication())

    init {
        loadSettings()
    }

    fun loadSettings() {
        val context = getApplication<Application>()
        val key = SecureKeyStore.getApiKey(context) ?: ""
        val masked = SecureKeyStore.getMaskedApiKey(context)
        val threshold = SecureKeyStore.getLowBalanceThreshold(context)
        val interval = SecureKeyStore.getSyncIntervalMinutes(context)
        val themeMode = SecureKeyStore.getThemeMode(context)
        val autoCheckUpdate = SecureKeyStore.isAutoCheckUpdateEnabled(context)
        val privacyMode = SecureKeyStore.isPrivacyModeEnabled(context)
        val lowBalanceNotification = SecureKeyStore.isLowBalanceNotificationEnabled(context)
        val appLanguage = LocaleHelper.syncFromPlatformLocale(context)
        val widgetLabelMode = SecureKeyStore.getWidgetLabelMode(context)
        val useEnglishWidgetLabels = LocaleHelper.resolveWidgetUseEnglish(widgetLabelMode, appLanguage)
        val hapticFeedbackEnabled = SecureKeyStore.isHapticFeedbackEnabled(context)
        val isConfigured = key.isNotBlank()
        val formattedThreshold = if (threshold % 1f == 0f) threshold.toInt().toString() else threshold.toString()

        val cached = BalanceCache.get(context)
        _uiState.update {
            it.copy(
                apiKey = key,
                maskedKey = masked,
                isConfigured = isConfigured,
                balanceData = cached.data ?: it.balanceData,
                lastUpdatedAt = cached.updatedAt ?: it.lastUpdatedAt,
                lowBalanceThreshold = threshold,
                customThresholdInput = formattedThreshold,
                syncIntervalMinutes = interval,
                themeMode = themeMode,
                autoCheckUpdateEnabled = autoCheckUpdate,
                isPrivacyModeEnabled = privacyMode,
                isLowBalanceNotificationEnabled = lowBalanceNotification,
                useEnglishWidgetLabels = useEnglishWidgetLabels,
                appLanguage = appLanguage,
                widgetLabelMode = widgetLabelMode,
                isHapticFeedbackEnabled = hapticFeedbackEnabled
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val context = getApplication<Application>()
        SecureKeyStore.setThemeMode(context, mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun onApiKeyChanged(newKey: String) {
        _uiState.update { it.copy(apiKey = newKey, errorMessage = null, successMessage = null) }
    }

    fun togglePreviewSize() {
        _uiState.update { it.copy(previewIs2x2 = !it.previewIs2x2) }
    }

    fun onCustomThresholdInputChanged(input: String) {
        _uiState.update { it.copy(customThresholdInput = input) }
        val parsed = input.toFloatOrNull()
        if (parsed != null && parsed >= 0f) {
            val context = getApplication<Application>()
            SecureKeyStore.setLowBalanceThreshold(context, parsed)
            _uiState.update { it.copy(lowBalanceThreshold = parsed) }
            viewModelScope.launch {
                syncRepository.updateThreshold(parsed)
            }
        }
    }

    fun setThreshold(threshold: Float) {
        val context = getApplication<Application>()
        val formatted = if (threshold % 1f == 0f) threshold.toInt().toString() else threshold.toString()
        SecureKeyStore.setLowBalanceThreshold(context, threshold)
        _uiState.update {
            it.copy(
                lowBalanceThreshold = threshold,
                customThresholdInput = formatted
            )
        }
        viewModelScope.launch {
            syncRepository.updateThreshold(threshold)
        }
    }

    fun setInterval(minutes: Long) {
        val context = getApplication<Application>()
        SecureKeyStore.setSyncIntervalMinutes(context, minutes)
        BalanceSyncWorker.schedulePeriodicSync(context, minutes)
        _uiState.update { it.copy(syncIntervalMinutes = minutes) }
    }

    fun syncAllWidgets() {
        val key = _uiState.value.apiKey.trim()
        val ctx = lCtx()
        if (key.isBlank()) {
            _uiState.update { it.copy(errorMessage = ctx.getString(R.string.error_key_invalid)) }
            _hapticEvents.trySend(LinenHapticType.REJECT)
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }

        viewModelScope.launch {
            val syncResult = syncRepository.syncAllWidgets()
            val updatedAt = BalanceCache.get(getApplication()).updatedAt
            val resultCtx = lCtx()
            syncResult.onSuccess { data ->
                val msg = if (_uiState.value.isPrivacyModeEnabled) {
                    resultCtx.getString(R.string.msg_sync_success_masked)
                } else {
                    resultCtx.getString(R.string.msg_sync_success_balance, data.currencySymbol, data.totalBalance)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        balanceData = data,
                        lastUpdatedAt = updatedAt ?: it.lastUpdatedAt,
                        errorMessage = null,
                        successMessage = msg
                    )
                }
                _hapticEvents.trySend(LinenHapticType.CONFIRM)
                _syncCompletions.trySend(true)
            }.onFailure { err ->
                val reason = err.localizedMessage ?: resultCtx.getString(R.string.error_network)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = resultCtx.getString(R.string.msg_sync_failed, reason)
                    )
                }
                _hapticEvents.trySend(LinenHapticType.REJECT)
                _syncCompletions.trySend(false)
            }
        }
    }

    fun saveKeyAndSyncWidgets() {
        val context = getApplication<Application>()
        val ctx = lCtx()
        val key = _uiState.value.apiKey.trim()
        if (key.isBlank()) {
            _uiState.update { it.copy(errorMessage = ctx.getString(R.string.error_key_empty)) }
            _hapticEvents.trySend(LinenHapticType.REJECT)
            return
        }

        // 记录保存前是否已配置：仅「首次绑定」视为低频高光节点，才触发彩带
        val wasConfigured = _uiState.value.isConfigured

        SecureKeyStore.saveApiKey(context, key)
        BalanceSyncWorker.schedulePeriodicSync(
            context = context,
            intervalMinutes = SecureKeyStore.getSyncIntervalMinutes(context),
        )
        val masked = SecureKeyStore.getMaskedApiKey(context)
        _uiState.update { it.copy(isLoading = true, isConfigured = true, maskedKey = masked, errorMessage = null) }

        viewModelScope.launch {
            val syncResult = syncRepository.syncAllWidgets()
            val updatedAt = BalanceCache.get(getApplication()).updatedAt
            val resultCtx = lCtx()
            syncResult.onSuccess { data ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        balanceData = data,
                        lastUpdatedAt = updatedAt ?: it.lastUpdatedAt,
                        successMessage = resultCtx.getString(R.string.msg_key_saved_synced)
                    )
                }
                _hapticEvents.trySend(LinenHapticType.CONFIRM)
                // 仅首次绑定 Key 撒花：低频高光节点，且此刻余额卡片刚从占位态变为真实数据
                if (!wasConfigured) {
                    _celebrationEvents.trySend(Unit)
                }
            }.onFailure { err ->
                val reason = err.localizedMessage ?: resultCtx.getString(R.string.error_network)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = resultCtx.getString(R.string.msg_key_saved_sync_failed, reason)
                    )
                }
                _hapticEvents.trySend(LinenHapticType.REJECT)
            }
        }
    }

    /**
     * 主应用回到前台时调用：若桌面刚添加过小组件，消费标记并触发一次彩带。
     * 加密存储读取放在 IO 线程，避免阻塞 onResume。
     */
    fun consumePendingWidgetCelebration() {
        viewModelScope.launch {
            val pending = withContext(Dispatchers.IO) {
                SecureKeyStore.consumePendingWidgetCelebration(getApplication())
            }
            if (pending) {
                _celebrationEvents.trySend(Unit)
            }
        }
    }

    fun clearKey() {
        val context = getApplication<Application>()
        val ctx = lCtx()
        SecureKeyStore.clearApiKey(context)
        BalanceCache.clear(context)
        BalanceSyncWorker.cancelPeriodicSync(context)
        _uiState.update {
            it.copy(
                apiKey = "",
                maskedKey = null,
                isConfigured = false,
                balanceData = null,
                lastUpdatedAt = null,
                successMessage = ctx.getString(R.string.msg_key_cleared)
            )
        }
        _hapticEvents.trySend(LinenHapticType.REJECT)
        viewModelScope.launch {
            syncRepository.syncAllWidgets()
        }
    }

    fun setAutoCheckUpdateEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        SecureKeyStore.setAutoCheckUpdateEnabled(context, enabled)
        _uiState.update { it.copy(autoCheckUpdateEnabled = enabled) }
    }

    fun setPrivacyModeEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        SecureKeyStore.setPrivacyModeEnabled(context, enabled)
        _uiState.update { it.copy(isPrivacyModeEnabled = enabled) }
        viewModelScope.launch {
            syncRepository.updatePrivacyMode(enabled)
        }
    }

    fun setLowBalanceNotificationEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        SecureKeyStore.setLowBalanceNotificationEnabled(context, enabled)
        _uiState.update { it.copy(isLowBalanceNotificationEnabled = enabled) }
    }

    fun setAppLanguage(language: AppLanguage) {
        val context = getApplication<Application>()
        SecureKeyStore.setAppLanguage(context, language)
        LocaleHelper.applyPlatformLocale(context, language)
        val useEnglish = LocaleHelper.resolveWidgetUseEnglish(_uiState.value.widgetLabelMode, language)
        _uiState.update {
            it.copy(
                appLanguage = language,
                useEnglishWidgetLabels = useEnglish,
                successMessage = null,
            )
        }
        if (_uiState.value.widgetLabelMode == WidgetLabelMode.FOLLOW_APP) {
            viewModelScope.launch {
                syncRepository.refreshWidgetLabels()
            }
        }
    }

    fun setWidgetLabelMode(mode: WidgetLabelMode) {
        val context = getApplication<Application>()
        SecureKeyStore.setWidgetLabelMode(context, mode)
        val useEnglish = LocaleHelper.resolveWidgetUseEnglish(mode, _uiState.value.appLanguage)
        _uiState.update {
            it.copy(
                widgetLabelMode = mode,
                useEnglishWidgetLabels = useEnglish,
            )
        }
        viewModelScope.launch {
            syncRepository.updateWidgetLabelMode(mode)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        SecureKeyStore.setHapticFeedbackEnabled(context, enabled)
        _uiState.update { it.copy(isHapticFeedbackEnabled = enabled) }
        if (enabled) {
            _hapticEvents.trySend(LinenHapticType.CLICK)
        }
    }

    fun checkForUpdates(currentVersion: String, isAuto: Boolean = false) {
        if (_updateState.value is UpdateCheckState.Checking) return
        val context = getApplication<Application>()
        val now = System.currentTimeMillis()
        if (isAuto) {
            val lastChecked = SecureKeyStore.getLastAutoUpdateCheckTime(context)
            if (!PowerPolicy.shouldRunAutoUpdateCheck(true, now, lastChecked)) {
                return
            }
            SecureKeyStore.recordAutoUpdateCheckTime(context, now)
        }
        _updateState.value = UpdateCheckState.Checking
        viewModelScope.launch {
            UpdateChecker.checkLatestRelease(currentVersion)
                .onSuccess { info ->
                    if (info.hasUpdate) {
                        _updateState.value = UpdateCheckState.HasUpdate(info)
                    } else {
                        _updateState.value = UpdateCheckState.UpToDate
                        if (!isAuto) {
                            _uiState.update {
                                it.copy(successMessage = lCtx().getString(R.string.msg_already_latest, currentVersion))
                            }
                        }
                    }
                }
                .onFailure { err ->
                    if (isAuto) {
                        _updateState.value = UpdateCheckState.Idle
                    } else {
                        val ctx = lCtx()
                        val detail = err.localizedMessage ?: ctx.getString(R.string.error_network)
                        _updateState.value = UpdateCheckState.Error(
                            err.localizedMessage ?: ctx.getString(R.string.msg_update_check_failed),
                        )
                        _uiState.update {
                            it.copy(errorMessage = ctx.getString(R.string.msg_update_check_failed_detail, detail))
                        }
                    }
                }
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateCheckState.Idle
    }

    fun requestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
            val myProvider = ComponentName(context, DeepSeekWidgetReceiver::class.java)
            if (appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                val pinnedWidgetCallbackIntent = Intent(context, MainActivity::class.java)
                val successCallback = PendingIntent.getActivity(
                    context,
                    0,
                    pinnedWidgetCallbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                return appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
            }
        }
        return false
    }
}
