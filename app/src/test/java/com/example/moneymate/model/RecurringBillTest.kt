package com.example.moneymate.model

import com.example.moneymate.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class RecurringBillTest {

    private val kos = RecurringBill(
        id = "kos", name = "Kos", amount = 900_000, categoryId = "mahasiswa_kos",
        dueDate = date(2027, 1, 31)
    )

    @Test
    fun billOnThe31stReturnsToThe31stAfterFebruary() {
        val february = kos.copy(dueDate = kos.nextDueDate)
        val march = february.copy(dueDate = february.nextDueDate)

        assertEquals("2027-02-28", Dates.dayKey(february.dueDate))
        assertEquals("2027-03-31", Dates.dayKey(march.dueDate))
        assertEquals("2027-04-30", Dates.dayKey(march.nextDueDate))
    }

    @Test
    fun yearlyBillReturnsNextYear() {
        val domain = kos.copy(cycle = BillCycle.YEARLY, dueDate = date(2028, 2, 29), dueDay = 29)
        assertEquals("2029-02-28", Dates.dayKey(domain.nextDueDate))
    }

    @Test
    fun yearlyBillIsSpreadOverTwelveMonths() {
        assertEquals(900_000, kos.monthlyCost)
        assertEquals(10_000, kos.copy(amount = 120_000, cycle = BillCycle.YEARLY).monthlyCost)
        assertEquals(10_001, kos.copy(amount = 120_001, cycle = BillCycle.YEARLY).monthlyCost)
    }

    @Test
    fun billIsNotOverdueOnItsDueDate() {
        assertEquals(1, kos.daysLeft(date(2027, 1, 30, hour = 23)))
        assertFalse(kos.isOverdue(date(2027, 1, 31, hour = 23)))
        assertTrue(kos.isOverdue(date(2027, 2, 1, hour = 1)))
    }

    @Test
    fun remindersComeTheDayBeforeAndOnTheDay() {
        val bills = listOf(kos)
        assertEquals(date(2027, 1, 30, hour = 9), bills.nextReminder(date(2027, 1, 1)))
        assertEquals(
            date(2027, 1, 31, hour = 9), bills.nextReminder(date(2027, 1, 30, hour = 9))
        )
        assertNull(bills.nextReminder(date(2027, 1, 31, hour = 9)))
    }

    @Test
    fun nearestBillIsRemindedFirst() {
        val netflix = kos.copy(id = "netflix", dueDate = date(2027, 1, 5))
        assertEquals(
            date(2027, 1, 4, hour = 9), listOf(kos, netflix).nextReminder(date(2027, 1, 1))
        )
    }

    @Test
    fun missedReminderStillShowsUnlessTheBillIsOverdue() {
        val bills = listOf(kos)
        val before = date(2027, 1, 29)

        // Alarmnya boleh terlambat, misalnya karena HP mati pada pukul 9.
        assertEquals(bills, bills.toRemind(since = before, now = date(2027, 1, 30, hour = 15)))
        assertEquals(bills, bills.toRemind(since = before, now = date(2027, 1, 31, hour = 7)))
        assertTrue(bills.toRemind(since = before, now = date(2027, 2, 1)).isEmpty())
        // Yang sudah diingatkan tidak muncul dua kali.
        assertTrue(
            bills.toRemind(
                since = date(2027, 1, 30, hour = 9), now = date(2027, 1, 30, hour = 15)
            ).isEmpty()
        )
    }

    private fun date(year: Int, month: Int, day: Int, hour: Int = 12): Date =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, 0)
        }.time
}
