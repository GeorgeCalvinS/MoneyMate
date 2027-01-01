package com.example.moneymate.ui.recurring

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemRecurringBillBinding
import com.example.moneymate.model.BillCycle
import com.example.moneymate.model.Category
import com.example.moneymate.model.HomeCurrency
import com.example.moneymate.model.RecurringBill
import com.example.moneymate.ui.common.showIcon
import com.example.moneymate.util.Dates
import java.util.Date

/** Semua yang tampil di satu baris, jadi barisnya ikut berubah saat harinya berganti. */
data class RecurringBillRow(
    val bill: RecurringBill, val category: Category, val currency: HomeCurrency, val today: Date
)

class RecurringBillAdapter(
    private val onEdit: (RecurringBill) -> Unit,
    private val onPay: (RecurringBill) -> Unit
) : ListAdapter<RecurringBillRow, RecurringBillAdapter.BillHolder>(Differ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BillHolder = BillHolder(
        ItemRecurringBillBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: BillHolder, position: Int) =
        holder.bind(getItem(position))

    inner class BillHolder(
        private val binding: ItemRecurringBillBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: RecurringBillRow) {
            val context = itemView.context
            val bill = row.bill
            binding.tvIcon.showIcon(row.category)
            binding.tvName.text = bill.name
            binding.tvAmount.text = row.currency.format(bill.amount)
            binding.tvDue.text = context.getString(
                when (bill.cycle) {
                    BillCycle.MONTHLY -> R.string.recurring_row_monthly
                    BillCycle.YEARLY -> R.string.recurring_row_yearly
                },
                context.dueLabel(bill, row.today)
            )
            binding.tvDue.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (bill.isOverdue(row.today)) R.color.danger_text else R.color.text_secondary
                )
            )
            binding.btnPay.setOnClickListener { onPay(bill) }
            itemView.setOnClickListener { onEdit(bill) }
        }
    }

    private object Differ : DiffUtil.ItemCallback<RecurringBillRow>() {
        override fun areItemsTheSame(old: RecurringBillRow, new: RecurringBillRow) =
            old.bill.id == new.bill.id

        override fun areContentsTheSame(old: RecurringBillRow, new: RecurringBillRow) = old == new
    }
}

private const val DAYS_WITHOUT_YEAR = 300

/** Contoh: hari ini, besok, lewat 3 hari, atau 5 Feb. Yang masih lama juga ditulis tahunnya. */
fun Context.dueLabel(bill: RecurringBill, today: Date): String {
    val daysLeft = bill.daysLeft(today)
    return when {
        daysLeft < 0 -> getString(R.string.recurring_due_overdue, -daysLeft)
        daysLeft == 0 -> getString(R.string.recurring_due_today)
        daysLeft == 1 -> getString(R.string.recurring_due_tomorrow)
        daysLeft < DAYS_WITHOUT_YEAR -> Dates.dayAndMonthLabel(bill.dueDate)
        else -> Dates.shortDayLabel(bill.dueDate)
    }
}
