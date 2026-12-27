package com.example.util

import com.example.data.db.AdvanceEntity
import com.example.data.db.AttendanceEntity
import com.example.data.db.EmployeeEntity
import com.example.data.db.GeneralExpenseEntity
import com.example.data.db.IncomeEntity
import com.example.data.db.LabourPaymentEntity
import com.example.data.db.ProjectEntity
import com.example.data.db.ProjectTransactionEntity
import com.example.data.db.SalaryPaymentEntity
import com.example.data.db.SettingsEntity
import com.example.data.db.VehicleEntity
import com.example.data.db.VehicleExpenseEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.ProjectType
import kotlin.math.max
import kotlin.math.roundToLong

data class ProjectSummary(
    val project: ProjectEntity,
    val contractValuePaise: Long,
    val totalIncomePaise: Long,
    val totalReceivedPaise: Long,
    val advanceReceivedPaise: Long,
    val labourExpensePaise: Long,
    val craneExpensePaise: Long,
    val tractorExpensePaise: Long,
    val foodExpensePaise: Long,
    val fuelVehicleExpensePaise: Long,
    val otherExpensePaise: Long,
    val totalExpensePaise: Long,
    val profitLossPaise: Long,
    val pendingReceivablePaise: Long,
    val rentLabourTotalPaise: Long,
    val rentCraneTotalPaise: Long,
    val rentTractorTotalPaise: Long,
    val rentFoodTotalPaise: Long,
    val totalDaysTaken: Int,
    val uniqueLabourerCount: Int,
)

data class VehicleSummary(
    val vehicle: VehicleEntity,
    val fuelExpensePaise: Long,
    val maintenanceExpensePaise: Long,
    val travelOtherExpensePaise: Long,
    val totalExpensePaise: Long,
    val totalFuelLiters: Double,
    val distanceTravelledKm: Long,
    val fuelEfficiencyKmPerL: Double,
    val expenseCount: Int,
)

data class EmployeeSummary(
    val employee: EmployeeEntity,
    val presentDays: Int,
    val halfDays: Int,
    val absentDays: Int,
    val leaveDays: Int,
    val effectiveWorkingDays: Double,
    val earnedSalaryPaise: Long,
    val advancesGivenPaise: Long,
    val totalPaidPaise: Long,
    val pendingSalaryPaise: Long,
)

data class UnifiedTransaction(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val amountPaise: Long,
    val isIncome: Boolean,
    val isAdvance: Boolean = false,
    val paymentMethod: String,
    val dateMillis: Long,
    val projectId: Long? = null,
    val vehicleId: Long? = null,
    val rawType: String,
    val rawId: Long,
)

data class DashboardMetrics(
    val totalIncomePaise: Long,
    val totalProjectExpensesPaise: Long,
    val totalVehicleExpensesPaise: Long,
    val totalEmployeeSalaryPaise: Long,
    val totalLabourPaymentsPaise: Long,
    val totalAdvancesReceivedPaise: Long,
    val totalPendingPaymentsPaise: Long,
    val totalOutstandingReceivablePaise: Long,
    val netProfitLossPaise: Long,
    val totalAllExpensesPaise: Long,
    val dailyExpenses: List<Pair<String, Long>>,
    val weeklyCashflow: List<Triple<String, Long, Long>>, // label, income, expense
    val recentTransactions: List<UnifiedTransaction>,
)

object FinancialCalculator {

