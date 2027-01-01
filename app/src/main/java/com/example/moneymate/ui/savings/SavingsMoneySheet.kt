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
import com.example.moneymate.model.CurrencyAmount
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.forPurchases
import com.example.moneymate.model.walletsOf
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.setUpMoney
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Money
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

/** Menambah uang ke target tabungan, atau mengambilnya kembali. */
class SavingsMoneySheet : BottomSheetDialogFragment() {

    private var _binding: SheetSavingsMoneyBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SavingsViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val transactionViewModel: TransactionViewModel by activityViewModels()

    private val goal: SavingsGoal?
        get() = arguments?.getString(ARG_ID)?.let(viewModel::find)

    /** Uang di saldo utama yang masih bisa ditabung. */
    private val mainBalance: Long
        get() = walletsOf(
            transactionViewModel.transactions.value.orEmpty(), viewModel.goals.value.orEmpty()
        ).main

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
        binding.toggleDirection.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) showNote()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val currency = profileViewModel.currency.first()
            binding.tilAmount.setUpMoney(currency.currency)
            binding.btnSave.setOnClickListener { save(currency) }
            viewModel.goals.filterNotNull().first()
            transactionViewModel.transactions.filterNotNull().first()
            showGoal(currency)
        }
    }

    private fun showGoal(currency: HomeCurrency) {
        val goal = goal
        if (goal == null) {
            dismiss()
            return
        }
        binding.tvGoalName.text = goal.name
        binding.tvGoalAmount.text = getString(
            R.string.saved_of_target, currency.format(goal.saved), currency.format(goal.target)
        )
        binding.tvMainBalance.text =
            getString(R.string.main_balance_now, currency.format(mainBalance))
        showNote()
    }

    private fun showNote() {
        binding.tilAmount.isErrorEnabled = false
        binding.tvNote.setText(
            when (binding.toggleDirection.checkedButtonId) {
                R.id.btnTake -> R.string.savings_take_note
                R.id.btnSpend -> R.string.savings_spend_note
                else -> R.string.savings_add_note
            }
        )
    }

    private fun save(currency: HomeCurrency) {
        val goal = goal ?: return dismiss()
        val typed = currency.currency.parse(binding.etAmount.text.toString())
        val isAdding = binding.toggleDirection.checkedButtonId == R.id.btnAdd
        // Semua uang yang terlihat bisa dipindahkan, walau kursnya membulatkan nominalnya.
        val available = if (isAdding) mainBalance else goal.saved
        val isEverything = available > 0 && typed == currency.fromRupiah(available)
        val amount = if (isEverything) available else currency.toRupiah(typed)
        val error = amountError(amount) ?: when {
            !isAdding && amount > goal.saved -> R.string.error_not_enough_savings
            isAdding && amount > available -> R.string.error_not_enough_balance
            isAdding && goal.saved + amount > Money.MAX -> R.string.error_amount_too_big
            else -> null
        }
        binding.tilAmount.error = error?.let(::getString)
        if (error != null) return

        when (binding.toggleDirection.checkedButtonId) {
            R.id.btnTake -> viewModel.takeMoney(goal, amount)
            R.id.btnSpend -> viewModel.spendMoney(goal, purchaseOf(goal, amount, currency.original(typed)))
            else -> viewModel.addMoney(goal, amount)
        }
        dismiss()
    }

    private fun purchaseOf(goal: SavingsGoal, amount: Long, original: CurrencyAmount?) = Transaction(
        type = TransactionType.EXPENSE,
        amount = amount,
        categoryId = transactionViewModel.categories.value.forPurchases()?.id.orEmpty(),
        date = Date(),
        note = goal.name,
        original = original
    )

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
