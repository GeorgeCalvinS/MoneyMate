package com.example.moneymate.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemCategoryChipBinding
import com.example.moneymate.databinding.SheetCategoryFormBinding
import com.example.moneymate.model.Category
import com.example.moneymate.model.CategoryProblem
import com.example.moneymate.model.TransactionType
import com.example.moneymate.model.canDelete
import com.example.moneymate.model.problemWith
import com.example.moneymate.ui.common.clearErrorOnInput
import com.example.moneymate.ui.common.showAsForm
import com.example.moneymate.ui.common.showOnce
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Formulir untuk menambah atau mengubah kategori profil yang sedang dibuka. */
class CategoryFormSheet : BottomSheetDialogFragment() {

    private var _binding: SheetCategoryFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ManageCategoriesViewModel by activityViewModels()

    /** Null saat menambah kategori baru. */
    private val categoryId: String?
        get() = requireArguments().getString(ARG_ID)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetCategoryFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showAsForm(binding.root)

        val isEditing = categoryId != null
        binding.tvFormTitle.setText(if (isEditing) R.string.edit_category else R.string.add_category)
        binding.btnDelete.isVisible = isEditing
        // Transaksi lama sudah memakai jenis ini, jadi tidak bisa diganti.
        binding.toggleKind.isVisible = !isEditing
        if (savedInstanceState == null) current()?.let(::fillForm)

        binding.tilName.clearErrorOnInput()
        binding.tilIcon.clearErrorOnInput()
        ICONS.forEach(::addIconChip)
        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.setOnClickListener { current()?.let(::confirmDelete) }
    }

    private fun current(): Category? = viewModel.categories.value.firstOrNull { it.id == categoryId }

    private fun fillForm(category: Category) {
        binding.etName.setText(category.name)
        binding.etIcon.setText(category.icon)
    }

    private fun addIconChip(icon: String) {
        val chip = ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsIcon, true).root
        chip.text = icon
        chip.isCheckable = false
        chip.setOnClickListener { binding.etIcon.setText(icon) }
    }

    private fun save() {
        val categories = viewModel.categories.value
        val kind = if (binding.toggleKind.checkedButtonId == R.id.btnIncome) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }
        val category = Category(
            id = categoryId.orEmpty(),
            name = binding.etName.text.toString().trim(),
            icon = binding.etIcon.text.toString().trim(),
            kind = current()?.kind ?: kind,
            profileType = viewModel.profileType.value
        )
        when (categories.problemWith(category)) {
            CategoryProblem.NO_NAME ->
                binding.tilName.error = getString(R.string.error_category_name_empty)
            CategoryProblem.NAME_USED ->
                binding.tilName.error = getString(R.string.error_category_name_used)
            CategoryProblem.BAD_ICON ->
                binding.tilIcon.error = getString(R.string.error_category_icon)
            null -> {
                viewModel.save(category)
                dismiss()
            }
        }
    }

    private fun confirmDelete(category: Category) {
        if (!viewModel.categories.value.canDelete(category)) {
            binding.tilName.error = getString(R.string.error_last_category)
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete_category_title, category.name))
            .setMessage(R.string.delete_category_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.delete(category)
                dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "category_form"
        private const val ARG_ID = "category_id"

        /** Pilihan cepat, karena tidak semua keyboard punya emoji. */
        private val ICONS = listOf(
            "🍜", "☕", "🛵", "⛽", "🏠", "📚", "📱", "🎬", "🎮", "🛒",
            "👕", "💊", "🎁", "💡", "✈️", "🐱", "💼", "🎓", "👛", "💰"
        )

        /** Isi [categoryId] untuk mengubah kategori yang sudah ada. */
        fun show(fragmentManager: FragmentManager, categoryId: String? = null) {
            CategoryFormSheet().apply {
                arguments = Bundle().apply { putString(ARG_ID, categoryId) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
