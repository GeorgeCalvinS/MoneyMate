package com.example.moneymate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {

    @Test
    fun readsAllFields() {
        val profile = UserProfile.fromMap(
            "uid1",
            mapOf(
                "name" to "Ana",
                "email" to "ana@kampus.ac.id",
                "profileType" to "mahasiswa",
                "role" to "vip",
                "status" to "active"
            )
        )

        assertEquals("Ana", profile.name)
        assertEquals(ProfileType.STUDENT, profile.profileType)
        assertEquals(UserRole.VIP, profile.role)
        assertFalse(profile.isBlocked)
    }

    @Test
    fun rupiahIsTheCurrencyUntilAnotherIsChosen() {
        fun currencyOf(value: Any?) = UserProfile.fromMap("uid1", mapOf("currency" to value)).currency

        assertEquals(HomeCurrency.RUPIAH, currencyOf(null))
        assertEquals(HomeCurrency.RUPIAH, currencyOf(mapOf("code" to "XYZ", "rupiahPerUnit" to 5)))
        assertEquals(
            HomeCurrency(Currency.USD, 16_000.0),
            currencyOf(mapOf("code" to "USD", "rupiahPerUnit" to 16_000L))
        )
    }

    @Test
    fun unknownRoleNeverGetsExtraAccess() {
        val profile = UserProfile.fromMap("uid1", mapOf("role" to "superadmin", "status" to "active"))

        assertEquals(UserRole.USER, profile.role)
    }

    @Test
    fun blockedOrMissingStatusIsBlocked() {
        assertTrue(UserProfile.fromMap("uid1", mapOf("status" to "blocked")).isBlocked)
        assertTrue(UserProfile.fromMap("uid1", emptyMap()).isBlocked)
    }
}
