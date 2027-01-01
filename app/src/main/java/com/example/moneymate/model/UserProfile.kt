package com.example.moneymate.model

import com.google.firebase.Timestamp

enum class UserRole(val key: String) {
    USER("user"),
    VIP("vip"),
    ADMIN("admin");

    companion object {
        fun fromKey(key: String?): UserRole = entries.firstOrNull { it.key == key } ?: USER
    }
}

enum class ProfileType(val key: String) {
    GENERAL("umum"),
    STUDENT("mahasiswa");

    companion object {
        fun fromKey(key: String?): ProfileType = entries.firstOrNull { it.key == key } ?: GENERAL
    }
}

data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val profileType: ProfileType,
    val role: UserRole,
    val isBlocked: Boolean,
    val balanceGoal: BalanceGoal? = null,
    val currency: HomeCurrency = HomeCurrency.RUPIAH,
    val budget: MonthlyBudget? = null
) {
    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_BLOCKED = "blocked"
        const val FIELD_BALANCE_GOAL = "balanceGoal"
        const val FIELD_CURRENCY = "currency"
        const val FIELD_BUDGET = "monthlyBudget"

        /** Status selain "active" dianggap diblokir, sama seperti di firestore.rules. */
        fun fromMap(uid: String, data: Map<String, Any?>): UserProfile = UserProfile(
            uid = uid,
            name = data["name"] as? String ?: "",
            email = data["email"] as? String ?: "",
            profileType = ProfileType.fromKey(data["profileType"] as? String),
            role = UserRole.fromKey(data["role"] as? String),
            isBlocked = data["status"] != STATUS_ACTIVE,
            balanceGoal = (data[FIELD_BALANCE_GOAL] as? Map<*, *>)?.let(::balanceGoalFrom),
            currency = (data[FIELD_CURRENCY] as? Map<*, *>)?.let(::currencyFrom)
                ?: HomeCurrency.RUPIAH,
            budget = (data[FIELD_BUDGET] as? Long)?.takeIf { it > 0 }?.let(::MonthlyBudget)
        )

        private fun currencyFrom(data: Map<*, *>): HomeCurrency? {
            return HomeCurrency(
                currency = Currency.fromCode(data["code"] as? String) ?: return null,
                rupiahPerUnit = (data["rupiahPerUnit"] as? Number)?.toDouble()
                    ?.takeIf { it > 0 } ?: return null
            )
        }

        /** Null jika datanya tidak lengkap. */
        private fun balanceGoalFrom(data: Map<*, *>): BalanceGoal? {
            return BalanceGoal(
                amount = (data["amount"] as? Long)?.takeIf { it > 0 } ?: return null,
                dueDate = (data["dueDate"] as? Timestamp)?.toDate() ?: return null
            )
        }
    }
}
