package com.leaveledger.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    DE("de", "Deutsch");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()) {
            "en" -> EN
            "de" -> DE
            else -> DE
        }
    }
}

fun formatTenths(tenths: Int, lang: AppLanguage): String {
    val sign = if (tenths < 0) "-" else ""
    val abs = kotlin.math.abs(tenths)
    val whole = abs / 10
    val frac = abs % 10
    val sep = if (lang == AppLanguage.DE) "," else "."
    return "$sign$whole$sep$frac"
}

interface Strings {
    val language: AppLanguage
    val appTitle: String

    // Ribbon tabs
    val tabHome: String
    val tabEmployees: String
    val tabReports: String
    val tabHolidaysData: String

    // Ribbon groups
    val groupActions: String
    val groupNavigation: String
    val groupViews: String
    val groupEmployeeOps: String
    val groupFilter: String
    val groupImport: String
    val groupExports: String
    val groupHolidays: String
    val groupDatabase: String
    val groupApp: String

    // Ribbon actions
    val newAbsence: String
    val quickSearch: String
    val today: String
    val refresh: String
    val viewDashboard: String
    val viewMatrix: String
    val viewAbsences: String
    val viewEmployees: String
    val viewHolidays: String
    val viewSettings: String

    val addEmployee: String
    val editEmployee: String
    val archiveRestore: String
    val adjustEntitlement: String
    val allDepartments: String

    val importExcel: String
    val exportMonthlyXlsx: String
    val exportAnnualXlsx: String
    val exportStatementXlsx: String
    val exportCsv: String

    val manageHolidays: String
    val backupDatabase: String
    val restoreDatabase: String
    val openDbFolder: String
    val settings: String
    val loadDemoData: String

    // Status bar
    val statusDb: String
    val statusYear: String
    val statusActiveEmployees: String
    val statusLastBackup: String
    val statusNever: String
    val statusWarnings: String
    val statusNoWarnings: String

    // Absence types
    val typeVacation: String
    val typeSick: String
    val typeCompTime: String
    val typeUnpaid: String
    val typeSpecial: String
    val typeParental: String

    // Absence statuses
    val statusPlanned: String
    val statusApproved: String
    val statusRejected: String
    val statusCancelled: String

    // Dashboard
    val outToday: String
    val nobodyOutToday: String
    val upcomingAbsences: String
    val noUpcomingAbsences: String
    val pendingApprovals: String
    val noPendingApprovals: String
    val alertsAndWarnings: String
    val noAlerts: String
    val approve: String
    val reject: String
    val daysUnit: String
    val next30Days: String

    // Matrix
    val employeeColumn: String
    val departmentColumn: String
    val remainingColumn: String
    val showArchived: String
    val allTypes: String
    val allStatuses: String
    val halfDayBadge: String
    val legend: String
    val weekend: String
    val publicHoliday: String
    val matrixHint: String

    // Employees
    val searchEmployees: String
    val profileTab: String
    val entitlementsTab: String
    val historyTab: String
    val noEmployeeSelected: String
    val employeeNumber: String
    val firstName: String
    val lastName: String
    val department: String
    val roleTitle: String
    val email: String
    val hireDate: String
    val exitDate: String
    val holidayRegion: String
    val weeklyHours: String
    val workingDays: String
    val notes: String
    val active: String
    val archived: String
    val archiveEmployee: String
    val restoreEmployee: String

    // Entitlements
    val year: String
    val baseDays: String
    val carryoverDays: String
    val carryoverExpiresOn: String
    val adjustmentDays: String
    val approvedUsed: String
    val plannedPending: String
    val remainingDays: String
    val projectedRemaining: String
    val proRataSuggest: String
    val editEntitlement: String

    // Absences
    val startDate: String
    val endDate: String
    val startHalfDay: String
    val endHalfDay: String
    val type: String
    val status: String
    val workingDaysCalculated: String
    val certificateReceived: String
    val editAbsence: String
    val deleteAbsence: String
    val cancelAbsence: String
    val bulkApprove: String
    val bulkCancel: String
    val overlapError: String
    val deptConcurrencyWarning: String
    val excludedBreakdown: String
    val crossYearSplitInfo: String

