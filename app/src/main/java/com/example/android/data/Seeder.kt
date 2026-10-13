package com.example.android.data

import com.example.android.data.entity.Category
import com.example.android.data.entity.User
import com.example.android.util.PasswordHasher

/**
 * Populates the database on first launch with:
 *  - a demo user (username "demo", email "demo@savingcents.local", password "demo")
 *  - four default categories (Food, Transport, Health, Entertainment)
 *
 * Uses a one-shot flag so the application can trigger seeding after Room
 * finishes its initial create transaction (DAOs aren't usable from inside
 * [androidx.room.RoomDatabase.Callback.onCreate]).
 */
object Seeder {

    @Volatile
    private var pending: Boolean = false

    fun requestSeed() {
        pending = true
    }

    /**
     * Runs the seed if requested. Safe to call multiple times.
     * Always verifies the demo user exists so the flag being missed (e.g. after
     * a process restart between create and seed) still recovers gracefully.
     */
    suspend fun runIfNeeded(db: AppDatabase) {
        val existing = db.userDao().findByUsername(DEMO_USERNAME)
        if (existing != null && !pending) return

        val userId = if (existing == null) {
            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(DEMO_PASSWORD, salt)
            db.userDao().insert(
                User(
                    username = DEMO_USERNAME,
                    email = DEMO_EMAIL,
                    firstName = DEMO_FIRST_NAME,
                    lastName = DEMO_LAST_NAME,
                    passwordHash = hash,
                    salt = salt
                )
            )
        } else existing.id

        val hasCategories = db.categoryDao().getForUser(userId).isNotEmpty()
        if (!hasCategories) {
            DEFAULT_CATEGORIES.forEach { (name, color) ->
                db.categoryDao().insert(
                    Category(userId = userId, name = name, colorHex = color)
                )
            }
        }

        pending = false
    }

    const val DEMO_USERNAME = "demo"
    const val DEMO_PASSWORD = "demo"
    const val DEMO_EMAIL = "demo@savingcents.local"
    private const val DEMO_FIRST_NAME = "Demo"
    private const val DEMO_LAST_NAME = "User"

    private val DEFAULT_CATEGORIES = listOf(
        "Food" to "#4CAF50",
        "Transport" to "#2196F3",
        "Health" to "#E91E63",
        "Entertainment" to "#FF9800"
    )
}
