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
import com.example.moneymate.model.BalanceGoal
import com.example.moneymate.model.Category
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionSummary
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.Wallets
import com.example.moneymate.model.categoryOf
import com.example.moneymate.model.dailyAllowance
import com.example.moneymate.model.walletsOf
import com.example.moneymate.ui.main.MainActivity
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.receipt.ScanReceiptActivity
import com.example.moneymate.ui.savings.SavingsViewModel
import com.example.moneymate.ui.transaction.TransactionAdapter
import com.example.moneymate.ui.transaction.TransactionListItem
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.ui.transaction.openTransaction
import com.example.moneymate.util.Dates
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val savingsViewModel: SavingsViewModel by activityViewModels()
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
        binding.root.padForStatusBar()

        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentTransactions.adapter = adapter
        val main = requireActivity() as MainActivity
        binding.btnProfile.setOnClickListener { main.openProfile() }
        binding.btnOpenScan.setOnClickListener { ScanReceiptActivity.start(requireContext()) }
        binding.btnOpenReport.setOnClickListener { main.openReport() }
        binding.groupWallets.setOnClickListener { main.openSavings() }
        binding.cardBalanceGoal.setOnClickListener { BalanceGoalSheet.show(parentFragmentManager) }
        binding.btnSeeAll.setOnClickListener { main.openTransactions() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { profileViewModel.profile.filterNotNull().collect(::renderProfile) }
                launch {
                    combine(
                        transactionViewModel.transactions.filterNotNull(),
                        savingsViewModel.goals.filterNotNull(),
                        profileViewModel.profile.filterNotNull()
                    ) { transactions, goals, profile ->
                        renderBalance(
                            walletsOf(transactions, goals), profile.balanceGoal, profile.currency
                        )
                    }.collect()
                }
                combine(
                    transactionViewModel.transactions.filterNotNull(),
                    transactionViewModel.categories,
                    profileViewModel.currency,
                    ::Triple
                ).collect { (transactions, categories, currency) ->
                    renderTransactions(transactions, categories, currency)
                }
            }
        }
    }

    private fun renderProfile(profile: UserProfile) {
        binding.tvGreeting.text = getString(R.string.greeting, profile.name)
        binding.btnProfile.text = profile.name.take(1).uppercase()
    }

    private fun renderBalance(wallets: Wallets, goal: BalanceGoal?, currency: HomeCurrency) {
        val now = Date()
        binding.tvTotalBalance.text = currency.format(wallets.main)
        binding.groupWallets.isVisible = wallets.savings > 0
        binding.tvInSavings.text = currency.format(wallets.savings)
        binding.tvTotalMoney.text = currency.format(wallets.total)

        val allowance = dailyAllowance(wallets.main, today = now, goal = goal)
        binding.tvAllowance.isVisible = allowance.amount > 0
        binding.tvAllowance.text = getString(
            R.string.allowance,
            currency.format(allowance.amount), Dates.dayAndMonthLabel(allowance.until)
        )
        renderGoal(wallets.main, goal, currency, now)
    }

    private fun renderGoal(
        balance: Long, goal: BalanceGoal?, currency: HomeCurrency, today: Date
    ) {
        binding.archBalanceGoal.isVisible = goal != null
        binding.tvBalanceGoalAmount.isVisible = goal != null
        binding.tvBalanceGoalTitle.setText(
            if (goal == null) R.string.balance_goal_add else R.string.balance_goal_title
        )
        if (goal == null) {
            binding.tvBalanceGoalStatus.setText(R.string.balance_goal_empty)
            return
        }
        binding.archBalanceGoal.show(goal.percent(balance))
        binding.tvBalanceGoalAmount.text = getString(
            R.string.saved_of_target, currency.format(balance), currency.format(goal.amount)
        )
        val dueDate = Dates.dayAndMonthLabel(goal.dueDate)
        val missing = currency.format(goal.remaining(balance))
        binding.tvBalanceGoalStatus.text = when {
            goal.isReached(balance) && goal.daysLeft(today) > 0 ->
                getString(R.string.balance_goal_reached, dueDate)
            goal.isReached(balance) -> getString(R.string.balance_goal_done)
            goal.isOverdue(today) -> getString(R.string.balance_goal_overdue, dueDate, missing)
            goal.daysLeft(today) == 0 -> getString(R.string.balance_goal_last_day, missing)
            else -> getString(
                R.string.balance_goal_plan,
                dueDate, currency.format(goal.neededPerDay(balance, today))
            )
        }
    }

    private fun renderTransactions(transactions: List<Transaction>, categories: List<Category>,
        currency: HomeCurrency) {
        val now = Date()
        val summary = TransactionSummary.of(transactions, month = now)
        val spentPercent = summary.spentPercent
        binding.tvMonth.text = Dates.monthLabel(now)
        binding.tvSpentShare.text = if (spentPercent == null) {
            getString(R.string.no_income_yet)
        } else {
            getString(R.string.spent_share, spentPercent)
        }
        // Sedikit pun pengeluarannya tetap terlihat di batangnya.
        binding.progressSpent.progress =
            if (summary.expense > 0) (spentPercent ?: 100).coerceAtLeast(5) else 0
        binding.tvTotalIncome.text = currency.format(summary.income)
        binding.tvTotalExpense.text = currency.format(summary.expense)

        adapter.currency = currency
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
