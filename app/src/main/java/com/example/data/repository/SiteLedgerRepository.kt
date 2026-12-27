package com.example.data.repository

import android.content.Context
import com.example.data.db.*
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

sealed class OperationResult {
    data class Success(val message: String) : OperationResult()
    data class Warning(val message: String) : OperationResult()
    data class Error(val message: String) : OperationResult()
}

class SiteLedgerRepository(private val db: AppDatabase) {

    val projects: Flow<List<ProjectEntity>> = db.projectDao().observeAll()
    val projectCategories: Flow<List<ProjectCategoryEntity>> = db.projectCategoryDao().observeAll()
    val projectTransactions: Flow<List<ProjectTransactionEntity>> = db.projectTransactionDao().observeAll()
    val vehicles: Flow<List<VehicleEntity>> = db.vehicleDao().observeAll()
    val vehicleExpenses: Flow<List<VehicleExpenseEntity>> = db.vehicleExpenseDao().observeAll()
    val maintenanceRecords: Flow<List<MaintenanceRecordEntity>> = db.maintenanceDao().observeAll()
    val employees: Flow<List<EmployeeEntity>> = db.employeeDao().observeAll()
    val attendance: Flow<List<AttendanceEntity>> = db.attendanceDao().observeAll()
    val labourPayments: Flow<List<LabourPaymentEntity>> = db.labourPaymentDao().observeAll()
    val salaryPayments: Flow<List<SalaryPaymentEntity>> = db.salaryPaymentDao().observeAll()
    val advances: Flow<List<AdvanceEntity>> = db.advanceDao().observeAll()
    val generalExpenses: Flow<List<GeneralExpenseEntity>> = db.generalExpenseDao().observeAll()
    val incomes: Flow<List<IncomeEntity>> = db.incomeDao().observeAll()
    val bills: Flow<List<BillEntity>> = db.billDao().observeAll()
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeAll()
    val pendingSyncCount: Flow<Int> = db.syncQueueDao().observePendingCount()
    val settings: Flow<SettingsEntity> = db.settingsDao().observe().map { it ?: SettingsEntity() }

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    private suspend fun recordAudit(action: String, entityType: String, entityId: Long?, summary: String) {
        db.auditLogDao().insert(
            AuditLogEntity(action = action, entityType = entityType, entityId = entityId, summary = summary)
        )
        db.syncQueueDao().insert(
            SyncQueueEntity(tableName = entityType.lowercase(), recordId = entityId ?: 0L, operation = action, summary = summary)
        )
    }

    // Projects
    suspend fun saveProject(project: ProjectEntity): Long {
        val isUpdate = project.id > 0
        val id = if (isUpdate) {
            db.projectDao().update(project.copy(updatedAt = System.currentTimeMillis()))
            project.id
        } else {
            db.projectDao().insert(project)
        }
        recordAudit(if (isUpdate) "UPDATE" else "CREATE", "PROJECT", id, "${if (isUpdate) "Updated" else "Created"} project: ${project.name}")
        return id
    }

    suspend fun deleteProject(project: ProjectEntity) {
        db.projectDao().delete(project)
        recordAudit("DELETE", "PROJECT", project.id, "Deleted project: ${project.name}")
    }

    suspend fun addProjectTransaction(tx: ProjectTransactionEntity, alsoAddBill: Boolean = false): Long {
        val id = db.projectTransactionDao().insert(tx)
        if (alsoAddBill || tx.billNumber.isNotBlank() || tx.receiptUri != null) {
            db.billDao().insert(
                BillEntity(
                    billNumber = tx.billNumber.ifBlank { "PRJ-$id" },
                    title = tx.title,
                    category = tx.category,
                    amountPaise = tx.amountPaise,
                    projectId = tx.projectId,
                    paymentMethod = tx.paymentMethod,
                    receiptUri = tx.receiptUri,
                    dateMillis = tx.dateMillis,
                    notes = tx.notes
                )
            )
        }
        recordAudit("CREATE", "PROJECT_TX", id, "${tx.txType}: ${tx.title} (${Formatters.formatCurrency(tx.amountPaise)})")
        return id
    }

