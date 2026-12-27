package com.example.data.db

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DatabaseSeeder {
    private val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun daysAgo(days: Int, hour: Int = 10): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun dateKey(millis: Long): String = keyFmt.format(millis)

    private fun monthKey(millis: Long): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(millis)

    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.settingsDao().get() == null) {
            db.settingsDao().upsert(SettingsEntity())
        }
        if (db.projectDao().count() > 0) return

        // Project Categories
        val catRes = db.projectCategoryDao().insert(
            ProjectCategoryEntity(name = "Residential", description = "Homes, villas, apartments")
        )
        val catInfra = db.projectCategoryDao().insert(
            ProjectCategoryEntity(name = "Civil & Infra", description = "Roads, culverts, earthwork")
        )
        val catComm = db.projectCategoryDao().insert(
            ProjectCategoryEntity(name = "Commercial", description = "Shops, warehouses, offices")
        )

        // Projects (Fixed Amount, Rent Basis, Work-Based Fixed)
        val p1 = db.projectDao().insert(
            ProjectEntity(
                name = "Lakshmi Villa Foundation",
                clientName = "Mr. Sundararajan",
                location = "Anna Nagar, Chennai",
                type = "FIXED_AMOUNT",
                status = "ACTIVE",
                categoryId = catRes,
                fixedAmountPaise = 480_000_00L, // ₹4,80,000
                additionalIncomePaise = 35_000_00L,
                startDateMillis = daysAgo(24),
                completionPercent = 72,
                notes = "Column footing, plinth beam, earthwork filling included."
            )
        )
        val p2 = db.projectDao().insert(
            ProjectEntity(
                name = "SH-49 Culvert Rent Hire",
                clientName = "Kaveri Infra Ltd",
                location = "Trichy Bypass",
                type = "RENT_BASIS",
                status = "ACTIVE",
                categoryId = catInfra,
                rentLabourRatePaise = 800_00L,
                rentLabourQty = 42,
                rentCraneRatePaise = 12_500_00L,
                rentCraneQty = 8,
                rentTractorRatePaise = 4_500_00L,
                rentTractorQty = 14,
                rentFoodRatePaise = 220_00L,
                rentFoodQty = 42,
                startDateMillis = daysAgo(18),
                completionPercent = 58,
                notes = "Daily crane, tractor & crew deployment on hourly/daily rent."
            )
        )
        val p3 = db.projectDao().insert(
            ProjectEntity(
                name = "Velan Cold Storage Slab",
                clientName = "Velan Agro Foods",
                location = "Coimbatore",
                type = "WORK_BASED_FIXED",
                status = "ACTIVE",
                categoryId = catComm,
                fixedAmountPaise = 620_000_00L, // ₹6,20,000
                startDateMillis = daysAgo(14),
                completionPercent = 45,
                notes = "Fixed quote per sq.ft slab concreting + curing."
            )
        )
        val p4 = db.projectDao().insert(
            ProjectEntity(
                name = "Karpagam Compound Wall",
                clientName = "Karpagam Trust",
                location = "Madurai",
                type = "FIXED_AMOUNT",
                status = "COMPLETED",
                categoryId = catRes,
                fixedAmountPaise = 165_000_00L,
                startDateMillis = daysAgo(45),
                completionDateMillis = daysAgo(12),
                completionPercent = 100,
                notes = "Completed ahead of schedule with plastering."
            )
        )

        // Vehicles
        val vCrane = db.vehicleDao().insert(
            VehicleEntity(
                name = "ACE Hydra Crane 14T",
                registrationNumber = "TN 09 CM 4412",
                type = "CRANE",
                driverName = "Senthil Kumar",
                fuelType = "DIESEL",
                openingOdometer = 14_200,
                currentOdometer = 15_180,
                status = "ACTIVE"
            )
        )
        val vTractor = db.vehicleDao().insert(
            VehicleEntity(
                name = "Mahindra Arjun 605",
                registrationNumber = "TN 45 BK 8821",
                type = "TRACTOR",
                driverName = "Murugesan P",
                fuelType = "DIESEL",
                openingOdometer = 8_640,
                currentOdometer = 9_390,
                status = "ACTIVE"
            )
        )
        val vLorry = db.vehicleDao().insert(
            VehicleEntity(
                name = "Ashok Leyland Tipper",
                registrationNumber = "TN 38 DT 2109",
                type = "LORRY",
                driverName = "Karthikeyan R",
                fuelType = "DIESEL",
                openingOdometer = 42_100,
                currentOdometer = 43_860,
                status = "ACTIVE"
            )
        )
        val vBike = db.vehicleDao().insert(
            VehicleEntity(
                name = "Site Supervisor Bike",
                registrationNumber = "TN 07 EX 5530",
                type = "OTHER",
                driverName = "Arunachalam",
                fuelType = "PETROL",
                openingOdometer = 12_300,
                currentOdometer = 13_110,
                status = "MAINTENANCE"
            )
        )

        // Employees (Permanent + Daily Wage)
        val e1 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "EMP-001",
                name = "Senthil Kumar",
                phone = "98401 22104",
                role = "Crane Operator",
                type = "PERMANENT",
                monthlySalaryPaise = 28_000_00L,
                joiningDateMillis = daysAgo(420),
                paymentDetails = "HDFC ••4821"
            )
        )
        val e2 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "EMP-002",
                name = "Karthikeyan R",
                phone = "98422 10398",
                role = "Tipper Driver",
                type = "PERMANENT",
                monthlySalaryPaise = 22_000_00L,
                joiningDateMillis = daysAgo(310),
                paymentDetails = "SBI ••9912"
            )
        )
        val e3 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "LAB-101",
                name = "Muthuvel S",
                phone = "97890 44211",
                role = "Head Mason",
                type = "DAILY_WAGE",
                dailySalaryPaise = 950_00L,
                joiningDateMillis = daysAgo(180),
                paymentDetails = "GPay • 9789044211"
            )
        )
        val e4 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "LAB-102",
                name = "Pandi M",
                phone = "96550 88213",
                role = "Bar Bender",
                type = "DAILY_WAGE",
                dailySalaryPaise = 850_00L,
                joiningDateMillis = daysAgo(140),
                paymentDetails = "Cash"
            )
        )
        val e5 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "LAB-103",
                name = "Selvi K",
                phone = "94432 71890",
                role = "Site Helper",
                type = "DAILY_WAGE",
                dailySalaryPaise = 650_00L,
                joiningDateMillis = daysAgo(120),
                paymentDetails = "Cash"
            )
        )
        val e6 = db.employeeDao().insert(
            EmployeeEntity(
                employeeCode = "LAB-104",
                name = "Ramesh V",
                phone = "99405 63120",
                role = "Coolie / Helper",
                type = "DAILY_WAGE",
                dailySalaryPaise = 750_00L,
                joiningDateMillis = daysAgo(90),
                paymentDetails = "PhonePe • 9940563120"
            )
        )

        // Attendance across last 14 days
        val dailyEmployees = listOf(
            Triple(e3, 950_00L, p1),
            Triple(e4, 850_00L, p1),
            Triple(e5, 650_00L, p2),
            Triple(e6, 750_00L, p3),
        )
        for (d in 1..14) {
            val ms = daysAgo(d, 9)
            val dk = dateKey(ms)
            // Permanent staff
            db.attendanceDao().upsert(
                AttendanceEntity(
                    employeeId = e1, projectId = p2, dateKey = dk, dateMillis = ms,
                    status = if (d == 6) "LEAVE" else "PRESENT",
                    dailyRateSnapshotPaise = 28_000_00L / 26
                )
            )
            db.attendanceDao().upsert(
                AttendanceEntity(
                    employeeId = e2, projectId = p1, dateKey = dk, dateMillis = ms,
                    status = if (d == 11) "HALF_DAY" else "PRESENT",
                    dailyRateSnapshotPaise = 22_000_00L / 26
                )
            )
            dailyEmployees.forEachIndexed { idx, (empId, rate, projId) ->
                val status = when {
                    d == 7 && idx % 2 == 0 -> "ABSENT"
                    d == 4 && idx == 2 -> "HALF_DAY"
                    d == 10 && idx == 3 -> "HALF_DAY"
                    else -> "PRESENT"
                }
                db.attendanceDao().upsert(
                    AttendanceEntity(
                        employeeId = empId,
                        projectId = projId,
                        dateKey = dk,
                        dateMillis = ms,
                        status = status,
                        dailyRateSnapshotPaise = rate
                    )
                )
            }
        }

        // Labour Payments & Salary Payments
        db.labourPaymentDao().insert(
            LabourPaymentEntity(
                employeeId = e3, projectId = p1, amountPaise = 5_000_00L,
                workDaysCount = 6, dateKey = dateKey(daysAgo(6)), dateMillis = daysAgo(6),
                paymentMethod = "UPI", notes = "Weekly masonry settlement"
            )
        )
        db.labourPaymentDao().insert(
            LabourPaymentEntity(
                employeeId = e4, projectId = p1, amountPaise = 4_200_00L,
                workDaysCount = 5, dateKey = dateKey(daysAgo(5)), dateMillis = daysAgo(5),
                paymentMethod = "CASH", notes = "Weekly bar bending wages"
            )
        )
        db.labourPaymentDao().insert(
            LabourPaymentEntity(
                employeeId = e5, projectId = p2, amountPaise = 3_000_00L,
                workDaysCount = 5, dateKey = dateKey(daysAgo(4)), dateMillis = daysAgo(4),
                paymentMethod = "CASH", notes = "Site helper wages"
            )
        )
        db.salaryPaymentDao().insert(
            SalaryPaymentEntity(
                employeeId = e1, monthKey = monthKey(daysAgo(2)),
                amountPaise = 14_000_00L, dateMillis = daysAgo(2),
                paymentMethod = "BANK", notes = "Part salary transfer"
            )
        )

        // Advances (client & employee)
        db.advanceDao().insert(
            AdvanceEntity(
                direction = "RECEIVED_FROM_CLIENT", projectId = p1,
                amountPaise = 200_000_00L, paymentMethod = "BANK",
                dateMillis = daysAgo(22), notes = "Initial mobilisation advance"
            )
        )
        db.advanceDao().insert(
            AdvanceEntity(
                direction = "RECEIVED_FROM_CLIENT", projectId = p2,
                amountPaise = 85_000_00L, paymentMethod = "UPI",
                dateMillis = daysAgo(15), notes = "Crane & tractor booking advance"
            )
        )
        db.advanceDao().insert(
            AdvanceEntity(
                direction = "RECEIVED_FROM_CLIENT", projectId = p3,
                amountPaise = 180_000_00L, paymentMethod = "BANK",
                dateMillis = daysAgo(12), notes = "Slab steel advance"
            )
        )
        db.advanceDao().insert(
            AdvanceEntity(
                direction = "GIVEN_TO_EMPLOYEE", employeeId = e3, projectId = p1,
                amountPaise = 2_000_00L, paymentMethod = "CASH",
                dateMillis = daysAgo(9), notes = "Festival advance"
            )
        )
        db.advanceDao().insert(
            AdvanceEntity(
                direction = "GIVEN_TO_EMPLOYEE", employeeId = e6, projectId = p3,
                amountPaise = 1_500_00L, paymentMethod = "UPI",
                dateMillis = daysAgo(3), notes = "Medical advance"
            )
        )

        // Project Transactions
        val txList = listOf(
            ProjectTransactionEntity(projectId = p1, txType = "INCOME", category = "FIXED_PAYMENT", title = "Stage 1 Milestone", amountPaise = 150_000_00L, paymentMethod = "BANK", dateMillis = daysAgo(10)),
            ProjectTransactionEntity(projectId = p1, txType = "EXPENSE", category = "MATERIAL", title = "TMT Steel & Cement", amountPaise = 112_000_00L, paymentMethod = "BANK", billNumber = "INV-4012", dateMillis = daysAgo(18)),
            ProjectTransactionEntity(projectId = p1, txType = "EXPENSE", category = "CRANE", title = "Footing Rig Lifting", amountPaise = 24_000_00L, paymentMethod = "UPI", billNumber = "CRN-109", dateMillis = daysAgo(13)),
            ProjectTransactionEntity(projectId = p1, txType = "EXPENSE", category = "TRACTOR", title = "Excavation Soil Hauling", amountPaise = 18_500_00L, paymentMethod = "CASH", dateMillis = daysAgo(11)),
            ProjectTransactionEntity(projectId = p1, txType = "EXPENSE", category = "FOOD", title = "Team Tea & Lunch", amountPaise = 6_800_00L, paymentMethod = "CASH", dateMillis = daysAgo(3)),
            ProjectTransactionEntity(projectId = p2, txType = "INCOME", category = "RENT_PAYMENT", title = "Weekly Crane Rent Bill", amountPaise = 95_000_00L, paymentMethod = "BANK", dateMillis = daysAgo(6)),
            ProjectTransactionEntity(projectId = p2, txType = "EXPENSE", category = "DIESEL", title = "On-site Generator & Crane Fuel", amountPaise = 28_400_00L, paymentMethod = "UPI", billNumber = "DSL-882", dateMillis = daysAgo(4)),
            ProjectTransactionEntity(projectId = p2, txType = "EXPENSE", category = "FOOD", title = "Site Crew Meals", amountPaise = 4_900_00L, paymentMethod = "CASH", dateMillis = daysAgo(2)),
            ProjectTransactionEntity(projectId = p3, txType = "EXPENSE", category = "MATERIAL", title = "Ready-Mix Concrete M25", amountPaise = 164_000_00L, paymentMethod = "CHEQUE", billNumber = "RMC-220", dateMillis = daysAgo(7)),
            ProjectTransactionEntity(projectId = p3, txType = "EXPENSE", category = "TRACTOR", title = "Gravel Leveling Trips", amountPaise = 14_000_00L, paymentMethod = "CASH", dateMillis = daysAgo(5)),
            ProjectTransactionEntity(projectId = p4, txType = "INCOME", category = "FIXED_PAYMENT", title = "Final Settlement", amountPaise = 165_000_00L, paymentMethod = "BANK", dateMillis = daysAgo(12)),
            ProjectTransactionEntity(projectId = p4, txType = "EXPENSE", category = "LABOUR", title = "Masonry Contract", amountPaise = 58_000_00L, paymentMethod = "CASH", dateMillis = daysAgo(18)),
            ProjectTransactionEntity(projectId = p4, txType = "EXPENSE", category = "MATERIAL", title = "Bricks & River Sand", amountPaise = 49_500_00L, paymentMethod = "BANK", billNumber = "BRK-094", dateMillis = daysAgo(25)),
        )
        txList.forEach { db.projectTransactionDao().insert(it) }

        // Vehicle Expenses
        val vExpList = listOf(
            VehicleExpenseEntity(vehicleId = vCrane, projectId = p2, category = "DIESEL", amountPaise = 9_600_00L, fuelLitersMilli = 100_000L, odometerReading = 14_650, paymentMethod = "UPI", billNumber = "HP-1120", dateMillis = daysAgo(12), notes = "Full tank diesel"),
            VehicleExpenseEntity(vehicleId = vCrane, projectId = p2, category = "DIESEL", amountPaise = 8_640_00L, fuelLitersMilli = 90_000L, odometerReading = 15_180, paymentMethod = "CASH", billNumber = "HP-1198", dateMillis = daysAgo(2), notes = "Refill on Trichy road"),
            VehicleExpenseEntity(vehicleId = vCrane, projectId = null, category = "SERVICE", amountPaise = 11_500_00L, odometerReading = 14_900, paymentMethod = "BANK", billNumber = "SRV-405", dateMillis = daysAgo(8), notes = "Hydraulic hose & oil service"),
            VehicleExpenseEntity(vehicleId = vTractor, projectId = p1, category = "DIESEL", amountPaise = 4_800_00L, fuelLitersMilli = 50_000L, odometerReading = 9_020, paymentMethod = "CASH", dateMillis = daysAgo(9)),
            VehicleExpenseEntity(vehicleId = vTractor, projectId = p3, category = "DIESEL", amountPaise = 5_280_00L, fuelLitersMilli = 55_000L, odometerReading = 9_390, paymentMethod = "UPI", dateMillis = daysAgo(1)),
            VehicleExpenseEntity(vehicleId = vLorry, projectId = p1, category = "DIESEL", amountPaise = 14_400_00L, fuelLitersMilli = 150_000L, odometerReading = 42_900, paymentMethod = "BANK", billNumber = "IOC-553", dateMillis = daysAgo(7)),
            VehicleExpenseEntity(vehicleId = vLorry, projectId = p3, category = "DIESEL", amountPaise = 12_480_00L, fuelLitersMilli = 130_000L, odometerReading = 43_860, paymentMethod = "UPI", billNumber = "IOC-609", dateMillis = daysAgo(0)),
            VehicleExpenseEntity(vehicleId = vLorry, projectId = null, category = "REPAIR", amountPaise = 7_800_00L, odometerReading = 43_200, paymentMethod = "CASH", dateMillis = daysAgo(5), notes = "Leaf spring bush replacement"),
            VehicleExpenseEntity(vehicleId = vBike, projectId = p1, category = "PETROL", amountPaise = 1_050_00L, fuelLitersMilli = 10_000L, odometerReading = 13_110, paymentMethod = "UPI", dateMillis = daysAgo(3)),
            VehicleExpenseEntity(vehicleId = vBike, projectId = null, category = "MAINTENANCE", amountPaise = 2_400_00L, odometerReading = 13_050, paymentMethod = "CASH", dateMillis = daysAgo(4), notes = "Brake shoe & chain lube"),
        )
        vExpList.forEach { db.vehicleExpenseDao().insert(it) }

        // Maintenance Records
        db.maintenanceDao().insert(
            MaintenanceRecordEntity(
                vehicleId = vCrane, title = "Hydraulic Oil & Filter Change", serviceType = "SERVICE",
                costPaise = 11_500_00L, odometerAtService = 14_900, nextServiceOdometer = 17_500,
                dateMillis = daysAgo(8), notes = "Checked boom wire rope tension"
            )
        )
        db.maintenanceDao().insert(
            MaintenanceRecordEntity(
                vehicleId = vLorry, title = "Rear Leaf Spring Repair", serviceType = "REPAIR",
                costPaise = 7_800_00L, odometerAtService = 43_200, nextServiceOdometer = 50_000,
                dateMillis = daysAgo(5), notes = "Replaced worn shackle pins"
            )
        )

        // General Expenses & Bills
        val g1 = db.generalExpenseDao().insert(
            GeneralExpenseEntity(
                title = "Site Office Rent", category = "MISC", amountPaise = 12_000_00L,
                paymentMethod = "BANK", billNumber = "RNT-2026-12", dateMillis = daysAgo(14),
                notes = "Monthly yard & office rent"
            )
        )
        db.generalExpenseDao().insert(
            GeneralExpenseEntity(
                title = "Supervisor Food & Refreshments", category = "FOOD", amountPaise = 3_400_00L,
                projectId = p1, paymentMethod = "CASH", billNumber = "FD-881", dateMillis = daysAgo(1)
            )
        )
        db.generalExpenseDao().insert(
            GeneralExpenseEntity(
                title = "Client Site Visit Toll & Travel", category = "TRAVEL", amountPaise = 1_850_00L,
                projectId = p2, paymentMethod = "UPI", dateMillis = daysAgo(3)
            )
        )
        db.billDao().insert(
            BillEntity(
                billNumber = "INV-4012", title = "TMT Steel & Cement", category = "MATERIAL",
                amountPaise = 112_000_00L, projectId = p1, paymentMethod = "BANK", dateMillis = daysAgo(18)
            )
        )
        db.billDao().insert(
            BillEntity(
                billNumber = "IOC-609", title = "Tipper Diesel 130L", category = "DIESEL",
                amountPaise = 12_480_00L, projectId = p3, vehicleId = vLorry, paymentMethod = "UPI", dateMillis = daysAgo(0)
            )
        )
        db.billDao().insert(
            BillEntity(
                billNumber = "RNT-2026-12", title = "Site Office Rent", category = "MISC",
                amountPaise = 12_000_00L, paymentMethod = "BANK", dateMillis = daysAgo(14)
            )
        )
        db.incomeDao().insert(
            IncomeEntity(
                title = "Crane Sub-Contract Hire", projectId = p2, amountPaise = 45_000_00L,
                paymentMethod = "BANK", dateMillis = daysAgo(4), notes = "External lifting job bonus"
            )
        )

        db.auditLogDao().insert(
            AuditLogEntity(
                action = "CREATE", entityType = "SYSTEM", entityId = g1,
                summary = "Initialized SiteLedger with sample projects, fleet & crew",
                timestampMillis = daysAgo(1)
            )
        )
    }
}
