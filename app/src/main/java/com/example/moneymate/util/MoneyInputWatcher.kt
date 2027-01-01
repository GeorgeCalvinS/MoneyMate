package com.example.moneymate.util

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import com.example.moneymate.model.Currency

/**
 * Menambahkan titik ribuan saat pengguna mengetik, misalnya 25000 menjadi 25.000. Mata uang
 * seperti dolar juga boleh memakai koma desimal.
 */
class MoneyInputWatcher(
    private val input: EditText,
    private val currency: () -> Currency = { Currency.IDR }
) : TextWatcher {

    private var isFormatting = false

    /** Posisi titik yang baru diketik. Banyak keyboard angka hanya punya titik, bukan koma. */
    private var typedDot = -1

    override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit

    override fun onTextChanged(text: CharSequence, start: Int, before: Int, count: Int) {
        if (isFormatting) return
        typedDot = if (before == 0 && count == 1 && text[start] == '.') start else -1
    }

    override fun afterTextChanged(text: Editable) {
        if (isFormatting) return
        val currency = currency()
        val typed = if (typedDot >= 0 && currency.decimals > 0) {
            text.toString().replaceRange(typedDot, typedDot + 1, Currency.DECIMAL_MARK.toString())
        } else {
            text.toString()
        }
        val formatted = currency.formatInput(typed)
        if (formatted == text.toString()) return

        // Kursor tetap di depan angka yang sama, dihitung dari kanan.
        val digitsAfterCursor =
            text.substring(input.selectionEnd.coerceIn(0, text.length)).count(::isKept)
        isFormatting = true
        text.replace(0, text.length, formatted)
        isFormatting = false
        input.setSelection(cursorBeforeLastDigits(text.toString(), digitsAfterCursor))
    }

    /** Titik ribuan bisa berpindah, sedangkan angka dan koma tidak. */
    private fun isKept(char: Char) = char.isDigit() || char == Currency.DECIMAL_MARK

    private fun cursorBeforeLastDigits(text: String, digits: Int): Int {
        var position = text.length
        var remaining = digits
        while (remaining > 0 && position > 0) {
            position--
            if (isKept(text[position])) remaining--
        }
        return position
    }
}
