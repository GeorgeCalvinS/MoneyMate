package com.example.moneymate.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.databinding.ActivityLoginBinding
import com.example.moneymate.util.enableBlueEdgeToEdge
import com.example.moneymate.util.padForStatusBar
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableBlueEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeTop = false)
        binding.header.padForStatusBar()

        setupListeners()
        observeState()

        val messageRes = intent.getIntExtra(EXTRA_MESSAGE, 0)
        if (savedInstanceState == null && messageRes != 0) showMessage(messageRes)
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            viewModel.login(
                email = binding.etEmail.text.toString(),
                password = binding.etPassword.text.toString()
            )
        }

        binding.tvForgotPassword.setOnClickListener {
            viewModel.resetPassword(binding.etEmail.text.toString())
        }

        binding.tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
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
        binding.tilEmail.error = state.emailError?.let(::getString)
        binding.tilPassword.error = state.passwordError?.let(::getString)
        binding.progressBar.isVisible = state.isLoading
        binding.btnLogin.isEnabled = !state.isLoading
        binding.tvForgotPassword.isEnabled = !state.isLoading
        binding.tvGoToRegister.isEnabled = !state.isLoading

        state.message?.let {
            showMessage(it)
            viewModel.messageShown()
        }
        // Tunggu sampai selesai, agar halaman utama tidak dibuka dua kali.
        if (!state.isLoading) state.profile?.let(::openHomeAfterSignIn)
    }

    private fun showMessage(messageRes: Int) {
        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_LONG).show()
    }

    companion object {
        const val EXTRA_MESSAGE = "extra_message"
    }
}