    suspend fun deleteProjectTransaction(tx: ProjectTransactionEntity) {
        db.projectTransactionDao().delete(tx)
        recordAudit("DELETE", "PROJECT_TX", tx.id, "Deleted ${tx.txType.lowercase()}: ${tx.title}")
    }

    // Vehicles
    suspend fun saveVehicle(vehicle: VehicleEntity): Long {
        val isUpdate = vehicle.id > 0
        val id = if (isUpdate) {
            db.vehicleDao().update(vehicle)
            vehicle.id
        } else {
            db.vehicleDao().insert(vehicle)
        }
        recordAudit(if (isUpdate) "UPDATE" else "CREATE", "VEHICLE", id, "${if (isUpdate) "Updated" else "Added"} vehicle: ${vehicle.name}")
        return id
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) {
        db.vehicleDao().delete(vehicle)
        recordAudit("DELETE", "VEHICLE", vehicle.id, "Deleted vehicle: ${vehicle.name}")
    }

    suspend fun addVehicleExpense(exp: VehicleExpenseEntity): Long {
        val id = db.vehicleExpenseDao().insert(exp)
        val vehicle = db.vehicleDao().getById(exp.vehicleId)
        if (vehicle != null && exp.odometerReading > vehicle.currentOdometer) {
            db.vehicleDao().update(vehicle.copy(currentOdometer = exp.odometerReading))
        }
        if (exp.category in setOf("MAINTENANCE", "REPAIR", "SERVICE")) {
            db.maintenanceDao().insert(
                MaintenanceRecordEntity(
                    vehicleId = exp.vehicleId,
                    title = exp.notes.ifBlank { "${exp.category.lowercase().replaceFirstChar(Char::uppercase)} Work" },
                    serviceType = exp.category,
                    costPaise = exp.amountPaise,
                    odometerAtService = exp.odometerReading,
                    dateMillis = exp.dateMillis,
                    notes = exp.notes
                )
            )
        }
        if (exp.billNumber.isNotBlank() || exp.receiptUri != null) {
            db.billDao().insert(
                BillEntity(
                    billNumber = exp.billNumber.ifBlank { "VEH-$id" },
                    title = "${vehicle?.name ?: "Vehicle"} ${exp.category}",
                    category = exp.category,
                    amountPaise = exp.amountPaise,
                    projectId = exp.projectId,
                    vehicleId = exp.vehicleId,
                    paymentMethod = exp.paymentMethod,
                    receiptUri = exp.receiptUri,
                    dateMillis = exp.dateMillis,
                    notes = exp.notes
                )
            )
        }
        recordAudit("CREATE", "VEHICLE_EXP", id, "${vehicle?.name ?: "Vehicle"} ${exp.category} ${Formatters.formatCurrency(exp.amountPaise)}")
        return id
    }

    suspend fun deleteVehicleExpense(exp: VehicleExpenseEntity) {
        db.vehicleExpenseDao().delete(exp)
        recordAudit("DELETE", "VEHICLE_EXP", exp.id, "Deleted vehicle expense ${Formatters.formatCurrency(exp.amountPaise)}")
    }

    // Employees
    suspend fun saveEmployee(emp: EmployeeEntity): OperationResult {
        return try {
            val isUpdate = emp.id > 0
            val id = if (isUpdate) {
                db.employeeDao().update(emp)
                emp.id
            } else {
                db.employeeDao().insert(emp)
            }
            recordAudit(if (isUpdate) "UPDATE" else "CREATE", "EMPLOYEE", id, "${if (isUpdate) "Updated" else "Added"} employee: ${emp.name}")
            OperationResult.Success(if (isUpdate) "Employee updated" else "Employee added")
        } catch (e: Exception) {
            OperationResult.Error("Employee ID already exists or invalid data")
        }
    }

