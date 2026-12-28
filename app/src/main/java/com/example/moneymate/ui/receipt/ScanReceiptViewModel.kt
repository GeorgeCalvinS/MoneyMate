package com.example.moneymate.ui.receipt

import android.app.Application
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.moneymate.MoneyMateApp
import com.example.moneymate.R
import com.example.moneymate.data.ScanException
import com.example.moneymate.data.ScanProblem
import com.example.moneymate.data.TransactionRepository
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.Receipt
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.util.Photos
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScanStatus(val isReading: Boolean = false, val problem: ScanProblem? = null)

/** Membaca foto struk, lalu menyimpan hasil yang sudah diperiksa pengguna. */
class ScanReceiptViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val scanner = (application as MoneyMateApp).receiptScanner
    private val preferences =
        application.getSharedPreferences("receipt_scan", Context.MODE_PRIVATE)

    /** Null sebelum ada struk yang terbaca. Tetap tersimpan jika Android menutup aplikasi. */
    val receipt: StateFlow<Receipt?> = savedState.getStateFlow(KEY_RECEIPT, null)

    private val _status = MutableStateFlow(ScanStatus())
    val status: StateFlow<ScanStatus> = _status.asStateFlow()

    /** Kosong berarti kategori pertama. */
    var categoryId: String
        get() = savedState[KEY_CATEGORY] ?: ""
        set(value) = savedState.set(KEY_CATEGORY, value)

    /** Foto baru dikirim ke Google setelah pemilik akun ini setuju. */
    var hasConsent: Boolean
        get() = preferences.getBoolean(consentKey, false)
        set(value) = preferences.edit { putBoolean(consentKey, value) }

    private val consentKey: String
        get() = "consent_${FirebaseAuth.getInstance().currentUser?.uid}"

    private var photo: Uri? = null

    val canRetry: Boolean
        get() = photo != null && status.value.problem in RETRYABLE

    fun read(uri: Uri) {
        if (_status.value.isReading) return
        photo = uri
        _status.value = ScanStatus(isReading = true)
        viewModelScope.launch {
            _status.value = try {
                val bitmap = withContext(Dispatchers.IO) {
                    Photos.load(getApplication<Application>().contentResolver, uri)
                } ?: throw ScanException(ScanProblem.BAD_PHOTO)
                savedState[KEY_RECEIPT] = scanner.read(bitmap)
                ScanStatus()
            } catch (e: ScanException) {
                ScanStatus(problem = e.problem)
            }
        }
    }

    fun retry() {
        photo?.let(::read)
    }

    /** Kembali ke pilihan foto. */
    fun startOver() {
        savedState[KEY_RECEIPT] = null
        _status.value = ScanStatus()
    }

    fun update(change: Receipt.() -> Receipt) {
        savedState[KEY_RECEIPT] = receipt.value?.change()
    }

    /** Menambah barang jika [index] null. */
    fun setItem(index: Int?, item: BillItem) = update {
        copy(
            items = if (index == null) {
                items + item
            } else {
                items.mapIndexed { i, old -> if (i == index) item else old }
            }
        )
    }

    fun removeItem(index: Int) = update { copy(items = items.filterIndexed { i, _ -> i != index }) }

    fun saveAsExpense() {
        val receipt = receipt.value ?: return
        TransactionRepository().save(
            Transaction(
                type = TransactionType.EXPENSE,
                amount = receipt.total,
                categoryId = categoryId,
                date = receipt.date,
                shop = receipt.shop.trim()
            )
        ).addOnFailureListener {
            // Penolakan bisa datang setelah layar ini ditutup, jadi memakai Toast.
            Toast.makeText(getApplication(), R.string.error_save_transaction, Toast.LENGTH_LONG)
                .show()
        }
    }

    private companion object {
        const val KEY_RECEIPT = "receipt"
        const val KEY_CATEGORY = "category"

        /** Mencoba lagi dengan foto yang sama hanya berguna untuk masalah ini. */
        val RETRYABLE = setOf(ScanProblem.OFFLINE, ScanProblem.BUSY, ScanProblem.LIMIT_REACHED)
    }
}