    // Holidays
    val holidayDate: String
    val holidayName: String
    val regionCode: String
    val isHalfDayHoliday: String
    val addHoliday: String
    val deleteHoliday: String
    val applyPreset: String
    val presetGermanFederal: String
    val presetBavaria: String
    val presetBadenWuerttemberg: String
    val presetBerlin: String
    val presetNrw: String
    val presetChristmasEveNewYearEve: String

    // Settings
    val companyName: String
    val defaultRegion: String
    val defaultBaseDays: String
    val defaultCarryoverExpiry: String
    val enforceCarryoverExpiry: String
    val deptWarningThreshold: String
    val themeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val languageLabel: String
    val databasePath: String
    val switchDatabase: String
    val autoBackupOnExit: String
    val keepLastBackups: String
    val cloudFolderWarning: String
    val saveSettings: String
    val settingsSaved: String

    // Common buttons & dialogs
    val save: String
    val cancel: String
    val close: String
    val delete: String
    val confirm: String
    val ok: String
    val edit: String
    val add: String
    val clear: String
    val none: String
    val dayMon: String
    val dayTue: String
    val dayWed: String
    val dayThu: String
    val dayFri: String
    val daySat: String
    val daySun: String

    // Excel import
    val excelImportTitle: String
    val chooseXlsxFile: String
    val selectSheet: String
    val importMode: String
    val importModeEmployees: String
    val importModeAbsences: String
    val mapColumns: String
    val dryRunValidate: String
    val commitImport: String
    val validRows: String
    val skippedRows: String
    val importSuccess: String
    val exportSuccess: String

    // Confirmations
    val confirmRestoreTitle: String
    val confirmRestoreMessage: String
    val confirmArchiveTitle: String
    val confirmArchiveMessage: String
    val confirmCancelAbsenceTitle: String
    val confirmCancelAbsenceMessage: String
    val backupSuccess: String
    val restoreSuccess: String
    val errorPrefix: String

    // Months short
    fun monthShort(month1to12: Int): String
    fun monthFull(month1to12: Int): String
}

object EnStrings : Strings {
    override val language = AppLanguage.EN
    override val appTitle = "Feria"

    override val tabHome = "Home"
    override val tabEmployees = "Employees"
    override val tabReports = "Reports"
    override val tabHolidaysData = "Holidays & Data"

    override val groupActions = "Actions"
    override val groupNavigation = "Navigation"
    override val groupViews = "Views"
    override val groupEmployeeOps = "Employee Management"
    override val groupFilter = "Filter"
    override val groupImport = "Migration"
    override val groupExports = "Exports"
    override val groupHolidays = "Public Holidays"
    override val groupDatabase = "Database & Backup"
    override val groupApp = "Application"

    override val newAbsence = "New Absence"
    override val quickSearch = "Search..."
    override val today = "Today"
    override val refresh = "Refresh"
    override val viewDashboard = "Dashboard"
    override val viewMatrix = "Matrix"
    override val viewAbsences = "Absences"
    override val viewEmployees = "Employees"
    override val viewHolidays = "Holidays"
    override val viewSettings = "Settings"

    override val addEmployee = "Add Employee"
    override val editEmployee = "Edit Employee"
    override val archiveRestore = "Archive / Restore"
    override val adjustEntitlement = "Adjust Entitlement"
    override val allDepartments = "All Departments"

    override val importExcel = "Import Excel (.xlsx)"
    override val exportMonthlyXlsx = "Monthly Report (.xlsx)"
    override val exportAnnualXlsx = "Annual Summary (.xlsx)"
    override val exportStatementXlsx = "Employee Statement (.xlsx)"
    override val exportCsv = "Export CSV"

    override val manageHolidays = "Manage Holidays"
    override val backupDatabase = "Backup DB"
    override val restoreDatabase = "Restore DB"
    override val openDbFolder = "Open DB Folder"
    override val settings = "Settings"
    override val loadDemoData = "Load Demo Data"

