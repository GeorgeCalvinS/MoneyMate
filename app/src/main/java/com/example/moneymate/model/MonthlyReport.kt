package com.example.moneymate.model

import com.example.moneymate.util.Dates
import java.util.Date

data class MonthTotal(val month: Date, val income: Long, val expense: Long)

/** [share] adalah bagian dari total bulan itu, dari 0 sampai 1. */
data class CategoryTotal(val category: Category, val amount: Long, val share: Float)

/** Total [count] bulan berturut-turut, dari yang paling lama sampai [lastMonth]. */
fun List<Transaction>.monthTotals(lastMonth: Date, count: Int = 6): List<MonthTotal> =
    (count - 1 downTo 0).map { monthsAgo ->
        val month = Dates.plusMonths(lastMonth, -monthsAgo)
        val summary = TransactionSummary.of(this, month)
        MonthTotal(month, summary.income, summary.expense)
    }

/**
 * Total per kategori dalam satu bulan, dari yang terbesar. [type] harus INCOME atau EXPENSE.
 * Jumlah semuanya sama dengan total di [TransactionSummary].
 */
fun List<Transaction>.categoryTotals(
    month: Date,
    type: TransactionType,
    categories: List<Category>
): List<CategoryTotal> {
    val monthKey = Dates.monthKey(month)
    val amounts = filter { Dates.monthKey(it.date) == monthKey }
        .groupBy { categories.resolve(it.categoryId) }
        .mapValues { (_, transactions) ->
            transactions.sumOf { if (type == TransactionType.INCOME) it.income else it.spendAmount }
        }
        .filterValues { it > 0 }
    val total = amounts.values.sum()
    return amounts
        .map { (category, amount) -> CategoryTotal(category, amount, amount.toFloat() / total) }
        .sortedByDescending { it.amount }
}
