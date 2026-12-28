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
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentAdminDashboardBinding
import com.example.moneymate.model.UserStats
import com.example.moneymate.model.stats
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ManageUsersViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.users.filterNotNull().collect { render(it.stats()) }
            }
        }
    }

    private fun render(stats: UserStats) {
        binding.tvTotalUsersCount.text = getString(R.string.user_count, stats.total)
        binding.tvStudentCount.text = getString(R.string.number, stats.students)
        binding.tvGeneralCount.text = getString(R.string.number, stats.general)
        binding.tvVipCount.text = getString(R.string.number, stats.vip)
        binding.tvBlockedCount.text = getString(R.string.number, stats.blocked)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
