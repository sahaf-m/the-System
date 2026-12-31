package com.example.di

import android.content.Context
import com.example.data.local.SmartBankDatabase
import com.example.data.repository.BankQueueRepository

/** Manual dependency injection container scoped to the application lifecycle. */
class AppContainer(context: Context) {
    val database: SmartBankDatabase = SmartBankDatabase.getInstance(context)
    val repository: BankQueueRepository = BankQueueRepository(database)
}
