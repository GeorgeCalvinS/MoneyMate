package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Date

class TransactionSummaryTest {

    @Test
    fun balanceCountsEverythingButTotalsCountOneMonth() {
        val transactions = listOf(
            transaction(TransactionType.INCOME, 1_000_000, day(2026, 11, 30)),
            transaction(TransactionType.EXPENSE, 200_000, day(2026, 11, 30)),
            transaction(TransactionType.INCOME, 500_000, day(2026, 12, 1)),
            transaction(TransactionType.EXPENSE, 25_000, day(2026, 12, 28)),
            transaction(TransactionType.EXPENSE, 40_000, day(2025, 12, 28))
        )

        assertEquals(
            TransactionSummary(balance = 1_235_000, income = 500_000, expense = 25_000),
            TransactionSummary.of(transactions, day(2026, 12, 15))
        )
    }

    /** Contoh split bill dari rencana: bayar Rp 103.950, bagian sendiri Rp 34.650. */
    @Test
    fun payingForFriendsIsNotSpending() {
        val today = day(2026, 12, 28)
        val paidForAll = transaction(TransactionType.EXPENSE, 103_950, today)
            .copy(spendAmount = 34_650)
        val paidBack = transaction(TransactionType.SETTLEMENT, 38_115, today)
            .copy(direction = MoneyDirection.IN)

        assertEquals(
            TransactionSummary(balance = -65_835, income = 0, expense = 34_650),
            TransactionSummary.of(listOf(paidForAll, paidBack), today)
        )
    }

    @Test
    fun noTransactionsMeansZero() {
        assertEquals(TransactionSummary(0, 0, 0), TransactionSummary.of(emptyList(), Date()))
    }

    @Test
    fun spentPercentNeedsIncome() {
        assertEquals(79, TransactionSummary(0, income = 2_150_000, expense = 1_700_000).spentPercent)
        assertEquals(150, TransactionSummary(0, income = 100_000, expense = 150_000).spentPercent)
        assertNull(TransactionSummary(0, income = 0, expense = 150_000).spentPercent)
    }

    @Test
    fun dailyAllowanceSpreadsBalanceUntilEndOfMonth() {
        assertEquals(160_000L, dailyAllowance(640_000, day(2026, 12, 28)).amount)
        assertEquals(640_000L, dailyAllowance(640_000, day(2026, 12, 31)).amount)
        // 1.000.000 / 28 = 35.714, dibulatkan ke bawah.
        assertEquals(35_700L, dailyAllowance(1_000_000, day(2027, 2, 1)).amount)
        assertEquals(0L, dailyAllowance(-50_000, day(2026, 12, 28)).amount)
    }

    @Test
    fun dailyAllowanceKeepsMoneyForTheGoal() {
        val goal = BalanceGoal(1_000_000, day(2027, 1, 8))
        val today = day(2027, 1, 1)

        assertEquals(DailyAllowance(100_000, goal.dueDate), dailyAllowance(1_800_000, today, goal))
        assertEquals(0L, dailyAllowance(900_000, today, goal).amount)
        // Target yang sudah lewat tidak menahan uang lagi.
        assertEquals(40_900L, dailyAllowance(900_000, day(2027, 1, 10), goal).amount)
    }

    @Test
    fun savingsLeaveTheMainBalance() {
        val transactions = listOf(
            transaction(TransactionType.INCOME, 2_000_000, day(2027, 1, 1)),
            transaction(TransactionType.EXPENSE, 300_000, day(2027, 1, 1))
        )
        val laptop = SavingsGoal(name = "Laptop", target = 10_000_000, saved = 500_000)

        val wallets = walletsOf(transactions, listOf(laptop))
        assertEquals(Wallets(main = 1_200_000, savings = 500_000), wallets)
        assertEquals(1_700_000L, wallets.total)
        assertEquals(Wallets(1_700_000, 0), walletsOf(transactions, emptyList()))
    }

    private fun transaction(type: TransactionType, amount: Long, date: Date) =
        Transaction(type = type, amount = amount, categoryId = "", date = date)

    private fun day(year: Int, month: Int, day: Int): Date =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, 12, 0) }.time
}
