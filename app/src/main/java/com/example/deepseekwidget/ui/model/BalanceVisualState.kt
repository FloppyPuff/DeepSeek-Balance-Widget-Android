package com.example.deepseekwidget.ui.model

import androidx.compose.runtime.Immutable

enum class BalanceStatusKind {
    NORMAL,
    SAMPLE,
    LOW_BALANCE,
    UNAVAILABLE,
    ERROR,
}

@Immutable
data class BalanceVisualState(
    val status: BalanceStatusKind,
    val isLowBalance: Boolean,
    val isStatusDanger: Boolean,
    val isHeroAmountDanger: Boolean,
)

/**
 * 双端（App 内预览卡与 Glance 桌面小组件）共用的状态解析器，
 * 保证低余额、不可用、异常与隐私遮罩时的红点/胶囊/主金额着色规则一致。
 */
object BalanceVisualStateResolver {
    fun resolve(
        isConfigured: Boolean,
        hasData: Boolean,
        totalBalance: Double?,
        lowBalanceThreshold: Float,
        isAvailable: Boolean,
        hasError: Boolean,
        isMasked: Boolean,
    ): BalanceVisualState {
        if (!isConfigured) {
            return BalanceVisualState(
                status = BalanceStatusKind.SAMPLE,
                isLowBalance = false,
                isStatusDanger = false,
                isHeroAmountDanger = false,
            )
        }

        val isLow = hasData && totalBalance != null && (totalBalance < lowBalanceThreshold.toDouble())
        val status = when {
            hasError -> BalanceStatusKind.ERROR
            hasData && !isAvailable -> BalanceStatusKind.UNAVAILABLE
            isLow -> BalanceStatusKind.LOW_BALANCE
            else -> BalanceStatusKind.NORMAL
        }
        val isStatusDanger = status == BalanceStatusKind.ERROR ||
            status == BalanceStatusKind.UNAVAILABLE ||
            status == BalanceStatusKind.LOW_BALANCE
        val isHeroAmountDanger = status == BalanceStatusKind.LOW_BALANCE && !isMasked

        return BalanceVisualState(
            status = status,
            isLowBalance = isLow,
            isStatusDanger = isStatusDanger,
            isHeroAmountDanger = isHeroAmountDanger,
        )
    }
}
