package com.example.moneymate.model

import java.io.Serializable
import java.util.Date

enum class SplitMethod(val key: String) {
    /** Total dibagi sama rata. */
    EQUAL("equal"),

    /** Setiap orang membayar menu yang dimakannya. */
    ITEMS("items"),

    /** Bagian setiap orang diisi sendiri. */
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): SplitMethod? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Orang di dalam tagihan. Teman yang tidak memakai MoneyMate cukup berupa nama.
 *
 * [paidAt] terisi setelah ia mengganti uang orang yang membayar tagihan.
 */
data class BillPerson(
    val id: String,
    val name: String,
    val share: Long = 0,
    val paidAt: Date? = null
) : Serializable {
    companion object {
        /** Pembuat tagihan selalu ikut dan selalu memakai id ini. */
        const val OWNER_ID = "owner"
    }
}

/**
 * [price] adalah harga satu porsi. [portions] berisi jumlah porsi per id orang, dan harga menu
 * dibagi menurut perbandingannya. Satu porsi yang dimakan bertiga berarti 1, 1, dan 1.
 */
data class BillItem(
    val name: String,
    val price: Long,
    val quantity: Int = 1,
    val portions: Map<String, Int> = emptyMap()
) : Serializable {
    val total: Long
        get() = price * quantity

    val isAssigned: Boolean
        get() = portions.values.any { it > 0 }
}

/** [Serializable] agar isian yang belum disimpan tetap ada saat Android menutup aplikasi. */
data class SplitBill(
    val id: String = "",
    val ownerId: String = "",
    /** Akun yang bisa melihat tagihan ini. */
    val memberIds: List<String> = emptyList(),
    val shop: String = "",
    val date: Date,
    val categoryId: String = "",
    val method: SplitMethod = SplitMethod.EQUAL,
    val people: List<BillPerson>,
    val payerId: String = BillPerson.OWNER_ID,
    val items: List<BillItem> = emptyList(),
    val discount: Long = 0,
    val service: Long = 0,
    val tax: Long = 0,
    /** Dihitung otomatis dari persentase umum, bukan diisi sendiri. */
    val isServiceAuto: Boolean = false,
    val isTaxAuto: Boolean = false,
    val total: Long = 0
) : Serializable {

    val subtotal: Long
        get() = items.sumOf { it.total }

    val payer: BillPerson?
        get() = find(payerId)

    fun find(personId: String): BillPerson? = people.firstOrNull { it.id == personId }

    /** Yang membayar tagihan dan yang bagiannya nol tidak berutang apa pun. */
    fun owes(person: BillPerson): Boolean = person.id != payerId && person.share > 0

    fun isSettled(person: BillPerson): Boolean = !owes(person) || person.paidAt != null

    val unsettledPeople: List<BillPerson>
        get() = people.filterNot(::isSettled)

    /** Uang yang sudah berpindah tangan membuat pembagiannya tidak boleh berubah lagi. */
    val hasPayments: Boolean
        get() = people.any { owes(it) && it.paidAt != null }

    fun withPaid(personId: String, paidAt: Date?): SplitBill =
        copy(people = people.map { if (it.id == personId) it.copy(paidAt = paidAt) else it })

    /** Menu dan pembayar yang menunjuk orang ini ikut diperbarui. */
    fun withoutPerson(personId: String): SplitBill = copy(
        people = people.filterNot { it.id == personId },
        payerId = if (payerId == personId) BillPerson.OWNER_ID else payerId,
        items = items.map { it.copy(portions = it.portions - personId) }
    )
}
