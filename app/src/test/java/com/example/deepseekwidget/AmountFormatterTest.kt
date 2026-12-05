package com.example.deepseekwidget

import com.example.deepseekwidget.ui.model.AmountFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountFormatterTest {

    @Test
    fun keepsSmallAmountUntouched() {
        assertEquals("7.88", AmountFormatter.formatBreakdown("7.88"))
        assertEquals("0.00", AmountFormatter.formatBreakdown("0.00"))
    }

    @Test
    fun keepsAmountJustBelowThresholdUntouched() {
        assertEquals("9999.99", AmountFormatter.formatBreakdown("9999.99"))
    }

    @Test
    fun dropsDecimalsAtThreshold() {
        assertEquals("10000", AmountFormatter.formatBreakdown("10000.00"))
    }

    @Test
    fun truncatesLargeAmountDownward() {
        // 向下截断：不得向上虚报额度
        assertEquals("12345", AmountFormatter.formatBreakdown("12345.67"))
        assertEquals("12345", AmountFormatter.formatBreakdown("12345.32"))
        // 低于 breakdown 阈值（10000）时原样返回，截断只发生在 compact 模式
        assertEquals("9876.54", AmountFormatter.formatBreakdown("9876.54"))
    }

    @Test
    fun truncatesNegativeLargeAmountTowardZero() {
        assertEquals("-12345", AmountFormatter.formatBreakdown("-12345.67"))
    }

    @Test
    fun keepsMaskedDotsUntouched() {
        assertEquals("••••", AmountFormatter.formatBreakdown("••••"))
    }

    @Test
    fun keepsPlaceholderUntouched() {
        assertEquals("--", AmountFormatter.formatBreakdown("--"))
        assertEquals("--.--", AmountFormatter.formatBreakdown("--.--"))
    }

    @Test
    fun keepsNullAndBlankUntouched() {
        assertNull(AmountFormatter.formatBreakdown(null))
        assertEquals("", AmountFormatter.formatBreakdown(""))
    }

    @Test
    fun compactKeepsAmountBelowThousandUntouched() {
        assertEquals("7.88", AmountFormatter.formatCompact("7.88"))
        assertEquals("999.99", AmountFormatter.formatCompact("999.99"))
    }

    @Test
    fun compactTruncatesFromThousand() {
        assertEquals("1000", AmountFormatter.formatCompact("1000.00"))
        assertEquals("1234", AmountFormatter.formatCompact("1234.56"))
        assertEquals("-1234", AmountFormatter.formatCompact("-1234.56"))
        assertEquals("9876", AmountFormatter.formatCompact("9876.54"))
    }

    @Test
    fun compactKeepsMaskedAndPlaceholderUntouched() {
        assertEquals("••••", AmountFormatter.formatCompact("••••"))
        assertEquals("--", AmountFormatter.formatCompact("--"))
        assertNull(AmountFormatter.formatCompact(null))
    }

    @Test
    fun breakdownThresholdIsLooserThanCompact() {
        // 同一数值在两种模式下的差异：托盘保留小数，窄条内联截断
        assertEquals("1234.56", AmountFormatter.formatBreakdown("1234.56"))
        assertEquals("1234", AmountFormatter.formatCompact("1234.56"))
    }

    @Test
    fun groupingAddsThousandsSeparators() {
        assertEquals("12,345.67", AmountFormatter.withGrouping("12345.67"))
        assertEquals("123,457", AmountFormatter.withGrouping("123457"))
        assertEquals("1,234", AmountFormatter.withGrouping("1234"))
        assertEquals("999", AmountFormatter.withGrouping("999"))
        assertEquals("-12,345.67", AmountFormatter.withGrouping("-12345.67"))
    }

    @Test
    fun groupingKeepsNonNumericUntouched() {
        assertEquals("••••", AmountFormatter.withGrouping("••••"))
        assertEquals("--", AmountFormatter.withGrouping("--"))
        assertEquals("--.--", AmountFormatter.withGrouping("--.--"))
        assertEquals("0.00", AmountFormatter.withGrouping("0.00"))
        assertNull(AmountFormatter.withGrouping(null))
    }

    @Test
    fun compactBreakdownLineFormatsBothOrSingleSideWithoutNull() {
        assertEquals(
            "赠 ¥10.00 · 充 ¥20.00",
            AmountFormatter.formatCompactBreakdownLine("赠", "10.00", "充", "20.00", "¥", isMasked = false),
        )
        assertEquals(
            "G $ •••• · T $ ••••",
            AmountFormatter.formatCompactBreakdownLine("G", "••••", "T", "••••", "$", isMasked = true),
        )
        assertEquals(
            "充 ¥20.00",
            AmountFormatter.formatCompactBreakdownLine("赠", null, "充", "20.00", "¥", isMasked = false),
        )
        assertEquals(
            "赠 ¥10.00",
            AmountFormatter.formatCompactBreakdownLine("赠", "10.00", "充", "", "¥", isMasked = false),
        )
        assertNull(
            AmountFormatter.formatCompactBreakdownLine("赠", null, "充", " ", "¥", isMasked = false),
        )
    }
}
