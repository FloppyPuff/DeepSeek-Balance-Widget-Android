package com.example.deepseekwidget.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * 应用内界面语言模式
 */
enum class AppLanguage {
    SYSTEM,
    ZH,
    EN,
}

/**
 * 桌面小组件标签语言模式
 */
enum class WidgetLabelMode {
    FOLLOW_APP,
    ZH,
    EN,
}

object LocaleHelper {

    fun systemLanguageTag(resources: Resources = Resources.getSystem()): String {
        val locales = resources.configuration.locales
        val primary = if (!locales.isEmpty) locales[0] else Locale.getDefault()
        return primary?.language.orEmpty()
    }

    fun isZhLanguageTag(tag: String): Boolean {
        return tag.lowercase(Locale.ROOT).startsWith("zh")
    }

    fun resolveEffectiveAppLanguage(
        mode: AppLanguage,
        systemLangTag: String = systemLanguageTag(),
    ): AppLanguage {
        return when (mode) {
            AppLanguage.ZH -> AppLanguage.ZH
            AppLanguage.EN -> AppLanguage.EN
            AppLanguage.SYSTEM -> if (isZhLanguageTag(systemLangTag)) AppLanguage.ZH else AppLanguage.EN
        }
    }

    fun resolveLocale(
        mode: AppLanguage,
        systemLangTag: String = systemLanguageTag(),
    ): Locale {
        return when (resolveEffectiveAppLanguage(mode, systemLangTag)) {
            AppLanguage.ZH -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.EN -> Locale.ENGLISH
            AppLanguage.SYSTEM -> Locale.ENGLISH
        }
    }

    fun resolveWidgetUseEnglish(
        widgetLabelMode: WidgetLabelMode,
        appLanguage: AppLanguage,
        systemLangTag: String = systemLanguageTag(),
    ): Boolean {
        return when (widgetLabelMode) {
            WidgetLabelMode.EN -> true
            WidgetLabelMode.ZH -> false
            WidgetLabelMode.FOLLOW_APP -> resolveEffectiveAppLanguage(appLanguage, systemLangTag) == AppLanguage.EN
        }
    }

    fun isEnglishActive(context: Context): Boolean {
        val appLanguage = SecureKeyStore.getAppLanguage(context)
        return resolveEffectiveAppLanguage(appLanguage) == AppLanguage.EN
    }

    fun wrapContext(base: Context, mode: AppLanguage = SecureKeyStore.getAppLanguage(base)): Context {
        val locale = resolveLocale(mode)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun localizedContext(context: Context, mode: AppLanguage = SecureKeyStore.getAppLanguage(context)): Context {
        return wrapContext(context, mode)
    }

    fun applyPlatformLocale(context: Context, mode: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
            val targetLocales = when (mode) {
                AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
                AppLanguage.ZH -> LocaleList.forLanguageTags("zh-CN")
                AppLanguage.EN -> LocaleList.forLanguageTags("en")
            }
            if (localeManager.applicationLocales != targetLocales) {
                localeManager.applicationLocales = targetLocales
            }
        }
    }

    fun syncFromPlatformLocale(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val appLocales = localeManager.applicationLocales
                val platformMode = when {
                    appLocales.isEmpty -> AppLanguage.SYSTEM
                    isZhLanguageTag(appLocales[0]?.language.orEmpty()) -> AppLanguage.ZH
                    else -> AppLanguage.EN
                }
                if (SecureKeyStore.getAppLanguage(context) != platformMode) {
                    SecureKeyStore.setAppLanguage(context, platformMode)
                }
                return platformMode
            }
        }
        return SecureKeyStore.getAppLanguage(context)
    }
}
