package com.example.moneymate.data

import com.example.moneymate.model.BillCycle
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.model.Transaction
import com.example.moneymate.util.Dates
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Tagihan rutin di users/{uid}/recurringBills.
 * Task-nya baru selesai saat online, sama seperti di [TransactionRepository].
 */
class RecurringBillRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observeAll(): Flow<List<RecurringBill>> {
        val uid = auth.currentUser?.uid ?: return emptyFlow()
        return bills(uid).observe(auth) { parse(it.id, it.data.orEmpty()) }
    }

    /** Menambah tagihan baru, atau mengganti yang lama jika id sudah ada. */
    fun save(bill: RecurringBill): Task<Void> {
        val collection = bills(requireUid())
        val document =
            if (bill.id.isEmpty()) collection.document() else collection.document(bill.id)
        return document.set(toMap(bill))
    }

    fun delete(id: String): Task<Void> = bills(requireUid()).document(id).delete()

    /** Mencatat [payment] sebagai pengeluaran, sekaligus memindahkan jatuh temponya. */
    fun pay(bill: RecurringBill, payment: Transaction): Task<Void> = firestore.batch()
        .set(paymentDocument(bill), TransactionRepository.toMap(payment))
        .update(
            bills(requireUid()).document(bill.id), FIELD_DUE_DATE, Timestamp(bill.nextDueDate)
        )
        .commit()

    /** Kebalikan dari [pay]. [bill] adalah tagihannya sebelum dibayar. */
    fun undoPay(bill: RecurringBill): Task<Void> = firestore.batch()
        .delete(paymentDocument(bill))
        .update(bills(requireUid()).document(bill.id), FIELD_DUE_DATE, Timestamp(bill.dueDate))
        .commit()

    /**
     * Id-nya tetap untuk setiap jatuh tempo. Jadi dua ketukan cepat, atau membayar dari dua HP,
     * tetap tercatat sebagai satu pengeluaran.
     */
    private fun paymentDocument(bill: RecurringBill) =
        firestore.collection("users").document(requireUid()).collection("transactions")
            .document("${bill.id}_${Dates.dayKey(bill.dueDate)}")

    private fun requireUid(): String = checkNotNull(auth.currentUser?.uid) { "Belum login" }

    private fun bills(uid: String) =
        firestore.collection("users").document(uid).collection("recurringBills")

    companion object {
        private const val FIELD_DUE_DATE = "dueDate"

        internal fun toMap(bill: RecurringBill): Map<String, Any?> = mapOf(
            "name" to bill.name,
            "amount" to bill.amount,
            "categoryId" to bill.categoryId,
            "cycle" to bill.cycle.key,
            FIELD_DUE_DATE to Timestamp(bill.dueDate),
            "dueDay" to bill.dueDay
        )

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): RecurringBill? {
            val dueDate = (data[FIELD_DUE_DATE] as? Timestamp)?.toDate() ?: return null
            return RecurringBill(
                id = id,
                name = data["name"] as? String ?: return null,
                amount = data["amount"] as? Long ?: return null,
                categoryId = data["categoryId"] as? String ?: "",
                cycle = BillCycle.fromKey(data["cycle"] as? String) ?: return null,
                dueDate = dueDate,
                dueDay = (data["dueDay"] as? Long)?.toInt() ?: Dates.dayOfMonth(dueDate)
            )
        }
    }
}
