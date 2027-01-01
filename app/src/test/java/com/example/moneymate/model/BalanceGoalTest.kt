package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class BalanceGoalTest {

    private val goal = BalanceGoal(1_000_000, day(8, hour = 1))

    @Test
    fun missingMoneyIsSpreadOverTheDaysLeft() {
        assertEquals(7, goal.daysLeft(day(1, hour = 23)))
        // 360.000 / 7 = 51.428, dibulatkan ke atas agar targetnya pasti tercapai.
        assertEquals(51_500L, goal.neededPerDay(640_000, day(1)))
        assertEquals(360_000L, goal.neededPerDay(640_000, day(8)))
        assertEquals(0L, goal.neededPerDay(1_200_000, day(1)))
    }

    @Test
    fun percentStaysBetweenZeroAndHundred() {
        assertEquals(64, goal.percent(640_000))
        assertEquals(99, goal.percent(999_999))
        assertEquals(100, goal.percent(1_500_000))
        assertEquals(0, goal.percent(-20_000))
    }

    @Test
    fun overdueStartsTheDayAfter() {
        assertFalse(goal.isOverdue(day(8, hour = 23)))
        assertTrue(goal.isOverdue(day(9, hour = 0)))
    }

    private fun day(day: Int, hour: Int = 12): Date =
        Calendar.getInstance().apply { clear(); set(2027, 0, day, hour, 0) }.time
}
