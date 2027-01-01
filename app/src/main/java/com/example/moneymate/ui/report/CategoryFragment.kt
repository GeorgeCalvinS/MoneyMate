package com.example.moneymate.ui.report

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
import com.example.moneymate.databinding.FragmentCategoryBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.CategoryDetail
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.categoryDetail
import com.example.moneymate.ui.common.showIcon
import com.example.moneymate.ui.main.ProfileViewModel
import com.example.moneymate.ui.transaction.TransactionAdapter
import com.example.moneymate.ui.transaction.TransactionListItem
import com.example.moneymate.ui.transaction.TransactionViewModel
import com.example.moneymate.ui.transaction.openTransaction
import com.example.moneymate.util.Dates
import com.example.moneymate.util.padForStatusBar
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

/** Semua transaksi di satu kategori dalam satu bulan, dibuka dari Laporan. */
class CategoryFragment : Fragment() {

    private var _binding: FragmentCategoryBinding? = null
    private val binding get() = _binding!!
    private val transactionViewModel: TransactionViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()

    private val month: Date
        get() = Date(requireArguments().getLong(ARG_MONTH))
    private val type: TransactionType
        get() = TransactionType.fromKey(requireArguments().getString(ARG_TYPE))
            ?: TransactionType.EXPENSE
    private val categoryId: String
        get() = requireArguments().getString(ARG_CATEGORY).orEmpty()

    private val adapter = TransactionAdapter(::openTransaction)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.padForStatusBar()
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.rvCategoryTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCategoryTransactions.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    transactionViewModel.transactions.filterNotNull(),
                    transactionViewModel.categories,
                    profileViewModel.currency,
                    ::render
                ).collect()
            }
        }
    }

    private fun render(
        transactions: List<Transaction>, categories: List<Category>, currency: HomeCurrency
    ) {
        val detail = transactions.categoryDetail(month, type, categories, categoryId)
        binding.tvCategoryIcon.showIcon(detail.category)
        binding.tvCategoryName.text = detail.category.name
        binding.tvCategoryMonth.text = Dates.monthLabel(month)
        binding.tvCategoryTotal.text = currency.format(detail.total)
        binding.tvCategoryShare.text = getString(
            if (type == TransactionType.INCOME) {
                R.string.category_share_income
            } else {
                R.string.category_share_expense
            },
            percentLabel(detail)
        )
        binding.tvCategoryCount.text = getString(R.string.number, detail.transactions.size)
        binding.tvCategoryAverage.text = currency.format(detail.average)

        adapter.currency = currency
        adapter.submitList(
            detail.transactions.map {
                TransactionListItem.Row(it, detail.category, showDate = true)
            }
        )
        binding.tvEmptyCategory.isVisible = detail.transactions.isEmpty()
    }

    private fun percentLabel(detail: CategoryDetail): String {
        val percent = (detail.share * 100).roundToInt()
        return if (percent == 0 && detail.total > 0) {
            getString(R.string.less_than_one_percent)
        } else {
            getString(R.string.percent, percent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvCategoryTransactions.adapter = null
        _binding = null
    }

    companion object {
        private const val ARG_MONTH = "month"
        private const val ARG_TYPE = "type"
        private const val ARG_CATEGORY = "category"

        fun of(month: Date, type: TransactionType, categoryId: String) = CategoryFragment().apply {
            arguments = Bundle().apply {
                putLong(ARG_MONTH, month.time)
                putString(ARG_TYPE, type.key)
                putString(ARG_CATEGORY, categoryId)
            }
        }
    }
}
