package com.leaveledger.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leaveledger.ui.theme.LocalLeaveLedgerColors

enum class UiIconType {
    PLUS,
    SEARCH,
    REFRESH,
    CALENDAR,
    DASHBOARD,
    MATRIX,
    LIST,
    USERS,
    EDIT,
    ARCHIVE,
    SCALE,
    IMPORT,
    EXPORT,
    HOLIDAY,
    BACKUP,
    RESTORE,
    FOLDER,
    SETTINGS,
    DEMO,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    CHEVRON_DOWN,
}

@Composable
fun UiIcon(
    type: UiIconType,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = LocalLeaveLedgerColors.current.textSecondary,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (type) {
            UiIconType.PLUS -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.82f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), stroke.width, StrokeCap.Round)
            }

            UiIconType.SEARCH -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.86f, h * 0.86f), stroke.width, StrokeCap.Round)
            }

            UiIconType.REFRESH -> {
                drawArc(
                    color = tint,
                    startAngle = -55f,
                    sweepAngle = 285f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = stroke,
                )
                val arrow = Path().apply {
                    moveTo(w * 0.62f, h * 0.14f)
                    lineTo(w * 0.82f, h * 0.22f)
                    lineTo(w * 0.72f, h * 0.40f)
                }
                drawPath(arrow, tint, style = stroke)
            }

            UiIconType.CALENDAR -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.62f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.44f), Offset(w * 0.86f, h * 0.44f), stroke.width)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.30f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.30f), stroke.width, StrokeCap.Round)
            }

            UiIconType.DASHBOARD -> {
                val gap = w * 0.10f
                val cell = w * 0.32f
                val r = CornerRadius(w * 0.06f)
                drawRoundRect(tint, Offset(w * 0.13f, h * 0.13f), Size(cell, cell), r, style = stroke)
                drawRoundRect(tint, Offset(w * 0.13f + cell + gap, h * 0.13f), Size(cell, cell), r, style = stroke)
                drawRoundRect(tint, Offset(w * 0.13f, h * 0.13f + cell + gap), Size(cell, cell), r, style = stroke)
                drawRoundRect(tint, Offset(w * 0.13f + cell + gap, h * 0.13f + cell + gap), Size(cell, cell), r, style = stroke)
            }

            UiIconType.MATRIX -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.16f), Size(w * 0.76f, h * 0.68f), CornerRadius(w * 0.08f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.38f), Offset(w * 0.88f, h * 0.38f), stroke.width)
                drawLine(tint, Offset(w * 0.12f, h * 0.61f), Offset(w * 0.88f, h * 0.61f), stroke.width)
                drawLine(tint, Offset(w * 0.40f, h * 0.16f), Offset(w * 0.40f, h * 0.84f), stroke.width)
                drawLine(tint, Offset(w * 0.65f, h * 0.16f), Offset(w * 0.65f, h * 0.84f), stroke.width)
            }

            UiIconType.LIST -> {
                listOf(0.26f, 0.50f, 0.74f).forEach { y ->
                    drawCircle(tint, w * 0.06f, Offset(w * 0.18f, h * y))
                    drawLine(tint, Offset(w * 0.34f, h * y), Offset(w * 0.86f, h * y), stroke.width, StrokeCap.Round)
                }
            }

            UiIconType.USERS -> {
                drawCircle(tint, w * 0.16f, Offset(w * 0.42f, h * 0.32f), style = stroke)
                drawArc(tint, 180f, 180f, false, Offset(w * 0.16f, h * 0.54f), Size(w * 0.52f, h * 0.44f), style = stroke)
                drawCircle(tint, w * 0.12f, Offset(w * 0.72f, h * 0.36f), style = stroke)
            }

            UiIconType.EDIT -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.80f)
                    lineTo(w * 0.26f, h * 0.58f)
                    lineTo(w * 0.68f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.42f, h * 0.74f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            UiIconType.ARCHIVE -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.20f), CornerRadius(w * 0.05f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.38f), Size(w * 0.64f, h * 0.46f), CornerRadius(w * 0.05f), style = stroke)
                drawLine(tint, Offset(w * 0.40f, h * 0.56f), Offset(w * 0.60f, h * 0.56f), stroke.width, StrokeCap.Round)
            }

            UiIconType.SCALE -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.16f), Offset(w * 0.5f, h * 0.84f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.82f, h * 0.32f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.84f), Offset(w * 0.70f, h * 0.84f), stroke.width, StrokeCap.Round)
            }

            UiIconType.IMPORT -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.16f), Offset(w * 0.5f, h * 0.66f), stroke.width, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.30f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.68f)
                    lineTo(w * 0.70f, h * 0.48f)
                }
                drawPath(arrow, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.84f), Offset(w * 0.82f, h * 0.84f), stroke.width, StrokeCap.Round)
            }

            UiIconType.EXPORT -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.5f, h * 0.18f), stroke.width, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.30f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.70f, h * 0.36f)
                }
                drawPath(arrow, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.84f), Offset(w * 0.82f, h * 0.84f), stroke.width, StrokeCap.Round)
            }

            UiIconType.HOLIDAY -> {
                drawCircle(tint, w * 0.20f, Offset(w * 0.5f, h * 0.5f), style = stroke)
                listOf(
                    Offset(0.5f, 0.12f) to Offset(0.5f, 0.22f),
                    Offset(0.5f, 0.78f) to Offset(0.5f, 0.88f),
                    Offset(0.12f, 0.5f) to Offset(0.22f, 0.5f),
                    Offset(0.78f, 0.5f) to Offset(0.88f, 0.5f),
                ).forEach { (a, b) ->
                    drawLine(tint, Offset(w * a.x, h * a.y), Offset(w * b.x, h * b.y), stroke.width, StrokeCap.Round)
                }
            }

            UiIconType.BACKUP -> {
                drawOval(tint, Offset(w * 0.18f, h * 0.14f), Size(w * 0.64f, h * 0.24f), style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.18f, h * 0.74f), stroke.width)
                drawLine(tint, Offset(w * 0.82f, h * 0.26f), Offset(w * 0.82f, h * 0.74f), stroke.width)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.18f, h * 0.62f), Size(w * 0.64f, h * 0.24f), style = stroke)
            }

            UiIconType.RESTORE -> {
                drawArc(tint, 40f, 280f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.16f, h * 0.34f)
                    lineTo(w * 0.26f, h * 0.18f)
                    lineTo(w * 0.42f, h * 0.28f)
                }
                drawPath(arrow, tint, style = stroke)
            }

            UiIconType.FOLDER -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.26f)
                    lineTo(w * 0.40f, h * 0.26f)
                    lineTo(w * 0.50f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.80f)
                    lineTo(w * 0.14f, h * 0.80f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            UiIconType.SETTINGS -> {
                drawCircle(tint, w * 0.16f, Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(tint, w * 0.33f, Offset(w * 0.5f, h * 0.5f), style = stroke)
            }

            UiIconType.DEMO -> {
                val star = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.60f, h * 0.40f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.60f, h * 0.60f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.40f, h * 0.60f)
                    lineTo(w * 0.12f, h * 0.50f)
                    lineTo(w * 0.40f, h * 0.40f)
                    close()
                }
                drawPath(star, tint, style = stroke)
            }

            UiIconType.CHEVRON_LEFT -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.78f)
                }
                drawPath(p, tint, style = stroke)
            }

            UiIconType.CHEVRON_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.38f, h * 0.78f)
                }
                drawPath(p, tint, style = stroke)
            }

            UiIconType.CHEVRON_DOWN -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.76f, h * 0.38f)
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}

