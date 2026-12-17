package com.leaveledger.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BalanceEngineTest {

    private val emp = Employee(
        id = 1L,
        firstName = "Anna",
        lastName = "Müller",
        department = "Engineering",
        workDaysMask = WorkDaysMask.MON_TO_FRI,
        holidayRegion = "DE",
        hireDate = "2023-01-01",
    )

    @Test
    fun `calculates ledger separating approved, planned, non-vacation, and cancelled`() {
        val ent = Entitlement(
            employeeId = 1L,
            year = 2026,
            baseDaysTenths = 300,
            carryoverDaysTenths = 30,
            carryoverExpiresOn = "2026-03-31",
            adjustmentDaysTenths = 10,
        )
        val absences = listOf(
            // Approved vacation: Mon-Fri = 5.0d (50)
            Absence(id = 1, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-02-02", endDate = "2026-02-06"),
            // Planned vacation: Mon-Wed = 3.0d (30)
            Absence(id = 2, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.PLANNED, startDate = "2026-07-06", endDate = "2026-07-08"),
            // Cancelled vacation: should NOT count
            Absence(id = 3, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.CANCELLED, startDate = "2026-08-03", endDate = "2026-08-07"),
            // Approved sick: 2.0d (20), should NOT deduct from vacation
            Absence(id = 4, employeeId = 1, type = AbsenceType.SICK, status = AbsenceStatus.APPROVED, startDate = "2026-03-02", endDate = "2026-03-03"),
        )

        val balance = BalanceEngine.calculateBalance(
            employee = emp,
            year = 2026,
            entitlement = ent,
            absences = absences,
            holidays = emptyList(),
            settings = AppSettings(),
            referenceDate = LocalDate.of(2026, 2, 20),
        )

        // Total entitlement: 300 + 30 + 10 = 340
        assertEquals(340, balance.totalEntitlementTenths)
        assertEquals(50, balance.approvedVacationTenths)
        assertEquals(30, balance.plannedVacationTenths)
        assertEquals(290, balance.remainingTenths)
        assertEquals(260, balance.projectedRemainingTenths)
        assertEquals(20, balance.approvedSickTenths)
        // Carryover (30) was fully consumed before March 31 by the 50-tenth Feb vacation
        assertFalse(balance.carryoverExpiringWarning)
    }

    @Test
    fun `enforces carryover expiry when enabled and warns approaching expiry`() {
        val ent = Entitlement(
            employeeId = 1L,
            year = 2026,
            baseDaysTenths = 300,
            carryoverDaysTenths = 50,
            carryoverExpiresOn = "2026-03-31",
        )
        // Only 2.0 days (20 tenths) taken before March 31 -> 30 tenths unused carryover
        val absences = listOf(
            Absence(id = 1, employeeId = 1, type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "2026-02-02", endDate = "2026-02-03"),
        )

        val beforeExpiry = BalanceEngine.calculateBalance(
            employee = emp,
            year = 2026,
            entitlement = ent,
            absences = absences,
            holidays = emptyList(),
            settings = AppSettings(enforceCarryoverExpiry = true),
            referenceDate = LocalDate.of(2026, 3, 10),
        )
        assertTrue(beforeExpiry.carryoverExpiringWarning)
        assertEquals(0, beforeExpiry.expiredCarryoverTenths)
        assertEquals(330, beforeExpiry.remainingTenths)

        val afterExpiry = BalanceEngine.calculateBalance(
            employee = emp,
            year = 2026,
            entitlement = ent,
            absences = absences,
            holidays = emptyList(),
            settings = AppSettings(enforceCarryoverExpiry = true),
            referenceDate = LocalDate.of(2026, 4, 1),
        )
        assertEquals(30, afterExpiry.expiredCarryoverTenths)
        assertEquals(20, afterExpiry.effectiveCarryoverTenths)
        assertEquals(300, afterExpiry.remainingTenths)
    }

    @Test
    fun `suggests pro-rata entitlement per German BUrlG paragraph 5 with rounding up from half day`() {
        // Hired July 1 -> 6 full months -> 6/12 of 30.0 days = 15.0 days (150 tenths)
        val midYear = BalanceEngine.suggestProRataTenths(300, 2026, "2026-07-01", null)
        assertEquals(150, midYear)

        // Hired October 1 -> 3 full months -> 3/12 of 30.0 = 7.5 days -> § 5 Abs. 2 BUrlG rounds UP to 8.0 days (80 tenths)!
        val q4Hire = BalanceEngine.suggestProRataTenths(300, 2026, "2026-10-01", null)
        assertEquals(80, q4Hire)

        // Full year -> unchanged
        val fullYear = BalanceEngine.suggestProRataTenths(300, 2026, "2024-01-01", null)
        assertEquals(300, fullYear)

        // § 3 BUrlG statutory minimum: 5-day week = 20.0d (200 tenths), 4-day week = 16.0d (160 tenths)
        assertEquals(200, BalanceEngine.statutoryMinimumVacationTenths(WorkDaysMask.MON_TO_FRI))
        val fourDayMask = WorkDaysMask.MON or WorkDaysMask.TUE or WorkDaysMask.WED or WorkDaysMask.THU
        assertEquals(160, BalanceEngine.statutoryMinimumVacationTenths(fourDayMask))

        // Mid-year schedule change: 5d -> 3d on July 1 (6 months at 30d + 6 months at 18d = 24.0d = 240 tenths)
        assertEquals(240, BalanceEngine.calculateScheduleChangeEntitlementTenths(300, 5, 3, 2026, "2026-07-01"))
    }
}
