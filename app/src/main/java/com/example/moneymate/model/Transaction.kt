package com.example.moneymate.model

import java.util.Date

enum class TransactionType(val key: String) {
    INCOME("income"),
    EXPENSE("expense"),

    /** Bayar atau terima uang split bill. Mengubah saldo, tetapi bukan belanja. */
    SETTLEMENT("settlement");

    companion object {
        fun fromKey(key: String?): TransactionType? = entries.firstOrNull { it.key == key }
    }
}

/** Arah uang untuk [TransactionType.SETTLEMENT]. */
enum class MoneyDirection(val key: String) {
    IN("in"),
    OUT("out");

    companion object {
        fun fromKey(key: String?): MoneyDirection? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Semua nominal adalah Rupiah utuh, jadi memakai Long dan bukan Double.
 *
 * [amount] mengubah saldo, sedangkan [spendAmount] dihitung sebagai pengeluaran. Keduanya hanya
 * berbeda untuk split bill, misalnya saat membayar dulu untuk teman.
 */
data class Transaction(
    val id: String = "",
    val type: TransactionType,
    val amount: Long,
    val spendAmount: Long = if (type == TransactionType.EXPENSE) amount else 0,
    val direction: MoneyDirection =
        if (type == TransactionType.INCOME) MoneyDirection.IN else MoneyDirection.OUT,
    val categoryId: String,
    val date: Date,
    val note: String = "",
    val shop: String = "",
    val billId: String? = null,
    /** Orang di split bill yang mewakili pemilik transaksi ini. */
    val billPersonId: String? = null
) {
    /** Pengaruh ke saldo: positif jika uang masuk, negatif jika uang keluar. */
    val balanceChange: Long
        get() = if (direction == MoneyDirection.IN) amount else -amount

    /** Dihitung sebagai pemasukan. Uang split bill yang dibayar kembali tidak termasuk. */
    val income: Long
        get() = if (type == TransactionType.INCOME) amount else 0
}
