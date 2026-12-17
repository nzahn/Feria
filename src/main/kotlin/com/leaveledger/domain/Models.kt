package com.leaveledger.domain

import java.time.DayOfWeek
import java.time.LocalDate

object WorkDaysMask {
    const val MON = 1 shl 0 // 1
    const val TUE = 1 shl 1 // 2
    const val WED = 1 shl 2 // 4
    const val THU = 1 shl 3 // 8
    const val FRI = 1 shl 4 // 16
    const val SAT = 1 shl 5 // 32
    const val SUN = 1 shl 6 // 64

    const val MON_TO_FRI = MON or TUE or WED or THU or FRI // 31

    fun bitFor(day: DayOfWeek): Int = when (day) {
        DayOfWeek.MONDAY -> MON
        DayOfWeek.TUESDAY -> TUE
        DayOfWeek.WEDNESDAY -> WED
        DayOfWeek.THURSDAY -> THU
        DayOfWeek.FRIDAY -> FRI
        DayOfWeek.SATURDAY -> SAT
        DayOfWeek.SUNDAY -> SUN
    }

    fun worksOn(mask: Int, day: DayOfWeek): Boolean = (mask and bitFor(day)) != 0

    fun withDay(mask: Int, day: DayOfWeek, works: Boolean): Int =
        if (works) mask or bitFor(day) else mask and bitFor(day).inv()

    fun activeDaysCount(mask: Int): Int =
        DayOfWeek.entries.count { worksOn(mask, it) }
}

enum class AbsenceType(val deductsFromVacation: Boolean) {
    VACATION(true),
    SICK(false),
    COMP_TIME(false),
    UNPAID(false),
    SPECIAL(false),
    PARENTAL(false);

    companion object {
        fun fromString(value: String): AbsenceType =
            entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) } ?: VACATION
    }
}

enum class AbsenceStatus {
    PLANNED,
    APPROVED,
    REJECTED,
    CANCELLED;

    val isActive: Boolean
        get() = this == PLANNED || this == APPROVED

    companion object {
        fun fromString(value: String): AbsenceStatus =
            entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) } ?: PLANNED
    }
}

data class Employee(
    val id: Long = 0L,
    val employeeNumber: String = "",
    val firstName: String,
    val lastName: String,
    val department: String = "",
    val role: String = "",
    val email: String = "",
    val workDaysMask: Int = WorkDaysMask.MON_TO_FRI,
    val weeklyHoursMinutes: Int? = 2400, // 40h = 2400 min
    val holidayRegion: String = "DE",
    val hireDate: String = LocalDate.now().toString(),
    val exitDate: String? = null,
    val isActive: Boolean = true,
    val notes: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val sortName: String get() = "$lastName, $firstName".trim()
}

data class Entitlement(
    val id: Long = 0L,
    val employeeId: Long,
    val year: Int,
    val baseDaysTenths: Int = 300, // 30.0 days
    val carryoverDaysTenths: Int = 0,
    val carryoverExpiresOn: String? = null, // ISO YYYY-MM-DD
    val adjustmentDaysTenths: Int = 0,
    val notes: String = "",
)

data class Absence(
    val id: Long = 0L,
    val employeeId: Long,
    val type: AbsenceType,
    val status: AbsenceStatus = AbsenceStatus.PLANNED,
    val startDate: String, // ISO YYYY-MM-DD
    val endDate: String, // ISO YYYY-MM-DD
    val startHalfDay: Boolean = false,
    val endHalfDay: Boolean = false,
    val certificateReceived: Boolean = false,
    val deputyEmployeeId: Long? = null,
    val notes: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
)

data class BlackoutPeriod(
    val id: Long = 0L,
    val name: String,
    val department: String? = null, // null = company-wide
    val startDate: String,
    val endDate: String,
    val notes: String = "",
)

data class Holiday(
    val id: Long = 0L,
    val date: String, // ISO YYYY-MM-DD
    val name: String,
    val regionCode: String = "DE",
    val isHalfDay: Boolean = false,
)

data class AuditEntry(
    val id: Long = 0L,
    val entityType: String,
    val entityId: Long?,
    val action: String,
    val summary: String,
    val createdAt: String,
)

data class AppSettings(
    val companyName: String = "Meine Firma",
    val defaultWorkDaysMask: Int = WorkDaysMask.MON_TO_FRI,
    val defaultHolidayRegion: String = "DE-BY",
    val defaultBaseDaysTenths: Int = 300,
    val defaultCarryoverExpiryMonthDay: String = "03-31",
    val enforceCarryoverExpiry: Boolean = false,
    val deptWarningThreshold: Int = 2,
    val themeMode: String = "system",
    val language: String = "de",
    val autoBackupOnExit: Boolean = true,
    val keepLastBackups: Int = 10,
    val lastBackupTimestamp: String? = null,
    val customTypeColors: Map<AbsenceType, String> = emptyMap(), // e.g. VACATION -> "#0067C0"
)
