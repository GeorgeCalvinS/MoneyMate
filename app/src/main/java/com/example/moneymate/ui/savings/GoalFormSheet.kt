package com.example.moneymate.ui.savings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetGoalFormBinding
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.setUpMoney
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.Dates
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

/** Formulir untuk menambah target tabungan, atau mengubah yang sudah ada. */
class GoalFormSheet : BottomSheetDialogFragment() {

    private var _binding: SheetGoalFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SavingsViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    /** Null saat menambah target baru. */
    private val goalId: String?
        get() = arguments?.getString(ARG_ID)

    private var dueDate: Date? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetGoalFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val isEditing = goalId != null
        binding.tvFormTitle.setText(if (isEditing) R.string.edit_goal else R.string.add_goal)
        binding.btnDelete.isVisible = isEditing
        dueDate = savedInstanceState?.getLong(KEY_DUE_DATE)?.takeIf { it != 0L }?.let(::Date)
        showDueDate()
        setupListeners()

        viewLifecycleOwner.lifecycleScope.launch {
            val currency = profileViewModel.currency.first()
            binding.tilTarget.setUpMoney(currency.currency)
            binding.btnSave.setOnClickListener { save(currency) }
            if (isEditing && savedInstanceState == null) {
                viewModel.goals.filterNotNull().first()
                fillForm(currency)
            }
        }
    }

    private fun setupListeners() {
        binding.tilName.clearErrorOnInput()
        binding.etDueDate.setOnClickListener { pickDueDate() }
        binding.tilDueDate.setEndIconOnClickListener {
            dueDate = null
            showDueDate()
        }
        binding.btnDelete.setOnClickListener {
            goalId?.let(viewModel::find)?.let(viewModel::delete)
            dismiss()
        }
        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun fillForm(currency: HomeCurrency) {
        val goal = goalId?.let(viewModel::find)
        if (goal == null) {
            dismiss()
            return
        }
        dueDate = goal.dueDate
        binding.etName.setText(goal.name)
        binding.etTarget.setText(currency.currency.group(currency.fromRupiah(goal.target)))
        showDueDate()
    }

    private fun showDueDate() {
        binding.etDueDate.setText(dueDate?.let(Dates::fullDayLabel).orEmpty())
        binding.tilDueDate.isEndIconVisible = dueDate != null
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

    private fun save(currency: HomeCurrency) {
        val name = binding.etName.text.toString().trim()
        val target = currency.toRupiah(
            currency.currency.parse(binding.etTarget.text.toString())
        )
        val targetError = amountError(target)
        binding.tilName.error = getString(R.string.error_goal_name_empty).takeIf { name.isEmpty() }
        binding.tilTarget.error = targetError?.let(::getString)
        if (name.isEmpty() || targetError != null) return

        viewModel.save(
            SavingsGoal(id = goalId.orEmpty(), name = name, target = target, dueDate = dueDate)
        )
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
        private const val TAG = "goal_form"
        private const val TAG_DATE = "goal_date"
        private const val ARG_ID = "goal_id"
        private const val KEY_DUE_DATE = "due_date"

        /** Isi [goalId] untuk mengubah target yang sudah ada. */
        fun show(fragmentManager: FragmentManager, goalId: String? = null) {
            GoalFormSheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, goalId) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
