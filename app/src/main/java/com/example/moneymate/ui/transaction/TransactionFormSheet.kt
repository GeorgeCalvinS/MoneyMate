package com.example.moneymate.ui.transaction

import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemCategoryTileBinding
import com.example.moneymate.databinding.SheetTransactionFormBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.Currency
import com.example.moneymate.model.CurrencyAmount
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.resolve
import com.example.moneymate.model.rupiahOf
import com.example.moneymate.ui.common.allowDecimals
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showIcon
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.currency.CurrencyPickerSheet
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.main.RatesState
import com.example.moneymate.ui.receipt.ScanReceiptActivity
import com.example.moneymate.util.Dates
import com.example.moneymate.util.MoneyInputWatcher
import com.example.moneymate.util.dayLabel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToLong

/** Formulir untuk menambah transaksi, atau mengubah transaksi yang sudah ada. */
class TransactionFormSheet : BottomSheetDialogFragment() {

    private var _binding: SheetTransactionFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TransactionViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    /** Null saat menambah transaksi baru. */
    private val transactionId: String?
        get() = arguments?.getString(ARG_ID)

    /** Mata uang utama. Null sampai profilnya selesai dimuat. */
    private var home: HomeCurrency? = null

    /** Mata uang nominal yang diketik. */
    private var currency = Currency.IDR

    private var date = Date()
    private var categoryId: String? = null

    /** Kategori yang sedang ditampilkan untuk [type]. */
    private var choices: List<Category> = emptyList()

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
        showAsForm(binding.root)
        fillScreen()

        val isEditing = transactionId != null
        binding.tvFormTitle.setText(
            if (isEditing) R.string.edit_transaction else R.string.add_transaction
        )
        binding.btnDelete.isVisible = isEditing
        binding.btnScan.isVisible = !isEditing
        savedInstanceState?.let {
            date = Date(it.getLong(KEY_DATE))
            categoryId = it.getString(KEY_CATEGORY)
            currency = Currency.fromCode(it.getString(KEY_CURRENCY)) ?: currency
        }
        showDate()
        setupListeners()

