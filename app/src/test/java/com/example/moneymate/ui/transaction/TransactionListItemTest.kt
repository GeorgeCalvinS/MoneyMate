package com.example.moneymate.ui.transaction

import com.example.moneymate.model.DefaultCategories
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date

class TransactionListItemTest {

    private val categories = DefaultCategories.forProfile(ProfileType.STUDENT)

    private val dinner = expense("1", "mahasiswa_makan", "Ayam geprek", day(28, 19))
    private val bus = expense("2", "mahasiswa_transportasi", "", day(28, 8))
    private val book = expense("3", "mahasiswa_kuliah", "Buku", day(27, 8)).copy(shop = "Gramedia")
    private val pocketMoney = Transaction(
        id = "4",
        type = TransactionType.INCOME,
        amount = 500_000,
        categoryId = "mahasiswa_uang_saku",
        date = day(27, 7)
    )
    private val all = listOf(dinner, bus, book, pocketMoney)

    @Test
    fun eachDayGetsOneHeader() {
        val items = all.groupedByDay(categories)

        assertEquals(
            listOf("header", "1", "2", "header", "3", "4"),
            items.map {
                when (it) {
                    is TransactionListItem.DayHeader -> "header"
                    is TransactionListItem.Row -> it.transaction.id
                }
            }
        )
    }

    @Test
    fun headerShowsMoneyInMinusMoneyOutOfThatDay() {
        val totals = all.groupedByDay(categories)
            .filterIsInstance<TransactionListItem.DayHeader>()
            .map { it.total }

        assertEquals(listOf(-20_000L, 490_000L), totals)
    }

    @Test
    fun searchLooksAtCategoryNoteAndShop() {
        assertEquals(listOf(dinner), search("GEPREK"))
        assertEquals(listOf(bus), search("transport"))
        assertEquals(listOf(book), search(" gramedia "))
        assertEquals(all, search(""))
        assertEquals(emptyList<Transaction>(), search("tidak ada"))
    }

    @Test
    fun typeFilterWorksTogetherWithSearch() {
        val onlyIncome = TransactionFilter(type = TransactionType.INCOME)

        assertEquals(listOf(pocketMoney), all.matching(onlyIncome, categories))
        assertEquals(
            emptyList<Transaction>(), all.matching(onlyIncome.copy(query = "geprek"), categories)
        )
    }

    private fun search(query: String) = all.matching(TransactionFilter(query), categories)

    private fun expense(id: String, categoryId: String, note: String, date: Date) = Transaction(
        id = id,
        type = TransactionType.EXPENSE,
        amount = 10_000,
        categoryId = categoryId,
        date = date,
        note = note
    )

    private fun day(day: Int, hour: Int): Date =
        Calendar.getInstance().apply { clear(); set(2026, 11, day, hour, 0) }.time
}
