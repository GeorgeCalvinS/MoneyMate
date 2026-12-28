package com.example.moneymate.ui.splitbill

import android.content.Context
import com.example.moneymate.R
import com.example.moneymate.databinding.ItemBillMenuBinding
import com.example.moneymate.model.BillItem
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.util.Money

/** Menandai nama pengguna sendiri, misalnya "Budi (Anda)". */
fun Context.displayName(person: BillPerson, myPersonId: String?): String =
    if (person.id == myPersonId) getString(R.string.person_you, person.name) else person.name

/** Nama dan harga saja, tanpa siapa yang memakannya. */
fun ItemBillMenuBinding.showPrice(item: BillItem) {
    tvItemName.text = item.name
    tvItemTotal.text = if (item.quantity == 1) {
        Money.format(item.price)
    } else {
        root.context.getString(
            R.string.item_price_and_quantity, item.quantity, Money.format(item.price)
        )
    }
}

fun ItemBillMenuBinding.show(item: BillItem, people: List<BillPerson>) {
    val context = root.context
    showPrice(item)
    tvItemEaters.text = people
        .mapNotNull { person ->
            when (val count = item.portions[person.id] ?: 0) {
                0 -> null
                1 -> person.name
                else -> context.getString(R.string.person_and_portions, person.name, count)
            }
        }
        .joinToString(", ")
        .ifEmpty { context.getString(R.string.nobody_chosen) }
}

/** Ringkasan utang dari sudut pandang [personId]. */
fun Context.statusFor(bill: SplitBill, personId: String?): String {
    val me = personId?.let(bill::find) ?: return getString(R.string.status_choose_name)
    return when {
        me.id == bill.payerId && bill.unsettledPeople.isEmpty() ->
            getString(R.string.status_all_paid)
        me.id == bill.payerId -> getString(
            R.string.status_waiting, Money.format(bill.unsettledPeople.sumOf { it.share })
        )
        bill.isSettled(me) -> getString(R.string.status_you_paid)
        else -> getString(
            R.string.status_you_owe, Money.format(me.share), bill.payer?.name.orEmpty()
        )
    }
}
