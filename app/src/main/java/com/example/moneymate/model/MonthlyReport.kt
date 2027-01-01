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

/** Nominal yang masuk laporan [type]. Untuk split bill, hanya bagian sendiri. */
private fun Transaction.countedAs(type: TransactionType): Long =
    if (type == TransactionType.INCOME) income else spendAmount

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
        .mapValues { (_, transactions) -> transactions.sumOf { it.countedAs(type) } }
        .filterValues { it > 0 }
    val total = amounts.values.sum()
    return amounts
        .map { (category, amount) -> CategoryTotal(category, amount, amount.toFloat() / total) }
        .sortedByDescending { it.amount }
}

/** Isi satu kategori dalam satu bulan. [share] sama seperti di [CategoryTotal]. */
data class CategoryDetail(
    val category: Category,
    val transactions: List<Transaction>,
    val total: Long,
    val share: Float
) {
    /** Rata-rata per transaksi, atau 0 jika belum ada transaksinya. */
    val average: Long
        get() = if (transactions.isEmpty()) 0 else total / transactions.size
}

/** Transaksi di balik satu baris dari [categoryTotals], dengan urutan yang sama seperti daftarnya. */
fun List<Transaction>.categoryDetail(
    month: Date,
    type: TransactionType,
    categories: List<Category>,
    categoryId: String
): CategoryDetail {
    val monthKey = Dates.monthKey(month)
    val counted = filter { Dates.monthKey(it.date) == monthKey && it.countedAs(type) > 0 }
    val category = categories.resolve(categoryId)
    val inCategory = counted.filter { categories.resolve(it.categoryId) == category }
    val total = inCategory.sumOf { it.countedAs(type) }
    val totalOfAll = counted.sumOf { it.countedAs(type) }
    return CategoryDetail(
        category = category,
        transactions = inCategory,
        total = total,
        share = if (totalOfAll > 0) total.toFloat() / totalOfAll else 0f
    )
}
