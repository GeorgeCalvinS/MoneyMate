package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

/** [balance] dari semua transaksi, sedangkan [income] dan [expense] hanya untuk satu bulan. */
data class TransactionSummary(
    val balance: Long,
    val income: Long,
    val expense: Long
) {
    companion object {
        fun of(transactions: List<Transaction>, month: Date): TransactionSummary {
            val monthKey = Dates.monthKey(month)
            val inMonth = transactions.filter { Dates.monthKey(it.date) == monthKey }
            return TransactionSummary(
                balance = transactions.sumOf { it.balanceChange },
                income = inMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = inMonth.sumOf { it.spendAmount }
            )
        }
    }
}
