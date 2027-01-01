package com.example.moneymate.data

import com.example.moneymate.model.Currency
import com.example.moneymate.model.CurrencyAmount
import com.example.moneymate.model.MoneyDirection
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.util.Dates
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Transaksi disimpan di users/{uid}/transactions, jadi hanya pemiliknya yang bisa membaca. */
class TransactionRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /** Semua transaksi, yang terbaru lebih dulu. */
    fun observeAll(): Flow<List<Transaction>> {
        val uid = auth.currentUser?.uid ?: return emptyFlow()
        return transactions(uid)
            .orderBy(FIELD_DATE, Query.Direction.DESCENDING)
            .observe(auth) { parse(it.id, it.data.orEmpty()) }
    }

    /**
     * Menambah transaksi baru, atau mengganti yang lama jika id sudah ada.
     *
     * Jangan menunggu Task ini selesai sebelum menutup layar: saat offline, datanya sudah
     * tersimpan di HP, tetapi Task baru selesai setelah ada internet.
     */
    fun save(transaction: Transaction): Task<Void> {
        val collection = transactions(requireUid())
        val document = if (transaction.id.isEmpty()) {
            collection.document()
        } else {
            collection.document(transaction.id)
        }
        return document.set(toMap(transaction))
    }

    /** Lihat catatan offline di [save]. */
    fun delete(id: String): Task<Void> = transactions(requireUid()).document(id).delete()

    private fun requireUid(): String = checkNotNull(auth.currentUser?.uid) { "Belum login" }

    private fun transactions(uid: String) =
        firestore.collection("users").document(uid).collection("transactions")

    companion object {
        private const val FIELD_DATE = "date"

        internal fun toMap(transaction: Transaction): Map<String, Any?> = mapOf(
            "type" to transaction.type.key,
            "amount" to transaction.amount,
            "spendAmount" to transaction.spendAmount,
            "direction" to transaction.direction.key,
            "categoryId" to transaction.categoryId,
            FIELD_DATE to Timestamp(transaction.date),
            "monthKey" to Dates.monthKey(transaction.date),
            "shop" to transaction.shop,
            "note" to transaction.note,
            "billId" to transaction.billId,
            "billPersonId" to transaction.billPersonId,
            "originalCurrency" to transaction.original?.currency?.name,
            "originalAmount" to transaction.original?.amount
        )

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): Transaction? {
            return Transaction(
                id = id,
                type = TransactionType.fromKey(data["type"] as? String) ?: return null,
                amount = data["amount"] as? Long ?: return null,
                spendAmount = data["spendAmount"] as? Long ?: return null,
                direction = MoneyDirection.fromKey(data["direction"] as? String) ?: return null,
                categoryId = data["categoryId"] as? String ?: "",
                date = (data[FIELD_DATE] as? Timestamp)?.toDate() ?: return null,
                note = data["note"] as? String ?: "",
                shop = data["shop"] as? String ?: "",
                billId = data["billId"] as? String,
                billPersonId = data["billPersonId"] as? String,
                original = parseOriginal(data)
            )
        }

        private fun parseOriginal(data: Map<String, Any?>): CurrencyAmount? {
            return CurrencyAmount(
                Currency.fromCode(data["originalCurrency"] as? String) ?: return null,
                data["originalAmount"] as? Long ?: return null
            )
        }
    }
}
