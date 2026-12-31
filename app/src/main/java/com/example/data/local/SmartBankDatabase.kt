package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AuthDao
import com.example.data.local.dao.BranchServiceDao
import com.example.data.local.dao.OpsDao
import com.example.data.local.dao.QueueDao
import com.example.data.local.entity.AdministratorEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueHistoryEntity
import com.example.data.local.entity.QueueSequenceEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.data.local.entity.ServiceRecordEntity
import com.example.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        BranchEntity::class,
        BankingServiceEntity::class,
        ServiceCounterEntity::class,
        CustomerEntity::class,
        EmployeeEntity::class,
        AdministratorEntity::class,
        QueueSequenceEntity::class,
        QueueTicketEntity::class,
        QueueHistoryEntity::class,
        ServiceRecordEntity::class,
        NotificationEntity::class,
        ComplaintEntity::class,
        PriorityPolicyEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartBankDatabase : RoomDatabase() {
    abstract fun authDao(): AuthDao
    abstract fun branchServiceDao(): BranchServiceDao
    abstract fun queueDao(): QueueDao
    abstract fun opsDao(): OpsDao

    companion object {
        @Volatile
        private var INSTANCE: SmartBankDatabase? = null

        fun getInstance(context: Context): SmartBankDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartBankDatabase::class.java,
                    "trustqueue_banking.db"
                )
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys = ON;")
                        }
                    })
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
