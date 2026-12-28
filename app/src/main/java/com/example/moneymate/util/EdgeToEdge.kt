package com.example.moneymate.util

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** Ikon status bar selalu gelap karena MoneyMate hanya punya tema terang. */
fun ComponentActivity.enableLightEdgeToEdge() {
    val style = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}

/**
 * Memberi jarak agar isi layar tidak tertutup status bar, navigation bar, atau keyboard.
 * Pakai [includeBottom] = false jika ada BottomNavigationView, karena ia mengatur jarak bawah sendiri.
 */
fun View.padForSystemBars(includeBottom: Boolean = true) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
        )
        view.updatePadding(
            left = bars.left,
            top = bars.top,
            right = bars.right,
            bottom = if (includeBottom) bars.bottom else 0
        )
        insets
    }
}

/** Memberi jarak saat keyboard terbuka. Untuk bottom sheet, yang sudah mengatur navigation bar. */
fun View.padForKeyboard() {
    val originalBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
        view.updatePadding(bottom = originalBottom + (keyboard - systemBars).coerceAtLeast(0))
        insets
    }
}
