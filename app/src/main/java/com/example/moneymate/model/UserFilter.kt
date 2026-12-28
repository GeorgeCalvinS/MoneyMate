package com.example.moneymate.model

enum class UserGroup { ALL, VIP, BLOCKED }

/** Pencarian di halaman Kelola Pengguna. */
data class UserFilter(val query: String = "", val group: UserGroup = UserGroup.ALL)

/** Diurutkan menurut nama. */
fun List<UserProfile>.matching(filter: UserFilter): List<UserProfile> {
    val query = filter.query.trim()
    return filter { user ->
        val isInGroup = when (filter.group) {
            UserGroup.ALL -> true
            UserGroup.VIP -> user.role == UserRole.VIP
            UserGroup.BLOCKED -> user.isBlocked
        }
        isInGroup && (user.name.contains(query, ignoreCase = true) ||
            user.email.contains(query, ignoreCase = true))
    }.sortedBy { it.name.lowercase() }
}

/** Angka di dashboard admin. */
data class UserStats(
    val total: Int,
    val vip: Int,
    val blocked: Int,
    val students: Int,
    val general: Int
)

fun List<UserProfile>.stats(): UserStats {
    val students = count { it.profileType == ProfileType.STUDENT }
    return UserStats(
        total = size,
        vip = count { it.role == UserRole.VIP },
        blocked = count { it.isBlocked },
        students = students,
        general = size - students
    )
}
