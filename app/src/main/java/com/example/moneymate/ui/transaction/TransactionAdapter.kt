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
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.Transaction
import com.example.moneymate.model.TransactionType
import com.example.moneymate.ui.common.showIcon
import com.example.moneymate.util.Dates
import com.example.moneymate.util.dayLabel

class TransactionAdapter(
    private val onClick: (Transaction) -> Unit
) : ListAdapter<TransactionListItem, RecyclerView.ViewHolder>(Differ) {

    /** Mata uang utama untuk menampilkan nominalnya. */
    var currency: HomeCurrency = HomeCurrency.RUPIAH
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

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
            is TransactionListItem.DayHeader -> (holder as HeaderHolder).bind(item)
            is TransactionListItem.Row -> (holder as RowHolder).bind(item)
        }
    }

    private inner class HeaderHolder(
        private val binding: ItemDayHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransactionListItem.DayHeader) {
            binding.tvDay.text = itemView.context.dayLabel(item.date, Dates::fullDayLabel)
            binding.tvDayTotal.text = currency.formatSigned(item.total)
        }
    }

    private inner class RowHolder(
        private val binding: ItemTransactionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransactionListItem.Row) {
            val transaction = item.transaction
            // Yang paling jelas menjadi judul, dan sisanya ditulis di bawahnya.
            val names = listOf(transaction.shop, transaction.note, item.category.name)
                .filter(String::isNotEmpty)
            val date = if (item.showDate) {
                itemView.context.dayLabel(transaction.date, Dates::shortDayLabel)
            } else {
                null
            }
            val details = (names.drop(1).reversed() + listOfNotNull(date, ownShare(transaction)))
                .joinToString(" · ")

            binding.tvIcon.showIcon(item.category)
            binding.tvTitle.text = names.first()
            binding.tvDetails.text = details
            binding.tvDetails.isVisible = details.isNotEmpty()
            binding.tvAmount.text = currency.formatSigned(transaction)
            val original = currency.formatOriginal(transaction)
            binding.tvOriginal.text = original
            binding.tvOriginal.isVisible = original != null
            binding.tvAmount.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (transaction.balanceChange > 0) R.color.income_text else R.color.text_primary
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
                R.string.your_share, currency.format(transaction.spendAmount)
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
