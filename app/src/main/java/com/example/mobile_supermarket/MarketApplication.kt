package com.example.mobile_supermarket

import android.app.Application
import androidx.room.Room
import com.example.mobile_supermarket.data.LocalAccounts
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.accountMigration
import com.example.mobile_supermarket.data.orderTimeMigration
import com.example.mobile_supermarket.domain.Accounts

class MarketApplication : Application() {
    internal val accounts: Accounts by lazy {
        LocalAccounts(Room.databaseBuilder(this, MarketDatabase::class.java, "market.db")
            .addMigrations(accountMigration, orderTimeMigration).build())
    }
}
