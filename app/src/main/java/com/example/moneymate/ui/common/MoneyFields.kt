package com.example.moneymate.ui.common

import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import com.example.moneymate.util.Money
import com.example.moneymate.util.MoneyInputWatcher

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
