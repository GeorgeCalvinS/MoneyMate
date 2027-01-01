package com.example.moneymate.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentProfileBinding
import com.example.moneymate.model.Currency
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.UserProfile
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.ui.currency.CurrencyPickerSheet
import com.example.moneymate.ui.lock.setUpAppLockSwitch
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.labelRes
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val profileViewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpAppLockSwitch(binding.appLock)

        binding.root.padForStatusBar()
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnCurrency.setOnClickListener {
            profileViewModel.profile.value?.let {
                CurrencyPickerSheet.show(this, it.currency.currency)
            }
        }
        CurrencyPickerSheet.onCurrencyPicked(this, profileViewModel::setCurrency)
        binding.btnLogout.setOnClickListener {
            profileViewModel.logout()
            requireActivity().openLogin()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                profileViewModel.profile.filterNotNull().collect(::render)
            }
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        setUpThemeChoice(binding.theme)
    }

    private fun render(profile: UserProfile) {
        binding.tvProfileName.text = profile.name
        binding.tvProfileEmail.text = profile.email
        binding.tvProfileRole.text = getString(
            R.string.profile_role_and_type,
            getString(profile.role.labelRes),
            getString(profile.profileType.labelRes)
        )
        val home = profile.currency
        binding.tvCurrency.text = getString(
            if (home == HomeCurrency.RUPIAH) {
                R.string.home_currency_rupiah
            } else {
                R.string.home_currency_locked
            },
            home.currency.label,
            home.currency.symbol,
            Currency.IDR.format(home.rupiahPerUnit.roundToLong())
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
