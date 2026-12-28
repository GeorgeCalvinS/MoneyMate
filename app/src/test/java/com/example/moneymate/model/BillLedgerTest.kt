package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class BillLedgerTest {

    private val date = Date(1_000)
    private val paidAt = Date(2_000)
    private val bill = SplitBill(
        id = "b1",
        ownerId = "uid-budi",
        shop = "Warung",
        date = date,
        people = listOf(
            BillPerson(BillPerson.OWNER_ID, "Budi", 34_650),
            BillPerson("ana", "Ana", 38_115),
            BillPerson("ben", "Ben", 31_185)
        ),
        total = 103_950
    )

    private fun List<Transaction>.balance() = sumOf { it.balanceChange }
    private fun List<Transaction>.spent() = sumOf { it.spendAmount }

    @Test
    fun payingForFriendsOnlyCountsOwnShareAsSpending() {
        val mine = bill.transactionsFor(BillPerson.OWNER_ID)

        assertEquals(-103_950L, mine.balance())
        assertEquals(34_650L, mine.spent())
    }

    @Test
    fun beingPaidBackIsNotIncome() {
        val mine = bill.withPaid("ana", paidAt).transactionsFor(BillPerson.OWNER_ID)

        assertEquals(-103_950L + 38_115, mine.balance())
        assertEquals(34_650L, mine.spent())
        assertEquals(0L, mine.sumOf { it.income })
    }

    @Test
    fun whenAFriendPaidTheBalanceDropsOnlyAfterPayingBack() {
        val paidByAna = bill.copy(payerId = "ana")
        val before = paidByAna.transactionsFor(BillPerson.OWNER_ID)
        val after = paidByAna.withPaid(BillPerson.OWNER_ID, paidAt)
            .transactionsFor(BillPerson.OWNER_ID)

        assertEquals(0L, before.balance())
        assertEquals(34_650L, before.spent())
        assertEquals(-34_650L, after.balance())
        assertEquals(34_650L, after.spent())
    }

    @Test
    fun otherPeoplesDebtsStayOutOfMyLedger() {
        val paidByAna = bill.copy(payerId = "ana").withPaid("ben", paidAt)

        assertEquals(1, paidByAna.transactionsFor(BillPerson.OWNER_ID).size)
    }

    @Test
    fun savedLedgerNeedsNoChanges() {
        val saved = bill.withPaid("ana", paidAt).transactionsFor(BillPerson.OWNER_ID)
        val changes = bill.withPaid("ana", paidAt).ledgerChanges("uid-budi", saved)

        assertEquals(LedgerChanges(emptyList(), emptyList()), changes)
    }

    @Test
    fun cancelingAPaymentDeletesOnlyThatTransaction() {
        val saved = bill.withPaid("ana", paidAt).transactionsFor(BillPerson.OWNER_ID)

        assertEquals(
            LedgerChanges(emptyList(), listOf("bill_b1_ana")),
            bill.ledgerChanges("uid-budi", saved)
        )
    }

    @Test
    fun friendsAreRecordedOnlyAfterChoosingWhoTheyAre() {
        val otherTransaction = Transaction(
            id = "t1", type = TransactionType.EXPENSE, amount = 5_000, categoryId = "", date = date
        )
        val before = bill.ledgerChanges("uid-ana", listOf(otherTransaction))
        assertTrue(before.toSave.isEmpty() && before.toDelete.isEmpty())

        val chosen = bill.transactionsFor("ana") + otherTransaction
        val after = bill.withPaid("ana", paidAt).ledgerChanges("uid-ana", chosen)

        assertEquals(listOf("bill_b1_ana"), after.toSave.map { it.id })
        assertEquals(-38_115L, after.toSave.balance())
        assertTrue(after.toDelete.isEmpty())
    }
}
