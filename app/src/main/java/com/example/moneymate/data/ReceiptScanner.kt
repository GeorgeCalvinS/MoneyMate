package com.example.moneymate.data

import android.graphics.Bitmap
import com.example.moneymate.model.Receipt

/** Membaca foto struk. Dibuat sebagai interface supaya layanan AI-nya mudah diganti. */
interface ReceiptScanner {

    /** Melempar [ScanException] jika struknya tidak bisa dibaca. */
    suspend fun read(photo: Bitmap): Receipt
}

enum class ScanProblem {
    /** Foto tidak bisa dibuka. */
    BAD_PHOTO,
    NOT_A_RECEIPT,
    OFFLINE,

    /** Jatah gratis Gemini untuk saat ini sudah habis. */
    LIMIT_REACHED,
    BUSY,

    /** Firebase menolak aplikasi ini, misalnya karena App Check belum diatur. */
    REJECTED
}

class ScanException(val problem: ScanProblem, cause: Throwable? = null) : Exception(cause)
