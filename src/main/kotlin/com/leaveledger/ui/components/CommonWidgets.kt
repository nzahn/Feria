package com.leaveledger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.leaveledger.domain.AbsenceStatus
import com.leaveledger.domain.AbsenceType
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.i18n.Strings
import com.leaveledger.ui.theme.LeaveLedgerColors
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.FluentTheme
import io.github.composefluent.component.AccentButton
import io.github.composefluent.component.Button
import io.github.composefluent.component.Icon
import io.github.composefluent.component.Text
import io.github.composefluent.component.TextField
import io.github.composefluent.icons.Icons
import io.github.composefluent.icons.regular.ChevronDown
import io.github.composefluent.surface.Card
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.file.Path
import kotlin.math.roundToInt

fun Strings.labelFor(type: AbsenceType): String = when (type) {
    AbsenceType.VACATION -> typeVacation
    AbsenceType.SICK -> typeSick
    AbsenceType.COMP_TIME -> typeCompTime
    AbsenceType.UNPAID -> typeUnpaid
    AbsenceType.SPECIAL -> typeSpecial
    AbsenceType.PARENTAL -> typeParental
}

fun Strings.labelFor(status: AbsenceStatus): String = when (status) {
    AbsenceStatus.PLANNED -> statusPlanned
    AbsenceStatus.APPROVED -> statusApproved
    AbsenceStatus.REJECTED -> statusRejected
    AbsenceStatus.CANCELLED -> statusCancelled
}

fun LeaveLedgerColors.colorsFor(type: AbsenceType): Pair<Color, Color> = when (type) {
    AbsenceType.VACATION -> vacationBg to vacationFg
    AbsenceType.SICK -> sickBg to sickFg
    AbsenceType.COMP_TIME -> compTimeBg to compTimeFg
    AbsenceType.UNPAID -> unpaidBg to unpaidFg
    AbsenceType.SPECIAL -> specialBg to specialFg
    AbsenceType.PARENTAL -> parentalBg to parentalFg
}

/**
 * Parses a locale-tolerant decimal string (e.g. "25.5" or "25,5") into tenths of a day.
 */
fun parseDaysToTenths(input: String): Int? {
    val cleaned = input.trim().replace(',', '.')
    if (cleaned.isEmpty()) return 0
    val parsed = cleaned.toDoubleOrNull() ?: return null
    return (parsed * 10.0).roundToInt()
}

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalLeaveLedgerColors.current.borderSubtle),
    )
}

@Composable
fun VerticalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(1.dp)
            .background(LocalLeaveLedgerColors.current.borderSubtle),
    )
}

@Composable
fun FluentStringField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = true,
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder) }
        } else {
            null
        },
    )
}

@Composable
fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = FluentTheme.typography.caption,
            color = LocalLeaveLedgerColors.current.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        content()
    }
}

/**
 * Full-width Fluent 2 dropdown selector that aligns flush with TextField and DatePicker controls.
 */
@Composable
fun FullWidthComboBox(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLeaveLedgerColors.current
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var triggerWidthPx by remember { mutableStateOf(0) }
    val selectedLabel = items.getOrNull(selectedIndex).orEmpty()

    Box(modifier = modifier.onSizeChanged { triggerWidthPx = it.width }) {
        Button(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth().height(32.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Regular.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        if (expanded) {
            val popupWidthDp = with(density) { triggerWidthPx.toDp() }.coerceAtLeast(160.dp)
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, 36),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(
                    modifier = Modifier
                        .width(popupWidthDp)
                        .heightIn(max = 280.dp)
                        .shadow(12.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) colors.accentSubtle else Color.Transparent)
                                .clickable {
                                    onSelect(idx)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item,
                                style = if (isSelected) FluentTheme.typography.bodyStrong else FluentTheme.typography.body,
                                color = if (isSelected) colors.accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = FluentTheme.typography.bodyStrong,
                    color = LocalLeaveLedgerColors.current.textPrimary,
                )
                headerAction?.invoke()
            }
            HorizontalDivider()
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                content = content,
            )
        }
    }
}

@Composable
fun AbsenceTypeBadge(type: AbsenceType, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val (bg, fg) = LocalLeaveLedgerColors.current.colorsFor(type)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = s.labelFor(type), color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AbsenceStatusBadge(status: AbsenceStatus, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current
    val (bg, fg) = when (status) {
        AbsenceStatus.APPROVED -> colors.successBg to colors.successFg
        AbsenceStatus.PLANNED -> colors.warningBg to colors.warningFg
        AbsenceStatus.REJECTED -> colors.errorBg to colors.errorFg
        AbsenceStatus.CANCELLED -> colors.surfaceSubtle to colors.textMuted
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = s.labelFor(status), color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ModalDialogShell(
    title: String,
    onDismiss: () -> Unit,
    widthDp: Int = 560,
    footer: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalLeaveLedgerColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .width(widthDp.dp)
                .shadow(16.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = title, style = FluentTheme.typography.subtitle)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                footer()
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalStrings.current
    ModalDialogShell(
        title = title,
        onDismiss = onDismiss,
        widthDp = 440,
        footer = {
            Button(onClick = onDismiss) { Text(s.cancel) }
            Spacer(Modifier.width(8.dp))
            AccentButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(confirmLabel) }
        },
    ) {
        Text(text = message, style = FluentTheme.typography.body)
    }
}

/**
 * Native OS file picker using AWT FileDialog (macOS NSOpenPanel / NSSavePanel and Windows native dialogs).
 */
fun pickFileNative(
    title: String,
    save: Boolean,
    defaultFileName: String? = null,
    extensionFilter: String? = null,
): Path? {
    val dialog = FileDialog(null as Frame?, title, if (save) FileDialog.SAVE else FileDialog.LOAD)
    if (!defaultFileName.isNullOrBlank()) {
        dialog.file = defaultFileName
    }
    val isMac = System.getProperty("os.name").orEmpty().lowercase().contains("mac")
    if (!extensionFilter.isNullOrBlank() && !isMac) {
        dialog.setFilenameFilter { _, name -> name.lowercase().endsWith(extensionFilter.lowercase()) }
    }
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val file = dialog.file ?: return null
    var finalName = file
    if (save && !extensionFilter.isNullOrBlank() && !finalName.lowercase().endsWith(extensionFilter.lowercase())) {
        finalName += extensionFilter
    }
    return File(dir, finalName).toPath()
}
