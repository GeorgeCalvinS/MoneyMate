package com.example.moneymate.model

/**
 * Kategori hanya untuk pemasukan atau pengeluaran. [icon] berupa satu emoji, dan [order] adalah
 * urutannya di daftar.
 */
data class Category(
    val id: String,
    val name: String,
    val icon: String,
    val kind: TransactionType,
    val profileType: ProfileType,
    val order: Int = 0
)

/** Kategori bawaan, dipakai selama admin belum mengatur kategori sendiri di Firestore. */
object DefaultCategories {

    /** Untuk transaksi yang kategorinya sudah dihapus. */
    val unknown = Category("", "Lainnya", "🏷️", TransactionType.EXPENSE, ProfileType.GENERAL)

    val settlement =
        Category("", "Bayar split bill", "🤝", TransactionType.SETTLEMENT, ProfileType.GENERAL)

    private val student = listOf(
        expense(ProfileType.STUDENT, "makan", "Makan", "🍜"),
        expense(ProfileType.STUDENT, "transportasi", "Transportasi", "🛵"),
        expense(ProfileType.STUDENT, "kos", "Kos", "🏠"),
        expense(ProfileType.STUDENT, "kuliah", "Kuliah", "📚"),
        expense(ProfileType.STUDENT, "pulsa_data", "Pulsa & Data", "📱"),
        expense(ProfileType.STUDENT, "hiburan", "Hiburan", "🎬"),
        expense(ProfileType.STUDENT, "belanja", "Belanja", "🛒"),
        expense(ProfileType.STUDENT, "lainnya", "Lainnya", "🏷️"),
        income(ProfileType.STUDENT, "uang_saku", "Uang Saku", "👛"),
        income(ProfileType.STUDENT, "beasiswa", "Beasiswa", "🎓"),
        income(ProfileType.STUDENT, "kerja_paruh_waktu", "Kerja Paruh Waktu", "💼"),
        income(ProfileType.STUDENT, "pemasukan_lain", "Lainnya", "💰")
    )

    private val general = listOf(
        expense(ProfileType.GENERAL, "makan", "Makan", "🍜"),
        expense(ProfileType.GENERAL, "transportasi", "Transportasi", "🛵"),
        expense(ProfileType.GENERAL, "rumah_tangga", "Rumah Tangga", "🏠"),
        expense(ProfileType.GENERAL, "tagihan", "Tagihan", "💡"),
        expense(ProfileType.GENERAL, "pulsa_data", "Pulsa & Data", "📱"),
        expense(ProfileType.GENERAL, "kesehatan", "Kesehatan", "💊"),
        expense(ProfileType.GENERAL, "belanja", "Belanja", "🛒"),
        expense(ProfileType.GENERAL, "hiburan", "Hiburan", "🎬"),
        expense(ProfileType.GENERAL, "lainnya", "Lainnya", "🏷️"),
        income(ProfileType.GENERAL, "gaji", "Gaji", "💼"),
        income(ProfileType.GENERAL, "bonus", "Bonus", "🎁"),
        income(ProfileType.GENERAL, "usaha", "Usaha", "🏪"),
        income(ProfileType.GENERAL, "pemasukan_lain", "Lainnya", "💰")
    )

    fun forProfile(profileType: ProfileType): List<Category> = when (profileType) {
        ProfileType.STUDENT -> student
        ProfileType.GENERAL -> general
    }

    fun find(id: String): Category? = (student + general).firstOrNull { it.id == id }

    private fun expense(profileType: ProfileType, key: String, name: String, icon: String) =
        Category("${profileType.key}_$key", name, icon, TransactionType.EXPENSE, profileType)

    private fun income(profileType: ProfileType, key: String, name: String, icon: String) =
        Category("${profileType.key}_$key", name, icon, TransactionType.INCOME, profileType)
}

/** Uang split bill yang dikembalikan tidak punya kategori sendiri. */
fun List<Category>.categoryOf(transaction: Transaction): Category =
    if (transaction.type == TransactionType.SETTLEMENT) {
        DefaultCategories.settlement
    } else {
        resolve(transaction.categoryId)
    }

/** Kategori belanja untuk barang yang dibeli dengan tabungan. Admin bisa saja menggantinya. */
fun List<Category>.forPurchases(): Category? {
    val expenses = filter { it.kind == TransactionType.EXPENSE }
    return expenses.firstOrNull { it.icon == "🛒" } ?: expenses.firstOrNull()
}

enum class CategoryProblem { NO_NAME, NAME_USED, BAD_ICON }

/** Null jika [category] boleh disimpan ke daftar ini. */
fun List<Category>.problemWith(category: Category): CategoryProblem? = when {
    category.name.isBlank() -> CategoryProblem.NO_NAME
    any {
        it.id != category.id && it.kind == category.kind &&
            it.name.equals(category.name, ignoreCase = true)
    } -> CategoryProblem.NAME_USED
    // Emoji tidak pernah berisi huruf, angka, atau spasi.
    category.icon.isEmpty() || category.icon.any { it.isLetterOrDigit() || it.isWhitespace() } ->
        CategoryProblem.BAD_ICON
    else -> null
}

/** Pengguna harus selalu punya pilihan, jadi kategori terakhir tidak boleh dihapus. */
fun List<Category>.canDelete(category: Category): Boolean =
    count { it.kind == category.kind } > 1

/** Kategori bawaan tetap dikenali walau admin sudah mengganti daftarnya. */
fun List<Category>.resolve(id: String): Category =
    firstOrNull { it.id == id } ?: DefaultCategories.find(id) ?: DefaultCategories.unknown
