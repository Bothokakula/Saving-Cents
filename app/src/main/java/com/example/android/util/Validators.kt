package com.example.android.util

import android.util.Patterns

/**
 * Centralised input rules for the auth screens. The password policy mirrors
 * the hint shown on the register mockup ("8+ characters 1 uppercase 1 number
 * 1 symbol") plus an implicit requirement of at least one lowercase letter.
 */
object Validators {

    private const val MIN_PASSWORD_LENGTH = 8

    fun isValidEmail(email: String): Boolean =
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()

    /**
     * Returns the first failing rule's user-friendly message, or null when the
     * password satisfies all rules.
     */
    fun validatePassword(password: String): PasswordError? {
        if (password.length < MIN_PASSWORD_LENGTH) return PasswordError.TOO_SHORT
        if (!password.any { it.isUpperCase() }) return PasswordError.NO_UPPERCASE
        if (!password.any { it.isLowerCase() }) return PasswordError.NO_LOWERCASE
        if (!password.any { it.isDigit() }) return PasswordError.NO_DIGIT
        if (!password.any { !it.isLetterOrDigit() }) return PasswordError.NO_SYMBOL
        return null
    }

    enum class PasswordError {
        TOO_SHORT,
        NO_UPPERCASE,
        NO_LOWERCASE,
        NO_DIGIT,
        NO_SYMBOL
    }
}
