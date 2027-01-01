package com.example.moneymate.ui.transaction

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentTransactionBinding
import com.example.moneymate.model.TransactionType
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TransactionViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    private val adapter = TransactionAdapter(::openTransaction)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForStatusBar()

        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransactions.adapter = adapter
        setupFilter()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { profileViewModel.currency.collect { adapter.currency = it } }
                viewModel.listItems.filterNotNull().collect(::render)
            }
        }
    }

    private fun setupFilter() {
        val filter = viewModel.filter.value
        binding.etSearch.setText(filter.query)
        binding.chipsType.check(
            when (filter.type) {
                TransactionType.INCOME -> R.id.chipIncome
                TransactionType.EXPENSE -> R.id.chipExpense
                else -> R.id.chipAll
            }
        )

        binding.etSearch.doAfterTextChanged { viewModel.search(it.toString()) }
        binding.chipsType.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.showOnly(
                when (checkedIds.firstOrNull()) {
                    R.id.chipIncome -> TransactionType.INCOME
                    R.id.chipExpense -> TransactionType.EXPENSE
                    else -> null
                }
            )
        }
    }

    private fun render(items: List<TransactionListItem>) {
        adapter.submitList(items)
        binding.tvEmptyTransactions.isVisible = items.isEmpty()
        binding.tvEmptyTransactions.setText(
            if (viewModel.transactions.value.isNullOrEmpty()) {
                R.string.empty_transactions
            } else {
                R.string.no_matching_transactions
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvTransactions.adapter = null
        _binding = null
    }
}
