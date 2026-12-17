package com.leaveledger.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConflictDetectorTest {

    private val emp1 = Employee(id = 1, firstName = "Anna", lastName = "Müller", department = "Engineering")
    private val emp2 = Employee(id = 2, firstName = "Lukas", lastName = "Weber", department = "Engineering")

    @Test
    fun `detects overlapping active absences and ignores cancelled`() {
        val existing = listOf(
            Absence(id = 10, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-06-10", endDate = "2026-06-12"),
            Absence(id = 11, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.CANCELLED, startDate = "2026-06-15", endDate = "2026-06-17"),
        )
        val overlappingCandidate = Absence(id = 0, employeeId = 1, type = AbsenceType.SICK, status = AbsenceStatus.PLANNED, startDate = "2026-06-12", endDate = "2026-06-14")
        assertEquals(1, ConflictDetector.findOverlappingAbsences(overlappingCandidate, existing).size)

        val nonOverlapping = Absence(id = 0, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.PLANNED, startDate = "2026-06-15", endDate = "2026-06-16")
        assertTrue(ConflictDetector.findOverlappingAbsences(nonOverlapping, existing).isEmpty())
    }

    @Test
    fun `allows complementary AM and PM single-day half-day entries`() {
        val am = Absence(id = 1, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-06-10", endDate = "2026-06-10", startHalfDay = false, endHalfDay = true)
        val pm = Absence(id = 2, employeeId = 1, type = AbsenceType.COMP_TIME, status = AbsenceStatus.PLANNED, startDate = "2026-06-10", endDate = "2026-06-10", startHalfDay = true, endHalfDay = false)
        assertFalse(ConflictDetector.overlaps(am, pm))
    }

    @Test
    fun `warns when department concurrency threshold is reached`() {
        val existing = listOf(
            Absence(id = 10, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-07-13", endDate = "2026-07-17"),
        )
        val candidate = Absence(id = 0, employeeId = 2, type = AbsenceType.VACATION, status = AbsenceStatus.PLANNED, startDate = "2026-07-15", endDate = "2026-07-16")
        val warnings = ConflictDetector.findDepartmentConcurrencyWarnings(
            candidate = candidate,
            employee = emp2,
            allEmployees = listOf(emp1, emp2),
            existingAbsences = existing,
            threshold = 2,
        )
        assertEquals(2, warnings.size) // July 15 and July 16
        assertEquals(2, warnings.first().concurrentCount)
    }
}
