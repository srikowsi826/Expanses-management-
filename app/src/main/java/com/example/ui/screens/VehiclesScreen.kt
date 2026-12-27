package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.VehicleEntity
import com.example.data.db.VehicleExpenseEntity
import com.example.data.model.VehicleType
import com.example.ui.MainUiState
import com.example.ui.Strings
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters
import java.util.Locale

@Composable
fun VehiclesScreen(
    state: MainUiState,
    onAddVehicle: () -> Unit,
    onEditVehicle: (VehicleEntity) -> Unit,
    onDeleteVehicle: (VehicleEntity) -> Unit,
    onAddVehicleExpense: (Long?) -> Unit,
    onDeleteVehicleExpense: (VehicleExpenseEntity) -> Unit,
) {
    val s = Strings
    val sem = SiteLedgerColors.semantic
    val curr = state.settings.currencySymbol
    var selectedType by remember { mutableStateOf<String?>(null) }
    var expandedVehicleId by remember { mutableStateOf<Long?>(null) }
    var deleteVehicleTarget by remember { mutableStateOf<VehicleEntity?>(null) }

    val filtered = state.vehicleSummaries.filter { selectedType == null || it.vehicle.type == selectedType }
    val totalFleetSpend = state.vehicleSummaries.sumOf { it.totalExpensePaise }
    val totalFuelSpend = state.vehicleSummaries.sumOf { it.fuelExpensePaise }
    val totalMaintSpend = state.vehicleSummaries.sumOf { it.maintenanceExpensePaise }
    val maxVehicleCost = (state.vehicleSummaries.maxOfOrNull { it.totalExpensePaise } ?: 1L).coerceAtLeast(1L)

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
                    Text(s.navVehicles, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${state.vehicles.size} vehicles • ${state.vehicles.count { it.status == "ACTIVE" }} active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onAddVehicle, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag("add_vehicle_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vehicle")
                }
            }
        }

        // Fleet Summary Strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(
                    label = "Total Spend",
                    value = Formatters.formatCompactCurrency(totalFleetSpend, curr),
                    icon = Icons.Rounded.LocalShipping,
                    tint = sem.expense,
                    containerTint = sem.expenseContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "Fuel Cost",
                    value = Formatters.formatCompactCurrency(totalFuelSpend, curr),
                    icon = Icons.Rounded.LocalGasStation,
                    tint = sem.info,
                    containerTint = sem.infoContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "Maint.",
                    value = Formatters.formatCompactCurrency(totalMaintSpend, curr),
                    icon = Icons.Rounded.Build,
                    tint = sem.pending,
                    containerTint = sem.pendingContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Vehicle Expense Comparison Chart
        if (state.vehicleSummaries.isNotEmpty()) {
            item {
                ErpCard {
                    SectionHeader("Vehicle Expense Comparison")
                    Spacer(Modifier.height(10.dp))
                    state.vehicleSummaries.sortedByDescending { it.totalExpensePaise }.forEachIndexed { idx, vs ->
                        HorizontalMetricBar(
                            label = vs.vehicle.name,
                            valueText = Formatters.formatCurrency(vs.totalExpensePaise, curr),
                            fraction = vs.totalExpensePaise.toFloat() / maxVehicleCost.toFloat(),
                            color = if (idx == 0) sem.expense else sem.info
                        )
                        if (idx < state.vehicleSummaries.lastIndex) Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        // Type Filter Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("All") }, shape = RoundedCornerShape(10.dp))
                VehicleType.entries.forEach { vt ->
                    FilterChip(
                        selected = selectedType == vt.name,
                        onClick = { selectedType = if (selectedType == vt.name) null else vt.name },
                        label = { Text(if (s.isTamil) vt.labelTa else vt.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.LocalShipping,
                    title = "No vehicles found",
                    subtitle = "Add cranes, tractors, lorries, or bikes to track fuel & mileage.",
                    actionLabel = "Add Vehicle",
                    onAction = onAddVehicle
                )
            }
        } else {
            items(filtered, key = { it.vehicle.id }) { vs ->
                val v = vs.vehicle
                val isExpanded = expandedVehicleId == v.id
                val vExpenses = state.vehicleExpenses.filter { it.vehicleId == v.id }
                val icon = when (v.type) {
                    "CRANE" -> Icons.Rounded.PrecisionManufacturing
                    "TRACTOR" -> Icons.Rounded.Agriculture
                    "LORRY" -> Icons.Rounded.LocalShipping
                    else -> Icons.Rounded.TwoWheeler
                }

                ErpCard(onClick = { expandedVehicleId = if (isExpanded) null else v.id }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(sem.infoContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = v.type, tint = sem.info, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(v.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                StatusPill(
                                    text = v.status,
                                    tint = if (v.status == "ACTIVE") sem.income else sem.pending,
                                    containerTint = if (v.status == "ACTIVE") sem.incomeContainer else sem.pendingContainer
                                )
                            }
                            Text(
                                "${v.registrationNumber} • ${v.driverName.ifBlank { "No driver" }} • ${v.fuelType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        VehicleStat("Distance", "${vs.distanceTravelledKm} km")
                        VehicleStat("Mileage", if (vs.fuelEfficiencyKmPerL > 0) "${String.format(Locale.US, "%.1f", vs.fuelEfficiencyKmPerL)} km/L" else "—")
                        VehicleStat("Fuel", "${String.format(Locale.US, "%.0f", vs.totalFuelLiters)} L")
                        VehicleStat("Total", Formatters.formatCompactCurrency(vs.totalExpensePaise, curr), sem.expense)
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { onAddVehicleExpense(v.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log Fuel/Exp")
                        }
                        IconButton(onClick = { onEditVehicle(v) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit vehicle", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deleteVehicleTarget = v }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete vehicle", tint = sem.expense, modifier = Modifier.size(18.dp))
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider()
                            Spacer(Modifier.height(8.dp))
                            Text("Recent Logs (${vExpenses.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            if (vExpenses.isEmpty()) {
                                Text("No fuel or service logs yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                vExpenses.take(6).forEach { exp ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${exp.category}${if (exp.fuelLitersMilli > 0) " (${exp.fuelLitersMilli / 1000.0}L)" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "${Formatters.formatShortDate(exp.dateMillis)} • Odo ${exp.odometerReading} km${if (exp.notes.isNotBlank()) " • ${exp.notes}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(Formatters.formatCurrency(exp.amountPaise, curr), fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = sem.expense)
                                            IconButton(onClick = { onDeleteVehicleExpense(exp) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Delete log", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteVehicleTarget?.let { v ->
        ConfirmDialog(
            title = "Delete Vehicle?",
            message = "Delete '${v.name}' (${v.registrationNumber}) and its expense history?",
            onConfirm = { onDeleteVehicle(v) },
            onDismiss = { deleteVehicleTarget = null }
        )
    }
}

@Composable
private fun VehicleStat(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
    }
}
