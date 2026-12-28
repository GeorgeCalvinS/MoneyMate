package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillInviteTest {

    private val id = "Ab12Cd34Ef56Gh78Ij90"

    @Test
    fun findsTheBillInAQrCodeOrMessage() {
        listOf(id, " $id\n", BillInvite.qrText(id), "Split Bill Warung\nTotal Rp 10.000\n\n$id")
            .forEach { assertEquals(id, BillInvite.billIdIn(it)) }
    }

    @Test
    fun rejectsOtherCodes() {
        listOf("", "halo", "https://example.com/menu", id + "x", id.dropLast(1))
            .forEach { assertNull(it, BillInvite.billIdIn(it)) }
    }
}
