package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ProjectEntity
import com.example.data.model.ProjectType
import com.example.ui.MainUiState
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.ExportHelper
import com.example.util.FinancialCalculator
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: Long,
    state: MainUiState,
    onBack: () -> Unit,
    onEdit: (ProjectEntity) -> Unit,
    onAddExpense: (Long) -> Unit,
    onAddIncome: (Long) -> Unit,
    onAddAdvance: (Long) -> Unit,
    onOpenCalculator: (Long) -> Unit,
) {
    BackHandler { onBack() }
    val summary = state.projectSummaries.find { it.project.id == projectId } ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Project not found") }
        return
    }
    val p = summary.project
    val curr = state.settings.currencySymbol
    val sem = SiteLedgerColors.semantic
    val context = LocalContext.current
    val pType = ProjectType.entries.find { it.name == p.type } ?: ProjectType.FIXED_AMOUNT

    val linkedTxs = state.dashboardMetrics.recentTransactions.filter { it.projectId == p.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { onOpenCalculator(p.id) }) {
                        Icon(Icons.Rounded.Calculate, contentDescription = "Calculator")
                    }
                    IconButton(onClick = {
                        val msg = buildString {
                            appendLine("SITELEDGER PROJECT REPORT")
                            appendLine("Project: ${p.name} (${pType.label})")
                            appendLine("Client: ${p.clientName}")
                            appendLine("Total Income: ${Formatters.formatCurrency(summary.totalIncomePaise, curr)}")
                            appendLine("Received: ${Formatters.formatCurrency(summary.totalReceivedPaise, curr)}")
                            appendLine("Expenses: ${Formatters.formatCurrency(summary.totalExpensePaise, curr)}")
                            appendLine("Profit/Loss: ${Formatters.formatCurrency(summary.profitLossPaise, curr)}")
                            appendLine("Pending Receivable: ${Formatters.formatCurrency(summary.pendingReceivablePaise, curr)}")
                        }
                        ExportHelper.shareTextWhatsApp(context, msg)
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share via WhatsApp")
                    }
                    IconButton(onClick = { onEdit(p) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(sem.heroStart, sem.heroEnd)), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(pType.label, Color.White, Color.White.copy(alpha = 0.16f))
                            StatusPill(p.status, Color.White, if (p.status == "COMPLETED") Color(0xFF0E9F6E) else Color(0xFFD97706))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Profit / Loss", style = MaterialTheme.typography.labelMedium, color = sem.onHeroMuted)
                        Text(
                            Formatters.formatCurrency(summary.profitLossPaise, curr),
                            fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 26.sp,
                            color = if (summary.profitLossPaise >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = sem.onHeroMuted)
                                Text(Formatters.formatCurrency(summary.totalIncomePaise, curr), fontFamily = JetBrainsMono, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Column {
                                Text("Received", style = MaterialTheme.typography.labelSmall, color = sem.onHeroMuted)
                                Text(Formatters.formatCurrency(summary.totalReceivedPaise, curr), fontFamily = JetBrainsMono, color = Color(0xFF6EE7B7), fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Pending", style = MaterialTheme.typography.labelSmall, color = sem.onHeroMuted)
                                Text(Formatters.formatCurrency(summary.pendingReceivablePaise, curr), fontFamily = JetBrainsMono, color = Color(0xFFFCD34D), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAddExpense(p.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = sem.expense, contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("+ Expense", maxLines = 1) }
                    Button(
                        onClick = { onAddIncome(p.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = sem.income, contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("+ Income", maxLines = 1) }
                    FilledTonalButton(
                        onClick = { onAddAdvance(p.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("+ Advance", maxLines = 1) }
                }
            }

            // Rent Basis breakdown
            if (pType == ProjectType.RENT_BASIS) {
                item {
                    ErpCard {
                        SectionHeader("Rent Basis Breakdown")
                        Spacer(Modifier.height(10.dp))
                        DetailLine("Labour (${p.rentLabourQty} × ${Formatters.formatCompactCurrency(p.rentLabourRatePaise, curr)})", Formatters.formatCurrency(summary.rentLabourTotalPaise, curr))
                        DetailLine("Crane (${p.rentCraneQty} × ${Formatters.formatCompactCurrency(p.rentCraneRatePaise, curr)})", Formatters.formatCurrency(summary.rentCraneTotalPaise, curr))
                        DetailLine("Tractor (${p.rentTractorQty} × ${Formatters.formatCompactCurrency(p.rentTractorRatePaise, curr)})", Formatters.formatCurrency(summary.rentTractorTotalPaise, curr))
                        DetailLine("Food (${p.rentFoodQty} × ${Formatters.formatCompactCurrency(p.rentFoodRatePaise, curr)})", Formatters.formatCurrency(summary.rentFoodTotalPaise, curr))
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        DetailLine("Total Rent Contract", Formatters.formatCurrency(summary.contractValuePaise, curr), sem.info, bold = true)
                    }
                }
            }

            // Expense Breakdown
            item {
                ErpCard {
                    SectionHeader("Expense Breakdown")
                    Spacer(Modifier.height(10.dp))
                    val maxExp = summary.totalExpensePaise.coerceAtLeast(1L).toFloat()
                    HorizontalMetricBar("Labour & Coolie", Formatters.formatCurrency(summary.labourExpensePaise, curr), summary.labourExpensePaise / maxExp, sem.pending)
                    Spacer(Modifier.height(8.dp))
                    HorizontalMetricBar("Crane Rent", Formatters.formatCurrency(summary.craneExpensePaise, curr), summary.craneExpensePaise / maxExp, sem.info)
                    Spacer(Modifier.height(8.dp))
                    HorizontalMetricBar("Tractor Rent", Formatters.formatCurrency(summary.tractorExpensePaise, curr), summary.tractorExpensePaise / maxExp, sem.info)
                    Spacer(Modifier.height(8.dp))
                    HorizontalMetricBar("Food & Refreshments", Formatters.formatCurrency(summary.foodExpensePaise, curr), summary.foodExpensePaise / maxExp, sem.income)
                    Spacer(Modifier.height(8.dp))
                    HorizontalMetricBar("Fuel & Vehicle", Formatters.formatCurrency(summary.fuelVehicleExpensePaise, curr), summary.fuelVehicleExpensePaise / maxExp, sem.expense)
                    Spacer(Modifier.height(8.dp))
                    HorizontalMetricBar("Materials & Other", Formatters.formatCurrency(summary.otherExpensePaise, curr), summary.otherExpensePaise / maxExp, MaterialTheme.colorScheme.primary)
                }
            }

            item {
                ErpCard {
                    SectionHeader("Site Metadata")
                    Spacer(Modifier.height(8.dp))
                    DetailLine("Client", p.clientName)
                    DetailLine("Location", p.location.ifBlank { "—" })
                    DetailLine("Start Date", Formatters.formatDate(p.startDateMillis))
                    DetailLine("Total Days", "${summary.totalDaysTaken} days")
                    DetailLine("Labourers Assigned", "${summary.uniqueLabourerCount} workers")
                    DetailLine("Advance Received", Formatters.formatCurrency(summary.advanceReceivedPaise, curr), sem.income)
                    if (p.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(p.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item { SectionHeader("Project Transactions (${linkedTxs.size})") }
            if (linkedTxs.isEmpty()) {
                item {
                    EmptyStateView(Icons.Rounded.ReceiptLong, "No entries yet", "Record expenses, income, or advances for this site.")
                }
            } else {
                items(linkedTxs, key = { it.id }) { tx ->
                    TransactionRowCard(tx, curr)
                }
            }
        }
    }
}

@Composable
fun ProjectCalculatorScreen(
    state: MainUiState,
    initialProjectId: Long?,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val curr = state.settings.currencySymbol
    val sem = SiteLedgerColors.semantic
    val context = LocalContext.current

    var selectedProject by remember {
        mutableStateOf(state.projects.find { it.id == initialProjectId } ?: state.projects.firstOrNull())
    }
    var fromDate by remember { mutableStateOf(selectedProject?.startDateMillis ?: (System.currentTimeMillis() - 30L * 86400_000L)) }
    var toDate by remember { mutableStateOf(System.currentTimeMillis()) }

    val calc = remember(selectedProject, fromDate, toDate, state) {
        selectedProject?.let { p ->
            FinancialCalculator.calculateProjectSummary(
                project = p,
                transactions = state.projectTransactions,
                vehicleExpenses = state.vehicleExpenses,
                labourPayments = state.labourPayments,
                generalExpenses = state.generalExpenses,
                incomes = state.incomes,
                advances = state.advances,
                attendance = state.attendance,
                rangeStart = fromDate,
                rangeEnd = toDate + 86_399_999L
            )
        }
    }

    val daysInRange = Formatters.daysBetween(fromDate, toDate).coerceAtLeast(1)

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("Project Calculator") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (calc != null) {
                        IconButton(onClick = {
                            val file = ExportHelper.generatePdfReport(
                                context = context,
                                title = "Calculation: ${calc.project.name}",
                                subtitle = "${Formatters.formatDate(fromDate)} to ${Formatters.formatDate(toDate)}",
                                rows = listOf(
                                    "Total Income" to Formatters.formatCurrency(calc.totalIncomePaise, curr),
                                    "Total Expenses" to Formatters.formatCurrency(calc.totalExpensePaise, curr),
                                    "Net Profit/Loss" to Formatters.formatCurrency(calc.profitLossPaise, curr),
                                    "Advance Received" to Formatters.formatCurrency(calc.advanceReceivedPaise, curr),
                                    "Days Taken" to "${calc.totalDaysTaken} days",
                                    "Labourers" to "${calc.uniqueLabourerCount}"
                                ),
                                tableHeader = listOf("Item", "Amount"),
                                tableRows = listOf(
                                    listOf("Crane Rent", Formatters.formatCurrency(calc.craneExpensePaise, curr)),
                                    listOf("Tractor Rent", Formatters.formatCurrency(calc.tractorExpensePaise, curr)),
                                    listOf("Labour Expenses", Formatters.formatCurrency(calc.labourExpensePaise, curr)),
                                    listOf("Food Expenses", Formatters.formatCurrency(calc.foodExpensePaise, curr)),
                                    listOf("Fuel & Vehicle", Formatters.formatCurrency(calc.fuelVehicleExpensePaise, curr)),
                                    listOf("Other Expenses", Formatters.formatCurrency(calc.otherExpensePaise, curr)),
                                )
                            )
                            ExportHelper.shareFile(context, file, "application/pdf", "Project Calculation Report", preferWhatsApp = false)
                        }) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF")
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ErpCard {
                    DropdownSelectorField(
                        label = "Select Project",
                        items = state.projects,
                        selected = selectedProject,
                        itemLabel = { "${it.name} (${it.clientName})" },
                        onSelect = { selectedProject = it; fromDate = it.startDateMillis }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerRow("From Date", fromDate, { fromDate = it }, Modifier.weight(1f))
                        DatePickerRow("To Date", toDate, { toDate = it }, Modifier.weight(1f))
                    }
                }
            }

            if (calc == null) {
                item { EmptyStateView(Icons.Rounded.Calculate, "No project selected", "Create a project to compute real-time costs.") }
            } else {
                val dailyAvgExp = calc.totalExpensePaise / daysInRange
                val weeklyAvgExp = dailyAvgExp * 7
                val monthlyProjExp = dailyAvgExp * 30
                val indivLabourAvg = if (calc.uniqueLabourerCount > 0) calc.labourExpensePaise / calc.uniqueLabourerCount else 0L

                item {
                    ErpCard(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("Calculated Net Profit / Loss", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Formatters.formatCurrency(calc.profitLossPaise, curr),
                            fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 28.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Days: ${calc.totalDaysTaken} • Active Labourers: ${calc.uniqueLabourerCount} • Range: $daysInRange day(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }

                item {
                    ErpCard {
                        SectionHeader("11-Point Auto Calculation")
                        Spacer(Modifier.height(10.dp))
                        DetailLine("1. Crane Rent", Formatters.formatCurrency(calc.craneExpensePaise + calc.rentCraneTotalPaise, curr), sem.info)
                        DetailLine("2. Tractor Rent", Formatters.formatCurrency(calc.tractorExpensePaise + calc.rentTractorTotalPaise, curr), sem.info)
                        DetailLine("3. Daily Labour Expense", Formatters.formatCurrency(calc.labourExpensePaise, curr), sem.pending)
                        DetailLine("4. Number of Labourers", "${calc.uniqueLabourerCount}")
                        DetailLine("5. Advance Amount Received", Formatters.formatCurrency(calc.advanceReceivedPaise, curr), sem.income)
                        DetailLine("6. Work Completed Date", calc.project.completionDateMillis?.let { Formatters.formatDate(it) } ?: "In Progress")
                        DetailLine("7. Total Days Taken", "${calc.totalDaysTaken} days")
                        DetailLine("8. Individual Labour Avg.", Formatters.formatCurrency(indivLabourAvg, curr))
                        DetailLine("9. Daily Spend Average", Formatters.formatCurrency(dailyAvgExp, curr), sem.expense)
                        DetailLine("10. Weekly Summary (7d)", Formatters.formatCurrency(weeklyAvgExp, curr), sem.expense)
                        DetailLine("11. Monthly Summary (30d)", Formatters.formatCurrency(monthlyProjExp, curr), sem.expense, bold = true)
                    }
                }

                item {
                    Button(
                        onClick = {
                            val msg = """
                                *SiteLedger Calculation: ${calc.project.name}*
                                Period: ${Formatters.formatDate(fromDate)} - ${Formatters.formatDate(toDate)}
                                Crane Rent: ${Formatters.formatCurrency(calc.craneExpensePaise + calc.rentCraneTotalPaise, curr)}
                                Tractor Rent: ${Formatters.formatCurrency(calc.tractorExpensePaise + calc.rentTractorTotalPaise, curr)}
                                Labour Expense: ${Formatters.formatCurrency(calc.labourExpensePaise, curr)} (${calc.uniqueLabourerCount} workers)
                                Advance Received: ${Formatters.formatCurrency(calc.advanceReceivedPaise, curr)}
                                Total Expenses: ${Formatters.formatCurrency(calc.totalExpensePaise, curr)}
                                Net P/L: ${Formatters.formatCurrency(calc.profitLossPaise, curr)}
                            """.trimIndent()
                            ExportHelper.shareTextWhatsApp(context, msg)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = sem.income, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share Summary on WhatsApp")
                    }
                }
            }
        }
    }
}

@Composable
fun DetailLine(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            fontFamily = JetBrainsMono,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 13.sp,
            color = valueColor
        )
    }
}
