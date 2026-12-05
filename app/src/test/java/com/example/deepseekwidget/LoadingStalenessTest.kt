package com.example.deepseekwidget

import com.example.deepseekwidget.data.WidgetSyncRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 小组件加载态失效兜底（IS_LOADING 残留导致永久「同步中」/永久转圈/按钮被防抖拦截）
 */
class LoadingStalenessTest {

    private val now = 1_700_000_000_000L

    @Test
    fun loadingWithinThresholdIsEffective() {
        assertTrue(
            WidgetSyncRepository.isEffectiveLoading(
                isLoading = true,
                loadingSinceMs = now - 5_000L,
                nowMs = now,
            )
        )
    }

    @Test
    fun loadingBeyondThresholdIsStale() {
        assertFalse(
            WidgetSyncRepository.isEffectiveLoading(
                isLoading = true,
                loadingSinceMs = now - WidgetSyncRepository.LOADING_STALENESS_MS - 1L,
                nowMs = now,
            )
        )
    }

    @Test
    fun boundaryAtExactThresholdIsStillEffective() {
        assertTrue(
            WidgetSyncRepository.isEffectiveLoading(
                isLoading = true,
                loadingSinceMs = now - WidgetSyncRepository.LOADING_STALENESS_MS,
                nowMs = now,
            )
        )
    }

    @Test
    fun notLoadingIsNeverEffective() {
        assertFalse(
            WidgetSyncRepository.isEffectiveLoading(
                isLoading = false,
                loadingSinceMs = now - 1_000L,
                nowMs = now,
            )
        )
    }

    @Test
    fun missingTimestampTreatedAsStale() {
        // IS_LOADING 残留但从未写入时间戳（如历史版本数据）：now - 0 远超阈值
        assertFalse(
            WidgetSyncRepository.isEffectiveLoading(
                isLoading = true,
                loadingSinceMs = 0L,
                nowMs = now,
            )
        )
    }
}
