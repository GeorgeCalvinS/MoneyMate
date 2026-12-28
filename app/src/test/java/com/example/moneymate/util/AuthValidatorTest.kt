package com.example.moneymate.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun acceptsNormalEmails() {
        assertTrue(AuthValidator.isValidEmail("ana@kampus.ac.id"))
        assertTrue(AuthValidator.isValidEmail("ana.b+uang@gmail.com"))
    }

    @Test
    fun rejectsBrokenEmails() {
        listOf("", "ana", "ana@", "@gmail.com", "ana@gmail", "ana@gmail.", "a na@gmail.com", "a@b@c.com")
            .forEach { assertFalse(it, AuthValidator.isValidEmail(it)) }
    }

    @Test
    fun passwordNeedsEightCharacters() {
        assertFalse(AuthValidator.isLongEnough("1234567"))
        assertTrue(AuthValidator.isLongEnough("12345678"))
    }

    @Test
    fun nameCannotBeBlank() {
        assertFalse(AuthValidator.isValidName("   "))
        assertTrue(AuthValidator.isValidName("Ana"))
    }
}
