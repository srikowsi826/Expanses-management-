package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.BillEntity
import com.example.data.model.DateFilter
import com.example.ui.MainUiState
import com.example.ui.Strings
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.ExportHelper
import com.example.util.Formatters
import java.io.File

private enum class ReportTab(val label: String) {
    SUMMARY("P&L"),
    PROJECTS("Projects"),
    VEHICLES("Vehicles"),
    STAFF("Payroll"),
    BILLS("Bills"),
    AUDIT("Audit")
}

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectDateFilter: (DateFilter) -> Unit,
    onAddBillExpense: () -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val s = Strings
    val sem = SiteLedgerColors.semantic
    val curr = state.settings.currencySymbol
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(ReportTab.SUMMARY) }
    var deleteBillTarget by remember { mutableStateOf<BillEntity?>(null) }

    val m = state.dashboardMetrics

    fun exportCurrentPdf(preferWhatsApp: Boolean = false) {
        val (title, headers, rows) = when (activeTab) {
            ReportTab.PROJECTS -> Triple(
                "Project Profitability Report",
                listOf("Project", "Type", "Income", "Expense", "Profit/Loss"),
                state.projectSummaries.map {
                    listOf(
                        it.project.name, it.project.type,
                        Formatters.formatCurrency(it.totalIncomePaise, curr),
                        Formatters.formatCurrency(it.totalExpensePaise, curr),
                        Formatters.formatCurrency(it.profitLossPaise, curr)
                    )
                }
            )
            ReportTab.VEHICLES -> Triple(
                "Vehicle Expense Report",
                listOf("Vehicle", "Reg No", "Fuel", "Maint.", "Total"),
                state.vehicleSummaries.map {
                    listOf(
                        it.vehicle.name, it.vehicle.registrationNumber,
                        Formatters.formatCurrency(it.fuelExpensePaise, curr),
                        Formatters.formatCurrency(it.maintenanceExpensePaise, curr),
                        Formatters.formatCurrency(it.totalExpensePaise, curr)
                    )
                }
            )
            ReportTab.STAFF -> Triple(
                "Employee Salary & Attendance",
                listOf("Name", "Role", "Days", "Earned", "Pending"),
                state.employeeSummaries.map {
                    listOf(
                        it.employee.name, it.employee.role,
                        "${it.effectiveWorkingDays}d",
                        Formatters.formatCurrency(it.earnedSalaryPaise, curr),
                        Formatters.formatCurrency(it.pendingSalaryPaise, curr)
                    )
                }
            )
            else -> Triple(
                "Financial P&L Report (${state.selectedDateFilter.label})",
                listOf("Date", "Title", "Category", "Type", "Amount"),
                m.recentTransactions.take(40).map {
                    listOf(
                        Formatters.formatShortDate(it.dateMillis),
                        it.title, it.category,
                        if (it.isIncome) "IN" else "OUT",
                        Formatters.formatCurrency(it.amountPaise, curr)
                    )
                }
            )
        }
        val file = ExportHelper.generatePdfReport(
            context = context,
            title = title,
            subtitle = "${state.settings.companyName} • Period: ${state.selectedDateFilter.label}",
            rows = listOf(
                "Total Income" to Formatters.formatCurrency(m.totalIncomePaise, curr),
                "Total Expenses" to Formatters.formatCurrency(m.totalAllExpensesPaise, curr),
                "Net Profit / Loss" to Formatters.formatCurrency(m.netProfitLossPaise, curr),
                "Pending Payouts" to Formatters.formatCurrency(m.totalPendingPaymentsPaise, curr)
            ),
            tableHeader = headers,
            tableRows = rows
        )
        ExportHelper.shareFile(context, file, "application/pdf", title, preferWhatsApp = preferWhatsApp)
    }

    fun exportCurrentCsv() {
        val (prefix, headers, rows) = when (activeTab) {
            ReportTab.PROJECTS -> Triple(
                "projects",
                listOf("Project", "Client", "Type", "Status", "Income", "Expense", "ProfitLoss", "Pending"),
                state.projectSummaries.map {
                    listOf(
                        it.project.name, it.project.clientName, it.project.type, it.project.status,
                        Formatters.paiseToInput(it.totalIncomePaise),
                        Formatters.paiseToInput(it.totalExpensePaise),
                        Formatters.paiseToInput(it.profitLossPaise),
                        Formatters.paiseToInput(it.pendingReceivablePaise)
                    )
                }
            )
            ReportTab.VEHICLES -> Triple(
                "vehicles",
                listOf("Vehicle", "RegNo", "Type", "DistanceKm", "FuelLiters", "FuelCost", "MaintCost", "Total"),
                state.vehicleSummaries.map {
                    listOf(
                        it.vehicle.name, it.vehicle.registrationNumber, it.vehicle.type,
                        it.distanceTravelledKm.toString(),
                        it.totalFuelLiters.toString(),
                        Formatters.paiseToInput(it.fuelExpensePaise),
                        Formatters.paiseToInput(it.maintenanceExpensePaise),
                        Formatters.paiseToInput(it.totalExpensePaise)
                    )
                }
            )
            ReportTab.STAFF -> Triple(
                "payroll",
                listOf("Code", "Name", "Type", "WorkingDays", "Earned", "Advances", "Paid", "Pending"),
                state.employeeSummaries.map {
                    listOf(
                        it.employee.employeeCode, it.employee.name, it.employee.type,
                        it.effectiveWorkingDays.toString(),
                        Formatters.paiseToInput(it.earnedSalaryPaise),
                        Formatters.paiseToInput(it.advancesGivenPaise),
                        Formatters.paiseToInput(it.totalPaidPaise),
                        Formatters.paiseToInput(it.pendingSalaryPaise)
                    )
                }
            )
            else -> Triple(
                "transactions",
                listOf("Date", "Title", "Subtitle", "Category", "Direction", "PaymentMethod", "Amount"),
                m.recentTransactions.map {
                    listOf(
                        Formatters.formatDate(it.dateMillis), it.title, it.subtitle, it.category,
                        if (it.isIncome) "INCOME" else "EXPENSE", it.paymentMethod,
                        Formatters.paiseToInput(it.amountPaise)
                    )
                }
            )
        }
        val file = ExportHelper.generateCsvReport(context, prefix, headers, rows)
        ExportHelper.shareFile(context, file, "text/csv", "SiteLedger ${prefix.replaceFirstChar(Char::uppercase)} Excel CSV")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(s.navReports, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Analytics, PDF/CSV exports & Bills vault", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = s.settings)
                }
            }
        }

        // Export Actions Strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { exportCurrentPdf(false) },
                    modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.exportPdf, maxLines = 1, fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { exportCurrentCsv() },
                    modifier = Modifier.weight(1f).testTag("export_csv_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.exportExcel, maxLines = 1, fontSize = 12.sp)
                }
                Button(
                    onClick = { exportCurrentPdf(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = sem.income, contentColor = Color.White),
                    modifier = Modifier.weight(1f).testTag("share_whatsapp_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.shareWhatsApp, maxLines = 1, fontSize = 12.sp)
                }
            }
        }

        // Tabs
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportTab.entries.forEach { t ->
                    FilterChip(
                        selected = activeTab == t,
                        onClick = { activeTab = t },
                        label = { Text(t.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        when (activeTab) {
            ReportTab.SUMMARY -> {
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFilter.entries.forEach { f ->
                            FilterChip(
                                selected = state.selectedDateFilter == f,
                                onClick = { onSelectDateFilter(f) },
                                label = { Text(f.label) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
                item {
                    ErpCard {
                        SectionHeader("Profit & Loss Statement")
                        Spacer(Modifier.height(10.dp))
                        DetailLine("Total Income & Advances", Formatters.formatCurrency(m.totalIncomePaise, curr), sem.income, bold = true)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        DetailLine("Project & General Expenses", Formatters.formatCurrency(m.totalProjectExpensesPaise, curr), sem.expense)
                        DetailLine("Vehicle Fuel & Maintenance", Formatters.formatCurrency(m.totalVehicleExpensesPaise, curr), sem.expense)
                        DetailLine("Employee Salaries Paid", Formatters.formatCurrency(m.totalEmployeeSalaryPaise, curr), sem.expense)
                        DetailLine("Labour Wages Paid", Formatters.formatCurrency(m.totalLabourPaymentsPaise, curr), sem.expense)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        DetailLine("Total Expenses", Formatters.formatCurrency(m.totalAllExpensesPaise, curr), sem.expense, bold = true)
                        DetailLine("Net Profit / Loss", Formatters.formatCurrency(m.netProfitLossPaise, curr), if (m.netProfitLossPaise >= 0) sem.income else sem.expense, bold = true)
                    }
                }
                item {
                    ErpCard {
                        SectionHeader("Weekly Income vs Expense")
                        Spacer(Modifier.height(10.dp))
                        WeeklyCashflowBarChart(m.weeklyCashflow)
                    }
                }
                item {
                    ErpCard {
                        SectionHeader("Cash vs Bank Split")
                        Spacer(Modifier.height(8.dp))
                        val byMethod = m.recentTransactions.groupBy { it.paymentMethod }
                        val maxM = (byMethod.values.maxOfOrNull { list -> list.sumOf { it.amountPaise } } ?: 1L).coerceAtLeast(1L)
                        listOf("CASH", "BANK", "UPI", "CHEQUE").forEach { method ->
                            val sum = byMethod[method]?.sumOf { it.amountPaise } ?: 0L
                            HorizontalMetricBar(method, Formatters.formatCurrency(sum, curr), sum.toFloat() / maxM, sem.info)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            ReportTab.PROJECTS -> {
                items(state.projectSummaries, key = { "rep_p_${it.project.id}" }) { ps ->
                    ErpCard {
                        Text(ps.project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Contract / Income", Formatters.formatCurrency(ps.totalIncomePaise, curr), sem.income)
                        DetailLine("Total Expenses", Formatters.formatCurrency(ps.totalExpensePaise, curr), sem.expense)
                        DetailLine("Net Profit / Loss", Formatters.formatCurrency(ps.profitLossPaise, curr), if (ps.profitLossPaise >= 0) sem.income else sem.expense, bold = true)
                        DetailLine("Pending Receivable", Formatters.formatCurrency(ps.pendingReceivablePaise, curr), sem.pending)
                    }
                }
            }

            ReportTab.VEHICLES -> {
                items(state.vehicleSummaries, key = { "rep_v_${it.vehicle.id}" }) { vs ->
                    ErpCard {
                        Text("${vs.vehicle.name} (${vs.vehicle.registrationNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Fuel Cost", Formatters.formatCurrency(vs.fuelExpensePaise, curr), sem.info)
                        DetailLine("Maintenance & Repairs", Formatters.formatCurrency(vs.maintenanceExpensePaise, curr), sem.pending)
                        DetailLine("Distance / Mileage", "${vs.distanceTravelledKm} km")
                        DetailLine("Total Spend", Formatters.formatCurrency(vs.totalExpensePaise, curr), sem.expense, bold = true)
                    }
                }
            }

            ReportTab.STAFF -> {
                items(state.employeeSummaries, key = { "rep_e_${it.employee.id}" }) { es ->
                    ErpCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(es.employee.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill("${es.presentDays}P / ${es.halfDays}H / ${es.absentDays}A", sem.info, sem.infoContainer)
                        }
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Earned Salary", Formatters.formatCurrency(es.earnedSalaryPaise, curr))
                        DetailLine("Advances Given", Formatters.formatCurrency(es.advancesGivenPaise, curr), sem.pending)
                        DetailLine("Already Paid", Formatters.formatCurrency(es.totalPaidPaise, curr), sem.income)
                        DetailLine("Pending Balance", Formatters.formatCurrency(es.pendingSalaryPaise, curr), if (es.pendingSalaryPaise > 0) sem.pending else sem.income, bold = true)
                    }
                }
            }

            ReportTab.BILLS -> {
                item {
                    Button(onClick = onAddBillExpense, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Expense / Upload Bill Photo")
                    }
                }
                if (state.bills.isEmpty()) {
                    item { EmptyStateView(Icons.Rounded.ReceiptLong, "No bills uploaded", "Attach bill photos when logging expenses.") }
                } else {
                    items(state.bills, key = { "bill_${it.id}" }) { bill ->
                        ErpCard(contentPadding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!bill.receiptUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(bill.receiptUri),
                                        contentDescription = bill.title,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(sem.expenseContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Receipt, contentDescription = null, tint = sem.expense)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Bill #${bill.billNumber} • ${bill.category} • ${Formatters.formatDate(bill.dateMillis)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Formatters.formatCurrency(bill.amountPaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sem.expense)
                                }
                                IconButton(onClick = { deleteBillTarget = bill }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bill", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            ReportTab.AUDIT -> {
                if (state.auditLogs.isEmpty()) {
                    item { EmptyStateView(Icons.Rounded.History, "No audit logs", "Important changes are automatically tracked here.") }
                } else {
                    items(state.auditLogs, key = { "audit_${it.id}" }) { log ->
                        ErpCard(contentPadding = 12.dp) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                StatusPill(log.action, sem.info, sem.infoContainer)
                                Text(Formatters.formatDateTime(log.timestampMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    deleteBillTarget?.let { b ->
        ConfirmDialog(
            title = "Delete Bill?",
            message = "Remove bill #${b.billNumber} (${b.title}) from the vault?",
            onConfirm = { onDeleteBill(b) },
            onDismiss = { deleteBillTarget = null }
        )
    }
}
