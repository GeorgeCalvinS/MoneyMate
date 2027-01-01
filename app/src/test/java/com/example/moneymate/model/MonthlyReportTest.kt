package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class MonthlyReportTest {

    private val categories = DefaultCategories.forProfile(ProfileType.STUDENT)
    private val december = day(2026, 12, 28)

    private val transactions = listOf(
        expense("mahasiswa_makan", 30_000, day(2026, 12, 28)),
        expense("mahasiswa_makan", 45_000, day(2026, 12, 2)),
        // Split bill: bayar 100.000 untuk semua, bagian sendiri 25.000.
        expense("mahasiswa_hiburan", 100_000, day(2026, 12, 3)).copy(spendAmount = 25_000),
        Transaction(
            type = TransactionType.SETTLEMENT, amount = 75_000, direction = MoneyDirection.IN,
            categoryId = "", date = day(2026, 12, 4)
        ),
        Transaction(
            type = TransactionType.INCOME, amount = 500_000,
            categoryId = "mahasiswa_uang_saku", date = day(2026, 12, 1)
        ),
        expense("mahasiswa_kos", 900_000, day(2026, 10, 1))
    )

    @Test
    fun categoryDetailMatchesItsRowInTheReport() {
        val row = transactions.categoryTotals(december, TransactionType.EXPENSE, categories)
            .first { it.category.id == "mahasiswa_makan" }
        val detail = transactions.categoryDetail(
            december, TransactionType.EXPENSE, categories, "mahasiswa_makan"
        )

        assertEquals(CategoryTotal(detail.category, detail.total, detail.share), row)
        assertEquals(transactions.take(2), detail.transactions)
        assertEquals(37_500, detail.average)
    }

    @Test
    fun categoryDetailCountsOnlyYourShareOfASplitBill() {
        val detail = transactions.categoryDetail(
            december, TransactionType.EXPENSE, categories, "mahasiswa_hiburan"
        )
        assertEquals(25_000, detail.total)
    }

    @Test
    fun emptyCategoryDetailHasNoAverage() {
        val detail = transactions.categoryDetail(
            december, TransactionType.EXPENSE, categories, "mahasiswa_kos"
        )
        assertEquals(CategoryDetail(detail.category, emptyList(), total = 0, share = 0f), detail)
        assertEquals(0, detail.average)
    }

    @Test
    fun categoriesAreSortedAndAddUpToTheMonthTotal() {
        val totals = transactions.categoryTotals(december, TransactionType.EXPENSE, categories)

        assertEquals(listOf("Makan", "Hiburan"), totals.map { it.category.name })
        assertEquals(listOf(75_000L, 25_000L), totals.map { it.amount })
        assertEquals(listOf(0.75f, 0.25f), totals.map { it.share })
        assertEquals(
            TransactionSummary.of(transactions, december).expense, totals.sumOf { it.amount }
        )
    }

    @Test
    fun incomeIsCountedSeparately() {
        val totals = transactions.categoryTotals(december, TransactionType.INCOME, categories)

        assertEquals(listOf("Uang Saku"), totals.map { it.category.name })
        assertEquals(500_000L, totals.single().amount)
    }

    @Test
    fun deletedCategoriesAreGroupedTogether() {
        val deleted = listOf(expense("x", 1, december), expense("y", 2, december))

        val totals = deleted.categoryTotals(december, TransactionType.EXPENSE, categories)

        assertEquals(3L, totals.single().amount)
    }

    @Test
    fun monthsAreInOrderIncludingEmptyOnes() {
        val totals = transactions.monthTotals(december)

        assertEquals(6, totals.size)
        assertEquals(listOf(0L, 0L, 0L, 900_000L, 0L, 100_000L), totals.map { it.expense })
        assertEquals(500_000L, totals.last().income)
        assertTrue(emptyList<Transaction>().monthTotals(december).all { it.expense == 0L })
    }

    private fun expense(categoryId: String, amount: Long, date: Date) = Transaction(
        type = TransactionType.EXPENSE, amount = amount, categoryId = categoryId, date = date
    )

    private fun day(year: Int, month: Int, day: Int): Date =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, 12, 0) }.time
}
