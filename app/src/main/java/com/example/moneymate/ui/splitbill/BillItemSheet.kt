package com.example.moneymate.ui.splitbill

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.BundleCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemBillPortionBinding
import com.example.moneymate.databinding.SheetBillItemBinding
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Formulir satu menu: harga, jumlah, dan siapa yang memakannya. */
class BillItemSheet : BottomSheetDialogFragment() {

    private var _binding: SheetBillItemBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BillFormViewModel by activityViewModels()

    /** Null saat menambah menu baru. */
    private val index: Int?
        get() = requireArguments().getInt(ARG_INDEX).takeIf { it >= 0 }

    private var quantity = 1
    private var portions = HashMap<String, Int>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetBillItemBinding.inflate(inflater, container, false)
        return binding.root
    }

    @Suppress("UNCHECKED_CAST")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val item = index?.let { viewModel.bill.value.items.getOrNull(it) }
        binding.tvFormTitle.setText(if (item == null) R.string.add_item else R.string.edit_item)
        binding.btnDeleteItem.isVisible = item != null
        if (savedInstanceState != null) {
            quantity = savedInstanceState.getInt(KEY_QUANTITY)
            portions = BundleCompat.getSerializable(
                savedInstanceState, KEY_PORTIONS, HashMap::class.java
            ) as HashMap<String, Int>
        } else if (item != null) {
            quantity = item.quantity
            portions = HashMap(item.portions)
            binding.etItemName.setText(item.name)
            binding.etPrice.setText(Money.group(item.price))
        }

        setupListeners()
        showQuantity()
        showPortions()
    }

    private fun setupListeners() {
        binding.etPrice.addTextChangedListener(MoneyInputWatcher(binding.etPrice))
        binding.tilItemName.clearErrorOnInput()
        binding.tilPrice.clearErrorOnInput()
        binding.btnQuantityLess.setOnClickListener { changeQuantity(-1) }
        binding.btnQuantityMore.setOnClickListener { changeQuantity(1) }
        binding.btnEveryone.setOnClickListener {
            viewModel.bill.value.people.forEach { portions[it.id] = 1 }
            showPortions()
        }
        binding.btnSaveItem.setOnClickListener { save() }
        binding.btnDeleteItem.setOnClickListener {
            index?.let(viewModel::removeItem)
            dismiss()
        }
    }

    private fun changeQuantity(change: Int) {
        quantity = (quantity + change).coerceIn(1, MAX_QUANTITY)
        showQuantity()
    }

    private fun showQuantity() {
        binding.tvQuantityCount.text = quantity.toString()
        binding.btnQuantityLess.isInvisible = quantity == 1
    }

    private fun showPortions() {
        binding.tvPortionError.isVisible = false
        binding.listPortions.removeAllViews()
        viewModel.bill.value.people.forEach { person ->
            val row = ItemBillPortionBinding.inflate(layoutInflater, binding.listPortions, true)
            row.tvName.text =
                requireContext().displayName(person, myPersonId = BillPerson.OWNER_ID)
            row.btnPortionLess.setOnClickListener { changePortion(row, person.id, -1) }
            row.btnPortionMore.setOnClickListener { changePortion(row, person.id, 1) }
            showPortion(row, person.id)
        }
    }

    private fun changePortion(row: ItemBillPortionBinding, personId: String, change: Int) {
        portions[personId] = ((portions[personId] ?: 0) + change).coerceIn(0, MAX_QUANTITY)
        binding.tvPortionError.isVisible = false
        showPortion(row, personId)
    }

    private fun showPortion(row: ItemBillPortionBinding, personId: String) {
        val count = portions[personId] ?: 0
        row.tvPortionCount.text = count.toString()
        row.btnPortionLess.isInvisible = count == 0
    }

    private fun save() {
        val price = Money.parse(binding.etPrice.text.toString())
        val item = BillItem(
            name = binding.etItemName.text.toString().trim(),
            price = price,
            quantity = quantity,
            portions = portions.filterValues { it > 0 }
        )
        val priceError = amountError(price)
        binding.tilItemName.error =
            getString(R.string.error_item_name_empty).takeIf { item.name.isEmpty() }
        binding.tilPrice.error = priceError?.let(::getString)
        binding.tvPortionError.isVisible = !item.isAssigned
        if (item.name.isEmpty() || priceError != null || !item.isAssigned) return

        viewModel.setItem(index, item)
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_QUANTITY, quantity)
        outState.putSerializable(KEY_PORTIONS, portions)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "bill_item"
        private const val ARG_INDEX = "item_index"
        private const val KEY_QUANTITY = "quantity"
        private const val KEY_PORTIONS = "portions"
        private const val MAX_QUANTITY = 99

        /** Isi [index] untuk mengubah menu yang sudah ada. */
        fun show(fragmentManager: FragmentManager, index: Int? = null) {
            BillItemSheet().apply {
                arguments = Bundle().apply { putInt(ARG_INDEX, index ?: -1) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
