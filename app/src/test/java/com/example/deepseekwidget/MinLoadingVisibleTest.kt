package com.example.deepseekwidget

import com.example.deepseekwidget.data.WidgetSyncRepository
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 「同步中…」最短可见时长的补足计算
 *
 * 网络快于 [WidgetSyncRepository.MIN_LOADING_VISIBLE_MS] 时补足等待，
 * 慢于该值时不得额外增加延迟。
 */
class MinLoadingVisibleTest {

    private val start = 1_700_000_000_000L
    private val min = WidgetSyncRepository.MIN_LOADING_VISIBLE_MS

    @Test
    fun fastNetworkWaitsForFullMinimum() {
        // 网络仅耗时 200ms，需补足剩余 800ms
        assertEquals(min - 200L, WidgetSyncRepository.remainingMinLoadingMs(start, start + 200L))
    }

    @Test
    fun instantResponseStillWaitsFullMinimum() {
        assertEquals(min, WidgetSyncRepository.remainingMinLoadingMs(start, start))
    }

    @Test
    fun slowNetworkAddsNoExtraDelay() {
        assertEquals(0L, WidgetSyncRepository.remainingMinLoadingMs(start, start + min + 500L))
    }

    @Test
    fun exactMinimumAddsNoExtraDelay() {
        assertEquals(0L, WidgetSyncRepository.remainingMinLoadingMs(start, start + min))
    }

    @Test
    fun clockGoingBackwardsDoesNotOverwait() {
        // 系统时间回拨：不得因负耗时把等待放大到超过最小可见时长
        assertEquals(min, WidgetSyncRepository.remainingMinLoadingMs(start, start - 5_000L))
    }

    @Test
    fun minimumIsPerceivable() {
        assertEquals(1_000L, min)
    }
}
