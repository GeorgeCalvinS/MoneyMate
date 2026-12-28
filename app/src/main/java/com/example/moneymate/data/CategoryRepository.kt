package com.example.moneymate.data

import com.example.moneymate.model.Category
import com.example.moneymate.model.DefaultCategories
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.TransactionType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    /** Kategori buatan admin untuk [profileType], atau kategori bawaan jika belum ada. */
    fun observe(profileType: ProfileType): Flow<List<Category>> =
        firestore.collection("categories")
            .whereEqualTo("profileType", profileType.key)
            .observe(auth) { parse(it.id, it.data.orEmpty()) }
            .map { saved ->
                saved.sortedBy { it.name }.ifEmpty { DefaultCategories.forProfile(profileType) }
            }

    companion object {

        /** Null jika data wajibnya tidak lengkap. */
        internal fun parse(id: String, data: Map<String, Any?>): Category? {
            val kind = TransactionType.fromKey(data["kind"] as? String)
            if (kind != TransactionType.INCOME && kind != TransactionType.EXPENSE) return null
            return Category(
                id = id,
                name = data["name"] as? String ?: return null,
                icon = data["icon"] as? String ?: DefaultCategories.unknown.icon,
                kind = kind,
                profileType = ProfileType.fromKey(data["profileType"] as? String)
            )
        }
    }
}