    suspend fun deleteEmployee(emp: EmployeeEntity) {
        db.employeeDao().delete(emp)
        recordAudit("DELETE", "EMPLOYEE", emp.id, "Deleted employee: ${emp.name}")
    }

    /** Upserts attendance preventing duplicates via UNIQUE(employeeId, dateKey). */
    suspend fun markAttendance(
        employee: EmployeeEntity,
        dateKey: String,
        status: String,
        projectId: Long? = null,
        notes: String = "",
    ): OperationResult {
        val existing = db.attendanceDao().getByEmployeeAndDate(employee.id, dateKey)
        val settings = db.settingsDao().get() ?: SettingsEntity()
        val rateSnapshot = if (employee.type == "PERMANENT") {
            employee.monthlySalaryPaise / settings.monthlyWorkingDays.coerceAtLeast(1)
        } else {
            employee.dailySalaryPaise
        }
        val entity = AttendanceEntity(
            id = existing?.id ?: 0L,
            employeeId = employee.id,
            projectId = projectId ?: existing?.projectId,
            dateKey = dateKey,
            dateMillis = Formatters.parseDateKey(dateKey),
            status = status,
            dailyRateSnapshotPaise = rateSnapshot,
            notes = notes,
            updatedAt = System.currentTimeMillis()
        )
        db.attendanceDao().upsert(entity)
        return if (existing != null) {
            recordAudit("UPDATE", "ATTENDANCE", existing.id, "Updated ${employee.name} attendance on $dateKey to $status")
            OperationResult.Success("Updated existing attendance")
        } else {
            recordAudit("ATTENDANCE", "ATTENDANCE", null, "Marked ${employee.name} as $status on $dateKey")
            OperationResult.Success("Attendance marked")
        }
    }

    suspend fun markBulkAttendance(
        employees: List<EmployeeEntity>,
        dateKey: String,
        status: String,
        projectId: Long? = null
    ) {
        employees.forEach { emp ->
            markAttendance(emp, dateKey, status, projectId)
        }
    }

    suspend fun addLabourPayment(payment: LabourPaymentEntity, allowDuplicate: Boolean = false): OperationResult {
        if (!allowDuplicate) {
            val dup = db.labourPaymentDao().findDuplicate(payment.employeeId, payment.dateKey, payment.amountPaise)
            if (dup != null) {
                return OperationResult.Warning("Duplicate payment detected for the same date & amount.")
            }
        }
        val id = db.labourPaymentDao().insert(payment)
        recordAudit("PAYMENT", "LABOUR_PAY", id, "Paid ${Formatters.formatCurrency(payment.amountPaise)} labour wage")
        return OperationResult.Success("Labour payment saved")
    }

    suspend fun deleteLabourPayment(payment: LabourPaymentEntity) {
        db.labourPaymentDao().delete(payment)
        recordAudit("DELETE", "LABOUR_PAY", payment.id, "Deleted labour payment ${Formatters.formatCurrency(payment.amountPaise)}")
    }

    suspend fun addSalaryPayment(payment: SalaryPaymentEntity, allowDuplicate: Boolean = false): OperationResult {
        if (!allowDuplicate) {
            val dup = db.salaryPaymentDao().findDuplicate(payment.employeeId, payment.monthKey, payment.amountPaise)
            if (dup != null) {
                return OperationResult.Warning("Duplicate salary entry found for ${payment.monthKey}.")
            }
        }
        val id = db.salaryPaymentDao().insert(payment)
        recordAudit("PAYMENT", "SALARY_PAY", id, "Paid salary ${Formatters.formatCurrency(payment.amountPaise)} (${payment.monthKey})")
        return OperationResult.Success("Salary payment recorded")
    }

