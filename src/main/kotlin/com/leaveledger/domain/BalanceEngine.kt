package com.leaveledger.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class EmployeeYearBalance(
    val employeeId: Long,
    val year: Int,
    val baseDaysTenths: Int,
    val carryoverDaysTenths: Int,
    val effectiveCarryoverTenths: Int,
    val expiredCarryoverTenths: Int,
    val carryoverExpiresOn: String?,
    val carryoverExpiringWarning: Boolean,
    val adjustmentDaysTenths: Int,
    val approvedVacationTenths: Int,
    val plannedVacationTenths: Int,
    val remainingTenths: Int,
    val projectedRemainingTenths: Int,
    val approvedSickTenths: Int,
    val approvedCompTimeTenths: Int,
    val approvedOtherTenths: Int,
) {
    val totalEntitlementTenths: Int
        get() = baseDaysTenths + effectiveCarryoverTenths + adjustmentDaysTenths
}

object BalanceEngine {

    fun calculateBalance(
        employee: Employee,
        year: Int,
        entitlement: Entitlement?,
        absences: List<Absence>,
        holidays: List<Holiday>,
        settings: AppSettings,
        referenceDate: LocalDate = LocalDate.now(),
    ): EmployeeYearBalance {
        val base = entitlement?.baseDaysTenths ?: settings.defaultBaseDaysTenths
        val carryover = entitlement?.carryoverDaysTenths ?: 0
        val adjustment = entitlement?.adjustmentDaysTenths ?: 0
        val expiryIso = entitlement?.carryoverExpiresOn
            ?: if (carryover > 0 && settings.defaultCarryoverExpiryMonthDay.isNotBlank()) {
                "$year-${settings.defaultCarryoverExpiryMonthDay}"
            } else {
                null
            }
        val expiryDate = WorkdayCalculator.parseIsoDateOrNull(expiryIso)

        val employeeAbsences = absences.filter { it.employeeId == employee.id && it.status.isActive }

        var approvedVacation = 0
        var plannedVacation = 0
        var approvedSick = 0
        var approvedComp = 0
        var approvedOther = 0
        var approvedVacationBeforeExpiry = 0

        val yearStart = LocalDate.of(year, 1, 1)

        for (absence in employeeAbsences) {
            val calc = WorkdayCalculator.calculateForAbsence(absence, employee, holidays)
            val yearTenths = calc.tenthsByYear[year] ?: 0
            if (yearTenths == 0) continue

            if (absence.type.deductsFromVacation) {
                when (absence.status) {
                    AbsenceStatus.APPROVED -> {
                        approvedVacation += yearTenths
                        if (expiryDate != null && !expiryDate.isBefore(yearStart)) {
                            approvedVacationBeforeExpiry += WorkdayCalculator.calculateClamped(
                                absence = absence,
                                employee = employee,
                                holidays = holidays,
                                clampStart = yearStart,
                                clampEnd = expiryDate,
                            )
                        }
                    }
                    AbsenceStatus.PLANNED -> plannedVacation += yearTenths
                    else -> Unit
                }
            } else if (absence.status == AbsenceStatus.APPROVED) {
                when (absence.type) {
                    AbsenceType.SICK -> approvedSick += yearTenths
                    AbsenceType.COMP_TIME -> approvedComp += yearTenths
                    else -> approvedOther += yearTenths
                }
            }
        }

        val unusedCarryoverByExpiry = max(0, carryover - approvedVacationBeforeExpiry)
        val isPastExpiry = expiryDate != null && referenceDate.isAfter(expiryDate)
        val expiredCarryover = if (settings.enforceCarryoverExpiry && isPastExpiry) {
            unusedCarryoverByExpiry
        } else {
            0
        }
        val effectiveCarryover = carryover - expiredCarryover

        val carryoverWarning = if (carryover > 0 && expiryDate != null && unusedCarryoverByExpiry > 0) {
            val daysUntilExpiry = ChronoUnit.DAYS.between(referenceDate, expiryDate)
            daysUntilExpiry in 0..45 || (!settings.enforceCarryoverExpiry && daysUntilExpiry < 0)
        } else {
            false
        }

        val remaining = base + effectiveCarryover + adjustment - approvedVacation
        val projectedRemaining = remaining - plannedVacation

        return EmployeeYearBalance(
            employeeId = employee.id,
            year = year,
            baseDaysTenths = base,
            carryoverDaysTenths = carryover,
            effectiveCarryoverTenths = effectiveCarryover,
            expiredCarryoverTenths = expiredCarryover,
            carryoverExpiresOn = expiryIso,
            carryoverExpiringWarning = carryoverWarning,
            adjustmentDaysTenths = adjustment,
            approvedVacationTenths = approvedVacation,
            plannedVacationTenths = plannedVacation,
            remainingTenths = remaining,
            projectedRemainingTenths = projectedRemaining,
            approvedSickTenths = approvedSick,
            approvedCompTimeTenths = approvedComp,
            approvedOtherTenths = approvedOther,
        )
    }

    /**
     * Statutory minimum annual vacation in tenths of a day according to § 3 BUrlG
     * (24 working days on a 6-day week = 20 days on a 5-day week, scaled by weekly workdays).
     */
    fun statutoryMinimumVacationTenths(workDaysMask: Int): Int {
        val workDaysPerWeek = WorkDaysMask.activeDaysCount(workDaysMask).coerceIn(0, 6)
        // 24 Werktage / 6 * workDaysPerWeek = 4 * workDaysPerWeek full days = 40 * workDaysPerWeek tenths
        return workDaysPerWeek * 40
    }