    fun calculateProjectSummary(
        project: ProjectEntity,
        transactions: List<ProjectTransactionEntity>,
        vehicleExpenses: List<VehicleExpenseEntity>,
        labourPayments: List<LabourPaymentEntity>,
        generalExpenses: List<GeneralExpenseEntity>,
        incomes: List<IncomeEntity>,
        advances: List<AdvanceEntity>,
        attendance: List<AttendanceEntity>,
        rangeStart: Long = 0L,
        rangeEnd: Long = Long.MAX_VALUE,
    ): ProjectSummary {
        val pTx = transactions.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }
        val pVExp = vehicleExpenses.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }
        val pLabPay = labourPayments.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }
        val pGenExp = generalExpenses.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }
        val pInc = incomes.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }
        val pAdv = advances.filter {
            it.projectId == project.id &&
                it.direction == "RECEIVED_FROM_CLIENT" &&
                it.dateMillis in rangeStart..rangeEnd
        }
        val pAtt = attendance.filter { it.projectId == project.id && it.dateMillis in rangeStart..rangeEnd }

        val rentLab = project.rentLabourRatePaise * project.rentLabourQty
        val rentCrane = project.rentCraneRatePaise * project.rentCraneQty
        val rentTractor = project.rentTractorRatePaise * project.rentTractorQty
        val rentFood = project.rentFoodRatePaise * project.rentFoodQty

        val baseContract = when (project.type) {
            ProjectType.RENT_BASIS.name -> rentLab + rentCrane + rentTractor + rentFood
            else -> project.fixedAmountPaise
        }
        val totalIncomeForProfit = baseContract + project.additionalIncomePaise + pInc.sumOf { it.amountPaise }

        val advReceived = pAdv.sumOf { it.amountPaise } + pTx.filter { it.txType == "ADVANCE" }.sumOf { it.amountPaise }
        val directReceived = pTx.filter { it.txType == "INCOME" }.sumOf { it.amountPaise } + pInc.sumOf { it.amountPaise }
        val totalReceived = advReceived + directReceived

        val labourTx = pTx.filter { it.txType == "EXPENSE" && it.category == "LABOUR" }.sumOf { it.amountPaise }
        val labourExp = labourTx + pLabPay.sumOf { it.amountPaise }

        val craneExp = pTx.filter { it.txType == "EXPENSE" && it.category == "CRANE" }.sumOf { it.amountPaise } +
            pGenExp.filter { it.category == "CRANE" }.sumOf { it.amountPaise }

        val tractorExp = pTx.filter { it.txType == "EXPENSE" && it.category == "TRACTOR" }.sumOf { it.amountPaise } +
            pGenExp.filter { it.category == "TRACTOR" }.sumOf { it.amountPaise }

        val foodExp = pTx.filter { it.txType == "EXPENSE" && it.category == "FOOD" }.sumOf { it.amountPaise } +
            pGenExp.filter { it.category == "FOOD" }.sumOf { it.amountPaise }

        val fuelVehExp = pTx.filter {
            it.txType == "EXPENSE" && it.category in setOf("PETROL", "DIESEL", "VEHICLE_MAINTENANCE", "OTHER_VEHICLE")
        }.sumOf { it.amountPaise } + pVExp.sumOf { it.amountPaise }

        val otherExp = pTx.filter {
            it.txType == "EXPENSE" && it.category !in setOf("LABOUR", "CRANE", "TRACTOR", "FOOD", "PETROL", "DIESEL", "VEHICLE_MAINTENANCE", "OTHER_VEHICLE")
        }.sumOf { it.amountPaise } + pGenExp.filter {
            it.category !in setOf("CRANE", "TRACTOR", "FOOD")
        }.sumOf { it.amountPaise }

        val totalExpense = labourExp + craneExp + tractorExp + foodExp + fuelVehExp + otherExp
        val profitLoss = totalIncomeForProfit - totalExpense
        val pendingReceivable = max(0L, totalIncomeForProfit - totalReceived)
        val endRef = project.completionDateMillis ?: System.currentTimeMillis()
        val daysTaken = Formatters.daysBetween(project.startDateMillis, endRef)
        val uniqueLabourers = pAtt.map { it.employeeId }.distinct().size

        return ProjectSummary(
            project = project,
            contractValuePaise = baseContract,
            totalIncomePaise = totalIncomeForProfit,
            totalReceivedPaise = totalReceived,
            advanceReceivedPaise = advReceived,
            labourExpensePaise = labourExp,
            craneExpensePaise = craneExp,
            tractorExpensePaise = tractorExp,
            foodExpensePaise = foodExp,
            fuelVehicleExpensePaise = fuelVehExp,
            otherExpensePaise = otherExp,
            totalExpensePaise = totalExpense,
            profitLossPaise = profitLoss,
            pendingReceivablePaise = pendingReceivable,
            rentLabourTotalPaise = rentLab,
            rentCraneTotalPaise = rentCrane,
            rentTractorTotalPaise = rentTractor,
            rentFoodTotalPaise = rentFood,
            totalDaysTaken = daysTaken,
            uniqueLabourerCount = uniqueLabourers,
        )
    }

    fun calculateVehicleSummary(
        vehicle: VehicleEntity,
        expenses: List<VehicleExpenseEntity>,
        rangeStart: Long = 0L,
        rangeEnd: Long = Long.MAX_VALUE,
    ): VehicleSummary {
        val vExp = expenses.filter { it.vehicleId == vehicle.id && it.dateMillis in rangeStart..rangeEnd }
        val fuel = vExp.filter { it.category == "DIESEL" || it.category == "PETROL" }.sumOf { it.amountPaise }
        val maint = vExp.filter { it.category in setOf("MAINTENANCE", "REPAIR", "SERVICE") }.sumOf { it.amountPaise }
        val other = vExp.filter { it.category in setOf("TRAVEL", "OTHER") }.sumOf { it.amountPaise }
        val liters = vExp.sumOf { it.fuelLitersMilli } / 1000.0
        val maxOdo = max(vehicle.currentOdometer, vExp.maxOfOrNull { it.odometerReading } ?: vehicle.openingOdometer)
        val dist = max(0L, maxOdo - vehicle.openingOdometer)
        val eff = if (liters > 0.0 && dist > 0L) dist.toDouble() / liters else 0.0

        return VehicleSummary(
            vehicle = vehicle,
            fuelExpensePaise = fuel,
            maintenanceExpensePaise = maint,
            travelOtherExpensePaise = other,
            totalExpensePaise = fuel + maint + other,
            totalFuelLiters = liters,
            distanceTravelledKm = dist,
            fuelEfficiencyKmPerL = eff,
            expenseCount = vExp.size
        )
    }

    fun calculateEmployeeSummary(
        employee: EmployeeEntity,
        attendance: List<AttendanceEntity>,
        labourPayments: List<LabourPaymentEntity>,
        salaryPayments: List<SalaryPaymentEntity>,
        advances: List<AdvanceEntity>,
        settings: SettingsEntity,
        rangeStart: Long = 0L,
        rangeEnd: Long = Long.MAX_VALUE,
    ): EmployeeSummary {
        val eAtt = attendance.filter { it.employeeId == employee.id && it.dateMillis in rangeStart..rangeEnd }
        val present = eAtt.count { it.status == AttendanceStatus.PRESENT.name }
        val half = eAtt.count { it.status == AttendanceStatus.HALF_DAY.name }
        val absent = eAtt.count { it.status == AttendanceStatus.ABSENT.name }
        val leave = eAtt.count { it.status == AttendanceStatus.LEAVE.name }

        val halfFactor = settings.halfDayFactorPercent.coerceIn(1, 100) / 100.0
        val effectiveDays = present + (half * halfFactor)

        val earnedPaise = if (employee.type == "PERMANENT") {
            val workingDaysBase = settings.monthlyWorkingDays.coerceAtLeast(1)
            if (eAtt.isEmpty()) {
                employee.monthlySalaryPaise
            } else {
                val prorated = ((employee.monthlySalaryPaise.toDouble() / workingDaysBase) * effectiveDays).roundToLong()
                minOf(prorated, employee.monthlySalaryPaise)
            }
        } else {
            val fullSum = eAtt.filter { it.status == AttendanceStatus.PRESENT.name }.sumOf {
                if (it.dailyRateSnapshotPaise > 0) it.dailyRateSnapshotPaise else employee.dailySalaryPaise
            }
            val halfSum = eAtt.filter { it.status == AttendanceStatus.HALF_DAY.name }.sumOf {
                val rate = if (it.dailyRateSnapshotPaise > 0) it.dailyRateSnapshotPaise else employee.dailySalaryPaise
                (rate * halfFactor).roundToLong()
            }
            fullSum + halfSum
        }

        val advGiven = advances.filter {
            it.employeeId == employee.id &&
                it.direction == "GIVEN_TO_EMPLOYEE" &&
                it.dateMillis in rangeStart..rangeEnd
        }.sumOf { it.amountPaise }

        val labPaid = labourPayments.filter {
            it.employeeId == employee.id && it.dateMillis in rangeStart..rangeEnd
        }.sumOf { it.amountPaise }

        val salPaid = salaryPayments.filter {
            it.employeeId == employee.id && it.dateMillis in rangeStart..rangeEnd
        }.sumOf { it.amountPaise }

        val totalPaid = labPaid + salPaid
        val pending = earnedPaise - advGiven - totalPaid

        return EmployeeSummary(
            employee = employee,
            presentDays = present,
            halfDays = half,
            absentDays = absent,
            leaveDays = leave,
            effectiveWorkingDays = effectiveDays,
            earnedSalaryPaise = earnedPaise,
            advancesGivenPaise = advGiven,
            totalPaidPaise = totalPaid,
            pendingSalaryPaise = pending
        )
    }

    fun calculateDashboardMetrics(
        projects: List<ProjectEntity>,
        projectTx: List<ProjectTransactionEntity>,
        vehicleExpenses: List<VehicleExpenseEntity>,
        employees: List<EmployeeEntity>,
        attendance: List<AttendanceEntity>,
        labourPayments: List<LabourPaymentEntity>,
        salaryPayments: List<SalaryPaymentEntity>,
        advances: List<AdvanceEntity>,
        generalExpenses: List<GeneralExpenseEntity>,
        incomes: List<IncomeEntity>,
        settings: SettingsEntity,
        rangeStart: Long,
        rangeEnd: Long,
    ): DashboardMetrics {
        val fTx = projectTx.filter { it.dateMillis in rangeStart..rangeEnd }
        val fVExp = vehicleExpenses.filter { it.dateMillis in rangeStart..rangeEnd }
        val fLabPay = labourPayments.filter { it.dateMillis in rangeStart..rangeEnd }
        val fSalPay = salaryPayments.filter { it.dateMillis in rangeStart..rangeEnd }
        val fAdv = advances.filter { it.dateMillis in rangeStart..rangeEnd }
        val fGen = generalExpenses.filter { it.dateMillis in rangeStart..rangeEnd }
        val fInc = incomes.filter { it.dateMillis in rangeStart..rangeEnd }

        val advReceived = fAdv.filter { it.direction == "RECEIVED_FROM_CLIENT" }.sumOf { it.amountPaise } +
            fTx.filter { it.txType == "ADVANCE" }.sumOf { it.amountPaise }

        val totalIncome = fTx.filter { it.txType == "INCOME" }.sumOf { it.amountPaise } +
            fInc.sumOf { it.amountPaise } +
            advReceived

        val totalProjExp = fTx.filter { it.txType == "EXPENSE" }.sumOf { it.amountPaise } +
            fGen.sumOf { it.amountPaise }
        val totalVehExp = fVExp.sumOf { it.amountPaise }
        val totalEmpSal = fSalPay.sumOf { it.amountPaise }
        val totalLabPay = fLabPay.sumOf { it.amountPaise }
        val totalAllExp = totalProjExp + totalVehExp + totalEmpSal + totalLabPay

        val pendingEmpPayments = employees.sumOf {
            max(0L, calculateEmployeeSummary(it, attendance, labourPayments, salaryPayments, advances, settings).pendingSalaryPaise)
        }
        val outstandingReceivables = projects.sumOf {
            calculateProjectSummary(it, projectTx, vehicleExpenses, labourPayments, generalExpenses, incomes, advances, attendance).pendingReceivablePaise
        }

        // Daily expenses chart (last 7 days)
        val cal = java.util.Calendar.getInstance()
        val dailyList = mutableListOf<Pair<String, Long>>()
        val dayFmt = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
        val keyFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        for (i in 6 downTo 0) {
            val dCal = (cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, -i) }
            val dk = keyFmt.format(dCal.time)
            val expSum = projectTx.filter { it.txType == "EXPENSE" && Formatters.formatDateKey(it.dateMillis) == dk }.sumOf { it.amountPaise } +
                vehicleExpenses.filter { Formatters.formatDateKey(it.dateMillis) == dk }.sumOf { it.amountPaise } +
                generalExpenses.filter { Formatters.formatDateKey(it.dateMillis) == dk }.sumOf { it.amountPaise } +
                labourPayments.filter { it.dateKey == dk }.sumOf { it.amountPaise } +
                salaryPayments.filter { Formatters.formatDateKey(it.dateMillis) == dk }.sumOf { it.amountPaise }
            dailyList.add(dayFmt.format(dCal.time) to expSum)
        }

        // Weekly income vs expense (4 weeks)
        val weeklyList = mutableListOf<Triple<String, Long, Long>>()
        for (w in 3 downTo 0) {
            val wEnd = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, -w * 7)
                set(java.util.Calendar.HOUR_OF_DAY, 23)
                set(java.util.Calendar.MINUTE, 59)
            }.timeInMillis
            val wStart = wEnd - (6L * 24L * 60L * 60L * 1000L) - (23L * 3600L * 1000L)
            val wInc = projectTx.filter { (it.txType == "INCOME" || it.txType == "ADVANCE") && it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                incomes.filter { it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                advances.filter { it.direction == "RECEIVED_FROM_CLIENT" && it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise }
            val wExp = projectTx.filter { it.txType == "EXPENSE" && it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                vehicleExpenses.filter { it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                generalExpenses.filter { it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                labourPayments.filter { it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise } +
                salaryPayments.filter { it.dateMillis in wStart..wEnd }.sumOf { it.amountPaise }
            weeklyList.add(Triple("W${4 - w}", wInc, wExp))
        }

        val projMap = projects.associateBy { it.id }
        val empMap = employees.associateBy { it.id }

        val unified = mutableListOf<UnifiedTransaction>()
        fTx.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "ptx_${it.id}",
                    title = it.title,
                    subtitle = projMap[it.projectId]?.name ?: "Project",
                    category = it.category,
                    amountPaise = it.amountPaise,
                    isIncome = it.txType == "INCOME" || it.txType == "ADVANCE",
                    isAdvance = it.txType == "ADVANCE",
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    rawType = "PROJECT_TX",
                    rawId = it.id,
                )
            )
        }
        fVExp.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "vexp_${it.id}",
                    title = "${it.category.lowercase().replaceFirstChar(Char::uppercase)} Expense",
                    subtitle = projMap[it.projectId]?.name ?: "Fleet Vehicle",
                    category = it.category,
                    amountPaise = it.amountPaise,
                    isIncome = false,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    vehicleId = it.vehicleId,
                    rawType = "VEHICLE_EXP",
                    rawId = it.id,
                )
            )
        }
        fLabPay.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "lab_${it.id}",
                    title = "Labour Wage • ${empMap[it.employeeId]?.name ?: "Worker"}",
                    subtitle = projMap[it.projectId]?.name ?: "${it.workDaysCount} day(s)",
                    category = "LABOUR",
                    amountPaise = it.amountPaise,
                    isIncome = false,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    rawType = "LABOUR_PAY",
                    rawId = it.id,
                )
            )
        }
        fSalPay.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "sal_${it.id}",
                    title = "Salary • ${empMap[it.employeeId]?.name ?: "Staff"}",
                    subtitle = it.monthKey,
                    category = "SALARY",
                    amountPaise = it.amountPaise,
                    isIncome = false,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    rawType = "SALARY_PAY",
                    rawId = it.id,
                )
            )
        }
        fGen.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "gen_${it.id}",
                    title = it.title,
                    subtitle = projMap[it.projectId]?.name ?: "General Expense",
                    category = it.category,
                    amountPaise = it.amountPaise,
                    isIncome = false,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    vehicleId = it.vehicleId,
                    rawType = "GENERAL_EXP",
                    rawId = it.id,
                )
            )
        }
        fInc.forEach {
            unified.add(
                UnifiedTransaction(
                    id = "inc_${it.id}",
                    title = it.title,
                    subtitle = projMap[it.projectId]?.name ?: "Business Income",
                    category = "INCOME",
                    amountPaise = it.amountPaise,
                    isIncome = true,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    rawType = "INCOME",
                    rawId = it.id,
                )
            )
        }
        fAdv.forEach {
            val isClient = it.direction == "RECEIVED_FROM_CLIENT"
            unified.add(
                UnifiedTransaction(
                    id = "adv_${it.id}",
                    title = if (isClient) "Client Advance" else "Advance • ${empMap[it.employeeId]?.name ?: "Staff"}",
                    subtitle = projMap[it.projectId]?.name ?: "Advance",
                    category = "ADVANCE",
                    amountPaise = it.amountPaise,
                    isIncome = isClient,
                    isAdvance = true,
                    paymentMethod = it.paymentMethod,
                    dateMillis = it.dateMillis,
                    projectId = it.projectId,
                    rawType = "ADVANCE",
                    rawId = it.id,
                )
            )
        }

        return DashboardMetrics(
            totalIncomePaise = totalIncome,
            totalProjectExpensesPaise = totalProjExp,
            totalVehicleExpensesPaise = totalVehExp,
            totalEmployeeSalaryPaise = totalEmpSal,
            totalLabourPaymentsPaise = totalLabPay,
            totalAdvancesReceivedPaise = advReceived,
            totalPendingPaymentsPaise = pendingEmpPayments,
            totalOutstandingReceivablePaise = outstandingReceivables,
            netProfitLossPaise = totalIncome - totalAllExp,
            totalAllExpensesPaise = totalAllExp,
            dailyExpenses = dailyList,
            weeklyCashflow = weeklyList,
            recentTransactions = unified.sortedByDescending { it.dateMillis },
        )
    }
}
