package com.example.mobile_supermarket

import com.example.mobile_supermarket.domain.OrderLine
import com.example.mobile_supermarket.domain.calculateSettlement
import org.junit.Assert.assertEquals
import org.junit.Test

class SettlementTest {
    @Test fun pointsAreRoundedAfterSummingWholeOrder() {
        val cents = calculateSettlement(listOf(OrderLine(1, "A", 1, 99, 0), OrderLine(2, "B", 1, 99, 0)))
        assertEquals(198L, cents.cashCents)
        assertEquals(1L, cents.earned)
    }

    @Test fun pureRedemptionDoesNotEarnPoints() {
        val redemption = calculateSettlement(listOf(OrderLine(1, "A", 2, 0, 300)))
        assertEquals(600L, redemption.spent)
        assertEquals(0L, redemption.earned)
    }
}
