package com.example.moneymate.ui.admin

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityAdminMainBinding

class AdminMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()

        if (savedInstanceState == null) {
            loadFragment(AdminDashboardFragment())
        }
    }

    private fun setupBottomNavigation() {
        binding.adminBottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_admin_dashboard -> loadFragment(AdminDashboardFragment())
                R.id.nav_admin_users -> loadFragment(ManageUsersFragment())
                R.id.nav_admin_categories -> loadFragment(ManageCategoriesFragment())
                R.id.nav_admin_profile -> loadFragment(AdminProfileFragment())
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
        return true
    }
}
