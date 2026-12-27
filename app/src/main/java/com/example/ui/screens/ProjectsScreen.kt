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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ProjectEntity
import com.example.data.model.ProjectType
import com.example.ui.MainUiState
import com.example.ui.Strings
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters

@Composable
fun ProjectsScreen(
    state: MainUiState,
    onOpenDetail: (Long) -> Unit,
    onOpenCalculator: () -> Unit,
    onAddProject: () -> Unit,
    onEditProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
) {
    val s = Strings
    val sem = SiteLedgerColors.semantic
    val curr = state.settings.currencySymbol
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }

    val filtered = state.projectSummaries.filter { ps ->
        val matchesType = selectedType == null || ps.project.type == selectedType
        val matchesQuery = query.isBlank() ||
            ps.project.name.contains(query, true) ||
            ps.project.clientName.contains(query, true) ||
            ps.project.location.contains(query, true)
        matchesType && matchesQuery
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
                    Text(s.navProjects, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${state.projects.size} sites • ${state.projects.count { it.status == "ACTIVE" }} active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalIconButton(onClick = onOpenCalculator, modifier = Modifier.testTag("projects_calculator_button")) {
                    Icon(Icons.Rounded.Calculate, contentDescription = s.calculator)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("projects_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("All (${state.projects.size})") },
                    shape = RoundedCornerShape(10.dp)
                )
                ProjectType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t.name,
                        onClick = { selectedType = if (selectedType == t.name) null else t.name },
                        label = { Text(if (s.isTamil) t.labelTa else t.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Apartment,
                    title = "No matching projects",
                    subtitle = "Create a Fixed Amount, Rent Basis, or Work-Based project.",
                    actionLabel = s.newProject,
                    onAction = onAddProject
                )
            }
        } else {
            items(filtered, key = { it.project.id }) { ps ->
                val pType = ProjectType.entries.find { it.name == ps.project.type } ?: ProjectType.FIXED_AMOUNT
                val isProfit = ps.profitLossPaise >= 0
                ErpCard(onClick = { onOpenDetail(ps.project.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = if (s.isTamil) pType.labelTa else pType.label,
                                    tint = sem.info,
                                    containerTint = sem.infoContainer
                                )
                                StatusPill(
                                    text = ps.project.status,
                                    tint = if (ps.project.status == "COMPLETED") sem.income else sem.pending,
                                    containerTint = if (ps.project.status == "COMPLETED") sem.incomeContainer else sem.pendingContainer
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(ps.project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${ps.project.clientName}${if (ps.project.location.isNotBlank()) " • ${ps.project.location}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(onClick = { onEditProject(ps.project) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit project", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = ps.project }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project", tint = sem.expense, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Contract / Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCurrency(ps.totalIncomePaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatCurrency(ps.totalExpensePaise, curr), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = sem.expense)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Profit / Loss", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.formatCurrency(ps.profitLossPaise, curr),
                                fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = if (isProfit) sem.income else sem.expense
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedProgressBar(
                        progress = ps.project.completionPercent / 100f,
                        color = if (ps.project.status == "COMPLETED") sem.income else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ps.project.completionPercent}% complete • ${ps.totalDaysTaken} days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Pending: ${Formatters.formatCompactCurrency(ps.pendingReceivablePaise, curr)}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = sem.pending)
                    }
                }
            }
        }
    }

    deleteTarget?.let { p ->
        ConfirmDialog(
            title = "Delete Project?",
            message = "Delete '${p.name}' and its linked project transactions?",
            onConfirm = { onDeleteProject(p) },
            onDismiss = { deleteTarget = null }
        )
    }
}
