package com.leaveledger.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.leaveledger.domain.AbsenceType
import io.github.composefluent.FluentTheme
import io.github.composefluent.darkColors
import io.github.composefluent.lightColors

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemeMode = when (code?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

fun detectSystemDarkTheme(): Boolean {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return try {
        when {
            os.contains("mac") -> {
                val proc = ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle")
                    .redirectErrorStream(true)
                    .start()
                val out = proc.inputStream.bufferedReader().readText().trim()
                proc.waitFor()
                out.equals("Dark", ignoreCase = true)
            }
            os.contains("win") -> {
                val proc = ProcessBuilder(
                    "reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme",
                ).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readText()
                proc.waitFor()
                out.contains("0x0")
            }
            else -> false
        }
    } catch (_: Exception) {
        false
    }
}

@Immutable
data class LeaveLedgerColors(
    val isDark: Boolean,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val toolbarBackground: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSubtle: Color,
    val weekendBg: Color,
    val holidayBg: Color,
    val todayLine: Color,
    val rowAltBg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val errorBg: Color,
    val errorFg: Color,
    val successBg: Color,
    val successFg: Color,
    // Absence type semantic colors
    val vacationBg: Color,
    val vacationFg: Color,
    val sickBg: Color,
    val sickFg: Color,
    val compTimeBg: Color,
    val compTimeFg: Color,
    val unpaidBg: Color,
    val unpaidFg: Color,
    val specialBg: Color,
    val specialFg: Color,
    val parentalBg: Color,
    val parentalFg: Color,
)

val LightLeaveLedgerColors = LeaveLedgerColors(
    isDark = false,
    surface = Color(0xFFF3F3F3),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF9F9F9),
    toolbarBackground = Color(0xFFF3F3F3),
    border = Color(0xFFE0E0E0),
    borderSubtle = Color(0xFFEBEBEB),
    textPrimary = Color(0xFF1B1B1B),
    textSecondary = Color(0xFF5D5D5D),
    textMuted = Color(0xFF767676),
    accent = Color(0xFF0067C0),
    accentSubtle = Color(0xFFE5F1FB),
    weekendBg = Color(0xFFECEEF2),
    holidayBg = Color(0xFFFDECE8),
    todayLine = Color(0xFFC42B1C),
    rowAltBg = Color(0xFFFAFAFC),
    warningBg = Color(0xFFFFF4CE),
    warningFg = Color(0xFF9D5D00),
    errorBg = Color(0xFFFDE7E9),
    errorFg = Color(0xFFC42B1C),
    successBg = Color(0xFFDFF6DD),
    successFg = Color(0xFF0F7B0F),
    vacationBg = Color(0xFF0067C0),
    vacationFg = Color(0xFFFFFFFF),
    sickBg = Color(0xFFD13438),
    sickFg = Color(0xFFFFFFFF),
    compTimeBg = Color(0xFF107C10),
    compTimeFg = Color(0xFFFFFFFF),
    unpaidBg = Color(0xFF6B6E75),
    unpaidFg = Color(0xFFFFFFFF),
    specialBg = Color(0xFF744DA9),
    specialFg = Color(0xFFFFFFFF),
    parentalBg = Color(0xFF008272),
    parentalFg = Color(0xFFFFFFFF),
)

val DarkLeaveLedgerColors = LeaveLedgerColors(
    isDark = true,
    surface = Color(0xFF202020),
    surfaceElevated = Color(0xFF2B2B2B),
    surfaceSubtle = Color(0xFF272727),
    toolbarBackground = Color(0xFF202020),
    border = Color(0xFF3D3D3D),
    borderSubtle = Color(0xFF323232),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFCFCFCF),
    textMuted = Color(0xFF9A9A9A),
    accent = Color(0xFF60CDFF),
    accentSubtle = Color(0xFF1E3647),
    weekendBg = Color(0xFF2A2A2D),
    holidayBg = Color(0xFF3D2729),
    todayLine = Color(0xFFFF6B6B),
    rowAltBg = Color(0xFF252527),
    warningBg = Color(0xFF433519),
    warningFg = Color(0xFFFCE100),
    errorBg = Color(0xFF442726),
    errorFg = Color(0xFFFF99A4),
    successBg = Color(0xFF393D1B),
    successFg = Color(0xFF6CCB5F),
    vacationBg = Color(0xFF2B7CD3),
    vacationFg = Color(0xFFFFFFFF),
    sickBg = Color(0xFFC43E46),
    sickFg = Color(0xFFFFFFFF),
    compTimeBg = Color(0xFF2B8A3E),
    compTimeFg = Color(0xFFFFFFFF),
    unpaidBg = Color(0xFF5D6066),
    unpaidFg = Color(0xFFFFFFFF),
    specialBg = Color(0xFF7E57C2),
    specialFg = Color(0xFFFFFFFF),
    parentalBg = Color(0xFF00897B),
    parentalFg = Color(0xFFFFFFFF),
)

val LocalLeaveLedgerColors = compositionLocalOf { LightLeaveLedgerColors }

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank() || !hex.matches(Regex("#[0-9A-Fa-f]{6}"))) return null
    return try {
        val rgb = hex.substring(1).toLong(16)
        Color(0xFF000000L or rgb)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun LeaveLedgerTheme(
    themeMode: ThemeMode,
    customTypeColors: Map<AbsenceType, String> = emptyMap(),
    systemDark: Boolean = detectSystemDarkTheme(),
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val fluentColors = if (isDark) darkColors() else lightColors()
    val basePalette = if (isDark) DarkLeaveLedgerColors else LightLeaveLedgerColors
    val palette = basePalette.copy(
        vacationBg = parseHexColorOrNull(customTypeColors[AbsenceType.VACATION]) ?: basePalette.vacationBg,
        sickBg = parseHexColorOrNull(customTypeColors[AbsenceType.SICK]) ?: basePalette.sickBg,
        compTimeBg = parseHexColorOrNull(customTypeColors[AbsenceType.COMP_TIME]) ?: basePalette.compTimeBg,
        unpaidBg = parseHexColorOrNull(customTypeColors[AbsenceType.UNPAID]) ?: basePalette.unpaidBg,
        specialBg = parseHexColorOrNull(customTypeColors[AbsenceType.SPECIAL]) ?: basePalette.specialBg,
        parentalBg = parseHexColorOrNull(customTypeColors[AbsenceType.PARENTAL]) ?: basePalette.parentalBg,
    )

    FluentTheme(
        colors = fluentColors,
        useAcrylicPopup = true,
    ) {
        CompositionLocalProvider(LocalLeaveLedgerColors provides palette) {
            content()
        }
    }
}
