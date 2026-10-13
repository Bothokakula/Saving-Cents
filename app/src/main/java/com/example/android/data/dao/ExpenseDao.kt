package com.example.android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.android.data.entity.Expense

@Dao
interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(expense: Expense): Long

    /**
     * Total spend per category for the given user, restricted to expenses whose
     * date falls within [fromEpochDay]..[toEpochDay] (both inclusive). Powers
     * the "amount spent per category over a selectable period" graph.
     */
    @Query(
        """
        SELECT categoryId AS categoryId, SUM(amountCents) AS totalCents
        FROM expenses
        WHERE userId = :userId
          AND dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay
        GROUP BY categoryId
        """
    )
    suspend fun spendByCategory(
        userId: Long,
        fromEpochDay: Long,
        toEpochDay: Long
    ): List<CategorySpend>

    /**
     * Grand total spend for the user across the given inclusive date range.
     * Returns 0 when there are no matching expenses.
     */
    @Query(
        """
        SELECT COALESCE(SUM(amountCents), 0)
        FROM expenses
        WHERE userId = :userId
          AND dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay
        """
    )
    suspend fun totalSpent(
        userId: Long,
        fromEpochDay: Long,
        toEpochDay: Long
    ): Long
}

/** Aggregate row: how much was spent against a single category. */
data class CategorySpend(
    val categoryId: Long,
    val totalCents: Long
)