    suspend fun deleteSalaryPayment(payment: SalaryPaymentEntity) {
        db.salaryPaymentDao().delete(payment)
        recordAudit("DELETE", "SALARY_PAY", payment.id, "Deleted salary payment ${Formatters.formatCurrency(payment.amountPaise)}")
    }

    suspend fun addAdvance(advance: AdvanceEntity): Long {
        val id = db.advanceDao().insert(advance)
        recordAudit("PAYMENT", "ADVANCE", id, "${advance.direction}: ${Formatters.formatCurrency(advance.amountPaise)}")
        return id
    }

    suspend fun deleteAdvance(advance: AdvanceEntity) {
        db.advanceDao().delete(advance)
        recordAudit("DELETE", "ADVANCE", advance.id, "Deleted advance ${Formatters.formatCurrency(advance.amountPaise)}")
    }

    suspend fun addGeneralExpense(exp: GeneralExpenseEntity): Long {
        val id = db.generalExpenseDao().insert(exp)
        if (exp.billNumber.isNotBlank() || exp.receiptUri != null) {
            db.billDao().insert(
                BillEntity(
                    billNumber = exp.billNumber.ifBlank { "EXP-$id" },
                    title = exp.title,
                    category = exp.category,
                    amountPaise = exp.amountPaise,
                    projectId = exp.projectId,
                    vehicleId = exp.vehicleId,
                    paymentMethod = exp.paymentMethod,
                    receiptUri = exp.receiptUri,
                    dateMillis = exp.dateMillis,
                    notes = exp.notes
                )
            )
        }
        recordAudit("CREATE", "GENERAL_EXP", id, "Expense: ${exp.title} (${Formatters.formatCurrency(exp.amountPaise)})")
        return id
    }

    suspend fun deleteGeneralExpense(exp: GeneralExpenseEntity) {
        db.generalExpenseDao().delete(exp)
        recordAudit("DELETE", "GENERAL_EXP", exp.id, "Deleted expense: ${exp.title}")
    }

    suspend fun addIncome(income: IncomeEntity): Long {
        val id = db.incomeDao().insert(income)
        recordAudit("CREATE", "INCOME", id, "Income: ${income.title} (${Formatters.formatCurrency(income.amountPaise)})")
        return id
    }

    suspend fun deleteIncome(income: IncomeEntity) {
        db.incomeDao().delete(income)
        recordAudit("DELETE", "INCOME", income.id, "Deleted income: ${income.title}")
    }

    suspend fun deleteBill(bill: BillEntity) {
        db.billDao().delete(bill)
        recordAudit("DELETE", "BILL", bill.id, "Deleted bill ${bill.billNumber}")
    }

    suspend fun updateSettings(settings: SettingsEntity) {
        db.settingsDao().upsert(settings)
    }

    suspend fun deleteTransactionByUnified(rawType: String, rawId: Long) {
        when (rawType) {
            "PROJECT_TX" -> db.projectTransactionDao().getAllSnapshot().find { it.id == rawId }?.let { deleteProjectTransaction(it) }
            "VEHICLE_EXP" -> db.vehicleExpenseDao().getAllSnapshot().find { it.id == rawId }?.let { deleteVehicleExpense(it) }
            "LABOUR_PAY" -> db.labourPaymentDao().getAllSnapshot().find { it.id == rawId }?.let { deleteLabourPayment(it) }
            "SALARY_PAY" -> db.salaryPaymentDao().getAllSnapshot().find { it.id == rawId }?.let { deleteSalaryPayment(it) }
            "GENERAL_EXP" -> db.generalExpenseDao().getAllSnapshot().find { it.id == rawId }?.let { deleteGeneralExpense(it) }
            "INCOME" -> db.incomeDao().getAllSnapshot().find { it.id == rawId }?.let { deleteIncome(it) }
            "ADVANCE" -> db.advanceDao().getAllSnapshot().find { it.id == rawId }?.let { deleteAdvance(it) }
        }
    }

