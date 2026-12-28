package com.example.moneymate.ui.transaction

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemDayHeaderBinding
import com.example.moneymate.databinding.ItemTransactionBinding
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import java.util.Date

class TransactionAdapter(
    private val onClick: (Transaction) -> Unit
) : ListAdapter<TransactionListItem, RecyclerView.ViewHolder>(Differ) {

    override fun getItemViewType(position: Int): Int {
        val item: TransactionListItem = getItem(position)
        return when (item) {
            is TransactionListItem.DayHeader -> TYPE_HEADER
            is TransactionListItem.Row -> TYPE_ROW
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemDayHeaderBinding.inflate(inflater, parent, false))
        } else {
            RowHolder(ItemTransactionBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item: TransactionListItem = getItem(position)
        when (item) {
            is TransactionListItem.DayHeader -> (holder as HeaderHolder).bind(item.date)
            is TransactionListItem.Row -> (holder as RowHolder).bind(item)
        }
    }

    private class HeaderHolder(
        private val binding: ItemDayHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(date: Date) {
            val now = Date()
            binding.tvDay.text = when {
                Dates.isSameDay(date, now) -> itemView.context.getString(R.string.today)
                Dates.isSameDay(date, Dates.dayBefore(now)) ->
                    itemView.context.getString(R.string.yesterday)
                else -> Dates.fullDayLabel(date)
            }
        }
    }

    private inner class RowHolder(
        private val binding: ItemTransactionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransactionListItem.Row) {
            val transaction = item.transaction
            val details = listOfNotNull(
                Dates.shortDayLabel(transaction.date).takeIf { item.showDate },
                transaction.shop.ifEmpty { null },
                transaction.note.ifEmpty { null },
                ownShare(transaction)
            ).joinToString(" · ")

            binding.tvIcon.text = item.category.icon
            binding.tvCategory.text = item.category.name
            binding.tvDetails.text = details
            binding.tvDetails.isVisible = details.isNotEmpty()
            binding.tvAmount.text = Money.formatSigned(transaction.balanceChange)
            binding.tvAmount.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    when {
                        transaction.balanceChange > 0 -> R.color.income_text
                        transaction.balanceChange < 0 -> R.color.expense_text
                        else -> R.color.text_secondary
                    }
                )
            )
            itemView.setOnClickListener { onClick(transaction) }
        }

        /** Untuk split bill, uang yang keluar berbeda dari yang dihitung sebagai pengeluaran. */
        private fun ownShare(transaction: Transaction): String? {
            val isShared = transaction.type == TransactionType.EXPENSE &&
                transaction.spendAmount != transaction.amount
            if (!isShared) return null
            return itemView.context.getString(
                R.string.your_share, Money.format(transaction.spendAmount)
            )
        }
    }

    private object Differ : DiffUtil.ItemCallback<TransactionListItem>() {

        override fun areItemsTheSame(old: TransactionListItem, new: TransactionListItem): Boolean =
            when (old) {
                is TransactionListItem.DayHeader ->
                    new is TransactionListItem.DayHeader && Dates.isSameDay(old.date, new.date)
                is TransactionListItem.Row ->
                    new is TransactionListItem.Row && old.transaction.id == new.transaction.id
            }

        override fun areContentsTheSame(
            old: TransactionListItem,
            new: TransactionListItem
        ): Boolean = old == new
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ROW = 1
    }
}
