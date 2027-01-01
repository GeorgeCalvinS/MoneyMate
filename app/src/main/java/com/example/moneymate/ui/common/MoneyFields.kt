package com.example.moneymate.ui.common

import android.text.InputType
import android.text.method.DigitsKeyListener
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import com.example.moneymate.model.Currency
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher
import com.google.android.material.textfield.TextInputLayout

/** Titik ribuan ditambahkan otomatis, lalu [onChange] menerima nominalnya. */
fun EditText.onMoneyChanged(onChange: (Long) -> Unit) {
    addTextChangedListener(MoneyInputWatcher(this))
    doAfterTextChanged { onChange(Money.parse(it.toString())) }
}

/** Kursor tidak berpindah jika nominalnya masih sama. */
fun EditText.showMoney(amount: Long) {
    if (Money.parse(text.toString()) == amount) return
    setText(if (amount > 0) Money.group(amount) else "")
}

/** Nominal diketik dalam [currency], dengan koma jika mata uangnya punya desimal. */
fun EditText.allowDecimals(currency: Currency) {
    keyListener = DigitsKeyListener.getInstance("0123456789.,")
    setRawInputType(
        InputType.TYPE_CLASS_NUMBER or
            if (currency.decimals > 0) InputType.TYPE_NUMBER_FLAG_DECIMAL else 0
    )
}

/** Kolom nominal dalam mata uang utama. */
fun TextInputLayout.setUpMoney(currency: Currency) {
    val input = checkNotNull(editText)
    prefixText = currency.symbol
    input.allowDecimals(currency)
    input.addTextChangedListener(MoneyInputWatcher(input) { currency })
    clearErrorOnInput()
}
