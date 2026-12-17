package com.leaveledger.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.data.HolidayPresets
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.GermanState
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import com.leaveledger.ui.components.FluentDatePickerField
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.FullWidthComboBox
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.LabeledField
import com.leaveledger.ui.components.SectionCard
import com.leaveledger.ui.components.parseDaysToTenths
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.state.AppUiState
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import com.leaveledger.ui.theme.ThemeMode
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.CheckBox
import io.github.composefluent.component.Icon
import io.github.composefluent.component.InfoBar
import io.github.composefluent.component.InfoBarSeverity
import io.github.composefluent.component.SubtleButton
import io.github.composefluent.component.Switcher
import io.github.composefluent.component.Text
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.Add
import io.github.composefluent.icons.regular.ArrowDownload
import io.github.composefluent.icons.regular.ArrowUpload
import io.github.composefluent.icons.regular.CalendarLtr
import io.github.composefluent.icons.regular.CalendarMonth
import io.github.composefluent.icons.regular.Database
import io.github.composefluent.icons.regular.Delete
import io.github.composefluent.icons.regular.DocumentTable
import io.github.composefluent.icons.regular.Folder
import io.github.composefluent.icons.regular.People
import io.github.composefluent.icons.regular.Settings
import io.github.composefluent.icons.regular.Sparkle
import io.github.composefluent.icons.regular.Warning
import io.github.composefluent.icons.regular.WeatherSunny
import io.github.composefluent.surface.Card
import java.time.DayOfWeek

