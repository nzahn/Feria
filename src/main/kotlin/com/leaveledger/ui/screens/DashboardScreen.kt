package com.leaveledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.WorkdayCalculator
import com.leaveledger.ui.components.AbsenceStatusBadge
import com.leaveledger.ui.components.AbsenceTypeBadge
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.SectionCard
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.state.AppUiState
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.Text
import io.github.composefluent.surface.Card
import java.time.LocalDate

@Composable
fun DashboardScreen(
    state: AppUiState,
    onEditAbsence: (Absence) -> Unit,
    onApproveAbsence: (Long) -> Unit,
    onRejectAbsence: (Long) -> Unit,
    onOpenEmployee: (Long) -> Unit,
    onQuickSetup: (companyName: String, state: com.leaveledger.domain.GermanState) -> Unit,
    onAddFirstEmployee: () -> Unit,
    onImportExcel: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == com.leaveledger.ui.i18n.AppLanguage.DE

    val today = remember { LocalDate.now() }
    val todayIso = today.toString()
    val in30DaysIso = today.plusDays(30).toString()
    val empMap = remember(state.employees) { state.employees.associateBy { it.id } }

    // First-run onboarding card when no employees exist yet
    if (state.employees.isEmpty() && !state.isLoading) {
        var companyInput by remember(state.settings.companyName) { androidx.compose.runtime.mutableStateOf(state.settings.companyName) }
        var stateIdx by remember(state.settings.defaultHolidayRegion) {
            androidx.compose.runtime.mutableIntStateOf(
                com.leaveledger.domain.GermanState.entries.indexOf(
                    com.leaveledger.domain.GermanState.fromCode(state.settings.defaultHolidayRegion),
                ),
            )
        }
        val stateLabels = remember(s.language) {
            com.leaveledger.domain.GermanState.entries.map { if (isDe) it.labelDe else it.labelEn }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(
                title = if (isDe) "Willkommen bei Feria — Schnellstart" else "Welcome to Feria — Quick Start",
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isDe) "Richten Sie Ihren Betrieb in zwei Schritten ein. Alle Daten bleiben 100 % lokal auf Ihrem Rechner."
                    else "Set up your company in two quick steps. All data stays 100% local on your computer.",
                    style = FluentTheme.typography.body,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    com.leaveledger.ui.components.LabeledField(s.companyName, Modifier.weight(1f)) {
                        com.leaveledger.ui.components.FluentStringField(companyInput, { companyInput = it }, Modifier.fillMaxWidth())
                    }
                    com.leaveledger.ui.components.LabeledField(s.defaultRegion, Modifier.width(260.dp)) {
                        com.leaveledger.ui.components.FullWidthComboBox(stateLabels, stateIdx, { stateIdx = it }, Modifier.fillMaxWidth())
                    }
                    AccentButton(onClick = {
                        onQuickSetup(companyInput.trim().ifBlank { "Meine Firma" }, com.leaveledger.domain.GermanState.entries[stateIdx])
                    }) {
                        Text(if (isDe) "Speichern & Feiertage ${state.activeYear} laden" else "Save & Load ${state.activeYear} Holidays")
                    }
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentButton(onClick = onAddFirstEmployee) {
                        Text(if (isDe) "+ Erste(n) Mitarbeitende(n) anlegen" else "+ Add First Employee")
                    }
                    Button(onClick = onImportExcel) {
                        Text(s.importExcel)
                    }
                }
            }
        }
        return
    }

    val outToday = remember(state.absences, empMap, todayIso) {
        state.absences.filter { abs ->
            abs.status.isActive &&
                abs.startDate <= todayIso &&
                abs.endDate >= todayIso &&
                empMap[abs.employeeId]?.isActive == true
        }.sortedBy { empMap[it.employeeId]?.sortName }
    }

    val upcoming = remember(state.absences, empMap, todayIso, in30DaysIso) {
        state.absences.filter { abs ->
            abs.status.isActive &&
                abs.startDate > todayIso &&
                abs.startDate <= in30DaysIso &&
                empMap[abs.employeeId]?.isActive == true
        }.sortedBy { it.startDate }
    }

    val pending = remember(state.absences, empMap) {
        state.absences.filter { abs ->
            abs.status == AbsenceStatus.PLANNED &&
                empMap[abs.employeeId]?.isActive == true
        }.sortedBy { it.startDate }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Fluent 2 KPI cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KpiTile(s.statusActiveEmployees, state.activeEmployeeCount.toString(), colors.accent, Modifier.weight(1f))
            KpiTile(s.outToday, outToday.size.toString(), if (outToday.isNotEmpty()) colors.vacationBg else colors.textSecondary, Modifier.weight(1f))
            KpiTile(s.pendingApprovals, pending.size.toString(), if (pending.isNotEmpty()) colors.warningFg else colors.successFg, Modifier.weight(1f))
            KpiTile(s.alertsAndWarnings, state.alerts.size.toString(), if (state.alerts.isNotEmpty()) colors.errorFg else colors.successFg, Modifier.weight(1f))
        }

        // Row 1: Out Today + Pending Approvals
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(
                title = "${s.outToday} ($todayIso)",
                modifier = Modifier.weight(1f),
            ) {
                if (outToday.isEmpty()) {
                    Text(s.nobodyOutToday, color = colors.textMuted)
                } else {
                    outToday.forEach { abs ->
                        val emp = empMap[abs.employeeId] ?: return@forEach
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditAbsence(abs) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.fullName, style = FluentTheme.typography.bodyStrong)
                                Text("${emp.department} · ${abs.startDate} → ${abs.endDate}", style = FluentTheme.typography.caption, color = colors.textSecondary)
                            }
                            AbsenceTypeBadge(abs.type)
                            AbsenceStatusBadge(abs.status)
                        }
                        HorizontalDivider()
                    }
                }
            }

            SectionCard(
                title = "${s.pendingApprovals} (${pending.size})",
                modifier = Modifier.weight(1f),
            ) {
                if (pending.isEmpty()) {
                    Text(s.noPendingApprovals, color = colors.textMuted)
                } else {
                    pending.take(10).forEach { abs ->
                        val emp = empMap[abs.employeeId] ?: return@forEach
                        val calc = WorkdayCalculator.calculateForAbsence(abs, emp, state.holidays)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditAbsence(abs) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(emp.fullName, style = FluentTheme.typography.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${abs.startDate} → ${abs.endDate} (${formatTenths(calc.totalTenths, s.language)}${s.daysUnit})",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                            AbsenceTypeBadge(abs.type)
                            AccentButton(onClick = { onApproveAbsence(abs.id) }) { Text(s.approve) }
                            Button(onClick = { onRejectAbsence(abs.id) }) { Text(s.reject) }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Row 2: Upcoming Absences + Alerts & Warnings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(
                title = "${s.upcomingAbsences} (${s.next30Days})",
                modifier = Modifier.weight(1f),
            ) {
                if (upcoming.isEmpty()) {
                    Text(s.noUpcomingAbsences, color = colors.textMuted)
                } else {
                    upcoming.take(12).forEach { abs ->
                        val emp = empMap[abs.employeeId] ?: return@forEach
                        val calc = WorkdayCalculator.calculateForAbsence(abs, emp, state.holidays)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditAbsence(abs) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(abs.startDate, style = FluentTheme.typography.bodyStrong, modifier = Modifier.width(88.dp))
                            Text(emp.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            AbsenceTypeBadge(abs.type)
                            Text(
                                "${formatTenths(calc.totalTenths, s.language)}${s.daysUnit}",
                                style = FluentTheme.typography.bodyStrong,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }

            SectionCard(
                title = "${s.alertsAndWarnings} (${state.alerts.size})",
                modifier = Modifier.weight(1f),
            ) {
                if (state.alerts.isEmpty()) {
                    Text(s.noAlerts, color = colors.successFg)
                } else {
                    state.alerts.take(12).forEach { alert ->
                        val isWarn = alert.severity == "WARNING"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isWarn) colors.warningBg else colors.accentSubtle)
                                .clickable(enabled = alert.employeeId != null) {
                                    alert.employeeId?.let(onOpenEmployee)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alert.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (isWarn) colors.warningFg else colors.accent,
                                )
                                Text(
                                    text = alert.detail,
                                    fontSize = 11.sp,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Row 3: Department HR Statistics (Sick rate %, Vacation utilization %)
        if (state.departmentStats.isNotEmpty()) {
            val isDe = s.language == com.leaveledger.ui.i18n.AppLanguage.DE
            SectionCard(title = if (isDe) "Abteilungs-Statistik (${state.activeYear})" else "Department Statistics (${state.activeYear})") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(s.department, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.weight(1.4f))
                    Text(if (isDe) "Team" else "Staff", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(60.dp))
                    Text(if (isDe) "Urlaub genommen" else "Vacation Used", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(120.dp))
                    Text(if (isDe) "Urlaubsquote" else "Vacation %", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(95.dp))
                    Text(if (isDe) "Krankheitstage" else "Sick Days", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(105.dp))
                    Text(if (isDe) "Krankenstand" else "Sick Rate", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(95.dp))
                }
                HorizontalDivider()
                state.departmentStats.forEach { st ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(st.department, style = FluentTheme.typography.bodyStrong, modifier = Modifier.weight(1.4f))
                        Text(st.headcount.toString(), modifier = Modifier.width(60.dp))
                        Text("${formatTenths(st.approvedVacationTenths, s.language)} ${s.daysUnit}", modifier = Modifier.width(120.dp))
                        Text(String.format("%.1f %%", st.vacationUtilizationPercent), color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(95.dp))
                        Text("${formatTenths(st.approvedSickTenths, s.language)} ${s.daysUnit}", modifier = Modifier.width(105.dp))
                        Text(
                            text = String.format("%.1f %%", st.sickRatePercent),
                            color = if (st.sickRatePercent >= 5.0) colors.warningFg else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(95.dp),
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLeaveLedgerColors.current
    Card(modifier = modifier, shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(label, style = FluentTheme.typography.caption, color = colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(value, style = FluentTheme.typography.title, color = accent)
        }
    }
}
