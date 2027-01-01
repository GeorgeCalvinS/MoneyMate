package com.example.moneymate.ui.recurring

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.RecurringBillRepository
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.sortedByDueDate
import com.example.moneymate.ui.common.UiEvents
import com.example.moneymate.ui.reminder.BillReminders
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import java.util.Date

class RecurringBillViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecurringBillRepository()

    val events = UiEvents()

    /** Yang paling dekat jatuh temponya lebih dulu. Null selama data pertama belum datang. */
    val bills: StateFlow<List<RecurringBill>?> = repository.observeAll()
        .map<List<RecurringBill>, List<RecurringBill>?> { it.sortedByDueDate() }
        .onEach { BillReminders.update(application, it.orEmpty()) }
        .catch { events.show(R.string.error_load_recurring) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun find(id: String): RecurringBill? = bills.value?.firstOrNull { it.id == id }

    fun save(bill: RecurringBill) {
        repository.save(bill).reportFailure()
        events.show(R.string.recurring_saved)
    }

    fun delete(bill: RecurringBill) {
        repository.delete(bill.id).reportFailure()
        events.show(R.string.recurring_deleted, undo = { repository.save(bill).reportFailure() })
    }

    fun pay(bill: RecurringBill, currency: HomeCurrency) {
        val payment = Transaction(
            type = TransactionType.EXPENSE,
            amount = bill.amount,
            categoryId = bill.categoryId,
            date = Date(),
            note = bill.name,
            original = currency.original(currency.fromRupiah(bill.amount))
        )
        repository.pay(bill, payment).reportFailure()
        events.show(R.string.recurring_paid, undo = { repository.undoPay(bill).reportFailure() })
    }

    private fun Task<Void>.reportFailure() {
        addOnFailureListener { events.show(R.string.error_save_recurring) }
    }
}
