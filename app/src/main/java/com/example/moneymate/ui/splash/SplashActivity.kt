package com.example.moneymate.ui.splash

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.moneymate.data.AuthRepository
import com.example.moneymate.databinding.ActivitySplashBinding
import com.example.moneymate.ui.auth.messageFor
import com.example.moneymate.ui.auth.openHome
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.util.enableBlueEdgeToEdge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableBlueEdgeToEdge(isBlueToBottom = true)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            delay(SPLASH_DELAY_MS)
            openNextScreen()
        }
    }

    private suspend fun openNextScreen() {
        try {
            val profile = AuthRepository().currentProfile()
            if (profile != null) openHome(profile) else openLogin()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            openLogin(messageFor(e))
        }
    }

    private companion object {
        const val SPLASH_DELAY_MS = 1000L
    }
}