    // JSON Backup & Restore
    suspend fun createBackupFile(context: Context): File {
        val root = JSONObject()
        root.put("app", "SiteLedger")
        root.put("version", 1)
        root.put("createdAt", System.currentTimeMillis())

        val projectsArr = JSONArray()
        db.projectDao().getAllSnapshot().forEach {
            projectsArr.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("clientName", it.clientName)
                put("location", it.location); put("type", it.type); put("status", it.status)
                put("fixedAmountPaise", it.fixedAmountPaise); put("additionalIncomePaise", it.additionalIncomePaise)
                put("rentLabourRatePaise", it.rentLabourRatePaise); put("rentLabourQty", it.rentLabourQty)
                put("rentCraneRatePaise", it.rentCraneRatePaise); put("rentCraneQty", it.rentCraneQty)
                put("rentTractorRatePaise", it.rentTractorRatePaise); put("rentTractorQty", it.rentTractorQty)
                put("rentFoodRatePaise", it.rentFoodRatePaise); put("rentFoodQty", it.rentFoodQty)
                put("startDateMillis", it.startDateMillis); put("completionPercent", it.completionPercent)
                put("notes", it.notes)
            })
        }
        root.put("projects", projectsArr)

        val vehiclesArr = JSONArray()
        db.vehicleDao().getAllSnapshot().forEach {
            vehiclesArr.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("registrationNumber", it.registrationNumber)
                put("type", it.type); put("driverName", it.driverName); put("fuelType", it.fuelType)
                put("openingOdometer", it.openingOdometer); put("currentOdometer", it.currentOdometer)
                put("status", it.status)
            })
        }
        root.put("vehicles", vehiclesArr)

        val empArr = JSONArray()
        db.employeeDao().getAllSnapshot().forEach {
            empArr.put(JSONObject().apply {
                put("id", it.id); put("employeeCode", it.employeeCode); put("name", it.name)
                put("phone", it.phone); put("role", it.role); put("type", it.type)
                put("dailySalaryPaise", it.dailySalaryPaise); put("monthlySalaryPaise", it.monthlySalaryPaise)
                put("paymentDetails", it.paymentDetails); put("isActive", it.isActive)
            })
        }
        root.put("employees", empArr)

        val txArr = JSONArray()
        db.projectTransactionDao().getAllSnapshot().forEach {
            txArr.put(JSONObject().apply {
                put("projectId", it.projectId); put("txType", it.txType); put("category", it.category)
                put("title", it.title); put("amountPaise", it.amountPaise); put("paymentMethod", it.paymentMethod)
                put("billNumber", it.billNumber); put("dateMillis", it.dateMillis); put("notes", it.notes)
            })
        }
        root.put("projectTransactions", txArr)

        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(backupDir, "siteledger_backup_${Formatters.todayKey()}.json")
        file.writeText(root.toString(2))

        val curSettings = db.settingsDao().get() ?: SettingsEntity()
        db.settingsDao().upsert(curSettings.copy(lastBackupMillis = System.currentTimeMillis()))
        db.syncQueueDao().markAllExported()
        recordAudit("BACKUP", "DATABASE", null, "Created local JSON backup (${file.name})")
        return file
    }

    suspend fun resetAndReseedSampleData() {
        db.attendanceDao().deleteAll()
        db.labourPaymentDao().deleteAll()
        db.salaryPaymentDao().deleteAll()
        db.advanceDao().deleteAll()
        db.projectTransactionDao().deleteAll()
        db.vehicleExpenseDao().deleteAll()
        db.maintenanceDao().deleteAll()
        db.generalExpenseDao().deleteAll()
        db.incomeDao().deleteAll()
        db.billDao().deleteAll()
        db.employeeDao().deleteAll()
        db.vehicleDao().deleteAll()
        db.projectDao().deleteAll()
        db.auditLogDao().deleteAll()
        db.syncQueueDao().deleteAll()
        DatabaseSeeder.seedIfEmpty(db)
    }
}