        viewLifecycleOwner.lifecycleScope.launch {
            val home = profileViewModel.currency.first()
            this@TransactionFormSheet.home = home
            showCurrency(if (savedInstanceState == null) home.currency else currency)
            if (isEditing && savedInstanceState == null) {
                viewModel.transactions.filterNotNull().first()
                fillForm()
            }
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { profileViewModel.rates.collect { showConverted() } }
                viewModel.categories.collect { showCategories() }
            }
        }
    }

    private fun fillScreen() {
        val sheet = binding.root.parent as View
        sheet.updateLayoutParams { height = ViewGroup.LayoutParams.MATCH_PARENT }
        sheet.backgroundTintList =
            ContextCompat.getColorStateList(requireContext(), R.color.bg_light)
    }

    private fun setupListeners() {
        setupAmount()
        binding.toggleType.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) showCategories()
        }
        binding.btnCurrency.setOnClickListener { CurrencyPickerSheet.show(this, currency) }
        CurrencyPickerSheet.onCurrencyPicked(this, ::showCurrency)
        binding.tvConverted.setOnClickListener { profileViewModel.loadRates() }
        binding.btnClose.setOnClickListener { dismiss() }
        binding.btnScan.setOnClickListener {
            ScanReceiptActivity.start(requireContext())
            dismiss()
        }
        binding.btnDate.setOnClickListener { pickDate() }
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

    private fun setupAmount() {
        val input = binding.etAmount
        input.addTextChangedListener(MoneyInputWatcher(input) { currency })
        input.doAfterTextChanged {
            binding.tvAmountError.isVisible = false
            showConverted()
            // Nominal yang panjang tetap muat di satu baris.
            input.textSize = when (input.length()) {
                in 0..9 -> 44f
                in 10..11 -> 36f
                else -> 28f
            }
        }
        // Di layar pendek, misalnya HP yang diputar, papan angka menutupi seluruh formulir.
        val hasNumberPad = resources.configuration.screenHeightDp >= MIN_HEIGHT_FOR_PAD_DP
        binding.numberPad.isVisible = hasNumberPad
        if (hasNumberPad) binding.numberPad.attachTo(input)
        binding.groupAmount.setOnClickListener { input.requestFocus() }
        // Papan angka memberi tempat untuk keyboard HP saat catatan diisi.
        binding.etNote.setOnFocusChangeListener { note, hasFocus ->
            binding.numberPad.isVisible = hasNumberPad && !hasFocus
            if (hasNumberPad && !hasFocus) hideKeyboard(note)
        }
        binding.etNote.setOnEditorActionListener { _, _, _ -> input.requestFocus() }
        input.requestFocus()
    }

    private fun hideKeyboard(view: View) {
        requireContext().getSystemService<InputMethodManager>()
            ?.hideSoftInputFromWindow(view.windowToken, 0)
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
        val amount = transaction.original ?: CurrencyAmount(Currency.IDR, transaction.amount)
        showCurrency(amount.currency)
        binding.etAmount.setText(amount.currency.group(amount.amount))
        binding.etAmount.setSelection(binding.etAmount.length())
        binding.etNote.setText(transaction.note)
        showDate()
    }

    private fun showCurrency(currency: Currency) {
        this.currency = currency
        binding.btnCurrency.text = currency.symbol
        binding.btnCurrency.contentDescription =
            getString(R.string.change_currency, currency.label)
        binding.etAmount.allowDecimals(currency)
        binding.numberPad.showDecimalKey(currency.decimals > 0)
        if (currency.decimals == 0) {
            val units = binding.etAmount.text.toString().substringBefore(Currency.DECIMAL_MARK)
            binding.etAmount.setText(units)
            binding.etAmount.setSelection(binding.etAmount.length())
        }
        if (rupiahPerUnit() == null) profileViewModel.loadRates()
        showConverted()
    }

    /** Null jika kursnya belum ada. */
    private fun rupiahPerUnit(): Double? {
        val home = home ?: return null
        val rates = (profileViewModel.rates.value as? RatesState.Ready)?.rates
        return recordedRate()
            ?: home.rupiahPerUnit.takeIf { currency == home.currency }
            ?: rates?.rupiahPer(currency, home)
    }

    /** Transaksi lama tetap memakai kurs saat dicatat, kecuali mata uangnya diganti. */
    private fun recordedRate(): Double? {
        val transaction = transactionId?.let(viewModel::find) ?: return null
        val original = transaction.original
        return when {
            original == null -> 1.0.takeIf { currency == Currency.IDR }
            original.currency != currency || original.amount <= 0 -> null
            else -> transaction.amount.toDouble() * currency.minorPerUnit / original.amount
        }
    }

    /** Hasil konversi ke mata uang utama, langsung di bawah nominalnya. */
    private fun showConverted() {
        val home = home ?: return
        val perUnit = rupiahPerUnit()
        binding.tvConverted.isVisible = currency != home.currency
        binding.tvConverted.isClickable = perUnit == null
        binding.tvConverted.text = when {
            perUnit != null -> {
                val amount = rupiahOf(
                    currency.parse(binding.etAmount.text.toString()), currency, perUnit
                )
                getString(
                    R.string.converted_amount, home.format(amount), rateLabel(perUnit, home)
                )
            }
            profileViewModel.rates.value is RatesState.Unavailable ->
                getString(R.string.rates_unavailable)
            else -> getString(R.string.rates_loading)
        }
    }

    /** Ditulis dari mata uang yang lebih besar, misalnya US$ 1 = Rp 16.240. */
    private fun rateLabel(perUnit: Double, home: HomeCurrency): String {
        val (larger, smaller, rate) = if (perUnit >= home.rupiahPerUnit) {
            Triple(currency, home.currency, perUnit / home.rupiahPerUnit)
        } else {
            Triple(home.currency, currency, home.rupiahPerUnit / perUnit)
        }
        val oneUnit = (rate * smaller.minorPerUnit).roundToLong()
        return "${larger.symbol} 1 = ${smaller.format(oneUnit)}"
    }

    private fun showCategories() {
        val all = viewModel.categories.value
        val current = categoryId?.let(all::resolve)?.takeIf { it.id.isNotEmpty() }
        // Kategori lama tetap bisa dipilih walau sudah dihapus dari daftar.
        choices = (all + listOfNotNull(current)).distinctBy { it.id }.filter { it.kind == type }

        binding.gridCategory.removeAllViews()
        choices.forEach(::addCategoryTile)
    }

    private fun addCategoryTile(category: Category) {
        val tile = ItemCategoryTileBinding.inflate(layoutInflater, binding.gridCategory, true)
        val tint = tile.tvIcon.showIcon(category)
        (tile.root.background.mutate() as LayerDrawable)
            .findDrawableByLayerId(R.id.tileFill).setTint(tint)
        tile.tvName.text = category.name
        tile.root.tag = category.id
        tile.root.isSelected = category.id == categoryId
        tile.root.setOnClickListener {
            categoryId = category.id
            binding.gridCategory.children.forEach { it.isSelected = it.tag == category.id }
            binding.tvCategoryError.isVisible = false
        }
    }

    private fun showDate() {
        binding.btnDate.text = requireContext().dayLabel(date, Dates::shortDayLabel)
    }

    private fun pickDate() {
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
        picker.showOnce(childFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            date = Dates.fromPickerMillis(it, timeOfDay = date)
            showDate()
        }
    }

    private fun save() {
        val home = home ?: return
        val typed = CurrencyAmount(currency, currency.parse(binding.etAmount.text.toString()))
        val perUnit = rupiahPerUnit()
        val amount = perUnit?.let { rupiahOf(typed.amount, currency, it) } ?: 0
        // Kategori dari jenis lain tidak ikut tersimpan setelah jenisnya diganti.
        val category = categoryId?.takeIf { id -> choices.any { it.id == id } }

        val amountError = if (typed.amount > 0 && perUnit == null) {
            R.string.error_no_rates
        } else {
            amountError(amount)
        }
        binding.tvAmountError.isVisible = amountError != null
        amountError?.let(binding.tvAmountError::setText)
        binding.tvCategoryError.isVisible = category == null
        if (amountError != null || category == null) return

        val id = transactionId
        val note = binding.etNote.text.toString().trim()
        val entered = Transaction(
            type = type,
            amount = amount,
            categoryId = category,
            date = date,
            note = note,
            // Transaksi Rupiah biasa tidak perlu menyimpan nominal aslinya.
            original = typed.takeUnless {
                currency == Currency.IDR && home.currency == Currency.IDR
            }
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
        outState.putString(KEY_CURRENCY, currency.name)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "transaction_form"
        private const val TAG_DATE = "transaction_date"
        private const val MIN_HEIGHT_FOR_PAD_DP = 480
        private const val ARG_ID = "transaction_id"
        private const val KEY_DATE = "date"
        private const val KEY_CATEGORY = "category"
        private const val KEY_CURRENCY = "currency"

        /** Isi [transactionId] untuk mengubah transaksi yang sudah ada. */
        fun show(fragmentManager: FragmentManager, transactionId: String? = null) {
            TransactionFormSheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, transactionId) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