    override val statusDb = "DB"
    override val statusYear = "Year"
    override val statusActiveEmployees = "Active Employees"
    override val statusLastBackup = "Last Backup"
    override val statusNever = "Never"
    override val statusWarnings = "warnings"
    override val statusNoWarnings = "No warnings"

    override val typeVacation = "Vacation"
    override val typeSick = "Sick Leave"
    override val typeCompTime = "Comp Time"
    override val typeUnpaid = "Unpaid Leave"
    override val typeSpecial = "Special Leave"
    override val typeParental = "Parental Leave"

    override val statusPlanned = "Planned"
    override val statusApproved = "Approved"
    override val statusRejected = "Rejected"
    override val statusCancelled = "Cancelled"

    override val outToday = "Out Today"
    override val nobodyOutToday = "Everyone is in today."
    override val upcomingAbsences = "Upcoming Absences"
    override val noUpcomingAbsences = "No upcoming absences in the next 30 days."
    override val pendingApprovals = "Pending Approvals"
    override val noPendingApprovals = "No planned requests awaiting approval."
    override val alertsAndWarnings = "Alerts & Warnings"
    override val noAlerts = "All balances and staffing levels look healthy."
    override val approve = "Approve"
    override val reject = "Reject"
    override val daysUnit = "d"
    override val next30Days = "Next 30 days"

    override val employeeColumn = "Employee"
    override val departmentColumn = "Department"
    override val remainingColumn = "Rem."
    override val showArchived = "Show archived"
    override val allTypes = "All types"
    override val allStatuses = "All statuses"
    override val halfDayBadge = "½"
    override val legend = "Legend"
    override val weekend = "Weekend"
    override val publicHoliday = "Holiday"
    override val matrixHint = "Click a day to add/edit; Shift+Click a second day to select a range"

    override val searchEmployees = "Search employees..."
    override val profileTab = "Profile"
    override val entitlementsTab = "Entitlements & Ledger"
    override val historyTab = "Absence History"
    override val noEmployeeSelected = "Select an employee from the list."
    override val employeeNumber = "Employee No."
    override val firstName = "First Name"
    override val lastName = "Last Name"
    override val department = "Department"
    override val roleTitle = "Role / Title"
    override val email = "Email"
    override val hireDate = "Hire Date (YYYY-MM-DD)"
    override val exitDate = "Exit Date (optional)"
    override val holidayRegion = "Holiday Region"
    override val weeklyHours = "Weekly Hours"
    override val workingDays = "Working Days"
    override val notes = "Notes"
    override val active = "Active"
    override val archived = "Archived"
    override val archiveEmployee = "Archive"
    override val restoreEmployee = "Restore"

    override val year = "Year"
    override val baseDays = "Base Entitlement (days)"
    override val carryoverDays = "Carryover (days)"
    override val carryoverExpiresOn = "Carryover Expires On"
    override val adjustmentDays = "Adjustment (+/- days)"
    override val approvedUsed = "Approved Used"
    override val plannedPending = "Planned"
    override val remainingDays = "Remaining"
    override val projectedRemaining = "Projected Remaining"
    override val proRataSuggest = "Calculate Pro-Rata"
    override val editEntitlement = "Edit Entitlement"

    override val startDate = "Start Date (YYYY-MM-DD)"
    override val endDate = "End Date (YYYY-MM-DD)"
    override val startHalfDay = "Half-day start (PM)"
    override val endHalfDay = "Half-day end (AM)"
    override val type = "Absence Type"
    override val status = "Status"
    override val workingDaysCalculated = "Calculated Working Days"
    override val certificateReceived = "Medical certificate received (AU)"
    override val editAbsence = "Edit Absence"
    override val deleteAbsence = "Delete"
    override val cancelAbsence = "Cancel Absence"
    override val bulkApprove = "Approve Selected"
    override val bulkCancel = "Cancel Selected"
    override val overlapError = "Overlaps with an existing active absence for this employee."
    override val deptConcurrencyWarning = "Department concurrent absence threshold reached."
    override val excludedBreakdown = "Excluded"
    override val crossYearSplitInfo = "Cross-year split"

