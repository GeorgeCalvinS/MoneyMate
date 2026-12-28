package com.example.moneymate.data

import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow

/** Akun semua pengguna. firestore.rules hanya mengizinkan admin memakainya. */
class UserRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun observeAll(): Flow<List<UserProfile>> =
        users().observe(auth) { UserProfile.fromMap(it.id, it.data.orEmpty()) }

    fun setVip(uid: String, isVip: Boolean): Task<Void> {
        val role = if (isVip) UserRole.VIP else UserRole.USER
        return users().document(uid).update("role", role.key)
    }

    fun setBlocked(uid: String, isBlocked: Boolean): Task<Void> {
        val status = if (isBlocked) UserProfile.STATUS_BLOCKED else UserProfile.STATUS_ACTIVE
        return users().document(uid).update("status", status)
    }

    private fun users() = firestore.collection("users")
}