@Composable
fun HolidaysScreen(
    state: AppUiState,
    onSaveHolidays: (List<Holiday>, String?) -> Unit,
    onDeleteHoliday: (Long) -> Unit,
    onAddBlackoutPeriod: () -> Unit,
    onDeleteBlackoutPeriod: (Long) -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Feiertage, 1 = Urlaubssperren

    val stateLabels = remember(s.language) {
        GermanState.entries.map { if (isDe) it.labelDe else it.labelEn }
    }
    var presetStateIdx by remember(state.settings.defaultHolidayRegion) {
        mutableIntStateOf(GermanState.entries.indexOf(GermanState.fromCode(state.settings.defaultHolidayRegion)))
    }
    var includeHalfDayEves by remember { mutableStateOf(true) }
    var regionFilter by remember { mutableStateOf("") }

    val yearPrefix = state.activeYear.toString()
    val filteredHolidays = remember(state.holidays, yearPrefix, regionFilter) {
        val rf = regionFilter.trim().lowercase()
        state.holidays.filter { h ->
            h.date.startsWith(yearPrefix) &&
                (rf.isEmpty() || h.regionCode.lowercase().contains(rf) || h.name.lowercase().contains(rf))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Sub-tab switcher: Feiertage | Urlaubssperren
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            io.github.composefluent.component.SelectorBar {
                io.github.composefluent.component.SelectorBarItem(
                    selected = activeSubTab == 0,
                    onSelectedChange = { if (it) activeSubTab = 0 },
                    text = { Text("${s.viewHolidays} (${filteredHolidays.size})") },
                )
                io.github.composefluent.component.SelectorBarItem(
                    selected = activeSubTab == 1,
                    onSelectedChange = { if (it) activeSubTab = 1 },
                    text = { Text((if (isDe) "Urlaubssperren" else "Blackout Periods") + " (${state.blackoutPeriods.size})") },
                )
            }
            if (activeSubTab == 1) {
                Button(onClick = onAddBlackoutPeriod) {
                    Icon(Icons.Regular.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(if (isDe) "Urlaubssperre anlegen" else "Add Blackout")
                }
            }
        }

        if (activeSubTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FluentStringField(
                    value = regionFilter,
                    onValueChange = { regionFilter = it },
                    placeholder = s.quickSearch,
                    modifier = Modifier.width(210.dp),
                )
                Spacer(Modifier.weight(1f))
                FullWidthComboBox(
                    items = stateLabels,
                    selectedIndex = presetStateIdx,
                    onSelect = { presetStateIdx = it },
                    modifier = Modifier.width(245.dp),
                )
                CheckBox(
                    checked = includeHalfDayEves,
                    label = if (isDe) "24. & 31.12. (½)" else "Dec 24 & 31 (½)",
                    onCheckStateChange = { includeHalfDayEves = it },
                )
                Button(onClick = {
                    val chosen = GermanState.entries[presetStateIdx]
                    val holidays = HolidayPresets.forGermanState(chosen, state.activeYear, includeHalfDayEves)
                    onSaveHolidays(holidays, "${chosen.code} (${state.activeYear}): ${holidays.size} Feiertage geladen")
                }) {
                    Text(s.applyPreset)
                }
            }

            Card(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(if (isDe) "Datum" else "Date", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(100.dp))
                        Text(if (isDe) "Region" else "Region", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(80.dp))
                        Text(s.holidayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        Text("${filteredHolidays.size}", fontSize = 11.sp, color = colors.textMuted)
                    }
                    HorizontalDivider()

                    val holidayListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(state = holidayListState, modifier = Modifier.fillMaxSize().padding(end = 10.dp)) {
                            itemsIndexed(filteredHolidays, key = { _, h -> h.id }) { idx, h ->
                                val bg = if (idx % 2 == 1) colors.rowAltBg else colors.surfaceElevated
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Text(h.date, style = FluentTheme.typography.bodyStrong, modifier = Modifier.width(100.dp))
                                    Text(h.regionCode, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                                    Text(h.name, modifier = Modifier.weight(1f))
                                    if (h.isHalfDay) {
                                        Text(s.isHalfDayHoliday, color = colors.warningFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    SubtleButton(onClick = { onDeleteHoliday(h.id) }, iconOnly = true) {
                                        Icon(Icons.Regular.Delete, contentDescription = s.deleteHoliday, modifier = Modifier.size(15.dp))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                        VerticalScrollbar(
                            adapter = rememberScrollbarAdapter(holidayListState),
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp),
                        )
                    }
                }
            }
        } else {
            Card(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(if (isDe) "Zeitraum" else "Period", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(185.dp))
                        Text(s.department, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(140.dp))
                        Text(if (isDe) "Bezeichnung" else "Name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider()
                    if (state.blackoutPeriods.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (isDe) "Keine Urlaubssperren hinterlegt (z. B. Inventur, Hochsaison)." else "No blackout periods configured.", color = colors.textMuted)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(state.blackoutPeriods, key = { _, bp -> bp.id }) { idx, bp ->
                                val bg = if (idx % 2 == 1) colors.rowAltBg else colors.surfaceElevated
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Text("${bp.startDate} → ${bp.endDate}", style = FluentTheme.typography.bodyStrong, modifier = Modifier.width(185.dp))
                                    Text(bp.department ?: (if (isDe) "Firmenweit" else "All"), color = colors.warningFg, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(140.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bp.name, style = FluentTheme.typography.bodyStrong)
                                        if (bp.notes.isNotBlank()) {
                                            Text(bp.notes, style = FluentTheme.typography.caption, color = colors.textSecondary)
                                        }
                                    }
                                    SubtleButton(onClick = { onDeleteBlackoutPeriod(bp.id) }, iconOnly = true) {
                                        Icon(Icons.Regular.Delete, contentDescription = s.delete, modifier = Modifier.size(15.dp))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FluentSettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = FluentTheme.typography.bodyStrong,
        color = LocalLeaveLedgerColors.current.textPrimary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

/**
 * Authentic Windows 11 / Fluent Design 2 settings row card:
 * Icon + Title + Subtitle on the left, aligned control(s) on the right.
 */
@Composable
private fun FluentSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    control: @Composable () -> Unit,
) {
    val colors = LocalLeaveLedgerColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = title, style = FluentTheme.typography.bodyStrong)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = FluentTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
            control()
        }
    }
}

@Composable
fun ReportsDataScreen(
    state: AppUiState,
    onImportExcel: () -> Unit,
    onExportMonthlyXlsx: (month1to12: Int) -> Unit,
    onExportDatevCsv: (month1to12: Int) -> Unit,
    onExportAnnualXlsx: () -> Unit,
    onExportAccrualXlsx: () -> Unit,
    onExportStatementXlsx: (com.leaveledger.domain.Employee) -> Unit,
    onExportStatementPdf: (com.leaveledger.domain.Employee) -> Unit,
    onExportBUrlGNoticePdf: (com.leaveledger.domain.Employee) -> Unit,
    onExportIcsCalendar: (employee: com.leaveledger.domain.Employee?) -> Unit,
    onExportCsv: () -> Unit,
    onBackupDb: () -> Unit,
    onRestoreDb: () -> Unit,
    onOpenDbFolder: () -> Unit,
    onRequestYearEndCarryover: () -> Unit,
    onOpenCompanyClosure: () -> Unit,
) {
    val s = LocalStrings.current
    val isDe = s.language == AppLanguage.DE
    var selectedExportMonth by remember { mutableIntStateOf(java.time.LocalDate.now().monthValue - 1) } // 0..11
    val monthNames = remember(s.language) { (1..12).map { s.monthFull(it) } }
    val activeEmployees = remember(state.employees) { state.employees.filter { it.isActive } }
    var selectedEmpIdx by remember(activeEmployees, state.selectedEmployeeId) {
        val idx = activeEmployees.indexOfFirst { it.id == state.selectedEmployeeId }.takeIf { it >= 0 } ?: 0
        mutableIntStateOf(idx)
    }
    var icsScopeIdx by remember { mutableIntStateOf(0) } // 0 = Ganzes Team, 1..N = employee
    val chosenEmployee = activeEmployees.getOrNull(selectedEmpIdx)

    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FluentSettingsSectionHeader(s.groupImport)
            FluentSettingRow(
                icon = Icons.Regular.ArrowUpload,
                title = s.importExcel,
                subtitle = if (isDe) "Vorhandene Excel-Listen (.xlsx) mit Spaltenzuordnung und Testlauf importieren."
                else "Import legacy .xlsx spreadsheets with flexible column mapping and dry-run validation.",
            ) {
                Button(onClick = onImportExcel) {
                    Icon(Icons.Regular.ArrowUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(if (isDe) "Import starten" else "Start Import")
                }
            }

            FluentSettingsSectionHeader("${s.groupExports} (${state.activeYear})")
            FluentSettingRow(
                icon = Icons.Regular.CalendarMonth,
                title = s.exportMonthlyXlsx,
                subtitle = if (isDe) "Farbcodierte Monatsmatrix nach Abteilungen gruppiert inkl. Legende."
                else "Color-coded monthly team matrix grouped by department with legend.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FullWidthComboBox(
                        items = monthNames,
                        selectedIndex = selectedExportMonth,
                        onSelect = { selectedExportMonth = it },
                        modifier = Modifier.width(135.dp),
                    )
                    Button(onClick = { onExportMonthlyXlsx(selectedExportMonth + 1) }) {
                        Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(if (isDe) "Exportieren" else "Export")
                    }
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.DocumentTable,
                title = s.exportAnnualXlsx,
                subtitle = if (isDe) "Jahresansprüche, Übertrag, verbrauchte, geplante und verbleibende Tage."
                else "Entitlements, carryover, used, planned, remaining, and sick-day totals.",
            ) {
                Button(onClick = onExportAnnualXlsx) {
                    Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(if (isDe) "Exportieren" else "Export")
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.People,
                title = if (isDe) "Mitarbeiternachweis" else "Employee Statement",
                subtitle = if (isDe) "Druckfertiger Einzelnachweis (PDF oder Excel) für eine Person."
                else "Printable individual statement (PDF or Excel) for an employee.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (activeEmployees.isNotEmpty()) {
                        FullWidthComboBox(
                            items = activeEmployees.map { it.fullName },
                            selectedIndex = selectedEmpIdx.coerceIn(0, activeEmployees.lastIndex),
                            onSelect = { selectedEmpIdx = it },
                            modifier = Modifier.width(175.dp),
                        )
                    }
                    Button(
                        onClick = { chosenEmployee?.let(onExportStatementPdf) },
                        disabled = chosenEmployee == null,
                    ) {
                        Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("PDF")
                    }
                    Button(
                        onClick = { chosenEmployee?.let(onExportStatementXlsx) },
                        disabled = chosenEmployee == null,
                    ) {
                        Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Excel")
                    }
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.ArrowDownload,
                title = s.exportCsv,
                subtitle = if (isDe) "Rohdaten aller Abwesenheiten als CSV-Tabelle für die Weiterverarbeitung."
                else "Raw absence table exported as RFC-4180 CSV.",
            ) {
                Button(onClick = onExportCsv) {
                    Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("CSV")
                }
            }

            FluentSettingsSectionHeader(if (isDe) "Steuerbüro, Kalender & Arbeitsrecht" else "Payroll, Calendar & Legal")
            FluentSettingRow(
                icon = Icons.Regular.DocumentTable,
                title = if (isDe) "DATEV / Steuerbüro Fehlzeiten-Export (CSV)" else "DATEV / Payroll Absences (CSV)",
                subtitle = if (isDe) "Monatliche Fehlzeiten mit DATEV-Schlüsseln (U, KR, EZ, UNB), Kalendertagen & AU-Status."
                else "Monthly payroll export with German DATEV absence codes and AU status.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { onExportDatevCsv(selectedExportMonth + 1) }) {
                        Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("DATEV (${s.monthShort(selectedExportMonth + 1)})")
                    }
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.DocumentTable,
                title = if (isDe) "Urlaubsrückstellungen nach HGB (.xlsx)" else "Vacation Accrual Report (.xlsx)",
                subtitle = if (isDe) "Offene Urlaubstage & -stunden pro Person und Gesamtsumme für Buchhaltung / Steuerberater."
                else "Open vacation days and hours per employee for accounting / year-end accrual.",
            ) {
                Button(onClick = onExportAccrualXlsx) {
                    Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Excel")
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.CalendarLtr,
                title = if (isDe) "Outlook / Apple Kalender-Export (.ics)" else "Outlook / Apple Calendar (.ics)",
                subtitle = if (isDe) "Standard-iCalendar-Datei zum direkten Import in Outlook, Teams oder Apple Kalender."
                else "Standard RFC-5545 .ics file for Outlook, Teams, or Apple Calendar.",
            ) {
                val icsItems = listOf(if (isDe) "Ganzes Team" else "Full Team") + activeEmployees.map { it.fullName }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FullWidthComboBox(
                        items = icsItems,
                        selectedIndex = icsScopeIdx.coerceIn(0, icsItems.lastIndex),
                        onSelect = { icsScopeIdx = it },
                        modifier = Modifier.width(175.dp),
                    )
                    Button(onClick = {
                        val emp = if (icsScopeIdx == 0) null else activeEmployees.getOrNull(icsScopeIdx - 1)
                        onExportIcsCalendar(emp)
                    }) {
                        Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(".ics")
                    }
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.Warning,
                title = if (isDe) "Resturlaubs-Hinweisbrief § 7 Abs. 3 BUrlG (PDF)" else "§ 7 BUrlG Carryover Notice (PDF)",
                subtitle = chosenEmployee?.let {
                    if (isDe) "Rechtssichere Mitteilung (Hinweisobliegenheit) über Resturlaub & Verfalldatum für ${it.fullName}."
                    else "Formal statutory carryover notice letter for ${it.fullName}."
                } ?: if (isDe) "Bitte zuerst Mitarbeitende anlegen." else "Please add an employee first.",
            ) {
                Button(
                    onClick = { chosenEmployee?.let(onExportBUrlGNoticePdf) },
                    disabled = chosenEmployee == null,
                ) {
                    Icon(Icons.Regular.ArrowDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("PDF Brief")
                }
            }

            FluentSettingsSectionHeader(if (isDe) "Team-Aktionen & Datenbank" else "Team Actions & Database")
            FluentSettingRow(
                icon = Icons.Regular.CalendarMonth,
                title = if (isDe) "Betriebsferien / Massen-Abwesenheit" else "Company Closure / Bulk Absence",
                subtitle = if (isDe) "Einen Zeitraum (z. B. Betriebsurlaub) gesammelt für das ganze Team oder eine Abteilung eintragen."
                else "Create a shared absence (e.g. company shutdown) for all active employees or one department.",
            ) {
                Button(onClick = onOpenCompanyClosure) {
                    Text(if (isDe) "Zeitraum eintragen" else "Create Closure")
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.CalendarLtr,
                title = if (isDe) "Jahreswechsel & Resturlaub-Übertrag (${state.activeYear} → ${state.activeYear + 1})"
                else "Year-End Carryover (${state.activeYear} → ${state.activeYear + 1})",
                subtitle = if (isDe) "Übernimmt den verbleibenden Resturlaub aller aktiven Mitarbeitenden als Übertrag ins Folgejahr."
                else "Copies remaining vacation balances of all active employees as carryover into next year.",
            ) {
                Button(onClick = onRequestYearEndCarryover) {
                    Text(if (isDe) "Übertrag ausführen" else "Run Carryover")
                }
            }
            FluentSettingRow(
                icon = Icons.Regular.Database,
                title = s.backupDatabase,
                subtitle = if (isDe) "Konsistente Online-Sicherung (SQLite VACUUM INTO) erstellen oder wiederherstellen."
                else "Create a WAL-safe hot backup (VACUUM INTO) or restore an existing backup.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onBackupDb) { Text(s.backupDatabase) }
                    Button(onClick = onRestoreDb) { Text(s.restoreDatabase) }
                    Button(onClick = onOpenDbFolder) {
                        Icon(Icons.Regular.Folder, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(s.openDbFolder)
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogScreen(state: AppUiState) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val isDe = s.language == AppLanguage.DE
    var search by remember { mutableStateOf("") }
    var typeFilterIdx by remember { mutableIntStateOf(0) }

    val entityTypes = listOf("ALL", "EMPLOYEE", "ABSENCE", "ENTITLEMENT", "HOLIDAY", "BLACKOUT", "IMPORT")
    val typeLabels = if (isDe) {
        listOf("Alle Bereiche", "Mitarbeitende", "Abwesenheiten", "Urlaubsansprüche", "Feiertage", "Urlaubssperren", "Import")
    } else {
        listOf("All Areas", "Employees", "Absences", "Entitlements", "Holidays", "Blackout Periods", "Import")
    }

    fun localizeEntity(raw: String): String = if (!isDe) raw else when (raw.uppercase()) {
        "EMPLOYEE" -> "Mitarbeitende"
        "ABSENCE" -> "Abwesenheit"
        "ENTITLEMENT" -> "Urlaubsanspruch"
        "HOLIDAY" -> "Feiertag"
        "BLACKOUT" -> "Urlaubssperre"
        "IMPORT" -> "Import"
        else -> raw
    }

    fun localizeAction(raw: String): String = if (!isDe) raw else when (raw.uppercase()) {
        "CREATE" -> "Angelegt"
        "UPDATE" -> "Geändert"
        "DELETE" -> "Gelöscht"
        "ARCHIVE" -> "Archiviert"
        "RESTORE" -> "Reaktiviert"
        "STATUS" -> "Status geändert"
        "UPSERT" -> "Gespeichert"
        "UPSERT_BATCH" -> "Vorlage geladen"
        "EXCEL_EMPLOYEES" -> "Excel-Import"
        "EXCEL_ABSENCES" -> "Excel-Import"
        else -> raw
    }

    val selectedType = entityTypes[typeFilterIdx]
    val filtered = remember(state.auditEntries, search, selectedType) {
        val q = search.trim().lowercase()
        state.auditEntries.filter { e ->
            (selectedType == "ALL" || e.entityType.equals(selectedType, ignoreCase = true)) &&
                (q.isEmpty() || e.summary.lowercase().contains(q) || e.action.lowercase().contains(q) || e.entityType.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FluentStringField(
                value = search,
                onValueChange = { search = it },
                placeholder = s.quickSearch,
                modifier = Modifier.width(240.dp),
            )
            FullWidthComboBox(
                items = typeLabels,
                selectedIndex = typeFilterIdx,
                onSelect = { typeFilterIdx = it },
                modifier = Modifier.width(180.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${filtered.size} " + if (isDe) "Einträge" else "entries",
                style = FluentTheme.typography.caption,
                color = colors.textMuted,
            )
        }

        Card(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(if (isDe) "Zeitstempel" else "Timestamp", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(145.dp))
                    Text(if (isDe) "Bereich" else "Area", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(115.dp))
                    Text(if (isDe) "Aktion" else "Action", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(120.dp))
                    Text(if (isDe) "Beschreibung" else "Summary", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.weight(1f))
                }
                HorizontalDivider()

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (isDe) "Keine Protokolleinträge vorhanden." else "No audit entries found.", color = colors.textMuted)
                    }
                } else {
                    val auditListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(state = auditListState, modifier = Modifier.fillMaxSize().padding(end = 10.dp)) {
                            itemsIndexed(filtered, key = { _, e -> e.id }) { idx, entry ->
                                val bg = if (idx % 2 == 1) colors.rowAltBg else colors.surfaceElevated
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = entry.createdAt.take(19).replace('T', ' '),
                                        style = FluentTheme.typography.caption,
                                        color = colors.textSecondary,
                                        modifier = Modifier.width(145.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(115.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.accentSubtle)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = localizeEntity(entry.entityType),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.accent,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = localizeAction(entry.action),
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.width(120.dp),
                                    )
                                    Text(
                                        text = entry.summary,
                                        style = FluentTheme.typography.body,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                        VerticalScrollbar(
                            adapter = rememberScrollbarAdapter(auditListState),
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: AppUiState,
    onSaveSettings: (AppSettings) -> Unit,
    onLoadStateHolidays: (GermanState) -> Unit,
    onSwitchDatabase: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val cur = state.settings
    val isDe = s.language == AppLanguage.DE

    val stateLabels = remember(s.language) {
        GermanState.entries.map { if (isDe) it.labelDe else it.labelEn }
    }

    var companyName by remember(cur) { mutableStateOf(cur.companyName) }
    var defaultRegionIdx by remember(cur) {
        mutableIntStateOf(GermanState.entries.indexOf(GermanState.fromCode(cur.defaultHolidayRegion)))
    }
    var defaultBaseDaysText by remember(cur) { mutableStateOf(formatTenths(cur.defaultBaseDaysTenths, s.language)) }
    var defaultExpiryMd by remember(cur) { mutableStateOf(cur.defaultCarryoverExpiryMonthDay) }
    var enforceExpiry by remember(cur) { mutableStateOf(cur.enforceCarryoverExpiry) }
    var deptThresholdText by remember(cur) { mutableStateOf(cur.deptWarningThreshold.toString()) }
    var defaultMask by remember(cur) { mutableIntStateOf(cur.defaultWorkDaysMask) }
    var themeIdx by remember(cur) { mutableIntStateOf(ThemeMode.entries.indexOf(ThemeMode.fromCode(cur.themeMode))) }
    var langIdx by remember(cur) {
        mutableIntStateOf(AppLanguage.entries.indexOf(AppLanguage.fromCode(cur.language.takeIf(String::isNotBlank))))
    }
    var autoBackup by remember(cur) { mutableStateOf(cur.autoBackupOnExit) }
    var keepBackupsText by remember(cur) { mutableStateOf(cur.keepLastBackups.toString()) }

    fun buildCurrentSettings(
        overrideThemeIdx: Int = themeIdx,
        overrideLangIdx: Int = langIdx,
        overrideRegionIdx: Int = defaultRegionIdx,
        overrideEnforceExpiry: Boolean = enforceExpiry,
        overrideAutoBackup: Boolean = autoBackup,
        overrideMask: Int = defaultMask,
    ): AppSettings = cur.copy(
        companyName = companyName.trim().ifBlank { "Meine Firma" },
        defaultHolidayRegion = GermanState.entries[overrideRegionIdx].code,
        defaultBaseDaysTenths = parseDaysToTenths(defaultBaseDaysText) ?: cur.defaultBaseDaysTenths,
        defaultCarryoverExpiryMonthDay = defaultExpiryMd.trim(),
        enforceCarryoverExpiry = overrideEnforceExpiry,
        deptWarningThreshold = deptThresholdText.trim().toIntOrNull()?.coerceAtLeast(1) ?: cur.deptWarningThreshold,
        defaultWorkDaysMask = overrideMask,
        themeMode = ThemeMode.entries[overrideThemeIdx].code,
        language = AppLanguage.entries[overrideLangIdx].code,
        autoBackupOnExit = overrideAutoBackup,
        keepLastBackups = keepBackupsText.trim().toIntOrNull()?.coerceAtLeast(1) ?: cur.keepLastBackups,
    )

    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (state.isCloudDbPath) {
                InfoBar(
                    title = { Text(if (isDe) "Cloud-Ordner erkannt" else "Cloud-synced folder detected") },
                    message = { Text(s.cloudFolderWarning) },
                    severity = InfoBarSeverity.Warning,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }

            // --- Allgemein & Urlaubsregeln ---
            FluentSettingsSectionHeader(if (isDe) "Allgemein & Urlaubsregeln" else "General & Leave Rules")

            FluentSettingRow(
                icon = Icons.Regular.Settings,
                title = s.companyName,
                subtitle = if (isDe) "Wird im Fenstertitel und in Excel-Berichten angezeigt." else "Shown in the window title and Excel reports.",
            ) {
                FluentStringField(companyName, { companyName = it }, Modifier.width(260.dp))
            }

            FluentSettingRow(
                icon = Icons.Regular.WeatherSunny,
                title = s.defaultRegion,
                subtitle = if (isDe) "Standard-Bundesland für neue Mitarbeitende und Feiertagsvorlagen." else "Default German state for new employees and holiday presets.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FullWidthComboBox(
                        items = stateLabels,
                        selectedIndex = defaultRegionIdx,
                        onSelect = { idx ->
                            defaultRegionIdx = idx
                            onSaveSettings(buildCurrentSettings(overrideRegionIdx = idx))
                        },
                        modifier = Modifier.width(250.dp),
                    )
                    Button(onClick = {
                        val chosen = GermanState.entries[defaultRegionIdx]
                        onSaveSettings(buildCurrentSettings(overrideRegionIdx = defaultRegionIdx))
                        onLoadStateHolidays(chosen)
                    }) {
                        Text(if (isDe) "Feiertage ${state.activeYear} laden" else "Load ${state.activeYear}")
                    }
                }
            }

            FluentSettingRow(
                icon = Icons.Regular.CalendarLtr,
                title = s.defaultBaseDays,
                subtitle = if (isDe) "Standard-Jahresurlaubsanspruch für neu angelegte Mitarbeitende." else "Default annual vacation entitlement for newly added employees.",
            ) {
                FluentStringField(defaultBaseDaysText, { defaultBaseDaysText = it }, Modifier.width(120.dp))
            }

            FluentSettingRow(
                icon = Icons.Regular.CalendarMonth,
                title = s.workingDays,
                subtitle = if (isDe) "Standard-Arbeitswoche (pro Person individuell anpassbar)." else "Default working week (customizable per employee).",
            ) {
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
                        val active = WorkDaysMask.worksOn(defaultMask, dow)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) colors.accentSubtle else colors.surfaceSubtle)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(4.dp))
                                .clickable {
                                    val updated = WorkDaysMask.withDay(defaultMask, dow, !active)
                                    defaultMask = updated
                                    onSaveSettings(buildCurrentSettings(overrideMask = updated))
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(label, color = if (active) colors.accent else colors.textMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            FluentSettingRow(
                icon = Icons.Regular.Warning,
                title = s.enforceCarryoverExpiry,
                subtitle = if (isDe) "Standard-Verfalldatum (MM-TT): Resturlaub aus dem Vorjahr verfällt nach diesem Datum."
                else "Default carryover expiry (MM-DD): unused carryover expires after this date.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FluentStringField(defaultExpiryMd, { defaultExpiryMd = it }, Modifier.width(96.dp), placeholder = "03-31")
                    Switcher(
                        checked = enforceExpiry,
                        onCheckStateChange = {
                            enforceExpiry = it
                            onSaveSettings(buildCurrentSettings(overrideEnforceExpiry = it))
                        },
                    )
                }
            }

            FluentSettingRow(
                icon = Icons.Regular.People,
                title = s.deptWarningThreshold,
                subtitle = if (isDe) "Warnung anzeigen, wenn mindestens so viele Personen einer Abteilung gleichzeitig fehlen."
                else "Show a warning when this many employees in the same department are absent concurrently.",
            ) {
                FluentStringField(deptThresholdText, { deptThresholdText = it }, Modifier.width(120.dp))
            }

            // --- Erscheinungsbild & Sprache ---
            FluentSettingsSectionHeader("${s.themeLabel} & ${s.languageLabel}")

            FluentSettingRow(
                icon = Icons.Regular.Sparkle,
                title = s.themeLabel,
                subtitle = if (isDe) "Hell, Dunkel oder automatisch am Betriebssystem orientieren." else "Choose Light, Dark, or match your system.",
            ) {
                FullWidthComboBox(
                    items = listOf(s.themeSystem, s.themeLight, s.themeDark),
                    selectedIndex = themeIdx,
                    onSelect = { idx ->
                        themeIdx = idx
                        onSaveSettings(buildCurrentSettings(overrideThemeIdx = idx))
                    },
                    modifier = Modifier.width(220.dp),
                )
            }

            FluentSettingRow(
                icon = Icons.Regular.Settings,
                title = s.languageLabel,
                subtitle = if (isDe) "Sprache der Benutzeroberfläche und Zahlenformatierung." else "Interface language and decimal formatting.",
            ) {
                FullWidthComboBox(
                    items = AppLanguage.entries.map { it.displayName },
                    selectedIndex = langIdx,
                    onSelect = { idx ->
                        langIdx = idx
                        onSaveSettings(buildCurrentSettings(overrideLangIdx = idx))
                    },
                    modifier = Modifier.width(220.dp),
                )
            }

            // Custom absence type colors
            val swatchPalette = listOf("#0067C0", "#0078D4", "#D13438", "#E05260", "#107C10", "#008272", "#744DA9", "#CA5010", "#6B6E75")
            FluentSettingRow(
                icon = Icons.Regular.Sparkle,
                title = if (isDe) "Farben für Abwesenheitsarten" else "Absence Type Colors",
                subtitle = if (isDe) "Farbcode pro Abwesenheitsart für Matrix und Badges anpassen." else "Customize colors for matrix cells and badges.",
            ) {
                Button(onClick = { onSaveSettings(cur.copy(customTypeColors = emptyMap())) }) {
                    Text(if (isDe) "Standard" else "Reset")
                }
            }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.leaveledger.domain.AbsenceType.entries.forEach { absType ->
                        val activeHex = cur.customTypeColors[absType]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            com.leaveledger.ui.components.AbsenceTypeBadge(absType)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                swatchPalette.forEach { hex ->
                                    val c = com.leaveledger.ui.theme.parseHexColorOrNull(hex) ?: colors.accent
                                    val selected = activeHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(c)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) colors.textPrimary else colors.border,
                                                shape = RoundedCornerShape(11.dp),
                                            )
                                            .clickable {
                                                val updated = cur.customTypeColors + (absType to hex)
                                                onSaveSettings(buildCurrentSettings().copy(customTypeColors = updated))
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Datenbank & Sicherung ---
            FluentSettingsSectionHeader(s.groupDatabase)

            FluentSettingRow(
                icon = Icons.Regular.Database,
                title = s.databasePath,
                subtitle = state.dbPath.toAbsolutePath().toString(),
            ) {
                Button(onClick = onSwitchDatabase) { Text(s.switchDatabase) }
            }

            FluentSettingRow(
                icon = Icons.Regular.Folder,
                title = s.autoBackupOnExit,
                subtitle = if (isDe) "Erstellt beim Beenden automatisch eine Sicherung und behält die letzten N Dateien."
                else "Automatically creates a backup on exit and retains the last N backups.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FluentStringField(keepBackupsText, { keepBackupsText = it }, Modifier.width(80.dp))
                    Switcher(
                        checked = autoBackup,
                        onCheckStateChange = {
                            autoBackup = it
                            onSaveSettings(buildCurrentSettings(overrideAutoBackup = it))
                        },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                AccentButton(onClick = { onSaveSettings(buildCurrentSettings()) }) { Text(s.saveSettings) }
            }
        }
    }
}
