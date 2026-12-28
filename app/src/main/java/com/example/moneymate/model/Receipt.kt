package com.example.moneymate.model

import java.io.Serializable
import java.util.Date
import kotlin.math.abs

/** Isi struk hasil scan. Pengguna masih bisa memperbaikinya sebelum disimpan. */
data class Receipt(
    val shop: String = "",
    val date: Date,
    val items: List<BillItem> = emptyList(),
    val discount: Long = 0,
    val service: Long = 0,
    val tax: Long = 0,
    /** Jumlah yang dibayar menurut struk. */
    val total: Long = 0
) : Serializable {

    /** Total yang seharusnya, dihitung dari isi struk. */
    val itemsTotal: Long
        get() = items.sumOf { it.total } - discount + service + tax

    /** Bukan nol berarti ada angka yang salah terbaca, atau menu yang terlewat. */
    val difference: Long
        get() = if (items.isEmpty()) 0 else total - itemsTotal

    /** Memperbaiki selisih yang sebabnya sudah pasti. Selisih lain diperiksa oleh pengguna. */
    fun balanced(): Receipt = when {
        total == 0L -> copy(total = itemsTotal.coerceAtLeast(0))
        // Struk minimarket menulis PPN yang sebenarnya sudah termasuk di harga barang.
        tax > 0 && difference == -tax -> copy(tax = 0)
        // Baris "Pembulatan" di struk.
        difference in 1..MAX_ROUNDING -> copy(service = service + difference)
        difference in -MAX_ROUNDING..-1 -> copy(discount = discount + abs(difference))
        else -> this
    }

    private companion object {
        const val MAX_ROUNDING = 100L
    }
}

/** Mengisi tagihan dari struk. Struk tanpa daftar menu dibagi rata. */
fun SplitBill.withReceipt(receipt: Receipt): SplitBill {
    val filled = copy(shop = receipt.shop.ifBlank { shop }, date = receipt.date)
    if (receipt.items.isEmpty()) {
        return filled.copy(method = SplitMethod.EQUAL, total = receipt.total).calculated()
    }
    return filled.copy(
        method = SplitMethod.ITEMS,
        items = receipt.items,
        discount = receipt.discount,
        service = receipt.service,
        tax = receipt.tax,
        isServiceAuto = false,
        isTaxAuto = false
    ).calculated()
}
