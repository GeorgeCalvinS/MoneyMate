package com.example.moneymate.ui.splitbill

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemSplitBillBinding
import com.example.moneymate.model.SplitBill
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money

class SplitBillAdapter(
    private val onClick: (SplitBill) -> Unit
) : ListAdapter<BillRow, SplitBillAdapter.BillHolder>(Differ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BillHolder = BillHolder(
        ItemSplitBillBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: BillHolder, position: Int) =
        holder.bind(getItem(position))

    inner class BillHolder(
        private val binding: ItemSplitBillBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: BillRow) {
            val context = itemView.context
            val bill = row.bill
            binding.tvBillName.text = bill.shop
            binding.tvBillTotal.text = Money.format(bill.total)
            binding.tvBillInfo.text = context.getString(
                R.string.date_and_people, Dates.shortDayLabel(bill.date), bill.people.size
            )
            binding.mates.show(bill.people)
            binding.tvBillStatus.text = context.statusFor(bill, row.personId)
            itemView.setOnClickListener { onClick(bill) }
        }
    }

    private object Differ : DiffUtil.ItemCallback<BillRow>() {
        override fun areItemsTheSame(old: BillRow, new: BillRow) = old.bill.id == new.bill.id
        override fun areContentsTheSame(old: BillRow, new: BillRow) = old == new
    }
}
