package com.example.moneymate.ui.main

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityMainBinding
import com.example.moneymate.model.MonthSpending
import com.example.moneymate.model.TransactionSummary
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.auth.openHome
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.ui.common.showEventsFrom
import com.example.moneymate.ui.dashboard.DashboardFragment
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.ui.profile.ProfileFragment
import com.example.moneymate.ui.recurring.RecurringBillViewModel
import com.example.moneymate.ui.recurring.RecurringBillsFragment
import com.example.moneymate.ui.report.CategoryFragment
import com.example.moneymate.ui.report.ReportFragment
import com.example.moneymate.ui.savings.SavingsFragment
import com.example.moneymate.ui.savings.SavingsViewModel
import com.example.moneymate.ui.splitbill.SplitBillFragment
import com.example.moneymate.ui.splitbill.SplitBillViewModel
import com.example.moneymate.ui.transaction.TransactionFormSheet
import com.example.moneymate.ui.transaction.TransactionFragment
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.ui.widget.HomeWidget
import com.example.moneymate.util.Dates
import com.example.moneymate.util.enableThemedEdgeToEdge
import com.example.moneymate.util.isNightMode
import com.example.moneymate.util.padForSystemBars
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date

class MainActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityMainBinding
    private val profileViewModel: ProfileViewModel by viewModels()
    private val transactionViewModel: TransactionViewModel by viewModels()
    private val savingsViewModel: SavingsViewModel by viewModels()
    private val splitBillViewModel: SplitBillViewModel by viewModels()
    private val recurringBillViewModel: RecurringBillViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!profileViewModel.isLoggedIn) {
            openLogin()
            return
        }
        enableThemedEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeTop = false, includeBottom = false)

        matchStatusBarToScreen()
        if (savedInstanceState == null) loadFragment(DashboardFragment())
        setUpNavigation()
        observeProfile()
        updateWidget()
        showEventsFrom(profileViewModel.events, binding.root, ::messageAnchor)
        showEventsFrom(transactionViewModel.events, binding.root, ::messageAnchor)
        showEventsFrom(savingsViewModel.events, binding.root, ::messageAnchor)
        showEventsFrom(splitBillViewModel.events, binding.root, ::messageAnchor)
        showEventsFrom(recurringBillViewModel.events, binding.root, ::messageAnchor)
    }

    /** Bagian atas Beranda berwarna biru di kedua tema, jadi ikon status bar di sana putih. */
    private fun matchStatusBarToScreen() {
        val callbacks = object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentResumed(manager: FragmentManager, fragment: Fragment) {
                if (fragment.id != R.id.fragmentContainer) return
                WindowCompat.getInsetsController(window, binding.root)
                    .isAppearanceLightStatusBars = fragment !is DashboardFragment && !isNightMode
            }
        }
        supportFragmentManager.registerFragmentLifecycleCallbacks(callbacks, false)
    }

    private fun observeProfile() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                profileViewModel.profile.filterNotNull().collect(::onProfileChanged)
            }
        }
    }

    /** Tetap berjalan di belakang layar lain, misalnya saat hasil scan struk disimpan. */
    private fun updateWidget() {
        lifecycleScope.launch {
            combine(
                transactionViewModel.transactions.filterNotNull(),
                profileViewModel.profile.filterNotNull()
            ) { transactions, profile ->
                val now = Date()
                MonthSpending(
                    monthKey = Dates.monthKey(now),
                    expense = TransactionSummary.of(transactions, month = now).expense,
                    budget = profile.budget,
                    currency = profile.currency
                )
            }.distinctUntilChanged().collect { HomeWidget.update(this@MainActivity, it) }
        }
    }

    /** Tombol + tidak boleh tertutup oleh pesan. */
    private fun messageAnchor(): View = binding.fabAddTransaction

    private fun onProfileChanged(profile: UserProfile) {
        when {
            profile.isBlocked -> {
                profileViewModel.logout()
                openLogin(R.string.error_account_blocked)
            }
            profile.role == UserRole.ADMIN -> openHome(profile)
        }
    }

    private fun setUpNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> loadFragment(DashboardFragment())
                R.id.nav_transactions -> loadFragment(TransactionFragment())
                R.id.nav_savings -> loadFragment(SavingsFragment())
                R.id.nav_split_bill -> loadFragment(SplitBillFragment())
                else -> false
            }
        }
        // Tempat kosong di bawah tombol + tidak perlu dibacakan TalkBack.
        binding.bottomNavigation.findViewById<View>(R.id.nav_add).importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        binding.fabAddTransaction.setOnClickListener {
            TransactionFormSheet.show(supportFragmentManager)
        }
    }

    fun openTransactions() {
        binding.bottomNavigation.selectedItemId = R.id.nav_transactions
    }

    fun openSavings() {
        binding.bottomNavigation.selectedItemId = R.id.nav_savings
    }

    fun openReport() = openOnTop(ReportFragment())

    fun openProfile() = openOnTop(ProfileFragment())

    fun openRecurringBills() = openOnTop(RecurringBillsFragment())

    /** Dibuka di atas Laporan. */
    fun openCategory(month: Date, type: TransactionType, categoryId: String) =
        openOnTop(CategoryFragment.of(month, type, categoryId), depth = 1)

    /** [depth] adalah banyaknya layar yang sudah terbuka di atas tab. */
    private fun openOnTop(fragment: Fragment, depth: Int = 0) {
        // Dua ketukan cepat tidak membuka dua layar.
        if (supportFragmentManager.backStackEntryCount != depth) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
        supportFragmentManager.executePendingTransactions()
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        // Laporan atau Profil yang sedang terbuka di atas Beranda ikut ditutup.
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }
}
