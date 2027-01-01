package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class MonthlyBudgetTest {

    private val budget = MonthlyBudget(2_000_000)
    private val today = day(2027, 1, 22)

    @Test
    fun theLimitItselfIsNotOverBudget() {
        assertFalse(budget.isOver(2_000_000))
        assertEquals(100, budget.usedPercent(2_000_000))
        assertTrue(budget.isOver(2_000_001))
        assertEquals(-1, budget.remaining(2_000_001))
        assertEquals(99, budget.usedPercent(1_999_999))
    }

    /** 22 sampai 31 Januari adalah 10 hari. */
    @Test
    fun smallerLimitDecidesTheDailyAllowance() {
        val endOfMonth = day(2027, 1, 31)
        assertEquals(
            DailyAllowance(30_000, endOfMonth),
            dailyAllowance(1_000_000, today, budgetLeft = 300_000)
        )
        assertEquals(
            DailyAllowance(10_000, endOfMonth),
            dailyAllowance(100_000, today, budgetLeft = 300_000)
        )
        assertEquals(0, dailyAllowance(1_000_000, today, budgetLeft = -5_000).amount)
    }

    @Test
    fun profileReadsOnlyAPositiveBudget() {
        assertEquals(budget, profileWith(2_000_000L).budget)
        assertNull(profileWith(0L).budget)
        assertNull(profileWith(null).budget)
    }

    private fun profileWith(budget: Long?) =
        UserProfile.fromMap("uid", mapOf(UserProfile.FIELD_BUDGET to budget))

    private fun day(year: Int, month: Int, day: Int): Date =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, 10, 0) }.time
}
