package com.example.android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.android.data.entity.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: Category): Long

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY name ASC")
    fun observeForUser(userId: Long): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY name ASC")
    suspend fun getForUser(userId: Long): List<Category>

    @Query("SELECT COUNT(*) FROM categories WHERE userId = :userId AND name = :name COLLATE NOCASE")
    suspend fun countWithName(userId: Long, name: String): Int
}
