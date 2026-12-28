package com.example.moneymate

import android.app.Application
import com.example.moneymate.ui.lock.AppLock

class MoneyMateApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLock.start(this)
    }
}
