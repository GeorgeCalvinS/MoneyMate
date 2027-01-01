package com.example.moneymate.ui.profile

import com.example.moneymate.R
import com.example.moneymate.databinding.ViewThemeChoiceBinding
import com.example.moneymate.util.AppTheme
import com.example.moneymate.util.ThemeMode

private val buttons = mapOf(
    R.id.btnThemeSystem to ThemeMode.SYSTEM,
    R.id.btnThemeLight to ThemeMode.LIGHT,
    R.id.btnThemeDark to ThemeMode.DARK
)

/** Dipanggil dari onViewStateRestored, agar pilihan lama tidak menimpa yang baru. */
fun setUpThemeChoice(binding: ViewThemeChoiceBinding) {
    binding.toggleTheme.check(buttons.entries.first { it.value == AppTheme.mode }.key)
    binding.toggleTheme.addOnButtonCheckedListener { _, checkedId, isChecked ->
        if (isChecked) AppTheme.mode = buttons.getValue(checkedId)
    }
}
