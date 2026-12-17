package com.leaveledger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leaveledger.ui.i18n.LocalStrings
import com.leaveledger.ui.theme.LocalLeaveLedgerColors
import io.github.composefluent.component.Text

@Composable
fun StatusBar(
    dbDisplayPath: String,
    activeYear: Int,
    activeEmployeeCount: Int,
    lastBackupTimestamp: String?,
    warningCount: Int,
    statusMessage: String?,
    onClickWarnings: () -> Unit,
) {
    val s = LocalStrings.current
    val colors = LocalLeaveLedgerColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(colors.toolbarBackground)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "${s.statusDb}: $dbDisplayPath",
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            VerticalDivider(Modifier.height(14.dp))
            Text(
                text = "${s.statusYear}: $activeYear",
                fontSize = 11.sp,
                color = colors.textSecondary,
            )
            VerticalDivider(Modifier.height(14.dp))
            Text(
                text = "${s.statusActiveEmployees}: $activeEmployeeCount",
                fontSize = 11.sp,
                color = colors.textSecondary,
            )
            VerticalDivider(Modifier.height(14.dp))
            Text(
                text = "${s.statusLastBackup}: ${lastBackupTimestamp ?: s.statusNever}",
                fontSize = 11.sp,
                color = colors.textSecondary,
            )

            Spacer(Modifier.weight(1f))

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    fontSize = 11.sp,
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (warningCount > 0) colors.warningBg else colors.successBg)
                    .clickable(onClick = onClickWarnings)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (warningCount > 0) "⚠ $warningCount ${s.statusWarnings}" else "✓ ${s.statusNoWarnings}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (warningCount > 0) colors.warningFg else colors.successFg,
                )
            }
        }
    }
}
