package com.example.moneymate.ui.transaction

import com.example.moneymate.model.Category
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.categoryOf
import com.example.moneymate.util.Dates
import java.util.Date

sealed interface TransactionListItem {

    /** [total] adalah uang masuk dikurangi uang keluar pada hari itu. */
    data class DayHeader(val date: Date, val total: Long) : TransactionListItem

    data class Row(
        val transaction: Transaction,
        val category: Category,
        val showDate: Boolean
    ) : TransactionListItem
}

data class TransactionFilter(
    val query: String = "",
    /** Null berarti semua jenis. */
    val type: TransactionType? = null
)

/** Memberi judul tanggal di atas setiap hari. Daftarnya harus sudah urut menurut tanggal. */
fun List<Transaction>.groupedByDay(categories: List<Category>): List<TransactionListItem> =
    groupBy { Dates.toPickerMillis(it.date) }.values.flatMap { ofDay ->
        val header = TransactionListItem.DayHeader(
            ofDay.first().date, total = ofDay.sumOf { it.balanceChange }
        )
        listOf(header) + ofDay.map {
            TransactionListItem.Row(it, categories.categoryOf(it), showDate = false)
        }
    }

/** Mencari di nama kategori, catatan, dan nama toko. */
fun List<Transaction>.matching(
    filter: TransactionFilter,
    categories: List<Category>
): List<Transaction> {
    val query = filter.query.trim()
    return filter { transaction ->
        val isTypeMatch = filter.type == null || transaction.type == filter.type
        isTypeMatch && listOf(
            categories.categoryOf(transaction).name,
            transaction.note,
            transaction.shop
        ).any { it.contains(query, ignoreCase = true) }
    }
}
