package com.example.moneymate.ui.transaction

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemCategoryChipBinding
import com.example.moneymate.databinding.SheetTransactionFormBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.resolve
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.example.moneymate.util.padForKeyboard
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

/** Formulir untuk menambah transaksi, atau mengubah transaksi yang sudah ada. */
class TransactionFormSheet : BottomSheetDialogFragment() {

    private var _binding: SheetTransactionFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TransactionViewModel by activityViewModels()

    /** Null saat menambah transaksi baru. */
    private val transactionId: String?
        get() = arguments?.getString(ARG_ID)

    private var date = Date()
    private var categoryId: String? = null

    private val type: TransactionType
        get() = if (binding.toggleType.checkedButtonId == R.id.btnIncome) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetTransactionFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForKeyboard()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }

        val isEditing = transactionId != null
        binding.tvFormTitle.setText(
            if (isEditing) R.string.edit_transaction else R.string.add_transaction
        )
        binding.btnDelete.isVisible = isEditing
        savedInstanceState?.let {
            date = Date(it.getLong(KEY_DATE))
            categoryId = it.getString(KEY_CATEGORY)
        }
        showDate()
        setupListeners()

        viewLifecycleOwner.lifecycleScope.launch {
            if (isEditing && savedInstanceState == null) {
                viewModel.transactions.filterNotNull().first()
                fillForm()
            }
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.categories.collect { showCategories() }
            }
        }
    }

    private fun setupListeners() {
        binding.etAmount.addTextChangedListener(MoneyInputWatcher(binding.etAmount))
        binding.toggleType.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) showCategories()
        }
        binding.chipsCategory.setOnCheckedStateChangeListener { group, checkedIds ->
            checkedIds.firstOrNull()?.let {
                categoryId = group.findViewById<View>(it).tag as String
                binding.tvCategoryError.isVisible = false
            }
        }
        binding.etDate.setOnClickListener { pickDate() }
        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.setOnClickListener {
            transactionId?.let(viewModel::find)?.let(viewModel::delete)
            dismiss()
        }
        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun fillForm() {
        val transaction = transactionId?.let(viewModel::find)
        if (transaction == null) {
            dismiss()
            return
        }
        date = transaction.date
        categoryId = transaction.categoryId
        binding.toggleType.check(
            if (transaction.type == TransactionType.INCOME) R.id.btnIncome else R.id.btnExpense
        )
        binding.etAmount.setText(Money.group(transaction.amount))
        binding.etNote.setText(transaction.note)
        showDate()
    }

    private fun showCategories() {
        val all = viewModel.categories.value
        val choices = all.filter { it.kind == type }.toMutableList()
        // Kategori lama tetap bisa dipilih walau sudah dihapus dari daftar.
        val current = categoryId?.let(all::resolve)
        if (current != null && current.id.isNotEmpty() && current.kind == type &&
            choices.none { it.id == current.id }
        ) {
            choices.add(current)
        }

        binding.chipsCategory.removeAllViews()
        choices.forEach(::addCategoryChip)
    }

    private fun addCategoryChip(category: Category) {
        val chip = ItemCategoryChipBinding
            .inflate(layoutInflater, binding.chipsCategory, false).root
        chip.id = View.generateViewId()
        chip.tag = category.id
        chip.text = getString(R.string.category_with_icon, category.icon, category.name)
        binding.chipsCategory.addView(chip)
        chip.isChecked = category.id == categoryId
    }

    private fun showDate() {
        binding.etDate.setText(Dates.fullDayLabel(date))
    }

    private fun pickDate() {
        if (childFragmentManager.findFragmentByTag(TAG_DATE) != null) return
        val today = Dates.toPickerMillis(Date())
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_date)
            .setSelection(Dates.toPickerMillis(date))
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setEnd(today)
                    .setValidator(DateValidatorPointBackward.before(today))
                    .build()
            )
            .build()
        listenToPicker(picker)
        picker.show(childFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            date = Dates.fromPickerMillis(it, timeOfDay = date)
            showDate()
        }
    }

    private fun save() {
        val amount = Money.parse(binding.etAmount.text.toString())
        // Kategori dari jenis lain tidak ikut tersimpan setelah jenisnya diganti.
        val category = binding.chipsCategory.checkedChipId
            .takeIf { it != View.NO_ID }
            ?.let { binding.chipsCategory.findViewById<View>(it).tag as String }

        binding.tilAmount.error = when {
            amount <= 0 -> getString(R.string.error_amount_empty)
            amount > Money.MAX -> getString(R.string.error_amount_too_big)
            else -> null
        }
        binding.tvCategoryError.isVisible = category == null
        if (binding.tilAmount.error != null || category == null) return

        val id = transactionId
        val note = binding.etNote.text.toString().trim()
        val entered = Transaction(
            type = type, amount = amount, categoryId = category, date = date, note = note
        )
        if (id == null) {
            viewModel.save(entered)
        } else {
            // Transaksi bisa sudah dihapus dari HP lain saat formulir ini terbuka.
            viewModel.find(id)?.let {
                viewModel.save(entered.copy(id = id, shop = it.shop, billId = it.billId))
            }
        }
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_DATE, date.time)
        outState.putString(KEY_CATEGORY, categoryId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "transaction_form"
        private const val TAG_DATE = "transaction_date"
        private const val ARG_ID = "transaction_id"
        private const val KEY_DATE = "date"
        private const val KEY_CATEGORY = "category"

        /** Isi [transactionId] untuk mengubah transaksi yang sudah ada. */
        fun show(fragmentManager: FragmentManager, transactionId: String? = null) {
            // Dua ketukan cepat tidak membuka dua formulir.
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            TransactionFormSheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, transactionId) }
            }.show(fragmentManager, TAG)
        }
    }
}
