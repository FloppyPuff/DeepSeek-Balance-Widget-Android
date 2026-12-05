package com.example.deepseekwidget.ui.model

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * 明细金额（赠送 / 充值）与主金额的显示格式化
 *
 * 桌面小组件受 RemoteViews 限制：Glance `Text` 无法自动缩放字号，也没有 ellipsize，
 * 一旦明细金额涨到万级以上就会在 4×1 / 4×2 顶栏或明细托盘里换行、挤压甚至硬截断。
 * 因此对达到阈值的明细金额省略小数位。
 *
 * 舍入方向统一为 [RoundingMode.DOWN]（向零截断）：余额属于额度类数据，
 * 向上舍入会向用户虚报可用额度（例如 9876.54 若四舍五入会显示成 9877）。
 *
 * 主余额不做缩写：它由 [com.example.deepseekwidget.ui.render.BalanceTypographyRenderer]
 * 的自动降级循环保证不截断，必须精确展示。
 */
object AmountFormatter {

    private const val ABBREVIATE_THRESHOLD = 10_000.0
    private const val COMPACT_ABBREVIATE_THRESHOLD = 1_000.0
    private val NUMERIC_PATTERN = Regex("""\d+(\.\d+)?""")

    /**
     * @return 原文（null / 空串 / 非数字 / 脱敏圆点 / 小于阈值均原样返回），大额返回向下截断后的整数字符串
     */
    fun formatBreakdown(raw: String?): String? {
        if (raw.isNullOrBlank()) return raw
        val value = raw.toDoubleOrNull() ?: return raw
        if (abs(value) < ABBREVIATE_THRESHOLD) return raw
        return truncateToInteger(raw)
    }

    /**
     * 紧凑模式（仅用于 4×1 窄条的内联明细文本）：>= 1000 即省略小数位。
     *
     * 窄条右侧只有一行内联文本，阈值若沿用 10000，`1234.56` 这类千位金额会明显变长并挤压左列主金额；
     * 托盘场景仍用 [formatBreakdown] 以保留更高精度。
     */
    fun formatCompact(raw: String?): String? {
        if (raw.isNullOrBlank()) return raw
        val value = raw.toDoubleOrNull() ?: return raw
        if (abs(value) < COMPACT_ABBREVIATE_THRESHOLD) return raw
        return truncateToInteger(raw)
    }

    /**
     * 千分位分组（仅用于空间充裕的 4×2 / 4×3 / 4×4）：`12345.67` → `12,345.67`。
     *
     * 连续 6 位纯数字在桌面一瞥之下很难区分量级；2×2 与 4×1 为节省横向像素应保持无逗号。
     * 仅用于显示，不改动缓存中的原始值；占位符（`--` / `--.--`）与脱敏圆点原样返回。
     */
    fun withGrouping(raw: String?): String? {
        if (raw.isNullOrBlank()) return raw
        val negative = raw.startsWith("-")
        val body = if (negative) raw.substring(1) else raw
        if (!NUMERIC_PATTERN.matches(body)) return raw
        val intPart = body.substringBefore(".")
        val decPart = if (body.contains(".")) ".${body.substringAfter(".")}" else ""
        val grouped = intPart.reversed().chunked(3).joinToString(",").reversed()
        return (if (negative) "-" else "") + grouped + decPart
    }

    /**
     * 组装 4×1 窄条内联明细文本：仅保留非空金额段，避免单侧缺省时拼接出字面 "null"。
     */
    fun formatCompactBreakdownLine(
        grantedLabel: String,
        grantedAmount: String?,
        toppedUpLabel: String,
        toppedUpAmount: String?,
        symbol: String,
        isMasked: Boolean,
    ): String? {
        val maskSep = if (isMasked) " " else ""
        val parts = buildList {
            if (!grantedAmount.isNullOrBlank()) {
                add("$grantedLabel $symbol$maskSep$grantedAmount")
            }
            if (!toppedUpAmount.isNullOrBlank()) {
                add("$toppedUpLabel $symbol$maskSep$toppedUpAmount")
            }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    /**
     * 向下截断为整数（向零截断）：`9876.54` → `9876`，`-12345.67` → `-12345`。
     *
     * 使用 [BigDecimal] 而非 `Double.toLong()`，避免二进制浮点误差影响末位。
     */
    private fun truncateToInteger(raw: String): String =
        runCatching { BigDecimal(raw).setScale(0, RoundingMode.DOWN).toPlainString() }
            .getOrDefault(raw)
}
