package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DateFilter
import com.example.ui.MainUiState
import com.example.ui.Strings
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters
import com.example.util.NetworkAndSecurity
import com.example.util.UnifiedTransaction

@Composable
fun DashboardScreen(
    state: MainUiState,
    onSelectDateFilter: (DateFilter) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenProjectDetail: (Long) -> Unit,
    onOpenVehicles: () -> Unit,
    onOpenEmployees: () -> Unit,
    onOpenReports: () -> Unit,
    onDeleteTransaction: (String, Long) -> Unit,
) {
    val s = Strings
    val sem = SiteLedgerColors.semantic
    val curr = state.settings.currencySymbol
    val m = state.dashboardMetrics
    val context = LocalContext.current
    val online = remember { NetworkAndSecurity.isOnline(context) }
    var deleteTarget by remember { mutableStateOf<UnifiedTransaction?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = state.settings.companyName.ifBlank { s.dashboardTitle },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = if (online) "● ${s.onlineReady}" else "● ${s.offlineReady}",
                            tint = if (online) sem.income else sem.pending,
                            containerTint = if (online) sem.incomeContainer else sem.pendingContainer
                        )
                        if (state.pendingSyncCount > 0) {
                            StatusPill(
                                text = "${state.pendingSyncCount} local log",
                                tint = sem.info,
                                containerTint = sem.infoContainer
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenCalculator, modifier = Modifier.testTag("open_calculator_button")) {
                        Icon(Icons.Rounded.Calculate, contentDescription = s.calculator, tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = s.settings, tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }

        // Date Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilter.entries.forEach { filter ->
                    val selected = filter == state.selectedDateFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDateFilter(filter) },
                        label = { Text(if (s.isTamil) filter.labelTa else filter.label, maxLines = 1) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Hero Net Profit / Loss Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(sem.heroStart, sem.heroEnd)))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(Color.White.copy(alpha = 0.05f), radius = h * 0.85f, center = Offset(w * 0.92f, h * 0.15f))
                    drawCircle(Color(0xFF10B981).copy(alpha = 0.12f), radius = h * 0.45f, center = Offset(w * 0.08f, h * 1.0f))
                }
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.netProfitLoss} • ${if (s.isTamil) state.selectedDateFilter.labelTa else state.selectedDateFilter.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.onHeroMuted
                        )
                        StatusPill(
                            text = if (m.netProfitLossPaise >= 0) "PROFIT" else "LOSS",
                            tint = Color.White,
                            containerTint = if (m.netProfitLossPaise >= 0) Color(0xFF0E9F6E) else Color(0xFFDC2626)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = Formatters.formatCurrency(m.netProfitLossPaise, curr),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = sem.onHero
                    )
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                                Text(s.totalIncome, style = MaterialTheme.typography.labelSmall, color = sem.onHeroMuted)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = Formatters.formatCurrency(m.totalIncomePaise, curr),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color(0xFF6EE7B7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(34.dp).background(Color.White.copy(alpha = 0.16f)))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(14.dp))
                                Text(s.totalExpenses, style = MaterialTheme.typography.labelSmall, color = sem.onHeroMuted)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = Formatters.formatCurrency(m.totalAllExpensesPaise, curr),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color(0xFFFCA5A5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid Row 1
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiTile(
                    label = s.projectExpenses,
                    value = Formatters.formatCompactCurrency(m.totalProjectExpensesPaise, curr),
                    icon = Icons.Rounded.Apartment,
                    tint = sem.expense,
                    containerTint = sem.expenseContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProjects
                )
                KpiTile(
                    label = s.vehicleExpenses,
                    value = Formatters.formatCompactCurrency(m.totalVehicleExpensesPaise, curr),
                    icon = Icons.Rounded.LocalShipping,
                    tint = sem.info,
                    containerTint = sem.infoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVehicles
                )
            }
        }

        // KPI Grid Row 2
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiTile(
                    label = s.employeeSalary,
                    value = Formatters.formatCompactCurrency(m.totalEmployeeSalaryPaise, curr),
                    icon = Icons.Rounded.Badge,
                    tint = sem.info,
                    containerTint = sem.infoContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEmployees
                )
                KpiTile(
                    label = s.labourPayments,
                    value = Formatters.formatCompactCurrency(m.totalLabourPaymentsPaise, curr),
                    icon = Icons.Rounded.Engineering,
                    tint = sem.pending,
                    containerTint = sem.pendingContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEmployees
                )
            }
        }

        // KPI Grid Row 3 (Advances / Pending / Receivables)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatCard(
                    label = s.advancesReceived,
                    value = Formatters.formatCompactCurrency(m.totalAdvancesReceivedPaise, curr),
                    tint = sem.income,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = s.pendingPayments,
                    value = Formatters.formatCompactCurrency(m.totalPendingPaymentsPaise, curr),
                    tint = sem.pending,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = s.outstandingBalance,
                    value = Formatters.formatCompactCurrency(m.totalOutstandingReceivablePaise, curr),
                    tint = sem.info,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Expense Chart
        item {
            ErpCard {
                SectionHeader(title = s.dailyExpenseTrend, actionLabel = s.navReports, onAction = onOpenReports)
                Spacer(Modifier.height(10.dp))
                DailyExpenseAreaChart(data = m.dailyExpenses, currencySymbol = curr)
            }
        }

        // Weekly Income vs Expense Chart
        item {
            ErpCard {
                SectionHeader(title = s.weeklyCashflow)
                Spacer(Modifier.height(10.dp))
                WeeklyCashflowBarChart(data = m.weeklyCashflow)
            }
        }

        // Active Project Progress
        item {
            SectionHeader(title = s.projectProgress, actionLabel = s.navProjects, onAction = onOpenProjects)
        }
        val activeProjects = state.projectSummaries.filter { it.project.status == "ACTIVE" }.take(3)
        items(activeProjects, key = { "dash_proj_${it.project.id}" }) { ps ->
            ErpCard(onClick = { onOpenProjectDetail(ps.project.id) }, contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ps.project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ps.project.clientName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(
                        text = "${ps.project.completionPercent}%",
                        tint = sem.income,
                        containerTint = sem.incomeContainer
                    )
                }
                Spacer(Modifier.height(10.dp))
                AnimatedProgressBar(progress = ps.project.completionPercent / 100f, color = sem.income)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Exp: ${Formatters.formatCompactCurrency(ps.totalExpensePaise, curr)}",
                        fontFamily = JetBrainsMono, fontSize = 11.sp, color = sem.expense
                    )
                    Text(
                        "P/L: ${Formatters.formatCompactCurrency(ps.profitLossPaise, curr)}",
                        fontFamily = JetBrainsMono, fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ps.profitLossPaise >= 0) sem.income else sem.expense
                    )
                }
            }
        }

        // Upcoming Pending Salary Payments
        val pendingStaff = state.employeeSummaries.filter { it.pendingSalaryPaise > 0 }.take(3)
        if (pendingStaff.isNotEmpty()) {
            item {
                SectionHeader(title = s.upcomingSalaries, actionLabel = s.navEmployees, onAction = onOpenEmployees)
            }
            item {
                ErpCard(contentPadding = 12.dp) {
                    pendingStaff.forEachIndexed { idx, es ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(sem.pendingContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        es.employee.name.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = sem.pending
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(es.employee.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${es.employee.role} • ${es.effectiveWorkingDays}d", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                Formatters.formatCurrency(es.pendingSalaryPaise, curr),
                                fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sem.pending
                            )
                        }
                        if (idx < pendingStaff.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(title = s.recentTransactions, actionLabel = s.navReports, onAction = onOpenReports)
        }
        if (m.recentTransactions.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No transactions in this range",
                    subtitle = "Tap + to record income, expenses, or wages."
                )
            }
        } else {
            items(m.recentTransactions.take(8), key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    currencySymbol = curr,
                    onDelete = { deleteTarget = tx }
                )
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete Transaction?",
            message = "Remove '${target.title}' (${Formatters.formatCurrency(target.amountPaise, curr)}) from your ledger? Calculations will update immediately.",
            onConfirm = { onDeleteTransaction(target.rawType, target.rawId) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    ErpCard(modifier = modifier, contentPadding = 12.dp) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: UnifiedTransaction,
    currencySymbol: String,
    onDelete: (() -> Unit)? = null,
) {
    val sem = SiteLedgerColors.semantic
    val tint = when {
        tx.isAdvance -> sem.pending
        tx.isIncome -> sem.income
        else -> sem.expense
    }
    val container = when {
        tx.isAdvance -> sem.pendingContainer
        tx.isIncome -> sem.incomeContainer
        else -> sem.expenseContainer
    }
    val icon = when (tx.category) {
        "DIESEL", "PETROL" -> Icons.Rounded.LocalGasStation
        "CRANE", "TRACTOR", "VEHICLE_MAINTENANCE", "REPAIR", "SERVICE" -> Icons.Rounded.LocalShipping
        "LABOUR", "SALARY" -> Icons.Rounded.Engineering
        "FOOD" -> Icons.Rounded.Restaurant
        "ADVANCE" -> Icons.Rounded.AccountBalanceWallet
        "INCOME", "FIXED_PAYMENT", "RENT_PAYMENT" -> Icons.Rounded.TrendingUp
        else -> Icons.Rounded.ReceiptLong
    }

    ErpCard(contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = tx.category, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${tx.subtitle} • ${Formatters.formatShortDate(tx.dateMillis)} • ${tx.paymentMethod}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (tx.isIncome) "+" else "-"}${Formatters.formatCurrency(tx.amountPaise, currencySymbol)}",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = tint
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete transaction",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
