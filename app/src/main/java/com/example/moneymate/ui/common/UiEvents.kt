package com.example.moneymate.ui.common

import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pesan singkat di bawah layar, dengan tombol Urungkan jika [undo] diisi. */
data class UiEvent(@StringRes val text: Int, val undo: (() -> Unit)? = null)

/** Menyimpan pesan terakhir sampai layar menampilkannya, jadi tidak hilang saat layar diputar. */
class UiEvents {

    private val _current = MutableStateFlow<UiEvent?>(null)
    val current: StateFlow<UiEvent?> = _current.asStateFlow()

    fun show(@StringRes text: Int, undo: (() -> Unit)? = null) {
        _current.value = UiEvent(text, undo)
    }

    fun shown(event: UiEvent) {
        // Pesan yang lebih baru tidak ikut terhapus.
        _current.compareAndSet(event, null)
    }
}
