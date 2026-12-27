package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "project_categories")
data class ProjectCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = ProjectCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("type"), Index("status")]
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val clientName: String,
    val location: String = "",
    val type: String, // ProjectType.name
    val status: String = "ACTIVE", // ProjectStatus.name
    val categoryId: Long? = null,
    val fixedAmountPaise: Long = 0L,
    val additionalIncomePaise: Long = 0L,
    // Rent basis config (rate in paise, qty as integer count/days/hours)
    val rentLabourRatePaise: Long = 0L,
    val rentLabourQty: Int = 0,
    val rentCraneRatePaise: Long = 0L,
    val rentCraneQty: Int = 0,
    val rentTractorRatePaise: Long = 0L,
    val rentTractorQty: Int = 0,
    val rentFoodRatePaise: Long = 0L,
    val rentFoodQty: Int = 0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val completionDateMillis: Long? = null,
    val completionPercent: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_transactions",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("dateMillis"), Index("txType")]
)
data class ProjectTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val txType: String, // INCOME, EXPENSE, ADVANCE
    val category: String, // ExpenseCategory.name or FIXED_PAYMENT / RENT_PAYMENT
    val title: String,
    val amountPaise: Long,
    val paymentMethod: String = "CASH",
    val billNumber: String = "",
    val receiptUri: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val registrationNumber: String,
    val type: String, // VehicleType.name
    val driverName: String = "",
    val fuelType: String = "DIESEL", // FuelType.name
    val openingOdometer: Long = 0L,
    val currentOdometer: Long = 0L,
    val status: String = "ACTIVE", // VehicleStatus.name
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vehicle_expenses",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("vehicleId"), Index("projectId"), Index("dateMillis")]
)
data class VehicleExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val projectId: Long? = null,
    val category: String, // VehicleExpenseCategory.name
    val amountPaise: Long,
    val fuelLitersMilli: Long = 0L, // liters * 1000 for precision
    val odometerReading: Long = 0L,
    val paymentMethod: String = "CASH",
    val billNumber: String = "",
    val receiptUri: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId"), Index("dateMillis")]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val title: String,
    val serviceType: String = "SERVICE", // SERVICE, REPAIR, TYRE, INSURANCE
    val costPaise: Long,
    val odometerAtService: Long = 0L,
    val nextServiceOdometer: Long? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "employees",
    indices = [Index(value = ["employeeCode"], unique = true)]
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeCode: String,
    val name: String,
    val phone: String = "",
    val role: String,
    val type: String, // PERMANENT, DAILY_WAGE
    val dailySalaryPaise: Long = 0L,
    val monthlySalaryPaise: Long = 0L,
    val joiningDateMillis: Long = System.currentTimeMillis(),
    val paymentDetails: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["employeeId", "dateKey"], unique = true),
        Index("dateKey"),
        Index("projectId")
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: Long,
    val projectId: Long? = null,
    val dateKey: String, // yyyy-MM-dd
    val dateMillis: Long,
    val status: String, // PRESENT, HALF_DAY, ABSENT, LEAVE
    val dailyRateSnapshotPaise: Long,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "labour_payments",
    foreignKeys = [
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("employeeId"), Index("projectId"), Index("dateKey")]
)
data class LabourPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: Long,
    val projectId: Long? = null,
    val amountPaise: Long,
    val workDaysCount: Int = 1,
    val dateKey: String, // yyyy-MM-dd
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: String = "CASH",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "salary_payments",
    foreignKeys = [
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("employeeId"), Index("monthKey")]
)
data class SalaryPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: Long,
    val monthKey: String, // yyyy-MM
    val amountPaise: Long,
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: String = "BANK",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "advances",
    foreignKeys = [
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("employeeId"), Index("projectId"), Index("dateMillis")]
)
data class AdvanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val direction: String, // RECEIVED_FROM_CLIENT, GIVEN_TO_EMPLOYEE
    val employeeId: Long? = null,
    val projectId: Long? = null,
    val amountPaise: Long,
    val paymentMethod: String = "CASH",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "general_expenses",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId"), Index("vehicleId"), Index("dateMillis")]
)
data class GeneralExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // ExpenseCategory.name
    val amountPaise: Long,
    val projectId: Long? = null,
    val vehicleId: Long? = null,
    val paymentMethod: String = "CASH",
    val billNumber: String = "",
    val receiptUri: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "income",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId"), Index("dateMillis")]
)
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val projectId: Long? = null,
    val amountPaise: Long,
    val paymentMethod: String = "BANK",
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bills",
    indices = [Index("projectId"), Index("vehicleId"), Index("dateMillis")]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val title: String,
    val category: String,
    val amountPaise: Long,
    val projectId: Long? = null,
    val vehicleId: Long? = null,
    val paymentMethod: String = "CASH",
    val receiptUri: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs", indices = [Index("timestampMillis")])
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String, // CREATE, UPDATE, DELETE, PAYMENT, ATTENDANCE, BACKUP, RESTORE
    val entityType: String,
    val entityId: Long? = null,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tableName: String,
    val recordId: Long,
    val operation: String, // INSERT, UPDATE, DELETE
    val summary: String,
    val status: String = "PENDING", // PENDING, EXPORTED
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "SiteLedger Constructions",
    val language: String = "en", // en, ta
    val currencySymbol: String = "₹",
    val currencyCode: String = "INR",
    val themeMode: String = "LIGHT", // LIGHT, DARK, SYSTEM
    val halfDayFactorPercent: Int = 50,
    val monthlyWorkingDays: Int = 26,
    val financialYearStartMonth: Int = 4, // April
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val lastBackupMillis: Long = 0L,
    val remindersEnabled: Boolean = true
)
