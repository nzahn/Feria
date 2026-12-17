package com.leaveledger.ui.screens

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.WorkdayCalculator
import com.leaveledger.ui.components.AbsenceStatusBadge
import com.leaveledger.ui.components.AbsenceTypeBadge
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.labelFor
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.state.AppUiState
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.CheckBox
import io.github.composefluent.component.ComboBox
import io.github.composefluent.component.Icon
import io.github.composefluent.component.SubtleButton
import io.github.composefluent.component.Text
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.Add
import io.github.composefluent.icons.regular.Dismiss
import io.github.composefluent.icons.regular.Edit
import io.github.composefluent.surface.Card

@Composable
fun AbsencesScreen(
    state: AppUiState,
    focusSearchTick: Int,
    onSearchChange: (String) -> Unit,
    onNewAbsence: () -> Unit,
    onEditAbsence: (Absence) -> Unit,
    onBulkStatusChange: (Set<Long>, AbsenceStatus) -> Unit,
    onRequestCancelAbsence: (Absence) -> Unit,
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

    val empMap = remember(state.employees) { state.employees.associateBy { it.id } }
    var typeFilterIdx by remember { mutableIntStateOf(0) }
    var statusFilterIdx by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val typeFilter = if (typeFilterIdx == 0) null else AbsenceType.entries[typeFilterIdx - 1]
    val statusFilter = if (statusFilterIdx == 0) null else AbsenceStatus.entries[statusFilterIdx - 1]

    val yearPrefix = state.activeYear.toString()
    val filtered = remember(state.absences, empMap, state.searchQuery, state.selectedDepartment, typeFilter, statusFilter, yearPrefix) {
        val q = state.searchQuery.trim().lowercase()
        state.absences.filter { abs ->
            val emp = empMap[abs.employeeId] ?: return@filter false
            val inYear = abs.startDate.startsWith(yearPrefix) || abs.endDate.startsWith(yearPrefix)
            val deptOk = state.selectedDepartment == null || emp.department.equals(state.selectedDepartment, ignoreCase = true)
            val typeOk = typeFilter == null || abs.type == typeFilter
            val statusOk = statusFilter == null || abs.status == statusFilter
            val searchOk = q.isEmpty() ||
                emp.fullName.lowercase().contains(q) ||
                emp.department.lowercase().contains(q) ||
                abs.notes.lowercase().contains(q) ||
                abs.startDate.contains(q)
            inYear && deptOk && typeOk && statusOk && searchOk
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Filter & bulk action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FluentStringField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = s.quickSearch,
                modifier = Modifier.width(220.dp).focusRequester(searchFocusRequester),
            )
            ComboBox(
                items = listOf(s.allTypes) + AbsenceType.entries.map { s.labelFor(it) },
                selected = typeFilterIdx,
                onSelectionChange = { idx, _ -> typeFilterIdx = idx },
                modifier = Modifier.width(160.dp),
            )
            ComboBox(
                items = listOf(s.allStatuses) + AbsenceStatus.entries.map { s.labelFor(it) },
                selected = statusFilterIdx,
                onSelectionChange = { idx, _ -> statusFilterIdx = idx },
                modifier = Modifier.width(145.dp),
            )

            Spacer(Modifier.weight(1f))

            if (selectedIds.isNotEmpty()) {
                Button(onClick = {
                    onBulkStatusChange(selectedIds, AbsenceStatus.APPROVED)
                    selectedIds = emptySet()
                }) {
                    Text("${s.bulkApprove} (${selectedIds.size})")
                }
                Button(onClick = {
                    onBulkStatusChange(selectedIds, AbsenceStatus.CANCELLED)
                    selectedIds = emptySet()
                }) {
                    Text("${s.bulkCancel} (${selectedIds.size})")
                }
            }
        }

        Card(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Spacer(Modifier.width(28.dp))
                    Text(s.employeeColumn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(170.dp))
                    Text(s.departmentColumn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(110.dp))
                    Text(s.type, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(110.dp))
                    Text(s.status, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(95.dp))
                    Text("${s.startDate.substringBefore(" ")} – ${s.endDate.substringBefore(" ")}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(185.dp))
                    Text(s.daysUnit, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(55.dp))
                    Text(s.notes, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(80.dp))
                }
                HorizontalDivider()

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(end = 10.dp)) {
                        itemsIndexed(filtered, key = { _, a -> a.id }) { idx, abs ->
                            val emp = empMap[abs.employeeId] ?: return@itemsIndexed
                            val calc = WorkdayCalculator.calculateForAbsence(abs, emp, state.holidays)
                            val checked = abs.id in selectedIds
                            val rowBg = if (idx % 2 == 1) colors.rowAltBg else colors.surfaceElevated

                            ContextMenuArea(
                                items = {
                                    buildList {
                                        add(ContextMenuItem(s.editAbsence) { onEditAbsence(abs) })
                                        if (abs.status != AbsenceStatus.APPROVED) {
                                            add(ContextMenuItem(s.approve) { onBulkStatusChange(setOf(abs.id), AbsenceStatus.APPROVED) })
                                        }
                                        if (abs.status != AbsenceStatus.REJECTED) {
                                            add(ContextMenuItem(s.reject) { onBulkStatusChange(setOf(abs.id), AbsenceStatus.REJECTED) })
                                        }
                                        if (abs.status.isActive) {
                                            add(ContextMenuItem(s.cancelAbsence) { onRequestCancelAbsence(abs) })
                                        }
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .clickable { onEditAbsence(abs) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CheckBox(
                                        checked = checked,
                                        label = "",
                                        onCheckStateChange = { isChecked ->
                                            selectedIds = if (isChecked) selectedIds + abs.id else selectedIds - abs.id
                                        },
                                    )
                                    Text(emp.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(170.dp))
                                    Text(emp.department.ifBlank { "—" }, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(110.dp))
                                    Column(modifier = Modifier.width(110.dp)) { AbsenceTypeBadge(abs.type) }
                                    Column(modifier = Modifier.width(95.dp)) { AbsenceStatusBadge(abs.status) }
                                    val halfNote = buildString {
                                        if (abs.startHalfDay) append(" (½S)")
                                        if (abs.endHalfDay) append(" (½E)")
                                    }
                                    Text("${abs.startDate} → ${abs.endDate}$halfNote", fontSize = 12.sp, modifier = Modifier.width(185.dp))
                                    Text(
                                        text = formatTenths(calc.totalTenths, s.language),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.width(55.dp),
                                    )
                                    val noteText = buildString {
                                        if (abs.type == AbsenceType.SICK && abs.certificateReceived) append("[AU ✓] ")
                                        append(abs.notes)
                                    }
                                    Text(noteText, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(80.dp)) {
                                        SubtleButton(onClick = { onEditAbsence(abs) }, iconOnly = true) {
                                            Icon(Icons.Regular.Edit, contentDescription = s.edit, modifier = Modifier.size(14.dp))
                                        }
                                        if (abs.status.isActive) {
                                            SubtleButton(onClick = { onRequestCancelAbsence(abs) }, iconOnly = true) {
                                                Icon(Icons.Regular.Dismiss, contentDescription = s.cancelAbsence, modifier = Modifier.size(14.dp))
                                            }
                                        }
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
    }
}
