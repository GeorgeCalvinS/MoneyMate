package com.example.moneymate.ui.main

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityMainBinding
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.auth.openHome
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.ui.common.UiEvent
import com.example.moneymate.ui.common.UiEvents
import com.example.moneymate.ui.dashboard.DashboardFragment
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.ui.profile.ProfileFragment
import com.example.moneymate.ui.report.ReportFragment
import com.example.moneymate.ui.savings.SavingsFragment
import com.example.moneymate.ui.savings.SavingsViewModel
import com.example.moneymate.ui.splitbill.SplitBillFragment
import com.example.moneymate.ui.splitbill.SplitBillViewModel
import com.example.moneymate.ui.transaction.TransactionFragment
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.enableLightEdgeToEdge
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityMainBinding
    private val profileViewModel: ProfileViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()
    private val savingsViewModel: SavingsViewModel by viewModels()
    private val splitBillViewModel: SplitBillViewModel by viewModels()

    private var menuRes = R.menu.bottom_nav_user
    private var selectedTab = R.id.nav_dashboard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!profileViewModel.isLoggedIn) {
            openLogin()
            return
        }
        enableLightEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeBottom = false)

        if (savedInstanceState == null) {
            loadFragment(DashboardFragment())
        } else {
            selectedTab = savedInstanceState.getInt(KEY_SELECTED_TAB, selectedTab)
        }
        listenToTabs()
        observeProfile()
        showEventsFrom(transactionViewModel.events)
        showEventsFrom(savingsViewModel.events)
        showEventsFrom(splitBillViewModel.events)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED_TAB, selectedTab)
    }

    private fun observeProfile() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                profileViewModel.profile.filterNotNull().collect(::onProfileChanged)
            }
        }
    }

    private fun showEventsFrom(events: UiEvents) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                events.current.filterNotNull().collect {
                    show(it)
                    events.shown(it)
                }
            }
        }
    }

    private fun show(event: UiEvent) {
        val undo = event.undo
        val length = if (undo == null) Snackbar.LENGTH_SHORT else Snackbar.LENGTH_LONG
        val snackbar = Snackbar.make(binding.root, event.text, length)
        if (undo != null) snackbar.setAction(R.string.undo) { undo() }

        // Tombol + tidak boleh tertutup oleh pesan ini.
        val addButton = listOf(R.id.fabAddTransaction, R.id.fabAddGoal, R.id.fabCreateSplitBill)
            .firstNotNullOfOrNull { binding.root.findViewById<View?>(it) }
            ?.takeIf { it.isVisible }
        snackbar.setAnchorView(addButton ?: binding.bottomNavigation).show()
    }

    private fun onProfileChanged(profile: UserProfile) {
        when {
            profile.isBlocked -> {
                profileViewModel.logout()
                openLogin(R.string.error_account_blocked)
            }
            profile.role == UserRole.ADMIN -> openHome(profile)
            else -> showMenuFor(profile.role)
        }
    }

    /** Menu VIP punya tab Split Bill. Tab yang sedang dibuka dipertahankan jika masih ada. */
    private fun showMenuFor(role: UserRole) {
        val newMenuRes = if (role == UserRole.VIP) R.menu.bottom_nav_vip else R.menu.bottom_nav_user
        if (newMenuRes == menuRes) return
        menuRes = newMenuRes

        binding.bottomNavigation.setOnItemSelectedListener(null)
        binding.bottomNavigation.menu.clear()
        binding.bottomNavigation.inflateMenu(newMenuRes)

        val isTabGone = binding.bottomNavigation.menu.findItem(selectedTab) == null
        if (isTabGone) {
            selectedTab = R.id.nav_dashboard
            loadFragment(DashboardFragment())
        }
        binding.bottomNavigation.selectedItemId = selectedTab
        listenToTabs()
    }

    private fun listenToTabs() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val isLoaded = when (item.itemId) {
                R.id.nav_dashboard -> loadFragment(DashboardFragment())
                R.id.nav_transactions -> loadFragment(TransactionFragment())
                R.id.nav_savings -> loadFragment(SavingsFragment())
                R.id.nav_reports -> loadFragment(ReportFragment())
                R.id.nav_split_bill -> loadFragment(SplitBillFragment())
                R.id.nav_profile -> loadFragment(ProfileFragment())
                else -> false
            }
            if (isLoaded) selectedTab = item.itemId
            isLoaded
        }
    }

    fun openReportFragment() = openOnTop(ReportFragment())

    /** Pengguna biasa membuka split bill dari Profil, karena menunya hanya untuk VIP. */
    fun openSplitBillFragment() = openOnTop(SplitBillFragment())

    private fun openOnTop(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }

    private companion object {
        const val KEY_SELECTED_TAB = "selected_tab"
    }
}
