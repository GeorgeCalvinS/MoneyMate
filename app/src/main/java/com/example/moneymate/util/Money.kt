package com.example.moneymate.util

import kotlin.math.abs

object Money {

    /** Sama dengan batas isMoney di firestore.rules. */
    const val MAX = 100_000_000_000

    /** Contoh: Rp 25.000 atau -Rp 25.000. */
    fun format(amount: Long): String = (if (amount < 0) "-" else "") + "Rp " + group(abs(amount))

    /** Sama seperti [format], dengan tanda + untuk uang masuk. */
    fun formatSigned(amount: Long): String = (if (amount > 0) "+" else "") + format(amount)

    /** Contoh: 25.000, tanpa "Rp". */
    fun group(amount: Long): String =
        amount.toString().reversed().chunked(3).joinToString(".").reversed()

    /** Contoh: 500, 25 rb, 1,5 jt, atau 2 M. Untuk angka di sumbu grafik. */
    fun compact(amount: Long): String {
        val (unit, suffix) = when {
            amount >= 1_000_000_000 -> 1_000_000_000L to " M"
            amount >= 1_000_000 -> 1_000_000L to " jt"
            amount >= 1_000 -> 1_000L to " rb"
            else -> return amount.toString()
        }
        val tenths = amount % unit * 10 / unit
        return "${amount / unit}" + (if (tenths > 0) ",$tenths" else "") + suffix
    }

    /** Membaca angka dari teks seperti "Rp 25.000", atau 0 jika tidak ada angkanya. */
    fun parse(text: String): Long =
        text.filter(Char::isDigit).take(MAX_DIGITS).toLongOrNull() ?: 0

    private const val MAX_DIGITS = 15
}
