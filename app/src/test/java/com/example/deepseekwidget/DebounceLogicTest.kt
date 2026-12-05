package com.example.deepseekwidget

import com.example.deepseekwidget.data.WidgetSyncRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 小组件手动刷新防抖（直接覆盖生产函数，而非测试内自写的副本逻辑）
 */
class DebounceLogicTest {

    private val minInterval = WidgetSyncRepository.MIN_REFRESH_INTERVAL_MS

    private fun allowed(
        isLoading: Boolean = false,
        loadingSinceMs: Long = 0L,
        lastRefreshAtMs: Long,
        nowMs: Long,
    ): Boolean = WidgetSyncRepository.shouldAllowRefresh(
        isLoading = isLoading,
        loadingSinceMs = loadingSinceMs,
        lastRefreshAtMs = lastRefreshAtMs,
        nowMs = nowMs,
    )

    @Test
    fun testRefreshAllowedInitially() {
        assertTrue(allowed(lastRefreshAtMs = 0L, nowMs = 100_000L))
    }

    @Test
    fun testRefreshBlockedWhenLoading() {
        // 真实进行中的加载：起始时间就在刚刚，不能被当成失效残留
        assertFalse(
            allowed(
                isLoading = true,
                loadingSinceMs = 99_500L,
                lastRefreshAtMs = 0L,
                nowMs = 100_000L,
            )
        )
    }

    @Test
    fun testRefreshBlockedWithinDebounceWindow() {
        val last = 100_000L
        assertFalse(allowed(lastRefreshAtMs = last, nowMs = last + 1_500L))
    }

    @Test
    fun testRefreshAllowedAfterDebounceWindow() {
        val last = 100_000L
        assertTrue(allowed(lastRefreshAtMs = last, nowMs = last + 3_500L))
    }

    @Test
    fun testRefreshAllowedAtExactDebounceBoundary() {
        val last = 100_000L
        assertTrue(allowed(lastRefreshAtMs = last, nowMs = last + minInterval))
    }

    @Test
    fun testStaleLoadingDoesNotBlockForEver() {
        // 进程被杀残留的 IS_LOADING 超过失效阈值后，不再拦截刷新（防抖窗口早已过去）
        val last = 100_000L
        assertTrue(
            allowed(
                isLoading = true,
                loadingSinceMs = last,
                lastRefreshAtMs = last,
                nowMs = last + WidgetSyncRepository.LOADING_STALENESS_MS + 1L,
            )
        )
    }

    @Test
    fun testActiveLoadingBlocksEvenAfterDebounceWindow() {
        // 真实同步中：即使超过 3 秒防抖窗口，也不允许并发刷新
        val last = 100_000L
        val now = last + minInterval + 500L
        assertFalse(
            allowed(
                isLoading = true,
                loadingSinceMs = now - 500L,
                lastRefreshAtMs = last,
                nowMs = now,
            )
        )
    }
}
