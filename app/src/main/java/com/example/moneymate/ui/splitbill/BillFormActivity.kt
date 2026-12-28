package com.example.moneymate.ui.splitbill

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityBillFormBinding
import com.example.moneymate.databinding.ItemBillCustomBinding
import com.example.moneymate.databinding.ItemBillMenuBinding
import com.example.moneymate.databinding.ItemBillShareBinding
import com.example.moneymate.databinding.ItemCategoryChipBinding
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.BillProblem
import com.example.moneymate.model.Category
import com.example.moneymate.model.SERVICE_PERCENT
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.SplitMethod
import com.example.moneymate.model.TAX_PERCENT
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.problem
import com.example.moneymate.model.resolve
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.example.moneymate.util.enableLightEdgeToEdge
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Membuat split bill, atau mengubah yang sudah ada. Hasilnya langsung terlihat saat mengisi. */
class BillFormActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityBillFormBinding
    private val viewModel: BillFormViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()

    private var categories: List<Category> = emptyList()

    /** Kesalahan baru ditampilkan setelah pengguna mencoba menyimpan. */
    private var showsProblem = false

    /** Isi yang terakhir ditampilkan, agar daftar tidak dibuat ulang setiap kali mengetik. */
    private var shownPeople: List<Pair<String, String>>? = null
    private var shownItems: List<BillItem>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityBillFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars()

        showsProblem = savedInstanceState?.getBoolean(KEY_SHOWS_PROBLEM) ?: false
        if (!viewModel.isNew) {
            binding.tvScreenTitle.setText(R.string.edit_bill)
        }
        binding.chipServiceAuto.text = getString(R.string.percent, SERVICE_PERCENT)
        binding.chipTaxAuto.text = getString(R.string.percent, TAX_PERCENT)
        // Isi kolom ditampilkan lebih dulu, supaya listener tidak menghapus isi tagihan.
        renderFields(viewModel.bill.value)
        setupListeners()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.bill, transactionViewModel.categories, ::Pair)
                    .collect { (bill, all) -> render(bill, all) }
            }
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        onBackPressedDispatcher.addCallback(this) { confirmDiscard() }

        binding.etShop.doAfterTextChanged {
            viewModel.update { copy(shop = it.toString().trimStart()) }
        }
        binding.etDate.setOnClickListener { pickDate() }
        binding.acCategory.setOnItemClickListener { _, _, position, _ ->
            viewModel.update { copy(categoryId = categories[position].id) }
        }

        binding.tilFriend.clearErrorOnInput()
        binding.btnAddFriend.setOnClickListener { addFriend() }
        binding.etFriend.setOnEditorActionListener { _, _, _ ->
            addFriend()
            true
        }

        binding.toggleMethod.addOnButtonCheckedListener { _, buttonId, isChecked ->
            if (isChecked) viewModel.update { copy(method = methodOf(buttonId)) }
        }
        binding.etTotal.onMoneyChanged { viewModel.update { copy(total = it) } }
        binding.btnAddItem.setOnClickListener { BillItemSheet.show(supportFragmentManager) }
        binding.etDiscount.onMoneyChanged { viewModel.update { copy(discount = it) } }
        binding.etService.onMoneyChanged { viewModel.update { copy(service = it) } }
        binding.etTax.onMoneyChanged { viewModel.update { copy(tax = it) } }
        binding.chipServiceAuto.setOnClickListener {
            viewModel.update { copy(isServiceAuto = binding.chipServiceAuto.isChecked) }
        }
        binding.chipTaxAuto.setOnClickListener {
            viewModel.update { copy(isTaxAuto = binding.chipTaxAuto.isChecked) }
        }
        binding.btnSave.setOnClickListener { save() }

        // Pemilih tanggal bisa masih terbuka setelah layar diputar.
        @Suppress("UNCHECKED_CAST")
        (supportFragmentManager.findFragmentByTag(TAG_DATE) as? MaterialDatePicker<Long>)
            ?.let(::listenToPicker)
    }

    private fun render(bill: SplitBill, all: List<Category>) {
        renderFields(bill)
        renderCategories(bill, all)
        renderPeople(bill)
        renderItems(bill)
        renderShares(bill)

        val problem = bill.problem().takeIf { showsProblem }
        binding.tvProblem.isVisible = problem != null
        problem?.let { binding.tvProblem.setText(it.messageRes) }
    }

    private fun renderFields(bill: SplitBill) {
        if (binding.etShop.text.toString().trimStart() != bill.shop) binding.etShop.setText(bill.shop)
        binding.etDate.setText(Dates.fullDayLabel(bill.date))
        binding.toggleMethod.check(buttonOf(bill.method))
        binding.groupEqual.isVisible = bill.method == SplitMethod.EQUAL
        binding.groupItems.isVisible = bill.method == SplitMethod.ITEMS
        binding.groupCustom.isVisible = bill.method == SplitMethod.CUSTOM

        binding.etTotal.showMoney(bill.total)
        binding.etDiscount.showMoney(bill.discount)
        binding.etService.showMoney(bill.service)
        binding.etTax.showMoney(bill.tax)
        binding.tilService.isEnabled = !bill.isServiceAuto
        binding.tilTax.isEnabled = !bill.isTaxAuto
        binding.chipServiceAuto.isChecked = bill.isServiceAuto
        binding.chipTaxAuto.isChecked = bill.isTaxAuto
        binding.tvTotal.text = Money.format(bill.total)
    }

    private fun renderCategories(bill: SplitBill, all: List<Category>) {
        val expenses = all.filter { it.kind == TransactionType.EXPENSE }
        if (expenses.isEmpty()) return
        if (bill.categoryId.isEmpty()) {
            viewModel.update { copy(categoryId = expenses.first().id) }
            return
        }
        if (categories != expenses) {
            categories = expenses
            binding.acCategory.setSimpleItems(expenses.map(::label).toTypedArray())
        }
        binding.acCategory.setText(label(all.resolve(bill.categoryId)), false)
    }

    private fun label(category: Category): String =
        getString(R.string.category_with_icon, category.icon, category.name)

    private fun renderPeople(bill: SplitBill) {
        val people = bill.people.map { it.id to it.name }
        if (people != shownPeople) {
            shownPeople = people
            binding.chipsPeople.removeAllViews()
            binding.chipsPayer.removeAllViews()
            binding.groupCustom.removeAllViews()
            bill.people.forEach {
                binding.chipsPeople.addView(personChip(it))
                binding.chipsPayer.addView(payerChip(it))
                binding.groupCustom.addView(customRow(it))
            }
        }
        bill.people.forEachIndexed { index, person ->
            (binding.chipsPayer.getChildAt(index) as Chip).isChecked = person.id == bill.payerId
            ItemBillCustomBinding.bind(binding.groupCustom.getChildAt(index))
                .etShare.showMoney(person.share)
        }
    }

    private fun personChip(person: BillPerson): Chip {
        val chip = ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsPeople, false).root
        chip.text = displayName(person)
        chip.isCheckable = false
        if (person.id != BillPerson.OWNER_ID) {
            chip.isCloseIconVisible = true
            chip.closeIconContentDescription = getString(R.string.remove_person, person.name)
            chip.setOnCloseIconClickListener { viewModel.update { withoutPerson(person.id) } }
        }
        return chip
    }

    private fun payerChip(person: BillPerson): Chip {
        val chip = ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsPayer, false).root
        chip.text = displayName(person)
        chip.setOnClickListener { viewModel.update { copy(payerId = person.id) } }
        return chip
    }

    private fun customRow(person: BillPerson) =
        ItemBillCustomBinding.inflate(layoutInflater, binding.groupCustom, false).apply {
            root.hint = displayName(person)
            etShare.showMoney(person.share)
            etShare.onMoneyChanged { share ->
                // Kolom ini tersembunyi untuk cara membagi yang menghitung sendiri.
                if (viewModel.bill.value.method == SplitMethod.CUSTOM) {
                    viewModel.setShare(person.id, share)
                }
            }
        }.root

    private fun displayName(person: BillPerson): String =
        displayName(person, myPersonId = BillPerson.OWNER_ID)

    private fun renderItems(bill: SplitBill) {
        if (bill.items == shownItems) return
        shownItems = bill.items
        binding.listItems.removeAllViews()
        bill.items.forEachIndexed { index, item ->
            val row = ItemBillMenuBinding.inflate(layoutInflater, binding.listItems, true)
            row.show(item, bill.people)
            row.root.setOnClickListener { BillItemSheet.show(supportFragmentManager, index) }
        }
    }

    private fun renderShares(bill: SplitBill) {
        binding.listShares.removeAllViews()
        bill.people.forEach { person ->
            val row = ItemBillShareBinding.inflate(layoutInflater, binding.listShares, true)
            row.tvName.text = displayName(person)
            row.tvShare.text = Money.format(person.share)
        }
    }

    private fun addFriend() {
        val name = binding.etFriend.text.toString().trim()
        when {
            name.isEmpty() ->
                binding.tilFriend.error = getString(R.string.error_friend_name_empty)
            viewModel.addPerson(name) -> binding.etFriend.text = null
            else -> binding.tilFriend.error = getString(R.string.error_friend_name_used)
        }
    }

    private fun pickDate() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_date)
            .setSelection(Dates.toPickerMillis(viewModel.bill.value.date))
            .build()
        listenToPicker(picker)
        picker.showOnce(supportFragmentManager, TAG_DATE)
    }

    private fun listenToPicker(picker: MaterialDatePicker<Long>) {
        picker.addOnPositiveButtonClickListener {
            viewModel.update { copy(date = Dates.fromPickerMillis(it, timeOfDay = date)) }
        }
    }

    private fun save() {
        val problem = viewModel.bill.value.problem()
        if (problem != null) {
            showsProblem = true
            binding.tvProblem.setText(problem.messageRes)
            binding.tvProblem.isVisible = true
            return
        }
        val isNew = viewModel.isNew
        val billId = viewModel.save()
        Toast.makeText(this, R.string.bill_saved, Toast.LENGTH_SHORT).show()
        // Tagihan baru langsung dibuka, karena undangan untuk teman ada di sana.
        if (isNew) BillDetailActivity.start(this, billId)
        finish()
    }

    private fun confirmDiscard() {
        if (!viewModel.isChanged) {
            finish()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.discard_bill_title)
            .setMessage(R.string.discard_bill_message)
            .setPositiveButton(R.string.discard) { _, _ -> finish() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOWS_PROBLEM, showsProblem)
    }

    private fun methodOf(buttonId: Int): SplitMethod = when (buttonId) {
        R.id.btnItems -> SplitMethod.ITEMS
        R.id.btnCustom -> SplitMethod.CUSTOM
        else -> SplitMethod.EQUAL
    }

    private fun buttonOf(method: SplitMethod): Int = when (method) {
        SplitMethod.EQUAL -> R.id.btnEqual
        SplitMethod.ITEMS -> R.id.btnItems
        SplitMethod.CUSTOM -> R.id.btnCustom
    }

    @get:StringRes
    private val BillProblem.messageRes: Int
        get() = when (this) {
            BillProblem.NO_NAME -> R.string.error_bill_name_empty
            BillProblem.TOO_FEW_PEOPLE -> R.string.error_too_few_people
            BillProblem.NO_ITEMS -> R.string.error_no_items
            BillProblem.ITEM_WITHOUT_PERSON -> R.string.error_items_without_person
            BillProblem.DISCOUNT_TOO_BIG -> R.string.error_discount_too_big
            BillProblem.NO_TOTAL -> R.string.error_no_total
            BillProblem.TOTAL_TOO_BIG -> R.string.error_amount_too_big
        }

    private fun EditText.onMoneyChanged(onChange: (Long) -> Unit) {
        addTextChangedListener(MoneyInputWatcher(this))
        doAfterTextChanged { onChange(Money.parse(it.toString())) }
    }

    private fun EditText.showMoney(amount: Long) {
        if (Money.parse(text.toString()) == amount) return
        setText(if (amount > 0) Money.group(amount) else "")
    }

    companion object {
        private const val TAG_DATE = "bill_date"
        private const val KEY_SHOWS_PROBLEM = "shows_problem"

        fun start(context: Context, bill: SplitBill) {
            context.startActivity(
                Intent(context, BillFormActivity::class.java)
                    .putExtra(BillFormViewModel.KEY_BILL, bill)
            )
        }
    }
}
