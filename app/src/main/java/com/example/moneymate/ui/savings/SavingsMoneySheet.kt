package com.example.moneymate.ui.savings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetSavingsMoneyBinding
import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Menambah uang ke target tabungan, atau mengambilnya kembali. */
class SavingsMoneySheet : BottomSheetDialogFragment() {

    private var _binding: SheetSavingsMoneyBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SavingsViewModel by activityViewModels()

    private val goal: SavingsGoal?
        get() = arguments?.getString(ARG_ID)?.let(viewModel::find)

    private val isTaking: Boolean
        get() = binding.toggleDirection.checkedButtonId == R.id.btnTake

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetSavingsMoneyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)
        binding.etAmount.addTextChangedListener(MoneyInputWatcher(binding.etAmount))
        binding.tilAmount.clearErrorOnInput()
        binding.btnSave.setOnClickListener { save() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.goals.filterNotNull().first()
            showGoal()
        }
    }

    private fun showGoal() {
        val goal = goal
        if (goal == null) {
            dismiss()
            return
        }
        binding.tvGoalName.text = goal.name
        binding.tvGoalAmount.text = getString(
            R.string.saved_of_target, Money.format(goal.saved), Money.format(goal.target)
        )
    }

    private fun save() {
        val goal = goal ?: return dismiss()
        val amount = Money.parse(binding.etAmount.text.toString())
        val error = amountError(amount) ?: when {
            isTaking && amount > goal.saved -> R.string.error_not_enough_savings
            !isTaking && goal.saved + amount > Money.MAX -> R.string.error_amount_too_big
            else -> null
        }
        binding.tilAmount.error = error?.let(::getString)
        if (error != null) return

        if (isTaking) viewModel.takeMoney(goal, amount) else viewModel.addMoney(goal, amount)
        dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "savings_money"
        private const val ARG_ID = "goal_id"

        fun show(fragmentManager: FragmentManager, goalId: String) {
            SavingsMoneySheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, goalId) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
