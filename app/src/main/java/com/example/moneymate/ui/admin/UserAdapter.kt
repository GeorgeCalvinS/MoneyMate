package com.example.moneymate.ui.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.databinding.ItemUserBinding
import com.example.moneymate.model.UserProfile
import com.example.moneymate.model.UserRole
import com.example.moneymate.util.labelRes

class UserAdapter(
    private val onClick: (UserProfile) -> Unit
) : ListAdapter<UserProfile, UserAdapter.UserHolder>(Differ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserHolder = UserHolder(
        ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: UserHolder, position: Int) =
        holder.bind(getItem(position))

    inner class UserHolder(
        private val binding: ItemUserBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(user: UserProfile) {
            binding.tvUserName.text = user.name
            binding.tvUserEmail.text = user.email
            binding.tvUserType.setText(user.profileType.labelRes)
            binding.tvUserRole.setText(user.role.labelRes)
            binding.tvUserRole.isVisible = user.role != UserRole.USER
            binding.tvUserBlocked.isVisible = user.isBlocked
            itemView.setOnClickListener { onClick(user) }
        }
    }

    private object Differ : DiffUtil.ItemCallback<UserProfile>() {
        override fun areItemsTheSame(old: UserProfile, new: UserProfile) = old.uid == new.uid
        override fun areContentsTheSame(old: UserProfile, new: UserProfile) = old == new
    }
}
