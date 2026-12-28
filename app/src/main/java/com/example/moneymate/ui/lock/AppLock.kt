package com.example.moneymate.ui.lock

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.core.content.edit
import androidx.core.view.isInvisible
import com.example.moneymate.util.LockTimer
import com.google.firebase.auth.FirebaseAuth

/** Layar berisi data keuangan, yang harus dibuka dulu jika kunci aplikasi aktif. */
interface LockedScreen

/**
 * Kunci aplikasi dengan sidik jari atau wajah.
 *
 * Kunci ini hanya menutupi akun yang sudah login. Password tidak pernah disimpan, jadi setelah
 * logout pengguna tetap harus memasukkannya lagi.
 */
object AppLock {

    private const val GRACE_MILLIS = 60_000L

    private val timer = LockTimer(GRACE_MILLIS)
    private lateinit var preferences: SharedPreferences

    /** Berlaku untuk akun yang sedang login, dan hanya di HP ini. */
    var isEnabled: Boolean
        get() = preferenceKey()?.let { preferences.getBoolean(it, false) } == true
        set(value) {
            preferenceKey()?.let { key -> preferences.edit { putBoolean(key, value) } }
        }

    fun start(application: Application) {
        preferences = application.getSharedPreferences("app_lock", Context.MODE_PRIVATE)
        application.registerActivityLifecycleCallbacks(ScreenWatcher())
    }

    /** Dipanggil setelah sidik jari, wajah, atau password pengguna diterima. */
    fun unlock() = timer.unlock()

    private fun preferenceKey(): String? = FirebaseAuth.getInstance().currentUser?.uid

    private class ScreenWatcher : Application.ActivityLifecycleCallbacks {

        private var visibleScreens = 0

        override fun onActivityStarted(activity: Activity) {
            if (visibleScreens == 0) timer.onReturn(SystemClock.elapsedRealtime())
            visibleScreens++
            if (activity is LockedScreen) protect(activity)
        }

        override fun onActivityStopped(activity: Activity) {
            visibleScreens--
            if (visibleScreens == 0) timer.onLeave(SystemClock.elapsedRealtime())
        }

        override fun onActivityResumed(activity: Activity) {
            // Layar kunci bisa selesai sebelum layar di bawahnya sempat berhenti.
            if (activity is LockedScreen) activity.hideContent(mustUnlock())
        }

        override fun onActivityPaused(activity: Activity) {
            // Data keuangan tidak ikut terlihat di daftar aplikasi terakhir.
            if (activity is LockedScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.setRecentsScreenshotEnabled(!isEnabled)
            }
        }

        private fun protect(activity: Activity) {
            // Isinya tidak boleh terlihat sekilas sebelum layar kunci muncul.
            activity.hideContent(mustUnlock())
            if (mustUnlock()) activity.startActivity(Intent(activity, LockActivity::class.java))
        }

        private fun mustUnlock(): Boolean = isEnabled && timer.isLocked

        private fun Activity.hideContent(isHidden: Boolean) {
            findViewById<View>(android.R.id.content).isInvisible = isHidden
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
