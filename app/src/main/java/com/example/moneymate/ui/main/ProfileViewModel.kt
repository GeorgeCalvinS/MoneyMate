package com.example.moneymate.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.data.ExchangeRateRepository
import com.example.moneymate.model.BalanceGoal
import com.example.moneymate.model.Currency
import com.example.moneymate.model.ExchangeRates
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.MonthlyBudget
import com.example.moneymate.model.UserProfile
import com.example.moneymate.ui.common.UiEvents
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Kurs untuk mengonversi transaksi dalam mata uang lain. */
sealed interface RatesState {
    data object Loading : RatesState
    data object Unavailable : RatesState
    data class Ready(val rates: ExchangeRates) : RatesState
}

/** Profil akun yang sedang login, dipakai bersama oleh activity dan semua fragment-nya. */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val rateRepository = ExchangeRateRepository(application)

    val events = UiEvents()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    /** Mata uang utama, setelah profilnya selesai dimuat. */
    val currency: Flow<HomeCurrency> =
        profile.filterNotNull().map { it.currency }.distinctUntilChanged()

    private val _rates = MutableStateFlow<RatesState>(RatesState.Loading)
    val rates: StateFlow<RatesState> = _rates.asStateFlow()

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

    fun setBudget(budget: MonthlyBudget?) {
        val previous = _profile.value?.budget
        writeBudget(budget)
        if (budget == null) {
            events.show(R.string.budget_deleted, undo = { writeBudget(previous) })
        } else {
            events.show(R.string.budget_saved)
        }
    }

    private fun writeBudget(budget: MonthlyBudget?) {
        repository.setBudget(budget)
            .addOnFailureListener { events.show(R.string.error_save_profile) }
    }

    /** Hanya dipanggil jika kursnya diperlukan, karena memakai internet. */
    fun loadRates() {
        viewModelScope.launch { fetchRates() }
    }

    private suspend fun fetchRates(): ExchangeRates? {
        if (_rates.value !is RatesState.Ready) _rates.value = RatesState.Loading
        val rates = rateRepository.latest()
        _rates.value = rates?.let(RatesState::Ready) ?: RatesState.Unavailable
        return rates
    }

    fun setCurrency(currency: Currency) {
        viewModelScope.launch {
            val rupiahPerUnit = if (currency == Currency.IDR) {
                HomeCurrency.RUPIAH.rupiahPerUnit
            } else {
                fetchRates()?.rupiahPerUnit?.get(currency)
            }
            if (rupiahPerUnit == null) {
                events.show(R.string.error_no_rates)
                return@launch
            }
            repository.setCurrency(HomeCurrency(currency, rupiahPerUnit))
                .addOnFailureListener { events.show(R.string.error_save_profile) }
            events.show(R.string.currency_saved)
        }
    }

    fun logout() = repository.logout()
}
