package com.example.moneymate.data

import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.model.Transaction
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Target tabungan di users/{uid}/savings.
 * Task-nya baru selesai saat online, sama seperti di [TransactionRepository].
 */
class SavingsRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observeAll(): Flow<List<SavingsGoal>> {
        val uid = auth.currentUser?.uid ?: return emptyFlow()
        return savings(uid).observe(auth) { parse(it.id, it.data.orEmpty()) }
    }

    /** Menambah target baru, atau mengembalikan target yang baru dihapus. */
    fun add(goal: SavingsGoal): Task<Void> {
        val collection = savings(requireUid())
        val document =
            if (goal.id.isEmpty()) collection.document() else collection.document(goal.id)
        return document.set(details(goal) + (FIELD_SAVED to goal.saved))
    }

    /** Mengubah nama, target, dan tanggal. Uang yang terkumpul tidak ikut berubah. */
    fun updateDetails(goal: SavingsGoal): Task<Void> =
        savings(requireUid()).document(goal.id).update(details(goal))

    /**
     * Menambah uang, atau mengambilnya jika [change] negatif. Memakai increment agar setoran
     * dari dua HP tidak saling menimpa.
     */
    fun changeSaved(id: String, change: Long): Task<Void> =
        savings(requireUid()).document(id).update(FIELD_SAVED, FieldValue.increment(change))

    /** Mengambil uang untuk membeli sesuatu. [purchase] tercatat bersamaan sebagai pengeluaran. */
    fun spend(id: String, purchase: Transaction): Task<Void> {
        val user = firestore.collection("users").document(requireUid())
        return firestore.batch()
            .update(
                savings(user.id).document(id),
                FIELD_SAVED, FieldValue.increment(-purchase.amount)
            )
            .set(
                user.collection("transactions").document(),
                TransactionRepository.toMap(purchase)
            )
            .commit()
    }

    fun delete(id: String): Task<Void> = savings(requireUid()).document(id).delete()

    private fun requireUid(): String = checkNotNull(auth.currentUser?.uid) { "Belum login" }

    private fun savings(uid: String) =
        firestore.collection("users").document(uid).collection("savings")

    private fun details(goal: SavingsGoal): Map<String, Any?> = mapOf(
        "name" to goal.name,
        "target" to goal.target,
        "dueDate" to goal.dueDate?.let(::Timestamp)
    )

    companion object {
        private const val FIELD_SAVED = "saved"

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): SavingsGoal? {
            return SavingsGoal(
                id = id,
                name = data["name"] as? String ?: return null,
                target = data["target"] as? Long ?: return null,
                saved = data[FIELD_SAVED] as? Long ?: 0,
                dueDate = (data["dueDate"] as? Timestamp)?.toDate()
            )
        }
    }
}
