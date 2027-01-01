package com.example.moneymate.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Memakai Calendar karena java.time baru tersedia mulai Android 8, sedangkan minSdk kita 24. */
object Dates {

    private const val MILLIS_PER_DAY = 86_400_000L

    private val indonesian: Locale = Locale.forLanguageTag("id-ID")
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    /** Contoh: 2026-12. Dipakai untuk mengelompokkan transaksi per bulan. */
    fun monthKey(date: Date): String = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(date)

    /** Contoh: 2026-12-28. */
    fun dayKey(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date)

    /** Contoh: Desember 2026. */
    fun monthLabel(date: Date): String = SimpleDateFormat("MMMM yyyy", indonesian).format(date)

    /** Contoh: Des. */
    fun shortMonthLabel(date: Date): String = SimpleDateFormat("MMM", indonesian).format(date)

    /** Contoh: 28 Des 2026. */
    fun shortDayLabel(date: Date): String =
        SimpleDateFormat("d MMM yyyy", indonesian).format(date)

    /** Contoh: 31 Des. */
    fun dayAndMonthLabel(date: Date): String = SimpleDateFormat("d MMM", indonesian).format(date)

    /** Contoh: Senin, 28 Desember 2026. */
    fun fullDayLabel(date: Date): String =
        SimpleDateFormat("EEEE, d MMMM yyyy", indonesian).format(date)

    fun isSameDay(first: Date, second: Date): Boolean = dayFields(first) == dayFields(second)

    fun dayBefore(date: Date): Date =
        Calendar.getInstance().apply { time = date; add(Calendar.DAY_OF_YEAR, -1) }.time

    fun endOfMonth(date: Date): Date = Calendar.getInstance().apply {
        time = date
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
    }.time

    /** Tanggalnya disesuaikan jika tidak ada di bulan itu, misalnya 31 menjadi 30. */
    fun plusMonths(date: Date, months: Int): Date =
        Calendar.getInstance().apply { time = date; add(Calendar.MONTH, months) }.time

    /** Seperti di atas, tetapi kembali ke tanggal [day] jika tanggal itu ada di bulannya. */
    fun plusMonths(date: Date, months: Int, day: Int): Date = Calendar.getInstance().apply {
        time = date
        add(Calendar.MONTH, months)
        set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
    }.time

    fun dayOfMonth(date: Date): Int = dayFields(date).third

    /** Hari yang sama, tepat pada pukul [hour]. */
    fun atHour(date: Date, hour: Int): Date {
        val (year, month, day) = dayFields(date)
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0)
        }.time
    }

    /** Selisih bulan kalender, tanpa melihat tanggalnya. Contoh: 31 Des ke 1 Feb adalah 2. */
    fun monthsBetween(from: Date, to: Date): Int {
        val (fromYear, fromMonth) = dayFields(from)
        val (toYear, toMonth) = dayFields(to)
        return (toYear - fromYear) * 12 + (toMonth - fromMonth)
    }

    /** Selisih hari kalender, tanpa melihat jamnya. Negatif jika [to] sudah lewat. */
    fun daysBetween(from: Date, to: Date): Int =
        ((toPickerMillis(to) - toPickerMillis(from)) / MILLIS_PER_DAY).toInt()

    /** MaterialDatePicker membaca tanggal sebagai tengah malam UTC, bukan waktu setempat. */
    fun toPickerMillis(date: Date): Long {
        val (year, month, day) = dayFields(date)
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day)
        }.timeInMillis
    }

    /** Kebalikan dari [toPickerMillis], dengan jam yang diambil dari [timeOfDay]. */
    fun fromPickerMillis(millis: Long, timeOfDay: Date): Date {
        val picked = Calendar.getInstance(utc).apply { timeInMillis = millis }
        return Calendar.getInstance().apply {
            time = timeOfDay
            set(
                picked.get(Calendar.YEAR),
                picked.get(Calendar.MONTH),
                picked.get(Calendar.DAY_OF_MONTH)
            )
        }.time
    }

    private fun dayFields(date: Date): Triple<Int, Int, Int> {
        val calendar = Calendar.getInstance().apply { time = date }
        return Triple(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }
}
