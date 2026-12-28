package com.example.moneymate.data

import com.example.moneymate.model.BillItem
import com.example.moneymate.model.Receipt
import com.example.moneymate.util.Money
import org.json.JSONException
import org.json.JSONObject
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Mengubah jawaban JSON dari Gemini menjadi [Receipt]. Jawaban AI tidak langsung dipercaya. */
object ReceiptParser {

    private const val MAX_SHOP_LENGTH = 50
    private const val MAX_ITEM_NAME_LENGTH = 60
    private const val MAX_QUANTITY = 99

    /** [now] dipakai jika tanggal di struk tidak terbaca. */
    fun parse(text: String, now: Date = Date()): Receipt {
        val json = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw ScanException(ScanProblem.BUSY, e)
        }
        val items = json.optJSONArray("items")
        val receipt = Receipt(
            shop = json.optString("shop").trim().take(MAX_SHOP_LENGTH),
            date = parseDate(json.optString("date"), now),
            items = (0 until (items?.length() ?: 0))
                .mapNotNull { items?.optJSONObject(it)?.let(::parseItem) },
            discount = json.money("discount"),
            service = json.money("service"),
            tax = json.money("tax"),
            total = json.money("total")
        ).balanced()
        if (!json.optBoolean("isReceipt") || receipt.total == 0L) {
            throw ScanException(ScanProblem.NOT_A_RECEIPT)
        }
        return receipt
    }

    private fun parseItem(json: JSONObject): BillItem? {
        val name = json.optString("name").trim()
        val lineTotal = json.money("lineTotal")
        if (name.isEmpty() || lineTotal == 0L) return null

        val quantity = json.optInt("quantity", 1).coerceIn(1, MAX_QUANTITY)
        return if (lineTotal % quantity == 0L) {
            BillItem(name.take(MAX_ITEM_NAME_LENGTH), lineTotal / quantity, quantity)
        } else {
            // Misalnya 3 buah seharga 10.000: harga satuannya bukan Rupiah utuh.
            BillItem("$quantity $name".take(MAX_ITEM_NAME_LENGTH), lineTotal)
        }
    }

    private fun JSONObject.money(key: String): Long = optLong(key).coerceIn(0, Money.MAX)

    /** Jamnya diambil dari [now]. Tanggal yang belum terjadi pasti salah terbaca. */
    private fun parseDate(text: String, now: Date): Date {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val day = try {
            Calendar.getInstance().apply { time = format.parse(text) ?: return now }
        } catch (_: ParseException) {
            return now
        }
        val date = Calendar.getInstance().apply {
            time = now
            set(
                day.get(Calendar.YEAR),
                day.get(Calendar.MONTH),
                day.get(Calendar.DAY_OF_MONTH)
            )
        }.time
        return if (date.after(now)) now else date
    }
}
