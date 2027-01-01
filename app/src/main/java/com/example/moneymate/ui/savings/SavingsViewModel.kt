package com.example.moneymate.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.SavingsRepository
import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.sortedByUrgency
import com.example.moneymate.ui.common.UiEvents
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SavingsViewModel : ViewModel() {

    private val repository = SavingsRepository()

    val events = UiEvents()

    /** Null selama data pertama belum datang. */
    val goals: StateFlow<List<SavingsGoal>?> = repository.observeAll()
        .map<List<SavingsGoal>, List<SavingsGoal>?> { it.sortedByUrgency() }
        .catch { events.show(R.string.error_load_savings) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun find(id: String): SavingsGoal? = goals.value?.firstOrNull { it.id == id }

    fun save(goal: SavingsGoal) {
        if (goal.id.isEmpty()) {
            repository.add(goal).reportFailure()
        } else {
            repository.updateDetails(goal).reportFailure()
        }
        events.show(R.string.goal_saved)
    }

    fun addMoney(goal: SavingsGoal, amount: Long) {
        repository.changeSaved(goal.id, amount).reportFailure()
        events.show(
            if (!goal.isReached && goal.saved + amount >= goal.target) {
                R.string.goal_reached_message
            } else {
                R.string.savings_added
            }
        )
    }

    fun takeMoney(goal: SavingsGoal, amount: Long) {
        repository.changeSaved(goal.id, -amount).reportFailure()
        events.show(R.string.savings_taken)
    }

    fun spendMoney(goal: SavingsGoal, purchase: Transaction) {
        repository.spend(goal.id, purchase).reportFailure()
        events.show(R.string.savings_spent)
    }

    fun delete(goal: SavingsGoal) {
        repository.delete(goal.id).reportFailure()
        events.show(R.string.goal_deleted, undo = { repository.add(goal).reportFailure() })
    }

    private fun Task<Void>.reportFailure() {
        addOnFailureListener { events.show(R.string.error_save_savings) }
    }
}
