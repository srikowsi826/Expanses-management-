package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SiteLedgerApp
import com.example.data.db.*
import com.example.data.model.DateFilter
import com.example.data.repository.OperationResult
import com.example.data.repository.SiteLedgerRepository
import com.example.util.DashboardMetrics
import com.example.util.EmployeeSummary
import com.example.util.FinancialCalculator
import com.example.util.Formatters
import com.example.util.ProjectSummary
import com.example.util.VehicleSummary
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val isLoading: Boolean = true,
    val settings: SettingsEntity = SettingsEntity(),
    val selectedDateFilter: DateFilter = DateFilter.MONTH,
    val projects: List<ProjectEntity> = emptyList(),
    val projectSummaries: List<ProjectSummary> = emptyList(),
    val projectTransactions: List<ProjectTransactionEntity> = emptyList(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val vehicleSummaries: List<VehicleSummary> = emptyList(),
    val vehicleExpenses: List<VehicleExpenseEntity> = emptyList(),
    val maintenanceRecords: List<MaintenanceRecordEntity> = emptyList(),
    val employees: List<EmployeeEntity> = emptyList(),
    val employeeSummaries: List<EmployeeSummary> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val labourPayments: List<LabourPaymentEntity> = emptyList(),
    val salaryPayments: List<SalaryPaymentEntity> = emptyList(),
    val advances: List<AdvanceEntity> = emptyList(),
    val generalExpenses: List<GeneralExpenseEntity> = emptyList(),
    val incomes: List<IncomeEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val dashboardMetrics: DashboardMetrics = DashboardMetrics(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
    val isUnlocked: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repo: SiteLedgerRepository = (application as SiteLedgerApp).repository

    private val _dateFilter = MutableStateFlow(DateFilter.MONTH)
    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val _isUnlocked = MutableStateFlow(false)
    private var initialPinCheckDone = false

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    private data class CoreBundle(
        val projects: List<ProjectEntity>,
        val projectTx: List<ProjectTransactionEntity>,
        val vehicles: List<VehicleEntity>,
        val vehicleExp: List<VehicleExpenseEntity>,
        val maintenance: List<MaintenanceRecordEntity>,
    )

    private data class PeopleBundle(
        val employees: List<EmployeeEntity>,
        val attendance: List<AttendanceEntity>,
        val labourPay: List<LabourPaymentEntity>,
        val salaryPay: List<SalaryPaymentEntity>,
        val advances: List<AdvanceEntity>,
    )

    private data class FinanceBundle(
        val generalExp: List<GeneralExpenseEntity>,
        val incomes: List<IncomeEntity>,
        val bills: List<BillEntity>,
        val auditLogs: List<AuditLogEntity>,
        val pendingSync: Int,
    )

    private val coreFlow = combine(
        repo.projects,
        repo.projectTransactions,
        repo.vehicles,
        repo.vehicleExpenses,
        repo.maintenanceRecords
    ) { p, ptx, v, ve, m -> CoreBundle(p, ptx, v, ve, m) }

    private val peopleFlow = combine(
        repo.employees,
        repo.attendance,
        repo.labourPayments,
        repo.salaryPayments,
        repo.advances
    ) { e, a, lp, sp, adv -> PeopleBundle(e, a, lp, sp, adv) }

    private val financeFlow = combine(
        repo.generalExpenses,
        repo.incomes,
        repo.bills,
        repo.auditLogs,
        repo.pendingSyncCount
    ) { ge, inc, b, al, ps -> FinanceBundle(ge, inc, b, al, ps) }

    val uiState: StateFlow<MainUiState> = combine(
        coreFlow,
        peopleFlow,
        financeFlow,
        repo.settings,
        combine(_dateFilter, _isUnlocked) { f, u -> f to u }
    ) { core, people, fin, settings, (filter, unlockedState) ->
        if (!initialPinCheckDone) {
            initialPinCheckDone = true
            if (!settings.pinEnabled || settings.pinHash.isBlank()) {
                _isUnlocked.value = true
            }
        }
        val effectiveUnlocked = !settings.pinEnabled || settings.pinHash.isBlank() || unlockedState

        val (startMs, endMs) = Formatters.dateRangeForFilter(filter, settings.financialYearStartMonth)

        val projSummaries = core.projects.map {
            FinancialCalculator.calculateProjectSummary(
                project = it,
                transactions = core.projectTx,
                vehicleExpenses = core.vehicleExp,
                labourPayments = people.labourPay,
                generalExpenses = fin.generalExp,
                incomes = fin.incomes,
                advances = people.advances,
                attendance = people.attendance,
            )
        }

        val vehSummaries = core.vehicles.map {
            FinancialCalculator.calculateVehicleSummary(it, core.vehicleExp)
        }

        val empSummaries = people.employees.map {
            FinancialCalculator.calculateEmployeeSummary(
                employee = it,
                attendance = people.attendance,
                labourPayments = people.labourPay,
                salaryPayments = people.salaryPay,
                advances = people.advances,
                settings = settings,
            )
        }

        val dash = FinancialCalculator.calculateDashboardMetrics(
            projects = core.projects,
            projectTx = core.projectTx,
            vehicleExpenses = core.vehicleExp,
            employees = people.employees,
            attendance = people.attendance,
            labourPayments = people.labourPay,
            salaryPayments = people.salaryPay,
            advances = people.advances,
            generalExpenses = fin.generalExp,
            incomes = fin.incomes,
            settings = settings,
            rangeStart = startMs,
            rangeEnd = endMs,
        )

        MainUiState(
            isLoading = false,
            settings = settings,
            selectedDateFilter = filter,
            projects = core.projects,
            projectSummaries = projSummaries,
            projectTransactions = core.projectTx,
            vehicles = core.vehicles,
            vehicleSummaries = vehSummaries,
            vehicleExpenses = core.vehicleExp,
            maintenanceRecords = core.maintenance,
            employees = people.employees,
            employeeSummaries = empSummaries,
            attendance = people.attendance,
            labourPayments = people.labourPay,
            salaryPayments = people.salaryPay,
            advances = people.advances,
            generalExpenses = fin.generalExp,
            incomes = fin.incomes,
            bills = fin.bills,
            auditLogs = fin.auditLogs,
            pendingSyncCount = fin.pendingSync,
            dashboardMetrics = dash,
            isUnlocked = effectiveUnlocked,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(isLoading = true)
    )

    fun setDateFilter(filter: DateFilter) { _dateFilter.value = filter }
    fun unlockApp() { _isUnlocked.value = true }
    fun lockApp() { _isUnlocked.value = false }
    fun notify(message: String) { _snackbar.tryEmit(message) }

    // Projects
    fun saveProject(project: ProjectEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.saveProject(project)
            notify(if (project.id > 0) "Project updated" else "Project created")
            onSaved(id)
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repo.deleteProject(project)
            notify("Project deleted")
        }
    }

    fun addProjectTx(tx: ProjectTransactionEntity, alsoBill: Boolean = false) {
        viewModelScope.launch {
            repo.addProjectTransaction(tx, alsoBill)
            notify("Transaction saved")
        }
    }

    // Vehicles
    fun saveVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repo.saveVehicle(vehicle)
            notify(if (vehicle.id > 0) "Vehicle updated" else "Vehicle added")
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repo.deleteVehicle(vehicle)
            notify("Vehicle deleted")
        }
    }

    fun addVehicleExpense(exp: VehicleExpenseEntity) {
        viewModelScope.launch {
            repo.addVehicleExpense(exp)
            notify("Vehicle expense saved")
        }
    }

    fun deleteVehicleExpense(exp: VehicleExpenseEntity) {
        viewModelScope.launch {
            repo.deleteVehicleExpense(exp)
            notify("Expense removed")
        }
    }

    // Employees & Attendance
    fun saveEmployee(emp: EmployeeEntity, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.saveEmployee(emp)) {
                is OperationResult.Success -> { notify(res.message); onDone(true) }
                is OperationResult.Error -> { notify(res.message); onDone(false) }
                is OperationResult.Warning -> { notify(res.message); onDone(false) }
            }
        }
    }

    fun deleteEmployee(emp: EmployeeEntity) {
        viewModelScope.launch {
            repo.deleteEmployee(emp)
            notify("Employee deleted")
        }
    }

    fun markAttendance(emp: EmployeeEntity, dateKey: String, status: String, projectId: Long? = null) {
        viewModelScope.launch {
            val res = repo.markAttendance(emp, dateKey, status, projectId)
            if (res is OperationResult.Success) notify("${emp.name}: $status")
        }
    }

    fun markBulkAttendance(employees: List<EmployeeEntity>, dateKey: String, status: String, projectId: Long? = null) {
        viewModelScope.launch {
            repo.markBulkAttendance(employees, dateKey, status, projectId)
            notify("Marked ${employees.size} staff as $status")
        }
    }

    fun addLabourPayment(payment: LabourPaymentEntity, allowDup: Boolean = false, onDuplicate: (String) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.addLabourPayment(payment, allowDup)) {
                is OperationResult.Success -> notify(res.message)
                is OperationResult.Warning -> onDuplicate(res.message)
                is OperationResult.Error -> notify(res.message)
            }
        }
    }

    fun deleteLabourPayment(payment: LabourPaymentEntity) {
        viewModelScope.launch {
            repo.deleteLabourPayment(payment)
            notify("Labour payment deleted")
        }
    }

    fun addSalaryPayment(payment: SalaryPaymentEntity, allowDup: Boolean = false, onDuplicate: (String) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.addSalaryPayment(payment, allowDup)) {
                is OperationResult.Success -> notify(res.message)
                is OperationResult.Warning -> onDuplicate(res.message)
                is OperationResult.Error -> notify(res.message)
            }
        }
    }

    fun addAdvance(advance: AdvanceEntity) {
        viewModelScope.launch {
            repo.addAdvance(advance)
            notify("Advance recorded")
        }
    }

    fun deleteAdvance(advance: AdvanceEntity) {
        viewModelScope.launch {
            repo.deleteAdvance(advance)
            notify("Advance deleted")
        }
    }

    fun addGeneralExpense(exp: GeneralExpenseEntity) {
        viewModelScope.launch {
            repo.addGeneralExpense(exp)
            notify("Expense saved")
        }
    }

    fun addIncome(income: IncomeEntity) {
        viewModelScope.launch {
            repo.addIncome(income)
            notify("Income recorded")
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repo.deleteBill(bill)
            notify("Bill deleted")
        }
    }

    fun deleteUnifiedTransaction(rawType: String, rawId: Long) {
        viewModelScope.launch {
            repo.deleteTransactionByUnified(rawType, rawId)
            notify("Transaction deleted")
        }
    }

    fun updateSettings(settings: SettingsEntity) {
        viewModelScope.launch {
            repo.updateSettings(settings)
        }
    }

    fun createBackup(context: Context, onComplete: (File) -> Unit) {
        viewModelScope.launch {
            val file = repo.createBackupFile(context)
            notify("Backup saved: ${file.name}")
            onComplete(file)
        }
    }

    fun resetSampleData() {
        viewModelScope.launch {
            repo.resetAndReseedSampleData()
            notify("Sample data restored")
        }
    }
}