    /**
     * Suggests a pro-rata annual entitlement in tenths of a day according to German § 5 BUrlG:
     * - Full calendar months employed in [year] count as 1/12 each.
     * - Fractions >= 0.5 day are rounded UP to full days (§ 5 Abs. 2 BUrlG).
     * Always overridable by the user.
     */
    fun suggestProRataTenths(
        fullYearBaseTenths: Int,
        year: Int,
        hireDateIso: String?,
        exitDateIso: String?,
    ): Int {
        val yearStart = LocalDate.of(year, 1, 1)
        val yearEnd = LocalDate.of(year, 12, 31)
        val hire = WorkdayCalculator.parseIsoDateOrNull(hireDateIso) ?: yearStart
        val exit = WorkdayCalculator.parseIsoDateOrNull(exitDateIso) ?: yearEnd

        val effectiveStart = if (hire.isAfter(yearStart)) hire else yearStart
        val effectiveEnd = if (exit.isBefore(yearEnd)) exit else yearEnd

        if (effectiveEnd.isBefore(effectiveStart)) return 0
        if (effectiveStart == yearStart && effectiveEnd == yearEnd) return fullYearBaseTenths

        // Count full employment months per § 5 Abs. 1 BUrlG
        var fullMonths = 0
        var cursor = effectiveStart
        while (!cursor.plusMonths(1).minusDays(1).isAfter(effectiveEnd)) {
            fullMonths++
            cursor = cursor.plusMonths(1)
        }
        val rawTenths = (fullYearBaseTenths.toDouble() * fullMonths / 12.0)
        val wholeDays = (rawTenths / 10.0).toInt()
        val fractionTenths = rawTenths - (wholeDays * 10.0)
        // § 5 Abs. 2 BUrlG: fractions >= 0.5 day (5 tenths) are rounded UP to the next full day
        val resultTenths = if (fractionTenths >= 5.0) {
            (wholeDays + 1) * 10
        } else {
            (rawTenths / 5.0).roundToInt() * 5
        }
        return min(fullYearBaseTenths, max(0, resultTenths))
    }

    /**
     * Mid-year schedule change ("Etappenberechnung" per EuGH / BAG case law):
     * Splits [year] at [changeDateIso] into Phase 1 (oldDaysPerWeek) and Phase 2 (newDaysPerWeek),
     * scaling [fullTimeBaseTenths] (for 5-day full-time) proportionally and rounding >= 0.5 up (§ 5 Abs. 2 BUrlG).
     */
    fun calculateScheduleChangeEntitlementTenths(
        fullTimeBaseTenths: Int,
        oldDaysPerWeek: Int,
        newDaysPerWeek: Int,
        year: Int,
        changeDateIso: String,
    ): Int {
        val changeDate = WorkdayCalculator.parseIsoDateOrNull(changeDateIso) ?: return fullTimeBaseTenths
        val yearStart = LocalDate.of(year, 1, 1)
        val yearEnd = LocalDate.of(year, 12, 31)
        if (!changeDate.isAfter(yearStart)) {
            return ((fullTimeBaseTenths.toDouble() * newDaysPerWeek / 5.0) / 5.0).roundToInt() * 5
        }
        if (changeDate.isAfter(yearEnd)) {
            return ((fullTimeBaseTenths.toDouble() * oldDaysPerWeek / 5.0) / 5.0).roundToInt() * 5
        }
        val monthsPhase1 = (changeDate.monthValue - 1).coerceIn(0, 12)
        val monthsPhase2 = 12 - monthsPhase1
        val phase1Annual = fullTimeBaseTenths.toDouble() * oldDaysPerWeek / 5.0
        val phase2Annual = fullTimeBaseTenths.toDouble() * newDaysPerWeek / 5.0
        val rawTenths = (phase1Annual * monthsPhase1 / 12.0) + (phase2Annual * monthsPhase2 / 12.0)
        val whole = (rawTenths / 10.0).toInt()
        val frac = rawTenths - (whole * 10.0)
        return if (frac >= 5.0) (whole + 1) * 10 else (rawTenths / 5.0).roundToInt() * 5
    }

    data class DepartmentSummaryStats(
        val department: String,
        val headcount: Int,
        val totalEntitlementTenths: Int,
        val approvedVacationTenths: Int,
        val approvedSickTenths: Int,
        val sickRatePercent: Double,
        val vacationUtilizationPercent: Double,
    )

    fun calculateDepartmentStats(
        employees: List<Employee>,
        balances: Map<Long, EmployeeYearBalance>,
    ): List<DepartmentSummaryStats> {
        val active = employees.filter { it.isActive }
        val grouped = active.groupBy { it.department.ifBlank { "Allgemein" } }
        return grouped.entries.sortedBy { it.key }.map { (dept, members) ->
            var totalEnt = 0
            var totalVac = 0
            var totalSick = 0
            var annualWorkDaysTenths = 0
            for (m in members) {
                val b = balances[m.id]
                if (b != null) {
                    totalEnt += b.totalEntitlementTenths
                    totalVac += b.approvedVacationTenths
                    totalSick += b.approvedSickTenths
                }
                // Approx 50 working weeks * activeDaysCount * 10 tenths
                annualWorkDaysTenths += WorkDaysMask.activeDaysCount(m.workDaysMask) * 500
            }
            val sickPct = if (annualWorkDaysTenths > 0) (totalSick * 100.0 / annualWorkDaysTenths) else 0.0
            val vacPct = if (totalEnt > 0) (totalVac * 100.0 / totalEnt) else 0.0
            DepartmentSummaryStats(
                department = dept,
                headcount = members.size,
                totalEntitlementTenths = totalEnt,
                approvedVacationTenths = totalVac,
                approvedSickTenths = totalSick,
                sickRatePercent = sickPct,
                vacationUtilizationPercent = vacPct,
            )
        }
    }
}
