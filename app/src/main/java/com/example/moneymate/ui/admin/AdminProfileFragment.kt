package com.example.moneymate.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.databinding.FragmentAdminProfileBinding
import com.example.moneymate.model.UserProfile
import com.example.moneymate.ui.auth.openLogin
import com.example.moneymate.ui.lock.setUpAppLockSwitch
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.profile.setUpThemeChoice
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class AdminProfileFragment : Fragment() {

    private var _binding: FragmentAdminProfileBinding? = null
    private val binding get() = _binding!!
    private val profileViewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpAppLockSwitch(binding.appLock)

        binding.btnAdminLogout.setOnClickListener {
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
        binding.tvAdminName.text = profile.name
        binding.tvAdminEmail.text = profile.email
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
