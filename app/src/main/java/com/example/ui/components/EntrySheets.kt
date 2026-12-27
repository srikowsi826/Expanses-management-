package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.db.*
import com.example.data.model.*
import com.example.ui.Strings
import com.example.ui.theme.SiteLedgerColors
import com.example.util.Formatters
import com.example.util.NetworkAndSecurity
import java.io.File

enum class QuickSheetType {
    MENU,
    NEW_PROJECT,
    VEHICLE_EXPENSE,
    ADD_VEHICLE,
    ADD_EMPLOYEE,
    LABOUR_PAYMENT,
    GENERAL_EXPENSE,
    RECORD_INCOME,
    RECORD_ADVANCE,
}

private data class QuickMenuAction(
    val type: QuickSheetType,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val onCustomClick: (() -> Unit)? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntryMenuSheet(
    onSelect: (QuickSheetType) -> Unit,
    onJumpAttendance: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = Strings
    val sem = SiteLedgerColors.semantic
    val actions = listOf(
        QuickMenuAction(QuickSheetType.NEW_PROJECT, s.newProject, Icons.Rounded.DomainAdd, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer),
        QuickMenuAction(QuickSheetType.VEHICLE_EXPENSE, s.addVehicleExpense, Icons.Rounded.LocalGasStation, sem.info, sem.infoContainer),
        QuickMenuAction(QuickSheetType.ADD_EMPLOYEE, s.addEmployee, Icons.Rounded.PersonAdd, sem.income, sem.incomeContainer),
        QuickMenuAction(QuickSheetType.MENU, s.markAttendance, Icons.Rounded.FactCheck, sem.pending, sem.pendingContainer, onCustomClick = onJumpAttendance),
        QuickMenuAction(QuickSheetType.LABOUR_PAYMENT, s.addLabourPayment, Icons.Rounded.Payments, sem.income, sem.incomeContainer),
        QuickMenuAction(QuickSheetType.GENERAL_EXPENSE, s.addGeneralExpense, Icons.Rounded.ReceiptLong, sem.expense, sem.expenseContainer),
        QuickMenuAction(QuickSheetType.RECORD_INCOME, s.recordIncome, Icons.Rounded.TrendingUp, sem.income, sem.incomeContainer),
        QuickMenuAction(QuickSheetType.RECORD_ADVANCE, s.recordAdvance, Icons.Rounded.AccountBalanceWallet, sem.pending, sem.pendingContainer),
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            SheetHeader(title = s.quickEntry, onClose = onDismiss)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                items(actions) { act ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (act.onCustomClick != null) {
                                    onDismiss()
                                    act.onCustomClick.invoke()
                                } else {
                                    onSelect(act.type)
                                }
                            }
                            .testTag("quick_${act.label.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(act.container),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(act.icon, contentDescription = act.label, tint = act.tint, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = act.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFormSheet(
    existing: ProjectEntity? = null,
    onSave: (ProjectEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var client by remember { mutableStateOf(existing?.clientName ?: "") }
    var location by remember { mutableStateOf(existing?.location ?: "") }
    var type by remember { mutableStateOf(ProjectType.entries.find { it.name == existing?.type } ?: ProjectType.FIXED_AMOUNT) }
    var status by remember { mutableStateOf(ProjectStatus.entries.find { it.name == existing?.status } ?: ProjectStatus.ACTIVE) }
    var fixedAmt by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.fixedAmountPaise) } ?: "") }
    var addIncome by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.additionalIncomePaise) } ?: "") }
    var lRate by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.rentLabourRatePaise) } ?: "800") }
    var lQty by remember { mutableStateOf(existing?.rentLabourQty?.toString() ?: "") }
    var cRate by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.rentCraneRatePaise) } ?: "12000") }
    var cQty by remember { mutableStateOf(existing?.rentCraneQty?.toString() ?: "") }
    var tRate by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.rentTractorRatePaise) } ?: "4500") }
    var tQty by remember { mutableStateOf(existing?.rentTractorQty?.toString() ?: "") }
    var fRate by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.rentFoodRatePaise) } ?: "200") }
    var fQty by remember { mutableStateOf(existing?.rentFoodQty?.toString() ?: "") }
    var startDate by remember { mutableStateOf(existing?.startDateMillis ?: System.currentTimeMillis()) }
    var progress by remember { mutableStateOf((existing?.completionPercent ?: 0).toFloat()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(if (existing == null) "New Project" else "Edit Project", onDismiss)
            OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Project Name *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = client, onValueChange = { client = it }, label = { Text("Client Name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Site Location") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

            DropdownSelectorField("Project Type", ProjectType.entries, type, { it.label }, { type = it })
            DropdownSelectorField("Status", ProjectStatus.entries, status, { it.label }, { status = it })

            if (type == ProjectType.RENT_BASIS) {
                Text("Rent Rates & Quantities", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(lRate, { lRate = it }, label = { Text("Labour Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(lQty, { lQty = it }, label = { Text("Days/Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cRate, { cRate = it }, label = { Text("Crane Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(cQty, { cQty = it }, label = { Text("Days/Hrs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(tRate, { tRate = it }, label = { Text("Tractor Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(tQty, { tQty = it }, label = { Text("Days/Trips") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(fRate, { fRate = it }, label = { Text("Food Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(fQty, { fQty = it }, label = { Text("Count") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
            } else {
                OutlinedTextField(
                    value = fixedAmt,
                    onValueChange = { fixedAmt = it; error = null },
                    label = { Text("Fixed Contract Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = addIncome,
                onValueChange = { addIncome = it },
                label = { Text("Additional Income (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            DatePickerRow("Start Date", startDate, { startDate = it })

            Column {
                Text("Completion Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
            }

            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), maxLines = 3)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = {
                    if (name.isBlank()) { error = "Please enter project name"; return@Button }
                    val fixedPaise = if (type != ProjectType.RENT_BASIS) {
                        Formatters.rupeesInputToPaise(fixedAmt) ?: run { error = "Enter a valid contract amount"; return@Button }
                    } else 0L
                    onSave(
                        (existing ?: ProjectEntity(name = "", clientName = "", type = type.name)).copy(
                            name = name.trim(),
                            clientName = client.trim().ifBlank { "Private Client" },
                            location = location.trim(),
                            type = type.name,
                            status = status.name,
                            fixedAmountPaise = fixedPaise,
                            additionalIncomePaise = Formatters.rupeesInputToPaise(addIncome) ?: 0L,
                            rentLabourRatePaise = Formatters.rupeesInputToPaise(lRate) ?: 0L,
                            rentLabourQty = lQty.toIntOrNull() ?: 0,
                            rentCraneRatePaise = Formatters.rupeesInputToPaise(cRate) ?: 0L,
                            rentCraneQty = cQty.toIntOrNull() ?: 0,
                            rentTractorRatePaise = Formatters.rupeesInputToPaise(tRate) ?: 0L,
                            rentTractorQty = tQty.toIntOrNull() ?: 0,
                            rentFoodRatePaise = Formatters.rupeesInputToPaise(fRate) ?: 0L,
                            rentFoodQty = fQty.toIntOrNull() ?: 0,
                            startDateMillis = startDate,
                            completionDateMillis = if (status == ProjectStatus.COMPLETED) (existing?.completionDateMillis ?: System.currentTimeMillis()) else null,
                            completionPercent = if (status == ProjectStatus.COMPLETED) 100 else progress.toInt(),
                            notes = notes.trim(),
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_project_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Project") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleFormSheet(
    existing: VehicleEntity? = null,
    onSave: (VehicleEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var reg by remember { mutableStateOf(existing?.registrationNumber ?: "") }
    var type by remember { mutableStateOf(VehicleType.entries.find { it.name == existing?.type } ?: VehicleType.CRANE) }
    var fuel by remember { mutableStateOf(FuelType.entries.find { it.name == existing?.fuelType } ?: FuelType.DIESEL) }
    var status by remember { mutableStateOf(VehicleStatus.entries.find { it.name == existing?.status } ?: VehicleStatus.ACTIVE) }
    var driver by remember { mutableStateOf(existing?.driverName ?: "") }
    var openingOdo by remember { mutableStateOf(existing?.openingOdometer?.toString() ?: "0") }
    var currentOdo by remember { mutableStateOf(existing?.currentOdometer?.toString() ?: "0") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(if (existing == null) "Add Vehicle" else "Edit Vehicle", onDismiss)
            OutlinedTextField(name, { name = it; error = null }, label = { Text("Vehicle Name *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(reg, { reg = it }, label = { Text("Registration Number *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownSelectorField("Type", VehicleType.entries, type, { it.label }, { type = it }, Modifier.weight(1f))
                DropdownSelectorField("Fuel", FuelType.entries, fuel, { it.label }, { fuel = it }, Modifier.weight(1f))
            }
            DropdownSelectorField("Status", VehicleStatus.entries, status, { it.label }, { status = it })
            OutlinedTextField(driver, { driver = it }, label = { Text("Driver Name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(openingOdo, { openingOdo = it }, label = { Text("Opening Odo (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(currentOdo, { currentOdo = it }, label = { Text("Current Odo (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    if (name.isBlank() || reg.isBlank()) { error = "Name and registration are required"; return@Button }
                    val odoStart = openingOdo.toLongOrNull() ?: 0L
                    val odoCurr = (currentOdo.toLongOrNull() ?: odoStart).coerceAtLeast(odoStart)
                    onSave(
                        (existing ?: VehicleEntity(name = "", registrationNumber = "", type = type.name)).copy(
                            name = name.trim(), registrationNumber = reg.trim().uppercase(),
                            type = type.name, fuelType = fuel.name, status = status.name,
                            driverName = driver.trim(), openingOdometer = odoStart, currentOdometer = odoCurr
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_vehicle_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Vehicle") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleExpenseFormSheet(
    vehicles: List<VehicleEntity>,
    projects: List<ProjectEntity>,
    preselectedVehicleId: Long? = null,
    onSave: (VehicleExpenseEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var vehicle by remember { mutableStateOf(vehicles.find { it.id == preselectedVehicleId } ?: vehicles.firstOrNull()) }
    var project by remember { mutableStateOf<ProjectEntity?>(null) }
    var category by remember { mutableStateOf(VehicleExpenseCategory.DIESEL) }
    var amount by remember { mutableStateOf("") }
    var liters by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf(vehicle?.currentOdometer?.toString() ?: "") }
    var billNo by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            receiptPath = NetworkAndSecurity.copyReceiptToInternalStorage(context, uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("Add Vehicle Expense", onDismiss)
            if (vehicles.isEmpty()) {
                Text("Add a vehicle first before recording vehicle expenses.")
                return@Column
            }
            DropdownSelectorField("Vehicle *", vehicles, vehicle, { "${it.name} (${it.registrationNumber})" }, { vehicle = it; odo = it.currentOdometer.toString() })
            DropdownSelectorField("Expense Category", VehicleExpenseCategory.entries, category, { it.label }, { category = it })
            OutlinedTextField(amount, { amount = it; error = null }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

            if (category == VehicleExpenseCategory.DIESEL || category == VehicleExpenseCategory.PETROL) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(liters, { liters = it }, label = { Text("Fuel Liters") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(odo, { odo = it }, label = { Text("Odometer (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
            } else {
                OutlinedTextField(odo, { odo = it }, label = { Text("Odometer Reading (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            }

            if (projects.isNotEmpty()) {
                DropdownSelectorField("Link Project (Optional)", listOf<ProjectEntity?>(null) + projects, project, { it?.name ?: "None (General Fleet)" }, { project = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownSelectorField("Payment", PaymentMethod.entries, method, { it.label }, { method = it }, Modifier.weight(1f))
                OutlinedTextField(billNo, { billNo = it }, label = { Text("Bill No.") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            }
            DatePickerRow("Date", dateMillis, { dateMillis = it })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (receiptPath == null) "Attach Bill Photo" else "Bill Photo Attached ✓")
            }
            receiptPath?.let { path ->
                AsyncImage(model = File(path), contentDescription = "Receipt preview", modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)))
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val v = vehicle ?: return@Button
                    val paise = Formatters.rupeesInputToPaise(amount) ?: run { error = "Enter valid amount"; return@Button }
                    val fuelMilli = ((liters.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                    onSave(
                        VehicleExpenseEntity(
                            vehicleId = v.id, projectId = project?.id, category = category.name,
                            amountPaise = paise, fuelLitersMilli = fuelMilli,
                            odometerReading = odo.toLongOrNull() ?: v.currentOdometer,
                            paymentMethod = method.name, billNumber = billNo.trim(),
                            receiptUri = receiptPath, dateMillis = dateMillis, notes = notes.trim()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_vehicle_expense_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Expense") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeFormSheet(
    existing: EmployeeEntity? = null,
    nextCode: String = "LAB-105",
    onSave: (EmployeeEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf(existing?.employeeCode ?: nextCode) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var role by remember { mutableStateOf(existing?.role ?: "Mason") }
    var type by remember { mutableStateOf(EmployeeType.entries.find { it.name == existing?.type } ?: EmployeeType.DAILY_WAGE) }
    var daily by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.dailySalaryPaise) } ?: "800") }
    var monthly by remember { mutableStateOf(existing?.let { Formatters.paiseToInput(it.monthlySalaryPaise) } ?: "22000") }
    var payDetails by remember { mutableStateOf(existing?.paymentDetails ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(if (existing == null) "Add Employee" else "Edit Employee", onDismiss)
            OutlinedTextField(code, { code = it }, label = { Text("Employee ID *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it; error = null }, label = { Text("Full Name *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(role, { role = it }, label = { Text("Job Role") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Employee Type", EmployeeType.entries, type, { it.label }, { type = it })
            if (type == EmployeeType.DAILY_WAGE) {
                OutlinedTextField(daily, { daily = it }, label = { Text("Daily Wage Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            } else {
                OutlinedTextField(monthly, { monthly = it }, label = { Text("Monthly Salary *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(payDetails, { payDetails = it }, label = { Text("Bank / UPI / Cash Details") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    if (name.isBlank() || code.isBlank()) { error = "Name and ID are required"; return@Button }
                    val dPaise = Formatters.rupeesInputToPaise(daily) ?: 0L
                    val mPaise = Formatters.rupeesInputToPaise(monthly) ?: 0L
                    onSave(
                        (existing ?: EmployeeEntity(employeeCode = code, name = name, role = role, type = type.name)).copy(
                            employeeCode = code.trim().uppercase(),
                            name = name.trim(),
                            phone = phone.trim(),
                            role = role.trim().ifBlank { "Worker" },
                            type = type.name,
                            dailySalaryPaise = if (type == EmployeeType.DAILY_WAGE) dPaise else 0L,
                            monthlySalaryPaise = if (type == EmployeeType.PERMANENT) mPaise else 0L,
                            paymentDetails = payDetails.trim(),
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_employee_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Employee") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralExpenseFormSheet(
    projects: List<ProjectEntity>,
    vehicles: List<VehicleEntity>,
    preselectedProjectId: Long? = null,
    onSave: (GeneralExpenseEntity, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var amount by remember { mutableStateOf("") }
    var project by remember { mutableStateOf(projects.find { it.id == preselectedProjectId }) }
    var vehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var billNo by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            receiptPath = NetworkAndSecurity.copyReceiptToInternalStorage(context, uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("Add Expense / Bill", onDismiss)
            OutlinedTextField(title, { title = it; error = null }, label = { Text("Description / Title *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Category", ExpenseCategory.entries, category, { it.label }, { category = it })
            OutlinedTextField(amount, { amount = it; error = null }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Project (Optional)", listOf<ProjectEntity?>(null) + projects, project, { it?.name ?: "None (General)" }, { project = it })
            if (vehicles.isNotEmpty()) {
                DropdownSelectorField("Vehicle (Optional)", listOf<VehicleEntity?>(null) + vehicles, vehicle, { it?.name ?: "None" }, { vehicle = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownSelectorField("Payment", PaymentMethod.entries, method, { it.label }, { method = it }, Modifier.weight(1f))
                OutlinedTextField(billNo, { billNo = it }, label = { Text("Bill No.") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
            }
            DatePickerRow("Date", dateMillis, { dateMillis = it })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().testTag("attach_receipt_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (receiptPath == null) "Attach Bill Photo (Gallery)" else "Receipt Attached ✓")
            }
            receiptPath?.let {
                AsyncImage(model = File(it), contentDescription = "Bill preview", modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)))
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val paise = Formatters.rupeesInputToPaise(amount) ?: run { error = "Enter valid amount"; return@Button }
                    val cleanTitle = title.trim().ifBlank { category.label }
                    onSave(
                        GeneralExpenseEntity(
                            title = cleanTitle, category = category.name, amountPaise = paise,
                            projectId = project?.id, vehicleId = vehicle?.id,
                            paymentMethod = method.name, billNumber = billNo.trim(),
                            receiptUri = receiptPath, dateMillis = dateMillis, notes = notes.trim()
                        ),
                        project != null
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_expense_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Expense") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabourPaymentFormSheet(
    employees: List<EmployeeEntity>,
    projects: List<ProjectEntity>,
    preselectedEmployeeId: Long? = null,
    onSave: (LabourPaymentEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var employee by remember { mutableStateOf(employees.find { it.id == preselectedEmployeeId } ?: employees.firstOrNull()) }
    var project by remember { mutableStateOf<ProjectEntity?>(null) }
    var amount by remember { mutableStateOf(employee?.let { Formatters.paiseToInput(it.dailySalaryPaise) } ?: "") }
    var days by remember { mutableStateOf("1") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("Add Labour / Wage Payment", onDismiss)
            if (employees.isEmpty()) { Text("Please add employees first."); return@Column }
            DropdownSelectorField("Employee *", employees, employee, { "${it.name} (${it.role})" }, { employee = it })
            DropdownSelectorField("Project (Optional)", listOf<ProjectEntity?>(null) + projects, project, { it?.name ?: "General" }, { project = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amount, { amount = it; error = null }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1.3f))
                OutlinedTextField(days, { days = it }, label = { Text("Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(0.7f))
            }
            DropdownSelectorField("Payment Method", PaymentMethod.entries, method, { it.label }, { method = it })
            DatePickerRow("Payment Date", dateMillis, { dateMillis = it })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val emp = employee ?: return@Button
                    val paise = Formatters.rupeesInputToPaise(amount) ?: run { error = "Enter valid amount"; return@Button }
                    onSave(
                        LabourPaymentEntity(
                            employeeId = emp.id, projectId = project?.id, amountPaise = paise,
                            workDaysCount = days.toIntOrNull() ?: 1,
                            dateKey = Formatters.formatDateKey(dateMillis), dateMillis = dateMillis,
                            paymentMethod = method.name, notes = notes.trim()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_labour_payment_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Record Payment") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeFormSheet(
    projects: List<ProjectEntity>,
    preselectedProjectId: Long? = null,
    onSave: (IncomeEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("Milestone Payment") }
    var project by remember { mutableStateOf(projects.find { it.id == preselectedProjectId }) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.BANK) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("Record Income", onDismiss)
            OutlinedTextField(title, { title = it }, label = { Text("Income Title *") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Project (Optional)", listOf<ProjectEntity?>(null) + projects, project, { it?.name ?: "General Business Income" }, { project = it })
            OutlinedTextField(amount, { amount = it; error = null }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Payment Method", PaymentMethod.entries, method, { it.label }, { method = it })
            DatePickerRow("Date", dateMillis, { dateMillis = it })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val paise = Formatters.rupeesInputToPaise(amount) ?: run { error = "Enter valid amount"; return@Button }
                    onSave(
                        IncomeEntity(
                            title = title.trim().ifBlank { "Income" },
                            projectId = project?.id, amountPaise = paise,
                            paymentMethod = method.name, dateMillis = dateMillis, notes = notes.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SiteLedgerColors.semantic.income, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_income_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Income") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvanceFormSheet(
    projects: List<ProjectEntity>,
    employees: List<EmployeeEntity>,
    preselectedProjectId: Long? = null,
    preselectedEmployeeId: Long? = null,
    onSave: (AdvanceEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var direction by remember {
        mutableStateOf(if (preselectedEmployeeId != null) AdvanceDirection.GIVEN_TO_EMPLOYEE else AdvanceDirection.RECEIVED_FROM_CLIENT)
    }
    var project by remember { mutableStateOf(projects.find { it.id == preselectedProjectId }) }
    var employee by remember { mutableStateOf(employees.find { it.id == preselectedEmployeeId } ?: employees.firstOrNull()) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader("Record Advance", onDismiss)
            DropdownSelectorField("Advance Type", AdvanceDirection.entries, direction, { it.label }, { direction = it })
            if (direction == AdvanceDirection.GIVEN_TO_EMPLOYEE) {
                DropdownSelectorField("Employee *", employees, employee, { "${it.name} (${it.role})" }, { employee = it })
            }
            DropdownSelectorField("Project (Optional)", listOf<ProjectEntity?>(null) + projects, project, { it?.name ?: "None" }, { project = it })
            OutlinedTextField(amount, { amount = it; error = null }, label = { Text("Advance Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            DropdownSelectorField("Payment Method", PaymentMethod.entries, method, { it.label }, { method = it })
            DatePickerRow("Date", dateMillis, { dateMillis = it })
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val paise = Formatters.rupeesInputToPaise(amount) ?: run { error = "Enter valid amount"; return@Button }
                    onSave(
                        AdvanceEntity(
                            direction = direction.name,
                            employeeId = if (direction == AdvanceDirection.GIVEN_TO_EMPLOYEE) employee?.id else null,
                            projectId = project?.id,
                            amountPaise = paise, paymentMethod = method.name,
                            dateMillis = dateMillis, notes = notes.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SiteLedgerColors.semantic.pending, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_advance_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save Advance") }
        }
    }
}
