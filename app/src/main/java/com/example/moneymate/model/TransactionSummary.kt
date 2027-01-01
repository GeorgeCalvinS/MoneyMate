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

/** Uang yang boleh dipakai per hari sampai [until], agar targetnya tetap tercapai. */
data class DailyAllowance(val amount: Long, val until: Date)

/**
 * Membagi [balance] sampai akhir bulan. Jika ada [goal] yang masih berjalan, uang untuk target
 * itu disisihkan dulu dan sisanya dibagi sampai tanggalnya. Hari ini ikut dihitung, dan hasilnya
 * dibulatkan ke bawah ke kelipatan Rp 100.
 *
 * [budgetLeft] adalah sisa anggaran bulan ini. Jika batas dari anggaran lebih kecil, itu yang dipakai.
 */
fun dailyAllowance(
    balance: Long,
    today: Date,
    goal: BalanceGoal? = null,
    budgetLeft: Long? = null
): DailyAllowance {
    val activeGoal = goal?.takeUnless { it.isOverdue(today) }
    val until = activeGoal?.dueDate ?: Dates.endOfMonth(today)
    val free = (balance - (activeGoal?.amount ?: 0)).coerceAtLeast(0)
    val fromBalance = perDay(free, today, until)
    val fromBudget = budgetLeft?.let {
        perDay(it.coerceAtLeast(0), today, Dates.endOfMonth(today))
    }
    return listOfNotNull(fromBalance, fromBudget).minBy { it.amount }
}

private fun perDay(money: Long, today: Date, until: Date): DailyAllowance {
    val days = Dates.daysBetween(today, until) + 1
    return DailyAllowance(money / days / 100 * 100, until)
}
