package com.example.deepseekwidget

import com.example.deepseekwidget.ui.model.BalanceStatusKind
import com.example.deepseekwidget.ui.model.BalanceVisualStateResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceVisualStateResolverTest {

    @Test
    fun sampleCardNeverShowsDangerRegardlessOfThreshold() {
        val state = BalanceVisualStateResolver.resolve(
            isConfigured = false,
            hasData = false,
            totalBalance = 128.45,
            lowBalanceThreshold = 500f,
            isAvailable = true,
            hasError = false,
            isMasked = false,
        )

        assertEquals(BalanceStatusKind.SAMPLE, state.status)
        assertFalse(state.isLowBalance)
        assertFalse(state.isStatusDanger)
        assertFalse(state.isHeroAmountDanger)
    }

    @Test
    fun lowBalanceUnmaskedTurnsBothStatusAndHeroAmountRed() {
        listOf(2.30, 0.0).forEach { amount ->
            val state = BalanceVisualStateResolver.resolve(
                isConfigured = true,
                hasData = true,
                totalBalance = amount,
                lowBalanceThreshold = 5.0f,
                isAvailable = true,
                hasError = false,
                isMasked = false,
            )

            assertEquals(BalanceStatusKind.LOW_BALANCE, state.status)
            assertTrue(state.isLowBalance)
            assertTrue(state.isStatusDanger)
            assertTrue(state.isHeroAmountDanger)
        }
    }

    @Test
    fun lowBalanceMaskedKeepsStatusRedButHeroDotsNeutral() {
        val state = BalanceVisualStateResolver.resolve(
            isConfigured = true,
            hasData = true,
            totalBalance = 2.30,
            lowBalanceThreshold = 5.0f,
            isAvailable = true,
            hasError = false,
            isMasked = true,
        )

        assertEquals(BalanceStatusKind.LOW_BALANCE, state.status)
        assertTrue(state.isLowBalance)
        assertTrue(state.isStatusDanger)
        assertFalse(state.isHeroAmountDanger)
    }

    @Test
    fun thresholdBoundaryMatchesStrictLessThanRule() {
        val equalState = BalanceVisualStateResolver.resolve(
            isConfigured = true,
            hasData = true,
            totalBalance = 5.0,
            lowBalanceThreshold = 5.0f,
            isAvailable = true,
            hasError = false,
            isMasked = false,
        )

        assertEquals(BalanceStatusKind.NORMAL, equalState.status)
        assertFalse(equalState.isLowBalance)
        assertFalse(equalState.isStatusDanger)
        assertFalse(equalState.isHeroAmountDanger)
    }

    @Test
    fun errorAndUnavailableShowDangerStatusWithoutRedHeroNumber() {
        val errorState = BalanceVisualStateResolver.resolve(
            isConfigured = true,
            hasData = true,
            totalBalance = 1.5,
            lowBalanceThreshold = 5.0f,
            isAvailable = true,
            hasError = true,
            isMasked = false,
        )
        assertEquals(BalanceStatusKind.ERROR, errorState.status)
        assertTrue(errorState.isStatusDanger)
        assertFalse(errorState.isHeroAmountDanger)

        val unavailableState = BalanceVisualStateResolver.resolve(
            isConfigured = true,
            hasData = true,
            totalBalance = 0.0,
            lowBalanceThreshold = 5.0f,
            isAvailable = false,
            hasError = false,
            isMasked = false,
        )
        assertEquals(BalanceStatusKind.UNAVAILABLE, unavailableState.status)
        assertTrue(unavailableState.isStatusDanger)
        assertFalse(unavailableState.isHeroAmountDanger)
    }

    @Test
    fun configuredWithoutDataStaysNormal() {
        val pendingState = BalanceVisualStateResolver.resolve(
            isConfigured = true,
            hasData = false,
            totalBalance = null,
            lowBalanceThreshold = 5.0f,
            isAvailable = true,
            hasError = false,
            isMasked = false,
        )

        assertEquals(BalanceStatusKind.NORMAL, pendingState.status)
        assertFalse(pendingState.isStatusDanger)
        assertFalse(pendingState.isHeroAmountDanger)
    }
}