    override val holidayDate = "Date (YYYY-MM-DD)"
    override val holidayName = "Holiday Name"
    override val regionCode = "Region Code"
    override val isHalfDayHoliday = "Half-day"
    override val addHoliday = "Add Holiday"
    override val deleteHoliday = "Delete"
    override val applyPreset = "Quick-Add Preset"
    override val presetGermanFederal = "Germany (Federal)"
    override val presetBavaria = "Germany — Bavaria (DE-BY)"
    override val presetBadenWuerttemberg = "Germany — Baden-Württemberg (DE-BW)"
    override val presetBerlin = "Germany — Berlin (DE-BE)"
    override val presetNrw = "Germany — NRW (DE-NW)"
    override val presetChristmasEveNewYearEve = "Dec 24 & Dec 31 (Half-day)"

    override val companyName = "Company Name"
    override val defaultRegion = "Default Holiday Region"
    override val defaultBaseDays = "Default Annual Entitlement (days)"
    override val defaultCarryoverExpiry = "Default Carryover Expiry (MM-DD)"
    override val enforceCarryoverExpiry = "Enforce carryover expiration in balance"
    override val deptWarningThreshold = "Department overlap warning threshold"
    override val themeLabel = "Appearance"
    override val themeSystem = "Follow System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val languageLabel = "Language"
    override val databasePath = "Active Database File"
    override val switchDatabase = "Switch / Open DB..."
    override val autoBackupOnExit = "Auto-backup on exit"
    override val keepLastBackups = "Keep last N backups"
    override val cloudFolderWarning = "Warning: This database path appears to be inside a cloud-synced folder (iCloud, OneDrive, Dropbox). SQLite WAL files can corrupt if synced concurrently."
    override val saveSettings = "Save Settings"
    override val settingsSaved = "Settings saved."

    override val save = "Save"
    override val cancel = "Cancel"
    override val close = "Close"
    override val delete = "Delete"
    override val confirm = "Confirm"
    override val ok = "OK"
    override val edit = "Edit"
    override val add = "Add"
    override val clear = "Clear"
    override val none = "None"
    override val dayMon = "Mon"
    override val dayTue = "Tue"
    override val dayWed = "Wed"
    override val dayThu = "Thu"
    override val dayFri = "Fri"
    override val daySat = "Sat"
    override val daySun = "Sun"

    override val excelImportTitle = "Import from Excel (.xlsx)"
    override val chooseXlsxFile = "Choose .xlsx File..."
    override val selectSheet = "Worksheet"
    override val importMode = "Import Target"
    override val importModeEmployees = "Employees (+ Entitlements)"
    override val importModeAbsences = "Absences"
    override val mapColumns = "Column Mapping"
    override val dryRunValidate = "Validate (Dry Run)"
    override val commitImport = "Commit Import"
    override val validRows = "Valid rows"
    override val skippedRows = "Skipped / invalid rows"
    override val importSuccess = "Import completed"
    override val exportSuccess = "Exported to"

    override val confirmRestoreTitle = "Restore Database Backup"
    override val confirmRestoreMessage = "A timestamped safety backup of your current database will be created before restoring. Continue?"
    override val confirmArchiveTitle = "Archive Employee"
    override val confirmArchiveMessage = "Archiving hides this employee from default views while preserving all historical HR records. Continue?"
    override val confirmCancelAbsenceTitle = "Cancel Absence"
    override val confirmCancelAbsenceMessage = "Mark this absence as Cancelled? It will no longer deduct from the employee's balance."
    override val backupSuccess = "Backup saved to"
    override val restoreSuccess = "Database restored successfully."
    override val errorPrefix = "Error"

    private val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val fullMonths = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    override fun monthShort(month1to12: Int): String = shortMonths[(month1to12 - 1).coerceIn(0, 11)]
    override fun monthFull(month1to12: Int): String = fullMonths[(month1to12 - 1).coerceIn(0, 11)]
}

object DeStrings : Strings {
    override val language = AppLanguage.DE
    override val appTitle = "Feria"

