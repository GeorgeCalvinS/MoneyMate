package com.example.moneymate.data

import com.example.moneymate.model.Currency
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Date

class ExchangeRateRepositoryTest {

    @Test
    fun readsRatesAsRupiahPerUnit() {
        val response = ExchangeRateRepository.parse(
            """{"result":"success","time_last_update_unix":1767225751,
            "time_next_update_unix":1767312871,"base_code":"USD",
            "rates":{"USD":1,"IDR":16240,"EUR":0.8,"JPY":160,"VND":26000}}"""
        )
        assertEquals(16_240.0, response.rates.rupiahPerUnit[Currency.USD]!!, 0.001)
        assertEquals(20_300.0, response.rates.rupiahPerUnit[Currency.EUR]!!, 0.001)
        assertEquals(101.5, response.rates.rupiahPerUnit[Currency.JPY]!!, 0.001)
        assertNull(response.rates.rupiahPerUnit[Currency.GBP])
        assertEquals(Date(1_767_312_871_000), response.nextUpdate)
    }

    @Test
    fun rejectsErrors() {
        assertThrows(JSONException::class.java) {
            ExchangeRateRepository.parse("""{"result":"error","error-type":"quota-reached"}""")
        }
    }
}
