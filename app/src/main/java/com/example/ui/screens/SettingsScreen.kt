package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.db.SettingsEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.MainUiState
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.ErpCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SiteLedgerColors
import com.example.util.ExportHelper
import com.example.util.Formatters
import com.example.util.NetworkAndSecurity
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onUpdateSettings: (SettingsEntity) -> Unit,
    onCreateBackup: (onDone: (File) -> Unit) -> Unit,
    onResetData: () -> Unit,
    onLockNow: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val s = state.settings
    val context = LocalContext.current
    val sem = SiteLedgerColors.semantic

    var companyName by remember(s.companyName) { mutableStateOf(s.companyName) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Security") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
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
            // Business Profile
            item {
                ErpCard {
                    SectionHeader("Business Profile")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("Company Name") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onUpdateSettings(s.copy(companyName = companyName.trim().ifBlank { "SiteLedger" })) },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Update Name") }
                }
            }

            // Appearance & Language
            item {
                ErpCard {
                    SectionHeader("Display & Language")
                    Spacer(Modifier.height(10.dp))
                    DropdownSelectorField(
                        label = "Theme Mode",
                        items = ThemeMode.entries,
                        selected = ThemeMode.entries.find { it.name == s.themeMode } ?: ThemeMode.LIGHT,
                        itemLabel = { it.label },
                        onSelect = { onUpdateSettings(s.copy(themeMode = it.name)) }
                    )
                    Spacer(Modifier.height(10.dp))
                    DropdownSelectorField(
                        label = "Language / மொழி",
                        items = AppLanguage.entries,
                        selected = AppLanguage.entries.find { it.code == s.language } ?: AppLanguage.ENGLISH,
                        itemLabel = { it.label },
                        onSelect = { onUpdateSettings(s.copy(language = it.code)) }
                    )
                    Spacer(Modifier.height(10.dp))
                    val currencies = listOf("₹" to "INR", "$" to "USD", "AED " to "AED", "SAR " to "SAR", "£" to "GBP", "€" to "EUR")
                    val currentCurr = currencies.find { it.second == s.currencyCode } ?: currencies.first()
                    DropdownSelectorField(
                        label = "Currency",
                        items = currencies,
                        selected = currentCurr,
                        itemLabel = { "${it.second} (${it.first.trim()})" },
                        onSelect = { onUpdateSettings(s.copy(currencySymbol = it.first, currencyCode = it.second)) }
                    )
                }
            }

            // Calculation Rules
            item {
                ErpCard {
                    SectionHeader("Salary Calculation Rules")
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DropdownSelectorField(
                            label = "Half-Day %",
                            items = listOf(25, 50, 60, 75),
                            selected = s.halfDayFactorPercent,
                            itemLabel = { "$it%" },
                            onSelect = { onUpdateSettings(s.copy(halfDayFactorPercent = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelectorField(
                            label = "Days / Month",
                            items = listOf(24, 26, 28, 30),
                            selected = s.monthlyWorkingDays,
                            itemLabel = { "$it days" },
                            onSelect = { onUpdateSettings(s.copy(monthlyWorkingDays = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pending Payment Reminders", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Highlight overdue salaries on Dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = s.remindersEnabled,
                            onCheckedChange = { onUpdateSettings(s.copy(remindersEnabled = it)) }
                        )
                    }
                }
            }

            // Security PIN Lock
            item {
                ErpCard {
                    SectionHeader("App Security (PIN Lock)")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("4-Digit PIN Protection", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(if (s.pinEnabled) "Lock active on launch" else "Disabled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = s.pinEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && s.pinHash.isBlank()) showPinDialog = true
                                else onUpdateSettings(s.copy(pinEnabled = enabled))
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (s.pinHash.isBlank()) "Set PIN" else "Change PIN")
                        }
                        if (s.pinEnabled && s.pinHash.isNotBlank()) {
                            FilledTonalButton(onClick = onLockNow, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lock Now")
                            }
                        }
                    }
                }
            }

            // Backup & Offline Data
            item {
                ErpCard {
                    SectionHeader("Database Backup & Offline Queue")
                    Spacer(Modifier.height(8.dp))
                    DetailLine("Last Backup", if (s.lastBackupMillis > 0) Formatters.formatDateTime(s.lastBackupMillis) else "Never")
                    DetailLine("Unbacked Local Logs", "${state.pendingSyncCount} items", sem.info)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onCreateBackup { file ->
                                ExportHelper.shareFile(context, file, "application/json", "SiteLedger JSON Backup")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export JSON Backup")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = sem.expense)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset & Reload Sample Data")
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false; newPin = "" },
            title = { Text("Set 4-Digit PIN") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("Enter 4 digits") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.length == 4,
                    onClick = {
                        onUpdateSettings(s.copy(pinEnabled = true, pinHash = NetworkAndSecurity.hashPin(newPin)))
                        newPin = ""
                        showPinDialog = false
                    }
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false; newPin = "" }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        ConfirmDialog(
            title = "Reset Database?",
            message = "This clears all records and restores fresh realistic construction sample data.",
            confirmLabel = "Reset",
            onConfirm = onResetData,
            onDismiss = { showResetConfirm = false }
        )
    }
}
