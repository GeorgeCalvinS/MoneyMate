package com.example.moneymate.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetBudgetBinding
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.MonthlyBudget
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.setUpMoney
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.main.ProfileViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Formulir untuk membuat, mengubah, atau menghapus anggaran bulanan. */
class BudgetSheet : BottomSheetDialogFragment() {

    private var _binding: SheetBudgetBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetBudgetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val budget = viewModel.profile.value?.budget
        binding.tvFormTitle.setText(
            if (budget != null) R.string.budget_edit else R.string.budget_add
        )
        binding.btnDelete.isVisible = budget != null
        binding.btnDelete.setOnClickListener {
            viewModel.setBudget(null)
            dismiss()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val currency = viewModel.currency.first()
            binding.tilBudget.setUpMoney(currency.currency)
            binding.btnSave.setOnClickListener { save(currency) }
            if (budget != null && savedInstanceState == null) {
                binding.etBudget.setText(
                    currency.currency.group(currency.fromRupiah(budget.amount))
                )
            }
        }
    }

    private fun save(currency: HomeCurrency) {
        val amount = currency.toRupiah(
            currency.currency.parse(binding.etBudget.text.toString())
        )
        val error = amountError(amount)
        binding.tilBudget.error = error?.let(::getString)
        if (error != null) return

        viewModel.setBudget(MonthlyBudget(amount))
        dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "budget"

        fun show(fragmentManager: FragmentManager) = BudgetSheet().showOnce(fragmentManager, TAG)
    }
}
