package com.example.moneymate.data

import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.SplitMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class SplitBillRepositoryTest {

    private val bill = SplitBill(
        id = "b1",
        ownerId = "uid-budi",
        memberIds = listOf("uid-budi", "uid-ana"),
        shop = "Warung",
        date = Date(1_798_440_000_000),
        categoryId = "mahasiswa_makan",
        method = SplitMethod.ITEMS,
        people = listOf(
            BillPerson(BillPerson.OWNER_ID, "Budi", 10_000),
            BillPerson("ana", "Ana", 20_000, paidAt = Date(1_798_440_500_000))
        ),
        payerId = BillPerson.OWNER_ID,
        items = listOf(BillItem("Sate", 10_000, 3, mapOf(BillPerson.OWNER_ID to 1, "ana" to 2))),
        discount = 3_000,
        service = 1_000,
        tax = 2_000,
        isTaxAuto = true,
        total = 30_000
    )
    private val saved = SplitBillRepository.details(bill) +
        mapOf("ownerId" to bill.ownerId, "memberIds" to bill.memberIds)

    @Test
    fun savedBillIsReadBackUnchanged() {
        assertEquals(bill, SplitBillRepository.parse("b1", saved))
    }

    @Test
    fun savingDetailsNeverTouchesAccess() {
        val fields = SplitBillRepository.details(bill).keys

        assertEquals(emptySet<String>(), fields intersect setOf("ownerId", "memberIds"))
    }

    @Test
    fun incompleteDataIsSkipped() {
        listOf("ownerId", "shop", "date", "method", "payerId", "total").forEach { field ->
            assertNull(field, SplitBillRepository.parse("b1", saved - field))
        }
    }
}
