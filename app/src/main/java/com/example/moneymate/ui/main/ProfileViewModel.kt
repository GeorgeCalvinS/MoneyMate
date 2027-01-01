package com.example.moneymate.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.model.BalanceGoal
import com.example.moneymate.model.UserProfile
import com.example.moneymate.ui.common.UiEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Profil akun yang sedang login, dipakai bersama oleh activity dan semua fragment-nya. */
class ProfileViewModel : ViewModel() {

    private val repository = AuthRepository()

    val events = UiEvents()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    val isLoggedIn: Boolean
        get() = repository.isLoggedIn

    init {
        viewModelScope.launch {
            repository.observeProfile()
                // Profil terakhir tetap tampil jika pembaruan gagal.
                .catch { }
                .collect { _profile.value = it }
        }
    }

    fun setBalanceGoal(goal: BalanceGoal?) {
        val previous = _profile.value?.balanceGoal
        writeBalanceGoal(goal)
        if (goal == null) {
            events.show(R.string.balance_goal_deleted, undo = { writeBalanceGoal(previous) })
        } else {
            events.show(R.string.balance_goal_saved)
        }
    }

    private fun writeBalanceGoal(goal: BalanceGoal?) {
        repository.setBalanceGoal(goal)
            .addOnFailureListener { events.show(R.string.error_save_profile) }
    }

    fun logout() = repository.logout()
}
