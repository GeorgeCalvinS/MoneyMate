package com.example.moneymate.ui.transaction

import com.example.moneymate.model.Category
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.resolve
import com.example.moneymate.util.Dates
import java.util.Date

sealed interface TransactionListItem {

    data class DayHeader(val date: Date) : TransactionListItem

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
    buildList {
        var previous: Date? = null
        this@groupedByDay.forEach { transaction ->
            if (previous?.let { Dates.isSameDay(it, transaction.date) } != true) {
                add(TransactionListItem.DayHeader(transaction.date))
            }
            previous = transaction.date
            add(
                TransactionListItem.Row(
                    transaction, categories.resolve(transaction.categoryId), showDate = false
                )
            )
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
            categories.resolve(transaction.categoryId).name,
            transaction.note,
            transaction.shop
        ).any { it.contains(query, ignoreCase = true) }
    }
}
