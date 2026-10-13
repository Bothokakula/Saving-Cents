package com.example.android

import android.app.Application
import com.example.android.data.AppDatabase
import com.example.android.data.Seeder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application singleton that owns the Room database instance and runs the
 * demo-account seeding once the DB is built.
 */
class SavingCentsApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            // Touching the DB triggers Room's onCreate callback which flags
            // a pending seed; runIfNeeded performs the actual inserts.
            Seeder.runIfNeeded(database)
        }
    }
}
