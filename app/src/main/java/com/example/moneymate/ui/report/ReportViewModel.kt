package com.example.moneymate.ui.report

import androidx.lifecycle.ViewModel
import com.example.moneymate.model.TransactionType
import com.example.moneymate.util.Dates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date

data class ReportSelection(
    val month: Date = Date(),
    val type: TransactionType = TransactionType.EXPENSE
)

/** Pilihan bulan dan jenis di Laporan. Datanya sendiri berasal dari TransactionViewModel. */
class ReportViewModel : ViewModel() {

    private val _selection = MutableStateFlow(ReportSelection())
    val selection: StateFlow<ReportSelection> = _selection.asStateFlow()

    fun showMonth(month: Date) = _selection.update { it.copy(month = month) }

    fun moveMonth(months: Int) =
        _selection.update { it.copy(month = Dates.plusMonths(it.month, months)) }

    fun showType(type: TransactionType) = _selection.update { it.copy(type = type) }
}
