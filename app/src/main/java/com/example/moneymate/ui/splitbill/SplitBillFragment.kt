package com.example.moneymate.ui.splitbill

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentSplitBillBinding
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date

/** Tagihan yang dibuat atau diikuti pengguna. Hanya VIP yang bisa membuat tagihan baru. */
class SplitBillFragment : Fragment() {

    private var _binding: FragmentSplitBillBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SplitBillViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    private val adapter = SplitBillAdapter { BillDetailActivity.start(requireContext(), it.id) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplitBillBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForStatusBar()

        binding.rvSplitBills.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSplitBills.adapter = adapter
        binding.btnJoinBill.setOnClickListener { JoinBillSheet.show(parentFragmentManager) }
        binding.fabCreateSplitBill.setOnClickListener { createBill() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.rows.filterNotNull().collect {
                        adapter.submitList(it)
                        binding.tvEmptySplitBill.isVisible = it.isEmpty()
                    }
                }
                launch {
                    profileViewModel.profile.filterNotNull().collect {
                        val isVip = it.role == UserRole.VIP
                        binding.fabCreateSplitBill.isVisible = isVip
                        binding.tvEmptySplitBill.setText(
                            if (isVip) R.string.empty_bills_vip else R.string.empty_bills_user
                        )
                    }
                }
            }
        }
    }

    private fun createBill() {
        val name = profileViewModel.profile.value?.name ?: return
        BillFormActivity.start(
            requireContext(),
            SplitBill(date = Date(), people = listOf(BillPerson(BillPerson.OWNER_ID, name)))
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvSplitBills.adapter = null
        _binding = null
    }
}
