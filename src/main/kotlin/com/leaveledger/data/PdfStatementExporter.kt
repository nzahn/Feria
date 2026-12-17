package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.Employee
import com.leaveledger.domain.EmployeeYearBalance
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkdayCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * Lightweight, zero-dependency PDF 1.4 generator for printable employee leave statements
 * (DIN A4 portrait, Helvetica + WinAnsi encoding for German umlauts ä, ö, ü, ß).
 */
object PdfStatementExporter {

    suspend fun exportEmployeeStatementPdf(
        target: Path,
        year: Int,
        employee: Employee,
        balance: EmployeeYearBalance,
        absences: List<Absence>,
        holidays: List<Holiday>,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        val empAbsences = absences
            .filter { it.employeeId == employee.id && (it.startDate.startsWith("$year") || it.endDate.startsWith("$year")) }
            .sortedBy { it.startDate }

        val content = StringBuilder()
        var y = 795

        fun fmt(tenths: Int): String {
            val sign = if (tenths < 0) "-" else ""
            val abs = kotlin.math.abs(tenths)
            return "$sign${abs / 10},${abs % 10} T."
        }

        fun drawText(x: Int, yPos: Int, text: String, size: Int = 10, bold: Boolean = false) {
            val font = if (bold) "F2" else "F1"
            content.append("BT /$font $size Tf $x $yPos Td (${escapePdf(text)}) Tj ET\n")
        }

        fun drawLine(x1: Int, y1: Int, x2: Int, y2: Int) {
            content.append("0.6 w 0.78 0.78 0.78 RG $x1 $y1 m $x2 $y2 l S\n")
        }

        // Header
        drawText(50, y, "$companyName — Urlaubs- und Abwesenheitsnachweis $year", size = 15, bold = true)
        y -= 18
        drawText(50, y, "Erstellt mit Feria am ${LocalDate.now()}", size = 9)
        y -= 10
        drawLine(50, y, 545, y)
        y -= 22

        // Employee metadata
        drawText(50, y, "Mitarbeitende(r): ${employee.fullName}", size = 11, bold = true)
        drawText(320, y, "Personalnummer: ${employee.employeeNumber.ifBlank { "-" }}", size = 10)
        y -= 16
        drawText(50, y, "Abteilung: ${employee.department.ifBlank { "-" }}", size = 10)
        drawText(320, y, "Feiertagsregion: ${employee.holidayRegion}", size = 10)
        y -= 16
        drawText(50, y, "Position: ${employee.role.ifBlank { "-" }}", size = 10)
        drawText(320, y, "Eintrittsdatum: ${employee.hireDate}", size = 10)
        y -= 24

        // Balance summary table
        drawText(50, y, "Urlaubskonto $year (gem. BUrlG)", size = 12, bold = true)
        y -= 8
        drawLine(50, y, 545, y)
        y -= 16

        val ledger = listOf(
            "Jahresanspruch" to fmt(balance.baseDaysTenths),
            "Übertrag Vorjahr (wirksam)" to fmt(balance.effectiveCarryoverTenths),
            "Korrekturen" to fmt(balance.adjustmentDaysTenths),
            "Genehmigter Urlaub verbraucht" to fmt(-balance.approvedVacationTenths),
            "Resturlaub aktuell" to fmt(balance.remainingTenths),
            "Geplanter Urlaub (offen)" to fmt(-balance.plannedVacationTenths),
            "Voraussichtlicher Resturlaub" to fmt(balance.projectedRemainingTenths),
            "Krankheitstage (genehmigt)" to fmt(balance.approvedSickTenths),
            "Überstundenabbau (genehmigt)" to fmt(balance.approvedCompTimeTenths),
        )
        ledger.forEachIndexed { idx, (label, value) ->
            val bold = idx == 4 || idx == 6
            drawText(55, y, label, size = 10, bold = bold)
            drawText(380, y, value, size = 10, bold = bold)
            y -= 15
        }

        y -= 14
        drawText(50, y, "Chronologische Abwesenheiten $year (${empAbsences.size})", size = 12, bold = true)
        y -= 8
        drawLine(50, y, 545, y)
        y -= 15

        // Table headers
        drawText(50, y, "Zeitraum", size = 9, bold = true)
        drawText(190, y, "Art", size = 9, bold = true)
        drawText(285, y, "Status", size = 9, bold = true)
        drawText(365, y, "Tage ($year)", size = 9, bold = true)
        drawText(435, y, "Notizen", size = 9, bold = true)
        y -= 6
        drawLine(50, y, 545, y)
        y -= 14

        for (abs in empAbsences.take(26)) {
            if (y < 110) break
            val calc = WorkdayCalculator.calculateForAbsence(abs, employee, holidays)
            val yearTenths = calc.tenthsByYear[year] ?: 0
            drawText(50, y, "${abs.startDate} bis ${abs.endDate}", size = 9)
            drawText(190, y, abs.type.name, size = 9)
            drawText(285, y, abs.status.name, size = 9)
            drawText(365, y, fmt(yearTenths), size = 9)
            val note = abs.notes.take(22)
            if (note.isNotBlank()) drawText(435, y, note, size = 9)
            y -= 14
        }

        // Signature line at bottom
        drawLine(50, 72, 240, 72)
        drawText(50, 58, "Datum / Unterschrift Arbeitgeber", size = 8)
        drawLine(320, 72, 545, 72)
        drawText(320, 58, "Datum / Unterschrift Mitarbeitende(r)", size = 8)

        val streamBytes = content.toString().toByteArray(StandardCharsets.ISO_8859_1)
        val pdfBytes = buildSinglePagePdf(streamBytes)

        target.parent?.let { Files.createDirectories(it) }
        Files.write(target, pdfBytes)
    }