/**
 * Custom vector Painter for the LeaveLedger application window icon.
 */
object LeaveLedgerAppIconPainter : Painter() {
    override val intrinsicSize: Size = Size(256f, 256f)

    override fun DrawScope.onDraw() {
        val w = size.width
        val h = size.height
        // Rounded deep-blue app badge
        drawRoundRect(
            color = Color(0xFF2B65D9),
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = Size(w * 0.88f, h * 0.88f),
            cornerRadius = CornerRadius(w * 0.20f),
        )
        // White calendar card
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.20f, h * 0.26f),
            size = Size(w * 0.60f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.08f),
        )
        // Top accent bar
        drawRoundRect(
            color = Color(0xFF548AF7),
            topLeft = Offset(w * 0.20f, h * 0.26f),
            size = Size(w * 0.60f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.06f),
        )
        // Calendar rings
        val ringStroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.36f, h * 0.18f), Offset(w * 0.36f, h * 0.32f), ringStroke.width, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.64f, h * 0.18f), Offset(w * 0.64f, h * 0.32f), ringStroke.width, StrokeCap.Round)
        // Green checkmark inside calendar
        val check = Path().apply {
            moveTo(w * 0.35f, h * 0.60f)
            lineTo(w * 0.46f, h * 0.70f)
            lineTo(w * 0.66f, h * 0.50f)
        }
        drawPath(
            path = check,
            color = Color(0xFF28965A),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
