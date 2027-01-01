package com.example.moneymate.ui.savings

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
import com.example.moneymate.databinding.FragmentSavingsBinding
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class SavingsFragment : Fragment() {

    private var _binding: FragmentSavingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SavingsViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    private val adapter = SavingsAdapter(
        onEdit = { GoalFormSheet.show(parentFragmentManager, it.id) },
        onChangeMoney = { SavingsMoneySheet.show(parentFragmentManager, it.id) }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSavingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForStatusBar()

        binding.rvSavingsGoals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSavingsGoals.adapter = adapter
        binding.fabAddGoal.setOnClickListener { GoalFormSheet.show(parentFragmentManager) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    viewModel.goals.filterNotNull(), profileViewModel.currency, ::Pair
                ).collect { (goals, currency) ->
                    adapter.currency = currency
                    adapter.submitList(goals)
                    binding.tvEmptySavings.isVisible = goals.isEmpty()
                    binding.tvSavingsSummary.text = if (goals.isEmpty()) {
                        getString(R.string.savings_subtitle)
                    } else {
                        getString(
                            R.string.savings_summary,
                            currency.format(goals.sumOf { it.saved }), goals.size
                        )
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSavingsGoals.adapter = null
        _binding = null
    }
}
