package com.example.moneymate.util

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit

enum class ThemeMode(val key: String, val nightMode: Int) {
    SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES)
}

/** Pilihan tema terang atau gelap. Hanya berlaku di HP ini, jadi tidak disimpan di akun. */
object AppTheme {

    private const val KEY_MODE = "mode"

    private lateinit var preferences: SharedPreferences

    /** Layar yang terbuka langsung digambar ulang setelah diganti. */
    var mode: ThemeMode
        get() {
            val key = preferences.getString(KEY_MODE, null)
            return ThemeMode.entries.firstOrNull { it.key == key } ?: ThemeMode.SYSTEM
        }
        set(value) {
            preferences.edit { putString(KEY_MODE, value.key) }
            AppCompatDelegate.setDefaultNightMode(value.nightMode)
        }

    /** Dipanggil sebelum layar pertama terbuka. */
    fun start(application: Application) {
        preferences = application.getSharedPreferences("app_theme", Context.MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }
}

val Context.isNightMode: Boolean
    get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES
