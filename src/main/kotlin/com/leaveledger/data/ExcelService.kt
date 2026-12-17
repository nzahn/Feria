package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.EmployeeYearBalance
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import com.leaveledger.domain.WorkdayCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.xssf.usermodel.XSSFCellStyle
import org.apache.poi.xssf.usermodel.XSSFColor
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class ExcelSheetPreview(
    val sheetName: String,
    val headers: List<String>,
    val sampleRows: List<List<String>>,
    val totalDataRows: Int,
)

data class ExcelWorkbookPreview(
    val file: Path,
    val sheets: List<ExcelSheetPreview>,
)

data class EmployeeColumnMapping(
    val employeeNumberCol: Int? = null,
    val firstNameCol: Int? = null,
    val lastNameCol: Int? = null,
    val departmentCol: Int? = null,
    val roleCol: Int? = null,
    val emailCol: Int? = null,
    val hireDateCol: Int? = null,
    val regionCol: Int? = null,
    val baseDaysCol: Int? = null,
    val carryoverDaysCol: Int? = null,
)

data class AbsenceColumnMapping(
    val employeeIdentifierCol: Int? = null, // Matches employeeNumber or fullName
    val typeCol: Int? = null,
    val statusCol: Int? = null,
    val startDateCol: Int? = null,
    val endDateCol: Int? = null,
    val notesCol: Int? = null,
)

data class SkippedImportRow(
    val rowNumber: Int, // 1-based Excel row
    val reason: String,
)

data class EmployeeImportDryRun(
    val validRows: List<Pair<Employee, Entitlement?>>,
    val skippedRows: List<SkippedImportRow>,
)

data class AbsenceImportDryRun(
    val validRows: List<Absence>,
    val skippedRows: List<SkippedImportRow>,
)

object ExcelService {

    private val formatter = DataFormatter()

    suspend fun inspectWorkbook(file: Path): ExcelWorkbookPreview = withContext(Dispatchers.IO) {
        FileInputStream(file.toFile()).use { fis ->
            XSSFWorkbook(fis).use { wb ->
                val previews = (0 until wb.numberOfSheets).map { idx ->
                    val sheet = wb.getSheetAt(idx)
                    val headerRow = sheet.getRow(sheet.firstRowNum)
                    val colCount = headerRow?.lastCellNum?.toInt()?.coerceAtLeast(0) ?: 0
                    val headers = (0 until colCount).map { c ->
                        cellAsString(headerRow?.getCell(c)).ifBlank { "Column ${c + 1}" }
                    }
                    val samples = mutableListOf<List<String>>()
                    var totalData = 0
                    for (r in (sheet.firstRowNum + 1)..sheet.lastRowNum) {
                        val row = sheet.getRow(r) ?: continue
                        val values = (0 until colCount).map { c -> cellAsString(row.getCell(c)) }
                        if (values.all { it.isBlank() }) continue
                        totalData++
                        if (samples.size < 5) samples += values
                    }
                    ExcelSheetPreview(sheet.sheetName, headers, samples, totalData)
                }
                ExcelWorkbookPreview(file, previews)
            }
        }
    }

