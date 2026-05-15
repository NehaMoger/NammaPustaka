package com.nammapustaka

import android.app.Application
import androidx.work.*
import com.nammapustaka.data.database.AppDatabase
import com.nammapustaka.data.repository.LibraryRepository
import com.nammapustaka.data.repository.UserRepository
import com.nammapustaka.worker.OverdueWorker
import java.util.concurrent.TimeUnit

class NammaPustakaApp : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        LibraryRepository(database.bookDao(), database.transactionDao(), database.reviewDao())
    }
    val userRepository: UserRepository by lazy {
        UserRepository(database.userDao())
    }

    override fun onCreate() {
        super.onCreate()
        setupOverdueWorker()
    }

    private fun setupOverdueWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<OverdueWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "OverdueCheck",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}
