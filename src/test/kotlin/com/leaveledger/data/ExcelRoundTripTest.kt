package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.BalanceEngine
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.WorkDaysMask
import kotlinx.coroutines.test.runTest
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.FileOutputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExcelRoundTripTest {

    @Test
    fun `exports annual, monthly, statement xlsx and csv and imports xlsx with dry-run validation`() = runTest {
        val tempDir = Files.createTempDirectory("leaveledger-excel-test")
        try {
            val emp = Employee(
                id = 1L,
                employeeNumber = "E-001",
                firstName = "Anna",
                lastName = "Müller",
                department = "Engineering",
                holidayRegion = "DE",
                hireDate = "2024-01-01",
            )
            val ent = Entitlement(employeeId = 1L, year = 2026, baseDaysTenths = 300, carryoverDaysTenths = 20)
            val abs = Absence(
                id = 1L,
                employeeId = 1L,
                type = AbsenceType.VACATION,
                status = AbsenceStatus.APPROVED,
                startDate = "2026-07-06",
                endDate = "2026-07-10",
                notes = "Summer",
            )
            val holidays = HolidayPresets.germanFederal(2026, "DE")
            val balance = BalanceEngine.calculateBalance(emp, 2026, ent, listOf(abs), holidays, AppSettings())

            // 1. Export Annual, Monthly, Statement, CSV
            val annualPath = tempDir.resolve("annual.xlsx")
            val monthlyPath = tempDir.resolve("monthly.xlsx")
            val statementPath = tempDir.resolve("statement.xlsx")
            val accrualPath = tempDir.resolve("accrual.xlsx")
            val pdfPath = tempDir.resolve("statement.pdf")
            val noticePdfPath = tempDir.resolve("burlg-notice.pdf")
            val datevPath = tempDir.resolve("datev.csv")
            val icsPath = tempDir.resolve("team.ics")
            val csvPath = tempDir.resolve("absences.csv")

            ExcelService.exportAnnualSummary(annualPath, 2026, listOf(emp), mapOf(1L to balance), "Acme GmbH")
            ExcelService.exportMonthlyReport(monthlyPath, 2026, 7, listOf(emp), listOf(abs), holidays, "Acme GmbH")
            ExcelService.exportEmployeeStatement(statementPath, 2026, emp, balance, listOf(abs), holidays, "Acme GmbH")
            ExcelService.exportVacationAccrualReport(accrualPath, 2026, listOf(emp), mapOf(1L to balance), "Acme GmbH")
            PdfStatementExporter.exportEmployeeStatementPdf(pdfPath, 2026, emp, balance, listOf(abs), holidays, "Acme GmbH")
            PdfStatementExporter.exportBUrlGNoticePdf(noticePdfPath, 2026, emp, balance, "Acme GmbH")
            DatevAndIcsExporter.exportDatevMonthlyCsv(datevPath, 2026, 7, listOf(emp), listOf(abs), holidays)
            DatevAndIcsExporter.exportIcsCalendar(icsPath, 2026, listOf(emp), listOf(abs), "Acme GmbH")
            ExcelService.exportAbsencesCsv(csvPath, 2026, listOf(emp), listOf(abs), holidays)

            assertTrue(Files.size(annualPath) > 0)
            assertTrue(Files.size(monthlyPath) > 0)
            assertTrue(Files.size(statementPath) > 0)
            assertTrue(Files.size(accrualPath) > 0)
            assertTrue(Files.readString(pdfPath, java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-1.4"))
            assertTrue(Files.readString(noticePdfPath, java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-1.4"))
            assertTrue(Files.readString(datevPath).contains("Fehlzeitenschluessel"))
            assertTrue(Files.readString(icsPath).contains("BEGIN:VCALENDAR"))
            val csvText = Files.readString(csvPath)
            assertTrue(csvText.contains("Anna Müller"))
            assertTrue(csvText.contains("5.0"))

            // 2. Create sample import workbook (with 1 valid employee + 1 invalid missing last name)
            val importFile = tempDir.resolve("legacy-import.xlsx")
            XSSFWorkbook().use { wb ->
                val sh = wb.createSheet("Staff")
                sh.createRow(0).apply {
                    createCell(0).setCellValue("PersNr")
                    createCell(1).setCellValue("Vorname")
                    createCell(2).setCellValue("Nachname")
                    createCell(3).setCellValue("Abteilung")
                    createCell(4).setCellValue("Urlaub")
                }
                sh.createRow(1).apply {
                    createCell(0).setCellValue("E-200")
                    createCell(1).setCellValue("Lukas")
                    createCell(2).setCellValue("Weber")
                    createCell(3).setCellValue("Product")
                    createCell(4).setCellValue(28.5)
                }
                sh.createRow(2).apply {
                    createCell(0).setCellValue("E-201")
                    createCell(1).setCellValue("IncompleteOnlyFirst")
                }
                FileOutputStream(importFile.toFile()).use { wb.write(it) }
            }

            val preview = ExcelService.inspectWorkbook(importFile)
            assertEquals(1, preview.sheets.size)
            assertEquals(2, preview.sheets.first().totalDataRows)

            val dryRun = ExcelService.dryRunEmployees(
                file = importFile,
                sheetName = "Staff",
                mapping = EmployeeColumnMapping(
                    employeeNumberCol = 0,
                    firstNameCol = 1,
                    lastNameCol = 2,
                    departmentCol = 3,
                    baseDaysCol = 4,
                ),
                activeYear = 2026,
                defaultRegion = "DE",
                defaultWorkDaysMask = WorkDaysMask.MON_TO_FRI,
            )
            assertEquals(1, dryRun.validRows.size)
            assertEquals(1, dryRun.skippedRows.size)
            assertEquals("Lukas Weber", dryRun.validRows.first().first.fullName)
            assertEquals(285, dryRun.validRows.first().second?.baseDaysTenths)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
