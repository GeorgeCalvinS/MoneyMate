package com.example.moneymate.model

import com.example.moneymate.util.Money
import java.math.BigInteger

const val SERVICE_PERCENT = 5
const val TAX_PERCENT = 10

enum class BillProblem {
    NO_NAME,
    TOO_FEW_PEOPLE,
    NO_ITEMS,
    ITEM_WITHOUT_PERSON,
    DISCOUNT_TOO_BIG,
    NO_TOTAL,
    TOTAL_TOO_BIG
}

/**
 * Menghitung total dan bagian setiap orang. Jumlah semua bagian selalu sama dengan total.
 *
 * Diskon, service, dan pajak dibagi menurut perbandingan pesanan setiap orang. Seperti di
 * kebanyakan struk restoran, pajak dihitung setelah service ditambahkan.
 */
fun SplitBill.calculated(): SplitBill = when (method) {
    SplitMethod.EQUAL -> withShares(people.map { BigInteger.ONE })
    SplitMethod.CUSTOM -> copy(total = people.sumOf { it.share })
    SplitMethod.ITEMS -> {
        val afterDiscount = (subtotal - discount).coerceAtLeast(0)
        val service = if (isServiceAuto) percentOf(afterDiscount, SERVICE_PERCENT) else service
        val tax = if (isTaxAuto) percentOf(afterDiscount + service, TAX_PERCENT) else tax
        copy(service = service, tax = tax, total = afterDiscount + service + tax)
            .withShares(orderedAmounts())
    }
}

/** Null jika tagihan boleh disimpan. */
fun SplitBill.problem(): BillProblem? {
    val hasItems = method == SplitMethod.ITEMS
    return when {
        shop.isBlank() -> BillProblem.NO_NAME
        people.size < 2 -> BillProblem.TOO_FEW_PEOPLE
        hasItems && items.isEmpty() -> BillProblem.NO_ITEMS
        hasItems && items.any { !it.isAssigned } -> BillProblem.ITEM_WITHOUT_PERSON
        hasItems && discount > subtotal -> BillProblem.DISCOUNT_TOO_BIG
        total <= 0 -> BillProblem.NO_TOTAL
        total > Money.MAX -> BillProblem.TOTAL_TOO_BIG
        else -> null
    }
}

/**
 * Membagi [total] menurut [weights] dalam Rupiah utuh. Sisa pembulatan diberikan satu per satu
 * kepada pecahan terbesar, misalnya 10.000 untuk bertiga menjadi 3.334, 3.333, dan 3.333.
 */
internal fun divide(total: Long, weights: List<BigInteger>): List<Long> {
    val weightSum = weights.sumOf { it }
    if (weightSum.signum() == 0) return weights.map { 0 }

    val parts = weights.map { (it * total.toBigInteger()).divideAndRemainder(weightSum) }
    val shares = parts.map { (whole, _) -> whole.toLong() }.toMutableList()
    val leftover = (total - shares.sum()).toInt()
    parts.indices
        .sortedByDescending { parts[it][1] }
        .take(leftover)
        .forEach { shares[it]++ }
    return shares
}

private fun SplitBill.withShares(weights: List<BigInteger>): SplitBill {
    val shares = divide(total, weights)
    return copy(people = people.mapIndexed { index, person -> person.copy(share = shares[index]) })
}

/**
 * Harga pesanan setiap orang, dikali penyebut yang sama agar tetap berupa bilangan bulat.
 * Dengan begitu tidak ada pembulatan sebelum hasil akhir.
 */
private fun SplitBill.orderedAmounts(): List<BigInteger> {
    val assigned = items.filter { it.isAssigned }
    val denominator = assigned.fold(BigInteger.ONE) { result, item ->
        val portions = item.portionCount()
        result / result.gcd(portions) * portions
    }
    return people.map { person ->
        assigned.sumOf { item ->
            val portions = (item.portions[person.id] ?: 0).toBigInteger()
            item.total.toBigInteger() * portions * (denominator / item.portionCount())
        }
    }
}

private fun BillItem.portionCount(): BigInteger = portions.values.sum().toBigInteger()

/** Dibulatkan ke Rupiah terdekat. */
private fun percentOf(amount: Long, percent: Int): Long = (amount * percent + 50) / 100
