package com.example.moneymate.ui.admin

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.CategoryRepository
import com.example.moneymate.model.Category
import com.example.moneymate.model.ProfileType
import com.example.moneymate.ui.common.UiEvents
import com.google.firebase.FirebaseException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ManageCategoriesViewModel : ViewModel() {

    private val repository = CategoryRepository()

    val events = UiEvents()

    private val _profileType = MutableStateFlow(ProfileType.STUDENT)
    val profileType: StateFlow<ProfileType> = _profileType.asStateFlow()

    val categories: StateFlow<List<Category>> = _profileType
        .flatMapLatest { type ->
            repository.observe(type).catch { events.show(R.string.error_load_categories) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun showProfile(type: ProfileType) {
        _profileType.value = type
    }

    fun save(category: Category) = change(R.string.category_saved) { repository.save(category) }

    fun delete(category: Category) =
        change(R.string.category_deleted) { repository.delete(category) }

    private fun change(@StringRes success: Int, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                events.show(success)
            } catch (_: FirebaseException) {
                events.show(R.string.error_save_category)
            }
        }
    }
}
