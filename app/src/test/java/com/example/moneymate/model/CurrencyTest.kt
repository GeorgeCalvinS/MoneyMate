package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class CurrencyTest {

    private val dollarHome = HomeCurrency(Currency.USD, 16_240.0)
    private val rates = ExchangeRates(
        mapOf(Currency.IDR to 1.0, Currency.USD to 16_240.0, Currency.EUR to 19_000.0), Date()
    )

    @Test
    fun formatsCentsWithAComma() {
        assertEquals("US$ 1.250,50", Currency.USD.format(125_050))
        assertEquals("-US$ 0,05", Currency.USD.format(-5))
        assertEquals("¥ 1.500", Currency.JPY.format(1_500))
        assertEquals("+Rp 25.000", Currency.IDR.formatSigned(25_000))
    }

    @Test
    fun readsWhatItFormats() {
        assertEquals(125_050L, Currency.USD.parse(Currency.USD.group(125_050)))
        assertEquals(1_000L, Currency.USD.parse("10"))
        assertEquals(1_050L, Currency.USD.parse("10,5"))
        assertEquals(1_055L, Currency.USD.parse("10,559"))
        assertEquals(25_000L, Currency.IDR.parse("25.000"))
        assertEquals(0L, Currency.USD.parse(""))
    }

    @Test
    fun keepsTheCommaWhileTyping() {
        assertEquals("1.234,", Currency.USD.formatInput("1234,"))
        assertEquals("1.234,5", Currency.USD.formatInput("1.234,5"))
        assertEquals("0,", Currency.USD.formatInput(","))
        assertEquals("0,05", Currency.USD.formatInput("0,057"))
        assertEquals("1.234", Currency.IDR.formatInput("01234"))
        assertEquals("", Currency.USD.formatInput("0"))
    }

    @Test
    fun axisLabelsAreShort() {
        assertEquals("0,5", Currency.USD.compact(50))
        assertEquals("25", Currency.USD.compact(2_500))
        assertEquals("2 rb", Currency.USD.compact(200_000))
        assertEquals("25 rb", Currency.IDR.compact(25_000))
    }

    /** Sen yang diketik tidak boleh berubah setelah disimpan sebagai Rupiah utuh. */
    @Test
    fun amountsSurviveTheRupiahLedger() {
        val lowestRates = mapOf(
            Currency.USD to 15_000.3, Currency.INR to 170.7, Currency.JPY to 95.2,
            Currency.KRW to 10.9, Currency.TWD to 480.1, Currency.PHP to 260.9
        )
        lowestRates.forEach { (currency, rate) ->
            val home = HomeCurrency(currency, rate)
            (0L..3_000L).forEach { assertEquals(it, home.fromRupiah(home.toRupiah(it))) }
        }
    }

    @Test
    fun foreignAmountIsConvertedWithTheLatestRate() {
        val perUnit = rates.rupiahPer(Currency.USD, HomeCurrency.RUPIAH)!!
        assertEquals(170_520L, rupiahOf(1_050, Currency.USD, perUnit))
        assertNull(rates.rupiahPer(Currency.THB, HomeCurrency.RUPIAH))

        // Kurs utama dikunci di 15.000, tetapi EUR 1 tetap bernilai 19.000 / 16.240 dolar.
        val lockedHome = HomeCurrency(Currency.USD, 15_000.0)
        val rupiah = rupiahOf(100, Currency.EUR, rates.rupiahPer(Currency.EUR, lockedHome)!!)
        assertEquals("US$ 1,17", lockedHome.format(rupiah))
    }

    @Test
    fun transactionShowsOriginalAndConvertedAmount() {
        val lunch = Transaction(
            type = TransactionType.EXPENSE, amount = 170_520, categoryId = "makan", date = Date(),
            original = CurrencyAmount(Currency.USD, 1_050)
        )
        assertEquals("-Rp 170.520", HomeCurrency.RUPIAH.formatSigned(lunch))
        assertEquals("-US$ 10,50", HomeCurrency.RUPIAH.formatOriginal(lunch))
        // Jika dolar menjadi mata uang utama, nominalnya kembali persis seperti yang diketik.
        assertEquals("-US$ 10,50", HomeCurrency(Currency.USD, 16_900.0).formatSigned(lunch))
        assertNull(dollarHome.formatOriginal(lunch))

        val oldRupiah = lunch.copy(amount = 16_240, original = null)
        assertEquals("-US$ 1,00", dollarHome.formatSigned(oldRupiah))
        assertEquals("-Rp 16.240", dollarHome.formatOriginal(oldRupiah))
        assertNull(HomeCurrency.RUPIAH.formatOriginal(oldRupiah))
    }
}
