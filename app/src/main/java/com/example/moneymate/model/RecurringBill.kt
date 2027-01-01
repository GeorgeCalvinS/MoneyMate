package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

enum class BillCycle(val key: String, val months: Int) {
    MONTHLY("monthly", 1),
    YEARLY("yearly", 12);

    companion object {
        fun fromKey(key: String?): BillCycle? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Tagihan yang datang lagi setiap bulan atau tahun, misalnya kos dan Netflix. Ini berbeda dari
 * [SplitBill], yang dibagi dengan teman.
 *
 * [dueDate] adalah jatuh tempo berikutnya yang belum dibayar. [dueDay] menyimpan tanggal aslinya,
 * jadi tagihan tanggal 31 kembali ke tanggal 31 setelah melewati Februari.
 */
data class RecurringBill(
    val id: String = "",
    val name: String,
    val amount: Long,
    val categoryId: String,
    val cycle: BillCycle = BillCycle.MONTHLY,
    val dueDate: Date,
    val dueDay: Int = Dates.dayOfMonth(dueDate)
) {
    /** Tagihan tahunan dibagi 12 dan dibulatkan ke atas, agar uangnya pasti cukup. */
    val monthlyCost: Long
        get() = (amount + cycle.months - 1) / cycle.months

    /** Negatif jika jatuh temponya sudah lewat. */
    fun daysLeft(today: Date): Int = Dates.daysBetween(today, dueDate)

    fun isOverdue(today: Date): Boolean = daysLeft(today) < 0

    /** Jatuh tempo setelah yang sekarang dibayar. */
    val nextDueDate: Date
        get() = Dates.plusMonths(dueDate, cycle.months, dueDay)
}

fun List<RecurringBill>.sortedByDueDate(): List<RecurringBill> =
    sortedWith(compareBy<RecurringBill> { it.dueDate }.thenBy { it.name.lowercase() })

/** Pukul berapa pengingatnya muncul. */
private const val REMINDER_HOUR = 9

/** Pengingat muncul sehari sebelum jatuh tempo, lalu sekali lagi pada harinya. */
private val RecurringBill.reminderTimes: List<Date>
    get() = listOf(Dates.dayBefore(dueDate), dueDate).map { Dates.atHour(it, REMINDER_HOUR) }

/** Waktu pengingat berikutnya, atau null jika tidak ada lagi. */
fun List<RecurringBill>.nextReminder(now: Date): Date? =
    flatMap { it.reminderTimes }.filter { it > now }.minOrNull()

/**
 * Tagihan yang pengingatnya jatuh di antara [since] dan [now]. HP bisa mati pada pukul 9, jadi
 * pengingatnya tetap muncul setelah HP menyala, kecuali jatuh temponya sudah lewat.
 */
fun List<RecurringBill>.toRemind(since: Date, now: Date): List<RecurringBill> = filter { bill ->
    !bill.isOverdue(now) && bill.reminderTimes.any { it > since && it <= now }
}
