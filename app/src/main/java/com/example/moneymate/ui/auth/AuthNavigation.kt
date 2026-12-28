package com.example.moneymate.ui.auth

import android.app.Activity
import android.content.Intent
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.admin.AdminMainActivity
import com.example.moneymate.ui.lock.AppLock
import com.example.moneymate.ui.main.MainActivity

/** Membuka area sesuai role dan menghapus layar sebelumnya dari riwayat. */
fun Activity.openHome(profile: UserProfile) {
    val target = if (profile.role == UserRole.ADMIN) {
        AdminMainActivity::class.java
    } else {
        MainActivity::class.java
    }
    startFresh(Intent(this, target))
}

/** Password baru saja dimasukkan, jadi kunci aplikasi tidak perlu ditanyakan lagi. */
fun Activity.openHomeAfterSignIn(profile: UserProfile) {
    AppLock.unlock()
    openHome(profile)
}

fun Activity.openLogin(messageRes: Int? = null) {
    val intent = Intent(this, LoginActivity::class.java)
    if (messageRes != null) intent.putExtra(LoginActivity.EXTRA_MESSAGE, messageRes)
    startFresh(intent)
}

private fun Activity.startFresh(intent: Intent) {
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    startActivity(intent)
}
