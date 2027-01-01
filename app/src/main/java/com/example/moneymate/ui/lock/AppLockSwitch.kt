package com.example.moneymate.ui.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.moneymate.R
import com.example.moneymate.databinding.ViewAppLockBinding
import com.example.moneymate.ui.widget.HomeWidget

/** Menyiapkan tombol kunci aplikasi di halaman profil. Panggil dari onViewCreated. */
fun Fragment.setUpAppLockSwitch(binding: ViewAppLockBinding) {
    val switch = binding.switchAppLock
    val prompt = BiometricPrompt(
        this,
        ContextCompat.getMainExecutor(requireContext()),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                AppLock.isEnabled = true
                AppLock.unlock()
                HomeWidget.refresh(requireContext())
                switch.isChecked = true
            }
        }
    )

    val status = BiometricManager.from(requireContext()).canAuthenticate(BIOMETRIC_WEAK)
    val isAvailable = status == BiometricManager.BIOMETRIC_SUCCESS
    // Kunci yang sudah aktif selalu bisa dimatikan.
    switch.isEnabled = isAvailable || AppLock.isEnabled
    binding.tvAppLockInfo.setText(
        when (status) {
            BiometricManager.BIOMETRIC_SUCCESS -> R.string.app_lock_info
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> R.string.app_lock_not_enrolled
            else -> R.string.app_lock_unsupported
        }
    )

    // Diatur sendiri setelah sidik jari diterima, bukan dari state yang tersimpan.
    switch.isSaveEnabled = false
    switch.isChecked = AppLock.isEnabled
    switch.setOnClickListener {
        if (AppLock.isEnabled) {
            AppLock.isEnabled = false
            HomeWidget.refresh(requireContext())
            switch.isChecked = false
        } else {
            switch.isChecked = false
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(getString(R.string.app_lock_title))
                    .setSubtitle(getString(R.string.app_lock_confirm))
                    .setNegativeButtonText(getString(R.string.cancel))
                    .setAllowedAuthenticators(BIOMETRIC_WEAK)
                    .build()
            )
        }
    }
}
