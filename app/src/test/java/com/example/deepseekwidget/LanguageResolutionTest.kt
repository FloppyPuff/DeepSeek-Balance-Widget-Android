package com.example.deepseekwidget

import com.example.deepseekwidget.data.AppLanguage
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.WidgetLabelMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageResolutionTest {

    @Test
    fun `system app language tracks zh and non-zh system tags`() {
        assertEquals(
            AppLanguage.ZH,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.SYSTEM, "zh"),
        )
        assertEquals(
            AppLanguage.ZH,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.SYSTEM, "zh-CN"),
        )
        assertEquals(
            AppLanguage.EN,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.SYSTEM, "en"),
        )
        assertEquals(
            AppLanguage.EN,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.SYSTEM, "ja"),
        )
    }

    @Test
    fun `explicit app language overrides system language`() {
        assertEquals(
            AppLanguage.EN,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.EN, "zh"),
        )
        assertEquals(
            AppLanguage.ZH,
            LocaleHelper.resolveEffectiveAppLanguage(AppLanguage.ZH, "en"),
        )
    }

    @Test
    fun `widget label follow mode tracks effective app language`() {
        assertFalse(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.FOLLOW_APP,
                appLanguage = AppLanguage.SYSTEM,
                systemLangTag = "zh",
            ),
        )
        assertTrue(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.FOLLOW_APP,
                appLanguage = AppLanguage.SYSTEM,
                systemLangTag = "en",
            ),
        )
        assertTrue(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.FOLLOW_APP,
                appLanguage = AppLanguage.EN,
                systemLangTag = "zh",
            ),
        )
        assertFalse(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.FOLLOW_APP,
                appLanguage = AppLanguage.ZH,
                systemLangTag = "en",
            ),
        )
    }

    @Test
    fun `explicit widget label mode overrides app language`() {
        assertTrue(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.EN,
                appLanguage = AppLanguage.ZH,
                systemLangTag = "zh",
            ),
        )
        assertFalse(
            LocaleHelper.resolveWidgetUseEnglish(
                widgetLabelMode = WidgetLabelMode.ZH,
                appLanguage = AppLanguage.EN,
                systemLangTag = "en",
            ),
        )
    }
}
