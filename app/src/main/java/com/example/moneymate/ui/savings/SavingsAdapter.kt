package com.example.moneymate.ui.savings

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemSavingsGoalBinding
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.SavingsGoal
import com.example.moneymate.util.Dates
import java.util.Date

class SavingsAdapter(
    private val onEdit: (SavingsGoal) -> Unit,
    private val onChangeMoney: (SavingsGoal) -> Unit
) : ListAdapter<SavingsGoal, SavingsAdapter.GoalHolder>(Differ) {

    /** Mata uang utama untuk menampilkan nominalnya. */
    var currency: HomeCurrency = HomeCurrency.RUPIAH
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalHolder = GoalHolder(
        ItemSavingsGoalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: GoalHolder, position: Int) =
        holder.bind(getItem(position))

    inner class GoalHolder(
        private val binding: ItemSavingsGoalBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(goal: SavingsGoal) {
            val context = itemView.context
            binding.tvGoalName.text = goal.name
            binding.archGoal.show(goal.percent)
            binding.tvGoalAmount.text = context.getString(
                R.string.saved_of_target, currency.format(goal.saved), currency.format(goal.target)
            )

            val status = statusOf(goal)
            binding.tvGoalStatus.text = status
            binding.tvGoalStatus.isVisible = status != null

            binding.btnChangeMoney.setOnClickListener { onChangeMoney(goal) }
            itemView.setOnClickListener { onEdit(goal) }
        }

        private fun statusOf(goal: SavingsGoal): String? {
            val context = itemView.context
            val today = Date()
            val dueDate = goal.dueDate?.let(Dates::shortDayLabel)
            val perMonth = goal.neededPerMonth(today)
            return when {
                goal.isReached -> context.getString(R.string.goal_reached)
                dueDate == null -> null
                perMonth == null -> context.getString(R.string.goal_overdue, dueDate)
                else -> context.getString(
                    R.string.goal_plan, dueDate, currency.format(perMonth)
                )
            }
        }
    }

    private object Differ : DiffUtil.ItemCallback<SavingsGoal>() {
        override fun areItemsTheSame(old: SavingsGoal, new: SavingsGoal) = old.id == new.id
        override fun areContentsTheSame(old: SavingsGoal, new: SavingsGoal) = old == new
    }
}