    override val tabHome = "Start"
    override val tabEmployees = "Mitarbeitende"
    override val tabReports = "Berichte"
    override val tabHolidaysData = "Feiertage & Daten"

    override val groupActions = "Aktionen"
    override val groupNavigation = "Navigation"
    override val groupViews = "Ansichten"
    override val groupEmployeeOps = "Personalverwaltung"
    override val groupFilter = "Filter"
    override val groupImport = "Migration"
    override val groupExports = "Exporte"
    override val groupHolidays = "Feiertage"
    override val groupDatabase = "Datenbank & Sicherung"
    override val groupApp = "Anwendung"

    override val newAbsence = "Neue Abwesenheit"
    override val quickSearch = "Suchen..."
    override val today = "Heute"
    override val refresh = "Aktualisieren"
    override val viewDashboard = "Übersicht"
    override val viewMatrix = "Matrix"
    override val viewAbsences = "Abwesenheiten"
    override val viewEmployees = "Mitarbeitende"
    override val viewHolidays = "Feiertage"
    override val viewSettings = "Einstellungen"

    override val addEmployee = "Mitarbeitende(n) anlegen"
    override val editEmployee = "Bearbeiten"
    override val archiveRestore = "Archivieren / Reaktivieren"
    override val adjustEntitlement = "Urlaubsanspruch anpassen"
    override val allDepartments = "Alle Abteilungen"

    override val importExcel = "Excel importieren (.xlsx)"
    override val exportMonthlyXlsx = "Monatsübersicht (.xlsx)"
    override val exportAnnualXlsx = "Jahresübersicht (.xlsx)"
    override val exportStatementXlsx = "Mitarbeiternachweis (.xlsx)"
    override val exportCsv = "CSV exportieren"

    override val manageHolidays = "Feiertage verwalten"
    override val backupDatabase = "DB sichern"
    override val restoreDatabase = "DB wiederherstellen"
    override val openDbFolder = "DB-Ordner öffnen"
    override val settings = "Einstellungen"
    override val loadDemoData = "Demodaten laden"

    override val statusDb = "DB"
    override val statusYear = "Jahr"
    override val statusActiveEmployees = "Aktive Mitarbeitende"
    override val statusLastBackup = "Letzte Sicherung"
    override val statusNever = "Nie"
    override val statusWarnings = "Warnungen"
    override val statusNoWarnings = "Keine Warnungen"

    override val typeVacation = "Urlaub"
    override val typeSick = "Krankheit"
    override val typeCompTime = "Überstundenabbau"
    override val typeUnpaid = "Unbezahlt"
    override val typeSpecial = "Sonderurlaub"
    override val typeParental = "Elternzeit"

    override val statusPlanned = "Geplant"
    override val statusApproved = "Genehmigt"
    override val statusRejected = "Abgelehnt"
    override val statusCancelled = "Storniert"

    override val outToday = "Heute abwesend"
    override val nobodyOutToday = "Heute sind alle anwesend."
    override val upcomingAbsences = "Anstehende Abwesenheiten"
    override val noUpcomingAbsences = "Keine anstehenden Abwesenheiten in den nächsten 30 Tagen."
    override val pendingApprovals = "Offene Anträge"
    override val noPendingApprovals = "Keine geplanten Anträge zur Genehmigung."
    override val alertsAndWarnings = "Hinweise & Warnungen"
    override val noAlerts = "Alle Konten und Besetzungen sind im grünen Bereich."
    override val approve = "Genehmigen"
    override val reject = "Ablehnen"
    override val daysUnit = "T."
    override val next30Days = "Nächste 30 Tage"

    override val employeeColumn = "Mitarbeitende"
    override val departmentColumn = "Abteilung"
    override val remainingColumn = "Rest"
    override val showArchived = "Archivierte zeigen"
    override val allTypes = "Alle Arten"
    override val allStatuses = "Alle Status"
    override val halfDayBadge = "½"
    override val legend = "Legende"
    override val weekend = "Wochenende"
    override val publicHoliday = "Feiertag"
    override val matrixHint = "Tag anklicken zum Anlegen/Bearbeiten; Shift+Klick für Zeitraum"

