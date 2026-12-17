package com.leaveledger.ui.screens

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.domain.Absence
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.domain.Employee
import com.leaveledger.domain.Holiday
import com.leaveledger.domain.WorkDaysMask
import com.leaveledger.domain.WorkdayCalculator
import com.leaveledger.ui.components.FluentStringField
import com.leaveledger.ui.components.HorizontalDivider
import com.leaveledger.ui.components.VerticalDivider
import com.leaveledger.ui.components.colorsFor
import com.leaveledger.ui.components.labelFor
import com.leaveledger.ui.i18n.AppLanguage
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.formatTenths
import com.leaveledger.ui.state.AppUiState
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.Button
import io.github.composefluent.component.CheckBox
import io.github.composefluent.component.ComboBox
import io.github.composefluent.component.Icon
import io.github.composefluent.component.SelectorBar
import io.github.composefluent.component.SelectorBarItem
import io.github.composefluent.component.SubtleButton
import io.github.composefluent.component.Text
import io.github.composefluent.component.TooltipBox
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.ChevronLeft
import io.github.composefluent.icons.regular.ChevronRight
import io.github.composefluent.icons.regular.Dismiss
import io.github.composefluent.surface.Card
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year

private enum class MatrixZoomMode {
    MONTH,
    QUARTER,
    YEAR,
}

