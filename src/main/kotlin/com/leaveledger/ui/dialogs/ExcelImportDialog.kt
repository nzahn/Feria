package com.leaveledger.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.data.AbsenceColumnMapping
import com.leaveledger.data.AbsenceImportDryRun
import com.leaveledger.data.EmployeeColumnMapping
import com.leaveledger.data.EmployeeImportDryRun
import com.leaveledger.data.ExcelService
import com.leaveledger.data.ExcelWorkbookPreview
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AppSettings
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Entitlement
import com.leaveledger.ui.components.FullWidthComboBox
import com.leaveledger.ui.components.LabeledField
import com.leaveledger.ui.components.ModalDialogShell
import com.leaveledger.ui.components.pickFileNative
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.ComboBox
import io.github.composefluent.component.Text
import kotlinx.coroutines.launch

@Composable
fun ExcelImportDialog(
    activeYear: Int,
    employees: List<Employee>,
    settings: AppSettings,
    savedPresets: Map<String, String>,
    onSavePreset: (name: String, serialized: String) -> Unit,
    onDeletePreset: (name: String) -> Unit,
    onCommitEmployees: suspend (List<Pair<Employee, Entitlement?>>) -> Int,
    onCommitAbsences: suspend (List<Absence>) -> Int,
    onCompleted: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val scope = rememberCoroutineScope()
    val isDe = s.language == com.leaveledger.ui.i18n.AppLanguage.DE

    var preview by remember { mutableStateOf<ExcelWorkbookPreview?>(null) }
    var sheetIdx by remember { mutableIntStateOf(0) }
    var modeIdx by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var selectedPresetIdx by remember { mutableIntStateOf(0) }

    var empNumCol by remember { mutableIntStateOf(0) }
    var firstNameCol by remember { mutableIntStateOf(0) }
    var lastNameCol by remember { mutableIntStateOf(0) }
    var deptCol by remember { mutableIntStateOf(0) }
    var roleCol by remember { mutableIntStateOf(0) }
    var emailCol by remember { mutableIntStateOf(0) }
    var hireCol by remember { mutableIntStateOf(0) }
    var regionCol by remember { mutableIntStateOf(0) }
    var baseDaysCol by remember { mutableIntStateOf(0) }
    var carryDaysCol by remember { mutableIntStateOf(0) }

    var absEmpCol by remember { mutableIntStateOf(0) }
    var absTypeCol by remember { mutableIntStateOf(0) }
    var absStatusCol by remember { mutableIntStateOf(0) }
    var absStartCol by remember { mutableIntStateOf(0) }
    var absEndCol by remember { mutableIntStateOf(0) }
    var absNotesCol by remember { mutableIntStateOf(0) }

    var empDryRun by remember { mutableStateOf<EmployeeImportDryRun?>(null) }
    var absDryRun by remember { mutableStateOf<AbsenceImportDryRun?>(null) }

    val activeSheet = preview?.sheets?.getOrNull(sheetIdx)
    val columnOptions = remember(activeSheet) {
        listOf("(${s.none})") + (activeSheet?.headers ?: emptyList())
    }
    fun toCol(comboIdx: Int): Int? = if (comboIdx <= 0) null else comboIdx - 1

    fun autoSuggestMappings(headers: List<String>) {
        fun find(vararg needles: String): Int {
            val idx = headers.indexOfFirst { h -> needles.any { h.lowercase().contains(it) } }
            return if (idx >= 0) idx + 1 else 0
        }
        empNumCol = find("number", "nr", "pers", "id")
        firstNameCol = find("first", "vorname")
        lastNameCol = find("last", "nachname", "surname")
        deptCol = find("dept", "abteil", "team")
        roleCol = find("role", "title", "pos")
        emailCol = find("mail")
        hireCol = find("hire", "eintritt", "start")
        regionCol = find("region", "land", "state")
        baseDaysCol = find("base", "anspruch", "urlaub", "entitle")
        carryDaysCol = find("carry", "übertrag", "rest")

        absEmpCol = find("employee", "mitarbeit", "name", "pers")
        absTypeCol = find("type", "art", "grund")
        absStatusCol = find("status")
        absStartCol = find("start", "von", "from", "begin")
        absEndCol = find("end", "bis", "to")
        absNotesCol = find("note", "bemerk", "komment")
    }

    ModalDialogShell(
        title = s.excelImportTitle,
        onDismiss = onDismiss,
        widthDp = 680,
        footer = {
            Button(onClick = onDismiss) { Text(s.close) }
            Spacer(Modifier.width(8.dp))
            Button(
                disabled = preview == null || activeSheet == null || busy,
                onClick = {
                    val p = preview ?: return@Button
                    val sh = activeSheet ?: return@Button
                    busy = true
                    errorMsg = null
                    scope.launch {
                        try {
                            if (modeIdx == 0) {
                                empDryRun = ExcelService.dryRunEmployees(
                                    file = p.file,
                                    sheetName = sh.sheetName,
                                    mapping = EmployeeColumnMapping(
                                        employeeNumberCol = toCol(empNumCol),
                                        firstNameCol = toCol(firstNameCol),
                                        lastNameCol = toCol(lastNameCol),
                                        departmentCol = toCol(deptCol),
                                        roleCol = toCol(roleCol),
                                        emailCol = toCol(emailCol),
                                        hireDateCol = toCol(hireCol),
                                        regionCol = toCol(regionCol),
                                        baseDaysCol = toCol(baseDaysCol),
                                        carryoverDaysCol = toCol(carryDaysCol),
                                    ),
                                    activeYear = activeYear,
                                    defaultRegion = settings.defaultHolidayRegion,
                                    defaultWorkDaysMask = settings.defaultWorkDaysMask,
                                )
                                absDryRun = null
                            } else {
                                absDryRun = ExcelService.dryRunAbsences(
                                    file = p.file,
                                    sheetName = sh.sheetName,
                                    mapping = AbsenceColumnMapping(
                                        employeeIdentifierCol = toCol(absEmpCol),
                                        typeCol = toCol(absTypeCol),
                                        statusCol = toCol(absStatusCol),
                                        startDateCol = toCol(absStartCol),
                                        endDateCol = toCol(absEndCol),
                                        notesCol = toCol(absNotesCol),
                                    ),
                                    existingEmployees = employees,
                                )
                                empDryRun = null
                            }
                        } catch (e: Exception) {
                            errorMsg = e.message ?: e.toString()
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text(s.dryRunValidate) }
            Spacer(Modifier.width(8.dp))
            val canCommit = !busy && ((modeIdx == 0 && (empDryRun?.validRows?.isNotEmpty() == true)) ||
                (modeIdx == 1 && (absDryRun?.validRows?.isNotEmpty() == true)))
            AccentButton(
                disabled = !canCommit,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val count = if (modeIdx == 0) {
                                onCommitEmployees(empDryRun!!.validRows)
                            } else {
                                onCommitAbsences(absDryRun!!.validRows)
                            }
                            onCompleted("${s.importSuccess}: $count")
                            onDismiss()
                        } catch (e: Exception) {
                            errorMsg = e.message ?: e.toString()
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text(s.commitImport) }
        },
    ) {
        Column(
            modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = {
                    val chosen = pickFileNative(s.excelImportTitle, save = false, extensionFilter = ".xlsx")
                    if (chosen != null) {
                        busy = true
                        errorMsg = null
                        empDryRun = null
                        absDryRun = null
                        scope.launch {
                            try {
                                val loaded = ExcelService.inspectWorkbook(chosen)
                                preview = loaded
                                sheetIdx = 0
                                loaded.sheets.firstOrNull()?.let { autoSuggestMappings(it.headers) }
                            } catch (e: Exception) {
                                errorMsg = e.message ?: e.toString()
                            } finally {
                                busy = false
                            }
                        }
                    }
                }) { Text(s.chooseXlsxFile) }
                Text(
                    text = preview?.file?.fileName?.toString() ?: "—",
                    style = FluentTheme.typography.bodyStrong,
                    color = colors.textSecondary,
                )
            }

            if (errorMsg != null) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(colors.errorBg).padding(10.dp),
                ) {
                    Text("${s.errorPrefix}: $errorMsg", color = colors.errorFg, style = FluentTheme.typography.caption)
                }
            }

            if (preview != null && activeSheet != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    LabeledField(s.selectSheet, Modifier.weight(1f)) {
                        FullWidthComboBox(
                            items = preview!!.sheets.map { "${it.sheetName} (${it.totalDataRows})" },
                            selectedIndex = sheetIdx,
                            onSelect = { idx ->
                                sheetIdx = idx
                                empDryRun = null
                                absDryRun = null
                                preview!!.sheets.getOrNull(idx)?.let { sh -> autoSuggestMappings(sh.headers) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    LabeledField(s.importMode, Modifier.weight(1f)) {
                        FullWidthComboBox(
                            items = listOf(s.importModeEmployees, s.importModeAbsences),
                            selectedIndex = modeIdx,
                            onSelect = { idx ->
                                modeIdx = idx
                                empDryRun = null
                                absDryRun = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Text(s.mapColumns, style = FluentTheme.typography.bodyStrong)

                // Saved mapping presets bar
                val presetNames = remember(savedPresets) { savedPresets.keys.sorted() }
                fun serializeMapping(): String =
                    listOf(
                        modeIdx, empNumCol, firstNameCol, lastNameCol, deptCol, roleCol, emailCol, hireCol, regionCol, baseDaysCol, carryDaysCol,
                        absEmpCol, absTypeCol, absStatusCol, absStartCol, absEndCol, absNotesCol,
                    ).joinToString(",")

                fun applySerializedMapping(raw: String) {
                    val nums = raw.split(",").mapNotNull { it.toIntOrNull() }
                    if (nums.size < 17) return
                    val maxIdx = columnOptions.lastIndex
                    fun c(v: Int) = v.coerceIn(0, maxIdx)
                    modeIdx = nums[0].coerceIn(0, 1)
                    empNumCol = c(nums[1]); firstNameCol = c(nums[2]); lastNameCol = c(nums[3])
                    deptCol = c(nums[4]); roleCol = c(nums[5]); emailCol = c(nums[6])
                    hireCol = c(nums[7]); regionCol = c(nums[8]); baseDaysCol = c(nums[9]); carryDaysCol = c(nums[10])
                    absEmpCol = c(nums[11]); absTypeCol = c(nums[12]); absStatusCol = c(nums[13])
                    absStartCol = c(nums[14]); absEndCol = c(nums[15]); absNotesCol = c(nums[16])
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (presetNames.isNotEmpty()) {
                        FullWidthComboBox(
                            items = listOf(if (isDe) "Vorlage laden..." else "Load preset...") + presetNames,
                            selectedIndex = selectedPresetIdx.coerceIn(0, presetNames.size),
                            onSelect = { idx ->
                                selectedPresetIdx = idx
                                if (idx > 0) {
                                    val name = presetNames[idx - 1]
                                    savedPresets[name]?.let(::applySerializedMapping)
                                    presetNameInput = name
                                }
                            },
                            modifier = Modifier.width(180.dp),
                        )
                        if (selectedPresetIdx > 0) {
                            Button(onClick = {
                                val name = presetNames[selectedPresetIdx - 1]
                                onDeletePreset(name)
                                selectedPresetIdx = 0
                            }) { Text(s.delete) }
                        }
                    }
                    com.leaveledger.ui.components.FluentStringField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        placeholder = if (isDe) "Vorlagenname..." else "Preset name...",
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        disabled = presetNameInput.isBlank(),
                        onClick = {
                            onSavePreset(presetNameInput.trim(), serializeMapping())
                        },
                    ) { Text(if (isDe) "Vorlage speichern" else "Save Preset") }
                }

                if (modeIdx == 0) {
                    MappingRow(s.firstName, columnOptions, firstNameCol, { firstNameCol = it }, s.lastName, columnOptions, lastNameCol, { lastNameCol = it })
                    MappingRow(s.employeeNumber, columnOptions, empNumCol, { empNumCol = it }, s.department, columnOptions, deptCol, { deptCol = it })
                    MappingRow(s.roleTitle, columnOptions, roleCol, { roleCol = it }, s.email, columnOptions, emailCol, { emailCol = it })
                    MappingRow(s.hireDate, columnOptions, hireCol, { hireCol = it }, s.holidayRegion, columnOptions, regionCol, { regionCol = it })
                    MappingRow(s.baseDays, columnOptions, baseDaysCol, { baseDaysCol = it }, s.carryoverDays, columnOptions, carryDaysCol, { carryDaysCol = it })
                } else {
                    MappingRow(s.employeeColumn, columnOptions, absEmpCol, { absEmpCol = it }, s.type, columnOptions, absTypeCol, { absTypeCol = it })
                    MappingRow(s.startDate, columnOptions, absStartCol, { absStartCol = it }, s.endDate, columnOptions, absEndCol, { absEndCol = it })
                    MappingRow(s.status, columnOptions, absStatusCol, { absStatusCol = it }, s.notes, columnOptions, absNotesCol, { absNotesCol = it })
                }

                val validCount = empDryRun?.validRows?.size ?: absDryRun?.validRows?.size
                val skipped = empDryRun?.skippedRows ?: absDryRun?.skippedRows
                if (validCount != null && skipped != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("${s.validRows}: $validCount", fontWeight = FontWeight.SemiBold, color = colors.successFg)
                        Text(
                            "${s.skippedRows}: ${skipped.size}",
                            fontWeight = FontWeight.Medium,
                            color = if (skipped.isEmpty()) colors.textSecondary else colors.warningFg,
                        )
                        skipped.take(6).forEach { sk ->
                            Text("Row ${sk.rowNumber}: ${sk.reason}", fontSize = 11.sp, color = colors.errorFg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MappingRow(
    labelA: String,
    optionsA: List<String>,
    idxA: Int,
    onA: (Int) -> Unit,
    labelB: String,
    optionsB: List<String>,
    idxB: Int,
    onB: (Int) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        LabeledField(labelA, Modifier.weight(1f)) {
            FullWidthComboBox(items = optionsA, selectedIndex = idxA.coerceIn(0, optionsA.lastIndex), onSelect = onA, modifier = Modifier.fillMaxWidth())
        }
        LabeledField(labelB, Modifier.weight(1f)) {
            FullWidthComboBox(items = optionsB, selectedIndex = idxB.coerceIn(0, optionsB.lastIndex), onSelect = onB, modifier = Modifier.fillMaxWidth())
        }
    }
}
