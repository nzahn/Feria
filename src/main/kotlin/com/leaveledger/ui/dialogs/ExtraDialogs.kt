package com.leaveledger.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.ui.components.FluentDatePickerField
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.FullWidthComboBox
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.LabeledField
import com.leaveledger.ui.components.ModalDialogShell
import com.leaveledger.ui.components.labelFor
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.Text
import java.time.LocalDate

@Composable
fun CompanyClosureDialog(
    departments: List<String>,
    activeYear: Int,
    onApply: (startDate: String, endDate: String, department: String?, type: AbsenceType, status: AbsenceStatus, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val isDe = s.language == AppLanguage.DE
    var startDate by remember { mutableStateOf("$activeYear-12-28") }
    var endDate by remember { mutableStateOf("$activeYear-12-30") }
    var deptIdx by remember { mutableIntStateOf(0) }
    var typeIdx by remember { mutableIntStateOf(0) }
    var statusIdx by remember { mutableIntStateOf(AbsenceStatus.entries.indexOf(AbsenceStatus.APPROVED)) }
    var notes by remember { mutableStateOf(if (isDe) "Betriebsferien" else "Company Closure") }

    val deptItems = listOf(s.allDepartments) + departments
    val valid = startDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
        endDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
        endDate >= startDate

    ModalDialogShell(
        title = if (isDe) "Betriebsferien / Massen-Abwesenheit" else "Company Closure / Bulk Absence",
        onDismiss = onDismiss,
        widthDp = 540,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !valid,
                onClick = {
                    val dept = if (deptIdx == 0) null else departments.getOrNull(deptIdx - 1)
                    onApply(startDate, endDate, dept, AbsenceType.entries[typeIdx], AbsenceStatus.entries[statusIdx], notes.trim())
                    onDismiss()
                },
            ) { Text(if (isDe) "Für Team anlegen" else "Create for Team") }
        },
    ) {
        Text(
            text = if (isDe) "Legt die Abwesenheit für alle aktiven Mitarbeitenden (optional nach Abteilung) an. Personen mit bestehender Überschneidung werden automatisch übersprungen."
            else "Creates this absence for all active employees (optionally filtered by department). Employees with overlapping entries are skipped automatically.",
            style = FluentTheme.typography.caption,
            color = LocalLeaveLedgerColors.current.textSecondary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(s.startDate, Modifier.weight(1f)) {
                FluentDatePickerField(
                    value = startDate,
                    onValueChange = {
                        startDate = it
                        if (it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && endDate < it) endDate = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LabeledField(s.endDate, Modifier.weight(1f)) {
                FluentDatePickerField(endDate, { endDate = it }, Modifier.fillMaxWidth())
            }
        }

        LabeledField(s.department, Modifier.fillMaxWidth()) {
            FullWidthComboBox(deptItems, deptIdx, { deptIdx = it }, Modifier.fillMaxWidth())
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(s.type, Modifier.weight(1f)) {
                FullWidthComboBox(AbsenceType.entries.map { s.labelFor(it) }, typeIdx, { typeIdx = it }, Modifier.fillMaxWidth())
            }
            LabeledField(s.status, Modifier.weight(1f)) {
                FullWidthComboBox(AbsenceStatus.entries.map { s.labelFor(it) }, statusIdx, { statusIdx = it }, Modifier.fillMaxWidth())
            }
        }

        LabeledField(s.notes, Modifier.fillMaxWidth()) {
            FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ShortcutsDialog(
    isMac: Boolean,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    val mod = if (isMac) "⌘" else "Strg"

    val shortcuts = listOf(
        "$mod + 1 .. 6" to if (isDe) "Zwischen Übersicht, Matrix, Abwesenheiten, Mitarbeitende, Feiertage, Berichte wechseln" else "Switch between main views",
        "$mod + ," to if (isDe) "Einstellungen öffnen" else "Open Settings",
        "$mod + N" to if (isDe) "Neue Abwesenheit (bzw. neue Person unter Mitarbeitende)" else "New Absence (or New Employee on Employees view)",
        "$mod + F / $mod + K" to if (isDe) "Suchfeld fokussieren" else "Focus search field",
        "$mod + T" to if (isDe) "In der Matrix zu Heute springen" else "Jump to Today in Matrix",
        "Alt + ← / →" to if (isDe) "In der Matrix Monat/Quartal blättern" else "Previous / Next month or quarter in Matrix",
        "$mod + S" to if (isDe) "Datenbank sichern (VACUUM INTO)" else "Backup database (VACUUM INTO)",
        "$mod + R / F5" to if (isDe) "Ansicht aktualisieren" else "Refresh data",
        "F1" to if (isDe) "Diese Tastenkürzel-Übersicht anzeigen" else "Show this keyboard shortcuts dialog",
        (if (isDe) "Rechtsklick" else "Right-click") to (if (isDe) "Kontextmenü in Matrix, Abwesenheiten und Mitarbeitenden" else "Context menu in Matrix, Absences, and Employees"),
        (if (isDe) "Klick + Ziehen" else "Click + Drag") to (if (isDe) "Mehrtägigen Zeitraum direkt in der Matrix markieren" else "Select a multi-day range directly in the Matrix"),
    )

    ModalDialogShell(
        title = if (isDe) "Tastenkürzel & Mausbedienung" else "Keyboard Shortcuts & Mouse Controls",
        onDismiss = onDismiss,
        widthDp = 580,
        footer = {
            AccentButton(onClick = onDismiss) { Text(s.ok) }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            shortcuts.forEach { (keys, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(140.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(keys, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                    }
                    Text(desc, style = FluentTheme.typography.body, modifier = Modifier.weight(1f))
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun AddHolidayDialog(
    activeYear: Int,
    defaultRegion: String,
    onSave: (com.leaveledger.domain.Holiday) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val isDe = s.language == AppLanguage.DE
    val stateLabels = remember(s.language) {
        com.leaveledger.domain.GermanState.entries.map { if (isDe) it.labelDe else it.labelEn }
    }
    var date by remember { mutableStateOf("$activeYear-05-01") }
    var name by remember { mutableStateOf("") }
    var regionIdx by remember {
        mutableIntStateOf(com.leaveledger.domain.GermanState.entries.indexOf(com.leaveledger.domain.GermanState.fromCode(defaultRegion)))
    }
    var isHalfDay by remember { mutableStateOf(false) }

    val valid = date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && name.isNotBlank()

    ModalDialogShell(
        title = s.addHoliday,
        onDismiss = onDismiss,
        widthDp = 480,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !valid,
                onClick = {
                    val regCode = com.leaveledger.domain.GermanState.entries[regionIdx].code
                    onSave(
                        com.leaveledger.domain.Holiday(
                            date = date.trim(),
                            name = name.trim(),
                            regionCode = regCode,
                            isHalfDay = isHalfDay,
                        ),
                    )
                    onDismiss()
                },
            ) { Text(s.save) }
        },
    ) {
        LabeledField(s.holidayName, Modifier.fillMaxWidth()) {
            FluentStringField(name, { name = it }, Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(s.holidayDate, Modifier.weight(1f)) {
                FluentDatePickerField(date, { date = it }, Modifier.fillMaxWidth())
            }
            LabeledField(s.regionCode, Modifier.weight(1f)) {
                FullWidthComboBox(stateLabels, regionIdx, { regionIdx = it }, Modifier.fillMaxWidth())
            }
        }
        io.github.composefluent.component.CheckBox(
            checked = isHalfDay,
            label = s.isHalfDayHoliday,
            onCheckStateChange = { isHalfDay = it },
        )
    }
}

@Composable
fun AddBlackoutPeriodDialog(
    departments: List<String>,
    activeYear: Int,
    onSave: (com.leaveledger.domain.BlackoutPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val isDe = s.language == AppLanguage.DE
    var name by remember { mutableStateOf("") }
    var deptIdx by remember { mutableIntStateOf(0) }
    var startDate by remember { mutableStateOf("$activeYear-11-15") }
    var endDate by remember { mutableStateOf("$activeYear-11-30") }
    var notes by remember { mutableStateOf("") }

    val deptItems = listOf(if (isDe) "Firmenweit (Alle)" else "Company-wide (All)") + departments
    val valid = name.isNotBlank() && startDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
        endDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && endDate >= startDate

    ModalDialogShell(
        title = if (isDe) "Urlaubssperre anlegen" else "Add Blackout Period",
        onDismiss = onDismiss,
        widthDp = 500,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !valid,
                onClick = {
                    val dept = if (deptIdx == 0) null else departments.getOrNull(deptIdx - 1)
                    onSave(
                        com.leaveledger.domain.BlackoutPeriod(
                            name = name.trim(),
                            department = dept,
                            startDate = startDate.trim(),
                            endDate = endDate.trim(),
                            notes = notes.trim(),
                        ),
                    )
                    onDismiss()
                },
            ) { Text(s.save) }
        },
    ) {
        LabeledField(if (isDe) "Bezeichnung (z. B. Inventur, Hochsaison)" else "Name (e.g. Peak Season)", Modifier.fillMaxWidth()) {
            FluentStringField(name, { name = it }, Modifier.fillMaxWidth())
        }
        LabeledField(s.department, Modifier.fillMaxWidth()) {
            FullWidthComboBox(deptItems, deptIdx, { deptIdx = it }, Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(s.startDate, Modifier.weight(1f)) {
                FluentDatePickerField(
                    value = startDate,
                    onValueChange = {
                        startDate = it
                        if (it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && endDate < it) endDate = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LabeledField(s.endDate, Modifier.weight(1f)) {
                FluentDatePickerField(endDate, { endDate = it }, Modifier.fillMaxWidth())
            }
        }
        LabeledField(s.notes, Modifier.fillMaxWidth()) {
            FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SickDuringVacationDialog(
    vacation: com.leaveledger.domain.Absence,
    onConfirm: (sickStart: String, sickEnd: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val isDe = s.language == AppLanguage.DE
    var sickStart by remember { mutableStateOf(vacation.startDate) }
    var sickEnd by remember { mutableStateOf(vacation.endDate) }
    var notes by remember { mutableStateOf(if (isDe) "Krankheit im Urlaub (§ 9 BUrlG, AU)" else "Sick during vacation (§ 9 BUrlG)") }

    val valid = sickStart.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
        sickEnd.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
        sickEnd >= sickStart &&
        sickStart >= vacation.startDate &&
        sickEnd <= vacation.endDate

    ModalDialogShell(
        title = if (isDe) "Krankheit im Urlaub erfassen (§ 9 BUrlG)" else "Record Sick Days in Vacation (§ 9 BUrlG)",
        onDismiss = onDismiss,
        widthDp = 500,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                disabled = !valid,
                onClick = {
                    onConfirm(sickStart, sickEnd, notes.trim())
                    onDismiss()
                },
            ) { Text(if (isDe) "Urlaub gutschreiben" else "Credit Vacation") }
        },
    ) {
        Text(
            text = if (isDe) "Urlaubszeitraum: ${vacation.startDate} bis ${vacation.endDate}. Die Krankheitstage werden mit AU eingetragen und nicht vom Urlaubskonto abgezogen."
            else "Vacation period: ${vacation.startDate} to ${vacation.endDate}. Sick days will be recorded with AU and credited back to vacation.",
            style = FluentTheme.typography.caption,
            color = LocalLeaveLedgerColors.current.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(if (isDe) "Krank ab" else "Sick Start", Modifier.weight(1f)) {
                FluentDatePickerField(sickStart, { sickStart = it }, Modifier.fillMaxWidth())
            }
            LabeledField(if (isDe) "Krank bis" else "Sick End", Modifier.weight(1f)) {
                FluentDatePickerField(sickEnd, { sickEnd = it }, Modifier.fillMaxWidth())
            }
        }
        LabeledField(s.notes, Modifier.fillMaxWidth()) {
            FluentStringField(notes, { notes = it }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ScheduleChangeDialog(
    employee: com.leaveledger.domain.Employee,
    year: Int,
    defaultFullTimeBaseTenths: Int,
    onApplyNewBaseTenths: (newBaseTenths: Int, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    var fullTimeDaysText by remember { mutableStateOf(com.leaveledger.ui.i18n.formatTenths(defaultFullTimeBaseTenths, s.language)) }
    var oldDaysIdx by remember { mutableIntStateOf((com.leaveledger.domain.WorkDaysMask.activeDaysCount(employee.workDaysMask) - 1).coerceIn(0, 5)) }
    var newDaysIdx by remember { mutableIntStateOf(2) } // default 3 days/week
    var changeDate by remember { mutableStateOf("$year-07-01") }

    val dayOptions = (1..6).map { "$it " + if (isDe) "Tage/Woche" else "days/week" }
    val fullTimeTenths = com.leaveledger.ui.components.parseDaysToTenths(fullTimeDaysText) ?: defaultFullTimeBaseTenths
    val calculatedTenths = remember(fullTimeTenths, oldDaysIdx, newDaysIdx, year, changeDate) {
        com.leaveledger.domain.BalanceEngine.calculateScheduleChangeEntitlementTenths(
            fullTimeBaseTenths = fullTimeTenths,
            oldDaysPerWeek = oldDaysIdx + 1,
            newDaysPerWeek = newDaysIdx + 1,
            year = year,
            changeDateIso = changeDate,
        )
    }

    ModalDialogShell(
        title = if (isDe) "Teilzeitwechsel berechnen — ${employee.fullName}" else "Schedule Change Calculator — ${employee.fullName}",
        onDismiss = onDismiss,
        widthDp = 520,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                onClick = {
                    val note = "Etappenberechnung $year: ${oldDaysIdx + 1}d → ${newDaysIdx + 1}d ab $changeDate"
                    onApplyNewBaseTenths(calculatedTenths, note)
                    onDismiss()
                },
            ) { Text(if (isDe) "Anspruch übernehmen" else "Apply Entitlement") }
        },
    ) {
        Text(
            text = if (isDe) "Berechnet den Jahresurlaub in zwei Etappen (EuGH / BAG-Rechtsprechung): bisheriger Anspruch bis Stichtag + anteiliger neuer Anspruch ab Stichtag."
            else "Calculates annual entitlement in two phases (old schedule before change date + new schedule from change date).",
            style = FluentTheme.typography.caption,
            color = colors.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(if (isDe) "Vollzeit-Anspruch (5-Tage-Woche)" else "Full-time Base (5d/wk)", Modifier.weight(1f)) {
                FluentStringField(fullTimeDaysText, { fullTimeDaysText = it }, Modifier.fillMaxWidth())
            }
            LabeledField(if (isDe) "Wechseldatum" else "Change Date", Modifier.weight(1f)) {
                FluentDatePickerField(changeDate, { changeDate = it }, Modifier.fillMaxWidth())
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            LabeledField(if (isDe) "Bisherige Arbeitswoche" else "Previous Schedule", Modifier.weight(1f)) {
                FullWidthComboBox(dayOptions, oldDaysIdx, { oldDaysIdx = it }, Modifier.fillMaxWidth())
            }
            LabeledField(if (isDe) "Neue Arbeitswoche" else "New Schedule", Modifier.weight(1f)) {
                FullWidthComboBox(dayOptions, newDaysIdx, { newDaysIdx = it }, Modifier.fillMaxWidth())
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surface)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (isDe) "Berechneter Jahresanspruch $year" else "Calculated Entitlement $year", style = FluentTheme.typography.bodyStrong)
            Text(
                text = "${com.leaveledger.ui.i18n.formatTenths(calculatedTenths, s.language)} ${s.daysUnit}",
                style = FluentTheme.typography.subtitle,
                color = colors.accent,
            )
        }
    }
}
