package com.example.moneymate.ui.recurring

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentRecurringBillsBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.model.resolve
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.reminder.BillReminders
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.util.Dates
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date

/** Daftar tagihan rutin, dibuka dari Beranda. */
class RecurringBillsFragment : Fragment() {

    private var _binding: FragmentRecurringBillsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecurringBillViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val transactionViewModel: TransactionViewModel by activityViewModels()

    private var currency = HomeCurrency.RUPIAH

    private val adapter = RecurringBillAdapter(
        onEdit = { RecurringBillSheet.show(parentFragmentManager, it.id) },
        onPay = { viewModel.pay(it, currency) }
    )

    private val askPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            showReminderStatus()
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecurringBillsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForStatusBar()
        binding.rvRecurringBills.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecurringBills.adapter = adapter
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnAddBill.setOnClickListener { RecurringBillSheet.show(parentFragmentManager) }
        binding.tvRemindersOff.setOnClickListener { openNotificationSettings() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    viewModel.bills.filterNotNull(),
                    transactionViewModel.categories,
                    profileViewModel.currency,
                    ::render
                ).collect()
            }
        }
    }

    private fun render(
        bills: List<RecurringBill>, categories: List<Category>, currency: HomeCurrency
    ) {
        this.currency = currency
        val today = Dates.atHour(Date(), 0)
        adapter.submitList(
            bills.map { RecurringBillRow(it, categories.resolve(it.categoryId), currency, today) }
        )
        binding.tvEmptyRecurring.isVisible = bills.isEmpty()
        binding.tvRecurringSummary.text = if (bills.isEmpty()) {
            getString(R.string.recurring_subtitle)
        } else {
            getString(R.string.recurring_summary, currency.format(bills.sumOf { it.monthlyCost }))
        }
        showReminderStatus()
        if (bills.isNotEmpty()) askPermissionOnce()
    }

    /** Izin baru diminta setelah ada yang perlu diingatkan, dan hanya sekali. */
    private fun askPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (canNotify() || BillReminders.hasAskedPermission(requireContext())) return
        BillReminders.setAskedPermission(requireContext())
        askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun canNotify(): Boolean =
        NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()

    private fun showReminderStatus() {
        _binding?.tvRemindersOff?.isVisible =
            !viewModel.bills.value.isNullOrEmpty() && !canNotify()
    }

    private fun openNotificationSettings() {
        val packageName = requireContext().packageName
        startActivity(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvRecurringBills.adapter = null
        _binding = null
    }
}
