package com.example.moneymate.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentManageUsersBinding
import com.example.moneymate.model.UserGroup
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class ManageUsersFragment : Fragment() {

    private var _binding: FragmentManageUsersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ManageUsersViewModel by activityViewModels()

    private val adapter = UserAdapter { UserSheet.show(parentFragmentManager, it.uid) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentManageUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvAdminUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminUsers.adapter = adapter
        setupFilter()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.shownUsers.filterNotNull().collect {
                    adapter.submitList(it)
                    binding.tvEmptyUsers.isVisible = it.isEmpty()
                }
            }
        }
    }

    private fun setupFilter() {
        val filter = viewModel.filter.value
        binding.etSearch.setText(filter.query)
        binding.chipsGroup.check(
            when (filter.group) {
                UserGroup.ALL -> R.id.chipAll
                UserGroup.VIP -> R.id.chipVip
                UserGroup.BLOCKED -> R.id.chipBlocked
            }
        )

        binding.etSearch.doAfterTextChanged { viewModel.search(it.toString()) }
        binding.chipsGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.showOnly(
                when (checkedIds.firstOrNull()) {
                    R.id.chipVip -> UserGroup.VIP
                    R.id.chipBlocked -> UserGroup.BLOCKED
                    else -> UserGroup.ALL
                }
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvAdminUsers.adapter = null
        _binding = null
    }
}
