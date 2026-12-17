package com.leaveledger.ui.state

import com.leaveledger.data.DatabaseManager
import com.leaveledger.data.DemoDataSeeder
import com.leaveledger.data.LeaveLedgerRepository
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.BalanceEngine
import com.leaveledger.domain.ConflictDetector
import com.leaveledger.domain.DepartmentOverlapWarning
import com.leaveledger.domain.Employee
import com.leaveledger.domain.EmployeeYearBalance
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.Holiday
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Path
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class DashboardAlert(
    val severity: String, // "WARNING" or "INFO"
    val title: String,
    val detail: String,
    val employeeId: Long? = null,
)

data class AppUiState(
    val isLoading: Boolean = true,
    val dbPath: Path = DatabaseManager.defaultDatabasePath(),
    val isCloudDbPath: Boolean = false,
    val activeYear: Int = LocalDate.now().year,
    val employees: List<Employee> = emptyList(),
    val entitlements: List<Entitlement> = emptyList(),
    val absences: List<Absence> = emptyList(),
    val holidays: List<Holiday> = emptyList(),
    val blackoutPeriods: List<com.leaveledger.domain.BlackoutPeriod> = emptyList(),
    val auditEntries: List<com.leaveledger.domain.AuditEntry> = emptyList(),
    val importPresets: Map<String, String> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val balancesByEmployeeId: Map<Long, EmployeeYearBalance> = emptyMap(),
    val departmentStats: List<BalanceEngine.DepartmentSummaryStats> = emptyList(),
    val alerts: List<DashboardAlert> = emptyList(),
    val selectedEmployeeId: Long? = null,
    val selectedDepartment: String? = null,
    val searchQuery: String = "",
    val showArchived: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val activeEmployeeCount: Int get() = employees.count { it.isActive }
    val departments: List<String>
        get() = employees.mapNotNull { it.department.takeIf(String::isNotBlank) }.distinct().sorted()
    val themeMode: ThemeMode get() = ThemeMode.fromCode(settings.themeMode)
    val language: AppLanguage get() = AppLanguage.fromCode(settings.language.takeIf(String::isNotBlank))
    val selectedEmployee: Employee? get() = employees.firstOrNull { it.id == selectedEmployeeId }
}

