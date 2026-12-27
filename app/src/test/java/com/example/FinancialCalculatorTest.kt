package com.example

import com.example.data.db.*
import com.example.util.FinancialCalculator
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialCalculatorTest {

    @Test
    fun dailyWageExampleMatchesPromptFormula() {
        val employee = EmployeeEntity(
            id = 1,
            employeeCode = "LAB-01",
            name = "Test Worker",
            role = "Mason",
            type = "DAILY_WAGE",
            dailySalaryPaise = 800_00L // ₹800
        )
        val attendance = (1..25).map { d ->
            AttendanceEntity(
                id = d.toLong(),
                employeeId = 1,
                dateKey = "2026-12-${d.toString().padStart(2, '0')}",
                dateMillis = 1000L * d,
                status = "PRESENT",
                dailyRateSnapshotPaise = 800_00L
            )
        }
        val advances = listOf(
            AdvanceEntity(
                id = 1,
                direction = "GIVEN_TO_EMPLOYEE",
                employeeId = 1,
                amountPaise = 5_000_00L, // ₹5,000
                dateMillis = 2000L
            )
        )
        val summary = FinancialCalculator.calculateEmployeeSummary(
            employee = employee,
            attendance = attendance,
            labourPayments = emptyList(),
            salaryPayments = emptyList(),
            advances = advances,
            settings = SettingsEntity(halfDayFactorPercent = 50, monthlyWorkingDays = 26)
        )

        assertEquals(25.0, summary.effectiveWorkingDays, 0.001)
        assertEquals(20_000_00L, summary.earnedSalaryPaise)
        assertEquals(5_000_00L, summary.advancesGivenPaise)
        assertEquals(15_000_00L, summary.pendingSalaryPaise)
    }

    @Test
    fun rentBasisProjectCalculatesTotalRentAndProfit() {
        val project = ProjectEntity(
            id = 10,
            name = "Highway Rent",
            clientName = "Client",
            type = "RENT_BASIS",
            rentLabourRatePaise = 800_00L,
            rentLabourQty = 10,
            rentCraneRatePaise = 10_000_00L,
            rentCraneQty = 2,
            rentTractorRatePaise = 4_000_00L,
            rentTractorQty = 3,
            rentFoodRatePaise = 200_00L,
            rentFoodQty = 10
        )
        val tx = listOf(
            ProjectTransactionEntity(
                projectId = 10, txType = "EXPENSE", category = "DIESEL",
                title = "Diesel", amountPaise = 12_000_00L, dateMillis = System.currentTimeMillis()
            )
        )
        val summary = FinancialCalculator.calculateProjectSummary(
            project = project,
            transactions = tx,
            vehicleExpenses = emptyList(),
            labourPayments = emptyList(),
            generalExpenses = emptyList(),
            incomes = emptyList(),
            advances = emptyList(),
            attendance = emptyList()
        )
        // Rent = 8,000 + 20,000 + 12,000 + 2,000 = 42,000
        assertEquals(42_000_00L, summary.contractValuePaise)
        assertEquals(12_000_00L, summary.totalExpensePaise)
        assertEquals(30_000_00L, summary.profitLossPaise)
    }

    @Test
    fun indianCurrencyFormattingUsesLakhsGrouping() {
        assertEquals("₹1,50,000", Formatters.formatCurrency(150_000_00L, "₹"))
        assertEquals("-₹25,400.50", Formatters.formatCurrency(-25_400_50L, "₹"))
    }
}
