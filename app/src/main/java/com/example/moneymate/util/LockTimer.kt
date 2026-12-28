package com.example.moneymate.util

/** Menentukan kapan aplikasi perlu dibuka lagi. Waktu dalam milidetik sejak HP menyala. */
class LockTimer(private val graceMillis: Long) {

    /** Selalu terkunci saat aplikasi baru dijalankan. */
    var isLocked = true
        private set

    private var leftAt: Long? = null

    fun unlock() {
        isLocked = false
        leftAt = null
    }

    fun onLeave(now: Long) {
        leftAt = now
    }

    /** Pindah sebentar ke aplikasi lain tidak langsung mengunci. */
    fun onReturn(now: Long) {
        val left = leftAt ?: return
        if (now - left >= graceMillis) isLocked = true
        leftAt = null
    }
}