    /**
     * Generates a formal German § 7 Abs. 3 BUrlG notice letter ("Hinweisobliegenheit" per BAG/EuGH)
     * informing the employee of their exact remaining vacation days and forfeiture deadline.
     */
    suspend fun exportBUrlGNoticePdf(
        target: Path,
        year: Int,
        employee: Employee,
        balance: EmployeeYearBalance,
        companyName: String,
    ) = withContext(Dispatchers.IO) {
        val content = StringBuilder()
        var y = 780

        fun fmt(tenths: Int): String {
            val abs = kotlin.math.abs(tenths)
            return "${abs / 10},${abs % 10} Arbeitstage"
        }

        fun drawText(x: Int, yPos: Int, text: String, size: Int = 10, bold: Boolean = false) {
            val font = if (bold) "F2" else "F1"
            content.append("BT /$font $size Tf $x $yPos Td (${escapePdf(text)}) Tj ET\n")
        }

        fun drawLine(x1: Int, y1: Int, x2: Int, y2: Int) {
            content.append("0.6 w 0.78 0.78 0.78 RG $x1 $y1 m $x2 $y2 l S\n")
        }

        val expiryInfo = balance.carryoverExpiresOn ?: "${year + 1}-03-31"

        drawText(55, y, companyName, size = 14, bold = true)
        y -= 16
        drawText(55, y, "Datum: ${LocalDate.now()}", size = 9)
        y -= 12
        drawLine(55, y, 540, y)
        y -= 30

        drawText(55, y, "An: ${employee.fullName} (Personalnr. ${employee.employeeNumber.ifBlank { "-" }}, ${employee.department.ifBlank { "-" }})", size = 11, bold = true)
        y -= 28

        drawText(55, y, "Mitteilung über Ihren offenen Resturlaub $year (§ 7 Abs. 3 BUrlG)", size = 13, bold = true)
        y -= 24

        val lines = listOf(
            "Sehr geehrte(r) ${employee.fullName},",
            "",
            "gemäß unserer gesetzlichen Hinweispflicht informieren wir Sie hiermit über Ihren aktuellen",
            "Urlaubsanspruch für das Kalenderjahr $year:",
            "",
            "  • Gesamturlaubsanspruch $year:          ${fmt(balance.totalEntitlementTenths)}",
            "  • Davon bereits genehmigt / genommen:    ${fmt(balance.approvedVacationTenths)}",
            "  • Davon aktuell geplant (beantragt):     ${fmt(balance.plannedVacationTenths)}",
            "  • Aktuell noch offener Resturlaub:       ${fmt(balance.remainingTenths.coerceAtLeast(0))}",
            "",
            "Wir bitten Sie, Ihren noch offenen Urlaub rechtzeitig im laufenden Kalenderjahr $year",
            "zu beantragen und zu nehmen.",
            "",
            "Wichtiger rechtlicher Hinweis (§ 7 Abs. 3 BUrlG):",
            "Sofern Sie Ihren offenen Urlaub nicht bis zum 31.12.$year (bzw. bei Vorliegen",
            "dringender betrieblicher oder persönlicher Übertragungsgründe spätestens bis zum",
            "$expiryInfo) in Anspruch nehmen, verfällt der nicht genommene Urlaubsanspruch",
            "mit Ablauf der jeweiligen Frist ersatzlos.",
            "",
            "Bitte reichen Sie Ihre Urlaubsplanung zeitnah bei der Geschäftsleitung / Personalstelle ein.",
            "",
            "Mit freundlichen Grüßen",
            companyName,
        )

        lines.forEach { line ->
            val bold = line.startsWith("Wichtiger") || line.contains("Aktuell noch offener")
            drawText(55, y, line, size = 10, bold = bold)
            y -= 16
        }

        drawLine(55, 110, 260, 110)
        drawText(55, 96, "Datum / Unterschrift Arbeitgeber", size = 8)
        drawLine(320, 110, 540, 110)
        drawText(320, 96, "Kenntnis genommen (Datum / Unterschrift)", size = 8)

        val streamBytes = content.toString().toByteArray(StandardCharsets.ISO_8859_1)
        val pdfBytes = buildSinglePagePdf(streamBytes)

        target.parent?.let { Files.createDirectories(it) }
        Files.write(target, pdfBytes)
    }

    private fun escapePdf(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '(' -> sb.append("\\(")
                ')' -> sb.append("\\)")
                '—', '–' -> sb.append('-')
                '→' -> sb.append("->")
                else -> if (ch.code <= 255) sb.append(ch) else sb.append('?')
            }
        }
        return sb.toString()
    }

    private fun buildSinglePagePdf(contentStream: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()

        fun writeAscii(s: String) = out.write(s.toByteArray(StandardCharsets.ISO_8859_1))
        fun startObj(id: Int) {
            offsets += out.size()
            writeAscii("$id 0 obj\n")
        }

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        startObj(1)
        writeAscii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        startObj(2)
        writeAscii("<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")

        startObj(3)
        writeAscii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n")

        startObj(4)
        writeAscii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n")

        startObj(5)
        writeAscii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n")

        startObj(6)
        writeAscii("<< /Length ${contentStream.size} >>\nstream\n")
        out.write(contentStream)
        writeAscii("\nendstream\nendobj\n")

        val xrefStart = out.size()
        writeAscii("xref\n0 ${offsets.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (off in offsets) {
            writeAscii(String.format("%010d 00000 n \n", off))
        }
        writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        return out.toByteArray()
    }
}
