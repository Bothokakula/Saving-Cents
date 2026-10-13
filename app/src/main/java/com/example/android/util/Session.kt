package com.example.android.util

/**
 * Lightweight in-memory session holder. Cleared on process death so the user
 * is asked to log in again whenever the app is cold-started.
 */
object Session {

    @Volatile
    var currentUserId: Long? = null
        private set

    @Volatile
    var currentUsername: String? = null
        private set

    fun signIn(userId: Long, username: String) {
        currentUserId = userId
        currentUsername = username
    }

    fun signOut() {
        currentUserId = null
        currentUsername = null
    }

    fun requireUserId(): Long =
        currentUserId ?: error("No user signed in")
}
