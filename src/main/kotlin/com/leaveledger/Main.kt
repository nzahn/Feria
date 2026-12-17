package com.leaveledger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.leaveledger.data.DatabaseManager
import com.leaveledger.data.DatevAndIcsExporter
import com.leaveledger.data.ExcelService
import com.leaveledger.data.HolidayPresets
import com.leaveledger.data.LeaveLedgerRepository
import com.leaveledger.data.PdfStatementExporter
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.ui.components.ConfirmDialog
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.LeaveLedgerAppIconPainter
import com.leaveledger.ui.components.StatusBar
import com.leaveledger.ui.components.pickFileNative
import com.leaveledger.ui.dialogs.AbsenceEditorDialog
import com.leaveledger.ui.dialogs.AddBlackoutPeriodDialog
import com.leaveledger.ui.dialogs.AddHolidayDialog
import com.leaveledger.ui.dialogs.CompanyClosureDialog
import com.leaveledger.ui.dialogs.EmployeeEditorDialog
import com.leaveledger.ui.dialogs.EntitlementEditorDialog
import com.leaveledger.ui.dialogs.ExcelImportDialog
import com.leaveledger.ui.dialogs.ScheduleChangeDialog
import com.leaveledger.ui.dialogs.ShortcutsDialog
import com.leaveledger.ui.dialogs.SickDuringVacationDialog
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.stringsFor
import com.leaveledger.ui.screens.AbsencesScreen
import com.leaveledger.ui.screens.AuditLogScreen
import com.leaveledger.ui.screens.DashboardScreen
import com.leaveledger.ui.screens.EmployeesScreen
import com.leaveledger.ui.screens.HolidaysScreen
import com.leaveledger.ui.screens.MatrixScreen
import com.leaveledger.ui.screens.ReportsDataScreen
import com.leaveledger.ui.screens.SettingsScreen
import com.leaveledger.ui.state.AppStateHolder
import com.leaveledger.ui.theme.LeaveLedgerTheme
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.background.Mica
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.Icon
import io.github.composefluent.component.InfoBar
import io.github.composefluent.component.InfoBarSeverity
import io.github.composefluent.component.MenuItem
import io.github.composefluent.component.NavigationDisplayMode
import io.github.composefluent.component.NavigationView
import io.github.composefluent.component.SubtleButton
import io.github.composefluent.component.Text
import io.github.composefluent.component.rememberNavigationState
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.Add
import io.github.composefluent.icons.regular.ArrowSync
import io.github.composefluent.icons.regular.CalendarLtr
import io.github.composefluent.icons.regular.CalendarMonth
import io.github.composefluent.icons.regular.ChevronLeft
import io.github.composefluent.icons.regular.ChevronRight
import io.github.composefluent.icons.regular.Dismiss
import io.github.composefluent.icons.regular.DocumentTable
import io.github.composefluent.icons.regular.Home
import io.github.composefluent.icons.regular.List
import io.github.composefluent.icons.regular.People
import io.github.composefluent.icons.regular.Settings
import io.github.composefluent.icons.regular.WeatherSunny
import kotlinx.coroutines.launch
import java.awt.Desktop
import java.awt.Taskbar
import java.nio.file.Path
import javax.imageio.ImageIO
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class FluentNavDestination {
    DASHBOARD,
    MATRIX,
    ABSENCES,
    EMPLOYEES,
    HOLIDAYS,
    REPORTS,
    AUDIT_LOG,
    SETTINGS,
}

private data class AbsenceDialogRequest(
    val existing: Absence? = null,
    val preselectedEmployeeId: Long? = null,
    val preselectedStart: String? = null,
    val preselectedEnd: String? = null,
    val preselectedType: AbsenceType? = null,
)

