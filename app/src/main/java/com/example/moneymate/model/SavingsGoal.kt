package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

/**
 * Target tabungan dengan uangnya sendiri. [saved] sudah dikeluarkan dari saldo utama, lihat
 * [walletsOf]. Menabung bukan pengeluaran, jadi tidak masuk ke laporan.
 */
data class SavingsGoal(
    val id: String = "",
    val name: String,
    val target: Long,
    val saved: Long = 0,
    val dueDate: Date? = null
) {
    val isReached: Boolean
        get() = saved >= target

    val remaining: Long
        get() = (target - saved).coerceAtLeast(0)

    /** Dibulatkan ke bawah, agar 100 hanya muncul jika target benar-benar tercapai. */
    val percent: Int
        get() = if (isReached) 100 else (saved * 100 / target).toInt()

    fun isOverdue(today: Date): Boolean =
        !isReached && dueDate != null && dueDate < today && !Dates.isSameDay(dueDate, today)

    /** Uang yang perlu disisihkan per bulan, atau null jika tidak ada tanggal yang dikejar. */
    fun neededPerMonth(today: Date): Long? {
        if (dueDate == null || isReached || isOverdue(today)) return null
        val months = Dates.monthsBetween(today, dueDate).coerceAtLeast(1)
        return (remaining + months - 1) / months
    }
}

/** Yang belum tercapai lebih dulu, lalu yang tanggalnya paling dekat. */
fun List<SavingsGoal>.sortedByUrgency(): List<SavingsGoal> = sortedWith(
    compareBy<SavingsGoal> { it.isReached }
        .thenBy(nullsLast()) { it.dueDate }
        .thenBy { it.name.lowercase() }
)
