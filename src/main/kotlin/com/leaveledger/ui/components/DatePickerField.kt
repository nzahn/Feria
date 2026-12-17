package com.leaveledger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.leaveledger.domain.WorkdayCalculator
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.Button
import io.github.composefluent.component.Icon
import io.github.composefluent.component.SubtleButton
import io.github.composefluent.component.Text
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.CalendarLtr
import io.github.composefluent.icons.regular.ChevronLeft
import io.github.composefluent.icons.regular.ChevronRight
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun FluentDatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "YYYY-MM-DD",
    allowClear: Boolean = false,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    var showPopup by remember { mutableStateOf(false) }

    val parsed = WorkdayCalculator.parseIsoDateOrNull(value)
    val today = remember { LocalDate.now() }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FluentStringField(
                value = value,
                onValueChange = onValueChange,
                placeholder = placeholder,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { showPopup = !showPopup },
                iconOnly = true,
            ) {
                Icon(
                    imageVector = Icons.Regular.CalendarLtr,
                    contentDescription = "Calendar",
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (showPopup) {
            var displayedMonth by remember(parsed) {
                mutableStateOf(YearMonth.from(parsed ?: today))
            }

            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, 38),
                onDismissRequest = { showPopup = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(276.dp)
                        .shadow(12.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SubtleButton(
                            onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                            iconOnly = true,
                        ) {
                            Icon(Icons.Regular.ChevronLeft, contentDescription = "Previous", modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = "${s.monthFull(displayedMonth.monthValue)} ${displayedMonth.year}",
                            style = FluentTheme.typography.bodyStrong,
                        )
                        SubtleButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                            iconOnly = true,
                        ) {
                            Icon(Icons.Regular.ChevronRight, contentDescription = "Next", modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf(s.dayMon, s.dayTue, s.dayWed, s.dayThu, s.dayFri, s.daySat, s.daySun).forEachIndexed { i, day ->
                            Text(
                                text = day,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (i >= 5) colors.textMuted else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    HorizontalDivider()

                    val firstOfMonth = displayedMonth.atDay(1)
                    val leadingEmpty = firstOfMonth.dayOfWeek.value - 1
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (row in 0 until (totalCells / 7)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                for (col in 0 until 7) {
                                    val cellIdx = row * 7 + col
                                    val dayNum = cellIdx - leadingEmpty + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = displayedMonth.atDay(dayNum)
                                        val isSelected = date == parsed
                                        val isToday = date == today
                                        val isWeekend = col >= 5
                                        val bg = when {
                                            isSelected -> colors.accent
                                            isWeekend -> colors.weekendBg.copy(alpha = 0.6f)
                                            else -> Color.Transparent
                                        }
                                        val fg = when {
                                            isSelected -> Color.White
                                            isToday -> colors.accent
                                            else -> colors.textPrimary
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(bg)
                                                .then(
                                                    if (isToday && !isSelected) {
                                                        Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(14.dp))
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .clickable {
                                                    onValueChange(date.toString())
                                                    showPopup = false
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                                color = fg,
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f).height(28.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Button(onClick = {
                            onValueChange(today.toString())
                            showPopup = false
                        }) {
                            Text(s.today)
                        }
                        if (allowClear) {
                            SubtleButton(onClick = {
                                onValueChange("")
                                showPopup = false
                            }) {
                                Text(s.clear)
                            }
                        }
                    }
                }
            }
        }
    }
}
