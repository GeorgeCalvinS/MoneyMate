package com.example.moneymate.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.moneymate.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            Toast.makeText(
                this,
                "Autentikasi Firebase akan diaktifkan pada Tahap 2",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnBiometricLogin.setOnClickListener {
            Toast.makeText(
                this,
                "Biometric Prompt akan diaktifkan pada Tahap 7",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.tvForgotPassword.setOnClickListener {
            Toast.makeText(
                this,
                "Reset password akan diaktifkan pada Tahap 2",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
