package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkdayCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DatevAndIcsExporter {

    private fun datevKeyFor(type: AbsenceType): String = when (type) {
        AbsenceType.VACATION -> "U"    // Urlaub
        AbsenceType.SICK -> "KR"       // Krankheit mit Entgeltfortzahlung
        AbsenceType.COMP_TIME -> "UEB" // Überstundenabbau / Freizeitausgleich
        AbsenceType.UNPAID -> "UNB"    // Unbezahlter Urlaub
        AbsenceType.SPECIAL -> "SU"    // Sonderurlaub
        AbsenceType.PARENTAL -> "EZ"   // Elternzeit
    }

    /**
     * Exports monthly absences in a DATEV / German payroll office friendly semicolon-delimited CSV
     * (UTF-8 with BOM so German Excel & DATEV import umlauts cleanly).
     */
    suspend fun exportDatevMonthlyCsv(
        target: Path,
        year: Int,
        month: Int,
        employees: List<Employee>,
        absences: List<Absence>,
        holidays: List<Holiday>,
    ) = withContext(Dispatchers.IO) {
        val monthStart = LocalDate.of(year, month, 1)
        val monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth())
        val empMap = employees.associateBy { it.id }
        val deFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")

        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM
        sb.appendLine("Personalnummer;Mitarbeitende;Abteilung;Fehlzeitenschluessel;Fehlzeit;Beginn;Ende;Kalendertage;Arbeitstage;AU_Vorhanden;Status;Bemerkung")

        absences
            .filter { it.status.isActive }
            .sortedBy { it.startDate }
            .forEach { abs ->
                val emp = empMap[abs.employeeId] ?: return@forEach
                val aStart = WorkdayCalculator.parseIsoDateOrNull(abs.startDate) ?: return@forEach
                val aEnd = WorkdayCalculator.parseIsoDateOrNull(abs.endDate) ?: return@forEach
                if (aEnd.isBefore(monthStart) || aStart.isAfter(monthEnd)) return@forEach

                val effStart = if (aStart.isBefore(monthStart)) monthStart else aStart
                val effEnd = if (aEnd.isAfter(monthEnd)) monthEnd else aEnd
                val calDays = ChronoUnit.DAYS.between(effStart, effEnd) + 1
                val workTenths = WorkdayCalculator.calculateClamped(abs, emp, holidays, effStart, effEnd)
                val workDaysDe = "${workTenths / 10},${workTenths % 10}"

                val cols = listOf(
                    emp.employeeNumber,
                    emp.fullName,
                    emp.department,
                    datevKeyFor(abs.type),
                    abs.type.name,
                    effStart.format(deFmt),
                    effEnd.format(deFmt),
                    calDays.toString(),
                    workDaysDe,
                    if (abs.type == AbsenceType.SICK) (if (abs.certificateReceived) "Ja" else "Nein") else "",
                    abs.status.name,
                    abs.notes.replace(';', ','),
                )
                sb.appendLine(cols.joinToString(";"))
            }

        target.parent?.let { Files.createDirectories(it) }
        Files.writeString(target, sb.toString(), StandardCharsets.UTF_8)
    }

    /**
     * Exports active absences as an RFC-5545 iCalendar (.ics) file compatible with
     * Microsoft Outlook, Teams, Apple Calendar, and Google Calendar.
     */
    suspend fun exportIcsCalendar(
        target: Path,
        year: Int,
        employees: List<Employee>,
        absences: List<Absence>,
        companyName: String,
        onlyEmployeeId: Long? = null,
    ) = withContext(Dispatchers.IO) {
        val empMap = employees.associateBy { it.id }
        val icsDateFmt = DateTimeFormatter.ofPattern("yyyyMMdd")
        val yearStr = year.toString()

        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//Feria//HR Absence Calendar//DE\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")
        sb.append("X-WR-CALNAME:${escapeIcs("$companyName Abwesenheiten $year")}\r\n")

        absences
            .filter { abs ->
                abs.status.isActive &&
                    (onlyEmployeeId == null || abs.employeeId == onlyEmployeeId) &&
                    (abs.startDate.startsWith(yearStr) || abs.endDate.startsWith(yearStr))
            }
            .sortedBy { it.startDate }
            .forEach { abs ->
                val emp = empMap[abs.employeeId] ?: return@forEach
                val start = WorkdayCalculator.parseIsoDateOrNull(abs.startDate) ?: return@forEach
                val end = WorkdayCalculator.parseIsoDateOrNull(abs.endDate) ?: return@forEach
                // RFC-5545 DTEND for all-day VALUE=DATE events is exclusive (+1 day)
                val dtEndExclusive = end.plusDays(1)
                val typeLabel = when (abs.type) {
                    AbsenceType.VACATION -> "Urlaub"
                    AbsenceType.SICK -> "Krankheit"
                    AbsenceType.COMP_TIME -> "Überstundenabbau"
                    AbsenceType.UNPAID -> "Unbezahlt"
                    AbsenceType.SPECIAL -> "Sonderurlaub"
                    AbsenceType.PARENTAL -> "Elternzeit"
                }
                val summary = "${emp.fullName} — $typeLabel (${abs.status.name})"
                sb.append("BEGIN:VEVENT\r\n")
                sb.append("UID:feria-absence-${abs.id}@feria.local\r\n")
                sb.append("DTSTART;VALUE=DATE:${start.format(icsDateFmt)}\r\n")
                sb.append("DTEND;VALUE=DATE:${dtEndExclusive.format(icsDateFmt)}\r\n")
                sb.append("SUMMARY:${escapeIcs(summary)}\r\n")
                if (abs.notes.isNotBlank()) {
                    sb.append("DESCRIPTION:${escapeIcs(abs.notes)}\r\n")
                }
                sb.append("END:VEVENT\r\n")
            }

        sb.append("END:VCALENDAR\r\n")
        target.parent?.let { Files.createDirectories(it) }
        Files.writeString(target, sb.toString(), StandardCharsets.UTF_8)
    }

    private fun escapeIcs(text: String): String =
        text.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
}
