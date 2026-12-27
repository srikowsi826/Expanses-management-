package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.EmployeeEntity
import com.example.data.db.LabourPaymentEntity
import com.example.data.db.ProjectEntity
import com.example.data.db.ProjectTransactionEntity
import com.example.data.db.VehicleEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.*
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.SiteLedgerColors
import com.example.ui.theme.SiteLedgerTheme
import com.example.util.Formatters

private enum class MainTab(val activeIcon: ImageVector, val idleIcon: ImageVector) {
    HOME(Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    PROJECTS(Icons.Rounded.Apartment, Icons.Outlined.Apartment),
    VEHICLES(Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
    EMPLOYEES(Icons.Rounded.Groups, Icons.Outlined.Groups),
    REPORTS(Icons.Rounded.Assessment, Icons.Outlined.Assessment),
}

private sealed interface SubScreen {
    data class ProjectDetail(val projectId: Long) : SubScreen
    data class Calculator(val projectId: Long? = null) : SubScreen
    data object Settings : SubScreen
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                ThemeMode.DARK.name -> true
                ThemeMode.LIGHT.name -> false
                else -> isSystemInDarkTheme()
            }
            val appStrings = if (state.settings.language == AppLanguage.TAMIL.code) TamilStrings else EnglishStrings

            SiteLedgerTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    if (!state.isUnlocked) {
                        PinLockScreen(
                            expectedHash = state.settings.pinHash,
                            onUnlocked = { viewModel.unlockApp() }
                        )
                    } else {
                        SiteLedgerRoot(state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteLedgerRoot(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    val s = Strings
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf<SubScreen?>(null) }
    var employeeInitialTab by remember { mutableIntStateOf(0) }

    // Sheet state
    var activeSheet by remember { mutableStateOf<QuickSheetType?>(null) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var editingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var preProjectId by remember { mutableStateOf<Long?>(null) }
    var preVehicleId by remember { mutableStateOf<Long?>(null) }
    var preEmployeeId by remember { mutableStateOf<Long?>(null) }

    // Duplicate labour payment warning
    var duplicatePaymentPending by remember { mutableStateOf<Pair<LabourPaymentEntity, String>?>(null) }

    fun resetPreselects() {
        editingProject = null
        editingVehicle = null
        editingEmployee = null
        preProjectId = null
        preVehicleId = null
        preEmployeeId = null
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (subScreen == null) {
                FloatingActionButton(
                    onClick = {
                        resetPreselects()
                        activeSheet = QuickSheetType.MENU
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("fab_quick_entry")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = s.quickEntry, modifier = Modifier.size(28.dp))
                }
            }
        },
        bottomBar = {
            if (subScreen == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val label = when (tab) {
                            MainTab.HOME -> s.navHome
                            MainTab.PROJECTS -> s.navProjects
                            MainTab.VEHICLES -> s.navVehicles
                            MainTab.EMPLOYEES -> s.navEmployees
                            MainTab.REPORTS -> s.navReports
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab == MainTab.EMPLOYEES) employeeInitialTab = 0
                                currentTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.activeIcon else tab.idleIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val sub = subScreen) {
                is SubScreen.ProjectDetail -> ProjectDetailScreen(
                    projectId = sub.projectId,
                    state = state,
                    onBack = { subScreen = null },
                    onEdit = {
                        resetPreselects()
                        editingProject = it
                        activeSheet = QuickSheetType.NEW_PROJECT
                    },
                    onAddExpense = {
                        resetPreselects()
                        preProjectId = it
                        activeSheet = QuickSheetType.GENERAL_EXPENSE
                    },
                    onAddIncome = {
                        resetPreselects()
                        preProjectId = it
                        activeSheet = QuickSheetType.RECORD_INCOME
                    },
                    onAddAdvance = {
                        resetPreselects()
                        preProjectId = it
                        activeSheet = QuickSheetType.RECORD_ADVANCE
                    },
                    onOpenCalculator = { subScreen = SubScreen.Calculator(it) }
                )

                is SubScreen.Calculator -> ProjectCalculatorScreen(
                    state = state,
                    initialProjectId = sub.projectId,
                    onBack = { subScreen = null }
                )

                is SubScreen.Settings -> SettingsScreen(
                    state = state,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onCreateBackup = { onDone -> viewModel.createBackup(context, onDone) },
                    onResetData = { viewModel.resetSampleData() },
                    onLockNow = { viewModel.lockApp() },
                    onBack = { subScreen = null }
                )

                null -> when (currentTab) {
                    MainTab.HOME -> DashboardScreen(
                        state = state,
                        onSelectDateFilter = { viewModel.setDateFilter(it) },
                        onOpenSettings = { subScreen = SubScreen.Settings },
                        onOpenCalculator = { subScreen = SubScreen.Calculator() },
                        onOpenProjects = { currentTab = MainTab.PROJECTS },
                        onOpenProjectDetail = { subScreen = SubScreen.ProjectDetail(it) },
                        onOpenVehicles = { currentTab = MainTab.VEHICLES },
                        onOpenEmployees = { currentTab = MainTab.EMPLOYEES },
                        onOpenReports = { currentTab = MainTab.REPORTS },
                        onDeleteTransaction = { type, id -> viewModel.deleteUnifiedTransaction(type, id) }
                    )

                    MainTab.PROJECTS -> ProjectsScreen(
                        state = state,
                        onOpenDetail = { subScreen = SubScreen.ProjectDetail(it) },
                        onOpenCalculator = { subScreen = SubScreen.Calculator() },
                        onAddProject = {
                            resetPreselects()
                            activeSheet = QuickSheetType.NEW_PROJECT
                        },
                        onEditProject = {
                            resetPreselects()
                            editingProject = it
                            activeSheet = QuickSheetType.NEW_PROJECT
                        },
                        onDeleteProject = { viewModel.deleteProject(it) }
                    )

                    MainTab.VEHICLES -> VehiclesScreen(
                        state = state,
                        onAddVehicle = {
                            resetPreselects()
                            activeSheet = QuickSheetType.ADD_VEHICLE
                        },
                        onEditVehicle = {
                            resetPreselects()
                            editingVehicle = it
                            activeSheet = QuickSheetType.ADD_VEHICLE
                        },
                        onDeleteVehicle = { viewModel.deleteVehicle(it) },
                        onAddVehicleExpense = { vId ->
                            resetPreselects()
                            preVehicleId = vId
                            activeSheet = QuickSheetType.VEHICLE_EXPENSE
                        },
                        onDeleteVehicleExpense = { viewModel.deleteVehicleExpense(it) }
                    )

                    MainTab.EMPLOYEES -> EmployeesScreen(
                        state = state,
                        initialTab = employeeInitialTab,
                        onAddEmployee = {
                            resetPreselects()
                            activeSheet = QuickSheetType.ADD_EMPLOYEE
                        },
                        onEditEmployee = {
                            resetPreselects()
                            editingEmployee = it
                            activeSheet = QuickSheetType.ADD_EMPLOYEE
                        },
                        onDeleteEmployee = { viewModel.deleteEmployee(it) },
                        onMarkAttendance = { emp, dk, st, pId -> viewModel.markAttendance(emp, dk, st, pId) },
                        onMarkBulkAttendance = { emps, dk, st, pId -> viewModel.markBulkAttendance(emps, dk, st, pId) },
                        onPayEmployee = { eId ->
                            resetPreselects()
                            preEmployeeId = eId
                            activeSheet = QuickSheetType.LABOUR_PAYMENT
                        },
                        onAdvanceEmployee = { eId ->
                            resetPreselects()
                            preEmployeeId = eId
                            activeSheet = QuickSheetType.RECORD_ADVANCE
                        },
                        onDeleteLabourPayment = { viewModel.deleteLabourPayment(it) }
                    )

                    MainTab.REPORTS -> ReportsScreen(
                        state = state,
                        onSelectDateFilter = { viewModel.setDateFilter(it) },
                        onAddBillExpense = {
                            resetPreselects()
                            activeSheet = QuickSheetType.GENERAL_EXPENSE
                        },
                        onDeleteBill = { viewModel.deleteBill(it) },
                        onOpenSettings = { subScreen = SubScreen.Settings }
                    )
                }
            }
        }
    }

    // Active Bottom Sheets
    when (activeSheet) {
        QuickSheetType.MENU -> QuickEntryMenuSheet(
            onSelect = { activeSheet = it },
            onJumpAttendance = {
                subScreen = null
                employeeInitialTab = 1
                currentTab = MainTab.EMPLOYEES
            },
            onDismiss = { activeSheet = null }
        )

        QuickSheetType.NEW_PROJECT -> ProjectFormSheet(
            existing = editingProject,
            onSave = { viewModel.saveProject(it) },
            onDismiss = { activeSheet = null; editingProject = null }
        )

        QuickSheetType.ADD_VEHICLE -> VehicleFormSheet(
            existing = editingVehicle,
            onSave = { viewModel.saveVehicle(it) },
            onDismiss = { activeSheet = null; editingVehicle = null }
        )

        QuickSheetType.VEHICLE_EXPENSE -> VehicleExpenseFormSheet(
            vehicles = state.vehicles,
            projects = state.projects,
            preselectedVehicleId = preVehicleId,
            onSave = { viewModel.addVehicleExpense(it) },
            onDismiss = { activeSheet = null; preVehicleId = null }
        )

        QuickSheetType.ADD_EMPLOYEE -> EmployeeFormSheet(
            existing = editingEmployee,
            nextCode = "LAB-${101 + state.employees.size}",
            onSave = { viewModel.saveEmployee(it) },
            onDismiss = { activeSheet = null; editingEmployee = null }
        )

        QuickSheetType.GENERAL_EXPENSE -> GeneralExpenseFormSheet(
            projects = state.projects,
            vehicles = state.vehicles,
            preselectedProjectId = preProjectId,
            onSave = { exp, isProjectLinked ->
                if (isProjectLinked && exp.projectId != null) {
                    viewModel.addProjectTx(
                        ProjectTransactionEntity(
                            projectId = exp.projectId,
                            txType = "EXPENSE",
                            category = exp.category,
                            title = exp.title,
                            amountPaise = exp.amountPaise,
                            paymentMethod = exp.paymentMethod,
                            billNumber = exp.billNumber,
                            receiptUri = exp.receiptUri,
                            dateMillis = exp.dateMillis,
                            notes = exp.notes
                        ),
                        alsoBill = true
                    )
                } else {
                    viewModel.addGeneralExpense(exp)
                }
            },
            onDismiss = { activeSheet = null; preProjectId = null }
        )

        QuickSheetType.LABOUR_PAYMENT -> LabourPaymentFormSheet(
            employees = state.employees,
            projects = state.projects,
            preselectedEmployeeId = preEmployeeId,
            onSave = { pay ->
                viewModel.addLabourPayment(pay) { warnMsg ->
                    duplicatePaymentPending = pay to warnMsg
                }
            },
            onDismiss = { activeSheet = null; preEmployeeId = null }
        )

        QuickSheetType.RECORD_INCOME -> IncomeFormSheet(
            projects = state.projects,
            preselectedProjectId = preProjectId,
            onSave = { viewModel.addIncome(it) },
            onDismiss = { activeSheet = null; preProjectId = null }
        )

        QuickSheetType.RECORD_ADVANCE -> AdvanceFormSheet(
            projects = state.projects,
            employees = state.employees,
            preselectedProjectId = preProjectId,
            preselectedEmployeeId = preEmployeeId,
            onSave = { viewModel.addAdvance(it) },
            onDismiss = { activeSheet = null; preProjectId = null; preEmployeeId = null }
        )

        null -> Unit
    }

    duplicatePaymentPending?.let { (payment, msg) ->
        ConfirmDialog(
            title = "Duplicate Payment Alert",
            message = "$msg Save ${Formatters.formatCurrency(payment.amountPaise, state.settings.currencySymbol)} anyway?",
            confirmLabel = "Save Anyway",
            confirmColor = SiteLedgerColors.semantic.pending,
            onConfirm = { viewModel.addLabourPayment(payment, allowDup = true) },
            onDismiss = { duplicatePaymentPending = null }
        )
    }
}
