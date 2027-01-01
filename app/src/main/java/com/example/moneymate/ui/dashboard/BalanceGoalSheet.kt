package com.example.moneymate.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetBalanceGoalBinding
import com.example.moneymate.model.BalanceGoal
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import java.util.Date

/** Formulir untuk membuat, mengubah, atau menghapus target saldo. */
class BalanceGoalSheet : BottomSheetDialogFragment() {

    private var _binding: SheetBalanceGoalBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by activityViewModels()

    private var dueDate: Date? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetBalanceGoalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val goal = viewModel.profile.value?.balanceGoal
        binding.tvFormTitle.setText(
            if (goal != null) R.string.balance_goal_edit else R.string.balance_goal_add
        )
        binding.btnDelete.isVisible = goal != null
        dueDate = savedInstanceState?.getLong(KEY_DUE_DATE)?.takeIf { it != 0L }?.let(::Date)
        setupListeners()
        if (goal != null && savedInstanceState == null) {
            dueDate = goal.dueDate
            binding.etTarget.setText(Money.group(goal.amount))
        }
        showDueDate()
    }

    private fun setupListeners() {
        binding.etTarget.addTextChangedListener(MoneyInputWatcher(binding.etTarget))
        binding.tilTarget.clearErrorOnInput()
        binding.etDueDate.setOnClickListener { pickDueDate() }
        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.setOnClickListener {
            viewModel.setBalanceGoal(null)
            dismiss()
        }
        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun showDueDate() {
        binding.etDueDate.setText(dueDate?.let(Dates::fullDayLabel).orEmpty())
        if (dueDate != null) binding.tilDueDate.isErrorEnabled = false
    }

    private fun pickDueDate() {
        val today = Dates.toPickerMillis(Date())
        val selected = dueDate?.let(Dates::toPickerMillis)?.takeIf { it >= today }
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_date)
            .setSelection(selected)
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setStart(today)
                    .setValidator(DateValidatorPointForward.from(today))
                    .build()
            )
            .build()
        listenToPicker(picker)
        picker.showOnce(childFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            dueDate = Dates.fromPickerMillis(it, timeOfDay = Date())
            showDueDate()
        }
    }

    private fun save() {
        val target = Money.parse(binding.etTarget.text.toString())
        val targetError = amountError(target)
        val dueDate = dueDate
        binding.tilTarget.error = targetError?.let(::getString)
        binding.tilDueDate.error = getString(R.string.error_date_empty).takeIf { dueDate == null }
        if (targetError != null || dueDate == null) return

        viewModel.setBalanceGoal(BalanceGoal(target, dueDate))
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_DUE_DATE, dueDate?.time ?: 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "balance_goal"
        private const val TAG_DATE = "balance_goal_date"
        private const val KEY_DUE_DATE = "due_date"

        fun show(fragmentManager: FragmentManager) =
            BalanceGoalSheet().showOnce(fragmentManager, TAG)
    }
}
