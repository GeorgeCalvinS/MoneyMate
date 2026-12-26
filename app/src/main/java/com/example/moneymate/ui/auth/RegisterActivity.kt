package com.example.moneymate.ui.auth

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.moneymate.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    private fun setupListeners() {
        binding.btnRegister.setOnClickListener {
            val selectedProfile = if (binding.rbStudent.isChecked) "Mahasiswa" else "Umum"
            Toast.makeText(
                this,
                "Registrasi ($selectedProfile) akan dihubungkan ke Firebase pada Tahap 2",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }
}
