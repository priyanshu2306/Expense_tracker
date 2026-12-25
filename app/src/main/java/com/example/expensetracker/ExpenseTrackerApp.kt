package com.example.expensetracker

import android.app.Application
import com.example.expensetracker.data.local.AppDatabase
import com.example.expensetracker.data.preferences.UserPreferencesRepository
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.data.worker.RecurringTransactionWorker

class ExpenseTrackerApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: ExpenseRepository by lazy { ExpenseRepository(database.expenseDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        RecurringTransactionWorker.ensureNotificationChannel(this)
        RecurringTransactionWorker.schedule(this)
    }
}
