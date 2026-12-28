package com.example.moneymate.data

import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.SplitMethod
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

class BillNotFoundException : Exception()

/**
 * Split bill di splitBills/{id}, yang bisa dibaca oleh semua anggotanya.
 * Task-nya baru selesai saat online, sama seperti di [TransactionRepository].
 */
class SplitBillRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val bills = firestore.collection("splitBills")

    val uid: String?
        get() = auth.currentUser?.uid

    /** Semua tagihan yang diikuti, yang terbaru lebih dulu. */
    fun observeAll(): Flow<List<SplitBill>> {
        val uid = uid ?: return emptyFlow()
        return bills.whereArrayContains(FIELD_MEMBERS, uid)
            .observe(auth) { parse(it.id, it.data.orEmpty()) }
            // Diurutkan di sini agar Firestore tidak membutuhkan index tambahan.
            .map { bills -> bills.sortedByDescending { it.date } }
    }

    /** Id untuk tagihan baru, agar tagihannya bisa langsung dibuka walau sedang offline. */
    fun newId(): String = bills.document().id

    fun create(bill: SplitBill): Task<Void> {
        val uid = requireUid()
        val access = mapOf(FIELD_OWNER to uid, FIELD_MEMBERS to listOf(uid))
        return bills.document(bill.id).set(details(bill) + access)
    }

    /** Mengubah isi tagihan. Daftar anggotanya tidak ikut berubah. */
    fun update(bill: SplitBill): Task<Void> = bills.document(bill.id).update(details(bill))

    /**
     * Menambahkan pengguna sebagai anggota. Ini membutuhkan internet, karena tagihan orang lain
     * belum ada di HP ini.
     */
    suspend fun join(id: String) {
        val uid = requireUid()
        val document = bills.document(id)
        withTimeout(JOIN_TIMEOUT_MILLIS) {
            val bill = document.get(Source.SERVER).await()
            if (!bill.exists()) throw BillNotFoundException()
            val isMember = (bill.get(FIELD_MEMBERS) as? List<*>).orEmpty().contains(uid)
            if (!isMember) document.update(FIELD_MEMBERS, FieldValue.arrayUnion(uid)).await()
        }
    }

    /** Menghapus tagihan bersama transaksi pembuatnya, agar saldonya kembali seperti semula. */
    fun delete(id: String, transactionIds: List<String>): Task<Void> {
        val transactions =
            firestore.collection("users").document(requireUid()).collection("transactions")
        return firestore.runBatch { batch ->
            batch.delete(bills.document(id))
            transactionIds.forEach { batch.delete(transactions.document(it)) }
        }
    }

    private fun requireUid(): String = checkNotNull(uid) { "Belum login" }

    companion object {
        private const val JOIN_TIMEOUT_MILLIS = 15_000L
        private const val FIELD_OWNER = "ownerId"
        private const val FIELD_MEMBERS = "memberIds"

        internal fun details(bill: SplitBill): Map<String, Any?> = mapOf(
            "shop" to bill.shop,
            "date" to Timestamp(bill.date),
            "categoryId" to bill.categoryId,
            "method" to bill.method.key,
            "payerId" to bill.payerId,
            "discount" to bill.discount,
            "service" to bill.service,
            "tax" to bill.tax,
            "isServiceAuto" to bill.isServiceAuto,
            "isTaxAuto" to bill.isTaxAuto,
            "total" to bill.total,
            "people" to bill.people.map { person ->
                mapOf(
                    "id" to person.id,
                    "name" to person.name,
                    "share" to person.share,
                    "paidAt" to person.paidAt?.let(::Timestamp)
                )
            },
            "items" to bill.items.map { item ->
                mapOf(
                    "name" to item.name,
                    "price" to item.price,
                    "quantity" to item.quantity,
                    "portions" to item.portions
                )
            }
        )

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): SplitBill? {
            return SplitBill(
                id = id,
                ownerId = data[FIELD_OWNER] as? String ?: return null,
                memberIds = (data[FIELD_MEMBERS] as? List<*>).orEmpty().filterIsInstance<String>(),
                shop = data["shop"] as? String ?: return null,
                date = data["date"].toDate() ?: return null,
                categoryId = data["categoryId"] as? String ?: "",
                method = SplitMethod.fromKey(data["method"] as? String) ?: return null,
                people = data["people"].maps().map { parsePerson(it) ?: return null },
                payerId = data["payerId"] as? String ?: return null,
                items = data["items"].maps().mapNotNull(::parseItem),
                discount = data["discount"] as? Long ?: 0,
                service = data["service"] as? Long ?: 0,
                tax = data["tax"] as? Long ?: 0,
                isServiceAuto = data["isServiceAuto"] == true,
                isTaxAuto = data["isTaxAuto"] == true,
                total = data["total"] as? Long ?: return null
            )
        }

        private fun parsePerson(data: Map<*, *>): BillPerson? {
            return BillPerson(
                id = data["id"] as? String ?: return null,
                name = data["name"] as? String ?: return null,
                share = data["share"] as? Long ?: return null,
                paidAt = data["paidAt"].toDate()
            )
        }

        private fun parseItem(data: Map<*, *>): BillItem? {
            return BillItem(
                name = data["name"] as? String ?: return null,
                price = data["price"] as? Long ?: return null,
                quantity = (data["quantity"] as? Number)?.toInt() ?: 1,
                portions = (data["portions"] as? Map<*, *>).orEmpty().entries
                    .mapNotNull { (id, count) ->
                        if (id is String && count is Number) id to count.toInt() else null
                    }
                    .toMap()
            )
        }

        private fun Any?.toDate(): Date? = (this as? Timestamp)?.toDate()

        private fun Any?.maps(): List<Map<*, *>> =
            (this as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
    }
}
