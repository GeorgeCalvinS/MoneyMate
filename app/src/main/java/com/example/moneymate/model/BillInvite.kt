package com.example.moneymate.model

/** Undangan split bill berisi id tagihannya, baik sebagai QR maupun kode di dalam pesan. */
object BillInvite {

    private const val PREFIX = "moneymate://bill/"

    /** Bentuk id otomatis dari Firestore. */
    private val id = Regex("(?<![A-Za-z0-9])[A-Za-z0-9]{20}(?![A-Za-z0-9])")

    fun qrText(billId: String): String = PREFIX + billId

    /** Menerima isi QR, kodenya saja, atau seluruh pesan undangan yang ditempel. */
    fun billIdIn(text: String): String? = id.findAll(text).lastOrNull()?.value
}
