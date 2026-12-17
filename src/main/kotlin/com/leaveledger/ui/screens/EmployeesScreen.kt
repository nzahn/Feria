package com.leaveledger.ui.screens

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.domain.Absence
import com.leaveledger.domain.Employee
import com.leaveledger.domain.EmployeeYearBalance
import com.leaveledger.domain.Entitlement
import com.leaveledger.domain.GermanState
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import com.leaveledger.domain.WorkdayCalculator
import com.leaveledger.ui.components.AbsenceStatusBadge
import com.leaveledger.ui.components.AbsenceTypeBadge
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.FullWidthComboBox
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.SectionCard
import com.leaveledger.ui.components.VerticalDivider
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.state.AppUiState
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.CheckBox
import io.github.composefluent.component.ComboBox
import io.github.composefluent.component.Icon
import io.github.composefluent.component.SelectorBar
import io.github.composefluent.component.SelectorBarItem
import io.github.composefluent.component.Text
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.Add
import io.github.composefluent.icons.regular.Archive
import io.github.composefluent.icons.regular.Edit
import io.github.composefluent.surface.Card
import java.time.DayOfWeek

@Composable
fun EmployeesScreen(
    state: AppUiState,
    focusSearchTick: Int,
    onSelectEmployee: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectDepartment: (String?) -> Unit,
    onShowArchivedChange: (Boolean) -> Unit,
    onAddEmployee: () -> Unit,
    onEditEmployee: (Employee) -> Unit,
    onToggleArchive: (Employee) -> Unit,
    onEditEntitlement: (Employee, Entitlement?) -> Unit,
    onOpenScheduleChange: (Employee) -> Unit,
    onExportBUrlGNoticePdf: (Employee) -> Unit,
    onAddAbsenceForEmployee: (Employee) -> Unit,
    onEditAbsence: (Absence) -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val listState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusSearchTick) {
        if (focusSearchTick > 0) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val filteredEmployees = remember(
        state.employees,
        state.searchQuery,
        state.selectedDepartment,
        state.showArchived,
    ) {
        val q = state.searchQuery.trim().lowercase()
        state.employees.filter { emp ->
            (state.showArchived || emp.isActive) &&
                (state.selectedDepartment == null || emp.department.equals(state.selectedDepartment, ignoreCase = true)) &&
                (q.isEmpty() ||
                    emp.fullName.lowercase().contains(q) ||
                    emp.department.lowercase().contains(q) ||
                    emp.employeeNumber.lowercase().contains(q) ||
                    emp.role.lowercase().contains(q))
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Left master card
        Card(
            modifier = Modifier.width(310.dp).fillMaxHeight(),
            shape = RoundedCornerShape(8.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FluentStringField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = s.searchEmployees,
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester),
                    )
                    val deptItems = listOf(s.allDepartments) + state.departments
                    val deptIdx = if (state.selectedDepartment == null) 0 else (state.departments.indexOf(state.selectedDepartment) + 1).coerceAtLeast(0)
                    FullWidthComboBox(
                        items = deptItems,
                        selectedIndex = deptIdx,
                        onSelect = { idx ->
                            onSelectDepartment(if (idx == 0) null else state.departments.getOrNull(idx - 1))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    CheckBox(
                        checked = state.showArchived,
                        label = s.showArchived,
                        onCheckStateChange = onShowArchivedChange,
                    )
                }
                HorizontalDivider()

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(end = 8.dp)) {
                        items(filteredEmployees, key = { it.id }) { emp ->
                            val selected = emp.id == state.selectedEmployeeId
                            val balance = state.balancesByEmployeeId[emp.id]
                            val empEnt = state.entitlements.firstOrNull { it.employeeId == emp.id && it.year == state.activeYear }
                            ContextMenuArea(
                                items = {
                                    listOf(
                                        ContextMenuItem(s.newAbsence) { onAddAbsenceForEmployee(emp) },
                                        ContextMenuItem(s.editEmployee) { onEditEmployee(emp) },
                                        ContextMenuItem(s.adjustEntitlement) { onEditEntitlement(emp, empEnt) },
                                        ContextMenuItem(if (emp.isActive) s.archiveEmployee else s.restoreEmployee) { onToggleArchive(emp) },
                                    )
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (selected) colors.accentSubtle else colors.surfaceElevated)
                                        .clickable { onSelectEmployee(emp.id) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = emp.fullName,
                                                style = if (selected) FluentTheme.typography.bodyStrong else FluentTheme.typography.body,
                                                color = if (emp.isActive) colors.textPrimary else colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!emp.isActive) {
                                                Text("(${s.archived})", fontSize = 10.sp, color = colors.textMuted)
                                            }
                                        }
                                        Text(
                                            text = listOfNotNull(
                                                emp.department.takeIf(String::isNotBlank),
                                                emp.role.takeIf(String::isNotBlank),
                                            ).joinToString(" · ").ifBlank { "—" },
                                            style = FluentTheme.typography.caption,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (balance != null) {
                                        Text(
                                            text = "${formatTenths(balance.remainingTenths, s.language)}${s.daysUnit}",
                                            style = FluentTheme.typography.bodyStrong,
                                            color = if (balance.remainingTenths < 0) colors.errorFg else colors.accent,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(listState),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp),
                    )
                }
            }
        }

        // Right detail pane
        val selectedEmp = state.selectedEmployee
        if (selectedEmp == null) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text(s.noEmployeeSelected, color = colors.textMuted)
            }
        } else {
            var detailTab by remember(selectedEmp.id) { mutableIntStateOf(0) }
            val balance = state.balancesByEmployeeId[selectedEmp.id]
            val empEntitlement = state.entitlements.firstOrNull { it.employeeId == selectedEmp.id && it.year == state.activeYear }
            val empAbsences = remember(state.absences, selectedEmp.id) {
                state.absences.filter { it.employeeId == selectedEmp.id }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header card
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(selectedEmp.fullName, style = FluentTheme.typography.subtitle)
                                    if (selectedEmp.employeeNumber.isNotBlank()) {
                                        Text(selectedEmp.employeeNumber, style = FluentTheme.typography.caption, color = colors.textMuted)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (selectedEmp.isActive) colors.successBg else colors.surfaceSubtle)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (selectedEmp.isActive) s.active else s.archived,
                                            fontSize = 11.sp,
                                            color = if (selectedEmp.isActive) colors.successFg else colors.textMuted,
                                        )
                                    }
                                }
                                Text(
                                    text = "${selectedEmp.department.ifBlank { "—" }} · ${selectedEmp.role.ifBlank { "—" }} · ${selectedEmp.holidayRegion}",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onAddAbsenceForEmployee(selectedEmp) }) {
                                    Icon(Icons.Regular.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(s.newAbsence)
                                }
                                Button(onClick = { onEditEmployee(selectedEmp) }) {
                                    Icon(Icons.Regular.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(s.editEmployee)
                                }
                                Button(onClick = { onToggleArchive(selectedEmp) }) {
                                    Icon(Icons.Regular.Archive, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(if (selectedEmp.isActive) s.archiveEmployee else s.restoreEmployee)
                                }
                            }
                        }

                        SelectorBar {
                            SelectorBarItem(
                                selected = detailTab == 0,
                                onSelectedChange = { if (it) detailTab = 0 },
                                text = { Text(s.profileTab) },
                            )
                            SelectorBarItem(
                                selected = detailTab == 1,
                                onSelectedChange = { if (it) detailTab = 1 },
                                text = { Text(s.entitlementsTab) },
                            )
                            SelectorBarItem(
                                selected = detailTab == 2,
                                onSelectedChange = { if (it) detailTab = 2 },
                                text = { Text("${s.historyTab} (${empAbsences.size})") },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (detailTab) {
                        0 -> EmployeeProfileTab(selectedEmp, balance, state.activeYear)
                        1 -> EmployeeEntitlementTab(
                            year = state.activeYear,
                            entitlement = empEntitlement,
                            balance = balance,
                            allEntitlements = state.entitlements.filter { it.employeeId == selectedEmp.id },
                            onEditEntitlement = { onEditEntitlement(selectedEmp, empEntitlement) },
                            onOpenScheduleChange = { onOpenScheduleChange(selectedEmp) },
                            onExportBUrlGNoticePdf = { onExportBUrlGNoticePdf(selectedEmp) },
                        )
                        2 -> EmployeeHistoryTab(
                            employee = selectedEmp,
                            absences = empAbsences,
                            holidays = state.holidays,
                            onEditAbsence = onEditAbsence,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmployeeProfileTab(
    emp: Employee,
    balance: EmployeeYearBalance?,
    year: Int,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    val stateObj = GermanState.fromCode(emp.holidayRegion)
    val stateDisplay = if (isDe) stateObj.labelDe else stateObj.labelEn
    val weeklyHoursDisplay = emp.weeklyHoursMinutes?.let {
        "${it / 60} h" + if (it % 60 > 0) " ${it % 60} min" else ""
    } ?: "—"

    // Top compact KPI strip
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        ProfileStatCard(
            label = "${s.remainingDays} ($year)",
            value = balance?.let { "${formatTenths(it.remainingTenths, s.language)} ${s.daysUnit}" } ?: "—",
            accent = if ((balance?.remainingTenths ?: 0) < 0) colors.errorFg else colors.accent,
            modifier = Modifier.weight(1f),
        )
        ProfileStatCard(
            label = s.approvedUsed,
            value = balance?.let { "${formatTenths(it.approvedVacationTenths, s.language)} ${s.daysUnit}" } ?: "—",
            accent = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        ProfileStatCard(
            label = s.plannedPending,
            value = balance?.let { "${formatTenths(it.plannedVacationTenths, s.language)} ${s.daysUnit}" } ?: "—",
            accent = colors.warningFg,
            modifier = Modifier.weight(1f),
        )
        ProfileStatCard(
            label = s.weeklyHours,
            value = "$weeklyHoursDisplay · ${WorkDaysMask.activeDaysCount(emp.workDaysMask)}d",
            accent = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
    }

    // 2-column structured detail cards
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SectionCard(
            title = if (isDe) "Stammdaten & Kontakt" else "Personal & Contact",
            modifier = Modifier.weight(1f),
        ) {
            InfoRow(s.employeeNumber, emp.employeeNumber.ifBlank { "—" })
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(s.department, emp.department.ifBlank { "—" })
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(s.roleTitle, emp.role.ifBlank { "—" })
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(s.email, emp.email.ifBlank { "—" })
        }

        SectionCard(
            title = if (isDe) "Beschäftigung & Arbeitszeit" else "Employment & Schedule",
            modifier = Modifier.weight(1f),
        ) {
            InfoRow(if (isDe) "Eintrittsdatum" else "Hire Date", emp.hireDate)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(if (isDe) "Austrittsdatum" else "Exit Date", emp.exitDate ?: "—")
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(s.holidayRegion, stateDisplay)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.workingDays, color = colors.textSecondary, style = FluentTheme.typography.body)
                val dayPairs = listOf(
                    DayOfWeek.MONDAY to s.dayMon,
                    DayOfWeek.TUESDAY to s.dayTue,
                    DayOfWeek.WEDNESDAY to s.dayWed,
                    DayOfWeek.THURSDAY to s.dayThu,
                    DayOfWeek.FRIDAY to s.dayFri,
                    DayOfWeek.SATURDAY to s.daySat,
                    DayOfWeek.SUNDAY to s.daySun,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayPairs.forEach { (dow, label) ->
                        val works = WorkDaysMask.worksOn(emp.workDaysMask, dow)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (works) colors.accentSubtle else colors.surfaceSubtle)
                                .border(1.dp, if (works) colors.accent else colors.borderSubtle, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (works) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (works) colors.accent else colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }

    if (emp.notes.isNotBlank()) {
        SectionCard(title = s.notes) {
            Text(emp.notes, style = FluentTheme.typography.body)
        }
    }
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLeaveLedgerColors.current
    Card(modifier = modifier, shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, style = FluentTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(value, style = FluentTheme.typography.subtitle, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun EmployeeEntitlementTab(
    year: Int,
    entitlement: Entitlement?,
    balance: EmployeeYearBalance?,
    allEntitlements: List<Entitlement>,
    onEditEntitlement: () -> Unit,
    onOpenScheduleChange: () -> Unit,
    onExportBUrlGNoticePdf: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE

    if (balance != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            ProfileStatCard(
                label = if (isDe) "Gesamtanspruch ($year)" else "Total Entitlement ($year)",
                value = "${formatTenths(balance.totalEntitlementTenths, s.language)} ${s.daysUnit}",
                accent = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            ProfileStatCard(
                label = "${s.approvedUsed} / ${s.plannedPending}",
                value = "${formatTenths(balance.approvedVacationTenths, s.language)} / ${formatTenths(balance.plannedVacationTenths, s.language)} ${s.daysUnit}",
                accent = colors.warningFg,
                modifier = Modifier.weight(1f),
            )
            ProfileStatCard(
                label = s.remainingDays,
                value = "${formatTenths(balance.remainingTenths, s.language)} ${s.daysUnit}",
                accent = if (balance.remainingTenths < 0) colors.errorFg else colors.accent,
                modifier = Modifier.weight(1f),
            )
        }
    }

    SectionCard(
        title = "${s.entitlementsTab} ($year)",
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenScheduleChange) {
                    Text(if (isDe) "Teilzeitwechsel" else "Schedule Change")
                }
                Button(onClick = onExportBUrlGNoticePdf) {
                    Text(if (isDe) "§ 7 BUrlG Brief (PDF)" else "§ 7 BUrlG Notice")
                }
                Button(onClick = onEditEntitlement) { Text(s.editEntitlement) }
            }
        },
    ) {
        if (balance != null) {
            fun deductFmt(tenths: Int): String {
                val prefix = if (tenths > 0) "−" else ""
                return "$prefix${formatTenths(tenths, s.language)} ${s.daysUnit}"
            }
            InfoRow(if (isDe) "Jahresanspruch" else "Base Entitlement", "${formatTenths(balance.baseDaysTenths, s.language)} ${s.daysUnit}")
            InfoRow(if (isDe) "Resturlaub Vorjahr" else "Carryover", "${formatTenths(balance.carryoverDaysTenths, s.language)} ${s.daysUnit}")
            if (balance.carryoverExpiresOn != null) {
                InfoRow(s.carryoverExpiresOn, balance.carryoverExpiresOn)
            }
            if (balance.expiredCarryoverTenths > 0) {
                InfoRow(if (isDe) "Verfallener Übertrag" else "Expired Carryover", "−${formatTenths(balance.expiredCarryoverTenths, s.language)} ${s.daysUnit}")
            }
            InfoRow(if (isDe) "Korrektur" else "Adjustment", "${formatTenths(balance.adjustmentDaysTenths, s.language)} ${s.daysUnit}")
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            InfoRow(s.approvedUsed, deductFmt(balance.approvedVacationTenths))
            InfoRow(s.plannedPending, deductFmt(balance.plannedVacationTenths))
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(s.remainingDays, style = FluentTheme.typography.bodyStrong)
                Text(
                    text = "${formatTenths(balance.remainingTenths, s.language)} ${s.daysUnit}",
                    style = FluentTheme.typography.bodyStrong,
                    color = if (balance.remainingTenths < 0) colors.errorFg else colors.textPrimary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(s.projectedRemaining, color = colors.textSecondary)
                Text(
                    text = "${formatTenths(balance.projectedRemainingTenths, s.language)} ${s.daysUnit}",
                    style = FluentTheme.typography.bodyStrong,
                    color = if (balance.projectedRemainingTenths < 0) colors.errorFg else colors.textPrimary,
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(Modifier.padding(bottom = 8.dp))
            InfoRow(s.typeSick, "${formatTenths(balance.approvedSickTenths, s.language)} ${s.daysUnit}")
            InfoRow(s.typeCompTime, "${formatTenths(balance.approvedCompTimeTenths, s.language)} ${s.daysUnit}")
            if (entitlement?.notes?.isNotBlank() == true) {
                Spacer(Modifier.height(6.dp))
                Text(entitlement.notes, style = FluentTheme.typography.caption, color = colors.textSecondary)
            }
        }
    }

    if (allEntitlements.size > 1) {
        SectionCard(title = if (isDe) "Alle Jahre" else "All Years") {
            allEntitlements.forEach { e ->
                InfoRow(
                    e.year.toString(),
                    "${formatTenths(e.baseDaysTenths, s.language)} + ${formatTenths(e.carryoverDaysTenths, s.language)} + ${formatTenths(e.adjustmentDaysTenths, s.language)}",
                )
            }
        }
    }
}

@Composable
private fun EmployeeHistoryTab(
    employee: Employee,
    absences: List<Absence>,
    holidays: List<Holiday>,
    onEditAbsence: (Absence) -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current

    if (absences.isEmpty()) {
        Text("Noch keine Abwesenheiten erfasst.", color = colors.textMuted)
        return
    }

    SectionCard(title = s.historyTab) {
        absences.forEach { abs ->
            val calc = WorkdayCalculator.calculateForAbsence(abs, employee, holidays)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditAbsence(abs) }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${abs.startDate} → ${abs.endDate}", style = FluentTheme.typography.bodyStrong, modifier = Modifier.width(175.dp))
                AbsenceTypeBadge(abs.type)
                AbsenceStatusBadge(abs.status)
                Text(
                    text = "${formatTenths(calc.totalTenths, s.language)} ${s.daysUnit}",
                    style = FluentTheme.typography.bodyStrong,
                    modifier = Modifier.width(56.dp),
                )
                Text(
                    text = abs.notes,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = LocalLeaveLedgerColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = colors.textSecondary, style = FluentTheme.typography.body)
        Text(value, color = colors.textPrimary, style = FluentTheme.typography.bodyStrong)
    }
}
