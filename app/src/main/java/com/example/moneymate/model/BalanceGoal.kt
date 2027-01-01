package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

/** Saldo utama yang ingin dicapai pada tanggal tertentu, misalnya Rp 1.000.000 pada 8 Januari. */
data class BalanceGoal(val amount: Long, val dueDate: Date) {

    fun isReached(balance: Long): Boolean = balance >= amount

    fun isOverdue(today: Date): Boolean = daysLeft(today) < 0

    /** 0 di hari terakhir, dan negatif jika tanggalnya sudah lewat. */
    fun daysLeft(today: Date): Int = Dates.daysBetween(today, dueDate)

    fun remaining(balance: Long): Long = (amount - balance).coerceAtLeast(0)

    /** Dibulatkan ke bawah, agar 100 hanya muncul jika target benar-benar tercapai. */
    fun percent(balance: Long): Int = when {
        isReached(balance) -> 100
        balance <= 0 -> 0
        else -> (balance * 100 / amount).toInt()
    }

    /** Tambahan saldo per hari yang diperlukan, dibulatkan ke atas ke kelipatan Rp 100. */
    fun neededPerDay(balance: Long, today: Date): Long {
        val days = daysLeft(today).coerceAtLeast(1)
        return (remaining(balance) + days * 100L - 1) / (days * 100L) * 100
    }
}
