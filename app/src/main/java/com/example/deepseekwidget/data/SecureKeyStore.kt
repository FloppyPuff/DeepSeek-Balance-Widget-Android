package com.example.deepseekwidget.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

import android.os.Build

/**
 * 基于 Android KeyStore (AES256-GCM) 的加密凭证存储库
 * 坚决贯彻 Zero-Plaintext Policy：密钥严禁明文落盘，避免进入 DataStore / Preferences 文件
 */
object SecureKeyStore {
    const val SYNC_INTERVAL_MANUAL = 0L

    private const val PREFS_NAME = "deepseek_secure_prefs"
    private const val KEY_API_KEY = "deepseek_api_key"
    private const val KEY_LOW_BALANCE_THRESHOLD = "low_balance_threshold"
    private const val KEY_SYNC_INTERVAL_MINUTES = "sync_interval_minutes"
    private const val KEY_NOTIFY_LOW_BALANCE = "notify_low_balance"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_USE_ENGLISH_WIDGET_LABELS = "use_english_widget_labels"
    private const val KEY_WIDGET_LABEL_MODE = "widget_label_mode"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
    private const val KEY_LAST_NOTIFIED_LOW_BALANCE_TIME = "last_notified_low_balance_time"
    private const val KEY_LAST_NOTIFIED_LOW_BALANCE_AMOUNT = "last_notified_low_balance_amount"
    private const val KEY_LAST_AUTO_UPDATE_CHECK_TIME = "last_auto_update_check_time"
    private const val KEY_LAST_WIDGET_AUTO_SYNC_TIME = "last_widget_auto_sync_time"
    // 首个小组件被添加时由 Receiver 置位，主应用回到前台后消费并播放庆祝动效
    private const val KEY_PENDING_WIDGET_CELEBRATION = "pending_widget_celebration"

    @Volatile
    private var cachedPrefs: SharedPreferences? = null

    @Volatile
    private var cachedApiKey: String? = null
    @Volatile
    private var cachedApiKeyLoaded = false

    @Volatile
    private var cachedThreshold: Float? = null

    @Volatile
    private var cachedSyncInterval: Long? = null

    @Volatile
    private var cachedNotifyLowBalance: Boolean? = null

    @Volatile
    private var cachedThemeMode: ThemeMode? = null

    @Volatile
    private var cachedAutoCheckUpdate: Boolean? = null

    @Volatile
    private var cachedPrivacyMode: Boolean? = null

    @Volatile
    private var cachedWidgetLabelMode: WidgetLabelMode? = null

    @Volatile
    private var cachedAppLanguage: AppLanguage? = null

    @Volatile
    private var cachedHapticFeedbackEnabled: Boolean? = null

    private fun getEncryptedPrefs(context: Context): SharedPreferences {
        return cachedPrefs ?: synchronized(this) {
            cachedPrefs ?: createEncryptedPrefsWithFallback(context).also { cachedPrefs = it }
        }
    }

