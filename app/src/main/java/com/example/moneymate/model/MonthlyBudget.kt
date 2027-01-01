package com.example.moneymate.model

/** Batas pengeluaran untuk setiap bulan. */
data class MonthlyBudget(val amount: Long) {

    /** Negatif jika anggarannya sudah terlewati. */
    fun remaining(expense: Long): Long = amount - expense

    fun isOver(expense: Long): Boolean = expense > amount

    /** Dibulatkan ke bawah, jadi 100 berarti anggarannya benar-benar habis. */
    fun usedPercent(expense: Long): Int = (expense * 100 / amount).toInt()
}