    override val searchEmployees = "Mitarbeitende suchen..."
    override val profileTab = "Profil"
    override val entitlementsTab = "Anspruch & Konto"
    override val historyTab = "Verlauf"
    override val noEmployeeSelected = "Bitte eine Person aus der Liste auswählen."
    override val employeeNumber = "Personalnummer"
    override val firstName = "Vorname"
    override val lastName = "Nachname"
    override val department = "Abteilung"
    override val roleTitle = "Position / Rolle"
    override val email = "E-Mail"
    override val hireDate = "Eintrittsdatum (JJJJ-MM-TT)"
    override val exitDate = "Austrittsdatum (optional)"
    override val holidayRegion = "Feiertagsregion"
    override val weeklyHours = "Wochenstunden"
    override val workingDays = "Arbeitstage"
    override val notes = "Notizen"
    override val active = "Aktiv"
    override val archived = "Archiviert"
    override val archiveEmployee = "Archivieren"
    override val restoreEmployee = "Reaktivieren"

    override val year = "Jahr"
    override val baseDays = "Jahresanspruch (Tage)"
    override val carryoverDays = "Resturlaub Vorjahr (Tage)"
    override val carryoverExpiresOn = "Verfalldatum Übertrag"
    override val adjustmentDays = "Korrektur (+/- Tage)"
    override val approvedUsed = "Genehmigt verbraucht"
    override val plannedPending = "Geplant"
    override val remainingDays = "Restanspruch"
    override val projectedRemaining = "Voraussichtlicher Rest"
    override val proRataSuggest = "Anteilig berechnen"
    override val editEntitlement = "Anspruch bearbeiten"

    override val startDate = "Startdatum (JJJJ-MM-TT)"
    override val endDate = "Enddatum (JJJJ-MM-TT)"
    override val startHalfDay = "Halber Starttag (Nachm.)"
    override val endHalfDay = "Halber Endtag (Vorm.)"
    override val type = "Abwesenheitsart"
    override val status = "Status"
    override val workingDaysCalculated = "Berechnete Arbeitstage"
    override val certificateReceived = "AU / Attest liegt vor"
    override val editAbsence = "Abwesenheit bearbeiten"
    override val deleteAbsence = "Löschen"
    override val cancelAbsence = "Stornieren"
    override val bulkApprove = "Auswahl genehmigen"
    override val bulkCancel = "Auswahl stornieren"
    override val overlapError = "Überschneidung mit einer bestehenden aktiven Abwesenheit."
    override val deptConcurrencyWarning = "Schwellenwert für gleichzeitige Abwesenheiten in der Abteilung erreicht."
    override val excludedBreakdown = "Ausgeschlossen"
    override val crossYearSplitInfo = "Jahresübergreifende Aufteilung"

    override val holidayDate = "Datum (JJJJ-MM-TT)"
    override val holidayName = "Feiertagsname"
    override val regionCode = "Regionscode"
    override val isHalfDayHoliday = "Halbtag"
    override val addHoliday = "Feiertag hinzufügen"
    override val deleteHoliday = "Löschen"
    override val applyPreset = "Vorlage anwenden"
    override val presetGermanFederal = "Deutschland (Bundeseinheitlich)"
    override val presetBavaria = "Deutschland — Bayern (DE-BY)"
    override val presetBadenWuerttemberg = "Deutschland — Baden-Württemberg (DE-BW)"
    override val presetBerlin = "Deutschland — Berlin (DE-BE)"
    override val presetNrw = "Deutschland — NRW (DE-NW)"
    override val presetChristmasEveNewYearEve = "24.12. & 31.12. (Halbtage)"

