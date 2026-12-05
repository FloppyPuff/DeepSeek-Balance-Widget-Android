package com.example.deepseekwidget

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.ui.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 主应用 UI 冒烟测试（真机）
 *
 * 断言文案通过 [LocaleHelper.localizedContext] 取应用当前语言下的资源，
 * 因此不依赖设备系统语言，也不受「应用语言」设置影响。
 *
 * 覆盖：余额页骨架、底部 Tab 切换、隐私与声明弹窗的打开与关闭。
 * 不覆盖需要 API Key 的路径——instrumentation 运行在独立的 debug 包上，默认未配置。
 */
@RunWith(AndroidJUnit4::class)
class AppUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(resId: Int): String =
        LocaleHelper.localizedContext(composeRule.activity).getString(resId)

    @Test
    fun balanceScreenShowsOverviewAndAddWidgetAction() {
        composeRule.onNodeWithText(str(R.string.balance_overview_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_add_widget)).assertIsDisplayed()
    }

    @Test
    fun tabBarSwitchesToSettings() {
        composeRule.onNodeWithText(str(R.string.tab_settings)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(str(R.string.theme_title)).assertIsDisplayed()
    }

    @Test
    fun aboutDialogOpensAndDismisses() {
        composeRule.onNodeWithText(str(R.string.tab_settings)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.about_disclaimer_title))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.action_got_it))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.action_got_it)).assertDoesNotExist()
    }
}
