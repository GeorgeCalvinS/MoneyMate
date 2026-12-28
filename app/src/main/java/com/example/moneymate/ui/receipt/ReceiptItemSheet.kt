package com.example.moneymate.ui.receipt

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetReceiptItemBinding
import com.example.moneymate.model.BillItem
import com.example.moneymate.ui.common.amountError
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Memperbaiki satu barang yang salah terbaca, atau menambah yang terlewat. */
class ReceiptItemSheet : BottomSheetDialogFragment() {

    private var _binding: SheetReceiptItemBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ScanReceiptViewModel by activityViewModels()

    /** Null saat menambah barang baru. */
    private val index: Int?
        get() = requireArguments().getInt(ARG_INDEX).takeIf { it >= 0 }

    private var quantity = 1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetReceiptItemBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val item = index?.let { viewModel.receipt.value?.items?.getOrNull(it) }
        binding.tvFormTitle.setText(
            if (item == null) R.string.add_receipt_item else R.string.edit_receipt_item
        )
        binding.btnDeleteItem.isVisible = item != null
        if (savedInstanceState != null) {
            quantity = savedInstanceState.getInt(KEY_QUANTITY)
        } else if (item != null) {
            quantity = item.quantity
            binding.etItemName.setText(item.name)
            binding.etPrice.setText(Money.group(item.price))
        }

        binding.etPrice.addTextChangedListener(MoneyInputWatcher(binding.etPrice))
        binding.tilItemName.clearErrorOnInput()
        binding.tilPrice.clearErrorOnInput()
        binding.btnQuantityLess.setOnClickListener { changeQuantity(-1) }
        binding.btnQuantityMore.setOnClickListener { changeQuantity(1) }
        binding.btnSaveItem.setOnClickListener { save() }
        binding.btnDeleteItem.setOnClickListener {
            index?.let(viewModel::removeItem)
            dismiss()
        }
        showQuantity()
    }

    private fun changeQuantity(change: Int) {
        quantity = (quantity + change).coerceIn(1, MAX_QUANTITY)
        showQuantity()
    }

    private fun showQuantity() {
        binding.tvQuantityCount.text = quantity.toString()
        binding.btnQuantityLess.isInvisible = quantity == 1
    }

    private fun save() {
        val name = binding.etItemName.text.toString().trim()
        val price = Money.parse(binding.etPrice.text.toString())
        val priceError = amountError(price)
        binding.tilItemName.error =
            getString(R.string.error_receipt_item_name_empty).takeIf { name.isEmpty() }
        binding.tilPrice.error = priceError?.let(::getString)
        if (name.isEmpty() || priceError != null) return

        viewModel.setItem(index, BillItem(name, price, quantity))
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_QUANTITY, quantity)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "receipt_item"
        private const val ARG_INDEX = "item_index"
        private const val KEY_QUANTITY = "quantity"
        private const val MAX_QUANTITY = 99

        /** Isi [index] untuk mengubah barang yang sudah ada. */
        fun show(fragmentManager: FragmentManager, index: Int? = null) {
            ReceiptItemSheet().apply {
                arguments = Bundle().apply { putInt(ARG_INDEX, index ?: -1) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
