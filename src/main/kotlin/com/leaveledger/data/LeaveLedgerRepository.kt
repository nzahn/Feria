package com.leaveledger.data

import com.leaveledger.db.LeaveLedgerDatabase
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.AuditEntry
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

class LeaveLedgerRepository(
    private val dbManager: DatabaseManager,
) {
    private val db: LeaveLedgerDatabase
        get() = dbManager.getDatabase()

    private fun nowIso(): String = Instant.now().toString()

    // --- Employees ---

    suspend fun getAllEmployees(): List<Employee> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllEmployees().executeAsList().map { row ->
            Employee(
                id = row.id,
                employeeNumber = row.employee_number,
                firstName = row.first_name,
                lastName = row.last_name,
                department = row.department,
                role = row.role,
                email = row.email,
                workDaysMask = row.work_days_mask.toInt(),
                weeklyHoursMinutes = row.weekly_hours_minutes?.toInt(),
                holidayRegion = row.holiday_region,
                hireDate = row.hire_date,
                exitDate = row.exit_date,
                isActive = row.is_active != 0L,
                notes = row.notes,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
            )
        }
    }

    suspend fun saveEmployee(employee: Employee): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transactionWithResult {
            if (employee.id == 0L) {
                db.leaveLedgerQueries.insertEmployee(
                    employee_number = employee.employeeNumber.trim(),
                    first_name = employee.firstName.trim(),
                    last_name = employee.lastName.trim(),
                    department = employee.department.trim(),
                    role = employee.role.trim(),
                    email = employee.email.trim(),
                    work_days_mask = employee.workDaysMask.toLong(),
                    weekly_hours_minutes = employee.weeklyHoursMinutes?.toLong(),
                    holiday_region = employee.holidayRegion.trim().ifBlank { "DE" },
                    hire_date = employee.hireDate.trim(),
                    exit_date = employee.exitDate?.trim()?.takeIf { it.isNotBlank() },
                    is_active = if (employee.isActive) 1L else 0L,
                    notes = employee.notes.trim(),
                    created_at = now,
                    updated_at = now,
                )
                val newId = db.leaveLedgerQueries.lastInsertRowId().executeAsOne()
                db.leaveLedgerQueries.insertAuditLog("EMPLOYEE", newId, "CREATE", "Created ${employee.fullName}", now)
                newId
            } else {
                db.leaveLedgerQueries.updateEmployee(
                    employee_number = employee.employeeNumber.trim(),
                    first_name = employee.firstName.trim(),
                    last_name = employee.lastName.trim(),
                    department = employee.department.trim(),
                    role = employee.role.trim(),
                    email = employee.email.trim(),
                    work_days_mask = employee.workDaysMask.toLong(),
                    weekly_hours_minutes = employee.weeklyHoursMinutes?.toLong(),
                    holiday_region = employee.holidayRegion.trim().ifBlank { "DE" },
                    hire_date = employee.hireDate.trim(),
                    exit_date = employee.exitDate?.trim()?.takeIf { it.isNotBlank() },
                    is_active = if (employee.isActive) 1L else 0L,
                    notes = employee.notes.trim(),
                    updated_at = now,
                    id = employee.id,
                )
                db.leaveLedgerQueries.insertAuditLog("EMPLOYEE", employee.id, "UPDATE", "Updated ${employee.fullName}", now)
                employee.id
            }
        }
    }

    suspend fun setEmployeeActive(employeeId: Long, active: Boolean, employeeName: String) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.setEmployeeActive(if (active) 1L else 0L, now, employeeId)
            db.leaveLedgerQueries.insertAuditLog(
                "EMPLOYEE",
                employeeId,
                if (active) "RESTORE" else "ARCHIVE",
                "${if (active) "Restored" else "Archived"} $employeeName",
                now,
            )
        }
    }

    // --- Entitlements ---

    suspend fun getAllEntitlements(): List<Entitlement> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllEntitlements().executeAsList().map { row ->
            Entitlement(
                id = row.id,
                employeeId = row.employee_id,
                year = row.year.toInt(),
                baseDaysTenths = row.base_days_tenths.toInt(),
                carryoverDaysTenths = row.carryover_days_tenths.toInt(),
                carryoverExpiresOn = row.carryover_expires_on,
                adjustmentDaysTenths = row.adjustment_days_tenths.toInt(),
                notes = row.notes,
            )
        }
    }

    suspend fun upsertEntitlement(entitlement: Entitlement) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.upsertEntitlement(
                employee_id = entitlement.employeeId,
                year = entitlement.year.toLong(),
                base_days_tenths = entitlement.baseDaysTenths.toLong(),
                carryover_days_tenths = entitlement.carryoverDaysTenths.toLong(),
                carryover_expires_on = entitlement.carryoverExpiresOn?.trim()?.takeIf { it.isNotBlank() },
                adjustment_days_tenths = entitlement.adjustmentDaysTenths.toLong(),
                notes = entitlement.notes.trim(),
            )
            db.leaveLedgerQueries.insertAuditLog(
                "ENTITLEMENT",
                entitlement.employeeId,
                "UPSERT",
                "Entitlement ${entitlement.year}: base=${entitlement.baseDaysTenths}, carry=${entitlement.carryoverDaysTenths}, adj=${entitlement.adjustmentDaysTenths}",
                now,
            )
        }
    }

    // --- Absences ---

    suspend fun getAllAbsences(): List<Absence> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllAbsences().executeAsList().map { row ->
            Absence(
                id = row.id,
                employeeId = row.employee_id,
                type = AbsenceType.fromString(row.type),
                status = AbsenceStatus.fromString(row.status),
                startDate = row.start_date,
                endDate = row.end_date,
                startHalfDay = row.start_half_day != 0L,
                endHalfDay = row.end_half_day != 0L,
                certificateReceived = row.certificate_received != 0L,
                deputyEmployeeId = row.deputy_employee_id,
                notes = row.notes,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
            )
        }
    }

    suspend fun saveAbsence(absence: Absence): Long = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transactionWithResult {
            if (absence.id == 0L) {
                db.leaveLedgerQueries.insertAbsence(
                    employee_id = absence.employeeId,
                    type = absence.type.name,
                    status = absence.status.name,
                    start_date = absence.startDate,
                    end_date = absence.endDate,
                    start_half_day = if (absence.startHalfDay) 1L else 0L,
                    end_half_day = if (absence.endHalfDay) 1L else 0L,
                    certificate_received = if (absence.certificateReceived) 1L else 0L,
                    deputy_employee_id = absence.deputyEmployeeId,
                    notes = absence.notes.trim(),
                    created_at = now,
                    updated_at = now,
                )
                val newId = db.leaveLedgerQueries.lastInsertRowId().executeAsOne()
                db.leaveLedgerQueries.insertAuditLog(
                    "ABSENCE",
                    newId,
                    "CREATE",
                    "${absence.type.name} ${absence.startDate}..${absence.endDate} (${absence.status.name})",
                    now,
                )
                newId
            } else {
                db.leaveLedgerQueries.updateAbsence(
                    employee_id = absence.employeeId,
                    type = absence.type.name,
                    status = absence.status.name,
                    start_date = absence.startDate,
                    end_date = absence.endDate,
                    start_half_day = if (absence.startHalfDay) 1L else 0L,
                    end_half_day = if (absence.endHalfDay) 1L else 0L,
                    certificate_received = if (absence.certificateReceived) 1L else 0L,
                    deputy_employee_id = absence.deputyEmployeeId,
                    notes = absence.notes.trim(),
                    updated_at = now,
                    id = absence.id,
                )
                db.leaveLedgerQueries.insertAuditLog(
                    "ABSENCE",
                    absence.id,
                    "UPDATE",
                    "${absence.type.name} ${absence.startDate}..${absence.endDate} (${absence.status.name})",
                    now,
                )
                absence.id
            }
        }
    }

    suspend fun updateAbsenceStatus(ids: Collection<Long>, status: AbsenceStatus) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val now = nowIso()
        db.transaction {
            ids.forEach { id ->
                db.leaveLedgerQueries.updateAbsenceStatus(status.name, now, id)
                db.leaveLedgerQueries.insertAuditLog("ABSENCE", id, "STATUS", "Status -> ${status.name}", now)
            }
        }
    }

    suspend fun deleteAbsence(id: Long) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.deleteAbsence(id)
            db.leaveLedgerQueries.insertAuditLog("ABSENCE", id, "DELETE", "Deleted absence #$id", now)
        }
    }

    // --- Holidays ---

    suspend fun getAllHolidays(): List<Holiday> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllHolidays().executeAsList().map { row ->
            Holiday(
                id = row.id,
                date = row.date,
                name = row.name,
                regionCode = row.region_code,
                isHalfDay = row.is_half_day != 0L,
            )
        }
    }

    suspend fun saveHolidays(holidays: List<Holiday>) = withContext(Dispatchers.IO) {
        if (holidays.isEmpty()) return@withContext
        val now = nowIso()
        db.transaction {
            holidays.forEach { h ->
                db.leaveLedgerQueries.insertOrReplaceHoliday(
                    date = h.date.trim(),
                    name = h.name.trim(),
                    region_code = h.regionCode.trim().ifBlank { "DE" },
                    is_half_day = if (h.isHalfDay) 1L else 0L,
                )
            }
            db.leaveLedgerQueries.insertAuditLog("HOLIDAY", null, "UPSERT_BATCH", "Saved ${holidays.size} holiday(s)", now)
        }
    }

    suspend fun deleteHoliday(id: Long) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.deleteHoliday(id)
            db.leaveLedgerQueries.insertAuditLog("HOLIDAY", id, "DELETE", "Deleted holiday #$id", now)
        }
    }

    // --- Settings ---

    suspend fun getSettings(): AppSettings = withContext(Dispatchers.IO) {
        val map: Map<String, String> = db.leaveLedgerQueries.selectAllSettings().executeAsList().associate { it.key to it.value_ }
        val colorOverrides = AbsenceType.entries.mapNotNull { t ->
            map["color_${t.name}"]?.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6}")) }?.let { t to it }
        }.toMap()
        AppSettings(
            companyName = map["company_name"] ?: "Meine Firma",
            defaultWorkDaysMask = map["default_work_days_mask"]?.toIntOrNull() ?: WorkDaysMask.MON_TO_FRI,
            defaultHolidayRegion = map["default_holiday_region"] ?: "DE-BY",
            defaultBaseDaysTenths = map["default_base_days_tenths"]?.toIntOrNull() ?: 300,
            defaultCarryoverExpiryMonthDay = map["default_carryover_expiry_md"] ?: "03-31",
            enforceCarryoverExpiry = map["enforce_carryover_expiry"]?.toBooleanStrictOrNull() ?: false,
            deptWarningThreshold = map["dept_warning_threshold"]?.toIntOrNull() ?: 2,
            themeMode = map["theme_mode"] ?: "system",
            language = map["language"] ?: "de",
            autoBackupOnExit = map["auto_backup_on_exit"]?.toBooleanStrictOrNull() ?: true,
            keepLastBackups = map["keep_last_backups"]?.toIntOrNull() ?: 10,
            lastBackupTimestamp = map["last_backup_timestamp"]?.takeIf { it.isNotBlank() },
            customTypeColors = colorOverrides,
        )
    }

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        db.transaction {
            fun put(k: String, v: String) = db.leaveLedgerQueries.upsertSetting(k, v)
            put("company_name", settings.companyName)
            put("default_work_days_mask", settings.defaultWorkDaysMask.toString())
            put("default_holiday_region", settings.defaultHolidayRegion)
            put("default_base_days_tenths", settings.defaultBaseDaysTenths.toString())
            put("default_carryover_expiry_md", settings.defaultCarryoverExpiryMonthDay)
            put("enforce_carryover_expiry", settings.enforceCarryoverExpiry.toString())
            put("dept_warning_threshold", settings.deptWarningThreshold.toString())
            put("theme_mode", settings.themeMode)
            put("language", settings.language)
            put("auto_backup_on_exit", settings.autoBackupOnExit.toString())
            put("keep_last_backups", settings.keepLastBackups.toString())
            put("last_backup_timestamp", settings.lastBackupTimestamp.orEmpty())
            AbsenceType.entries.forEach { t ->
                put("color_${t.name}", settings.customTypeColors[t].orEmpty())
            }
        }
    }

    // --- Saved Excel Import Mapping Presets ---

    suspend fun getImportPresets(): Map<String, String> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllSettings().executeAsList()
            .filter { it.key.startsWith("import_preset:") && it.value_.isNotBlank() }
            .associate { it.key.removePrefix("import_preset:") to it.value_ }
    }

    suspend fun saveImportPreset(name: String, serialized: String) = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.upsertSetting("import_preset:${name.trim()}", serialized)
    }

    suspend fun deleteImportPreset(name: String) = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.upsertSetting("import_preset:${name.trim()}", "")
    }

    suspend fun recordLastBackup(timestamp: String) = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.upsertSetting("last_backup_timestamp", timestamp)
    }

    // --- Batch Import Transaction ---

    suspend fun importEmployeesAndEntitlements(
        rows: List<Pair<Employee, Entitlement?>>,
    ): Int = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transactionWithResult {
            var count = 0
            rows.forEach { (emp, ent) ->
                db.leaveLedgerQueries.insertEmployee(
                    employee_number = emp.employeeNumber.trim(),
                    first_name = emp.firstName.trim(),
                    last_name = emp.lastName.trim(),
                    department = emp.department.trim(),
                    role = emp.role.trim(),
                    email = emp.email.trim(),
                    work_days_mask = emp.workDaysMask.toLong(),
                    weekly_hours_minutes = emp.weeklyHoursMinutes?.toLong(),
                    holiday_region = emp.holidayRegion.trim().ifBlank { "DE" },
                    hire_date = emp.hireDate.trim(),
                    exit_date = emp.exitDate?.trim()?.takeIf { it.isNotBlank() },
                    is_active = if (emp.isActive) 1L else 0L,
                    notes = emp.notes.trim(),
                    created_at = now,
                    updated_at = now,
                )
                val newId = db.leaveLedgerQueries.lastInsertRowId().executeAsOne()
                if (ent != null) {
                    db.leaveLedgerQueries.upsertEntitlement(
                        employee_id = newId,
                        year = ent.year.toLong(),
                        base_days_tenths = ent.baseDaysTenths.toLong(),
                        carryover_days_tenths = ent.carryoverDaysTenths.toLong(),
                        carryover_expires_on = ent.carryoverExpiresOn,
                        adjustment_days_tenths = ent.adjustmentDaysTenths.toLong(),
                        notes = ent.notes,
                    )
                }
                count++
            }
            db.leaveLedgerQueries.insertAuditLog("IMPORT", null, "EXCEL_EMPLOYEES", "Imported $count employee(s)", now)
            count
        }
    }

    suspend fun importAbsences(absences: List<Absence>): Int = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transactionWithResult {
            var count = 0
            absences.forEach { a ->
                db.leaveLedgerQueries.insertAbsence(
                    employee_id = a.employeeId,
                    type = a.type.name,
                    status = a.status.name,
                    start_date = a.startDate,
                    end_date = a.endDate,
                    start_half_day = if (a.startHalfDay) 1L else 0L,
                    end_half_day = if (a.endHalfDay) 1L else 0L,
                    certificate_received = if (a.certificateReceived) 1L else 0L,
                    deputy_employee_id = a.deputyEmployeeId,
                    notes = a.notes.trim(),
                    created_at = now,
                    updated_at = now,
                )
                count++
            }
            db.leaveLedgerQueries.insertAuditLog("IMPORT", null, "EXCEL_ABSENCES", "Imported $count absence(s)", now)
            count
        }
    }

    suspend fun getRecentAuditLog(limit: Long = 50L): List<AuditEntry> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectRecentAuditLog(limit).executeAsList().map { row ->
            AuditEntry(
                id = row.id,
                entityType = row.entity_type,
                entityId = row.entity_id,
                action = row.action,
                summary = row.summary,
                createdAt = row.created_at,
            )
        }
    }

    // --- Blackout Periods (Urlaubssperren) ---

    suspend fun getAllBlackoutPeriods(): List<com.leaveledger.domain.BlackoutPeriod> = withContext(Dispatchers.IO) {
        db.leaveLedgerQueries.selectAllBlackoutPeriods().executeAsList().map { row ->
            com.leaveledger.domain.BlackoutPeriod(
                id = row.id,
                name = row.name,
                department = row.department,
                startDate = row.start_date,
                endDate = row.end_date,
                notes = row.notes,
            )
        }
    }

    suspend fun addBlackoutPeriod(bp: com.leaveledger.domain.BlackoutPeriod) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.insertBlackoutPeriod(
                name = bp.name.trim(),
                department = bp.department?.trim()?.takeIf { it.isNotBlank() },
                start_date = bp.startDate.trim(),
                end_date = bp.endDate.trim(),
                notes = bp.notes.trim(),
            )
            db.leaveLedgerQueries.insertAuditLog("BLACKOUT", null, "CREATE", "${bp.name} (${bp.startDate}..${bp.endDate})", now)
        }
    }

    suspend fun deleteBlackoutPeriod(id: Long) = withContext(Dispatchers.IO) {
        val now = nowIso()
        db.transaction {
            db.leaveLedgerQueries.deleteBlackoutPeriod(id)
            db.leaveLedgerQueries.insertAuditLog("BLACKOUT", id, "DELETE", "Deleted blackout #$id", now)
        }
    }
}