fun main() = application {
    // Set macOS Dock / OS Taskbar icon from bundled PNG
    remember {
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                val stream = object {}.javaClass.getResourceAsStream("/icons/app-icon.png")
                if (stream != null) {
                    Taskbar.getTaskbar().iconImage = ImageIO.read(stream)
                }
            }
        } catch (_: Exception) {
        }
        Unit
    }
    val dbManager = remember { DatabaseManager() }
    val repository = remember { LeaveLedgerRepository(dbManager) }
    val stateHolder = remember { AppStateHolder(dbManager, repository) }
    val state by stateHolder.state.collectAsState()
    val scope = rememberCoroutineScope()

    val windowState = rememberWindowState(size = DpSize(1380.dp, 880.dp))
    val isMac = remember { System.getProperty("os.name").orEmpty().lowercase().contains("mac") }

    var activeDest by remember { mutableStateOf(FluentNavDestination.DASHBOARD) }
    var jumpToTodayTick by remember { mutableIntStateOf(0) }
    var monthStepSignal by remember { mutableStateOf(0 to 0) }
    var focusSearchTick by remember { mutableIntStateOf(0) }

    var absenceDialog by remember { mutableStateOf<AbsenceDialogRequest?>(null) }
    var employeeDialog by remember { mutableStateOf<Pair<Boolean, Employee?>>(false to null) }
    var entitlementDialog by remember { mutableStateOf<Pair<Employee, Entitlement?>?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAddHolidayDialog by remember { mutableStateOf(false) }
    var showAddBlackoutDialog by remember { mutableStateOf(false) }
    var showCompanyClosureDialog by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var sickInVacationTarget by remember { mutableStateOf<Absence?>(null) }
    var scheduleChangeEmployee by remember { mutableStateOf<Employee?>(null) }

    var pendingRestorePath by remember { mutableStateOf<Path?>(null) }
    var pendingArchiveEmployee by remember { mutableStateOf<Employee?>(null) }
    var pendingCancelAbsence by remember { mutableStateOf<Absence?>(null) }
    var pendingCarryoverYear by remember { mutableStateOf<Int?>(null) }

    fun triggerBackup() {
        val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
        val target = pickFileNative("Feria Datenbank sichern", save = true, defaultFileName = "feria-backup-$ts.db", extensionFilter = ".db")
        if (target != null) {
            stateHolder.backupDatabase(target)
        }
    }

    Window(
        onCloseRequest = {
            stateHolder.shutdown()
            exitApplication()
        },
        title = "Feria — ${state.settings.companyName}",
        icon = LeaveLedgerAppIconPainter,
        state = windowState,
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown) {
                val primaryMod = if (isMac) event.isMetaPressed else event.isCtrlPressed
                when {
                    event.key == Key.F1 -> {
                        showShortcutsDialog = !showShortcutsDialog
                        true
                    }
                    event.key == Key.F5 -> {
                        stateHolder.refresh("Aktualisiert")
                        true
                    }
                    event.isAltPressed && event.key == Key.DirectionLeft && activeDest == FluentNavDestination.MATRIX -> {
                        monthStepSignal = (monthStepSignal.first + 1) to -1
                        true
                    }
                    event.isAltPressed && event.key == Key.DirectionRight && activeDest == FluentNavDestination.MATRIX -> {
                        monthStepSignal = (monthStepSignal.first + 1) to 1
                        true
                    }
                    primaryMod -> when (event.key) {
                        Key.One -> { activeDest = FluentNavDestination.DASHBOARD; true }
                        Key.Two -> { activeDest = FluentNavDestination.MATRIX; true }
                        Key.Three -> { activeDest = FluentNavDestination.ABSENCES; true }
                        Key.Four -> { activeDest = FluentNavDestination.EMPLOYEES; true }
                        Key.Five -> { activeDest = FluentNavDestination.HOLIDAYS; true }
                        Key.Six -> { activeDest = FluentNavDestination.REPORTS; true }
                        Key.Comma -> { activeDest = FluentNavDestination.SETTINGS; true }
                        Key.N -> {
                            if (activeDest == FluentNavDestination.EMPLOYEES) {
                                employeeDialog = true to null
                            } else {
                                absenceDialog = AbsenceDialogRequest(preselectedEmployeeId = state.selectedEmployeeId)
                            }
                            true
                        }
                        Key.F, Key.K -> {
                            if (activeDest !in setOf(FluentNavDestination.MATRIX, FluentNavDestination.ABSENCES, FluentNavDestination.EMPLOYEES)) {
                                activeDest = FluentNavDestination.MATRIX
                            }
                            focusSearchTick++
                            true
                        }
                        Key.T -> {
                            stateHolder.setActiveYear(LocalDate.now().year)
                            activeDest = FluentNavDestination.MATRIX
                            jumpToTodayTick++
                            true
                        }
                        Key.S -> {
                            triggerBackup()
                            true
                        }
                        Key.R -> {
                            stateHolder.refresh("Aktualisiert")
                            true
                        }
                        else -> false
                    }
                    else -> false
                }
            } else {
                false
            }
        },
    ) {
        LeaveLedgerTheme(
            themeMode = state.themeMode,
            customTypeColors = state.settings.customTypeColors,
        ) {
            CompositionLocalProvider(LocalStrings provides stringsFor(state.language)) {
                val s = LocalStrings.current
                val colors = LocalLeaveLedgerColors.current
                val navState = rememberNavigationState(initialExpanded = true)

                val pageTitle = when (activeDest) {
                    FluentNavDestination.DASHBOARD -> s.viewDashboard
                    FluentNavDestination.MATRIX -> s.viewMatrix
                    FluentNavDestination.ABSENCES -> s.viewAbsences
                    FluentNavDestination.EMPLOYEES -> s.viewEmployees
                    FluentNavDestination.HOLIDAYS -> s.viewHolidays
                    FluentNavDestination.REPORTS -> s.tabReports
                    FluentNavDestination.AUDIT_LOG -> if (state.language == com.leaveledger.ui.i18n.AppLanguage.DE) "Protokoll" else "Audit Log"
                    FluentNavDestination.SETTINGS -> s.viewSettings
                }

                Mica(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Fluent 2 NavigationView (Left Sidebar + Content Frame)
                        NavigationView(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            state = navState,
                            displayMode = NavigationDisplayMode.Left,
                            menuItems = {
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.DASHBOARD,
                                        onClick = { activeDest = FluentNavDestination.DASHBOARD },
                                        icon = { Icon(Icons.Regular.Home, contentDescription = s.viewDashboard) },
                                        text = { Text(s.viewDashboard) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.MATRIX,
                                        onClick = { activeDest = FluentNavDestination.MATRIX },
                                        icon = { Icon(Icons.Regular.CalendarMonth, contentDescription = s.viewMatrix) },
                                        text = { Text(s.viewMatrix) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.ABSENCES,
                                        onClick = { activeDest = FluentNavDestination.ABSENCES },
                                        icon = { Icon(Icons.Regular.List, contentDescription = s.viewAbsences) },
                                        text = { Text(s.viewAbsences) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.EMPLOYEES,
                                        onClick = { activeDest = FluentNavDestination.EMPLOYEES },
                                        icon = { Icon(Icons.Regular.People, contentDescription = s.viewEmployees) },
                                        text = { Text(s.viewEmployees) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.HOLIDAYS,
                                        onClick = { activeDest = FluentNavDestination.HOLIDAYS },
                                        icon = { Icon(Icons.Regular.WeatherSunny, contentDescription = s.viewHolidays) },
                                        text = { Text(s.viewHolidays) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.REPORTS,
                                        onClick = { activeDest = FluentNavDestination.REPORTS },
                                        icon = { Icon(Icons.Regular.DocumentTable, contentDescription = s.tabReports) },
                                        text = { Text(s.tabReports) },
                                    )
                                }
                            },
                            footerItems = {
                                item {
                                    val auditLabel = if (state.language == com.leaveledger.ui.i18n.AppLanguage.DE) "Protokoll" else "Audit Log"
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.AUDIT_LOG,
                                        onClick = { activeDest = FluentNavDestination.AUDIT_LOG },
                                        icon = { Icon(Icons.Regular.List, contentDescription = auditLabel) },
                                        text = { Text(auditLabel) },
                                    )
                                }
                                item {
                                    MenuItem(
                                        selected = activeDest == FluentNavDestination.SETTINGS,
                                        onClick = { activeDest = FluentNavDestination.SETTINGS },
                                        icon = { Icon(Icons.Regular.Settings, contentDescription = s.viewSettings) },
                                        text = { Text(s.viewSettings) },
                                    )
                                }
                            },
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Fluent 2 Page Command Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = pageTitle,
                                        style = FluentTheme.typography.title,
                                        modifier = Modifier.weight(1f),
                                    )

                                    // Year stepper (relevant for all data views except Settings)
                                    if (activeDest != FluentNavDestination.SETTINGS) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(colors.surfaceElevated)
                                                .border(1.dp, colors.border, RoundedCornerShape(4.dp)),
                                        ) {
                                            SubtleButton(
                                                onClick = { stateHolder.setActiveYear(state.activeYear - 1) },
                                                iconOnly = true,
                                            ) {
                                                Icon(Icons.Regular.ChevronLeft, contentDescription = "Prev year", modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = state.activeYear.toString(),
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp),
                                            )
                                            SubtleButton(
                                                onClick = { stateHolder.setActiveYear(state.activeYear + 1) },
                                                iconOnly = true,
                                            ) {
                                                Icon(Icons.Regular.ChevronRight, contentDescription = "Next year", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }

                                    // Today jump only on Matrix
                                    if (activeDest == FluentNavDestination.MATRIX) {
                                        Button(onClick = {
                                            stateHolder.setActiveYear(LocalDate.now().year)
                                            jumpToTodayTick++
                                        }) {
                                            Icon(Icons.Regular.CalendarLtr, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text(s.today)
                                        }
                                    }

                                    if (activeDest != FluentNavDestination.SETTINGS) {
                                        Button(
                                            onClick = { stateHolder.refresh("Aktualisiert") },
                                            iconOnly = true,
                                        ) {
                                            Icon(Icons.Regular.ArrowSync, contentDescription = s.refresh, modifier = Modifier.size(15.dp))
                                        }
                                    }

                                    // Exactly ONE contextual primary CTA in the exact same top-right spot on every page
                                    when (activeDest) {
                                        FluentNavDestination.DASHBOARD,
                                        FluentNavDestination.MATRIX,
                                        FluentNavDestination.ABSENCES,
                                        -> {
                                            AccentButton(onClick = {
                                                absenceDialog = AbsenceDialogRequest(preselectedEmployeeId = state.selectedEmployeeId)
                                            }) {
                                                Icon(Icons.Regular.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Text(s.newAbsence)
                                            }
                                        }

                                        FluentNavDestination.EMPLOYEES -> {
                                            AccentButton(onClick = { employeeDialog = true to null }) {
                                                Icon(Icons.Regular.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Text(s.addEmployee)
                                            }
                                        }

                                        FluentNavDestination.HOLIDAYS -> {
                                            AccentButton(onClick = { showAddHolidayDialog = true }) {
                                                Icon(Icons.Regular.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Text(s.addHoliday)
                                            }
                                        }

                                        FluentNavDestination.REPORTS -> {
                                            AccentButton(onClick = { showImportDialog = true }) {
                                                Text(s.importExcel)
                                            }
                                        }

                                        else -> Unit
                                    }
                                }

                                HorizontalDivider()

                                if (state.errorMessage != null) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                                        InfoBar(
                                            title = { Text(s.errorPrefix) },
                                            message = { Text(state.errorMessage!!) },
                                            severity = InfoBarSeverity.Critical,
                                            closeAction = {
                                                SubtleButton(
                                                    onClick = { stateHolder.clearStatusMessage() },
                                                    iconOnly = true,
                                                ) {
                                                    Icon(Icons.Regular.Dismiss, contentDescription = s.close, modifier = Modifier.size(14.dp))
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activeDest) {
                                        FluentNavDestination.DASHBOARD -> DashboardScreen(
                                            state = state,
                                            onEditAbsence = { abs -> absenceDialog = AbsenceDialogRequest(existing = abs) },
                                            onApproveAbsence = { id -> stateHolder.updateAbsenceStatus(listOf(id), AbsenceStatus.APPROVED) },
                                            onRejectAbsence = { id -> stateHolder.updateAbsenceStatus(listOf(id), AbsenceStatus.REJECTED) },
                                            onOpenEmployee = { empId ->
                                                stateHolder.selectEmployee(empId)
                                                activeDest = FluentNavDestination.EMPLOYEES
                                            },
                                            onQuickSetup = { company, germanState ->
                                                stateHolder.saveSettings(
                                                    state.settings.copy(
                                                        companyName = company,
                                                        defaultHolidayRegion = germanState.code,
                                                    ),
                                                )
                                                val hols = HolidayPresets.forGermanState(germanState, state.activeYear, includeHalfDayEves = true)
                                                stateHolder.saveHolidays(hols, "$company gespeichert · ${hols.size} Feiertage (${germanState.code}) geladen")
                                            },
                                            onAddFirstEmployee = { employeeDialog = true to null },
                                            onImportExcel = { showImportDialog = true },
                                        )

                                        FluentNavDestination.MATRIX -> MatrixScreen(
                                            state = state,
                                            jumpToTodayTick = jumpToTodayTick,
                                            monthStepSignal = monthStepSignal,
                                            focusSearchTick = focusSearchTick,
                                            onSearchChange = { stateHolder.setSearchQuery(it) },
                                            onShowArchivedChange = { stateHolder.setShowArchived(it) },
                                            onCellCreateRange = { empId, start, end, absType ->
                                                absenceDialog = AbsenceDialogRequest(
                                                    preselectedEmployeeId = empId,
                                                    preselectedStart = start,
                                                    preselectedEnd = end,
                                                    preselectedType = absType,
                                                )
                                            },
                                            onCellEditAbsence = { abs -> absenceDialog = AbsenceDialogRequest(existing = abs) },
                                            onQuickStatusChange = { id, status -> stateHolder.updateAbsenceStatus(listOf(id), status) },
                                            onDeleteAbsence = { id -> stateHolder.deleteAbsence(id) },
                                        )

                                        FluentNavDestination.ABSENCES -> AbsencesScreen(
                                            state = state,
                                            focusSearchTick = focusSearchTick,
                                            onSearchChange = { stateHolder.setSearchQuery(it) },
                                            onNewAbsence = { absenceDialog = AbsenceDialogRequest(preselectedEmployeeId = state.selectedEmployeeId) },
                                            onEditAbsence = { abs -> absenceDialog = AbsenceDialogRequest(existing = abs) },
                                            onBulkStatusChange = { ids, st -> stateHolder.updateAbsenceStatus(ids, st) },
                                            onRequestCancelAbsence = { abs -> pendingCancelAbsence = abs },
                                        )

                                        FluentNavDestination.EMPLOYEES -> EmployeesScreen(
                                            state = state,
                                            focusSearchTick = focusSearchTick,
                                            onSelectEmployee = { stateHolder.selectEmployee(it) },
                                            onSearchChange = { stateHolder.setSearchQuery(it) },
                                            onSelectDepartment = { stateHolder.setDepartmentFilter(it) },
                                            onShowArchivedChange = { stateHolder.setShowArchived(it) },
                                            onAddEmployee = { employeeDialog = true to null },
                                            onEditEmployee = { emp -> employeeDialog = true to emp },
                                            onToggleArchive = { emp ->
                                                if (emp.isActive) pendingArchiveEmployee = emp
                                                else stateHolder.setEmployeeActive(emp, true)
                                            },
                                            onEditEntitlement = { emp, ent -> entitlementDialog = emp to ent },
                                            onOpenScheduleChange = { emp -> scheduleChangeEmployee = emp },
                                            onExportBUrlGNoticePdf = { emp ->
                                                val bal = state.balancesByEmployeeId[emp.id] ?: return@EmployeesScreen
                                                val safeName = emp.fullName.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                val target = pickFileNative(
                                                    "§ 7 BUrlG Hinweisbrief speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-Resturlaub-Hinweis-${safeName}-${state.activeYear}.pdf",
                                                    extensionFilter = ".pdf",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            PdfStatementExporter.exportBUrlGNoticePdf(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employee = emp,
                                                                balance = bal,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(target.toFile())
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onAddAbsenceForEmployee = { emp ->
                                                absenceDialog = AbsenceDialogRequest(preselectedEmployeeId = emp.id)
                                            },
                                            onEditAbsence = { abs -> absenceDialog = AbsenceDialogRequest(existing = abs) },
                                        )

                                        FluentNavDestination.HOLIDAYS -> HolidaysScreen(
                                            state = state,
                                            onSaveHolidays = { list, msg -> stateHolder.saveHolidays(list, msg) },
                                            onDeleteHoliday = { id -> stateHolder.deleteHoliday(id) },
                                            onAddBlackoutPeriod = { showAddBlackoutDialog = true },
                                            onDeleteBlackoutPeriod = { id -> stateHolder.deleteBlackoutPeriod(id) },
                                        )

                                        FluentNavDestination.REPORTS -> ReportsDataScreen(
                                            state = state,
                                            onImportExcel = { showImportDialog = true },
                                            onExportMonthlyXlsx = { month ->
                                                val target = pickFileNative(
                                                    s.exportMonthlyXlsx,
                                                    save = true,
                                                    defaultFileName = "Feria-Monat-${state.activeYear}-${month.toString().padStart(2, '0')}.xlsx",
                                                    extensionFilter = ".xlsx",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            ExcelService.exportMonthlyReport(
                                                                target = target,
                                                                year = state.activeYear,
                                                                month = month,
                                                                employees = state.employees,
                                                                absences = state.absences,
                                                                holidays = state.holidays,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportDatevCsv = { month ->
                                                val target = pickFileNative(
                                                    "DATEV Fehlzeiten-CSV speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-DATEV-${state.activeYear}-${month.toString().padStart(2, '0')}.csv",
                                                    extensionFilter = ".csv",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            DatevAndIcsExporter.exportDatevMonthlyCsv(
                                                                target = target,
                                                                year = state.activeYear,
                                                                month = month,
                                                                employees = state.employees,
                                                                absences = state.absences,
                                                                holidays = state.holidays,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportAnnualXlsx = {
                                                val target = pickFileNative(
                                                    s.exportAnnualXlsx,
                                                    save = true,
                                                    defaultFileName = "Feria-Jahresuebersicht-${state.activeYear}.xlsx",
                                                    extensionFilter = ".xlsx",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            ExcelService.exportAnnualSummary(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employees = state.employees,
                                                                balances = state.balancesByEmployeeId,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportAccrualXlsx = {
                                                val target = pickFileNative(
                                                    "Urlaubsrückstellungen speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-Urlaubsrueckstellungen-${state.activeYear}.xlsx",
                                                    extensionFilter = ".xlsx",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            ExcelService.exportVacationAccrualReport(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employees = state.employees,
                                                                balances = state.balancesByEmployeeId,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportStatementXlsx = { emp ->
                                                val bal = state.balancesByEmployeeId[emp.id] ?: return@ReportsDataScreen
                                                val safeName = emp.fullName.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                val target = pickFileNative(
                                                    s.exportStatementXlsx,
                                                    save = true,
                                                    defaultFileName = "Feria-Nachweis-${safeName}-${state.activeYear}.xlsx",
                                                    extensionFilter = ".xlsx",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            ExcelService.exportEmployeeStatement(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employee = emp,
                                                                balance = bal,
                                                                absences = state.absences,
                                                                holidays = state.holidays,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportStatementPdf = { emp ->
                                                val bal = state.balancesByEmployeeId[emp.id] ?: return@ReportsDataScreen
                                                val safeName = emp.fullName.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                val target = pickFileNative(
                                                    "PDF-Mitarbeiternachweis speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-Nachweis-${safeName}-${state.activeYear}.pdf",
                                                    extensionFilter = ".pdf",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            PdfStatementExporter.exportEmployeeStatementPdf(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employee = emp,
                                                                balance = bal,
                                                                absences = state.absences,
                                                                holidays = state.holidays,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                            if (Desktop.isDesktopSupported()) {
                                                                Desktop.getDesktop().open(target.toFile())
                                                            }
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportBUrlGNoticePdf = { emp ->
                                                val bal = state.balancesByEmployeeId[emp.id] ?: return@ReportsDataScreen
                                                val safeName = emp.fullName.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                val target = pickFileNative(
                                                    "§ 7 BUrlG Hinweisbrief speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-Resturlaub-Hinweis-${safeName}-${state.activeYear}.pdf",
                                                    extensionFilter = ".pdf",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            PdfStatementExporter.exportBUrlGNoticePdf(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employee = emp,
                                                                balance = bal,
                                                                companyName = state.settings.companyName,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(target.toFile())
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportIcsCalendar = { emp ->
                                                val suffix = emp?.fullName?.replace(Regex("[^A-Za-z0-9_-]"), "_") ?: "Team"
                                                val target = pickFileNative(
                                                    "iCalendar (.ics) speichern",
                                                    save = true,
                                                    defaultFileName = "Feria-Kalender-${suffix}-${state.activeYear}.ics",
                                                    extensionFilter = ".ics",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            DatevAndIcsExporter.exportIcsCalendar(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employees = state.employees,
                                                                absences = state.absences,
                                                                companyName = state.settings.companyName,
                                                                onlyEmployeeId = emp?.id,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onExportCsv = {
                                                val target = pickFileNative(
                                                    s.exportCsv,
                                                    save = true,
                                                    defaultFileName = "Feria-Abwesenheiten-${state.activeYear}.csv",
                                                    extensionFilter = ".csv",
                                                )
                                                if (target != null) {
                                                    scope.launch {
                                                        try {
                                                            ExcelService.exportAbsencesCsv(
                                                                target = target,
                                                                year = state.activeYear,
                                                                employees = state.employees,
                                                                absences = state.absences,
                                                                holidays = state.holidays,
                                                            )
                                                            stateHolder.setStatusMessage("${s.exportSuccess} ${target.fileName}")
                                                        } catch (e: Exception) {
                                                            stateHolder.setErrorMessage(e.message ?: e.toString())
                                                        }
                                                    }
                                                }
                                            },
                                            onBackupDb = { triggerBackup() },
                                            onRestoreDb = {
                                                val chosen = pickFileNative(s.restoreDatabase, save = false, extensionFilter = ".db")
                                                if (chosen != null) pendingRestorePath = chosen
                                            },
                                            onOpenDbFolder = {
                                                try {
                                                    val folder = state.dbPath.parent?.toFile()
                                                    if (folder != null && Desktop.isDesktopSupported()) {
                                                        Desktop.getDesktop().open(folder)
                                                    }
                                                } catch (e: Exception) {
                                                    stateHolder.setErrorMessage(e.message ?: e.toString())
                                                }
                                            },
                                            onRequestYearEndCarryover = { pendingCarryoverYear = state.activeYear },
                                            onOpenCompanyClosure = { showCompanyClosureDialog = true },
                                        )

                                        FluentNavDestination.AUDIT_LOG -> AuditLogScreen(state = state)

                                        FluentNavDestination.SETTINGS -> SettingsScreen(
                                            state = state,
                                            onSaveSettings = { stateHolder.saveSettings(it) },
                                            onLoadStateHolidays = { germanState ->
                                                val list = HolidayPresets.forGermanState(germanState, state.activeYear, includeHalfDayEves = true)
                                                stateHolder.saveHolidays(list, "${germanState.code} (${state.activeYear}): ${list.size} Feiertage geladen")
                                            },
                                            onSwitchDatabase = {
                                                val chosen = pickFileNative(s.switchDatabase, save = false, extensionFilter = ".db")
                                                if (chosen != null) stateHolder.switchDatabase(chosen)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Persistent bottom status bar
                        StatusBar(
                            dbDisplayPath = state.dbPath.fileName.toString(),
                            activeYear = state.activeYear,
                            activeEmployeeCount = state.activeEmployeeCount,
                            lastBackupTimestamp = state.settings.lastBackupTimestamp,
                            warningCount = state.alerts.size + if (state.isCloudDbPath) 1 else 0,
                            statusMessage = state.statusMessage,
                            onClickWarnings = { activeDest = FluentNavDestination.DASHBOARD },
                        )
                    }
                }

                // --- Modals ---
                if (employeeDialog.first) {
                    EmployeeEditorDialog(
                        initial = employeeDialog.second,
                        defaultRegion = state.settings.defaultHolidayRegion,
                        defaultWorkDaysMask = state.settings.defaultWorkDaysMask,
                        onSave = { stateHolder.saveEmployee(it) },
                        onDismiss = { employeeDialog = false to null },
                    )
                }

                entitlementDialog?.let { (emp, ent) ->
                    EntitlementEditorDialog(
                        employee = emp,
                        year = state.activeYear,
                        initial = ent,
                        defaultBaseDaysTenths = state.settings.defaultBaseDaysTenths,
                        defaultExpiryMonthDay = state.settings.defaultCarryoverExpiryMonthDay,
                        onSave = { stateHolder.saveEntitlement(it) },
                        onDismiss = { entitlementDialog = null },
                    )
                }

                absenceDialog?.let { req ->
                    AbsenceEditorDialog(
                        initial = req.existing,
                        preselectedEmployeeId = req.preselectedEmployeeId,
                        preselectedStartDate = req.preselectedStart,
                        preselectedEndDate = req.preselectedEnd,
                        preselectedType = req.preselectedType,
                        employees = state.employees,
                        existingAbsences = state.absences,
                        holidays = state.holidays,
                        blackoutPeriods = state.blackoutPeriods,
                        settings = state.settings,
                        onSave = { stateHolder.saveAbsence(it) },
                        onSaveRecurring = { base, interval, count -> stateHolder.saveRecurringAbsences(base, interval, count) },
                        onRecordSickInVacation = { vac -> sickInVacationTarget = vac },
                        onDelete = { id -> stateHolder.deleteAbsence(id) },
                        onDismiss = { absenceDialog = null },
                    )
                }

                if (showImportDialog) {
                    ExcelImportDialog(
                        activeYear = state.activeYear,
                        employees = state.employees,
                        settings = state.settings,
                        savedPresets = state.importPresets,
                        onSavePreset = { name, data -> stateHolder.saveImportPreset(name, data) },
                        onDeletePreset = { name -> stateHolder.deleteImportPreset(name) },
                        onCommitEmployees = { rows -> repository.importEmployeesAndEntitlements(rows) },
                        onCommitAbsences = { rows -> repository.importAbsences(rows) },
                        onCompleted = { msg -> stateHolder.refresh(msg) },
                        onDismiss = { showImportDialog = false },
                    )
                }

                if (showAddHolidayDialog) {
                    AddHolidayDialog(
                        activeYear = state.activeYear,
                        defaultRegion = state.settings.defaultHolidayRegion,
                        onSave = { h -> stateHolder.saveHolidays(listOf(h), "${h.name} (${h.regionCode}) hinzugefügt") },
                        onDismiss = { showAddHolidayDialog = false },
                    )
                }

                if (showAddBlackoutDialog) {
                    AddBlackoutPeriodDialog(
                        departments = state.departments,
                        activeYear = state.activeYear,
                        onSave = { bp -> stateHolder.addBlackoutPeriod(bp) },
                        onDismiss = { showAddBlackoutDialog = false },
                    )
                }

                sickInVacationTarget?.let { vac ->
                    SickDuringVacationDialog(
                        vacation = vac,
                        onConfirm = { sStart, sEnd, note -> stateHolder.recordSickDuringVacation(vac, sStart, sEnd, note) },
                        onDismiss = { sickInVacationTarget = null },
                    )
                }

                scheduleChangeEmployee?.let { emp ->
                    ScheduleChangeDialog(
                        employee = emp,
                        year = state.activeYear,
                        defaultFullTimeBaseTenths = state.settings.defaultBaseDaysTenths,
                        onApplyNewBaseTenths = { newBase, note ->
                            val existing = state.entitlements.firstOrNull { it.employeeId == emp.id && it.year == state.activeYear }
                            stateHolder.saveEntitlement(
                                Entitlement(
                                    id = existing?.id ?: 0L,
                                    employeeId = emp.id,
                                    year = state.activeYear,
                                    baseDaysTenths = newBase,
                                    carryoverDaysTenths = existing?.carryoverDaysTenths ?: 0,
                                    carryoverExpiresOn = existing?.carryoverExpiresOn,
                                    adjustmentDaysTenths = existing?.adjustmentDaysTenths ?: 0,
                                    notes = note,
                                ),
                            )
                        },
                        onDismiss = { scheduleChangeEmployee = null },
                    )
                }

                if (showCompanyClosureDialog) {
                    CompanyClosureDialog(
                        departments = state.departments,
                        activeYear = state.activeYear,
                        onApply = { start, end, dept, type, status, notes ->
                            stateHolder.addCompanyClosure(start, end, dept, type, status, notes)
                        },
                        onDismiss = { showCompanyClosureDialog = false },
                    )
                }

                if (showShortcutsDialog) {
                    ShortcutsDialog(
                        isMac = isMac,
                        onDismiss = { showShortcutsDialog = false },
                    )
                }

                pendingRestorePath?.let { path ->
                    ConfirmDialog(
                        title = s.confirmRestoreTitle,
                        message = "${s.confirmRestoreMessage}\n\nDatei: ${path.fileName}",
                        confirmLabel = s.confirm,
                        onConfirm = { stateHolder.restoreDatabase(path) },
                        onDismiss = { pendingRestorePath = null },
                    )
                }

                pendingArchiveEmployee?.let { emp ->
                    ConfirmDialog(
                        title = s.confirmArchiveTitle,
                        message = "${emp.fullName}: ${s.confirmArchiveMessage}",
                        confirmLabel = s.archiveEmployee,
                        onConfirm = { stateHolder.setEmployeeActive(emp, false) },
                        onDismiss = { pendingArchiveEmployee = null },
                    )
                }

                pendingCancelAbsence?.let { abs ->
                    ConfirmDialog(
                        title = s.confirmCancelAbsenceTitle,
                        message = "${abs.startDate} → ${abs.endDate}: ${s.confirmCancelAbsenceMessage}",
                        confirmLabel = s.cancelAbsence,
                        onConfirm = { stateHolder.updateAbsenceStatus(listOf(abs.id), AbsenceStatus.CANCELLED) },
                        onDismiss = { pendingCancelAbsence = null },
                    )
                }

                pendingCarryoverYear?.let { fromYear ->
                    ConfirmDialog(
                        title = "Jahreswechsel $fromYear → ${fromYear + 1}",
                        message = "Verbleibenden Resturlaub aller aktiven Mitarbeitenden aus $fromYear als Übertrag in das Jahr ${fromYear + 1} übernehmen?",
                        confirmLabel = s.confirm,
                        onConfirm = { stateHolder.runYearEndCarryover(fromYear) },
                        onDismiss = { pendingCarryoverYear = null },
                    )
                }
            }
        }
    }
}