private val ROW_HEIGHT = 34.dp
private val EMP_COL_WIDTH = 152.dp
private val DEPT_COL_WIDTH = 88.dp
private val REM_COL_WIDTH = 46.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MatrixScreen(
    state: AppUiState,
    jumpToTodayTick: Int,
    monthStepSignal: Pair<Int, Int>, // (tick, delta -1 or +1)
    focusSearchTick: Int,
    onSearchChange: (String) -> Unit,
    onShowArchivedChange: (Boolean) -> Unit,
    onCellCreateRange: (employeeId: Long, startDate: String, endDate: String, type: AbsenceType) -> Unit,
    onCellEditAbsence: (Absence) -> Unit,
    onQuickStatusChange: (Long, AbsenceStatus) -> Unit,
    onDeleteAbsence: (Long) -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val scope = rememberCoroutineScope()
    val horizontalScroll = rememberScrollState()
    val verticalListState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }
    val density = LocalDensity.current

    val year = state.activeYear
    val today = remember { LocalDate.now() }

    var zoomMode by remember { mutableStateOf(MatrixZoomMode.MONTH) }
    var activeMonth by remember { mutableIntStateOf(today.monthValue) } // 1..12
    var typeFilterIdx by remember { mutableIntStateOf(0) }
    var statusFilterIdx by remember { mutableIntStateOf(0) }
    var showBridgeDays by remember { mutableStateOf(true) }

    // Live drag-to-select state: (employeeId, startDayIdx, endDayIdx)
    var dragEmpId by remember { mutableStateOf<Long?>(null) }
    var dragStartIdx by remember { mutableIntStateOf(-1) }
    var dragCurrentIdx by remember { mutableIntStateOf(-1) }
    var gridViewportWidthPx by remember { mutableIntStateOf(900) }

    val typeFilter = if (typeFilterIdx == 0) null else AbsenceType.entries[typeFilterIdx - 1]
    val statusFilter = if (statusFilterIdx == 0) null else AbsenceStatus.entries[statusFilterIdx - 1]
    val hasActiveFilters = state.searchQuery.isNotBlank() || typeFilter != null || statusFilter != null || state.showArchived

    // Compute visible days based on zoomMode & activeMonth
    val visibleDays = remember(year, zoomMode, activeMonth) {
        when (zoomMode) {
            MatrixZoomMode.MONTH -> {
                val first = LocalDate.of(year, activeMonth, 1)
                List(first.lengthOfMonth()) { first.plusDays(it.toLong()) }
            }
            MatrixZoomMode.QUARTER -> {
                val qStartMonth = ((activeMonth - 1) / 3) * 3 + 1
                val start = LocalDate.of(year, qStartMonth, 1)
                val end = LocalDate.of(year, qStartMonth + 2, 1).let { it.withDayOfMonth(it.lengthOfMonth()) }
                val days = mutableListOf<LocalDate>()
                var d = start
                while (!d.isAfter(end)) {
                    days += d
                    d = d.plusDays(1)
                }
                days
            }
            MatrixZoomMode.YEAR -> {
                val len = Year.of(year).length()
                val start = LocalDate.of(year, 1, 1)
                List(len) { start.plusDays(it.toLong()) }
            }
        }
    }

    // Group visible days into month spans
    val monthSpans = remember(visibleDays) {
        val spans = mutableListOf<Triple<Int, Int, Int>>() // (month, startIdx, count)
        var i = 0
        while (i < visibleDays.size) {
            val m = visibleDays[i].monthValue
            val startIdx = i
            while (i < visibleDays.size && visibleDays[i].monthValue == m) i++
            spans += Triple(m, startIdx, i - startIdx)
        }
        spans
    }

    // Adaptive day cell width: in MONTH mode all 28-31 days always fit cleanly inside the viewport!
    val cellWidth: Dp = remember(zoomMode, visibleDays.size, gridViewportWidthPx, density) {
        when (zoomMode) {
            MatrixZoomMode.MONTH -> {
                val availDp = with(density) { (gridViewportWidthPx - 12).coerceAtLeast(310).toDp() }
                (availDp / visibleDays.size.coerceAtLeast(1)).coerceIn(20.dp, 46.dp)
            }
            MatrixZoomMode.QUARTER -> 30.dp
            MatrixZoomMode.YEAR -> 26.dp
        }
    }
    val cellWidthPx = with(density) { cellWidth.toPx() }

    LaunchedEffect(jumpToTodayTick) {
        if (jumpToTodayTick > 0) {
            activeMonth = today.monthValue
            if (zoomMode == MatrixZoomMode.YEAR && today.year == year) {
                val px = with(density) { (cellWidth * (today.dayOfYear - 5).coerceAtLeast(0)).toPx().toInt() }
                horizontalScroll.animateScrollTo(px)
            }
        }
    }

    LaunchedEffect(monthStepSignal.first) {
        if (monthStepSignal.first > 0 && monthStepSignal.second != 0) {
            val step = if (zoomMode == MatrixZoomMode.QUARTER) 3 * monthStepSignal.second else monthStepSignal.second
            activeMonth = ((activeMonth - 1 + step).mod(12)) + 1
        }
    }

    LaunchedEffect(focusSearchTick) {
        if (focusSearchTick > 0) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val employees = remember(state.employees, state.searchQuery, state.selectedDepartment, state.showArchived) {
        val q = state.searchQuery.trim().lowercase()
        state.employees.filter { emp ->
            (state.showArchived || emp.isActive) &&
                (state.selectedDepartment == null || emp.department.equals(state.selectedDepartment, ignoreCase = true)) &&
                (q.isEmpty() || emp.fullName.lowercase().contains(q) || emp.department.lowercase().contains(q))
        }
    }

    val holidaysByRegionDate = remember(state.holidays, year) {
        val map = mutableMapOf<Pair<String, LocalDate>, Holiday>()
        val yearStr = year.toString()
        for (h in state.holidays) {
            if (!h.date.startsWith(yearStr)) continue
            val d = WorkdayCalculator.parseIsoDateOrNull(h.date) ?: continue
            val key = h.regionCode.uppercase() to d
            val existing = map[key]
            if (existing == null || !h.isHalfDay) {
                map[key] = h
            }
        }
        map
    }

    val rangeStart = visibleDays.first()
    val rangeEnd = visibleDays.last()
    val absenceGrid = remember(state.absences, rangeStart, rangeEnd, typeFilter, statusFilter) {
        val byEmp = mutableMapOf<Long, MutableMap<LocalDate, Absence>>()
        for (abs in state.absences) {
            if (!abs.status.isActive && statusFilter == null) continue
            if (typeFilter != null && abs.type != typeFilter) continue
            if (statusFilter != null && abs.status != statusFilter) continue
            val aStart = WorkdayCalculator.parseIsoDateOrNull(abs.startDate) ?: continue
            val aEnd = WorkdayCalculator.parseIsoDateOrNull(abs.endDate) ?: continue
            if (aEnd.isBefore(rangeStart) || aStart.isAfter(rangeEnd)) continue

            val clampedStart = if (aStart.isBefore(rangeStart)) rangeStart else aStart
            val clampedEnd = if (aEnd.isAfter(rangeEnd)) rangeEnd else aEnd
            val empMap = byEmp.getOrPut(abs.employeeId) { mutableMapOf() }
            var d = clampedStart
            while (!d.isAfter(clampedEnd)) {
                empMap[d] = abs
                d = d.plusDays(1)
            }
        }
        byEmp
    }

    fun shortWeekday(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> s.dayMon
        DayOfWeek.TUESDAY -> s.dayTue
        DayOfWeek.WEDNESDAY -> s.dayWed
        DayOfWeek.THURSDAY -> s.dayThu
        DayOfWeek.FRIDAY -> s.dayFri
        DayOfWeek.SATURDAY -> s.daySat
        DayOfWeek.SUNDAY -> s.daySun
    }

    val isDe = s.language == AppLanguage.DE

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Prominent Period Navigation + Zoom Switcher (Month | Quarter | Year)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // < Month / Quarter > Stepper
            if (zoomMode != MatrixZoomMode.YEAR) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Button(
                        onClick = {
                            val step = if (zoomMode == MatrixZoomMode.QUARTER) 3 else 1
                            activeMonth = ((activeMonth - 1 - step).mod(12)) + 1
                        },
                        iconOnly = true,
                    ) {
                        Icon(Icons.Regular.ChevronLeft, contentDescription = "Zurück", modifier = Modifier.size(15.dp))
                    }
                    val periodLabel = if (zoomMode == MatrixZoomMode.MONTH) {
                        "${s.monthFull(activeMonth)} $year"
                    } else {
                        val q = ((activeMonth - 1) / 3) + 1
                        "Q$q $year"
                    }
                    Text(
                        text = periodLabel,
                        style = FluentTheme.typography.bodyStrong,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(150.dp),
                    )
                    Button(
                        onClick = {
                            val step = if (zoomMode == MatrixZoomMode.QUARTER) 3 else 1
                            activeMonth = ((activeMonth - 1 + step).mod(12)) + 1
                        },
                        iconOnly = true,
                    ) {
                        Icon(Icons.Regular.ChevronRight, contentDescription = "Weiter", modifier = Modifier.size(15.dp))
                    }
                }
            }

            // Month quick-select strip (always highlights active month!)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (1..12).forEach { m ->
                    val isSelected = when (zoomMode) {
                        MatrixZoomMode.MONTH -> activeMonth == m
                        MatrixZoomMode.QUARTER -> ((activeMonth - 1) / 3) == ((m - 1) / 3)
                        MatrixZoomMode.YEAR -> false
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) colors.accent else colors.surfaceElevated)
                            .border(1.dp, if (isSelected) colors.accent else colors.border, RoundedCornerShape(4.dp))
                            .clickable {
                                activeMonth = m
                                if (zoomMode == MatrixZoomMode.YEAR) {
                                    val firstOfM = LocalDate.of(year, m, 1).dayOfYear - 1
                                    scope.launch {
                                        val px = with(density) { (cellWidth * firstOfM).toPx().toInt() }
                                        horizontalScroll.animateScrollTo(px)
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = s.monthShort(m),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) Color.White else colors.textPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Fluent Zoom SelectorBar: Monat | Quartal | Jahr
            SelectorBar {
                SelectorBarItem(
                    selected = zoomMode == MatrixZoomMode.MONTH,
                    onSelectedChange = { if (it) zoomMode = MatrixZoomMode.MONTH },
                    text = { Text(if (isDe) "Monat" else "Month") },
                )
                SelectorBarItem(
                    selected = zoomMode == MatrixZoomMode.QUARTER,
                    onSelectedChange = { if (it) zoomMode = MatrixZoomMode.QUARTER },
                    text = { Text(if (isDe) "Quartal" else "Quarter") },
                )
                SelectorBarItem(
                    selected = zoomMode == MatrixZoomMode.YEAR,
                    onSelectedChange = { if (it) zoomMode = MatrixZoomMode.YEAR },
                    text = { Text(if (isDe) "Jahr" else "Year") },
                )
            }
        }

        // Row 2: Compact Filter Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FluentStringField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = s.searchEmployees,
                modifier = Modifier.width(200.dp).focusRequester(searchFocusRequester),
            )
            ComboBox(
                items = listOf(s.allTypes) + AbsenceType.entries.map { s.labelFor(it) },
                selected = typeFilterIdx,
                onSelectionChange = { idx, _ -> typeFilterIdx = idx },
                modifier = Modifier.width(155.dp),
            )
            ComboBox(
                items = listOf(s.allStatuses) + AbsenceStatus.entries.map { s.labelFor(it) },
                selected = statusFilterIdx,
                onSelectionChange = { idx, _ -> statusFilterIdx = idx },
                modifier = Modifier.width(140.dp),
            )
            CheckBox(
                checked = state.showArchived,
                label = s.showArchived,
                onCheckStateChange = onShowArchivedChange,
            )
            CheckBox(
                checked = showBridgeDays,
                label = if (isDe) "Brückentage" else "Bridge days",
                onCheckStateChange = { showBridgeDays = it },
            )
            if (hasActiveFilters) {
                SubtleButton(onClick = {
                    onSearchChange("")
                    typeFilterIdx = 0
                    statusFilterIdx = 0
                    onShowArchivedChange(false)
                }) {
                    Icon(Icons.Regular.Dismiss, contentDescription = null, modifier = Modifier.size(13.dp))
                    Text(if (isDe) "Filter zurücksetzen" else "Reset filters")
                }
            }
        }

        // Matrix Card
        Card(modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (zoomMode == MatrixZoomMode.MONTH) 50.dp else 56.dp)
                        .background(colors.surfaceSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .width(EMP_COL_WIDTH + DEPT_COL_WIDTH + REM_COL_WIDTH)
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.employeeColumn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(EMP_COL_WIDTH - 12.dp))
                        Text(s.departmentColumn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(DEPT_COL_WIDTH))
                        Text(s.remainingColumn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, modifier = Modifier.width(REM_COL_WIDTH - 12.dp))
                    }
                    VerticalDivider(Modifier.fillMaxHeight())

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .onSizeChanged { gridViewportWidthPx = it.width }
                            .horizontalScroll(horizontalScroll),
                    ) {
                        if (zoomMode != MatrixZoomMode.MONTH) {
                            Row(modifier = Modifier.height(20.dp)) {
                                monthSpans.forEach { (month, _, count) ->
                                    Box(
                                        modifier = Modifier
                                            .width(cellWidth * count)
                                            .fillMaxHeight()
                                            .border(0.5.dp, colors.borderSubtle)
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = "${s.monthFull(month)} $year",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxHeight()) {
                            visibleDays.forEach { date ->
                                val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
                                val isToday = date == today
                                val bg = when {
                                    isToday -> colors.todayLine.copy(alpha = 0.18f)
                                    isWeekend -> colors.weekendBg
                                    else -> colors.surfaceSubtle
                                }
                                Column(
                                    modifier = Modifier
                                        .width(cellWidth)
                                        .fillMaxHeight()
                                        .background(bg)
                                        .border(0.5.dp, if (isToday) colors.todayLine else colors.borderSubtle),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = shortWeekday(date.dayOfWeek),
                                        fontSize = 9.sp,
                                        color = if (isToday) colors.todayLine else colors.textMuted,
                                    )
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isToday) colors.todayLine else colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = verticalListState,
                        modifier = Modifier.fillMaxSize().padding(end = 10.dp),
                    ) {
                        itemsIndexed(employees, key = { _, e -> e.id }) { idx, emp ->
                            val balance = state.balancesByEmployeeId[emp.id]
                            val empAbsences = absenceGrid[emp.id] ?: emptyMap()
                            val rowBg = if (idx % 2 == 1) colors.rowAltBg else colors.surfaceElevated
                            val regionKey = emp.holidayRegion.uppercase()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ROW_HEIGHT)
                                    .background(rowBg),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .width(EMP_COL_WIDTH + DEPT_COL_WIDTH + REM_COL_WIDTH)
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = emp.fullName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (emp.isActive) colors.textPrimary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(EMP_COL_WIDTH - 12.dp),
                                    )
                                    Text(
                                        text = emp.department.ifBlank { "—" },
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(DEPT_COL_WIDTH),
                                    )
                                    val remText = balance?.let { formatTenths(it.remainingTenths, s.language) } ?: "—"
                                    Text(
                                        text = remText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if ((balance?.remainingTenths ?: 0) < 0) colors.errorFg else colors.accent,
                                        modifier = Modifier.width(REM_COL_WIDTH - 12.dp),
                                    )
                                }
                                VerticalDivider(Modifier.fillMaxHeight())

                                // Drag-to-select enabled day strip
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .horizontalScroll(horizontalScroll)
                                        .pointerInput(emp.id, visibleDays, cellWidthPx) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    val startIdx = (offset.x / cellWidthPx).toInt().coerceIn(0, visibleDays.lastIndex)
                                                    dragEmpId = emp.id
                                                    dragStartIdx = startIdx
                                                    dragCurrentIdx = startIdx
                                                },
                                                onDrag = { change, _ ->
                                                    val curIdx = (change.position.x / cellWidthPx).toInt().coerceIn(0, visibleDays.lastIndex)
                                                    dragCurrentIdx = curIdx
                                                },
                                                onDragEnd = {
                                                    if (dragEmpId == emp.id && dragStartIdx >= 0 && dragCurrentIdx >= 0) {
                                                        val lo = minOf(dragStartIdx, dragCurrentIdx)
                                                        val hi = maxOf(dragStartIdx, dragCurrentIdx)
                                                        val startDate = visibleDays[lo].toString()
                                                        val endDate = visibleDays[hi].toString()
                                                        onCellCreateRange(emp.id, startDate, endDate, AbsenceType.VACATION)
                                                    }
                                                    dragEmpId = null
                                                    dragStartIdx = -1
                                                    dragCurrentIdx = -1
                                                },
                                                onDragCancel = {
                                                    dragEmpId = null
                                                    dragStartIdx = -1
                                                    dragCurrentIdx = -1
                                                },
                                            )
                                        },
                                ) {
                                    val bridgeDaysForEmp = remember(state.holidays, year, regionKey, showBridgeDays) {
                                        if (showBridgeDays) WorkdayCalculator.findBridgeDays(year, regionKey, state.holidays) else emptySet()
                                    }
                                    visibleDays.forEachIndexed { dayIdx, date ->
                                        val abs = empAbsences[date]
                                        val holiday = holidaysByRegionDate[regionKey to date]
                                        val worksDay = WorkDaysMask.worksOn(emp.workDaysMask, date.dayOfWeek)
                                        val isToday = date == today
                                        val isBridge = showBridgeDays && date in bridgeDaysForEmp && abs == null && holiday == null
                                        val dateIsoStr = date.toString()
                                        val blackout = state.blackoutPeriods.firstOrNull { bp ->
                                            (bp.department.isNullOrBlank() || bp.department.equals(emp.department, ignoreCase = true)) &&
                                                dateIsoStr >= bp.startDate && dateIsoStr <= bp.endDate
                                        }
                                        val isDragSelected = dragEmpId == emp.id &&
                                            dragStartIdx >= 0 && dragCurrentIdx >= 0 &&
                                            dayIdx in minOf(dragStartIdx, dragCurrentIdx)..maxOf(dragStartIdx, dragCurrentIdx)

                                        val contextItems = if (abs != null) {
                                            buildList {
                                                add(ContextMenuItem(s.editAbsence) { onCellEditAbsence(abs) })
                                                if (abs.status != AbsenceStatus.APPROVED) {
                                                    add(ContextMenuItem(s.approve) { onQuickStatusChange(abs.id, AbsenceStatus.APPROVED) })
                                                }
                                                if (abs.status != AbsenceStatus.REJECTED) {
                                                    add(ContextMenuItem(s.reject) { onQuickStatusChange(abs.id, AbsenceStatus.REJECTED) })
                                                }
                                                if (abs.status != AbsenceStatus.CANCELLED) {
                                                    add(ContextMenuItem(s.cancelAbsence) { onQuickStatusChange(abs.id, AbsenceStatus.CANCELLED) })
                                                }
                                                add(ContextMenuItem(s.deleteAbsence) { onDeleteAbsence(abs.id) })
                                            }
                                        } else {
                                            listOf(
                                                ContextMenuItem("${s.typeVacation} eintragen") {
                                                    onCellCreateRange(emp.id, date.toString(), date.toString(), AbsenceType.VACATION)
                                                },
                                                ContextMenuItem("${s.typeSick} eintragen") {
                                                    onCellCreateRange(emp.id, date.toString(), date.toString(), AbsenceType.SICK)
                                                },
                                                ContextMenuItem("${s.typeCompTime} eintragen") {
                                                    onCellCreateRange(emp.id, date.toString(), date.toString(), AbsenceType.COMP_TIME)
                                                },
                                            )
                                        }

                                        ContextMenuArea(items = { contextItems }) {
                                            MatrixDayCell(
                                                employee = emp,
                                                date = date,
                                                cellWidth = cellWidth,
                                                absence = abs,
                                                holiday = holiday,
                                                isBridgeDay = isBridge,
                                                blackout = blackout,
                                                worksDay = worksDay,
                                                isToday = isToday,
                                                isDragSelected = isDragSelected,
                                                allHolidays = state.holidays,
                                                onClick = {
                                                    if (abs != null) {
                                                        onCellEditAbsence(abs)
                                                    } else {
                                                        onCellCreateRange(emp.id, date.toString(), date.toString(), AbsenceType.VACATION)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(verticalListState),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp),
                    )
                }

                // Visible Horizontal Scrollbar when scrollable (Quarter / Year)
                if (zoomMode != MatrixZoomMode.MONTH) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceSubtle)
                            .padding(vertical = 3.dp),
                    ) {
                        Spacer(Modifier.width(EMP_COL_WIDTH + DEPT_COL_WIDTH + REM_COL_WIDTH + 1.dp))
                        HorizontalScrollbar(
                            adapter = rememberScrollbarAdapter(horizontalScroll),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        )
                    }
                }

                // Legend bar
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSubtle)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("${s.legend}:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                    AbsenceType.entries.forEach { t ->
                        val (bg, _) = colors.colorsFor(t)
                        LegendChip(bg, s.labelFor(t))
                    }
                    LegendChip(colors.weekendBg, s.weekend)
                    LegendChip(colors.holidayBg, s.publicHoliday)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (isDe) "Klick oder Ziehen für Zeitraum · Rechtsklick für Aktionen"
                        else "Click or drag for range · Right-click for actions",
                        fontSize = 11.sp,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MatrixDayCell(
    employee: Employee,
    date: LocalDate,
    cellWidth: Dp,
    absence: Absence?,
    holiday: Holiday?,
    isBridgeDay: Boolean = false,
    blackout: com.leaveledger.domain.BlackoutPeriod? = null,
    worksDay: Boolean,
    isToday: Boolean,
    isDragSelected: Boolean,
    allHolidays: List<Holiday>,
    onClick: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current

    val cellBg = when {
        isDragSelected -> colors.accentSubtle
        absence != null -> {
            val (bg, _) = colors.colorsFor(absence.type)
            if (absence.status == AbsenceStatus.PLANNED) bg.copy(alpha = 0.45f) else bg
        }
        holiday != null -> colors.holidayBg
        blackout != null -> colors.warningBg.copy(alpha = 0.75f)
        isBridgeDay -> colors.warningBg.copy(alpha = 0.40f)
        !worksDay -> colors.weekendBg
        else -> Color.Transparent
    }

    val cellBorderColor = when {
        isDragSelected -> colors.accent
        isToday -> colors.todayLine
        absence?.status == AbsenceStatus.PLANNED -> colors.colorsFor(absence.type).first
        else -> colors.borderSubtle
    }

    val dateIso = date.toString()
    val isHalfDayAbsence = absence != null && (
        (absence.startDate == dateIso && absence.startHalfDay) ||
            (absence.endDate == dateIso && absence.endHalfDay)
        )
    val typeCode = when (absence?.type) {
        AbsenceType.VACATION -> if (s.language == AppLanguage.DE) "U" else "V"
        AbsenceType.SICK -> if (s.language == AppLanguage.DE) "K" else "S"
        AbsenceType.COMP_TIME -> if (s.language == AppLanguage.DE) "Ü" else "C"
        AbsenceType.UNPAID -> "X"
        AbsenceType.SPECIAL -> "S"
        AbsenceType.PARENTAL -> "E"
        null -> ""
    }
    val badgeText = when {
        isHalfDayAbsence -> "$typeCode${s.halfDayBadge}"
        absence != null && absence.status == AbsenceStatus.PLANNED -> "$typeCode?"
        absence != null -> typeCode
        holiday != null -> if (holiday.isHalfDay) s.halfDayBadge else "F"
        blackout != null -> "!"
        isBridgeDay -> "B"
        else -> ""
    }
    val badgeColor = when {
        absence != null -> if (absence.status == AbsenceStatus.PLANNED) colors.textPrimary else colors.colorsFor(absence.type).second
        holiday != null -> colors.errorFg
        blackout != null || isBridgeDay -> colors.warningFg
        else -> colors.textMuted
    }

    val cellBox: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .width(cellWidth)
                .fillMaxHeight()
                .background(cellBg)
                .border(if (isToday || isDragSelected) 1.5.dp else 0.5.dp, cellBorderColor)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (badgeText.isNotEmpty()) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                )
            }
        }
    }

    if (absence != null || holiday != null || blackout != null || isBridgeDay) {
        TooltipBox(
            tooltip = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${employee.fullName} — $dateIso", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    if (holiday != null) {
                        Text(
                            "${s.publicHoliday}: ${holiday.name}${if (holiday.isHalfDay) " (${s.halfDayBadge})" else ""}",
                            fontSize = 11.sp,
                        )
                    }
                    if (blackout != null) {
                        Text("Urlaubssperre: ${blackout.name}", fontSize = 11.sp, color = colors.warningFg)
                    }
                    if (isBridgeDay) {
                        Text("Brückentag", fontSize = 11.sp, color = colors.warningFg)
                    }
                    if (absence != null) {
                        val calc = WorkdayCalculator.calculateForAbsence(absence, employee, allHolidays)
                        Text(
                            "${s.labelFor(absence.type)} · ${s.labelFor(absence.status)} · ${absence.startDate} → ${absence.endDate} (${formatTenths(calc.totalTenths, s.language)}${s.daysUnit})",
                            fontSize = 11.sp,
                        )
                        if (absence.notes.isNotBlank()) {
                            Text(absence.notes, fontSize = 11.sp, color = colors.textSecondary)
                        }
                    }
                }
            },
        ) {
            cellBox()
        }
    } else {
        cellBox()
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    val colors = LocalLeaveLedgerColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
                .border(0.5.dp, colors.border, RoundedCornerShape(2.dp)),
        )
        Text(label, fontSize = 11.sp, color = colors.textSecondary)
    }
}
