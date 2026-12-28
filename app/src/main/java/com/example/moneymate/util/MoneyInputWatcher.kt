package com.example.moneymate.util

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

/** Menambahkan titik ribuan saat pengguna mengetik, misalnya 25000 menjadi 25.000. */
class MoneyInputWatcher(private val input: EditText) : TextWatcher {

    private var isFormatting = false

    override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit

    override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = Unit

    override fun afterTextChanged(text: Editable) {
        if (isFormatting) return
        val formatted = Money.parse(text.toString()).takeIf { it > 0 }?.let(Money::group).orEmpty()
        if (formatted == text.toString()) return

        // Kursor tetap di depan angka yang sama, dihitung dari kanan.
        val digitsAfterCursor =
            text.substring(input.selectionEnd.coerceIn(0, text.length)).count(Char::isDigit)
        isFormatting = true
        text.replace(0, text.length, formatted)
        isFormatting = false
        input.setSelection(cursorBeforeLastDigits(text.toString(), digitsAfterCursor))
    }

    private fun cursorBeforeLastDigits(text: String, digits: Int): Int {
        var position = text.length
        var remaining = digits
        while (remaining > 0 && position > 0) {
            position--
            if (text[position].isDigit()) remaining--
        }
        return position
    }
}