    override val companyName = "Firmenname"
    override val defaultRegion = "Standard-Feiertagsregion"
    override val defaultBaseDays = "Standard-Jahresurlaub (Tage)"
    override val defaultCarryoverExpiry = "Standard-Verfalldatum Übertrag (MM-TT)"
    override val enforceCarryoverExpiry = "Verfall von Resturlaub in Berechnung anwenden"
    override val deptWarningThreshold = "Warnschwelle Abteilungs-Überschneidung"
    override val themeLabel = "Erscheinungsbild"
    override val themeSystem = "Systemstandard"
    override val themeLight = "Hell"
    override val themeDark = "Dunkel"
    override val languageLabel = "Sprache"
    override val databasePath = "Aktive Datenbankdatei"
    override val switchDatabase = "DB wechseln / öffnen..."
    override val autoBackupOnExit = "Automatische Sicherung beim Beenden"
    override val keepLastBackups = "Letzte N Sicherungen behalten"
    override val cloudFolderWarning = "Warnung: Dieser Pfad liegt vermutlich in einem Cloud-Sync-Ordner (iCloud, OneDrive, Dropbox). SQLite-WAL-Dateien können bei gleichzeitiger Synchronisation beschädigt werden."
    override val saveSettings = "Einstellungen speichern"
    override val settingsSaved = "Einstellungen gespeichert."

    override val save = "Speichern"
    override val cancel = "Abbrechen"
    override val close = "Schließen"
    override val delete = "Löschen"
    override val confirm = "Bestätigen"
    override val ok = "OK"
    override val edit = "Bearbeiten"
    override val add = "Hinzufügen"
    override val clear = "Zurücksetzen"
    override val none = "Keine"
    override val dayMon = "Mo"
    override val dayTue = "Di"
    override val dayWed = "Mi"
    override val dayThu = "Do"
    override val dayFri = "Fr"
    override val daySat = "Sa"
    override val daySun = "So"

    override val excelImportTitle = "Aus Excel importieren (.xlsx)"
    override val chooseXlsxFile = ".xlsx-Datei wählen..."
    override val selectSheet = "Tabellenblatt"
    override val importMode = "Importziel"
    override val importModeEmployees = "Mitarbeitende (+ Ansprüche)"
    override val importModeAbsences = "Abwesenheiten"
    override val mapColumns = "Spaltenzuordnung"
    override val dryRunValidate = "Prüfen (Testlauf)"
    override val commitImport = "Import ausführen"
    override val validRows = "Gültige Zeilen"
    override val skippedRows = "Übersprungene / fehlerhafte Zeilen"
    override val importSuccess = "Import abgeschlossen"
    override val exportSuccess = "Exportiert nach"

    override val confirmRestoreTitle = "Datenbanksicherung wiederherstellen"
    override val confirmRestoreMessage = "Vor dem Wiederherstellen wird automatisch eine Sicherheitskopie Ihrer aktuellen Datenbank erstellt. Fortfahren?"
    override val confirmArchiveTitle = "Mitarbeitende(n) archivieren"
    override val confirmArchiveMessage = "Durch das Archivieren wird die Person in Standardansichten ausgeblendet, alle historischen HR-Daten bleiben erhalten. Fortfahren?"
    override val confirmCancelAbsenceTitle = "Abwesenheit stornieren"
    override val confirmCancelAbsenceMessage = "Diese Abwesenheit als Storniert markieren? Sie wird dann nicht mehr vom Urlaubskonto abgezogen."
    override val backupSuccess = "Sicherung gespeichert unter"
    override val restoreSuccess = "Datenbank erfolgreich wiederhergestellt."
    override val errorPrefix = "Fehler"

    private val shortMonths = listOf("Jan", "Feb", "Mär", "Apr", "Mai", "Jun", "Jul", "Aug", "Sep", "Okt", "Nov", "Dez")
    private val fullMonths = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
    override fun monthShort(month1to12: Int): String = shortMonths[(month1to12 - 1).coerceIn(0, 11)]
    override fun monthFull(month1to12: Int): String = fullMonths[(month1to12 - 1).coerceIn(0, 11)]
}

fun stringsFor(lang: AppLanguage): Strings = when (lang) {
    AppLanguage.EN -> EnStrings
    AppLanguage.DE -> DeStrings
}

val LocalStrings = compositionLocalOf<Strings> { EnStrings }
