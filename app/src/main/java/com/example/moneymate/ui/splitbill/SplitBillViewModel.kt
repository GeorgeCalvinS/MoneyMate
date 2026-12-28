package com.example.moneymate.ui.splitbill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.SplitBillRepository
import com.example.moneymate.data.TransactionRepository
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.ledgerChanges
import com.example.moneymate.model.personIdOf
import com.example.moneymate.ui.common.UiEvents
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [personId] null jika pengguna belum memilih namanya di tagihan ini. */
data class BillRow(val bill: SplitBill, val personId: String?)

/** Daftar split bill. Selama MainActivity terbuka, transaksi pribadi mengikuti isi tagihan. */
class SplitBillViewModel : ViewModel() {

    private val repository = SplitBillRepository()
    private val transactionRepository = TransactionRepository()

    val events = UiEvents()

    private val billsAndTransactions =
        combine(repository.observeAll(), transactionRepository.observeAll(), ::Pair)
            .catch { events.show(R.string.error_load_bills) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null selama data pertama belum datang. */
    val rows: StateFlow<List<BillRow>?> = billsAndTransactions
        .map { data ->
            val uid = repository.uid
            if (data == null || uid == null) return@map null
            val (bills, transactions) = data
            bills.map { BillRow(it, it.personIdOf(uid, transactions)) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Isi terakhir yang dikirim per id, atau null jika dihapus. */
    private val lastSent = mutableMapOf<String, Transaction?>()

    init {
        viewModelScope.launch {
            billsAndTransactions.collectLatest { data ->
                // Tagihan dan transaksinya bisa berubah bersamaan, jadi tunggu keduanya datang.
                delay(SYNC_DELAY_MILLIS)
                if (data != null) syncTransactions(data.first, data.second)
            }
        }
    }

    private fun syncTransactions(bills: List<SplitBill>, transactions: List<Transaction>) {
        val uid = repository.uid ?: return
        bills.map { it.ledgerChanges(uid, transactions) }.forEach { changes ->
            changes.toSave.filter { isNew(it.id, it) }.forEach { transaction ->
                transactionRepository.save(transaction)
                    .addOnFailureListener { events.show(R.string.error_save_transaction) }
            }
            changes.toDelete.filter { isNew(it, null) }.forEach { id ->
                transactionRepository.delete(id)
                    .addOnFailureListener { events.show(R.string.error_delete_transaction) }
            }
        }
    }

    /** Perubahan yang ditolak server tidak dikirim berulang-ulang. */
    private fun isNew(id: String, transaction: Transaction?): Boolean {
        if (id in lastSent && lastSent[id] == transaction) return false
        lastSent[id] = transaction
        return true
    }

    private companion object {
        const val SYNC_DELAY_MILLIS = 300L
    }
}
