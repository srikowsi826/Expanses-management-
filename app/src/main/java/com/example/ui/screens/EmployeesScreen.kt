package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.EmployeeEntity
import com.example.data.db.LabourPaymentEntity
import com.example.data.db.ProjectEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.EmployeeType
import com.example.ui.MainUiState
import com.example.ui.Strings
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun EmployeesScreen(
    state: MainUiState,
    initialTab: Int = 0,
    onAddEmployee: () -> Unit,
    onEditEmployee: (EmployeeEntity) -> Unit,
    onDeleteEmployee: (EmployeeEntity) -> Unit,
    onMarkAttendance: (EmployeeEntity, String, String, Long?) -> Unit,
    onMarkBulkAttendance: (List<EmployeeEntity>, String, String, Long?) -> Unit,
    onPayEmployee: (Long) -> Unit,
    onAdvanceEmployee: (Long) -> Unit,
    onDeleteLabourPayment: (LabourPaymentEntity) -> Unit,
) {
    val s = Strings
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Tabs
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(s.navEmployees, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${state.employees.size} total • ${state.employees.count { it.type == "DAILY_WAGE" }} daily labour", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onAddEmployee, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag("add_employee_button")) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(s.directory, s.attendance, s.payments)
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        onClick = { activeTab = idx },
                        selected = activeTab == idx,
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("emp_tab_$idx")
                    )
                }
            }
        }

        when (activeTab) {
            0 -> EmployeeDirectoryTab(state, onEditEmployee, onDeleteEmployee, onPayEmployee, onAdvanceEmployee)
            1 -> AttendanceTab(state, onMarkAttendance, onMarkBulkAttendance)
            else -> LabourPaymentsTab(state, onPayEmployee, onDeleteLabourPayment)
        }
    }
}

