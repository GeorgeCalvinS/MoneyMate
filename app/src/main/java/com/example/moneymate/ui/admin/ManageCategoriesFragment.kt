package com.example.moneymate.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.FragmentManageCategoriesBinding
import com.example.moneymate.databinding.ItemManageCategoryBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.ProfileType
import com.example.moneymate.model.TransactionType
import kotlinx.coroutines.launch

class ManageCategoriesFragment : Fragment() {

    private var _binding: FragmentManageCategoriesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ManageCategoriesViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentManageCategoriesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toggleProfile.check(
            when (viewModel.profileType.value) {
                ProfileType.STUDENT -> R.id.btnStudent
                ProfileType.GENERAL -> R.id.btnGeneral
            }
        )
        binding.toggleProfile.addOnButtonCheckedListener { _, buttonId, isChecked ->
            if (isChecked) {
                viewModel.showProfile(
                    if (buttonId == R.id.btnGeneral) ProfileType.GENERAL else ProfileType.STUDENT
                )
            }
        }
        binding.fabAddCategory.setOnClickListener { CategoryFormSheet.show(parentFragmentManager) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.categories.collect { categories ->
                    show(categories, TransactionType.EXPENSE, binding.listExpense)
                    show(categories, TransactionType.INCOME, binding.listIncome)
                }
            }
        }
    }

    private fun show(categories: List<Category>, kind: TransactionType, list: LinearLayout) {
        list.removeAllViews()
        categories.filter { it.kind == kind }.forEach { category ->
            val row = ItemManageCategoryBinding.inflate(layoutInflater, list, true).root
            row.text = getString(R.string.category_with_icon, category.icon, category.name)
            row.setOnClickListener { CategoryFormSheet.show(parentFragmentManager, category.id) }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
