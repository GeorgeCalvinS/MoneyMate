package com.example.moneymate.data

import com.example.moneymate.model.BalanceGoal
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.MonthlyBudget
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AccountBlockedException : Exception()

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    suspend fun register(
        name: String,
        email: String,
        password: String,
        profileType: ProfileType
    ): UserProfile {
        val user = checkNotNull(auth.createUserWithEmailAndPassword(email, password).await().user)
        // Akun login sudah jadi, jadi profilnya harus ikut selesai walau layar ditutup.
        return withContext(NonCancellable) {
            user.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(name).build()
            ).await()
            createProfile(user, name, profileType)
        }
    }

    suspend fun login(email: String, password: String): UserProfile {
        val user = checkNotNull(auth.signInWithEmailAndPassword(email, password).await().user)
        return loadProfile(user)
    }

    /** Memuat profil akun yang masih login, atau null jika belum ada yang login. */
    suspend fun currentProfile(): UserProfile? = auth.currentUser?.let { loadProfile(it) }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun logout() = auth.signOut()

    /** Mengirim profil terbaru setiap kali berubah, misalnya saat admin mengubah role. */
    fun observeProfile(): Flow<UserProfile?> = callbackFlow {
        val user = auth.currentUser
        if (user == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val registration = userDocument(user.uid).addSnapshotListener { snapshot, error ->
            when {
                // Setelah logout, Firestore menolak listener lama. Itu bukan kesalahan.
                error != null && auth.currentUser == null -> close()
                error != null -> close(error)
                snapshot != null && snapshot.exists() ->
                    trySend(UserProfile.fromMap(user.uid, snapshot.data.orEmpty()))
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Menyimpan target saldo, atau menghapusnya jika [goal] null. Task-nya baru selesai saat
     * online, sama seperti di [TransactionRepository].
     */
    fun setBalanceGoal(goal: BalanceGoal?): Task<Void> {
        val value = goal?.let { mapOf("amount" to it.amount, "dueDate" to Timestamp(it.dueDate)) }
        return requireUserDocument().update(UserProfile.FIELD_BALANCE_GOAL, value)
    }

    /** Null menghapus anggarannya. Lihat catatan offline di [setBalanceGoal]. */
    fun setBudget(budget: MonthlyBudget?): Task<Void> =
        requireUserDocument().update(UserProfile.FIELD_BUDGET, budget?.amount)

    /** Lihat catatan offline di [setBalanceGoal]. */
    fun setCurrency(currency: HomeCurrency): Task<Void> = requireUserDocument().update(
        UserProfile.FIELD_CURRENCY,
        mapOf("code" to currency.currency.name, "rupiahPerUnit" to currency.rupiahPerUnit)
    )

    private fun requireUserDocument() =
        userDocument(checkNotNull(auth.currentUser?.uid) { "Belum login" })

    private suspend fun loadProfile(user: FirebaseUser): UserProfile {
        val snapshot = userDocument(user.uid).get().await()
        val profile = if (snapshot.exists()) {
            UserProfile.fromMap(user.uid, snapshot.data.orEmpty())
        } else {
            // Pendaftaran sebelumnya terputus sebelum profil tersimpan.
            createProfile(user, user.displayName.orEmpty(), ProfileType.GENERAL)
        }
        if (profile.isBlocked) {
            logout()
            throw AccountBlockedException()
        }
        return profile
    }

    private suspend fun createProfile(
        user: FirebaseUser,
        name: String,
        profileType: ProfileType
    ): UserProfile {
        val data = mapOf(
            "name" to name,
            "email" to user.email.orEmpty(),
            "profileType" to profileType.key,
            "role" to UserRole.USER.key,
            "status" to UserProfile.STATUS_ACTIVE,
            "createdAt" to FieldValue.serverTimestamp()
        )
        userDocument(user.uid).set(data).await()
        return UserProfile.fromMap(user.uid, data)
    }

    private fun userDocument(uid: String) = firestore.collection("users").document(uid)
}
