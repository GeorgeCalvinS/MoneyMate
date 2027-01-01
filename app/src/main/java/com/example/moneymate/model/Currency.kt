package com.example.moneymate.model

import com.example.moneymate.util.Money
import java.util.Date
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Mata uang yang bisa dipakai. Nominalnya selalu Long dalam satuan terkecil, misalnya sen untuk
 * dolar, jadi US$ 10,50 disimpan sebagai 1050.
 */
enum class Currency(val symbol: String, val label: String, val decimals: Int = 2) {
    IDR("Rp", "Rupiah Indonesia", decimals = 0),
    USD("US$", "Dolar Amerika"),
    EUR("€", "Euro"),
    SGD("S$", "Dolar Singapura"),
    MYR("RM", "Ringgit Malaysia"),
    THB("฿", "Baht Thailand"),
    PHP("₱", "Peso Filipina"),
    JPY("¥", "Yen Jepang", decimals = 0),
    KRW("₩", "Won Korea", decimals = 0),
    CNY("CN¥", "Yuan Tiongkok"),
    HKD("HK$", "Dolar Hong Kong"),
    TWD("NT$", "Dolar Taiwan"),
    INR("₹", "Rupee India"),
    AUD("A$", "Dolar Australia"),
    GBP("£", "Pound Inggris"),
    SAR("SAR", "Riyal Saudi");

    /** Banyaknya satuan terkecil dalam satu unit, misalnya 100 sen dalam satu dolar. */
    val minorPerUnit: Long = 10.0.pow(decimals).toLong()

    /** Contoh: US$ 1.250,50 atau -Rp 25.000. */
    fun format(amount: Long): String =
        (if (amount < 0) "-" else "") + "$symbol " + group(abs(amount))

    /** Sama seperti [format], dengan tanda + untuk uang masuk. */
    fun formatSigned(amount: Long): String = (if (amount > 0) "+" else "") + format(amount)

    /** Contoh: 1.250,50, tanpa lambang mata uangnya. */
    fun group(amount: Long): String {
        val units = Money.group(amount / minorPerUnit)
        return if (decimals == 0) units else "$units,${fractionOf(amount)}"
    }

    /** Singkatan untuk sumbu grafik, misalnya 0,5 atau 25 rb. */
    fun compact(amount: Long): String {
        val units = amount / minorPerUnit
        val fraction = if (decimals == 0 || units >= 100) "" else fractionOf(amount).trimEnd('0')
        return Money.compact(units) + if (fraction.isEmpty()) "" else ",$fraction"
    }

    /** Membaca teks yang diketik, atau 0 jika tidak ada angkanya. */
    fun parse(text: String): Long {
        if (decimals == 0) return Money.parse(text)
        val units = Money.parse(text.substringBefore(DECIMAL_MARK)).coerceAtMost(Money.MAX)
        val fraction = fractionTyped(text).padEnd(decimals, '0')
        return units * minorPerUnit + fraction.toLong()
    }

    /** Merapikan teks yang sedang diketik: titik ribuan, dan koma jika ada desimalnya. */
    fun formatInput(text: String): String {
        val hasMark = decimals > 0 && DECIMAL_MARK in text
        val units = Money.parse(if (hasMark) text.substringBefore(DECIMAL_MARK) else text)
        return when {
            hasMark -> Money.group(units) + DECIMAL_MARK + fractionTyped(text)
            units > 0 -> Money.group(units)
            else -> ""
        }
    }

    private fun fractionOf(amount: Long): String =
        (amount % minorPerUnit).toString().padStart(decimals, '0')

    private fun fractionTyped(text: String): String =
        text.substringAfter(DECIMAL_MARK, "").filter(Char::isDigit).take(decimals)

    companion object {
        const val DECIMAL_MARK = ','

        fun fromCode(code: String?): Currency? = entries.firstOrNull { it.name == code }
    }
}

/** [amount] dalam satuan terkecil dari [currency]. */
data class CurrencyAmount(val currency: Currency, val amount: Long)

/**
 * Mata uang utama pilihan pengguna.
 *
 * Semua catatan dihitung dalam Rupiah, lalu ditampilkan dengan [rupiahPerUnit]. Kursnya dikunci
 * saat mata uang ini dipilih, agar saldo tidak berubah sendiri setiap hari.
 */
data class HomeCurrency(val currency: Currency, val rupiahPerUnit: Double) {

    fun fromRupiah(rupiah: Long): Long =
        (rupiah / rupiahPerUnit * currency.minorPerUnit).roundToLong()

    fun toRupiah(amount: Long): Long = rupiahOf(amount, currency, rupiahPerUnit)

    /** Nominal yang diketik dalam mata uang ini. Null untuk Rupiah, karena tidak dikonversi. */
    fun original(amount: Long): CurrencyAmount? =
        CurrencyAmount(currency, amount).takeIf { currency != Currency.IDR }

    fun format(rupiah: Long): String = currency.format(fromRupiah(rupiah))

    fun formatSigned(rupiah: Long): String = currency.formatSigned(fromRupiah(rupiah))

    /** Nominal yang dulu diketik dalam mata uang ini tampil persis seperti aslinya. */
    fun formatSigned(transaction: Transaction): String {
        val original = transaction.original
        return if (original?.currency == currency) {
            currency.formatSigned(transaction.signed(original.amount))
        } else {
            formatSigned(transaction.balanceChange)
        }
    }

    /** Nominal asli dari transaksi dalam mata uang lain, atau null jika mata uangnya sama. */
    fun formatOriginal(transaction: Transaction): String? {
        val original = transaction.original ?: CurrencyAmount(Currency.IDR, transaction.amount)
        if (original.currency == currency) return null
        return original.currency.formatSigned(transaction.signed(original.amount))
    }

    companion object {
        val RUPIAH = HomeCurrency(Currency.IDR, 1.0)
    }
}

/** Kurs terbaru, sebagai jumlah Rupiah untuk satu unit. */
data class ExchangeRates(val rupiahPerUnit: Map<Currency, Double>, val date: Date) {

    /**
     * Rupiah untuk satu unit [currency], dihitung lewat [home]. Dengan begitu hasil konversi di
     * mata uang utama selalu memakai kurs terbaru, walau kurs [home] sendiri sudah dikunci.
     */
    fun rupiahPer(currency: Currency, home: HomeCurrency): Double? {
        val latest = rupiahPerUnit[currency] ?: return null
        val latestHome = rupiahPerUnit[home.currency] ?: return null
        return latest / latestHome * home.rupiahPerUnit
    }
}

/** Paling sedikit Rp 1 jika ada nominalnya, agar tidak tersimpan sebagai nol. */
fun rupiahOf(amount: Long, currency: Currency, rupiahPerUnit: Double): Long =
    (amount * rupiahPerUnit / currency.minorPerUnit).roundToLong()
        .coerceAtLeast(if (amount > 0) 1 else 0)
