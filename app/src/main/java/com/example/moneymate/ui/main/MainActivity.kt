package com.example.moneymate.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityMainBinding
import com.example.moneymate.ui.dashboard.DashboardFragment
import com.example.moneymate.ui.profile.ProfileFragment
import com.example.moneymate.ui.report.ReportFragment
import com.example.moneymate.ui.savings.SavingsFragment
import com.example.moneymate.ui.splitbill.SplitBillFragment
import com.example.moneymate.ui.transaction.TransactionFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isVipUser: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isVipUser = intent.getBooleanExtra(EXTRA_IS_VIP, false)
        setupBottomNavigation()

        if (savedInstanceState == null) {
            loadFragment(DashboardFragment())
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.menu.clear()
        val menuRes = if (isVipUser) R.menu.bottom_nav_vip else R.menu.bottom_nav_user
        binding.bottomNavigation.inflateMenu(menuRes)

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> loadFragment(DashboardFragment())
                R.id.nav_transactions -> loadFragment(TransactionFragment())
                R.id.nav_savings -> loadFragment(SavingsFragment())
                R.id.nav_reports -> loadFragment(ReportFragment())
                R.id.nav_split_bill -> loadFragment(SplitBillFragment())
                R.id.nav_profile -> loadFragment(ProfileFragment())
                else -> false
            }
        }
    }

    fun openReportFragment() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ReportFragment())
            .addToBackStack(null)
            .commit()
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }

    companion object {
        const val EXTRA_IS_VIP = "extra_is_vip"
    }
}
