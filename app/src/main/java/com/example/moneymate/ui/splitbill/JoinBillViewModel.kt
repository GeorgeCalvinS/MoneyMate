package com.example.moneymate.ui.splitbill

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymate.R
import com.example.moneymate.data.BillNotFoundException
import com.example.moneymate.data.SplitBillRepository
import com.example.moneymate.model.BillInvite
import com.example.moneymate.ui.auth.messageFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class JoinBillState(
    val isLoading: Boolean = false,
    @StringRes val error: Int? = null,
    val joinedBillId: String? = null
)

class JoinBillViewModel : ViewModel() {

    private val repository = SplitBillRepository()

    private val _state = MutableStateFlow(JoinBillState())
    val state: StateFlow<JoinBillState> = _state.asStateFlow()

    fun join(text: String) {
        if (_state.value.isLoading) return
        val billId = BillInvite.billIdIn(text)
        if (billId == null) {
            showError(R.string.error_code_invalid)
            return
        }
        _state.value = JoinBillState(isLoading = true)
        viewModelScope.launch {
            _state.value = try {
                repository.join(billId)
                JoinBillState(joinedBillId = billId)
            } catch (_: BillNotFoundException) {
                JoinBillState(error = R.string.error_bill_not_found)
            } catch (_: TimeoutCancellationException) {
                JoinBillState(error = R.string.error_network)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JoinBillState(error = messageFor(e))
            }
        }
    }

    fun showError(@StringRes message: Int) {
        _state.value = JoinBillState(error = message)
    }

    fun clearError() {
        if (_state.value.error != null) _state.value = JoinBillState()
    }
}
