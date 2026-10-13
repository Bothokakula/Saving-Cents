package com.example.android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.android.data.entity.BudgetGoal

@Dao
interface GoalDao {

    /**
     * Insert-or-replace. The unique index on userId means re-saving a goal for
     * the same user overwrites the previous band rather than adding a new row.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: BudgetGoal): Long

    @Query("SELECT * FROM budget_goals WHERE userId = :userId LIMIT 1")
    suspend fun getForUser(userId: Long): BudgetGoal?
}
