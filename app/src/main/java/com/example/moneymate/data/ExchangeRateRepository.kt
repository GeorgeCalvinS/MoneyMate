package com.example.moneymate.data

import android.content.Context
import androidx.core.content.edit
import com.example.moneymate.model.Currency
import com.example.moneymate.model.ExchangeRates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date

/**
 * Kurs harian gratis dari ExchangeRate-API, tanpa akun dan tanpa kunci. Kurs terakhir disimpan di
 * HP, jadi tetap bisa dipakai saat offline. Syaratnya, sumbernya disebut di aplikasi.
 */
class ExchangeRateRepository(context: Context) {

    private val preferences = context.getSharedPreferences("exchange_rates", Context.MODE_PRIVATE)

    /** Null jika belum pernah berhasil mengambil kurs. */
    suspend fun latest(): ExchangeRates? = withContext(Dispatchers.IO) {
        val saved = preferences.getString(KEY_RESPONSE, null)?.let(::parseOrNull)
        if (saved != null && Date().before(saved.nextUpdate)) return@withContext saved.rates

        val downloaded = try {
            download()
        } catch (_: IOException) {
            null
        }
        val latest = downloaded?.let(::parseOrNull) ?: return@withContext saved?.rates
        preferences.edit { putString(KEY_RESPONSE, downloaded) }
        latest.rates
    }

    private fun download(): String {
        val connection = URL(ADDRESS).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseOrNull(response: String): RateResponse? = try {
        parse(response)
    } catch (_: JSONException) {
        null
    }

    internal data class RateResponse(val rates: ExchangeRates, val nextUpdate: Date)

    companion object {
        // Kurs dengan dasar dolar lebih teliti, karena satu Rupiah terlalu kecil.
        private const val ADDRESS = "https://open.er-api.com/v6/latest/USD"
        private const val TIMEOUT_MILLIS = 10_000
        private const val KEY_RESPONSE = "response"

        @Throws(JSONException::class)
        internal fun parse(response: String): RateResponse {
            val json = JSONObject(response)
            if (json.getString("result") != "success") throw JSONException("Kurs tidak tersedia")
            val perDollar = json.getJSONObject("rates")
            val rupiahPerDollar = perDollar.getDouble(Currency.IDR.name)
            val rupiahPerUnit = Currency.entries.mapNotNull { currency ->
                perDollar.optDouble(currency.name).takeIf { it > 0 }
                    ?.let { currency to rupiahPerDollar / it }
            }.toMap()
            return RateResponse(
                ExchangeRates(
                    rupiahPerUnit,
                    date = Date(json.getLong("time_last_update_unix") * 1000)
                ),
                nextUpdate = Date(json.getLong("time_next_update_unix") * 1000)
            )
        }
    }
}
