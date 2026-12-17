package com.leaveledger.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.BalanceEngine
import com.leaveledger.domain.ConflictDetector
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.GermanState
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import com.leaveledger.ui.components.FluentDatePickerField
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.FullWidthComboBox
import com.leaveledger.ui.components.LabeledField
import com.leaveledger.ui.components.ModalDialogShell
import com.leaveledger.ui.components.labelFor
import com.leaveledger.ui.components.parseDaysToTenths
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.CheckBox
import io.github.composefluent.component.ComboBox
import io.github.composefluent.component.Text
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun EmployeeEditorDialog(
    initial: Employee?,
    defaultRegion: String,
    defaultWorkDaysMask: Int,
    onSave: (Employee) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current

    var empNumber by remember { mutableStateOf(initial?.employeeNumber.orEmpty()) }
    var firstName by remember { mutableStateOf(initial?.firstName.orEmpty()) }
    var lastName by remember { mutableStateOf(initial?.lastName.orEmpty()) }
    var department by remember { mutableStateOf(initial?.department.orEmpty()) }
    var role by remember { mutableStateOf(initial?.role.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var hireDate by remember { mutableStateOf(initial?.hireDate ?: LocalDate.now().toString()) }
    var exitDate by remember { mutableStateOf(initial?.exitDate.orEmpty()) }
    var regionIdx by remember {
        mutableIntStateOf(GermanState.entries.indexOf(GermanState.fromCode(initial?.holidayRegion ?: defaultRegion)))
    }
    var weeklyHoursText by remember {
        mutableStateOf(
            initial?.weeklyHoursMinutes?.let { (it / 60.0).toString().removeSuffix(".0") } ?: "40",
        )
    }
    var mask by remember { mutableIntStateOf(initial?.workDaysMask ?: defaultWorkDaysMask) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val canSave = firstName.isNotBlank() && lastName.isNotBlank() && hireDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))

    ModalDialogShell(
        title = if (initial == null) s.addEmployee else s.editEmployee,
        onDismiss = onDismiss,
        widthDp = 620,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !canSave,
                onClick = {
                    val minutes = weeklyHoursText.trim().replace(',', '.').toDoubleOrNull()?.let { (it * 60).roundToInt() }
                    onSave(
                        Employee(
                            id = initial?.id ?: 0L,
                            employeeNumber = empNumber.trim(),
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            department = department.trim(),
                            role = role.trim(),
                            email = email.trim(),
                            workDaysMask = mask,
                            weeklyHoursMinutes = minutes,
                            holidayRegion = GermanState.entries[regionIdx].code,
                            hireDate = hireDate.trim(),
                            exitDate = exitDate.trim().takeIf { it.isNotBlank() },
                            isActive = initial?.isActive ?: true,
                            notes = notes.trim(),
                        ),
                    )
                    onDismiss()
                },
            ) { Text(s.save) }
        },
    ) {
        Column(
            modifier = Modifier.heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.firstName, Modifier.weight(1f)) {
                    FluentStringField(firstName, { firstName = it }, Modifier.fillMaxWidth())
                }
                LabeledField(s.lastName, Modifier.weight(1f)) {
                    FluentStringField(lastName, { lastName = it }, Modifier.fillMaxWidth())
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.employeeNumber, Modifier.weight(0.65f)) {
                    FluentStringField(empNumber, { empNumber = it }, Modifier.fillMaxWidth(), placeholder = "E-1001")
                }
                LabeledField(s.department, Modifier.weight(1.35f)) {
                    FluentStringField(department, { department = it }, Modifier.fillMaxWidth())
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.roleTitle, Modifier.weight(1f)) {
                    FluentStringField(role, { role = it }, Modifier.fillMaxWidth())
                }
                LabeledField(s.email, Modifier.weight(1f)) {
                    FluentStringField(email, { email = it }, Modifier.fillMaxWidth())
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.holidayRegion, Modifier.weight(1.35f)) {
                    FullWidthComboBox(
                        items = GermanState.entries.map { if (s.language == AppLanguage.DE) it.labelDe else it.labelEn },
                        selectedIndex = regionIdx,
                        onSelect = { regionIdx = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LabeledField(s.weeklyHours, Modifier.weight(0.65f)) {
                    FluentStringField(weeklyHoursText, { weeklyHoursText = it }, Modifier.fillMaxWidth())
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.hireDate, Modifier.weight(1f)) {
                    FluentDatePickerField(hireDate, { hireDate = it }, Modifier.fillMaxWidth())
                }
                LabeledField(s.exitDate, Modifier.weight(1f)) {
                    FluentDatePickerField(exitDate, { exitDate = it }, Modifier.fillMaxWidth(), allowClear = true)
                }
            }

            LabeledField(s.workingDays, Modifier.fillMaxWidth()) {
                val dayPairs = listOf(
                    DayOfWeek.MONDAY to s.dayMon,
                    DayOfWeek.TUESDAY to s.dayTue,
                    DayOfWeek.WEDNESDAY to s.dayWed,
                    DayOfWeek.THURSDAY to s.dayThu,
                    DayOfWeek.FRIDAY to s.dayFri,
                    DayOfWeek.SATURDAY to s.daySat,
                    DayOfWeek.SUNDAY to s.daySun,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    dayPairs.forEach { (dow, label) ->
                        val active = WorkDaysMask.worksOn(mask, dow)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) colors.accentSubtle else colors.surfaceSubtle)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(4.dp))
                                .clickable { mask = WorkDaysMask.withDay(mask, dow, !active) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (active) colors.accent else colors.textMuted,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            LabeledField(s.notes, Modifier.fillMaxWidth()) {
                FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun EntitlementEditorDialog(
    employee: Employee,
    year: Int,
    initial: Entitlement?,
    defaultBaseDaysTenths: Int,
    defaultExpiryMonthDay: String,
    onSave: (Entitlement) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    var baseText by remember { mutableStateOf(formatTenths(initial?.baseDaysTenths ?: defaultBaseDaysTenths, s.language)) }
    var carryoverText by remember { mutableStateOf(formatTenths(initial?.carryoverDaysTenths ?: 0, s.language)) }
    var expiryText by remember {
        mutableStateOf(
            initial?.carryoverExpiresOn ?: if (defaultExpiryMonthDay.isNotBlank()) "$year-$defaultExpiryMonthDay" else "",
        )
    }
    var adjustmentText by remember { mutableStateOf(formatTenths(initial?.adjustmentDaysTenths ?: 0, s.language)) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val baseTenths = parseDaysToTenths(baseText)
    val carryTenths = parseDaysToTenths(carryoverText)
    val adjTenths = parseDaysToTenths(adjustmentText)
    val valid = baseTenths != null && carryTenths != null && adjTenths != null

    ModalDialogShell(
        title = "${s.editEntitlement} — ${employee.fullName} ($year)",
        onDismiss = onDismiss,
        widthDp = 500,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !valid,
                onClick = {
                    onSave(
                        Entitlement(
                            id = initial?.id ?: 0L,
                            employeeId = employee.id,
                            year = year,
                            baseDaysTenths = baseTenths!!,
                            carryoverDaysTenths = carryTenths!!,
                            carryoverExpiresOn = expiryText.trim().takeIf { it.isNotBlank() },
                            adjustmentDaysTenths = adjTenths!!,
                            notes = notes.trim(),
                        ),
                    )
                    onDismiss()
                },
            ) { Text(s.save) }
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth(),
        ) {
            LabeledField(s.baseDays, Modifier.weight(1f)) {
                FluentStringField(baseText, { baseText = it }, Modifier.fillMaxWidth())
            }
            Button(onClick = {
                val suggested = BalanceEngine.suggestProRataTenths(
                    fullYearBaseTenths = defaultBaseDaysTenths,
                    year = year,
                    hireDateIso = employee.hireDate,
                    exitDateIso = employee.exitDate,
                )
                baseText = formatTenths(suggested, s.language)
            }) {
                Text(s.proRataSuggest)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(s.carryoverDays, Modifier.weight(1f)) {
                FluentStringField(carryoverText, { carryoverText = it }, Modifier.fillMaxWidth())
            }
            LabeledField(s.carryoverExpiresOn, Modifier.weight(1f)) {
                FluentDatePickerField(expiryText, { expiryText = it }, Modifier.fillMaxWidth(), placeholder = "$year-03-31", allowClear = true)
            }
        }

        LabeledField(s.adjustmentDays, Modifier.fillMaxWidth()) {
            FluentStringField(adjustmentText, { adjustmentText = it }, Modifier.fillMaxWidth())
        }

        LabeledField(s.notes, Modifier.fillMaxWidth()) {
            FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun AbsenceEditorDialog(
    initial: Absence?,
    preselectedEmployeeId: Long?,
    preselectedStartDate: String?,
    preselectedEndDate: String?,
    preselectedType: AbsenceType? = null,
    employees: List<Employee>,
    existingAbsences: List<Absence>,
    holidays: List<Holiday>,
    blackoutPeriods: List<com.leaveledger.domain.BlackoutPeriod> = emptyList(),
    settings: AppSettings,
    onSave: (Absence) -> Unit,
    onSaveRecurring: ((base: Absence, intervalDays: Int, occurrences: Int) -> Unit)? = null,
    onRecordSickInVacation: ((Absence) -> Unit)? = null,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    val selectableEmployees = remember(employees) {
        employees.filter { it.isActive || it.id == initial?.employeeId }
    }

    var selectedEmpIdx by remember {
        val targetId = initial?.employeeId ?: preselectedEmployeeId
        val idx = selectableEmployees.indexOfFirst { it.id == targetId }.takeIf { it >= 0 } ?: 0
        mutableIntStateOf(idx)
    }
    var selectedTypeIdx by remember {
        mutableIntStateOf(AbsenceType.entries.indexOf(initial?.type ?: preselectedType ?: AbsenceType.VACATION))
    }
    var selectedStatusIdx by remember {
        mutableIntStateOf(AbsenceStatus.entries.indexOf(initial?.status ?: AbsenceStatus.PLANNED))
    }
    var startDate by remember {
        mutableStateOf(initial?.startDate ?: preselectedStartDate ?: LocalDate.now().toString())
    }
    var endDate by remember {
        mutableStateOf(initial?.endDate ?: preselectedEndDate ?: preselectedStartDate ?: LocalDate.now().toString())
    }
    var startHalfDay by remember { mutableStateOf(initial?.startHalfDay ?: false) }
    var endHalfDay by remember { mutableStateOf(initial?.endHalfDay ?: false) }
    var certReceived by remember { mutableStateOf(initial?.certificateReceived ?: false) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val employee = selectableEmployees.getOrNull(selectedEmpIdx)
    val deputyCandidates = remember(selectableEmployees, employee) {
        selectableEmployees.filter { it.id != employee?.id }
    }
    var deputyIdx by remember(employee?.id) {
        val idx = initial?.deputyEmployeeId?.let { depId ->
            deputyCandidates.indexOfFirst { it.id == depId }.takeIf { it >= 0 }?.plus(1)
        } ?: 0
        mutableIntStateOf(idx)
    }
    // Optional recurring (for new entries only, e.g. Berufsschule)
    var recurrenceIdx by remember { mutableIntStateOf(0) } // 0=Once, 1=Weekly, 2=Bi-weekly
    var occurrencesText by remember { mutableStateOf("4") }

    val type = AbsenceType.entries[selectedTypeIdx]
    val status = AbsenceStatus.entries[selectedStatusIdx]
    val selectedDeputy = if (deputyIdx <= 0) null else deputyCandidates.getOrNull(deputyIdx - 1)

    val candidate = employee?.let {
        Absence(
            id = initial?.id ?: 0L,
            employeeId = it.id,
            type = type,
            status = status,
            startDate = startDate.trim(),
            endDate = endDate.trim(),
            startHalfDay = startHalfDay,
            endHalfDay = endHalfDay,
            certificateReceived = if (type == AbsenceType.SICK) certReceived else false,
            deputyEmployeeId = selectedDeputy?.id,
            notes = notes.trim(),
        )
    }

    val validation = remember(candidate, employee, existingAbsences, holidays, blackoutPeriods, settings) {
        if (candidate != null && employee != null) {
            ConflictDetector.validateAbsence(
                candidate = candidate,
                employee = employee,
                allEmployees = employees,
                existingAbsences = existingAbsences,
                holidays = holidays,
                settings = settings,
                blackoutPeriods = blackoutPeriods,
            )
        } else {
            null
        }
    }

    ModalDialogShell(
        title = if (initial == null) s.newAbsence else s.editAbsence,
        onDismiss = onDismiss,
        widthDp = 600,
        footer = {
            if (initial != null && onDelete != null) {
                Button(onClick = {
                    onDelete(initial.id)
                    onDismiss()
                }) { Text(s.deleteAbsence, color = colors.errorFg) }
            }
            if (initial != null && initial.type == AbsenceType.VACATION && initial.status.isActive && onRecordSickInVacation != null) {
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    onDismiss()
                    onRecordSickInVacation(initial)
                }) { Text(if (isDe) "Krank im Urlaub (§ 9)" else "Sick in Vacation") }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = candidate == null || validation == null || validation.hasBlockingErrors,
                onClick = {
                    if (initial == null && recurrenceIdx > 0 && onSaveRecurring != null) {
                        val interval = if (recurrenceIdx == 1) 7 else 14
                        val count = occurrencesText.trim().toIntOrNull()?.coerceIn(2, 52) ?: 4
                        onSaveRecurring(candidate!!, interval, count)
                    } else {
                        onSave(candidate!!)
                    }
                    onDismiss()
                },
            ) { Text(s.save) }
        },
    ) {
        if (selectableEmployees.isEmpty()) {
            Text("Bitte zuerst eine Person anlegen.", color = colors.errorFg)
        } else {
            LabeledField(s.employeeColumn, Modifier.fillMaxWidth()) {
                FullWidthComboBox(
                    items = selectableEmployees.map { "${it.fullName} (${it.department.ifBlank { "—" }})" },
                    selectedIndex = selectedEmpIdx,
                    onSelect = { selectedEmpIdx = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.type, Modifier.weight(1f)) {
                    FullWidthComboBox(
                        items = AbsenceType.entries.map { s.labelFor(it) },
                        selectedIndex = selectedTypeIdx,
                        onSelect = { selectedTypeIdx = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LabeledField(s.status, Modifier.weight(1f)) {
                    FullWidthComboBox(
                        items = AbsenceStatus.entries.map { s.labelFor(it) },
                        selectedIndex = selectedStatusIdx,
                        onSelect = { selectedStatusIdx = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(s.startDate, Modifier.weight(1f)) {
                    FluentDatePickerField(
                        value = startDate,
                        onValueChange = { newStart ->
                            startDate = newStart
                            if (newStart.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && endDate < newStart) {
                                endDate = newStart
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LabeledField(s.endDate, Modifier.weight(1f)) {
                    FluentDatePickerField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    CheckBox(
                        checked = startHalfDay,
                        label = s.startHalfDay,
                        onCheckStateChange = { startHalfDay = it },
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CheckBox(
                        checked = endHalfDay,
                        label = s.endHalfDay,
                        onCheckStateChange = { endHalfDay = it },
                    )
                }
            }

            if (type == AbsenceType.SICK) {
                CheckBox(
                    checked = certReceived,
                    label = s.certificateReceived,
                    onCheckStateChange = { certReceived = it },
                )
            }

            // Optional Deputy (Stellvertretung) & Recurrence (for new entries)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LabeledField(if (isDe) "Stellvertretung (optional)" else "Deputy (optional)", Modifier.weight(1f)) {
                    FullWidthComboBox(
                        items = listOf(if (isDe) "Keine Vertretung" else "No deputy") + deputyCandidates.map { it.fullName },
                        selectedIndex = deputyIdx.coerceIn(0, deputyCandidates.size),
                        onSelect = { deputyIdx = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (initial == null && onSaveRecurring != null) {
                    LabeledField(if (isDe) "Wiederholung" else "Repeat", Modifier.weight(0.75f)) {
                        FullWidthComboBox(
                            items = if (isDe) listOf("Einmalig", "Wöchentlich", "Alle 2 Wochen") else listOf("Once", "Weekly", "Bi-weekly"),
                            selectedIndex = recurrenceIdx,
                            onSelect = { recurrenceIdx = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (recurrenceIdx > 0) {
                        LabeledField(if (isDe) "Anzahl" else "Count", Modifier.width(68.dp)) {
                            FluentStringField(occurrencesText, { occurrencesText = it }, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            if (validation != null) {
                val calc = validation.calculation
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.workingDaysCalculated, style = FluentTheme.typography.bodyStrong)
                        Text(
                            text = "${formatTenths(calc.totalTenths, s.language)} ${s.daysUnit}",
                            style = FluentTheme.typography.subtitle,
                            color = colors.accent,
                        )
                    }
                    val breakdownParts = buildList {
                        if (calc.excludedNonWorkingDays > 0) add("${calc.excludedNonWorkingDays} arbeitsfrei")
                        if (calc.excludedFullHolidayDays > 0) add("${calc.excludedFullHolidayDays} Feiertag(e)")
                        if (calc.excludedHalfHolidayCount > 0) add("${calc.excludedHalfHolidayCount} Halb-Feiertag(e)")
                        if (calc.excludedStartEndHalfDays > 0) add("${calc.excludedStartEndHalfDays} Halbtag(e)")
                    }
                    if (breakdownParts.isNotEmpty()) {
                        Text(
                            text = "${s.excludedBreakdown}: ${breakdownParts.joinToString(", ")}",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    if (calc.tenthsByYear.size > 1) {
                        val splitStr = calc.tenthsByYear.entries.joinToString(" | ") { (yr, t) ->
                            "$yr: ${formatTenths(t, s.language)}${s.daysUnit}"
                        }
                        Text(
                            text = "${s.crossYearSplitInfo}: $splitStr",
                            style = FluentTheme.typography.caption,
                            color = colors.accent,
                        )
                    }
                }

                if (validation.dateOrderError) {
                    Text(
                        text = "Ungültiger Zeitraum (Format JJJJ-MM-TT, Ende ≥ Start).",
                        color = colors.errorFg,
                        style = FluentTheme.typography.caption,
                    )
                }
                if (validation.overlappingAbsences.isNotEmpty()) {
                    val overlapDesc = validation.overlappingAbsences.joinToString { "${it.startDate}..${it.endDate}" }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.errorBg)
                            .padding(10.dp),
                    ) {
                        Text("${s.overlapError} ($overlapDesc)", color = colors.errorFg, style = FluentTheme.typography.caption)
                    }
                }
                if (validation.departmentWarnings.isNotEmpty()) {
                    val first = validation.departmentWarnings.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.warningBg)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "⚠ ${s.deptConcurrencyWarning} (${first.department}: ${first.concurrentCount} am ${first.date} — ${first.employeeNames.joinToString(", ")})",
                            color = colors.warningFg,
                            style = FluentTheme.typography.caption,
                        )
                    }
                }
                if (validation.deputyConflicts.isNotEmpty() && selectedDeputy != null) {
                    val c = validation.deputyConflicts.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.warningBg)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "⚠ Vertretung ${selectedDeputy.fullName} ist selbst abwesend (${c.startDate} → ${c.endDate})",
                            color = colors.warningFg,
                            style = FluentTheme.typography.caption,
                        )
                    }
                }
                if (validation.blackoutConflicts.isNotEmpty()) {
                    val bp = validation.blackoutConflicts.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.warningBg)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "⚠ Urlaubssperre aktiv: ${bp.name} (${bp.startDate} → ${bp.endDate})",
                            color = colors.warningFg,
                            style = FluentTheme.typography.caption,
                        )
                    }
                }
            }

            LabeledField(s.notes, Modifier.fillMaxWidth()) {
                FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
            }
        }
    }
}