    suspend fun dryRunEmployees(
        file: Path,
        sheetName: String,
        mapping: EmployeeColumnMapping,
        activeYear: Int,
        defaultRegion: String,
        defaultWorkDaysMask: Int,
    ): EmployeeImportDryRun = withContext(Dispatchers.IO) {
        val valid = mutableListOf<Pair<Employee, Entitlement?>>()
        val skipped = mutableListOf<SkippedImportRow>()

        FileInputStream(file.toFile()).use { fis ->
            XSSFWorkbook(fis).use { wb ->
                val sheet = wb.getSheet(sheetName) ?: error("Sheet not found: $sheetName")
                for (r in (sheet.firstRowNum + 1)..sheet.lastRowNum) {
                    val row = sheet.getRow(r) ?: continue
                    val excelRowNum = r + 1
                    val first = mapping.firstNameCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim()
                    val last = mapping.lastNameCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim()
                    if (first.isBlank() && last.isBlank()) {
                        // Skip completely empty rows silently
                        val anyNonEmpty = (0 until (row.lastCellNum.toInt().coerceAtLeast(0))).any {
                            cellAsString(row.getCell(it)).isNotBlank()
                        }
                        if (anyNonEmpty) {
                            skipped += SkippedImportRow(excelRowNum, "Missing first name and last name")
                        }
                        continue
                    }
                    if (first.isBlank() || last.isBlank()) {
                        skipped += SkippedImportRow(excelRowNum, "Both first name and last name are required")
                        continue
                    }

                    val hireRaw = mapping.hireDateCol?.let { cellAsIsoDate(row.getCell(it)) }
                    val hireDate = hireRaw ?: "$activeYear-01-01"
                    if (WorkdayCalculator.parseIsoDateOrNull(hireDate) == null) {
                        skipped += SkippedImportRow(excelRowNum, "Invalid hire date: $hireDate")
                        continue
                    }

                    val emp = Employee(
                        employeeNumber = mapping.employeeNumberCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim(),
                        firstName = first,
                        lastName = last,
                        department = mapping.departmentCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim(),
                        role = mapping.roleCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim(),
                        email = mapping.emailCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim(),
                        workDaysMask = defaultWorkDaysMask,
                        holidayRegion = mapping.regionCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim().ifBlank { defaultRegion },
                        hireDate = hireDate,
                    )

                    val baseTenths = mapping.baseDaysCol?.let { parseTenthsCell(row.getCell(it)) }
                    val carryTenths = mapping.carryoverDaysCol?.let { parseTenthsCell(row.getCell(it)) }
                    val ent = if (baseTenths != null || carryTenths != null) {
                        Entitlement(
                            employeeId = 0L,
                            year = activeYear,
                            baseDaysTenths = baseTenths ?: 300,
                            carryoverDaysTenths = carryTenths ?: 0,
                        )
                    } else {
                        null
                    }
                    valid += emp to ent
                }
            }
        }
        EmployeeImportDryRun(valid, skipped)
    }

