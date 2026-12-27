package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectCategoryDao {
    @Query("SELECT * FROM project_categories ORDER BY name ASC")
    fun observeAll(): Flow<List<ProjectCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: ProjectCategoryEntity): Long

    @Query("SELECT COUNT(*) FROM project_categories")
    suspend fun count(): Int
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeById(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: Long): ProjectEntity?

    @Query("SELECT * FROM projects")
    suspend fun getAllSnapshot(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: ProjectEntity): Long

    @Update
    suspend fun update(project: ProjectEntity)

    @Delete
    suspend fun delete(project: ProjectEntity)

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface ProjectTransactionDao {
    @Query("SELECT * FROM project_transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ProjectTransactionEntity>>

    @Query("SELECT * FROM project_transactions WHERE projectId = :projectId ORDER BY dateMillis DESC, id DESC")
    fun observeForProject(projectId: Long): Flow<List<ProjectTransactionEntity>>

    @Query("SELECT * FROM project_transactions")
    suspend fun getAllSnapshot(): List<ProjectTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: ProjectTransactionEntity): Long

    @Update
    suspend fun update(tx: ProjectTransactionEntity)

    @Delete
    suspend fun delete(tx: ProjectTransactionEntity)

    @Query("DELETE FROM project_transactions")
    suspend fun deleteAll()
}

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY name ASC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observeById(id: Long): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getById(id: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles")
    suspend fun getAllSnapshot(): List<VehicleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Delete
    suspend fun delete(vehicle: VehicleEntity)

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun count(): Int

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()
}

@Dao
interface VehicleExpenseDao {
    @Query("SELECT * FROM vehicle_expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<VehicleExpenseEntity>>

    @Query("SELECT * FROM vehicle_expenses WHERE vehicleId = :vehicleId ORDER BY dateMillis DESC, id DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<VehicleExpenseEntity>>

    @Query("SELECT * FROM vehicle_expenses")
    suspend fun getAllSnapshot(): List<VehicleExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: VehicleExpenseEntity): Long

    @Update
    suspend fun update(expense: VehicleExpenseEntity)

    @Delete
    suspend fun delete(expense: VehicleExpenseEntity)

    @Query("DELETE FROM vehicle_expenses")
    suspend fun deleteAll()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_records ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId ORDER BY dateMillis DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records")
    suspend fun getAllSnapshot(): List<MaintenanceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MaintenanceRecordEntity): Long

    @Delete
    suspend fun delete(record: MaintenanceRecordEntity)

    @Query("DELETE FROM maintenance_records")
    suspend fun deleteAll()
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY isActive DESC, name ASC")
    fun observeAll(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE id = :id")
    fun observeById(id: Long): Flow<EmployeeEntity?>

    @Query("SELECT * FROM employees")
    suspend fun getAllSnapshot(): List<EmployeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(employee: EmployeeEntity): Long

    @Update
    suspend fun update(employee: EmployeeEntity)

    @Delete
    suspend fun delete(employee: EmployeeEntity)

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun count(): Int

    @Query("DELETE FROM employees")
    suspend fun deleteAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY dateKey DESC, employeeId ASC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE dateKey = :dateKey")
    fun observeForDate(dateKey: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE employeeId = :employeeId AND dateKey = :dateKey LIMIT 1")
    suspend fun getByEmployeeAndDate(employeeId: Long, dateKey: String): AttendanceEntity?

    @Query("SELECT * FROM attendance")
    suspend fun getAllSnapshot(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attendance: AttendanceEntity): Long

    @Delete
    suspend fun delete(attendance: AttendanceEntity)

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}

@Dao
interface LabourPaymentDao {
    @Query("SELECT * FROM labour_payments ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<LabourPaymentEntity>>

    @Query("SELECT * FROM labour_payments WHERE employeeId = :employeeId AND dateKey = :dateKey AND amountPaise = :amountPaise LIMIT 1")
    suspend fun findDuplicate(employeeId: Long, dateKey: String, amountPaise: Long): LabourPaymentEntity?

    @Query("SELECT * FROM labour_payments")
    suspend fun getAllSnapshot(): List<LabourPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: LabourPaymentEntity): Long

    @Update
    suspend fun update(payment: LabourPaymentEntity)

    @Delete
    suspend fun delete(payment: LabourPaymentEntity)

    @Query("DELETE FROM labour_payments")
    suspend fun deleteAll()
}

@Dao
interface SalaryPaymentDao {
    @Query("SELECT * FROM salary_payments ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<SalaryPaymentEntity>>

    @Query("SELECT * FROM salary_payments WHERE employeeId = :employeeId AND monthKey = :monthKey AND amountPaise = :amountPaise LIMIT 1")
    suspend fun findDuplicate(employeeId: Long, monthKey: String, amountPaise: Long): SalaryPaymentEntity?

    @Query("SELECT * FROM salary_payments")
    suspend fun getAllSnapshot(): List<SalaryPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: SalaryPaymentEntity): Long

    @Delete
    suspend fun delete(payment: SalaryPaymentEntity)

    @Query("DELETE FROM salary_payments")
    suspend fun deleteAll()
}

@Dao
interface AdvanceDao {
    @Query("SELECT * FROM advances ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<AdvanceEntity>>

    @Query("SELECT * FROM advances")
    suspend fun getAllSnapshot(): List<AdvanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(advance: AdvanceEntity): Long

    @Update
    suspend fun update(advance: AdvanceEntity)

    @Delete
    suspend fun delete(advance: AdvanceEntity)

    @Query("DELETE FROM advances")
    suspend fun deleteAll()
}

@Dao
interface GeneralExpenseDao {
    @Query("SELECT * FROM general_expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<GeneralExpenseEntity>>

    @Query("SELECT * FROM general_expenses")
    suspend fun getAllSnapshot(): List<GeneralExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: GeneralExpenseEntity): Long

    @Update
    suspend fun update(expense: GeneralExpenseEntity)

    @Delete
    suspend fun delete(expense: GeneralExpenseEntity)

    @Query("DELETE FROM general_expenses")
    suspend fun deleteAll()
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM income ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM income")
    suspend fun getAllSnapshot(): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(income: IncomeEntity): Long

    @Update
    suspend fun update(income: IncomeEntity)

    @Delete
    suspend fun delete(income: IncomeEntity)

    @Query("DELETE FROM income")
    suspend fun deleteAll()
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills")
    suspend fun getAllSnapshot(): List<BillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: BillEntity): Long

    @Delete
    suspend fun delete(bill: BillEntity)

    @Query("DELETE FROM bills")
    suspend fun deleteAll()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity): Long

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAll()
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyncQueueEntity): Long

    @Query("UPDATE sync_queue SET status = 'EXPORTED' WHERE status = 'PENDING'")
    suspend fun markAllExported()

    @Query("DELETE FROM sync_queue")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun get(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: SettingsEntity)
}
