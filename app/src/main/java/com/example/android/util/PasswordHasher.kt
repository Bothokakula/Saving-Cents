package com.example.android.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Small password-hashing helper for the local user table.
 *
 * This is a prototype-grade hash (single-round SHA-256 with a salt); production
 * code should use a purpose-built KDF such as Argon2 or PBKDF2 via androidx.
 */
object PasswordHasher {

    private const val SALT_BYTES = 16

    fun newSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(password: String, saltB64: String): String {
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        val digest = md.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun verify(password: String, saltB64: String, expectedHashB64: String): Boolean {
        val actual = hash(password, saltB64)
        // Constant-time compare on equal-length strings is fine; Base64 output
        // for SHA-256 + 16 byte salt is always the same length.
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashB64.toByteArray(Charsets.UTF_8)
        )
    }
}
