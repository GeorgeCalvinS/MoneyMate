package com.example.moneymate.ui.lock

import android.os.Bundle
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.moneymate.R
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.databinding.ActivityLockBinding
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.util.enableBlueEdgeToEdge
import com.example.moneymate.util.padForSystemBars

/** Menutupi aplikasi sampai pengguna membukanya dengan sidik jari, wajah, atau PIN HP. */
class LockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockBinding
    private lateinit var prompt: BiometricPrompt

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableBlueEdgeToEdge(isBlueToBottom = true)
        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars()

        prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), UnlockCallback())
        binding.btnUnlock.setOnClickListener { askToUnlock() }
        binding.btnUsePassword.setOnClickListener {
            AuthRepository().logout()
            openLogin()
        }
        // Tombol kembali tidak boleh membuka layar di bawahnya.
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }

        val canUnlock = BiometricManager.from(this).canAuthenticate(AUTHENTICATORS) ==
            BiometricManager.BIOMETRIC_SUCCESS
        binding.btnUnlock.isVisible = canUnlock
        if (!canUnlock) {
            binding.tvLockMessage.setText(R.string.lock_unavailable)
        } else if (savedInstanceState == null) {
            askToUnlock()
        }
    }

    private fun askToUnlock() {
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock_title))
                .setSubtitle(getString(R.string.unlock_subtitle))
                .setAllowedAuthenticators(AUTHENTICATORS)
                // Wajah yang dikenali langsung membuka aplikasi tanpa tombol konfirmasi.
                .setConfirmationRequired(false)
                .build()
        )
    }

    private inner class UnlockCallback : BiometricPrompt.AuthenticationCallback() {

        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            AppLock.unlock()
            finish()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            val isCanceled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                errorCode == BiometricPrompt.ERROR_CANCELED
            // Pesan dari Android sudah menjelaskan masalahnya, misalnya terlalu banyak percobaan.
            if (!isCanceled) binding.tvLockMessage.text = errString
        }
    }

    private companion object {
        /** PIN HP menjadi cadangan, misalnya saat jari basah. */
        const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }
}
