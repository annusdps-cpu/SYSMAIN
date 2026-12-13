package com.sysmain.monitor.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sysmain.monitor.data.ThemePreference

data class SysmainSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val primaryTint: Color,
    val gridLine: Color,
    val chartAxis: Color,
    val chartText: Color,
    val chartCpuArea: Color,
    val chartBatArea: Color,
    val chartBatDischargeArea: Color,
    val isDark: Boolean
)

private val LightSemantic = SysmainSemanticColors(
    success = Color(0xFF006D30),
    successContainer = Color(0xFF95F8A7),
    onSuccessContainer = Color(0xFF00210A),
    warning = Color(0xFFB56100),
    warningContainer = Color(0xFFFFEDE3),
    onWarningContainer = Color(0xFF4D2600),
    primaryTint = Color(0xFFDBE1FF),
    gridLine = Color(0xFFEDEDF7),
    chartAxis = Color(0xFFC3C6D5),
    chartText = Color(0xFF434653),
    chartCpuArea = Color(0xFFDBE1FF),
    chartBatArea = Color(0xFF95F8A7),
    chartBatDischargeArea = Color(0xFFFFEDE3),
    isDark = false
)

private val DarkSemantic = SysmainSemanticColors(
    success = Color(0xFF7FDA90),
    successContainer = Color(0xFF005323),
    onSuccessContainer = Color(0xFF9BF7AA),
    warning = Color(0xFFFFB77E),
    warningContainer = Color(0xFF6E3900),
    onWarningContainer = Color(0xFFFFDCC3),
    primaryTint = Color(0xFF1E2D56),
    gridLine = Color(0xFF24262E),
    chartAxis = Color(0xFF434653),
    chartText = Color(0xFFC3C6D5),
    chartCpuArea = Color(0xFF1E2D56),
    chartBatArea = Color(0xFF005323),
    chartBatDischargeArea = Color(0xFF6E3900),
    isDark = true
)

val LocalSysmainColors = staticCompositionLocalOf { LightSemantic }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0040A8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2B59C3),
    onPrimaryContainer = Color(0xFFD0DAFF),
    secondary = Color(0xFF006A63),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF99EFE5),
    onSecondaryContainer = Color(0xFF006F67),
    tertiary = Color(0xFF703A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF934E00),
    onTertiaryContainer = Color(0xFFFFD2B1),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF1A1B22),
    surface = Color(0xFFFAF8FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3FC),
    surfaceContainer = Color(0xFFEDEDF7),
    surfaceContainerHigh = Color(0xFFE8E7F1),
    surfaceContainerHighest = Color(0xFFE2E2EB),
    onSurface = Color(0xFF1A1B22),
    surfaceVariant = Color(0xFFE0E2F1),
    onSurfaceVariant = Color(0xFF434653),
    outline = Color(0xFF747684),
    outlineVariant = Color(0xFFC3C6D5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF930009)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB3C5FF),
    onPrimary = Color(0xFF002A76),
    primaryContainer = Color(0xFF0040A8),
    onPrimaryContainer = Color(0xFF9DB5FF),
    secondary = Color(0xFF84D5CC),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF006861),
    onSecondaryContainer = Color(0xFF92E3DA),
    tertiary = Color(0xFFFFB77E),
    onTertiary = Color(0xFF4D2600),
    tertiaryContainer = Color(0xFF703A00),
    onTertiaryContainer = Color(0xFFF3A666),
    background = Color(0xFF0D0F14),
    onBackground = Color(0xFFE2E2EB),
    surface = Color(0xFF0D0F14),
    surfaceContainerLowest = Color(0xFF181B24),
    surfaceContainerLow = Color(0xFF212531),
    surfaceContainer = Color(0xFF2A2F3E),
    surfaceContainerHigh = Color(0xFF323849),
    surfaceContainerHighest = Color(0xFF3C4356),
    onSurface = Color(0xFFE2E2EB),
    surfaceVariant = Color(0xFF4F566B),
    onSurfaceVariant = Color(0xFFC8CBD8),
    outline = Color(0xFF8E95AA),
    outlineVariant = Color(0xFF4F566B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690004),
    errorContainer = Color(0xFF930009),
    onErrorContainer = Color(0xFFFFDAD5)
)

private val SysmainTypography = Typography(
    displaySmall = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.25).sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp, fontWeight = FontWeight.Medium),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.2.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp, fontWeight = FontWeight.SemiBold)
)

val MonoMdStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontWeight = FontWeight.SemiBold,
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

val MonoSmStyle = TextStyle(
    fontSize = 11.sp,
    lineHeight = 15.sp,
    fontWeight = FontWeight.Medium,
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

val MonoTextStyle = MonoSmStyle

@Composable
fun SysmainTheme(
    preference: ThemePreference,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (preference) {
        ThemePreference.AUTO -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val scheme = if (useDark) DarkColorScheme else LightColorScheme
    val semantic = if (useDark) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalSysmainColors provides semantic) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SysmainTypography,
            content = content
        )
    }
}
