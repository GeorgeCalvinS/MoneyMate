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

    /** Membaca angka dari teks seperti "Rp 25.000", atau 0 jika tidak ada angkanya. */
    fun parse(text: String): Long =
        text.filter(Char::isDigit).take(MAX_DIGITS).toLongOrNull() ?: 0

    private const val MAX_DIGITS = 15
}
