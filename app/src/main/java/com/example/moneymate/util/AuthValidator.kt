package com.example.moneymate.util

object AuthValidator {

    const val MIN_PASSWORD_LENGTH = 8

    private val emailPattern = Regex("^[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+$")

    fun isValidName(name: String): Boolean = name.isNotBlank()

    fun isValidEmail(email: String): Boolean = emailPattern.matches(email)

    fun isLongEnough(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}
