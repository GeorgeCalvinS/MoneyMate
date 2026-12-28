package com.example.moneymate.ui.transaction

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.data.CategoryRepository
import com.example.moneymate.data.TransactionRepository
import com.example.moneymate.model.Category
import com.example.moneymate.model.DefaultCategories
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface TransactionEvent {
    data class Message(@StringRes val text: Int) : TransactionEvent

    /** Transaksi yang baru dihapus, agar bisa dikembalikan. */
    data class Deleted(val transaction: Transaction) : TransactionEvent
}

/** Transaksi dan kategori, dipakai bersama oleh Beranda, Transaksi, dan formulirnya. */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionViewModel : ViewModel() {

    private val repository = TransactionRepository()
    private val categoryRepository = CategoryRepository()

    private val _event = MutableStateFlow<TransactionEvent?>(null)
    val event: StateFlow<TransactionEvent?> = _event.asStateFlow()

    private val _filter = MutableStateFlow(TransactionFilter())
    val filter: StateFlow<TransactionFilter> = _filter.asStateFlow()

    /** Null selama data pertama belum datang. */
    val transactions: StateFlow<List<Transaction>?> = repository.observeAll()
        .map<List<Transaction>, List<Transaction>?> { it }
        // Data terakhir tetap tampil jika pembaruan gagal.
        .catch { _event.value = TransactionEvent.Message(R.string.error_load_transactions) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val categories: StateFlow<List<Category>> = AuthRepository().observeProfile()
        .filterNotNull()
        .map { it.profileType }
        .distinctUntilChanged()
        .flatMapLatest { profileType ->
            categoryRepository.observe(profileType)
                .catch { emit(DefaultCategories.forProfile(profileType)) }
        }
        .catch { }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val listItems: Flow<List<TransactionListItem>?> =
        combine(transactions, categories, _filter) { transactions, categories, filter ->
            transactions?.matching(filter, categories)?.groupedByDay(categories)
        }

    fun search(query: String) = _filter.update { it.copy(query = query) }

    fun showOnly(type: TransactionType?) = _filter.update { it.copy(type = type) }

    fun find(id: String): Transaction? = transactions.value?.firstOrNull { it.id == id }

    fun save(transaction: Transaction) {
        repository.save(transaction).addOnFailureListener {
            _event.value = TransactionEvent.Message(R.string.error_save_transaction)
        }
        _event.value = TransactionEvent.Message(R.string.transaction_saved)
    }

    fun delete(transaction: Transaction) {
        repository.delete(transaction.id).addOnFailureListener {
            _event.value = TransactionEvent.Message(R.string.error_delete_transaction)
        }
        _event.value = TransactionEvent.Deleted(transaction)
    }

    fun undoDelete(transaction: Transaction) {
        repository.save(transaction).addOnFailureListener {
            _event.value = TransactionEvent.Message(R.string.error_save_transaction)
        }
    }

    fun eventShown() {
        _event.value = null
    }
}
