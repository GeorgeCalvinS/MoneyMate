package com.example.moneymate.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

class DatesTest {

    private val originalZone = TimeZone.getDefault()

    @Before
    fun useJakartaTime() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))

    @After
    fun restoreZone() = TimeZone.setDefault(originalZone)

    @Test
    fun monthKeyUsesLocalTime() {
        // Pukul 01.00 WIB tanggal 1 Januari masih 31 Desember di UTC.
        assertEquals("2027-01", Dates.monthKey(date(2027, 1, 1, 1)))
        assertEquals("2026-12", Dates.monthKey(date(2026, 12, 31, 23)))
    }

    @Test
    fun labelsAreIndonesian() {
        val date = date(2026, 12, 28, 9)

        assertEquals("Desember 2026", Dates.monthLabel(date))
        assertEquals("28 Des 2026", Dates.shortDayLabel(date))
        assertEquals("Senin, 28 Desember 2026", Dates.fullDayLabel(date))
    }

    @Test
    fun pickerKeepsTheLocalDayAndTime() {
        listOf(date(2026, 12, 28, 1), date(2026, 12, 28, 23)).forEach {
            assertEquals(it, Dates.fromPickerMillis(Dates.toPickerMillis(it), it))
        }
    }

    @Test
    fun sameDayIgnoresTime() {
        val morning = date(2027, 1, 1, 1)

        assertTrue(Dates.isSameDay(morning, date(2027, 1, 1, 23)))
        assertFalse(Dates.isSameDay(morning, date(2026, 12, 31, 23)))
        assertTrue(Dates.isSameDay(Dates.dayBefore(morning), date(2026, 12, 31, 5)))
    }

    @Test
    fun plusMonthsNeverSkipsAMonth() {
        val lastDay = date(2027, 3, 31, 9)

        assertEquals("2027-02", Dates.monthKey(Dates.plusMonths(lastDay, -1)))
        assertEquals("2026-12", Dates.monthKey(Dates.plusMonths(lastDay, -3)))
        assertEquals(-3, Dates.monthsBetween(lastDay, date(2026, 12, 1, 9)))
    }

    private fun date(year: Int, month: Int, day: Int, hour: Int): Date =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, 0)
        }.time
}