class AppStateHolder(
    val dbManager: DatabaseManager,
    val repository: LeaveLedgerRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(
        AppUiState(
            dbPath = dbManager.dbPath,
            isCloudDbPath = DatabaseManager.isCloudSyncedPath(dbManager.dbPath),
        ),
    )
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh(message: String? = null) {
        scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                withContext(Dispatchers.IO) { dbManager.open() }
                val employees = repository.getAllEmployees()
                val entitlements = repository.getAllEntitlements()
                val absences = repository.getAllAbsences()
                val holidays = repository.getAllHolidays()
                val blackoutPeriods = repository.getAllBlackoutPeriods()
                val auditEntries = repository.getRecentAuditLog(100L)
                val importPresets = repository.getImportPresets()
                val settings = repository.getSettings()
                val year = _state.value.activeYear

                val balances = computeBalances(employees, entitlements, absences, holidays, settings, year)
                val deptStats = BalanceEngine.calculateDepartmentStats(employees, balances)
                val alerts = computeAlerts(employees, balances, absences, settings, year)

                _state.update { cur ->
                    val validSelected = cur.selectedEmployeeId?.takeIf { id -> employees.any { it.id == id } }
                        ?: employees.firstOrNull { it.isActive }?.id
                    cur.copy(
                        isLoading = false,
                        dbPath = dbManager.dbPath,
                        isCloudDbPath = DatabaseManager.isCloudSyncedPath(dbManager.dbPath),
                        employees = employees,
                        entitlements = entitlements,
                        absences = absences,
                        holidays = holidays,
                        blackoutPeriods = blackoutPeriods,
                        auditEntries = auditEntries,
                        importPresets = importPresets,
                        settings = settings,
                        balancesByEmployeeId = balances,
                        departmentStats = deptStats,
                        alerts = alerts,
                        selectedEmployeeId = validSelected,
                        statusMessage = message ?: cur.statusMessage,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, errorMessage = e.message ?: e.toString()) }
            }
        }
    }

    private fun computeBalances(
        employees: List<Employee>,
        entitlements: List<Entitlement>,
        absences: List<Absence>,
        holidays: List<Holiday>,
        settings: AppSettings,
        year: Int,
    ): Map<Long, EmployeeYearBalance> {
        val entByEmp = entitlements.filter { it.year == year }.associateBy { it.employeeId }
        val today = LocalDate.now()
        return employees.associate { emp ->
            emp.id to BalanceEngine.calculateBalance(
                employee = emp,
                year = year,
                entitlement = entByEmp[emp.id],
                absences = absences,
                holidays = holidays,
                settings = settings,
                referenceDate = today,
            )
        }
    }

    private fun computeAlerts(
        employees: List<Employee>,
        balances: Map<Long, EmployeeYearBalance>,
        absences: List<Absence>,
        settings: AppSettings,
        year: Int,
    ): List<DashboardAlert> {
        val alerts = mutableListOf<DashboardAlert>()
        val activeEmployees = employees.filter { it.isActive }

        // 1. Carryover expiring, low remaining balance & § 3 BUrlG statutory minimum check
        for (emp in activeEmployees) {
            val bal = balances[emp.id] ?: continue
            if (bal.carryoverExpiringWarning) {
                alerts += DashboardAlert(
                    severity = "WARNING",
                    title = "${emp.fullName}: Resturlaub verfällt (${bal.carryoverExpiresOn})",
                    detail = "Übertrag ${bal.carryoverDaysTenths / 10.0} T. (§ 7 Abs. 3 BUrlG Hinweisobliegenheit)",
                    employeeId = emp.id,
                )
            }
            if (bal.projectedRemainingTenths <= 20) {
                alerts += DashboardAlert(
                    severity = if (bal.projectedRemainingTenths < 0) "WARNING" else "INFO",
                    title = "${emp.fullName}: Geringer Resturlaub",
                    detail = "Voraussichtlich ${bal.projectedRemainingTenths / 10.0} T. Rest in $year",
                    employeeId = emp.id,
                )
            }
            // § 3 BUrlG check (only for full-year employees who didn't join/leave mid-year)
            val isFullYearEmp = emp.hireDate <= "$year-01-01" && (emp.exitDate == null || emp.exitDate >= "$year-12-31")
            val minStatutory = BalanceEngine.statutoryMinimumVacationTenths(emp.workDaysMask)
            if (isFullYearEmp && bal.baseDaysTenths < minStatutory) {
                alerts += DashboardAlert(
                    severity = "WARNING",
                    title = "${emp.fullName}: Unter gesetzl. Mindesturlaub (§ 3 BUrlG)",
                    detail = "Anspruch ${bal.baseDaysTenths / 10.0} T. < Mindesturlaub ${minStatutory / 10.0} T.",
                    employeeId = emp.id,
                )
            }
        }

        // 1b. § 5 Abs. 1 EFZG (AU > 3 Tage) & § 3 EFZG (42-Tage-Entgeltfortzahlungsgrenze) & § 167 Abs. 2 SGB IX (BEM)
        val sickCalendarDaysByEmp = mutableMapOf<Long, Long>()
        for (abs in absences) {
            if (abs.type == com.leaveledger.domain.AbsenceType.SICK && abs.status.isActive) {
                val start = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(abs.startDate)
                val end = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(abs.endDate)
                if (start != null && end != null) {
                    val calDays = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1
                    val emp = activeEmployees.firstOrNull { it.id == abs.employeeId }
                    if (emp != null) {
                        if (abs.startDate.startsWith("$year") || abs.endDate.startsWith("$year")) {
                            sickCalendarDaysByEmp[emp.id] = (sickCalendarDaysByEmp[emp.id] ?: 0L) + calDays
                        }
                        if (!abs.certificateReceived && calDays >= 4) {
                            alerts += DashboardAlert(
                                severity = "WARNING",
                                title = "${emp.fullName}: AU-Nachweis fehlt (§ 5 EFZG)",
                                detail = "Krankheit ${abs.startDate} → ${abs.endDate} ($calDays Kalendertage ohne AU)",
                                employeeId = emp.id,
                            )
                        }
                        if (calDays >= 35) {
                            alerts += DashboardAlert(
                                severity = "WARNING",
                                title = "${emp.fullName}: 6-Wochen-Grenze Lohnfortzahlung (§ 3 EFZG)",
                                detail = "Zusammenhängend $calDays Kalendertage (${abs.startDate} → ${abs.endDate}) — Krankengeld prüfen",
                                employeeId = emp.id,
                            )
                        }
                    }
                }
            }
        }
        for ((empId, totalSickCalDays) in sickCalendarDaysByEmp) {
            if (totalSickCalDays >= 42) {
                val emp = activeEmployees.firstOrNull { it.id == empId } ?: continue
                alerts += DashboardAlert(
                    severity = "WARNING",
                    title = "${emp.fullName}: BEM-Hinweis (§ 167 Abs. 2 SGB IX)",
                    detail = "$totalSickCalDays Krankheits-Kalendertage in $year (≥ 6 Wochen) — Betriebliches Eingliederungsmanagement anbieten",
                    employeeId = emp.id,
                )
            }
        }

        // 2. Department concurrency in the next 30 days
        val today = LocalDate.now()
        val endWindow = today.plusDays(30)
        val threshold = settings.deptWarningThreshold
        if (threshold > 1) {
            val byDept = activeEmployees.filter { it.department.isNotBlank() }.groupBy { it.department }
            for ((dept, members) in byDept) {
                val memberIds = members.map { it.id }.toSet()
                val deptAbsences = absences.filter { it.status.isActive && it.employeeId in memberIds }
                val overlapDates = mutableListOf<DepartmentOverlapWarning>()
                var d = today
                while (!d.isAfter(endWindow)) {
                    val iso = d.toString()
                    val absent = deptAbsences.filter { it.startDate <= iso && it.endDate >= iso }
                        .map { it.employeeId }.distinct()
                    if (absent.size >= threshold) {
                        val names = absent.mapNotNull { id -> members.firstOrNull { it.id == id }?.fullName }
                        overlapDates += DepartmentOverlapWarning(dept, d, absent.size, names)
                    }
                    d = d.plusDays(1)
                }
                if (overlapDates.isNotEmpty()) {
                    val first = overlapDates.first()
                    alerts += DashboardAlert(
                        severity = "WARNING",
                        title = "$dept: ${first.concurrentCount} concurrent absences",
                        detail = "${first.date} (+${overlapDates.size - 1} more day(s)): ${first.employeeNames.joinToString(", ")}",
                    )
                }
            }
        }
        return alerts
    }

    fun setActiveYear(year: Int) {
        val clamped = year.coerceIn(2000, 2100)
        _state.update { cur ->
            val balances = computeBalances(cur.employees, cur.entitlements, cur.absences, cur.holidays, cur.settings, clamped)
            val deptStats = BalanceEngine.calculateDepartmentStats(cur.employees, balances)
            val alerts = computeAlerts(cur.employees, balances, cur.absences, cur.settings, clamped)
            cur.copy(activeYear = clamped, balancesByEmployeeId = balances, departmentStats = deptStats, alerts = alerts)
        }
    }

    fun selectEmployee(id: Long?) {
        _state.update { it.copy(selectedEmployeeId = id) }
    }

    fun setDepartmentFilter(dept: String?) {
        _state.update { it.copy(selectedDepartment = dept) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setShowArchived(show: Boolean) {
        _state.update { it.copy(showArchived = show) }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun setStatusMessage(msg: String) {
        _state.update { it.copy(statusMessage = msg, errorMessage = null) }
    }

    fun setErrorMessage(msg: String) {
        _state.update { it.copy(errorMessage = msg) }
    }

    fun saveEmployee(employee: Employee, onSaved: ((Long) -> Unit)? = null) {
        scope.launch {
            try {
                val cur = _state.value
                val previous = if (employee.id != 0L) cur.employees.firstOrNull { it.id == employee.id } else null
                val scheduleChanged = previous != null && (
                    previous.workDaysMask != employee.workDaysMask ||
                        !previous.holidayRegion.equals(employee.holidayRegion, ignoreCase = true)
                    )
                val affectedCount = if (scheduleChanged) {
                    cur.absences.count { it.employeeId == employee.id && it.status.isActive }
                } else {
                    0
                }

                val id = repository.saveEmployee(employee)
                if (employee.id == 0L) {
                    val suggested = BalanceEngine.suggestProRataTenths(
                        cur.settings.defaultBaseDaysTenths,
                        cur.activeYear,
                        employee.hireDate,
                        employee.exitDate,
                    )
                    repository.upsertEntitlement(
                        Entitlement(
                            employeeId = id,
                            year = cur.activeYear,
                            baseDaysTenths = suggested,
                        ),
                    )
                }
                _state.update { it.copy(selectedEmployeeId = id) }
                val notice = if (affectedCount > 0) {
                    "${employee.fullName} gespeichert — $affectedCount aktive Abwesenheit(en) automatisch neu berechnet"
                } else {
                    "${employee.fullName} gespeichert"
                }
                refresh(notice)
                onSaved?.invoke(id)
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun setEmployeeActive(employee: Employee, active: Boolean) {
        scope.launch {
            try {
                repository.setEmployeeActive(employee.id, active, employee.fullName)
                refresh(if (active) "Restored ${employee.fullName}" else "Archived ${employee.fullName}")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun saveEntitlement(entitlement: Entitlement) {
        scope.launch {
            try {
                repository.upsertEntitlement(entitlement)
                refresh("Saved entitlement for ${entitlement.year}")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun saveAbsence(absence: Absence) {
        scope.launch {
            try {
                repository.saveAbsence(absence)
                refresh("Abwesenheit gespeichert (${absence.startDate}..${absence.endDate})")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    /**
     * Creates recurring absences (e.g. weekly/bi-weekly Berufsschule for apprentices).
     */
    fun saveRecurringAbsences(base: Absence, intervalDays: Int, occurrences: Int) {
        scope.launch {
            try {
                val start = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(base.startDate) ?: return@launch
                val end = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(base.endDate) ?: return@launch
                val duration = java.time.temporal.ChronoUnit.DAYS.between(start, end)
                val existing = _state.value.absences
                val toInsert = mutableListOf<Absence>()
                var skipped = 0
                for (i in 0 until occurrences.coerceIn(1, 52)) {
                    val sDate = start.plusDays((i * intervalDays).toLong())
                    val eDate = sDate.plusDays(duration)
                    val candidate = base.copy(id = 0L, startDate = sDate.toString(), endDate = eDate.toString())
                    if (ConflictDetector.findOverlappingAbsences(candidate, existing + toInsert).isEmpty()) {
                        toInsert += candidate
                    } else {
                        skipped++
                    }
                }
                val count = if (toInsert.isNotEmpty()) repository.importAbsences(toInsert) else 0
                refresh("Wiederkehrende Termine: $count angelegt" + if (skipped > 0) ", $skipped übersprungen" else "")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    /**
     * § 9 BUrlG: Records sick leave with medical certificate (AU) during an existing vacation.
     * Splits the vacation into before/after segments so the sick days are NOT deducted from vacation balance.
     */
    fun recordSickDuringVacation(vacation: Absence, sickStartIso: String, sickEndIso: String, notes: String) {
        scope.launch {
            try {
                val vStart = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(vacation.startDate) ?: return@launch
                val vEnd = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(vacation.endDate) ?: return@launch
                val sStart = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(sickStartIso) ?: return@launch
                val sEnd = com.leaveledger.domain.WorkdayCalculator.parseIsoDateOrNull(sickEndIso) ?: return@launch
                if (sEnd.isBefore(sStart)) return@launch

                // Remove original vacation and recreate non-overlapping segments before/after sick range
                repository.deleteAbsence(vacation.id)
                if (sStart.isAfter(vStart)) {
                    repository.saveAbsence(
                        vacation.copy(
                            id = 0L,
                            endDate = sStart.minusDays(1).toString(),
                            endHalfDay = false,
                        ),
                    )
                }
                if (sEnd.isBefore(vEnd)) {
                    repository.saveAbsence(
                        vacation.copy(
                            id = 0L,
                            startDate = sEnd.plusDays(1).toString(),
                            startHalfDay = false,
                        ),
                    )
                }
                // Insert sick leave with AU = true
                repository.saveAbsence(
                    Absence(
                        employeeId = vacation.employeeId,
                        type = com.leaveledger.domain.AbsenceType.SICK,
                        status = AbsenceStatus.APPROVED,
                        startDate = sStart.toString(),
                        endDate = sEnd.toString(),
                        certificateReceived = true,
                        notes = notes.ifBlank { "Krankheit im Urlaub (§ 9 BUrlG, AU)" },
                    ),
                )
                refresh("§ 9 BUrlG: Krankheit ($sickStartIso..$sickEndIso) mit AU erfasst, Urlaubstage gutgeschrieben")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun addBlackoutPeriod(bp: com.leaveledger.domain.BlackoutPeriod) {
        scope.launch {
            try {
                repository.addBlackoutPeriod(bp)
                refresh("Urlaubssperre '${bp.name}' gespeichert")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun deleteBlackoutPeriod(id: Long) {
        scope.launch {
            try {
                repository.deleteBlackoutPeriod(id)
                refresh("Urlaubssperre gelöscht")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun updateAbsenceStatus(ids: Collection<Long>, status: AbsenceStatus) {
        scope.launch {
            try {
                repository.updateAbsenceStatus(ids, status)
                refresh("Updated ${ids.size} absence(s) -> ${status.name}")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun deleteAbsence(id: Long) {
        scope.launch {
            try {
                repository.deleteAbsence(id)
                refresh("Deleted absence #$id")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun saveHolidays(holidays: List<Holiday>, message: String? = null) {
        scope.launch {
            try {
                val cur = _state.value
                val holidayDates = holidays.map { it.date }.toSet()
                val affected = cur.absences.count { abs ->
                    abs.status.isActive && holidayDates.any { d -> d >= abs.startDate && d <= abs.endDate }
                }
                repository.saveHolidays(holidays)
                val baseMsg = message ?: "${holidays.size} Feiertag(e) gespeichert"
                val finalMsg = if (affected > 0) "$baseMsg · $affected Abwesenheit(en) neu berechnet" else baseMsg
                refresh(finalMsg)
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun deleteHoliday(id: Long) {
        scope.launch {
            try {
                val cur = _state.value
                val target = cur.holidays.firstOrNull { it.id == id }
                val affected = if (target != null) {
                    cur.absences.count { it.status.isActive && target.date >= it.startDate && target.date <= it.endDate }
                } else 0
                repository.deleteHoliday(id)
                val msg = if (affected > 0) "Feiertag gelöscht · $affected Abwesenheit(en) neu berechnet" else "Feiertag gelöscht"
                refresh(msg)
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun saveImportPreset(name: String, serialized: String) {
        scope.launch {
            try {
                repository.saveImportPreset(name, serialized)
                refresh("Vorlage '$name' gespeichert")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun deleteImportPreset(name: String) {
        scope.launch {
            try {
                repository.deleteImportPreset(name)
                refresh("Vorlage '$name' entfernt")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    /**
     * Bulk-creates a company closure / team vacation across all active employees (optionally filtered by department),
     * skipping employees who already have an overlapping active absence.
     */
    fun addCompanyClosure(
        startDate: String,
        endDate: String,
        department: String?,
        type: com.leaveledger.domain.AbsenceType,
        status: AbsenceStatus,
        notes: String,
    ) {
        scope.launch {
            try {
                val cur = _state.value
                val targets = cur.employees.filter { emp ->
                    emp.isActive && (department == null || emp.department.equals(department, ignoreCase = true))
                }
                val toInsert = mutableListOf<Absence>()
                var skipped = 0
                for (emp in targets) {
                    val candidate = Absence(
                        employeeId = emp.id,
                        type = type,
                        status = status,
                        startDate = startDate,
                        endDate = endDate,
                        notes = notes.ifBlank { "Betriebsferien" },
                    )
                    if (ConflictDetector.findOverlappingAbsences(candidate, cur.absences).isEmpty()) {
                        toInsert += candidate
                    } else {
                        skipped++
                    }
                }
                val added = if (toInsert.isNotEmpty()) repository.importAbsences(toInsert) else 0
                refresh("Betriebsferien eingetragen: $added angelegt" + if (skipped > 0) ", $skipped wegen Überschneidung übersprungen" else "")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun saveSettings(settings: AppSettings) {
        scope.launch {
            try {
                repository.saveSettings(settings)
                refresh("Settings saved")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun backupDatabase(targetPath: Path, onSuccess: (String) -> Unit = {}) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { dbManager.backupTo(targetPath) }
                val ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                repository.recordLastBackup(ts)
                refresh("Backup saved: ${targetPath.fileName}")
                onSuccess(targetPath.toAbsolutePath().toString())
            } catch (e: Exception) {
                setErrorMessage("Backup failed: ${e.message}")
            }
        }
    }

    fun restoreDatabase(backupPath: Path, onSuccess: (Path) -> Unit = {}) {
        scope.launch {
            try {
                val safety = withContext(Dispatchers.IO) { dbManager.restoreFrom(backupPath) }
                refresh("Restored from ${backupPath.fileName} (safety copy: ${safety.fileName})")
                onSuccess(safety)
            } catch (e: Exception) {
                setErrorMessage("Restore failed: ${e.message}")
            }
        }
    }

    fun switchDatabase(newPath: Path) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { dbManager.open(newPath) }
                refresh("Opened ${newPath.fileName}")
            } catch (e: Exception) {
                setErrorMessage("Failed to open DB: ${e.message}")
            }
        }
    }

    fun loadDemoData() {
        scope.launch {
            try {
                DemoDataSeeder.seed(repository, _state.value.activeYear)
                refresh("Demodaten geladen")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    /**
     * Carries over positive remaining vacation days from [fromYear] into [fromYear + 1]
     * for all active employees, preserving existing base entitlements for the target year.
     */
    fun runYearEndCarryover(fromYear: Int) {
        val targetYear = fromYear + 1
        scope.launch {
            try {
                val cur = _state.value
                val balancesFrom = computeBalances(
                    employees = cur.employees,
                    entitlements = cur.entitlements,
                    absences = cur.absences,
                    holidays = cur.holidays,
                    settings = cur.settings,
                    year = fromYear,
                )
                val existingTargetEnts = cur.entitlements.filter { it.year == targetYear }.associateBy { it.employeeId }
                val defaultExpiry = cur.settings.defaultCarryoverExpiryMonthDay.takeIf { it.isNotBlank() }?.let { "$targetYear-$it" }
                var updatedCount = 0

                for (emp in cur.employees.filter { it.isActive }) {
                    val remaining = (balancesFrom[emp.id]?.remainingTenths ?: 0).coerceAtLeast(0)
                    val existing = existingTargetEnts[emp.id]
                    val nextEnt = Entitlement(
                        id = existing?.id ?: 0L,
                        employeeId = emp.id,
                        year = targetYear,
                        baseDaysTenths = existing?.baseDaysTenths ?: cur.settings.defaultBaseDaysTenths,
                        carryoverDaysTenths = remaining,
                        carryoverExpiresOn = existing?.carryoverExpiresOn ?: defaultExpiry,
                        adjustmentDaysTenths = existing?.adjustmentDaysTenths ?: 0,
                        notes = existing?.notes?.ifBlank { "Übertrag aus $fromYear" } ?: "Übertrag aus $fromYear",
                    )
                    repository.upsertEntitlement(nextEnt)
                    updatedCount++
                }
                refresh("Jahreswechsel $fromYear → $targetYear: Übertrag für $updatedCount Mitarbeitende gespeichert")
            } catch (e: Exception) {
                setErrorMessage(e.message ?: e.toString())
            }
        }
    }

    fun validateCandidate(candidate: Absence): com.leaveledger.domain.AbsenceValidationResult? {
        val cur = _state.value
        val emp = cur.employees.firstOrNull { it.id == candidate.employeeId } ?: return null
        return ConflictDetector.validateAbsence(
            candidate = candidate,
            employee = emp,
            allEmployees = cur.employees,
            existingAbsences = cur.absences,
            holidays = cur.holidays,
            settings = cur.settings,
        )
    }

    fun shutdown() {
        val settings = _state.value.settings
        if (settings.autoBackupOnExit) {
            try {
                dbManager.runAutoBackup(settings.keepLastBackups)
            } catch (_: Exception) {
            }
        }
        dbManager.close()
        scope.cancel()
    }
}
