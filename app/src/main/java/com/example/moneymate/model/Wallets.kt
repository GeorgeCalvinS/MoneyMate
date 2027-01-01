package com.example.moneymate.model

/** [main] bisa dipakai sehari-hari, sedangkan [savings] disisihkan untuk target tabungan. */
data class Wallets(val main: Long, val savings: Long) {
    val total: Long
        get() = main + savings
}

/**
 * Saldo utama dihitung dari semua transaksi dikurangi uang di tabungan. Karena dihitung ulang
 * setiap kali, uang dari target yang dihapus otomatis kembali ke saldo utama.
 */
fun walletsOf(transactions: List<Transaction>, goals: List<SavingsGoal>): Wallets {
    val savings = goals.sumOf { it.saved }
    return Wallets(main = transactions.sumOf { it.balanceChange } - savings, savings = savings)
}
