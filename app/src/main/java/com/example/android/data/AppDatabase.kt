package com.example.android.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.android.data.dao.CategoryDao
import com.example.android.data.dao.ExpenseDao
import com.example.android.data.dao.GoalDao
import com.example.android.data.dao.UserDao
import com.example.android.data.entity.BudgetGoal
import com.example.android.data.entity.Category
import com.example.android.data.entity.Expense
import com.example.android.data.entity.User

/**
 * Central Room database for the Saving Cents app. Seeds a demo user
 * ("demo" / "demo") and four default categories on first create.
 */
@Database(
    entities = [User::class, Category::class, Expense::class, BudgetGoal::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun goalDao(): GoalDao

    companion object {
        private const val DB_NAME = "saving_cents.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }

        private fun buildDatabase(appContext: Context): AppDatabase =
            Room.databaseBuilder(appContext, AppDatabase::class.java, DB_NAME)
                // Prototype: schema bumps (v2 added user name columns, v3 added the
                // budget_goals table) drop and recreate the local DB rather than
                // maintaining hand-written migrations. The online Supabase copy is
                // the durable store; Room is just a local cache.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Defer seeding to the Application scope because Room's callback
                        // runs inside the initial transaction and cannot use the DAOs yet.
                        Seeder.requestSeed()
                    }
                })
                .build()
    }
}
