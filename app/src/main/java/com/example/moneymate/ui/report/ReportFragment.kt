package com.example.moneymate.ui.report

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentReportBinding
import com.example.moneymate.databinding.ItemCategoryTotalBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.CategoryTotal
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionSummary
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.categoryTotals
import com.example.moneymate.model.monthTotals
import com.example.moneymate.ui.common.showIcon
import com.example.moneymate.ui.main.MainActivity
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Dates
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!
    private val transactionViewModel: TransactionViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val viewModel: ReportViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.root.padForStatusBar()
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnPreviousMonth.setOnClickListener { viewModel.moveMonth(-1) }
        binding.btnNextMonth.setOnClickListener { viewModel.moveMonth(1) }
        binding.toggleReportType.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                viewModel.showType(
                    if (checkedId == R.id.btnReportIncome) {
                        TransactionType.INCOME
                    } else {
                        TransactionType.EXPENSE
                    }
                )
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    transactionViewModel.transactions.filterNotNull(),
                    transactionViewModel.categories,
                    viewModel.selection,
                    profileViewModel.currency,
                    ::render
                ).collect()
            }
        }
    }

    private fun render(
        transactions: List<Transaction>,
        categories: List<Category>,
        selection: ReportSelection,
        currency: HomeCurrency
    ) {
        val month = selection.month
        val now = Date()
        val firstMonth = transactions.lastOrNull()?.date ?: now
        binding.tvMonth.text = Dates.monthLabel(month)
        binding.btnPreviousMonth.isEnabled = Dates.monthsBetween(firstMonth, month) > 0
        binding.btnNextMonth.isEnabled = Dates.monthsBetween(month, now) > 0

        val summary = TransactionSummary.of(transactions, month)
        binding.tvReportIncome.text = currency.format(summary.income)
        binding.tvReportExpense.text = currency.format(summary.expense)
        binding.tvReportDifference.text = currency.format(summary.income - summary.expense)

        // Grafik tetap di tempat saat memilih bulan yang sudah terlihat.
        val isInLatestMonths = Dates.monthsBetween(month, now) < CHART_MONTHS
        binding.chart.monthChart.show(
            totals = transactions.monthTotals(if (isInLatestMonths) now else month, CHART_MONTHS),
            currency = currency,
            selected = month,
            onMonthClick = viewModel::showMonth
        )

        val totals = transactions.categoryTotals(month, selection.type, categories)
        binding.categoryTotals.removeAllViews()
        totals.forEach { addCategoryRow(it, selection, currency) }
        binding.tvEmptyCategories.isVisible = totals.isEmpty()
        binding.tvEmptyCategories.setText(
            if (selection.type == TransactionType.INCOME) {
                R.string.no_income_this_month
            } else {
                R.string.no_expense_this_month
            }
        )
    }

    private fun addCategoryRow(
        total: CategoryTotal, selection: ReportSelection, currency: HomeCurrency
    ) {
        val row = ItemCategoryTotalBinding.inflate(layoutInflater, binding.categoryTotals, true)
        val percent = (total.share * 100).roundToInt()
        row.tvIcon.showIcon(total.category)
        row.tvCategory.text = total.category.name
        row.tvAmount.text = currency.format(total.amount)
        row.tvPercent.text = if (percent == 0) {
            getString(R.string.less_than_one_percent)
        } else {
            getString(R.string.percent, percent)
        }
        row.progressShare.setIndicatorColor(
            ContextCompat.getColor(
                requireContext(),
                if (total.category.kind == TransactionType.INCOME) {
                    R.color.chart_income
                } else {
                    R.color.chart_expense
                }
            )
        )
        row.progressShare.progress = (total.share * row.progressShare.max).roundToInt()
        row.root.setOnClickListener {
            (requireActivity() as MainActivity)
                .openCategory(selection.month, selection.type, total.category.id)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val CHART_MONTHS = 6
    }
}
