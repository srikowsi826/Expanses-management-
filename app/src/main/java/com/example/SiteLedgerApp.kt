package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.repository.SiteLedgerRepository

class SiteLedgerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: SiteLedgerRepository by lazy { SiteLedgerRepository(database) }
}
