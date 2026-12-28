package com.example.moneymate.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.UserRepository
import com.example.moneymate.model.UserFilter
import com.example.moneymate.model.UserGroup
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.matching
import com.example.moneymate.ui.common.UiEvents
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Daftar akun, dipakai bersama oleh dashboard admin dan Kelola Pengguna. */
class ManageUsersViewModel : ViewModel() {

    private val repository = UserRepository()

    val events = UiEvents()

    private val _filter = MutableStateFlow(UserFilter())
    val filter: StateFlow<UserFilter> = _filter.asStateFlow()

    /** Null selama data pertama belum datang. */
    val users: StateFlow<List<UserProfile>?> = repository.observeAll()
        .map<List<UserProfile>, List<UserProfile>?> { it }
        // Data terakhir tetap tampil jika pembaruan gagal.
        .catch { events.show(R.string.error_load_users) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val shownUsers: Flow<List<UserProfile>?> =
        combine(users, _filter) { users, filter -> users?.matching(filter) }

    fun search(query: String) = _filter.update { it.copy(query = query) }

    fun showOnly(group: UserGroup) = _filter.update { it.copy(group = group) }

    fun setVip(user: UserProfile, isVip: Boolean) {
        repository.setVip(user.uid, isVip)
            .addOnFailureListener { events.show(R.string.error_update_user) }
        events.show(if (isVip) R.string.user_is_vip else R.string.user_not_vip)
    }

    fun setBlocked(user: UserProfile, isBlocked: Boolean) {
        repository.setBlocked(user.uid, isBlocked)
            .addOnFailureListener { events.show(R.string.error_update_user) }
        events.show(if (isBlocked) R.string.user_blocked else R.string.user_unblocked)
    }
}
