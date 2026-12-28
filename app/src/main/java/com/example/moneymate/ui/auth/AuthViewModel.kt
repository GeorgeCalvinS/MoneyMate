package com.example.moneymate.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.AccountBlockedException
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.UserProfile
import com.example.moneymate.util.AuthValidator
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    @StringRes val nameError: Int? = null,
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val confirmError: Int? = null,
    @StringRes val message: Int? = null,
    val profile: UserProfile? = null
) {
    val hasFieldError: Boolean
        get() = listOf(nameError, emailError, passwordError, confirmError).any { it != null }
}

class AuthViewModel : ViewModel() {

    private val repository = AuthRepository()

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        val checked = AuthUiState(
            emailError = emailError(email),
            passwordError = R.string.error_password_empty.takeIf { password.isEmpty() }
        )
        submit(checked) {
            val profile = repository.login(email.trim(), password)
            _state.update { it.copy(profile = profile) }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        profileType: ProfileType
    ) {
        val checked = AuthUiState(
            nameError = R.string.error_name_empty.takeUnless { AuthValidator.isValidName(name) },
            emailError = emailError(email),
            passwordError = R.string.error_password_short
                .takeUnless { AuthValidator.isLongEnough(password) },
            confirmError = R.string.error_password_mismatch
                .takeIf { password != confirmPassword }
        )
        submit(checked) {
            val profile = repository.register(name.trim(), email.trim(), password, profileType)
            _state.update { it.copy(profile = profile) }
        }
    }

    fun resetPassword(email: String) {
        submit(AuthUiState(emailError = emailError(email))) {
            repository.sendPasswordReset(email.trim())
            _state.update { it.copy(message = R.string.reset_email_sent) }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    @StringRes
    private fun emailError(email: String): Int? =
        R.string.error_email_invalid.takeUnless { AuthValidator.isValidEmail(email.trim()) }

    private fun submit(checked: AuthUiState, action: suspend () -> Unit) {
        if (_state.value.isLoading) return
        _state.value = checked
        if (checked.hasFieldError) return

        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = messageFor(e)) }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}

@StringRes
fun messageFor(error: Exception): Int = when (error) {
    is AccountBlockedException -> R.string.error_account_blocked
    // Harus dicek sebelum InvalidCredentials karena merupakan turunannya.
    is FirebaseAuthWeakPasswordException -> R.string.error_password_weak
    is FirebaseAuthInvalidCredentialsException -> R.string.error_wrong_credentials
    is FirebaseAuthInvalidUserException ->
        if (error.errorCode == "ERROR_USER_DISABLED") {
            R.string.error_account_blocked
        } else {
            R.string.error_wrong_credentials
        }
    is FirebaseAuthUserCollisionException -> R.string.error_email_used
    is FirebaseNetworkException -> R.string.error_network
    is FirebaseTooManyRequestsException -> R.string.error_too_many_requests
    is FirebaseFirestoreException ->
        if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            R.string.error_network
        } else {
            R.string.error_unknown
        }
    else -> R.string.error_unknown
}
