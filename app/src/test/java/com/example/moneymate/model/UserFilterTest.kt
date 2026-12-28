package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserFilterTest {

    private fun user(
        name: String,
        role: UserRole = UserRole.USER,
        type: ProfileType = ProfileType.STUDENT,
        isBlocked: Boolean = false
    ) = UserProfile(name, name, "$name@contoh.com".lowercase(), type, role, isBlocked)

    private val users = listOf(
        user("citra", role = UserRole.VIP),
        user("Budi", isBlocked = true, type = ProfileType.GENERAL),
        user("Ana", role = UserRole.ADMIN),
        user("Dedi", role = UserRole.VIP, isBlocked = true)
    )

    private fun names(filter: UserFilter) = users.matching(filter).map { it.name }

    @Test
    fun everyoneIsSortedByName() {
        assertEquals(listOf("Ana", "Budi", "citra", "Dedi"), names(UserFilter()))
    }

    @Test
    fun searchReadsNameAndEmail() {
        assertEquals(listOf("Budi"), names(UserFilter(" BUD ")))
        assertEquals(listOf("citra"), names(UserFilter("citra@contoh")))
        assertEquals(emptyList<String>(), names(UserFilter("zaki")))
    }

    @Test
    fun groupAndSearchWorkTogether() {
        assertEquals(listOf("citra", "Dedi"), names(UserFilter(group = UserGroup.VIP)))
        assertEquals(listOf("Budi", "Dedi"), names(UserFilter(group = UserGroup.BLOCKED)))
        assertEquals(listOf("Dedi"), names(UserFilter("ded", UserGroup.BLOCKED)))
    }

    @Test
    fun statsCountEveryAccount() {
        assertEquals(UserStats(total = 4, vip = 2, blocked = 2, students = 3, general = 1), users.stats())
    }
}
