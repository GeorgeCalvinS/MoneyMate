package com.example.moneymate.model

import com.example.moneymate.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class SavingsGoalTest {

    private val today = day(2026, 12, 28)
    private val laptop = SavingsGoal(
        name = "Laptop", target = 8_000_000, saved = 2_000_000, dueDate = day(2027, 6, 1)
    )

    @Test
    fun percentIsHundredOnlyWhenReached() {
        assertEquals(25, laptop.percent)
        assertEquals(99, laptop.copy(saved = 7_999_999).percent)
        assertEquals(100, laptop.copy(saved = 8_000_000).percent)
        assertEquals(100, laptop.copy(saved = 9_000_000).percent)
        assertEquals(0, laptop.copy(saved = 9_000_000).remaining)
    }

    @Test
    fun monthlyAmountReachesTheTarget() {
        assertEquals(6, Dates.monthsBetween(today, laptop.dueDate!!))
        assertEquals(1_000_000L, laptop.neededPerMonth(today))
        // Dibulatkan ke atas, agar 6 kali setoran pasti cukup.
        assertEquals(1_000_001L, laptop.copy(target = 8_000_001).neededPerMonth(today))
        // Bulan yang sama dihitung sebagai satu bulan.
        assertEquals(6_000_000L, laptop.copy(dueDate = day(2026, 12, 31)).neededPerMonth(today))
    }

    @Test
    fun noMonthlyAmountWithoutADateToReach() {
        assertNull(laptop.copy(dueDate = null).neededPerMonth(today))
        assertNull(laptop.copy(saved = 8_000_000).neededPerMonth(today))
        assertNull(laptop.copy(dueDate = day(2026, 12, 27)).neededPerMonth(today))
    }

    @Test
    fun goalIsNotOverdueOnItsLastDay() {
        assertFalse(laptop.copy(dueDate = day(2026, 12, 28, 1)).isOverdue(today))
        assertTrue(laptop.copy(dueDate = day(2026, 12, 27)).isOverdue(today))
        assertFalse(laptop.copy(dueDate = null).isOverdue(today))
    }

    @Test
    fun unfinishedAndNearestGoalsComeFirst() {
        val reached = laptop.copy(name = "Buku", saved = 8_000_000, dueDate = today)
        val noDate = laptop.copy(name = "Liburan", dueDate = null)
        val soon = laptop.copy(name = "Sepatu", dueDate = day(2027, 1, 5))

        assertEquals(
            listOf(soon, laptop, noDate, reached),
            listOf(reached, noDate, laptop, soon).sortedByUrgency()
        )
    }

    private fun day(year: Int, month: Int, day: Int, hour: Int = 12): Date =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, hour, 0) }.time
}
