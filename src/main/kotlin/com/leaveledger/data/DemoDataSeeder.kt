package com.leaveledger.data

import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.GermanState
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object HolidayPresets {
    /**
     * Anonymous Gregorian Easter Sunday algorithm (Meeus/Jones/Butcher).
     */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /**
     * Buß- und Bettag (Saxony): Wednesday before November 23.
     */
    fun bussUndBettag(year: Int): LocalDate =
        LocalDate.of(year, 11, 22).with(TemporalAdjusters.previousOrSame(DayOfWeek.WEDNESDAY))

    fun germanFederal(year: Int, regionCode: String = "DE"): List<Holiday> {
        val easter = easterSunday(year)
        return listOf(
            Holiday(date = "$year-01-01", name = "Neujahr", regionCode = regionCode),
            Holiday(date = easter.minusDays(2).toString(), name = "Karfreitag", regionCode = regionCode),
            Holiday(date = easter.plusDays(1).toString(), name = "Ostermontag", regionCode = regionCode),
            Holiday(date = "$year-05-01", name = "Tag der Arbeit", regionCode = regionCode),
            Holiday(date = easter.plusDays(39).toString(), name = "Christi Himmelfahrt", regionCode = regionCode),
            Holiday(date = easter.plusDays(50).toString(), name = "Pfingstmontag", regionCode = regionCode),
            Holiday(date = "$year-10-03", name = "Tag der Deutschen Einheit", regionCode = regionCode),
            Holiday(date = "$year-12-25", name = "1. Weihnachtstag", regionCode = regionCode),
            Holiday(date = "$year-12-26", name = "2. Weihnachtstag", regionCode = regionCode),
        )
    }

    fun forGermanState(state: GermanState, year: Int, includeHalfDayEves: Boolean = false): List<Holiday> {
        val code = state.code
        val easter = easterSunday(year)
        val list = germanFederal(year, code).toMutableList()

        // Heilige Drei Könige (Jan 6): BW, BY, ST
        if (state in setOf(GermanState.DE_BW, GermanState.DE_BY, GermanState.DE_ST)) {
            list += Holiday(date = "$year-01-06", name = "Heilige Drei Könige", regionCode = code)
        }
        // Internationaler Frauentag (Mar 8): BE, MV
        if (state in setOf(GermanState.DE_BE, GermanState.DE_MV)) {
            list += Holiday(date = "$year-03-08", name = "Internationaler Frauentag", regionCode = code)
        }
        // Ostersonntag & Pfingstsonntag: BB
        if (state == GermanState.DE_BB) {
            list += Holiday(date = easter.toString(), name = "Ostersonntag", regionCode = code)
            list += Holiday(date = easter.plusDays(49).toString(), name = "Pfingstsonntag", regionCode = code)
        }
        // Fronleichnam (Easter + 60): BW, BY, HE, NW, RP, SL
        if (state in setOf(GermanState.DE_BW, GermanState.DE_BY, GermanState.DE_HE, GermanState.DE_NW, GermanState.DE_RP, GermanState.DE_SL)) {
            list += Holiday(date = easter.plusDays(60).toString(), name = "Fronleichnam", regionCode = code)
        }
        // Mariä Himmelfahrt (Aug 15): BY, SL
        if (state in setOf(GermanState.DE_BY, GermanState.DE_SL)) {
            list += Holiday(date = "$year-08-15", name = "Mariä Himmelfahrt", regionCode = code)
        }
        // Weltkindertag (Sep 20): TH
        if (state == GermanState.DE_TH) {
            list += Holiday(date = "$year-09-20", name = "Weltkindertag", regionCode = code)
        }
        // Reformationstag (Oct 31): BB, HB, HH, MV, NI, SN, ST, SH, TH
        if (state in setOf(
                GermanState.DE_BB, GermanState.DE_HB, GermanState.DE_HH, GermanState.DE_MV,
                GermanState.DE_NI, GermanState.DE_SN, GermanState.DE_ST, GermanState.DE_SH, GermanState.DE_TH,
            )
        ) {
            list += Holiday(date = "$year-10-31", name = "Reformationstag", regionCode = code)
        }
        // Allerheiligen (Nov 1): BW, BY, NW, RP, SL
        if (state in setOf(GermanState.DE_BW, GermanState.DE_BY, GermanState.DE_NW, GermanState.DE_RP, GermanState.DE_SL)) {
            list += Holiday(date = "$year-11-01", name = "Allerheiligen", regionCode = code)
        }
        // Buß- und Bettag: SN
        if (state == GermanState.DE_SN) {
            list += Holiday(date = bussUndBettag(year).toString(), name = "Buß- und Bettag", regionCode = code)
        }

        if (includeHalfDayEves) {
            list += halfDayChristmasAndNewYearEve(year, code)
        }
        return list.sortedBy { it.date }
    }

    fun germanBavaria(year: Int): List<Holiday> = forGermanState(GermanState.DE_BY, year)
    fun germanBadenWuerttemberg(year: Int): List<Holiday> = forGermanState(GermanState.DE_BW, year)
    fun germanBerlin(year: Int): List<Holiday> = forGermanState(GermanState.DE_BE, year)
    fun germanNrw(year: Int): List<Holiday> = forGermanState(GermanState.DE_NW, year)

    fun halfDayChristmasAndNewYearEve(year: Int, regionCode: String = "DE"): List<Holiday> = listOf(
        Holiday(date = "$year-12-24", name = "Heiligabend (½)", regionCode = regionCode, isHalfDay = true),
        Holiday(date = "$year-12-31", name = "Silvester (½)", regionCode = regionCode, isHalfDay = true),
    )
}

