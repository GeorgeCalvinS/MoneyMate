package com.example.moneymate.model

/**
 * Catatan keuangan pribadi [personId] untuk tagihan ini.
 *
 * Membayar dulu untuk teman bukan belanja, dan uang yang dikembalikan bukan pemasukan. Karena
 * itu hanya bagian sendiri yang masuk ke spendAmount. Id-nya tetap, jadi mencatat ulang tagihan
 * yang sama tidak membuat transaksi ganda.
 */
fun SplitBill.transactionsFor(personId: String): List<Transaction> {
    val person = find(personId) ?: return emptyList()
    val isPayer = personId == payerId
    val expense = Transaction(
        id = "bill_$id",
        type = TransactionType.EXPENSE,
        amount = if (isPayer) total else 0,
        spendAmount = person.share,
        categoryId = categoryId,
        date = date,
        shop = shop,
        billId = id,
        billPersonId = personId
    )
    val settlements = if (isPayer) {
        people.filter(::owes).mapNotNull { settlement(it, MoneyDirection.IN, it.name, personId) }
    } else {
        listOfNotNull(
            settlement(person, MoneyDirection.OUT, payer?.name.orEmpty(), personId)
                .takeIf { owes(person) }
        )
    }
    return listOf(expense) + settlements
}

private fun SplitBill.settlement(
    debtor: BillPerson,
    direction: MoneyDirection,
    otherName: String,
    personId: String
): Transaction? = debtor.paidAt?.let { paidAt ->
    Transaction(
        id = "bill_${id}_${debtor.id}",
        type = TransactionType.SETTLEMENT,
        amount = debtor.share,
        direction = direction,
        categoryId = "",
        date = paidAt,
        note = otherName,
        shop = shop,
        billId = id,
        billPersonId = personId
    )
}

data class LedgerChanges(val toSave: List<Transaction>, val toDelete: List<String>)

/** Orang yang dipilih akun [uid] sebagai dirinya, atau null jika ia belum memilih. */
fun SplitBill.personIdOf(uid: String, transactions: List<Transaction>): String? =
    if (ownerId == uid) {
        BillPerson.OWNER_ID
    } else {
        transactions.firstOrNull { it.billId == id && it.billPersonId != null }?.billPersonId
    }

/** Yang perlu diubah agar [transactions] milik akun [uid] sesuai dengan isi tagihan. */
fun SplitBill.ledgerChanges(uid: String, transactions: List<Transaction>): LedgerChanges {
    val personId = personIdOf(uid, transactions) ?: return LedgerChanges(emptyList(), emptyList())
    val expected = transactionsFor(personId)
    val current = transactions.filter { it.billId == id }
    return LedgerChanges(
        toSave = expected - current.toSet(),
        toDelete = current.map { it.id } - expected.map { it.id }.toSet()
    )
}
