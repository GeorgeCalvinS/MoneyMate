package com.example.moneymate.ui.admin

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityAdminMainBinding
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.auth.openHome
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.ui.common.showEventsFrom
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.enableThemedEdgeToEdge
import com.example.moneymate.util.padForSystemBars
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class AdminMainActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityAdminMainBinding
    private val profileViewModel: ProfileViewModel by viewModels()
    private val usersViewModel: ManageUsersViewModel by viewModels()
    private val categoriesViewModel: ManageCategoriesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!profileViewModel.isLoggedIn) {
            openLogin()
            return
        }
        enableThemedEdgeToEdge()
        binding = ActivityAdminMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeBottom = false)

        setupBottomNavigation()
        observeProfile()
        showEventsFrom(usersViewModel.events, binding.root) { binding.adminBottomNavigation }
        showEventsFrom(categoriesViewModel.events, binding.root) {
            binding.root.findViewById(R.id.fabAddCategory) ?: binding.adminBottomNavigation
        }

        if (savedInstanceState == null) {
            loadFragment(AdminDashboardFragment())
        }
    }

    private fun observeProfile() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                profileViewModel.profile.filterNotNull().collect(::onProfileChanged)
            }
        }
    }

    private fun onProfileChanged(profile: UserProfile) {
        when {
            profile.isBlocked -> {
                profileViewModel.logout()
                openLogin(R.string.error_account_blocked)
            }
            profile.role != UserRole.ADMIN -> openHome(profile)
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
