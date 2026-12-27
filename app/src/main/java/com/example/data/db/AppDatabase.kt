package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectCategoryEntity::class,
        ProjectEntity::class,
        ProjectTransactionEntity::class,
        VehicleEntity::class,
        VehicleExpenseEntity::class,
        MaintenanceRecordEntity::class,
        EmployeeEntity::class,
        AttendanceEntity::class,
        LabourPaymentEntity::class,
        SalaryPaymentEntity::class,
        AdvanceEntity::class,
        GeneralExpenseEntity::class,
        IncomeEntity::class,
        BillEntity::class,
        AuditLogEntity::class,
        SyncQueueEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectCategoryDao(): ProjectCategoryDao
    abstract fun projectDao(): ProjectDao
    abstract fun projectTransactionDao(): ProjectTransactionDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleExpenseDao(): VehicleExpenseDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun labourPaymentDao(): LabourPaymentDao
    abstract fun salaryPaymentDao(): SalaryPaymentDao
    abstract fun advanceDao(): AdvanceDao
    abstract fun generalExpenseDao(): GeneralExpenseDao
    abstract fun incomeDao(): IncomeDao
    abstract fun billDao(): BillDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "siteledger.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
