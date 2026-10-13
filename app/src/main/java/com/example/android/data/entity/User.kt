package com.example.android.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Represents an app user whose credentials are stored locally.
 * The password is stored only as a salted SHA-256 hash.
 *
 * [email] is the primary login identifier. [username] is kept around so the
 * seeded demo account can still log in with the simple "demo" string.
 */
@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["email"], unique = true)
    ]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val passwordHash: String,
    val salt: String
)
