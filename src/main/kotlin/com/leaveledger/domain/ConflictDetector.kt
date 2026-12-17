package com.leaveledger.domain

import java.time.LocalDate

data class DepartmentOverlapWarning(
    val department: String,
    val date: LocalDate,
    val concurrentCount: Int,
    val employeeNames: List<String>,
)

data class AbsenceValidationResult(
    val calculation: DayCalculationResult,
    val overlappingAbsences: List<Absence>,
    val departmentWarnings: List<DepartmentOverlapWarning>,
    val deputyConflicts: List<Absence> = emptyList(),
    val blackoutConflicts: List<BlackoutPeriod> = emptyList(),
    val dateOrderError: Boolean,
) {
    val hasBlockingErrors: Boolean
        get() = dateOrderError || overlappingAbsences.isNotEmpty()
}

object ConflictDetector {

    fun overlaps(a: Absence, b: Absence): Boolean {
        val aStart = WorkdayCalculator.parseIsoDateOrNull(a.startDate) ?: return false
        val aEnd = WorkdayCalculator.parseIsoDateOrNull(a.endDate) ?: return false
        val bStart = WorkdayCalculator.parseIsoDateOrNull(b.startDate) ?: return false
        val bEnd = WorkdayCalculator.parseIsoDateOrNull(b.endDate) ?: return false

        if (aEnd.isBefore(bStart) || bEnd.isBefore(aStart)) return false

        // Allow complementary single-day half-day entries (one AM [endHalfDay], one PM [startHalfDay])
        if (aStart == aEnd && bStart == bEnd && aStart == bStart) {
            val aIsAmOnly = a.endHalfDay && !a.startHalfDay
            val aIsPmOnly = a.startHalfDay && !a.endHalfDay
            val bIsAmOnly = b.endHalfDay && !b.startHalfDay
            val bIsPmOnly = b.startHalfDay && !b.endHalfDay
            if ((aIsAmOnly && bIsPmOnly) || (aIsPmOnly && bIsAmOnly)) {
                return false
            }
        }
        return true
    }

    fun findOverlappingAbsences(
        candidate: Absence,
        existingAbsences: List<Absence>,
    ): List<Absence> {
        if (!candidate.status.isActive) return emptyList()
        return existingAbsences.filter { other ->
            other.id != candidate.id &&
                other.employeeId == candidate.employeeId &&
                other.status.isActive &&
                overlaps(candidate, other)
        }
    }

    fun findDepartmentConcurrencyWarnings(
        candidate: Absence,
        employee: Employee,
        allEmployees: List<Employee>,
        existingAbsences: List<Absence>,
        threshold: Int,
    ): List<DepartmentOverlapWarning> {
        if (!candidate.status.isActive || threshold <= 1 || employee.department.isBlank()) {
            return emptyList()
        }
        val start = WorkdayCalculator.parseIsoDateOrNull(candidate.startDate) ?: return emptyList()
        val end = WorkdayCalculator.parseIsoDateOrNull(candidate.endDate) ?: return emptyList()
        if (end.isBefore(start)) return emptyList()

        val deptEmployees = allEmployees
            .filter { it.isActive && it.department.equals(employee.department, ignoreCase = true) }
            .associateBy { it.id }

        val deptAbsences = existingAbsences
            .filter { it.id != candidate.id && it.status.isActive && it.employeeId in deptEmployees } + candidate

        val warnings = mutableListOf<DepartmentOverlapWarning>()
        var d = start
        while (!d.isAfter(end)) {
            val iso = d.toString()
            val absentEmpIds = deptAbsences
                .filter { it.startDate <= iso && it.endDate >= iso }
                .map { it.employeeId }
                .distinct()

            if (absentEmpIds.size >= threshold) {
                warnings += DepartmentOverlapWarning(
                    department = employee.department,
                    date = d,
                    concurrentCount = absentEmpIds.size,
                    employeeNames = absentEmpIds.mapNotNull { deptEmployees[it]?.fullName },
                )
            }
            d = d.plusDays(1)
        }
        return warnings
    }

    fun findDeputyConflicts(
        candidate: Absence,
        existingAbsences: List<Absence>,
    ): List<Absence> {
        val deputyId = candidate.deputyEmployeeId ?: return emptyList()
        if (!candidate.status.isActive) return emptyList()
        return existingAbsences.filter { other ->
            other.employeeId == deputyId &&
                other.status.isActive &&
                overlaps(candidate, other)
        }
    }

    fun findBlackoutConflicts(
        candidate: Absence,
        employee: Employee,
        blackoutPeriods: List<BlackoutPeriod>,
    ): List<BlackoutPeriod> {
        if (!candidate.status.isActive || candidate.type != AbsenceType.VACATION) return emptyList()
        return blackoutPeriods.filter { bp ->
            val deptMatches = bp.department.isNullOrBlank() ||
                bp.department.equals(employee.department, ignoreCase = true)
            deptMatches && candidate.startDate <= bp.endDate && bp.startDate <= candidate.endDate
        }
    }

    fun validateAbsence(
        candidate: Absence,
        employee: Employee,
        allEmployees: List<Employee>,
        existingAbsences: List<Absence>,
        holidays: List<Holiday>,
        settings: AppSettings,
        blackoutPeriods: List<BlackoutPeriod> = emptyList(),
    ): AbsenceValidationResult {
        val start = WorkdayCalculator.parseIsoDateOrNull(candidate.startDate)
        val end = WorkdayCalculator.parseIsoDateOrNull(candidate.endDate)
        val dateError = start == null || end == null || end.isBefore(start)

        val calc = if (dateError) {
            DayCalculationResult(0, emptyMap(), 0, 0, 0, 0, 0)
        } else {
            WorkdayCalculator.calculateForAbsence(candidate, employee, holidays)
        }

        val overlapping = if (dateError) emptyList() else findOverlappingAbsences(candidate, existingAbsences)
        val deptWarnings = if (dateError) {
            emptyList()
        } else {
            findDepartmentConcurrencyWarnings(
                candidate = candidate,
                employee = employee,
                allEmployees = allEmployees,
                existingAbsences = existingAbsences,
                threshold = settings.deptWarningThreshold,
            )
        }
        val deputyConflicts = if (dateError) emptyList() else findDeputyConflicts(candidate, existingAbsences)
        val blackoutConflicts = if (dateError) emptyList() else findBlackoutConflicts(candidate, employee, blackoutPeriods)

        return AbsenceValidationResult(
            calculation = calc,
            overlappingAbsences = overlapping,
            departmentWarnings = deptWarnings,
            deputyConflicts = deputyConflicts,
            blackoutConflicts = blackoutConflicts,
            dateOrderError = dateError,
        )
    }
}
