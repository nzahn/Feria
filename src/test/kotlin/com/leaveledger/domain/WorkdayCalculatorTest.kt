package com.leaveledger.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class WorkdayCalculatorTest {

    @Test
    fun `excludes weekends for full-time Mon-Fri employee`() {
        // 2026-06-08 (Mon) to 2026-06-14 (Sun) -> 5 working days (50 tenths)
        val result = WorkdayCalculator.calculate(
            startDateIso = "2026-06-08",
            endDateIso = "2026-06-14",
            startHalfDay = false,
            endHalfDay = false,
            workDaysMask = WorkDaysMask.MON_TO_FRI,
            holidayRegion = "DE",
            holidays = emptyList(),
        )
        assertEquals(50, result.totalTenths)
        assertEquals(7, result.calendarDays)
        assertEquals(2, result.excludedNonWorkingDays)
        assertEquals(mapOf(2026 to 50), result.tenthsByYear)
    }

    @Test
    fun `respects part-time working days mask`() {
        // Part-time Mon/Tue/Wed only (mask = 1 + 2 + 4 = 7) over full Mon-Fri week
        val mask = WorkDaysMask.MON or WorkDaysMask.TUE or WorkDaysMask.WED
        val result = WorkdayCalculator.calculate(
            startDateIso = "2026-06-08",
            endDateIso = "2026-06-12",
            startHalfDay = false,
            endHalfDay = false,
            workDaysMask = mask,
            holidayRegion = "DE",
            holidays = emptyList(),
        )
        assertEquals(30, result.totalTenths)
        assertEquals(2, result.excludedNonWorkingDays)
    }

    @Test
    fun `excludes full holidays and deducts half for half-day holidays matching employee region`() {
        val holidays = listOf(
            Holiday(date = "2026-12-24", name = "Heiligabend", regionCode = "DE", isHalfDay = true),
            Holiday(date = "2026-12-25", name = "1. Weihnachtstag", regionCode = "DE", isHalfDay = false),
            Holiday(date = "2026-12-26", name = "2. Weihnachtstag", regionCode = "DE", isHalfDay = false),
            // Different region should NOT apply to DE employee
            Holiday(date = "2026-12-23", name = "Regional Day", regionCode = "DE-BY", isHalfDay = false),
        )
        // 2026-12-23 (Wed: 1.0) + 2026-12-24 (Thu half-holiday: 0.5) + 2026-12-25 (Fri full holiday: 0.0) + 2026-12-26 (Sat weekend: 0.0)
        val result = WorkdayCalculator.calculate(
            startDateIso = "2026-12-23",
            endDateIso = "2026-12-26",
            startHalfDay = false,
            endHalfDay = false,
            workDaysMask = WorkDaysMask.MON_TO_FRI,
            holidayRegion = "DE",
            holidays = holidays,
        )
        assertEquals(15, result.totalTenths)
        assertEquals(1, result.excludedFullHolidayDays)
        assertEquals(1, result.excludedHalfHolidayCount)
        assertEquals(1, result.excludedNonWorkingDays)
    }

    @Test
    fun `handles start and end half-day flags and single half-day`() {
        // Mon..Wed with half start and half end -> 0.5 + 1.0 + 0.5 = 2.0 days (20 tenths)
        val multi = WorkdayCalculator.calculate(
            startDateIso = "2026-06-08",
            endDateIso = "2026-06-10",
            startHalfDay = true,
            endHalfDay = true,
            workDaysMask = WorkDaysMask.MON_TO_FRI,
            holidayRegion = "DE",
            holidays = emptyList(),
        )
        assertEquals(20, multi.totalTenths)
        assertEquals(2, multi.excludedStartEndHalfDays)

        // Single day half-day -> 0.5 days (5 tenths)
        val single = WorkdayCalculator.calculate(
            startDateIso = "2026-06-08",
            endDateIso = "2026-06-08",
            startHalfDay = true,
            endHalfDay = false,
            workDaysMask = WorkDaysMask.MON_TO_FRI,
            holidayRegion = "DE",
            holidays = emptyList(),
        )
        assertEquals(5, single.totalTenths)
    }

    @Test
    fun `splits cross-year absence accurately between calendar years`() {
        val holidays = listOf(
            Holiday(date = "2026-12-31", name = "Silvester", regionCode = "DE", isHalfDay = true),
            Holiday(date = "2027-01-01", name = "Neujahr", regionCode = "DE", isHalfDay = false),
        )
        // 2026-12-28 (Mon 1.0), 29 (Tue 1.0), 30 (Wed 1.0), 31 (Thu half 0.5) => 3.5 days in 2026 (35 tenths)
        // 2027-01-01 (Fri holiday 0.0), 02 (Sat 0.0), 03 (Sun 0.0), 04 (Mon 1.0) => 1.0 day in 2027 (10 tenths)
        val result = WorkdayCalculator.calculate(
            startDateIso = "2026-12-28",
            endDateIso = "2027-01-04",
            startHalfDay = false,
            endHalfDay = false,
            workDaysMask = WorkDaysMask.MON_TO_FRI,
            holidayRegion = "DE",
            holidays = holidays,
        )
        assertEquals(45, result.totalTenths)
        assertEquals(mapOf(2026 to 35, 2027 to 10), result.tenthsByYear)
    }
}
