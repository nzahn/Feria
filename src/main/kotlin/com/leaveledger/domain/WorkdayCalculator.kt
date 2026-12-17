package com.leaveledger.domain

import java.time.LocalDate
import java.time.format.DateTimeParseException

data class DayCalculationResult(
    val totalTenths: Int,
    val tenthsByYear: Map<Int, Int>,
    val calendarDays: Int,
    val excludedNonWorkingDays: Int,
    val excludedFullHolidayDays: Int,
    val excludedHalfHolidayCount: Int,
    val excludedStartEndHalfDays: Int,
)

object WorkdayCalculator {

    fun parseIsoDateOrNull(iso: String?): LocalDate? {
        if (iso.isNullOrBlank()) return null
        return try {
            LocalDate.parse(iso.trim())
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun calculate(
        startDateIso: String,
        endDateIso: String,
        startHalfDay: Boolean,
        endHalfDay: Boolean,
        workDaysMask: Int,
        holidayRegion: String,
        holidays: List<Holiday>,
    ): DayCalculationResult {
        val start = parseIsoDateOrNull(startDateIso)
            ?: return DayCalculationResult(0, emptyMap(), 0, 0, 0, 0, 0)
        val end = parseIsoDateOrNull(endDateIso)
            ?: return DayCalculationResult(0, emptyMap(), 0, 0, 0, 0, 0)
        if (end.isBefore(start)) {
            return DayCalculationResult(0, emptyMap(), 0, 0, 0, 0, 0)
        }

        // Index holidays for the employee's region: date -> isFullHoliday (true = full, false = half)
        val holidayMap = mutableMapOf<LocalDate, Boolean>()
        for (h in holidays) {
            if (!h.regionCode.equals(holidayRegion, ignoreCase = true)) continue
            val d = parseIsoDateOrNull(h.date) ?: continue
            val isFull = !h.isHalfDay
            val existing = holidayMap[d]
            // Full holiday dominates half-day holiday if multiple entries exist on same date
            if (existing == null || isFull) {
                holidayMap[d] = isFull
            }
        }

        val tenthsByYear = linkedMapOf<Int, Int>()
        var totalTenths = 0
        var calendarDays = 0
        var excludedNonWorking = 0
        var excludedFullHolidays = 0
        var excludedHalfHolidays = 0
        var excludedHalfBounds = 0

        val isSingleDay = start == end
        var current = start
        while (!current.isAfter(end)) {
            calendarDays++
            if (!WorkDaysMask.worksOn(workDaysMask, current.dayOfWeek)) {
                excludedNonWorking++
                current = current.plusDays(1)
                continue
            }

            var dayTenths = 10
            val holidayFull = holidayMap[current]
            if (holidayFull == true) {
                dayTenths = 0
                excludedFullHolidays++
            } else if (holidayFull == false) {
                dayTenths = 5
                excludedHalfHolidays++
            }

            if (dayTenths > 0) {
                if (isSingleDay) {
                    if (startHalfDay || endHalfDay) {
                        if (dayTenths > 5) {
                            dayTenths = 5
                            excludedHalfBounds++
                        }
                    }
                } else {
                    if (current == start && startHalfDay && dayTenths > 5) {
                        dayTenths = 5
                        excludedHalfBounds++
                    }
                    if (current == end && endHalfDay && dayTenths > 5) {
                        dayTenths = 5
                        excludedHalfBounds++
                    }
                }
            }

            if (dayTenths > 0) {
                totalTenths += dayTenths
                tenthsByYear[current.year] = (tenthsByYear[current.year] ?: 0) + dayTenths
            }
            current = current.plusDays(1)
        }

        return DayCalculationResult(
            totalTenths = totalTenths,
            tenthsByYear = tenthsByYear,
            calendarDays = calendarDays,
            excludedNonWorkingDays = excludedNonWorking,
            excludedFullHolidayDays = excludedFullHolidays,
            excludedHalfHolidayCount = excludedHalfHolidays,
            excludedStartEndHalfDays = excludedHalfBounds,
        )
    }

    fun calculateForAbsence(
        absence: Absence,
        employee: Employee,
        holidays: List<Holiday>,
    ): DayCalculationResult = calculate(
        startDateIso = absence.startDate,
        endDateIso = absence.endDate,
        startHalfDay = absence.startHalfDay,
        endHalfDay = absence.endHalfDay,
        workDaysMask = employee.workDaysMask,
        holidayRegion = employee.holidayRegion,
        holidays = holidays,
    )

    /**
     * Calculates working days within a clamped date sub-range (e.g., up to carryover expiry date).
     */
    fun calculateClamped(
        absence: Absence,
        employee: Employee,
        holidays: List<Holiday>,
        clampStart: LocalDate,
        clampEnd: LocalDate,
    ): Int {
        val start = parseIsoDateOrNull(absence.startDate) ?: return 0
        val end = parseIsoDateOrNull(absence.endDate) ?: return 0
        if (end.isBefore(clampStart) || start.isAfter(clampEnd)) return 0

        val effectiveStart = if (start.isBefore(clampStart)) clampStart else start
        val effectiveEnd = if (end.isAfter(clampEnd)) clampEnd else end
        val effectiveStartHalf = if (effectiveStart == start) absence.startHalfDay else false
        val effectiveEndHalf = if (effectiveEnd == end) absence.endHalfDay else false

        return calculate(
            startDateIso = effectiveStart.toString(),
            endDateIso = effectiveEnd.toString(),
            startHalfDay = effectiveStartHalf,
            endHalfDay = effectiveEndHalf,
            workDaysMask = employee.workDaysMask,
            holidayRegion = employee.holidayRegion,
            holidays = holidays,
        ).totalTenths
    }

    /**
     * Finds German "Brückentage" (bridge days) in [year] for [regionCode]:
     * a Monday whose Tuesday is a full public holiday, or a Friday whose Thursday is a full public holiday.
     */
    fun findBridgeDays(year: Int, regionCode: String, holidays: List<Holiday>): Set<LocalDate> {
        val fullHolidays = holidays
            .filter { !it.isHalfDay && it.regionCode.equals(regionCode, ignoreCase = true) && it.date.startsWith("$year") }
            .mapNotNull { parseIsoDateOrNull(it.date) }
            .toSet()

        val result = mutableSetOf<LocalDate>()
        for (h in fullHolidays) {
            when (h.dayOfWeek) {
                java.time.DayOfWeek.TUESDAY -> {
                    val mon = h.minusDays(1)
                    if (mon.year == year && mon !in fullHolidays) result += mon
                }
                java.time.DayOfWeek.THURSDAY -> {
                    val fri = h.plusDays(1)
                    if (fri.year == year && fri !in fullHolidays) result += fri
                }
                else -> Unit
            }
        }
        return result
    }
}