object DemoDataSeeder {
    suspend fun seed(repo: LeaveLedgerRepository, year: Int = LocalDate.now().year) {
        val existing = repo.getAllEmployees()
        if (existing.isNotEmpty()) return

        repo.saveHolidays(
            HolidayPresets.forGermanState(GermanState.DE, year, includeHalfDayEves = true) +
                HolidayPresets.forGermanState(GermanState.DE_BY, year, includeHalfDayEves = true) +
                HolidayPresets.forGermanState(GermanState.DE_BE, year, includeHalfDayEves = true) +
                HolidayPresets.forGermanState(GermanState.DE, year + 1),
        )

        val today = LocalDate.now()
        val demoEmployees = listOf(
            Employee(
                employeeNumber = "E-1001",
                firstName = "Anna",
                lastName = "Müller",
                department = "Entwicklung",
                role = "Senior Software Engineer",
                email = "anna.mueller@example.com",
                workDaysMask = WorkDaysMask.MON_TO_FRI,
                weeklyHoursMinutes = 2400,
                holidayRegion = "DE-BY",
                hireDate = "${year - 3}-03-01",
            ),
            Employee(
                employeeNumber = "E-1002",
                firstName = "Lukas",
                lastName = "Weber",
                department = "Entwicklung",
                role = "Backend-Entwickler",
                email = "lukas.weber@example.com",
                workDaysMask = WorkDaysMask.MON_TO_FRI,
                weeklyHoursMinutes = 2400,
                holidayRegion = "DE",
                hireDate = "${year - 2}-09-01",
            ),
            Employee(
                employeeNumber = "E-1003",
                firstName = "Sophie",
                lastName = "Becker",
                department = "Produkt",
                role = "Produktdesignerin (80%)",
                email = "sophie.becker@example.com",
                workDaysMask = WorkDaysMask.MON or WorkDaysMask.TUE or WorkDaysMask.WED or WorkDaysMask.THU,
                weeklyHoursMinutes = 1920,
                holidayRegion = "DE-BE",
                hireDate = "${year - 4}-01-15",
                notes = "Teilzeit Mo–Do",
            ),
            Employee(
                employeeNumber = "E-1004",
                firstName = "Jonas",
                lastName = "Hoffmann",
                department = "Vertrieb",
                role = "Account Executive",
                email = "jonas.hoffmann@example.com",
                workDaysMask = WorkDaysMask.MON_TO_FRI,
                weeklyHoursMinutes = 2400,
                holidayRegion = "DE",
                hireDate = "$year-04-01",
            ),
            Employee(
                employeeNumber = "E-1005",
                firstName = "Clara",
                lastName = "Schäfer",
                department = "Personal & Finanzen",
                role = "People Operations Manager",
                email = "clara.schaefer@example.com",
                workDaysMask = WorkDaysMask.MON_TO_FRI,
                weeklyHoursMinutes = 2400,
                holidayRegion = "DE-BY",
                hireDate = "${year - 5}-06-01",
            ),
            Employee(
                employeeNumber = "E-1006",
                firstName = "Maximilian",
                lastName = "Koch",
                department = "Entwicklung",
                role = "QA Engineer",
                email = "max.koch@example.com",
                workDaysMask = WorkDaysMask.MON_TO_FRI,
                weeklyHoursMinutes = 2400,
                holidayRegion = "DE",
                hireDate = "${year - 1}-11-01",
            ),
        )

        val ids = demoEmployees.map { repo.saveEmployee(it) }

        repo.upsertEntitlement(Entitlement(employeeId = ids[0], year = year, baseDaysTenths = 300, carryoverDaysTenths = 30, carryoverExpiresOn = "$year-03-31"))
        repo.upsertEntitlement(Entitlement(employeeId = ids[1], year = year, baseDaysTenths = 300, carryoverDaysTenths = 0))
        repo.upsertEntitlement(Entitlement(employeeId = ids[2], year = year, baseDaysTenths = 240, carryoverDaysTenths = 20, carryoverExpiresOn = "$year-03-31"))
        repo.upsertEntitlement(Entitlement(employeeId = ids[3], year = year, baseDaysTenths = 225, carryoverDaysTenths = 0, notes = "Anteilig ab April"))
        repo.upsertEntitlement(Entitlement(employeeId = ids[4], year = year, baseDaysTenths = 300, carryoverDaysTenths = 50, carryoverExpiresOn = "$year-03-31"))
        repo.upsertEntitlement(Entitlement(employeeId = ids[5], year = year, baseDaysTenths = 280, carryoverDaysTenths = 10, adjustmentDaysTenths = 5, notes = "+0,5 Sonderbonus"))

        val demoAbsences = listOf(
            Absence(employeeId = ids[0], type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "$year-02-16", endDate = "$year-02-20", notes = "Winterurlaub"),
            Absence(employeeId = ids[0], type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "$year-07-13", endDate = "$year-07-24", notes = "Sommerurlaub"),
            Absence(employeeId = ids[1], type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = "$year-07-15", endDate = "$year-07-24", notes = "Italienreise"),
            Absence(employeeId = ids[1], type = AbsenceType.SICK, status = AbsenceStatus.APPROVED, startDate = "$year-03-04", endDate = "$year-03-06", certificateReceived = true),
            Absence(employeeId = ids[2], type = AbsenceType.COMP_TIME, status = AbsenceStatus.APPROVED, startDate = "$year-05-04", endDate = "$year-05-05", startHalfDay = true, notes = "Überstundenabbau"),
            Absence(employeeId = ids[3], type = AbsenceType.VACATION, status = AbsenceStatus.PLANNED, startDate = today.plusDays(7).toString(), endDate = today.plusDays(11).toString(), notes = "Antrag offen"),
            Absence(employeeId = ids[4], type = AbsenceType.VACATION, status = AbsenceStatus.APPROVED, startDate = today.minusDays(1).toString(), endDate = today.plusDays(2).toString(), notes = "Kurzurlaub"),
            Absence(employeeId = ids[5], type = AbsenceType.VACATION, status = AbsenceStatus.PLANNED, startDate = "$year-12-28", endDate = "${year + 1}-01-04", notes = "Jahreswechsel"),
        )
        demoAbsences.forEach { repo.saveAbsence(it) }
    }
}
