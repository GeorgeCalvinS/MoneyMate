package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

/** Pengeluaran satu bulan yang disalin ke HP untuk widget di layar utama. */
data class MonthSpending(
    val monthKey: String,
    val expense: Long,
    val budget: MonthlyBudget?,
    val currency: HomeCurrency
) {
    /** Nol setelah bulannya berganti, walau aplikasinya belum dibuka lagi. */
    fun expenseIn(month: Date): Long = if (Dates.monthKey(month) == monthKey) expense else 0
}
