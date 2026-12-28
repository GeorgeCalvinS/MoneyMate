package com.example.moneymate.ui.splitbill

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.moneymate.R
import com.example.moneymate.databinding.ActivityBillDetailBinding
import com.example.moneymate.databinding.ItemBillMenuBinding
import com.example.moneymate.databinding.ItemBillPersonBinding
import com.example.moneymate.databinding.ItemBillShareBinding
import com.example.moneymate.databinding.ItemCategoryChipBinding
import com.example.moneymate.model.BillPerson
import com.example.moneymate.model.SplitBill
import com.example.moneymate.ui.lock.LockedScreen
import com.example.moneymate.util.Dates
import com.example.moneymate.util.Money
import com.example.moneymate.util.enableLightEdgeToEdge
import com.example.moneymate.util.padForStatusBar
import com.example.moneymate.util.padForSystemBars
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Isi satu split bill. Hanya pembuatnya yang bisa mengubah dan menandai siapa yang lunas. */
class BillDetailActivity : AppCompatActivity(), LockedScreen {

    private lateinit var binding: ActivityBillDetailBinding
    private val viewModel: BillDetailViewModel by viewModels()

    /** Pengguna sedang memilih ulang namanya. */
    private var isChoosingAgain = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLightEdgeToEdge()
        binding = ActivityBillDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.padForSystemBars(includeTop = false)
        binding.toolbar.padForStatusBar()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnInvite.setOnClickListener { InviteSheet.show(supportFragmentManager) }
        binding.btnEdit.setOnClickListener { edit() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
        binding.btnChangeMe.setOnClickListener {
            isChoosingAgain = true
            viewModel.state.value?.let(::render)
        }
        binding.btnRemoveMine.setOnClickListener {
            viewModel.deleteMyTransactions()
            finish()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.filterNotNull().collect(::render)
            }
        }
    }

    private fun render(state: BillDetailState) {
        val bill = state.bill
        binding.scrollBill.isVisible = bill != null
        binding.cardGone.isVisible = bill == null
        binding.btnRemoveMine.isVisible = state.transactionIds.isNotEmpty()
        if (bill == null) return

        binding.tvScreenTitle.text = bill.shop
        binding.tvBillTotal.text = Money.format(bill.total)
        binding.tvBillInfo.text = getString(
            R.string.date_and_payer, Dates.shortDayLabel(bill.date), bill.payer?.name.orEmpty()
        )
        binding.tvMyStatus.text = statusFor(bill, state.personId)
        binding.tvPaidHint.isVisible = state.isOwner

        binding.mates.show(bill.people)

        renderChoices(state, bill)
        renderPeople(state, bill)
        renderItems(bill)

        binding.btnEdit.isVisible = state.isOwner
        binding.btnDelete.isVisible = state.isOwner
        binding.btnChangeMe.isVisible =
            !state.isOwner && state.personId != null && !isChoosingAgain
    }

    private fun renderChoices(state: BillDetailState, bill: SplitBill) {
        val mustChoose = !state.isOwner && (state.personId == null || isChoosingAgain)
        binding.cardWhoAmI.isVisible = mustChoose
        binding.chipsMe.removeAllViews()
        if (!mustChoose) return
        bill.people.filter { it.id != BillPerson.OWNER_ID }.forEach { person ->
            val chip = ItemCategoryChipBinding.inflate(layoutInflater, binding.chipsMe, false).root
            chip.text = person.name
            chip.isCheckable = false
            chip.setOnClickListener {
                isChoosingAgain = false
                viewModel.chooseMe(person.id)
            }
            binding.chipsMe.addView(chip)
        }
    }

    private fun renderPeople(state: BillDetailState, bill: SplitBill) {
        binding.listPeople.removeAllViews()
        bill.people.forEach { person ->
            val row = ItemBillPersonBinding.inflate(layoutInflater, binding.listPeople, true)
            val order = bill.items.filter { (it.portions[person.id] ?: 0) > 0 }
                .joinToString(", ") { it.name }
            row.mate.show(bill.people, only = person)
            row.tvName.text = displayName(person, state.personId)
            row.tvOrder.text = order
            row.tvOrder.isVisible = order.isNotEmpty()
            row.tvShare.text = Money.format(person.share)

            val canMark = state.isOwner && bill.owes(person)
            val isSettled = bill.isSettled(person)
            row.cbPaid.isVisible = canMark
            row.cbPaid.isChecked = isSettled
            // Barisnya baru dibuat, jadi centangnya tidak perlu dianimasikan lagi.
            row.cbPaid.jumpDrawablesToCurrentState()
            row.cbPaid.setOnClickListener { viewModel.setPaid(person.id, row.cbPaid.isChecked) }
            row.tvPaidStatus.isVisible = !canMark
            row.tvPaidStatus.setText(
                when {
                    person.id == bill.payerId -> R.string.paid_the_bill
                    isSettled -> R.string.paid
                    else -> R.string.not_paid
                }
            )
            row.tvPaidStatus.setTextColor(
                ContextCompat.getColor(
                    this, if (isSettled) R.color.income_text else R.color.expense_text
                )
            )
        }
    }

    private fun renderItems(bill: SplitBill) {
        binding.cardItems.isVisible = bill.items.isNotEmpty()
        binding.listItems.removeAllViews()
        bill.items.forEach {
            val row = ItemBillMenuBinding.inflate(layoutInflater, binding.listItems, true)
            row.root.background = null
            row.show(it, bill.people)
        }
        listOf(
            R.string.bill_subtotal to bill.subtotal,
            R.string.discount to -bill.discount,
            R.string.service to bill.service,
            R.string.tax to bill.tax,
            R.string.bill_total to bill.total
        ).filter { (_, amount) -> amount != 0L }.forEach { (label, amount) ->
            val row = ItemBillShareBinding.inflate(layoutInflater, binding.listItems, true)
            row.tvName.setText(label)
            row.tvShare.text = Money.format(amount)
        }
    }

    private fun edit() {
        val bill = viewModel.state.value?.bill ?: return
        if (bill.hasPayments) {
            Snackbar.make(binding.root, R.string.cannot_edit_paid_bill, Snackbar.LENGTH_LONG).show()
        } else {
            BillFormActivity.start(this, bill)
        }
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_bill_title)
            .setMessage(R.string.delete_bill_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteBill()
                finish()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        fun start(context: Context, billId: String) {
            context.startActivity(
                Intent(context, BillDetailActivity::class.java)
                    .putExtra(BillDetailViewModel.KEY_BILL_ID, billId)
            )
        }
    }
}
