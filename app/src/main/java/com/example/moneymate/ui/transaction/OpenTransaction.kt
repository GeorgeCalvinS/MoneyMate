package com.example.moneymate.ui.transaction

import androidx.fragment.app.Fragment
import com.example.moneymate.model.Transaction
import com.example.moneymate.ui.splitbill.BillDetailActivity

/** Transaksi dari split bill mengikuti isi tagihannya, jadi hanya bisa diubah dari sana. */
fun Fragment.openTransaction(transaction: Transaction) {
    if (transaction.billId != null) {
        BillDetailActivity.start(requireContext(), transaction.billId)
    } else {
        TransactionFormSheet.show(parentFragmentManager, transaction.id)
    }
}
