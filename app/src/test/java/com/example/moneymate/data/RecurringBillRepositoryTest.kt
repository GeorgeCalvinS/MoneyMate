package com.example.moneymate.data

import com.example.moneymate.model.BillCycle
import com.example.moneymate.model.RecurringBill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class RecurringBillRepositoryTest {

    private val bill = RecurringBill(
        id = "a", name = "Netflix", amount = 65_000, categoryId = "mahasiswa_hiburan",
        cycle = BillCycle.YEARLY, dueDate = Date(1_800_000_000_000), dueDay = 31
    )

    @Test
    fun savedBillIsReadBackUnchanged() {
        // Firestore membaca semua angka bulat sebagai Long.
        val data = RecurringBillRepository.toMap(bill) + ("dueDay" to 31L)
        assertEquals(bill, RecurringBillRepository.parse("a", data))
    }

    @Test
    fun incompleteBillIsSkipped() {
        val data = RecurringBillRepository.toMap(bill)
        assertNull(RecurringBillRepository.parse("a", data - "dueDate"))
        assertNull(RecurringBillRepository.parse("a", data + ("cycle" to "weekly")))
    }
}
