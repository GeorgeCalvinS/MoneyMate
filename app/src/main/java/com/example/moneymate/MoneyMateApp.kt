package com.example.moneymate

import android.app.Application
import com.example.moneymate.data.GeminiReceiptScanner
import com.example.moneymate.data.ReceiptScanner
import com.example.moneymate.ui.lock.AppLock
import com.example.moneymate.ui.reminder.BillReminders
import com.example.moneymate.ui.widget.HomeWidget
import com.example.moneymate.util.AppTheme
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.initialize

class MoneyMateApp : Application() {

    val receiptScanner: ReceiptScanner by lazy { GeminiReceiptScanner() }

    override fun onCreate() {
        super.onCreate()
        // Harus sebelum Firebase lain dipakai. Tanpa ini, Gemini menolak membaca struk.
        Firebase.initialize(this)
        Firebase.appCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )
        AppTheme.start(this)
        AppLock.start(this)
        // Pengingat dan widget tidak boleh menampilkan akun yang sudah logout.
        FirebaseAuth.getInstance().addAuthStateListener {
            if (it.currentUser == null) {
                BillReminders.clear(this)
                HomeWidget.clear(this)
            }
        }
    }
}
