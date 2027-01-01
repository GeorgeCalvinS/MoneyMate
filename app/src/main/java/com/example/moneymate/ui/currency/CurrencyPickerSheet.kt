package com.example.moneymate.ui.currency

import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.text.HtmlCompat
import androidx.core.view.isInvisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemCurrencyBinding
import com.example.moneymate.databinding.SheetCurrencyPickerBinding
import com.example.moneymate.model.Currency
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Daftar mata uang. Pilihannya diterima lewat [onCurrencyPicked]. */
class CurrencyPickerSheet : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.sheet_currency_picker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(view)
        val binding = SheetCurrencyPickerBinding.bind(view)
        val selected = arguments?.getString(ARG_SELECTED)
        Currency.entries.forEach { currency ->
            val row = ItemCurrencyBinding.inflate(layoutInflater, binding.listCurrencies, true)
            row.tvSymbol.text = currency.symbol
            row.tvName.text = currency.label
            row.tvCode.text = currency.name
            row.ivSelected.isInvisible = currency.name != selected
            row.root.isSelected = currency.name == selected
            row.root.setOnClickListener {
                setFragmentResult(
                    RESULT, Bundle().apply { putString(KEY_CODE, currency.name) }
                )
                dismiss()
            }
        }
        // Tautan ini adalah syarat pemakaian kurs gratisnya.
        binding.tvRateSource.text = HtmlCompat.fromHtml(
            getString(R.string.rate_source), HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        binding.tvRateSource.movementMethod = LinkMovementMethod.getInstance()
    }

    companion object {
        private const val TAG = "currency_picker"
        private const val RESULT = "currency_picked"
        private const val ARG_SELECTED = "selected"
        private const val KEY_CODE = "code"

        fun show(owner: Fragment, selected: Currency) {
            CurrencyPickerSheet().apply {
                arguments = Bundle().apply { putString(ARG_SELECTED, selected.name) }
            }.showOnce(owner.childFragmentManager, TAG)
        }

        /** Dipanggil dari onViewCreated milik layar yang membuka daftar ini. */
        fun onCurrencyPicked(owner: Fragment, onPicked: (Currency) -> Unit) {
            owner.childFragmentManager.setFragmentResultListener(
                RESULT, owner.viewLifecycleOwner
            ) { _, result -> Currency.fromCode(result.getString(KEY_CODE))?.let(onPicked) }
        }
    }
}
