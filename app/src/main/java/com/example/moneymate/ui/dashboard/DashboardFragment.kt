package com.example.moneymate.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentDashboardBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionSummary
import com.example.moneymate.model.categoryOf
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.monthTotals
import com.example.moneymate.ui.main.MainActivity
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.transaction.TransactionAdapter
import com.example.moneymate.ui.transaction.TransactionFormSheet
import com.example.moneymate.ui.transaction.TransactionListItem
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.ui.transaction.openTransaction
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.labelRes
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val transactionViewModel: TransactionViewModel by activityViewModels()

    private val adapter = TransactionAdapter(::openTransaction)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentTransactions.adapter = adapter
        binding.tvOpenReport.setOnClickListener {
            (activity as? MainActivity)?.openReportFragment()
        }
        binding.fabAddTransaction.setOnClickListener {
            TransactionFormSheet.show(parentFragmentManager)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { profileViewModel.profile.filterNotNull().collect(::renderProfile) }
                combine(
                    transactionViewModel.transactions.filterNotNull(),
                    transactionViewModel.categories,
                    ::Pair
                ).collect { (transactions, categories) ->
                    renderTransactions(transactions, categories)
                }
            }
        }
    }

    private fun renderProfile(profile: UserProfile) {
        binding.tvGreeting.text = getString(R.string.greeting, profile.name)
        binding.tvRoleBadge.setText(profile.role.labelRes)
    }

    private fun renderTransactions(transactions: List<Transaction>, categories: List<Category>) {
        val now = Date()
        val summary = TransactionSummary.of(transactions, month = now)
        binding.tvMonthSummary.text = getString(R.string.month_summary, Dates.monthLabel(now))
        binding.tvTotalBalance.text = Money.format(summary.balance)
        binding.tvTotalIncome.text = Money.format(summary.income)
        binding.tvTotalExpense.text = Money.format(summary.expense)
        binding.tvChartPlaceholder.isVisible = transactions.isEmpty()
        binding.chart.root.isVisible = transactions.isNotEmpty()
        binding.chart.monthChart.show(transactions.monthTotals(lastMonth = now))

        adapter.submitList(
            transactions.take(RECENT_COUNT).map {
                TransactionListItem.Row(it, categories.categoryOf(it), showDate = true)
            }
        )
        binding.tvEmptyRecent.isVisible = transactions.isEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvRecentTransactions.adapter = null
        _binding = null
    }

    private companion object {
        const val RECENT_COUNT = 5
    }
}
