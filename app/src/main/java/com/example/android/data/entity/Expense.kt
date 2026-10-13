package com.example.android.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single expense entry.
 *
 * Time/date are stored as primitives to keep Room simple and avoid TypeConverters:
 *  - [dateEpochDay]        : java.time.LocalDate#toEpochDay
 *  - [startMinuteOfDay]    : 0..1439 (hour*60 + minute) for start time
 *  - [endMinuteOfDay]      : 0..1439 for end time (must be >= start)
 *  - [amountCents]         : monetary amount stored in the smallest currency unit
 */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("userId"), Index("categoryId")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val categoryId: Long,
    val description: String,
    val amountCents: Long,
    val dateEpochDay: Long,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val photoUri: String?
)
