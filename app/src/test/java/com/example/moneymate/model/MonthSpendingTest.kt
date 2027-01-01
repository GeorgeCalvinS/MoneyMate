package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date

class MonthSpendingTest {

    @Test
    fun spendingStartsAgainInANewMonth() {
        val january = MonthSpending(
            "2027-01", expense = 500_000, budget = null, currency = HomeCurrency.RUPIAH
        )
        assertEquals(500_000, january.expenseIn(date(2027, 1, 31)))
        assertEquals(0, january.expenseIn(date(2027, 2, 1)))
        assertEquals(0, january.expenseIn(date(2028, 1, 1)))
    }

    private fun date(year: Int, month: Int, day: Int): Date = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day)
    }.time
}
