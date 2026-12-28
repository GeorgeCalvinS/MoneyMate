package com.example.moneymate.ui.auth

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.databinding.ActivityRegisterBinding
import com.example.moneymate.model.ProfileType
import com.example.moneymate.util.enableBlueEdgeToEdge
import com.example.moneymate.util.padForStatusBar
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableBlueEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeTop = false)
        binding.header.padForStatusBar()

        setupListeners()
        observeState()
    }

    private fun setupListeners() {
        binding.btnRegister.setOnClickListener {
            viewModel.register(
                name = binding.etName.text.toString(),
                email = binding.etEmail.text.toString(),
                password = binding.etPassword.text.toString(),
                confirmPassword = binding.etConfirmPassword.text.toString(),
                profileType = if (binding.rbStudent.isChecked) {
                    ProfileType.STUDENT
                } else {
                    ProfileType.GENERAL
                }
            )
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun render(state: AuthUiState) {
        binding.tilName.error = state.nameError?.let(::getString)
        binding.tilEmail.error = state.emailError?.let(::getString)
        binding.tilPassword.error = state.passwordError?.let(::getString)
        binding.tilConfirmPassword.error = state.confirmError?.let(::getString)
        binding.progressBar.isVisible = state.isLoading
        binding.btnRegister.isEnabled = !state.isLoading
        binding.tvGoToLogin.isEnabled = !state.isLoading

        state.message?.let {
            Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show()
            viewModel.messageShown()
        }
        // Tunggu sampai selesai, agar halaman utama tidak dibuka dua kali.
        if (!state.isLoading) state.profile?.let(::openHomeAfterSignIn)
    }
}
