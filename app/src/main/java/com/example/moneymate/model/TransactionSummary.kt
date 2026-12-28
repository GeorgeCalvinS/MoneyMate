package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

/** [balance] dari semua transaksi, sedangkan [income] dan [expense] hanya untuk satu bulan. */
data class TransactionSummary(
    val balance: Long,
    val income: Long,
    val expense: Long
) {
    /** Pemasukan bulan ini yang sudah terpakai dalam persen, atau null jika belum ada pemasukan. */
    val spentPercent: Int?
        get() = if (income > 0) (expense * 100 / income).toInt() else null

    companion object {
        fun of(transactions: List<Transaction>, month: Date): TransactionSummary {
            val monthKey = Dates.monthKey(month)
            val inMonth = transactions.filter { Dates.monthKey(it.date) == monthKey }
            return TransactionSummary(
                balance = transactions.sumOf { it.balanceChange },
                income = inMonth.sumOf { it.income },
                expense = inMonth.sumOf { it.spendAmount }
            )
        }
    }
}

/**
 * Uang yang boleh dipakai per hari agar [balance] cukup sampai akhir bulan. Hari ini ikut
 * dihitung, dan hasilnya dibulatkan ke bawah ke kelipatan Rp 100.
 */
fun dailyAllowance(balance: Long, today: Date): Long =
    (balance.coerceAtLeast(0) / Dates.daysLeftInMonth(today)) / 100 * 100
