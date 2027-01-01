package com.example.moneymate.ui.common

import android.content.Context
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.LinearLayout
import com.example.moneymate.databinding.ViewNumberPadBinding
import com.example.moneymate.model.Currency

/** Papan angka untuk mengisi nominal, dengan tombol 000 karena Rupiah banyak nolnya. */
class NumberPadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val binding = ViewNumberPadBinding.inflate(LayoutInflater.from(context), this)

    init {
        orientation = VERTICAL
    }

    /** Tombolnya mengetik ke [input], menggantikan keyboard HP. */
    fun attachTo(input: EditText) {
        input.showSoftInputOnFocus = false
        with(binding) {
            listOf(
                key0, key1, key2, key3, key4, key5, key6, key7, key8, key9, keyThousand
            ).forEach { key ->
                key.setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    input.text.replace(input.selectionStart, input.selectionEnd, key.text)
                }
            }
            keyBackspace.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                input.deletePreviousDigit()
            }
            keyBackspace.setOnLongClickListener {
                input.text.clear()
                true
            }
        }
    }

    /** Tombol 000 diganti koma untuk mata uang yang punya desimal. */
    fun showDecimalKey(isShown: Boolean) {
        binding.keyThousand.text = if (isShown) Currency.DECIMAL_MARK.toString() else "000"
    }

    private fun EditText.deletePreviousDigit() {
        if (selectionStart != selectionEnd) {
            text.delete(selectionStart, selectionEnd)
            return
        }
        // Titik ribuan dilewati, karena menghapusnya saja tidak mengubah apa pun.
        val digit = text.take(selectionStart).indexOfLast { it.isDigit() || it == Currency.DECIMAL_MARK }
        if (digit >= 0) text.delete(digit, selectionStart)
    }
}
