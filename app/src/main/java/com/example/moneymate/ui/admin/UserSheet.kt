package com.example.moneymate.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.SheetUserBinding
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.ui.common.showOnce
import com.example.moneymate.util.labelRes
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Memberi VIP atau memblokir satu akun. */
class UserSheet : BottomSheetDialogFragment() {

    private var _binding: SheetUserBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ManageUsersViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetUserBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val uid = requireArguments().getString(ARG_UID)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.users.filterNotNull().collect { users ->
                    val user = users.firstOrNull { it.uid == uid }
                    if (user == null) dismiss() else render(user)
                }
            }
        }
    }

    private fun render(user: UserProfile) {
        binding.tvUserName.text = user.name
        binding.tvUserEmail.text = user.email
        binding.tvUserType.text = getString(
            R.string.profile_role_and_type,
            getString(user.role.labelRes),
            getString(user.profileType.labelRes)
        )
        // Sesama admin, termasuk diri sendiri, hanya bisa diubah lewat Firebase console.
        // Dengan begitu selalu ada admin yang bisa masuk.
        val isAdmin = user.role == UserRole.ADMIN
        binding.groupActions.isVisible = !isAdmin
        binding.tvAdminLocked.isVisible = isAdmin

        binding.switchVip.isChecked = user.role == UserRole.VIP
        binding.switchBlocked.isChecked = user.isBlocked
        binding.switchVip.setOnClickListener {
            viewModel.setVip(user, binding.switchVip.isChecked)
        }
        binding.switchBlocked.setOnClickListener {
            if (binding.switchBlocked.isChecked) {
                confirmBlock(user)
            } else {
                viewModel.setBlocked(user, false)
            }
        }
    }

    private fun confirmBlock(user: UserProfile) {
        // Belum diblokir sampai admin menyetujuinya.
        binding.switchBlocked.isChecked = false
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.block_user_title, user.name))
            .setMessage(R.string.block_user_message)
            .setPositiveButton(R.string.block) { _, _ -> viewModel.setBlocked(user, true) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "user"
        private const val ARG_UID = "uid"

        fun show(fragmentManager: FragmentManager, uid: String) {
            UserSheet().apply {
                arguments = Bundle().apply { putString(ARG_UID, uid) }
            }.showOnce(fragmentManager, TAG)
        }
    }
}
