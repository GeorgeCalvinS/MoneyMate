package com.example.moneymate.ui.recurring

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemCategoryChipBinding
import com.example.moneymate.databinding.SheetRecurringBillBinding
import com.example.moneymate.model.BillCycle
import com.example.moneymate.model.Category
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.resolve
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.setUpMoney
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Dates
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

/** Formulir untuk menambah tagihan rutin, atau mengubah yang sudah ada. */
class RecurringBillSheet : BottomSheetDialogFragment() {

    private var _binding: SheetRecurringBillBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecurringBillViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val transactionViewModel: TransactionViewModel by activityViewModels()

    /** Null saat menambah tagihan baru. */
    private val billId: String?
        get() = arguments?.getString(ARG_ID)

    private var dueDate: Date? = null
    private var categoryId: String? = null
    private var categories: List<Category> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetRecurringBillBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val isEditing = billId != null
        binding.tvFormTitle.setText(
            if (isEditing) R.string.recurring_edit else R.string.recurring_add
        )
        binding.btnDelete.isVisible = isEditing
        binding.chipsExample.isVisible = !isEditing
        savedInstanceState?.let {
            dueDate = it.getLong(KEY_DUE_DATE).takeIf { millis -> millis != 0L }?.let(::Date)
            categoryId = it.getString(KEY_CATEGORY)
        }
        showDueDate()
        setupListeners()

        viewLifecycleOwner.lifecycleScope.launch {
            val currency = profileViewModel.currency.first()
            binding.tilAmount.setUpMoney(currency.currency)
            binding.btnSave.setOnClickListener { save(currency) }
            categories = transactionViewModel.categories.first { it.isNotEmpty() }
                .filter { it.kind == TransactionType.EXPENSE }
            if (isEditing && savedInstanceState == null) {
                viewModel.bills.filterNotNull().first()
                fillForm(currency)
            }
            showCategories()
            if (!isEditing) examples.forEach(::addExample)
        }
    }

    private fun setupListeners() {
        binding.tilName.clearErrorOnInput()
        binding.etDueDate.setOnClickListener { pickDueDate() }
        binding.tilDueDate.setEndIconOnClickListener { pickDueDate() }
        binding.btnDelete.setOnClickListener {
            billId?.let(viewModel::find)?.let(viewModel::delete)
            dismiss()
        }
        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (childFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun fillForm(currency: HomeCurrency) {
        val bill = billId?.let(viewModel::find)
        if (bill == null) {
            dismiss()
            return
        }
        dueDate = bill.dueDate
        categoryId = bill.categoryId
        // Kategori lama tetap bisa dipilih walau sudah dihapus dari daftar.
        val current = transactionViewModel.categories.value.resolve(bill.categoryId)
        if (current.id.isNotEmpty()) categories = (categories + current).distinctBy { it.id }
        binding.etName.setText(bill.name)
        binding.etAmount.setText(currency.currency.group(currency.fromRupiah(bill.amount)))
        binding.toggleCycle.check(
            if (bill.cycle == BillCycle.YEARLY) R.id.btnYearly else R.id.btnMonthly
        )
        showDueDate()
    }

    private fun showCategories() {
        binding.chipsCategory.removeAllViews()
        categories.forEach { category ->
            val chip =
                ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsCategory, false).root
            chip.text = category.name
            chip.isChecked = category.id == categoryId
            chip.setOnClickListener {
                categoryId = category.id
                binding.tvCategoryError.isVisible = false
            }
            binding.chipsCategory.addView(chip)
        }
    }

    /** Mengisi nama dan kategorinya dengan satu ketukan. */
    private fun addExample(example: Example) {
        val chip = ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsExample, true).root
        chip.text = example.name
        chip.isCheckable = false
        chip.setOnClickListener {
            binding.etName.setText(example.name)
            binding.etName.setSelection(binding.etName.length())
            categories.firstOrNull { it.icon == example.categoryIcon }?.let {
                categoryId = it.id
                binding.tvCategoryError.isVisible = false
                showCategories()
            }
            binding.etAmount.requestFocus()
        }
    }

    private fun showDueDate() {
        binding.etDueDate.setText(dueDate?.let(Dates::fullDayLabel).orEmpty())
        binding.tilDueDate.isErrorEnabled = false
    }

    private fun pickDueDate() {
        val today = Dates.toPickerMillis(Date())
        val selected = dueDate?.let(Dates::toPickerMillis)
        // Tagihan yang sudah lewat tetap bisa memakai tanggal lamanya.
        val earliest = minOf(today, selected ?: today)
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_date)
            .setSelection(selected)
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setStart(earliest)
                    .setValidator(DateValidatorPointForward.from(earliest))
                    .build()
            )
            .build()
        listenToPicker(picker)
        picker.showOnce(childFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            // Tengah hari, agar tanggalnya tetap sama jika zona waktu HP sedikit berubah.
            dueDate = Dates.fromPickerMillis(it, timeOfDay = Dates.atHour(Date(), 12))
            showDueDate()
        }
    }

    private fun save(currency: HomeCurrency) {
        val name = binding.etName.text.toString().trim()
        val old = billId?.let(viewModel::find)
        val typed = currency.currency.parse(binding.etAmount.text.toString())
        // Nominal yang tidak diubah tidak ikut dibulatkan lagi oleh kursnya.
        val amount = old?.amount?.takeIf { currency.fromRupiah(it) == typed }
            ?: currency.toRupiah(typed)
        val dueDate = dueDate
        val category = categoryId?.takeIf { id -> categories.any { it.id == id } }

        val amountError = amountError(amount)
        binding.tilName.error =
            getString(R.string.error_recurring_name_empty).takeIf { name.isEmpty() }
        binding.tilAmount.error = amountError?.let(::getString)
        binding.tilDueDate.error =
            getString(R.string.error_recurring_date_empty).takeIf { dueDate == null }
        binding.tvCategoryError.isVisible = category == null
        if (name.isEmpty() || amountError != null || dueDate == null || category == null) return

        viewModel.save(
            RecurringBill(
                id = billId.orEmpty(),
                name = name,
                amount = amount,
                categoryId = category,
                cycle = if (binding.toggleCycle.checkedButtonId == R.id.btnYearly) {
                    BillCycle.YEARLY
                } else {
                    BillCycle.MONTHLY
                },
                dueDate = dueDate,
                // Tanggal 31 yang sedang jatuh di 28 Februari tetap diingat sebagai 31.
                dueDay = old?.dueDay?.takeIf { dueDate == old.dueDate }
                    ?: Dates.dayOfMonth(dueDate)
            )
        )
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_DUE_DATE, dueDate?.time ?: 0)
        outState.putString(KEY_CATEGORY, categoryId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class Example(val name: String, val categoryIcon: String)

    companion object {
        private const val TAG = "recurring_bill"
        private const val TAG_DATE = "recurring_bill_date"
        private const val ARG_ID = "bill_id"
        private const val KEY_DUE_DATE = "due_date"
        private const val KEY_CATEGORY = "category"

        private val examples = listOf(
            Example("Kos", "🏠"),
            Example("Internet", "📱"),
            Example("Listrik", "🏠"),
            Example("Netflix", "🎬"),
            Example("Spotify", "🎬"),
            Example("YouTube", "🎬")
        )

        /** Isi [billId] untuk mengubah tagihan yang sudah ada. */
        fun show(fragmentManager: FragmentManager, billId: String? = null) {
            RecurringBillSheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, billId) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
