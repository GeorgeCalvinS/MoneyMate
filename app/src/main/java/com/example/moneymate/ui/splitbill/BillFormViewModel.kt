package com.example.moneymate.ui.splitbill

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.example.moneymate.R
import com.example.moneymate.data.SplitBillRepository
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.BillProblem
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.SplitMethod
import com.example.moneymate.model.calculated
import com.example.moneymate.model.problem
import kotlinx.coroutines.flow.StateFlow
import java.util.Date
import java.util.UUID

/** Tagihan yang sedang diisi. Total dan bagian setiap orang selalu dihitung ulang. */
class BillFormViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = SplitBillRepository()

    /** Awalnya berasal dari intent, lalu tetap tersimpan jika Android menutup aplikasi. */
    val bill: StateFlow<SplitBill> =
        savedState.getStateFlow(KEY_BILL, SplitBill(date = Date(), people = emptyList()))

    /** Kategori diisi otomatis, jadi tidak dihitung sebagai perubahan. */
    val isChanged: Boolean
        get() = bill.value.copy(categoryId = "") != original.copy(categoryId = "")

    private val original: SplitBill
        get() = checkNotNull(savedState[KEY_ORIGINAL])

    init {
        if (KEY_ORIGINAL !in savedState) savedState[KEY_ORIGINAL] = bill.value
    }

    fun update(change: SplitBill.() -> SplitBill) {
        savedState[KEY_BILL] = bill.value.change().calculated()
    }

    /** False jika nama itu sudah ada. */
    fun addPerson(name: String): Boolean {
        if (bill.value.people.any { it.name.equals(name, ignoreCase = true) }) return false
        update { copy(people = people + BillPerson(UUID.randomUUID().toString(), name)) }
        return true
    }

    fun setShare(personId: String, share: Long) = update {
        copy(people = people.map { if (it.id == personId) it.copy(share = share) else it })
    }

    /** Menambah menu jika [index] null. */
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

    /** Null jika tagihan sudah disimpan. */
    fun save(): BillProblem? {
        val current = bill.value
        current.problem()?.let { return it }

        val result = if (current.method == SplitMethod.ITEMS) {
            current
        } else {
            // Sisa isian dari cara membagi yang tidak jadi dipakai.
            current.copy(
                items = emptyList(), discount = 0, service = 0, tax = 0,
                isServiceAuto = false, isTaxAuto = false
            )
        }
        repository.save(result).addOnFailureListener {
            // Penolakan bisa datang setelah layar ini ditutup, jadi memakai Toast.
            Toast.makeText(getApplication(), R.string.error_save_bill, Toast.LENGTH_LONG).show()
        }
        return null
    }

    companion object {
        const val KEY_BILL = "bill"
        private const val KEY_ORIGINAL = "original"
    }
}
