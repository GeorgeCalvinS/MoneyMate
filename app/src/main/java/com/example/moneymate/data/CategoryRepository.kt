package com.example.moneymate.data

import com.example.moneymate.model.Category
import com.example.moneymate.model.DefaultCategories
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.TransactionType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CategoryRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /** Kategori buatan admin untuk [profileType], atau kategori bawaan jika belum ada. */
    fun observe(profileType: ProfileType): Flow<List<Category>> =
        query(profileType)
            .observe(auth) { parse(it.id, it.data.orEmpty()) }
            .map { saved ->
                saved.sortedWith(compareBy({ it.order }, { it.name }))
                    .ifEmpty { DefaultCategories.forProfile(profileType) }
            }

    /** Menambah kategori jika id-nya kosong, atau mengganti yang lama. Membutuhkan internet. */
    suspend fun save(category: Category) = change(category.profileType) { batch, current ->
        val old = current.firstOrNull { it.id == category.id }
        val order = old?.order ?: ((current.maxOfOrNull { it.order } ?: -1) + 1)
        val document =
            if (category.id.isEmpty()) categories().document() else categories().document(category.id)
        batch.set(document, toMap(category.copy(order = order)))
    }

    /** Transaksi lama tetap ada. Membutuhkan internet. */
    suspend fun delete(category: Category) = change(category.profileType) { batch, _ ->
        batch.delete(categories().document(category.id))
    }

    /**
     * Perubahan pertama sekaligus menyalin kategori bawaan ke Firestore, supaya yang lain tidak
     * ikut hilang. Id-nya tetap sama, jadi transaksi lama tetap mengenalinya.
     *
     * Isinya dibaca langsung dari server. Data di HP bisa kosong hanya karena belum dimuat.
     */
    private suspend fun change(
        profileType: ProfileType,
        write: (WriteBatch, List<Category>) -> Unit
    ) {
        val saved = query(profileType).get(Source.SERVER).await().documents
            .mapNotNull { parse(it.id, it.data.orEmpty()) }
        val batch = firestore.batch()
        val current = saved.ifEmpty {
            DefaultCategories.forProfile(profileType)
                .mapIndexed { index, category -> category.copy(order = index) }
                .onEach { batch.set(categories().document(it.id), toMap(it)) }
        }
        write(batch, current)
        batch.commit().await()
    }

    private fun categories() = firestore.collection("categories")

    private fun query(profileType: ProfileType) =
        categories().whereEqualTo("profileType", profileType.key)

    companion object {

        internal fun toMap(category: Category): Map<String, Any?> = mapOf(
            "name" to category.name,
            "icon" to category.icon,
            "kind" to category.kind.key,
            "profileType" to category.profileType.key,
            "order" to category.order.toLong()
        )

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): Category? {
            val kind = TransactionType.fromKey(data["kind"] as? String)
            if (kind != TransactionType.INCOME && kind != TransactionType.EXPENSE) return null
            return Category(
                id = id,
                name = data["name"] as? String ?: return null,
                icon = data["icon"] as? String ?: DefaultCategories.unknown.icon,
                kind = kind,
                profileType = ProfileType.fromKey(data["profileType"] as? String),
                order = (data["order"] as? Long)?.toInt() ?: 0
            )
        }
    }
}
