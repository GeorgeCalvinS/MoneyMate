package com.example.moneymate.data

import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.SplitMethod
import com.example.moneymate.model.withReceipt
import com.example.moneymate.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar

class ReceiptParserTest {

    private val now: Date = GregorianCalendar(2026, Calendar.DECEMBER, 28, 15, 30).time

    private fun json(
        items: String = """{"name":"Nasi Goreng","quantity":2,"lineTotal":50000}""",
        date: String = "2026-12-14",
        discount: Long = 0,
        service: Long = 0,
        tax: Long = 0,
        total: Long = 50_000,
        isReceipt: Boolean = true
    ) = """{"isReceipt":$isReceipt,"shop":" Warung Bu Tini ","date":"$date","items":[$items],
        "discount":$discount,"service":$service,"tax":$tax,"total":$total}"""

    private fun problemOf(text: String): ScanProblem =
        assertThrows(ScanException::class.java) { ReceiptParser.parse(text, now) }.problem

    @Test
    fun `membaca struk lengkap`() {
        val receipt = ReceiptParser.parse(
            json(discount = 5_000, service = 2_250, tax = 4_725, total = 51_975), now
        )
        assertEquals("Warung Bu Tini", receipt.shop)
        assertEquals(listOf(BillItem("Nasi Goreng", 25_000, 2)), receipt.items)
        assertEquals("Senin, 14 Desember 2026", Dates.fullDayLabel(receipt.date))
        assertEquals(51_975, receipt.total)
        assertEquals(0, receipt.difference)
    }

    @Test
    fun `harga yang tidak habis dibagi tetap utuh`() {
        val item = """{"name":"Permen","quantity":3,"lineTotal":10000}"""
        val receipt = ReceiptParser.parse(json(item, total = 10_000), now)
        assertEquals(listOf(BillItem("3 Permen", 10_000)), receipt.items)
    }

    @Test
    fun `pajak yang sudah termasuk di harga tidak dihitung dua kali`() {
        val receipt = ReceiptParser.parse(json(tax = 4_955), now)
        assertEquals(0, receipt.tax)
        assertEquals(0, receipt.difference)
    }

    @Test
    fun `pembulatan masuk ke diskon atau service`() {
        assertEquals(22, ReceiptParser.parse(json(total = 49_978), now).discount)
        assertEquals(50, ReceiptParser.parse(json(total = 50_050), now).service)
    }

    @Test
    fun `selisih besar dibiarkan agar diperiksa pengguna`() {
        assertEquals(12_000, ReceiptParser.parse(json(total = 62_000), now).difference)
    }

    @Test
    fun `total yang kosong dihitung dari menu`() {
        assertEquals(50_000, ReceiptParser.parse(json(total = 0), now).total)
    }

    @Test
    fun `tanggal yang tidak masuk akal diganti hari ini`() {
        listOf("", "14/12/2026", "2026-02-31", "2027-01-05").forEach {
            assertEquals(it, now, ReceiptParser.parse(json(date = it), now).date)
        }
    }

    @Test
    fun `angka negatif dan menu tanpa harga diabaikan`() {
        val items = """{"name":"Bonus","quantity":1,"lineTotal":0},
            {"name":"Teh","quantity":0,"lineTotal":5000}"""
        val receipt = ReceiptParser.parse(json(items, discount = -9, total = 5_000), now)
        assertEquals(listOf(BillItem("Teh", 5_000)), receipt.items)
        assertEquals(0, receipt.discount)
    }

    @Test
    fun `foto yang bukan struk ditolak`() {
        assertEquals(ScanProblem.NOT_A_RECEIPT, problemOf(json(isReceipt = false)))
        assertEquals(ScanProblem.NOT_A_RECEIPT, problemOf(json(items = "", total = 0)))
        assertEquals(ScanProblem.BUSY, problemOf("maaf, saya tidak bisa"))
    }

    @Test
    fun `struk mengisi split bill`() {
        val bill = SplitBill(date = now, people = listOf(BillPerson(BillPerson.OWNER_ID, "Budi")))

        val perItem = bill.withReceipt(ReceiptParser.parse(json(tax = 5_000, total = 55_000), now))
        assertEquals(SplitMethod.ITEMS, perItem.method)
        assertEquals(55_000, perItem.total)

        val totalOnly = bill.withReceipt(ReceiptParser.parse(json(items = "", total = 30_000), now))
        assertEquals(SplitMethod.EQUAL, totalOnly.method)
        assertEquals(30_000, totalOnly.total)
    }
}
