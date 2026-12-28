package com.example.moneymate.ui.common

import android.view.View
import androidx.annotation.StringRes
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.example.moneymate.R
import com.example.moneymate.util.Money
import com.example.moneymate.util.padForKeyboard
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textfield.TextInputLayout

/** Membuka formulir sampai penuh dan menjaga isinya tetap terlihat di atas keyboard. */
fun BottomSheetDialogFragment.showAsForm(root: View) {
    root.padForKeyboard()
    (dialog as? BottomSheetDialog)?.behavior?.apply {
        skipCollapsed = true
        state = BottomSheetBehavior.STATE_EXPANDED
    }
}

/** Dua ketukan cepat tidak membuka dua dialog. */
fun DialogFragment.showOnce(fragmentManager: FragmentManager, tag: String) {
    if (fragmentManager.findFragmentByTag(tag) == null) show(fragmentManager, tag)
}

/** Pesan kesalahan hilang begitu isinya diperbaiki. */
fun TextInputLayout.clearErrorOnInput() {
    // Ruang kosong untuk pesannya juga ikut dihapus.
    editText?.doAfterTextChanged { isErrorEnabled = false }
}

/** Null jika [amount] boleh disimpan. */
@StringRes
fun amountError(amount: Long): Int? = when {
    amount <= 0 -> R.string.error_amount_empty
    amount > Money.MAX -> R.string.error_amount_too_big
    else -> null
}