@Composable
private fun EmployeeDirectoryTab(
    state: MainUiState,
    onEdit: (EmployeeEntity) -> Unit,
    onDelete: (EmployeeEntity) -> Unit,
    onPay: (Long) -> Unit,
    onAdvance: (Long) -> Unit,
) {
    val curr = state.settings.currencySymbol
    val sem = SiteLedgerColors.semantic
    var filterType by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<EmployeeEntity?>(null) }

    val list = state.employeeSummaries.filter { filterType == null || it.employee.type == filterType }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("All (${state.employees.size})") }, shape = RoundedCornerShape(10.dp))
                FilterChip(selected = filterType == EmployeeType.PERMANENT.name, onClick = { filterType = EmployeeType.PERMANENT.name }, label = { Text("Permanent") }, shape = RoundedCornerShape(10.dp))
                FilterChip(selected = filterType == EmployeeType.DAILY_WAGE.name, onClick = { filterType = EmployeeType.DAILY_WAGE.name }, label = { Text("Daily Labour") }, shape = RoundedCornerShape(10.dp))
            }
        }

        if (list.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.Groups, "No employees", "Add permanent staff or daily wage labourers.") }
        } else {
            items(list, key = { it.employee.id }) { es ->
                val e = es.employee
                val isDaily = e.type == EmployeeType.DAILY_WAGE.name
                ErpCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isDaily) sem.pendingContainer else sem.infoContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e.name.take(1).uppercase(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (isDaily) sem.pending else sem.info)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                StatusPill(
                                    text = if (isDaily) "Daily" else "Monthly",
                                    tint = if (isDaily) sem.pending else sem.info,
                                    containerTint = if (isDaily) sem.pendingContainer else sem.infoContainer
                                )
                            }
                            Text(
                                "${e.employeeCode} • ${e.role}${if (e.phone.isNotBlank()) " • ${e.phone}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onEdit(e) }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit employee", modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = { deleteTarget = e }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete employee", tint = sem.expense, modifier = Modifier.size(18.dp)) }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Work Days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${es.effectiveWorkingDays} d", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column {
                            Text("Earned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCurrency(es.earnedSalaryPaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column {
                            Text("Adv / Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCompactCurrency(es.advancesGivenPaise + es.totalPaidPaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sem.info)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.formatCurrency(es.pendingSalaryPaise, curr),
                                fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = if (es.pendingSalaryPaise > 0) sem.pending else sem.income
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onPay(e.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = sem.income, contentColor = Color.White),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Pay Wage") }
                        FilledTonalButton(
                            onClick = { onAdvance(e.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Give Advance") }
                    }
                }
            }
        }
    }

    deleteTarget?.let { e ->
        ConfirmDialog(
            title = "Delete Employee?",
            message = "Remove '${e.name}' (${e.employeeCode}) and their attendance/payment records?",
            onConfirm = { onDelete(e) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AttendanceTab(
    state: MainUiState,
    onMark: (EmployeeEntity, String, String, Long?) -> Unit,
    onMarkBulk: (List<EmployeeEntity>, String, String, Long?) -> Unit,
) {
    val sem = SiteLedgerColors.semantic
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val dateKey = Formatters.formatDateKey(dateMillis)
    var selectedProject by remember { mutableStateOf<ProjectEntity?>(state.projects.firstOrNull { it.status == "ACTIVE" }) }

    val dayMap = state.attendance.filter { it.dateKey == dateKey }.associateBy { it.employeeId }
    val pCount = dayMap.values.count { it.status == AttendanceStatus.PRESENT.name }
    val hCount = dayMap.values.count { it.status == AttendanceStatus.HALF_DAY.name }
    val aCount = dayMap.values.count { it.status == AttendanceStatus.ABSENT.name }
    val lCount = dayMap.values.count { it.status == AttendanceStatus.LEAVE.name }

    fun shiftDay(delta: Int) {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis; add(Calendar.DAY_OF_YEAR, delta) }
        dateMillis = cal.timeInMillis
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Navigation Bar
        item {
            ErpCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { shiftDay(-1) }) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day") }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Formatters.formatDate(dateMillis), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(if (dateKey == Formatters.todayKey()) "Today" else dateKey, style = MaterialTheme.typography.labelSmall, color = sem.income)
                    }
                    IconButton(onClick = { shiftDay(1) }) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day") }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatusPill("P: $pCount", sem.income, sem.incomeContainer)
                    StatusPill("H: $hCount", sem.pending, sem.pendingContainer)
                    StatusPill("A: $aCount", sem.expense, sem.expenseContainer)
                    StatusPill("L: $lCount", sem.info, sem.infoContainer)
                }
                if (state.projects.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    DropdownSelectorField(
                        label = "Assign Site Project",
                        items = listOf<ProjectEntity?>(null) + state.projects,
                        selected = selectedProject,
                        itemLabel = { it?.name ?: "No specific site" },
                        onSelect = { selectedProject = it }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onMarkBulk(state.employees, dateKey, AttendanceStatus.PRESENT.name, selectedProject?.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = sem.income, contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("All Present", maxLines = 1) }
                    OutlinedButton(
                        onClick = { onMarkBulk(state.employees, dateKey, AttendanceStatus.ABSENT.name, selectedProject?.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("All Absent", maxLines = 1) }
                }
            }
        }

        items(state.employees, key = { "att_${it.id}" }) { emp ->
            val currentStatus = dayMap[emp.id]?.status
            ErpCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(emp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${emp.role} • ${if (emp.type == "DAILY_WAGE") Formatters.formatCurrency(emp.dailySalaryPaise, state.settings.currencySymbol) + "/d" else "Monthly"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AttendanceStatus.entries.forEach { st ->
                            val selected = currentStatus == st.name
                            val tint = when (st) {
                                AttendanceStatus.PRESENT -> sem.income
                                AttendanceStatus.HALF_DAY -> sem.pending
                                AttendanceStatus.ABSENT -> sem.expense
                                AttendanceStatus.LEAVE -> sem.info
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) tint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) tint else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onMark(emp, dateKey, st.name, selectedProject?.id) }
                                    .testTag("att_${emp.id}_${st.shortCode}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    st.shortCode,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabourPaymentsTab(
    state: MainUiState,
    onPay: (Long) -> Unit,
    onDelete: (LabourPaymentEntity) -> Unit,
) {
    val curr = state.settings.currencySymbol
    val sem = SiteLedgerColors.semantic
    val empMap = state.employees.associateBy { it.id }
    val projMap = state.projects.associateBy { it.id }
    var deleteTarget by remember { mutableStateOf<LabourPaymentEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val totalPending = state.employeeSummaries.sumOf { maxOf(0L, it.pendingSalaryPaise) }
            val totalPaid = state.labourPayments.sumOf { it.amountPaise } + state.salaryPayments.sumOf { it.amountPaise }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Total Paid", Formatters.formatCompactCurrency(totalPaid, curr), Icons.Rounded.CheckCircle, sem.income, sem.incomeContainer, Modifier.weight(1f))
                KpiTile("Pending Due", Formatters.formatCompactCurrency(totalPending, curr), Icons.Rounded.Schedule, sem.pending, sem.pendingContainer, Modifier.weight(1f))
            }
        }

        item { SectionHeader("Worker Balances") }
        items(state.employeeSummaries.filter { it.pendingSalaryPaise != 0L }, key = { "bal_${it.employee.id}" }) { es ->
            ErpCard(contentPadding = 12.dp) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(es.employee.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Earned ${Formatters.formatCurrency(es.earnedSalaryPaise, curr)} • Adv ${Formatters.formatCurrency(es.advancesGivenPaise, curr)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            Formatters.formatCurrency(es.pendingSalaryPaise, curr),
                            fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = if (es.pendingSalaryPaise > 0) sem.pending else sem.income
                        )
                        if (es.pendingSalaryPaise > 0) {
                            FilledTonalButton(onClick = { onPay(es.employee.id) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                Text("Pay", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Labour Payment History (${state.labourPayments.size})") }
        if (state.labourPayments.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.Payments, "No labour payments yet", "Record daily or weekly wage settlements.") }
        } else {
            items(state.labourPayments, key = { "lp_${it.id}" }) { lp ->
                ErpCard(contentPadding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(empMap[lp.employeeId]?.name ?: "Worker", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${Formatters.formatDate(lp.dateMillis)} • ${lp.workDaysCount} day(s) • ${lp.paymentMethod}${projMap[lp.projectId]?.let { " • ${it.name}" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(Formatters.formatCurrency(lp.amountPaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sem.expense)
                        IconButton(onClick = { deleteTarget = lp }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete payment", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { lp ->
        ConfirmDialog(
            title = "Delete Payment?",
            message = "Remove labour payment of ${Formatters.formatCurrency(lp.amountPaise, curr)}?",
            onConfirm = { onDelete(lp) },
            onDismiss = { deleteTarget = null }
        )
    }
}
