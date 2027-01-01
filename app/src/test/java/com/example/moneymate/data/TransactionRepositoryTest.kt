package com.example.moneymate.data

import com.example.moneymate.model.Currency
import com.example.moneymate.model.CurrencyAmount
import com.example.moneymate.model.MoneyDirection
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class TransactionRepositoryTest {

    private val lunch = Transaction(
        id = "a",
        type = TransactionType.EXPENSE,
        amount = 25_000,
        categoryId = "mahasiswa_makan",
        date = Date(1_798_440_000_000),
        note = "Makan siang"
    )

    @Test
    fun savedTransactionIsReadBackUnchanged() {
        val bill = lunch.copy(spendAmount = 10_000, shop = "Warung", billId = "b1")
        val abroad = lunch.copy(original = CurrencyAmount(Currency.USD, 154))

        listOf(lunch, bill, abroad).forEach {
            assertEquals(it, TransactionRepository.parse("a", TransactionRepository.toMap(it)))
        }
    }

    @Test
    fun incompleteDataIsSkipped() {
        val data = TransactionRepository.toMap(lunch)

        listOf("type", "amount", "spendAmount", "direction", "date").forEach { field ->
            assertNull(field, TransactionRepository.parse("a", data - field))
        }
    }

    @Test
    fun balanceFollowsDirectionAndOnlyExpensesAreSpending() {
        val income = Transaction(
            type = TransactionType.INCOME, amount = 100, categoryId = "", date = Date()
        )
        val paidBack = Transaction(
            type = TransactionType.SETTLEMENT,
            amount = 30,
            direction = MoneyDirection.IN,
            categoryId = "",
            date = Date()
        )

        assertEquals(-25_000, lunch.balanceChange)
        assertEquals(25_000, lunch.spendAmount)
        assertEquals(100, income.balanceChange)
        assertEquals(0, income.spendAmount)
        assertEquals(30, paidBack.balanceChange)
        assertEquals(0, paidBack.spendAmount)
    }
}
