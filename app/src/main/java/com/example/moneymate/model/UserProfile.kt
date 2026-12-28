package com.example.moneymate.model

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
    val isBlocked: Boolean
) {
    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_BLOCKED = "blocked"

        /** Status selain "active" dianggap diblokir, sama seperti di firestore.rules. */
        fun fromMap(uid: String, data: Map<String, Any?>): UserProfile = UserProfile(
            uid = uid,
            name = data["name"] as? String ?: "",
            email = data["email"] as? String ?: "",
            profileType = ProfileType.fromKey(data["profileType"] as? String),
            role = UserRole.fromKey(data["role"] as? String),
            isBlocked = data["status"] != STATUS_ACTIVE
        )
    }
}
