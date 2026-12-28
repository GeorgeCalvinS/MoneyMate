package com.example.moneymate.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Mengirim isi query setiap kali datanya berubah, termasuk saat offline.
 * Dokumen yang tidak bisa dibaca [parse] dilewati.
 */
internal fun <T : Any> Query.observe(
    auth: FirebaseAuth,
    parse: (DocumentSnapshot) -> T?
): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        when {
            // Setelah logout, Firestore menolak listener lama. Itu bukan kesalahan.
            error != null && auth.currentUser == null -> close()
            error != null -> close(error)
            snapshot != null -> trySend(snapshot.documents.mapNotNull(parse))
        }
    }
    awaitClose { registration.remove() }
}
