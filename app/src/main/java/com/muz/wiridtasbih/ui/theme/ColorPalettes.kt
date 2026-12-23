package com.muz.wiridtasbih.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.muz.wiridtasbih.data.preferences.AccentPalette

/**
 * Warna semantik tambahan khusus untuk kad Wirid, garisan emas Rumi,
 * cincin Tasbih, dan penunjuk status kalibrasi Kompas Kiblat.
 */
@Immutable
data class ExtendedWiridColors(
    val accentLine: Color,
    val qiblaAligned: Color,
    val calibrationWarn: Color,
    val calibrationError: Color,
    val cardBorder: Color,
    val arabicText: Color,
    val rumiText: Color,
    val subtleBadgeBg: Color,
    val subtleBadgeContent: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    extendedColorsFor(AccentPalette.EMERALD_GOLD, isDark = false, isAmoled = false)
}

// =========================================================================
// 1. PALET ZAMRUD & EMAS (EMERALD_GOLD)
// =========================================================================
private val EmeraldLightScheme = lightColorScheme(
    primary = Color(0xFF0E5A3E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5F0E3),
    onPrimaryContainer = Color(0xFF073221),
    secondary = Color(0xFF9A7427),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E9C8),
    onSecondaryContainer = Color(0xFF3E2D09),
    tertiary = Color(0xFF2B6A6C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF8F6F0),
    onBackground = Color(0xFF191D1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191D1A),
    surfaceVariant = Color(0xFFEBE7DC),
    onSurfaceVariant = Color(0xFF474E49),
    outline = Color(0xFFC9C4B6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val EmeraldDarkScheme = darkColorScheme(
    primary = Color(0xFF6CD6A7),
    onPrimary = Color(0xFF063825),
    primaryContainer = Color(0xFF0E4D36),
    onPrimaryContainer = Color(0xFFD5F0E3),
    secondary = Color(0xFFE2BE68),
    onSecondary = Color(0xFF3A2A06),
    secondaryContainer = Color(0xFF4B3810),
    onSecondaryContainer = Color(0xFFF8E7BE),
    tertiary = Color(0xFF81CFD1),
    onTertiary = Color(0xFF053638),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFEAEFE9),
    surface = Color(0xFF161F1B),
    onSurface = Color(0xFFEAEFE9),
    surfaceVariant = Color(0xFF212D27),
    onSurfaceVariant = Color(0xFFB8C4BC),
    outline = Color(0xFF394940),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val EmeraldAmoledScheme = EmeraldDarkScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0B100E),
    surfaceVariant = Color(0xFF141C18),
    outline = Color(0xFF28362F)
)

// =========================================================================
// 2. PALET BIRU MALAM (MIDNIGHT_TEAL)
// =========================================================================
private val MidnightLightScheme = lightColorScheme(
    primary = Color(0xFF124E66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4ECF5),
    onPrimaryContainer = Color(0xFF072B3B),
    secondary = Color(0xFF2E7D87),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6EEF0),
    onSecondaryContainer = Color(0xFF0B353A),
    tertiary = Color(0xFF6B5B95),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F7F9),
    onBackground = Color(0xFF161D22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161D22),
    surfaceVariant = Color(0xFFE1E9EE),
    onSurfaceVariant = Color(0xFF44525B),
    outline = Color(0xFFBDCAD2),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val MidnightDarkScheme = darkColorScheme(
    primary = Color(0xFF7AD0EC),
    onPrimary = Color(0xFF053445),
    primaryContainer = Color(0xFF104358),
    onPrimaryContainer = Color(0xFFD4ECF5),
    secondary = Color(0xFF83D5DF),
    onSecondary = Color(0xFF06373C),
    secondaryContainer = Color(0xFF164C53),
    onSecondaryContainer = Color(0xFFD6EEF0),
    tertiary = Color(0xFFC4B6E8),
    onTertiary = Color(0xFF2D214C),
    background = Color(0xFF0D1419),
    onBackground = Color(0xFFE5EEF2),
    surface = Color(0xFF131D24),
    onSurface = Color(0xFFE5EEF2),
    surfaceVariant = Color(0xFF1D2B35),
    onSurfaceVariant = Color(0xFFB3C3CE),
    outline = Color(0xFF344755),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val MidnightAmoledScheme = MidnightDarkScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF090E12),
    surfaceVariant = Color(0xFF121B22),
    outline = Color(0xFF253540)
)

