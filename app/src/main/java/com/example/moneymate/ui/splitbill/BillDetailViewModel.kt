package com.example.moneymate.ui.splitbill

import android.app.Application
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.SplitBillRepository
import com.example.moneymate.data.TransactionRepository
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.personIdOf
import com.example.moneymate.model.transactionsFor
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Date

data class BillDetailState(
    /** Null jika tagihan sudah dihapus pembuatnya. */
    val bill: SplitBill?,
    val isOwner: Boolean,
    /** Null jika pengguna belum memilih namanya. */
    val personId: String?,
    /** Transaksi pribadi yang berasal dari tagihan ini. */
    val transactionIds: List<String>
)

class BillDetailViewModel(
    application: Application,
    savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = SplitBillRepository()
    private val transactionRepository = TransactionRepository()
    private val billId: String = checkNotNull(savedState[KEY_BILL_ID])

    /** Null selama data pertama belum datang. */
    val state: StateFlow<BillDetailState?> =
        combine(repository.observeAll(), transactionRepository.observeAll()) { bills, all ->
            val uid = repository.uid ?: return@combine null
            val bill = bills.firstOrNull { it.id == billId }
            BillDetailState(
                bill = bill,
                isOwner = bill?.ownerId == uid,
                personId = bill?.personIdOf(uid, all),
                transactionIds = all.filter { it.billId == billId }.map { it.id }
            )
        }
            .catch { toast(R.string.error_load_bills) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setPaid(personId: String, isPaid: Boolean) {
        val bill = state.value?.bill ?: return
        repository.save(bill.withPaid(personId, if (isPaid) Date() else null))
            .reportFailure(R.string.error_save_bill)
    }

    /** Mulai saat ini bagian orang itu tercatat sebagai pengeluaran pengguna. */
    fun chooseMe(personId: String) {
        val bill = state.value?.bill ?: return
        val transactions = bill.transactionsFor(personId)
        transactions.forEach {
            transactionRepository.save(it).reportFailure(R.string.error_save_transaction)
        }
        // Catatan dari nama yang dipilih sebelumnya tidak berlaku lagi.
        deleteTransactions(state.value?.transactionIds.orEmpty() - transactions.map { it.id }.toSet())
    }

    fun deleteBill() {
        val transactionIds = state.value?.transactionIds.orEmpty()
        repository.delete(billId, transactionIds).reportFailure(R.string.error_delete_bill)
    }

    /** Untuk tagihan yang sudah dihapus pembuatnya. */
    fun deleteMyTransactions() = deleteTransactions(state.value?.transactionIds.orEmpty())

    private fun deleteTransactions(ids: List<String>) {
        ids.forEach {
            transactionRepository.delete(it).reportFailure(R.string.error_delete_transaction)
        }
    }

    private fun Task<Void>.reportFailure(@StringRes message: Int) {
        addOnFailureListener { toast(message) }
    }

    /** Penolakan bisa datang setelah layar ini ditutup, jadi memakai Toast. */
    private fun toast(@StringRes message: Int) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
    }

    companion object {
        const val KEY_BILL_ID = "bill_id"
    }
}
