package com.example.moneymate.util

import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding

/** Ikon status bar selalu gelap karena MoneyMate hanya punya tema terang. */
fun ComponentActivity.enableLightEdgeToEdge() {
    enableEdgeToEdge(statusBarStyle = lightBar, navigationBarStyle = lightBar)
}

/** Ikon status bar putih di atas biru. Isi [isBlueToBottom] jika seluruh layarnya biru. */
fun ComponentActivity.enableBlueEdgeToEdge(isBlueToBottom: Boolean = false) {
    val darkBar = SystemBarStyle.dark(Color.TRANSPARENT)
    enableEdgeToEdge(
        statusBarStyle = darkBar,
        navigationBarStyle = if (isBlueToBottom) darkBar else lightBar
    )
}

private val lightBar: SystemBarStyle
    get() = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)

/**
 * Memberi jarak agar isi layar tidak tertutup status bar, navigation bar, atau keyboard.
 *
 * Pakai [includeTop] = false jika bagian atas layar mengatur jaraknya sendiri dengan
 * [padForStatusBar], dan [includeBottom] = false jika ada BottomNavigationView.
 */
fun View.padForSystemBars(includeTop: Boolean = true, includeBottom: Boolean = true) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.barsAndKeyboard()
        view.updatePadding(
            left = bars.left,
            top = if (includeTop) bars.top else 0,
            right = bars.right,
            bottom = if (includeBottom) bars.bottom else 0
        )
        insets
    }
}

/** Latar view ini ikut terlihat di balik status bar, sedangkan isinya tetap di bawahnya. */
fun View.padForStatusBar() {
    val originalTop = paddingTop
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        view.updatePadding(top = originalTop + insets.barsAndKeyboard().top)
        insets
    }
    // Fragment yang dibuka belakangan tidak otomatis menerima ukurannya.
    doOnAttach(ViewCompat::requestApplyInsets)
}

private fun WindowInsetsCompat.barsAndKeyboard(): Insets = getInsets(
    WindowInsetsCompat.Type.systemBars() or
        WindowInsetsCompat.Type.displayCutout() or
        WindowInsetsCompat.Type.ime()
)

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