// =========================================================================
// 3. PALET PASIR GURUN (WARM_SAND)
// =========================================================================
private val WarmSandLightScheme = lightColorScheme(
    primary = Color(0xFF7D5324),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF5E2C8),
    onPrimaryContainer = Color(0xFF342008),
    secondary = Color(0xFF4F6B4B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCEAD9),
    onSecondaryContainer = Color(0xFF1B2E19),
    tertiary = Color(0xFF8C6239),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF211B14),
    surface = Color(0xFFFFFCF7),
    onSurface = Color(0xFF211B14),
    surfaceVariant = Color(0xFFEEE5D6),
    onSurfaceVariant = Color(0xFF564B3E),
    outline = Color(0xFFD0C4B2),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val WarmSandDarkScheme = darkColorScheme(
    primary = Color(0xFFE5BC87),
    onPrimary = Color(0xFF3E260A),
    primaryContainer = Color(0xFF5C3D18),
    onPrimaryContainer = Color(0xFFF5E2C8),
    secondary = Color(0xFFA7CBA1),
    onSecondary = Color(0xFF183316),
    secondaryContainer = Color(0xFF2F4A2B),
    onSecondaryContainer = Color(0xFFDCEAD9),
    tertiary = Color(0xFFE0B892),
    onTertiary = Color(0xFF3E2610),
    background = Color(0xFF16130F),
    onBackground = Color(0xFFF1EAE0),
    surface = Color(0xFF1F1B15),
    onSurface = Color(0xFFF1EAE0),
    surfaceVariant = Color(0xFF2C261E),
    onSurfaceVariant = Color(0xFFC6BAAB),
    outline = Color(0xFF483F34),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val WarmSandAmoledScheme = WarmSandDarkScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0E0C09),
    surfaceVariant = Color(0xFF1A1611),
    outline = Color(0xFF342C22)
)

fun colorSchemeFor(
    palette: AccentPalette,
    isDark: Boolean,
    isAmoled: Boolean
): ColorScheme {
    return when (palette) {
        AccentPalette.EMERALD_GOLD -> when {
            !isDark -> EmeraldLightScheme
            isAmoled -> EmeraldAmoledScheme
            else -> EmeraldDarkScheme
        }
        AccentPalette.MIDNIGHT_TEAL -> when {
            !isDark -> MidnightLightScheme
            isAmoled -> MidnightAmoledScheme
            else -> MidnightDarkScheme
        }
        AccentPalette.WARM_SAND -> when {
            !isDark -> WarmSandLightScheme
            isAmoled -> WarmSandAmoledScheme
            else -> WarmSandDarkScheme
        }
    }
}

fun extendedColorsFor(
    palette: AccentPalette,
    isDark: Boolean,
    isAmoled: Boolean
): ExtendedWiridColors {
    val accentLine = when (palette) {
        AccentPalette.EMERALD_GOLD -> if (isDark) Color(0xFFE2BE68) else Color(0xFFC29B3E)
        AccentPalette.MIDNIGHT_TEAL -> if (isDark) Color(0xFF7AD0EC) else Color(0xFF2B7A94)
        AccentPalette.WARM_SAND -> if (isDark) Color(0xFFE5BC87) else Color(0xFFB57F3C)
    }

    val cardBorder = when {
        !isDark -> Color(0xFFE2DDD0)
        isAmoled -> Color(0xFF222826)
        else -> Color(0xFF2A3530)
    }

    return ExtendedWiridColors(
        accentLine = accentLine,
        qiblaAligned = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
        calibrationWarn = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        calibrationError = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
        cardBorder = cardBorder,
        arabicText = if (isDark) Color(0xFFF5F7F4) else Color(0xFF131A16),
        rumiText = if (isDark) Color(0xFFD8DFD9) else Color(0xFF333D37),
        subtleBadgeBg = if (isDark) Color(0xFF282315) else Color(0xFFF5EBD2),
        subtleBadgeContent = if (isDark) Color(0xFFEAC877) else Color(0xFF7C5A12)
    )
}

/**
 * Warna pratonton kecil untuk pemilih palet di skrin Tetapan.
 */
fun palettePreviewColors(palette: AccentPalette): Pair<Color, Color> = when (palette) {
    AccentPalette.EMERALD_GOLD -> Color(0xFF0E5A3E) to Color(0xFFD9B35C)
    AccentPalette.MIDNIGHT_TEAL -> Color(0xFF124E66) to Color(0xFF7AD0EC)
    AccentPalette.WARM_SAND -> Color(0xFF7D5324) to Color(0xFFE5BC87)
}