    private fun createEncryptedPrefsWithFallback(context: Context): SharedPreferences {
        val appContext = context.applicationContext ?: context
        return try {
            createEncryptedPrefs(appContext)
        } catch (e: Exception) {
            // 当系统恢复备份、换机或 Keystore 主密钥损坏时，旧密文文件无法被当前硬件解密
            // 兜底机制：物理擦除失效的加密文件，重置 KeyStore 根密钥并重新初始化，避免启动崩溃
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    appContext.deleteSharedPreferences(PREFS_NAME)
                } else {
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
                }
            }
            createEncryptedPrefs(appContext)
        }
    }

    private fun createEncryptedPrefs(appContext: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveApiKey(context: Context, apiKey: String) {
        val trimmed = apiKey.trim()
        cachedApiKey = trimmed
        cachedApiKeyLoaded = true
        runCatching {
            getEncryptedPrefs(context).edit()
                .putString(KEY_API_KEY, trimmed)
                .apply()
        }
    }

    fun getApiKey(context: Context): String? {
        if (cachedApiKeyLoaded) return cachedApiKey
        return runCatching {
            getEncryptedPrefs(context).getString(KEY_API_KEY, null)?.takeIf { it.isNotBlank() }
        }.getOrNull().also {
            cachedApiKey = it
            cachedApiKeyLoaded = true
        }
    }

    fun clearApiKey(context: Context) {
        cachedApiKey = null
        cachedApiKeyLoaded = true
        runCatching {
            getEncryptedPrefs(context).edit()
                .remove(KEY_API_KEY)
                .apply()
        }
    }

    fun isConfigured(context: Context): Boolean {
        return !getApiKey(context).isNullOrBlank()
    }

    fun getLowBalanceThreshold(context: Context): Float {
        cachedThreshold?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getFloat(KEY_LOW_BALANCE_THRESHOLD, 5.0f)
        }.getOrDefault(5.0f).also { cachedThreshold = it }
    }

    fun setLowBalanceThreshold(context: Context, threshold: Float) {
        cachedThreshold = threshold
        runCatching {
            getEncryptedPrefs(context).edit()
                .putFloat(KEY_LOW_BALANCE_THRESHOLD, threshold)
                .apply()
        }
    }

    fun getSyncIntervalMinutes(context: Context): Long {
        cachedSyncInterval?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getLong(KEY_SYNC_INTERVAL_MINUTES, SYNC_INTERVAL_MANUAL)
        }.getOrDefault(SYNC_INTERVAL_MANUAL).also { cachedSyncInterval = it }
    }

    fun setSyncIntervalMinutes(context: Context, minutes: Long) {
        cachedSyncInterval = minutes
        runCatching {
            getEncryptedPrefs(context).edit()
                .putLong(KEY_SYNC_INTERVAL_MINUTES, minutes)
                .apply()
        }
    }

    fun isAutoSyncEnabled(intervalMinutes: Long): Boolean = intervalMinutes > SYNC_INTERVAL_MANUAL

    fun isAutoSyncEnabled(context: Context): Boolean = isAutoSyncEnabled(getSyncIntervalMinutes(context))

    fun isLowBalanceNotificationEnabled(context: Context): Boolean {
        cachedNotifyLowBalance?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getBoolean(KEY_NOTIFY_LOW_BALANCE, true)
        }.getOrDefault(true).also { cachedNotifyLowBalance = it }
    }

    fun setLowBalanceNotificationEnabled(context: Context, enabled: Boolean) {
        cachedNotifyLowBalance = enabled
        runCatching {
            getEncryptedPrefs(context).edit()
                .putBoolean(KEY_NOTIFY_LOW_BALANCE, enabled)
                .apply()
        }
    }

    fun getThemeMode(context: Context): ThemeMode {
        cachedThemeMode?.let { return it }
        return runCatching {
            val name = getEncryptedPrefs(context).getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            ThemeMode.valueOf(name ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM).also { cachedThemeMode = it }
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        cachedThemeMode = mode
        runCatching {
            getEncryptedPrefs(context).edit()
                .putString(KEY_THEME_MODE, mode.name)
                .apply()
        }
    }

    fun isAutoCheckUpdateEnabled(context: Context): Boolean {
        cachedAutoCheckUpdate?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getBoolean(KEY_AUTO_CHECK_UPDATE, true)
        }.getOrDefault(true).also { cachedAutoCheckUpdate = it }
    }

    fun setAutoCheckUpdateEnabled(context: Context, enabled: Boolean) {
        cachedAutoCheckUpdate = enabled
        runCatching {
            getEncryptedPrefs(context).edit()
                .putBoolean(KEY_AUTO_CHECK_UPDATE, enabled)
                .apply()
        }
    }

    fun isPrivacyModeEnabled(context: Context): Boolean {
        cachedPrivacyMode?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getBoolean(KEY_PRIVACY_MODE, false)
        }.getOrDefault(false).also { cachedPrivacyMode = it }
    }

    fun setPrivacyModeEnabled(context: Context, enabled: Boolean) {
        cachedPrivacyMode = enabled
        runCatching {
            getEncryptedPrefs(context).edit()
                .putBoolean(KEY_PRIVACY_MODE, enabled)
                .apply()
        }
    }

    fun getAppLanguage(context: Context): AppLanguage {
        cachedAppLanguage?.let { return it }
        return runCatching {
            val name = getEncryptedPrefs(context).getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.name)
            AppLanguage.valueOf(name ?: AppLanguage.SYSTEM.name)
        }.getOrDefault(AppLanguage.SYSTEM).also { cachedAppLanguage = it }
    }

    fun setAppLanguage(context: Context, language: AppLanguage) {
        cachedAppLanguage = language
        runCatching {
            getEncryptedPrefs(context).edit()
                .putString(KEY_APP_LANGUAGE, language.name)
                .apply()
        }
    }

    fun getWidgetLabelMode(context: Context): WidgetLabelMode {
        cachedWidgetLabelMode?.let { return it }
        return runCatching {
            val prefs = getEncryptedPrefs(context)
            val stored = prefs.getString(KEY_WIDGET_LABEL_MODE, null)
            when {
                stored != null -> WidgetLabelMode.valueOf(stored)
                prefs.contains(KEY_USE_ENGLISH_WIDGET_LABELS) -> {
                    val legacyEnglish = prefs.getBoolean(KEY_USE_ENGLISH_WIDGET_LABELS, false)
                    if (legacyEnglish) WidgetLabelMode.EN else WidgetLabelMode.ZH
                }
                else -> WidgetLabelMode.FOLLOW_APP
            }
        }.getOrDefault(WidgetLabelMode.FOLLOW_APP).also { cachedWidgetLabelMode = it }
    }

    fun setWidgetLabelMode(context: Context, mode: WidgetLabelMode) {
        cachedWidgetLabelMode = mode
        runCatching {
            getEncryptedPrefs(context).edit()
                .putString(KEY_WIDGET_LABEL_MODE, mode.name)
                .apply()
        }
    }

    fun resolveWidgetUseEnglish(context: Context): Boolean {
        return LocaleHelper.resolveWidgetUseEnglish(
            widgetLabelMode = getWidgetLabelMode(context),
            appLanguage = getAppLanguage(context),
        )
    }

    fun isUseEnglishWidgetLabels(context: Context): Boolean = resolveWidgetUseEnglish(context)

    fun setUseEnglishWidgetLabels(context: Context, enabled: Boolean) {
        setWidgetLabelMode(context, if (enabled) WidgetLabelMode.EN else WidgetLabelMode.ZH)
    }

    fun isHapticFeedbackEnabled(context: Context): Boolean {
        cachedHapticFeedbackEnabled?.let { return it }
        return runCatching {
            getEncryptedPrefs(context).getBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, true)
        }.getOrDefault(true).also { cachedHapticFeedbackEnabled = it }
    }

    fun setHapticFeedbackEnabled(context: Context, enabled: Boolean) {
        cachedHapticFeedbackEnabled = enabled
        runCatching {
            getEncryptedPrefs(context).edit()
                .putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, enabled)
                .apply()
        }
    }

    /**
     * 标记「桌面刚添加了小组件」：由 [com.example.deepseekwidget.ui.DeepSeekWidgetReceiver]
     * 在 onEnabled（第一个实例被放置）时置位，主应用下次回到前台消费。
     */
    fun markWidgetCelebrationPending(context: Context) {
        runCatching {
            getEncryptedPrefs(context).edit()
                .putBoolean(KEY_PENDING_WIDGET_CELEBRATION, true)
                .apply()
        }
    }

    /**
     * 读取并清除待播放的庆祝标记；未置位或读取失败返回 false。
     * 加了同步锁，避免连续两次前台切换重复触发。
     */
    @Synchronized
    fun consumePendingWidgetCelebration(context: Context): Boolean {
        return runCatching {
            val prefs = getEncryptedPrefs(context)
            val pending = prefs.getBoolean(KEY_PENDING_WIDGET_CELEBRATION, false)
            if (pending) {
                prefs.edit().putBoolean(KEY_PENDING_WIDGET_CELEBRATION, false).apply()
            }
            pending
        }.getOrDefault(false)
    }

    fun getLastNotifiedLowBalanceTime(context: Context): Long {
        return runCatching {
            getEncryptedPrefs(context).getLong(KEY_LAST_NOTIFIED_LOW_BALANCE_TIME, 0L)
        }.getOrDefault(0L)
    }

    fun getLastNotifiedLowBalanceAmount(context: Context): String? {
        return runCatching {
            getEncryptedPrefs(context).getString(KEY_LAST_NOTIFIED_LOW_BALANCE_AMOUNT, null)
        }.getOrNull()
    }

    fun recordLowBalanceNotified(context: Context, amount: String) {
        runCatching {
            getEncryptedPrefs(context).edit()
                .putLong(KEY_LAST_NOTIFIED_LOW_BALANCE_TIME, System.currentTimeMillis())
                .putString(KEY_LAST_NOTIFIED_LOW_BALANCE_AMOUNT, amount)
                .apply()
        }
    }

    fun clearLowBalanceNotified(context: Context) {
        runCatching {
            getEncryptedPrefs(context).edit()
                .remove(KEY_LAST_NOTIFIED_LOW_BALANCE_TIME)
                .remove(KEY_LAST_NOTIFIED_LOW_BALANCE_AMOUNT)
                .apply()
        }
    }

    fun getLastAutoUpdateCheckTime(context: Context): Long {
        return runCatching {
            getEncryptedPrefs(context).getLong(KEY_LAST_AUTO_UPDATE_CHECK_TIME, 0L)
        }.getOrDefault(0L)
    }

    fun recordAutoUpdateCheckTime(context: Context, timestampMs: Long = System.currentTimeMillis()) {
        runCatching {
            getEncryptedPrefs(context).edit()
                .putLong(KEY_LAST_AUTO_UPDATE_CHECK_TIME, timestampMs)
                .apply()
        }
    }

    fun getLastWidgetAutoSyncTime(context: Context): Long {
        return runCatching {
            getEncryptedPrefs(context).getLong(KEY_LAST_WIDGET_AUTO_SYNC_TIME, 0L)
        }.getOrDefault(0L)
    }

    fun recordWidgetAutoSyncTime(context: Context, timestampMs: Long = System.currentTimeMillis()) {
        runCatching {
            getEncryptedPrefs(context).edit()
                .putLong(KEY_LAST_WIDGET_AUTO_SYNC_TIME, timestampMs)
                .apply()
        }
    }

    fun getMaskedApiKey(context: Context): String? {
        val key = getApiKey(context) ?: return null
        return if (key.length <= 8) {
            "••••••••"
        } else {
            val prefix = if (key.startsWith("sk-")) "sk-" else key.take(3)
            val suffix = key.takeLast(4)
            "${prefix}••••••••••••${suffix}"
        }
    }
}