    suspend fun dryRunAbsences(
        file: Path,
        sheetName: String,
        mapping: AbsenceColumnMapping,
        existingEmployees: List<Employee>,
    ): AbsenceImportDryRun = withContext(Dispatchers.IO) {
        val valid = mutableListOf<Absence>()
        val skipped = mutableListOf<SkippedImportRow>()

        val byNumber = existingEmployees.filter { it.employeeNumber.isNotBlank() }
            .associateBy { it.employeeNumber.trim().lowercase() }
        val byName = existingEmployees.associateBy { it.fullName.trim().lowercase() }
        val bySortName = existingEmployees.associateBy { it.sortName.trim().lowercase() }

        FileInputStream(file.toFile()).use { fis ->
            XSSFWorkbook(fis).use { wb ->
                val sheet = wb.getSheet(sheetName) ?: error("Sheet not found: $sheetName")
                for (r in (sheet.firstRowNum + 1)..sheet.lastRowNum) {
                    val row = sheet.getRow(r) ?: continue
                    val excelRowNum = r + 1
                    val empKey = mapping.employeeIdentifierCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim()
                    if (empKey.isBlank()) continue

                    val emp = byNumber[empKey.lowercase()]
                        ?: byName[empKey.lowercase()]
                        ?: bySortName[empKey.lowercase()]
                    if (emp == null) {
                        skipped += SkippedImportRow(excelRowNum, "Unknown employee: '$empKey'")
                        continue
                    }

                    val startIso = mapping.startDateCol?.let { cellAsIsoDate(row.getCell(it)) }
                    val endIso = mapping.endDateCol?.let { cellAsIsoDate(row.getCell(it)) } ?: startIso
                    val startDate = WorkdayCalculator.parseIsoDateOrNull(startIso)
                    val endDate = WorkdayCalculator.parseIsoDateOrNull(endIso)
                    if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
                        skipped += SkippedImportRow(excelRowNum, "Invalid date range: $startIso .. $endIso")
                        continue
                    }

                    val rawType = mapping.typeCol?.let { cellAsString(row.getCell(it)) }.orEmpty()
                    val type = parseAbsenceType(rawType)
                    val rawStatus = mapping.statusCol?.let { cellAsString(row.getCell(it)) }.orEmpty()
                    val status = parseAbsenceStatus(rawStatus)
                    val notes = mapping.notesCol?.let { cellAsString(row.getCell(it)) }.orEmpty().trim()

                    valid += Absence(
                        employeeId = emp.id,
                        type = type,
                        status = status,
                        startDate = startDate.toString(),
                        endDate = endDate.toString(),
                        notes = notes,
                    )
                }
            }
        }
        AbsenceImportDryRun(valid, skipped)
    }

    // --- Exports ---

    suspend fun exportMonthlyReport(
        target: Path,
        year: Int,
        month: Int,
        employees: List<Employee>,
        absences: List<Absence>,
        holidays: List<Holiday>,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        XSSFWorkbook().use { wb ->
            val sheet = wb.createSheet("Monthly $year-${month.toString().padStart(2, '0')}")
            val firstDay = LocalDate.of(year, month, 1)
            val daysInMonth = firstDay.lengthOfMonth()

            val headerStyle = createHeaderStyle(wb)
            val weekendStyle = createSolidStyle(wb, byteArrayOf(0xEC.toByte(), 0xEE.toByte(), 0xF3.toByte()))
            val holidayStyle = createSolidStyle(wb, byteArrayOf(0xFD.toByte(), 0xEC.toByte(), 0xE8.toByte()))
            val typeStyles = mapOf(
                AbsenceType.VACATION to createSolidStyle(wb, byteArrayOf(0x35, 0x74, 0xF0.toByte()), whiteFont = true),
                AbsenceType.SICK to createSolidStyle(wb, byteArrayOf(0xE0.toByte(), 0x52, 0x60), whiteFont = true),
                AbsenceType.COMP_TIME to createSolidStyle(wb, byteArrayOf(0x28, 0x96.toByte(), 0x5A), whiteFont = true),
                AbsenceType.UNPAID to createSolidStyle(wb, byteArrayOf(0x7A, 0x7E, 0x85.toByte()), whiteFont = true),
                AbsenceType.SPECIAL to createSolidStyle(wb, byteArrayOf(0x8B.toByte(), 0x5C, 0xF6.toByte()), whiteFont = true),
                AbsenceType.PARENTAL to createSolidStyle(wb, byteArrayOf(0x0E, 0x9A.toByte(), 0xA7.toByte()), whiteFont = true),
            )

            // Title
            val titleRow = sheet.createRow(0)
            titleRow.createCell(0).setCellValue("$companyName — Monthly Absence Matrix ($year-${month.toString().padStart(2, '0')})")

            // Header row
            val hRow = sheet.createRow(2)
            listOf("Department", "Employee", "Region").forEachIndexed { i, title ->
                hRow.createCell(i).apply { setCellValue(title); cellStyle = headerStyle }
            }
            for (d in 1..daysInMonth) {
                hRow.createCell(2 + d).apply {
                    setCellValue(d.toDouble())
                    cellStyle = headerStyle
                }
            }
            hRow.createCell(3 + daysInMonth).apply { setCellValue("Total Days"); cellStyle = headerStyle }

            val activeEmps = employees.filter { it.isActive }.sortedWith(compareBy({ it.department }, { it.sortName }))
            var rowIdx = 3
            for (emp in activeEmps) {
                val row = sheet.createRow(rowIdx++)
                row.createCell(0).setCellValue(emp.department)
                row.createCell(1).setCellValue(emp.fullName)
                row.createCell(2).setCellValue(emp.holidayRegion)

                val empAbsences = absences.filter { it.employeeId == emp.id && it.status.isActive }
                val empHolidays = holidays.filter { it.regionCode.equals(emp.holidayRegion, ignoreCase = true) }
                    .associateBy { it.date }
                var monthTenths = 0

                for (dayNum in 1..daysInMonth) {
                    val date = LocalDate.of(year, month, dayNum)
                    val iso = date.toString()
                    val cell = row.createCell(2 + dayNum)
                    val abs = empAbsences.firstOrNull { it.startDate <= iso && it.endDate >= iso }
                    val hol = empHolidays[iso]
                    val works = WorkDaysMask.worksOn(emp.workDaysMask, date.dayOfWeek)

                    when {
                        abs != null -> {
                            val code = abs.type.name.first().toString() + if (abs.status == AbsenceStatus.PLANNED) "?" else ""
                            cell.setCellValue(code)
                            cell.cellStyle = typeStyles[abs.type]
                            if (works && (hol == null || hol.isHalfDay)) {
                                val dayT = if (hol?.isHalfDay == true || (abs.startDate == iso && abs.startHalfDay) || (abs.endDate == iso && abs.endHalfDay)) 5 else 10
                                monthTenths += dayT
                            }
                        }
                        hol != null -> {
                            cell.setCellValue(if (hol.isHalfDay) "½H" else "H")
                            cell.cellStyle = holidayStyle
                        }
                        !works -> {
                            cell.cellStyle = weekendStyle
                        }
                    }
                }
                row.createCell(3 + daysInMonth).setCellValue(monthTenths / 10.0)
            }

            // Legend
            val legRow = sheet.createRow(rowIdx + 2)
            legRow.createCell(0).setCellValue("Legend:")
            AbsenceType.entries.forEachIndexed { idx, t ->
                legRow.createCell(1 + idx).apply {
                    setCellValue("${t.name.first()} = ${t.name}")
                    cellStyle = typeStyles[t]
                }
            }

            sheet.setColumnWidth(0, 18 * 256)
            sheet.setColumnWidth(1, 24 * 256)
            sheet.setColumnWidth(2, 10 * 256)
            for (d in 1..daysInMonth) sheet.setColumnWidth(2 + d, 4 * 256)
            sheet.setColumnWidth(3 + daysInMonth, 12 * 256)

            target.parent?.let { Files.createDirectories(it) }
            FileOutputStream(target.toFile()).use { wb.write(it) }
        }
    }

    suspend fun exportAnnualSummary(
        target: Path,
        year: Int,
        employees: List<Employee>,
        balances: Map<Long, EmployeeYearBalance>,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        XSSFWorkbook().use { wb ->
            val sheet = wb.createSheet("Annual Summary $year")
            val headerStyle = createHeaderStyle(wb)

            sheet.createRow(0).createCell(0).setCellValue("$companyName — Annual Leave Balance Summary ($year)")

            val headers = listOf(
                "Employee No.", "Employee", "Department", "Region", "Status",
                "Base", "Carryover", "Adjustment", "Approved Used", "Planned",
                "Remaining", "Projected Rem.", "Sick Days", "Comp Time",
            )
            val hRow = sheet.createRow(2)
            headers.forEachIndexed { i, h ->
                hRow.createCell(i).apply { setCellValue(h); cellStyle = headerStyle }
            }

            var rowIdx = 3
            employees.sortedWith(compareBy({ !it.isActive }, { it.department }, { it.sortName })).forEach { emp ->
                val b = balances[emp.id] ?: return@forEach
                val row = sheet.createRow(rowIdx++)
                row.createCell(0).setCellValue(emp.employeeNumber)
                row.createCell(1).setCellValue(emp.fullName)
                row.createCell(2).setCellValue(emp.department)
                row.createCell(3).setCellValue(emp.holidayRegion)
                row.createCell(4).setCellValue(if (emp.isActive) "Active" else "Archived")
                row.createCell(5).setCellValue(b.baseDaysTenths / 10.0)
                row.createCell(6).setCellValue(b.effectiveCarryoverTenths / 10.0)
                row.createCell(7).setCellValue(b.adjustmentDaysTenths / 10.0)
                row.createCell(8).setCellValue(b.approvedVacationTenths / 10.0)
                row.createCell(9).setCellValue(b.plannedVacationTenths / 10.0)
                row.createCell(10).setCellValue(b.remainingTenths / 10.0)
                row.createCell(11).setCellValue(b.projectedRemainingTenths / 10.0)
                row.createCell(12).setCellValue(b.approvedSickTenths / 10.0)
                row.createCell(13).setCellValue(b.approvedCompTimeTenths / 10.0)
            }

            headers.indices.forEach { sheet.autoSizeColumn(it) }
            target.parent?.let { Files.createDirectories(it) }
            FileOutputStream(target.toFile()).use { wb.write(it) }
        }
    }

    suspend fun exportEmployeeStatement(
        target: Path,
        year: Int,
        employee: Employee,
        balance: EmployeeYearBalance,
        absences: List<Absence>,
        holidays: List<Holiday>,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        XSSFWorkbook().use { wb ->
            val sheet = wb.createSheet("Statement $year")
            val headerStyle = createHeaderStyle(wb)

            sheet.createRow(0).createCell(0).setCellValue("$companyName — Employee Leave Statement ($year)")
            sheet.createRow(2).apply {
                createCell(0).setCellValue("Employee:")
                createCell(1).setCellValue(employee.fullName)
                createCell(3).setCellValue("Department:")
                createCell(4).setCellValue(employee.department)
            }
            sheet.createRow(3).apply {
                createCell(0).setCellValue("Employee No.:")
                createCell(1).setCellValue(employee.employeeNumber)
                createCell(3).setCellValue("Region:")
                createCell(4).setCellValue(employee.holidayRegion)
            }

            // Ledger summary
            val ledgerRows = listOf(
                "Base Entitlement" to (balance.baseDaysTenths / 10.0),
                "Effective Carryover" to (balance.effectiveCarryoverTenths / 10.0),
                "Adjustments" to (balance.adjustmentDaysTenths / 10.0),
                "Approved Vacation Used" to -(balance.approvedVacationTenths / 10.0),
                "Remaining Days" to (balance.remainingTenths / 10.0),
                "Planned Vacation" to -(balance.plannedVacationTenths / 10.0),
                "Projected Remaining" to (balance.projectedRemainingTenths / 10.0),
            )
            var r = 5
            ledgerRows.forEach { (label, value) ->
                val row = sheet.createRow(r++)
                row.createCell(0).setCellValue(label)
                row.createCell(1).setCellValue(value)
            }

            r += 2
            val absHeaders = listOf("Start Date", "End Date", "Type", "Status", "Working Days ($year)", "Notes")
            val hRow = sheet.createRow(r++)
            absHeaders.forEachIndexed { i, h -> hRow.createCell(i).apply { setCellValue(h); cellStyle = headerStyle } }

            absences
                .filter { it.employeeId == employee.id && (it.startDate.startsWith("$year") || it.endDate.startsWith("$year")) }
                .sortedBy { it.startDate }
                .forEach { abs ->
                    val calc = WorkdayCalculator.calculateForAbsence(abs, employee, holidays)
                    val yearDays = (calc.tenthsByYear[year] ?: 0) / 10.0
                    val row = sheet.createRow(r++)
                    row.createCell(0).setCellValue(abs.startDate)
                    row.createCell(1).setCellValue(abs.endDate)
                    row.createCell(2).setCellValue(abs.type.name)
                    row.createCell(3).setCellValue(abs.status.name)
                    row.createCell(4).setCellValue(yearDays)
                    row.createCell(5).setCellValue(abs.notes)
                }

            absHeaders.indices.forEach { sheet.autoSizeColumn(it) }
            target.parent?.let { Files.createDirectories(it) }
            FileOutputStream(target.toFile()).use { wb.write(it) }
        }
    }

    suspend fun exportAbsencesCsv(
        target: Path,
        year: Int,
        employees: List<Employee>,
        absences: List<Absence>,
        holidays: List<Holiday>,
    ) = withContext(Dispatchers.IO) {
        val empMap = employees.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("employee_number,employee_name,department,type,status,start_date,end_date,start_half_day,end_half_day,working_days_total,working_days_$year,certificate_received,notes")
        absences
            .filter { it.startDate.startsWith("$year") || it.endDate.startsWith("$year") }
            .sortedBy { it.startDate }
            .forEach { abs ->
                val emp = empMap[abs.employeeId] ?: return@forEach
                val calc = WorkdayCalculator.calculateForAbsence(abs, emp, holidays)
                val fields = listOf(
                    emp.employeeNumber,
                    emp.fullName,
                    emp.department,
                    abs.type.name,
                    abs.status.name,
                    abs.startDate,
                    abs.endDate,
                    abs.startHalfDay.toString(),
                    abs.endHalfDay.toString(),
                    (calc.totalTenths / 10.0).toString(),
                    ((calc.tenthsByYear[year] ?: 0) / 10.0).toString(),
                    abs.certificateReceived.toString(),
                    abs.notes,
                )
                sb.appendLine(fields.joinToString(",") { csvEscape(it) })
            }
        target.parent?.let { Files.createDirectories(it) }
        Files.writeString(target, sb.toString(), StandardCharsets.UTF_8)
    }

    /**
     * Exports a HGB Vacation Accrual ("Urlaubsrückstellungen") report for German accounting / tax advisors.
     */
    suspend fun exportVacationAccrualReport(
        target: Path,
        year: Int,
        employees: List<Employee>,
        balances: Map<Long, EmployeeYearBalance>,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        XSSFWorkbook().use { wb ->
            val sheet = wb.createSheet("Urlaubsrueckstellungen $year")
            val headerStyle = createHeaderStyle(wb)

            sheet.createRow(0).createCell(0).setCellValue("$companyName — Urlaubsrückstellungen zum 31.12.$year (nach HGB)")

            val headers = listOf(
                "Personalnr.", "Mitarbeitende", "Abteilung", "Arbeitstage/Woche",
                "Wochenstunden", "Ø Stunden/Tag", "Offener Resturlaub (Tage)", "Offene Urlaubsstunden",
            )
            val hRow = sheet.createRow(2)
            headers.forEachIndexed { i, h ->
                hRow.createCell(i).apply { setCellValue(h); cellStyle = headerStyle }
            }

            var rowIdx = 3
            var sumDays = 0.0
            var sumHours = 0.0
            employees
                .filter { it.isActive }
                .sortedWith(compareBy({ it.department }, { it.sortName }))
                .forEach { emp ->
                    val bal = balances[emp.id] ?: return@forEach
                    val openDays = bal.remainingTenths.coerceAtLeast(0) / 10.0
                    val workDaysPerWeek = WorkDaysMask.activeDaysCount(emp.workDaysMask).coerceAtLeast(1)
                    val weeklyHours = (emp.weeklyHoursMinutes ?: 2400) / 60.0
                    val hoursPerDay = weeklyHours / workDaysPerWeek
                    val openHours = openDays * hoursPerDay
                    sumDays += openDays
                    sumHours += openHours

                    val row = sheet.createRow(rowIdx++)
                    row.createCell(0).setCellValue(emp.employeeNumber)
                    row.createCell(1).setCellValue(emp.fullName)
                    row.createCell(2).setCellValue(emp.department)
                    row.createCell(3).setCellValue(workDaysPerWeek.toDouble())
                    row.createCell(4).setCellValue(weeklyHours)
                    row.createCell(5).setCellValue(hoursPerDay)
                    row.createCell(6).setCellValue(openDays)
                    row.createCell(7).setCellValue(openHours)
                }

            val totalRow = sheet.createRow(rowIdx + 1)
            totalRow.createCell(0).apply { setCellValue("GESAMT"); cellStyle = headerStyle }
            totalRow.createCell(6).apply { setCellValue(sumDays); cellStyle = headerStyle }
            totalRow.createCell(7).apply { setCellValue(sumHours); cellStyle = headerStyle }

            headers.indices.forEach { sheet.autoSizeColumn(it) }
            target.parent?.let { Files.createDirectories(it) }
            FileOutputStream(target.toFile()).use { wb.write(it) }
        }
    }

    // --- Helpers ---

    private fun csvEscape(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun cellAsString(cell: Cell?): String {
        if (cell == null) return ""
        return formatter.formatCellValue(cell).trim()
    }

    private fun cellAsIsoDate(cell: Cell?): String? {
        if (cell == null) return null
        if (cell.cellType == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.dateCellValue.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }
        val raw = cellAsString(cell)
        if (raw.isBlank()) return null
        // Support YYYY-MM-DD and DD.MM.YYYY
        if (raw.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return raw
        val deMatch = Regex("(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})").matchEntire(raw)
        if (deMatch != null) {
            val d = deMatch.groupValues[1].padStart(2, '0')
            val m = deMatch.groupValues[2].padStart(2, '0')
            val y = deMatch.groupValues[3]
            return "$y-$m-$d"
        }
        return raw
    }

    private fun parseTenthsCell(cell: Cell?): Int? {
        if (cell == null) return null
        return if (cell.cellType == CellType.NUMERIC) {
            (cell.numericCellValue * 10.0).roundToInt()
        } else {
            val raw = cellAsString(cell).replace(',', '.')
            raw.toDoubleOrNull()?.let { (it * 10.0).roundToInt() }
        }
    }

    private fun parseAbsenceType(raw: String): AbsenceType {
        val v = raw.trim().lowercase()
        return when {
            v.contains("krank") || v.contains("sick") -> AbsenceType.SICK
            v.contains("über") || v.contains("comp") || v.contains("gleit") -> AbsenceType.COMP_TIME
            v.contains("unbez") || v.contains("unpaid") -> AbsenceType.UNPAID
            v.contains("sonder") || v.contains("special") -> AbsenceType.SPECIAL
            v.contains("eltern") || v.contains("parent") -> AbsenceType.PARENTAL
            else -> AbsenceType.VACATION
        }
    }

    private fun parseAbsenceStatus(raw: String): AbsenceStatus {
        val v = raw.trim().lowercase()
        return when {
            v.contains("genehm") || v.contains("approv") -> AbsenceStatus.APPROVED
            v.contains("abgel") || v.contains("reject") -> AbsenceStatus.REJECTED
            v.contains("storn") || v.contains("cancel") -> AbsenceStatus.CANCELLED
            else -> AbsenceStatus.PLANNED
        }
    }

    private fun createHeaderStyle(wb: XSSFWorkbook): XSSFCellStyle {
        val style = wb.createCellStyle()
        val font = wb.createFont().apply { bold = true }
        style.setFont(font)
        style.setFillForegroundColor(XSSFColor(byteArrayOf(0xE8.toByte(), 0xEC.toByte(), 0xF4.toByte()), null))
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        style.borderBottom = BorderStyle.THIN
        style.alignment = HorizontalAlignment.CENTER
        return style
    }

    private fun createSolidStyle(wb: XSSFWorkbook, rgb: ByteArray, whiteFont: Boolean = false): XSSFCellStyle {
        val style = wb.createCellStyle()
        if (whiteFont) {
            val font = wb.createFont().apply {
                color = IndexedColors.WHITE.index
                bold = true
            }
            style.setFont(font)
        }
        style.setFillForegroundColor(XSSFColor(rgb, null))
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        style.alignment = HorizontalAlignment.CENTER
        return style
    }
}
