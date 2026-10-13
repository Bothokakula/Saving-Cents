package com.example.android.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The monthly minimum / maximum spend goals for a single user.
 *
 * There is at most one goal row per user ([userId] is unique), so the UI can
 * treat it as the user's current target band. Amounts are stored in cents
 * (the smallest currency unit) to stay consistent with [Expense.amountCents].
 *
 *  - [minCents] : the user wants to spend *at least* this much in a month
 *  - [maxCents] : the user wants to spend *no more than* this much in a month
 */
@Entity(
    tableName = "budget_goals",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"], unique = true)]
)
data class BudgetGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val minCents: Long,
    val maxCents: Long
)
