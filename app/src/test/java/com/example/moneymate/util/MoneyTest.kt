package com.example.moneymate.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun formatsRupiahWithDots() {
        assertEquals("Rp 0", Money.format(0))
        assertEquals("Rp 999", Money.format(999))
        assertEquals("Rp 25.000", Money.format(25_000))
        assertEquals("-Rp 1.250.000", Money.format(-1_250_000))
        assertEquals("Rp 100.000.000.000", Money.format(Money.MAX))
    }

    @Test
    fun signShowsTheDirection() {
        assertEquals("+Rp 500", Money.formatSigned(500))
        assertEquals("-Rp 500", Money.formatSigned(-500))
        assertEquals("Rp 0", Money.formatSigned(0))
    }

    @Test
    fun readsWhatItFormats() {
        assertEquals(25_000, Money.parse("Rp 25.000"))
        assertEquals(25_000, Money.parse("025000"))
        assertEquals(0, Money.parse(""))
        assertEquals(999_999_999_999_999, Money.parse("9".repeat(40)))
    }
}
