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
    val chartGrid: Color,
    val isDark: Boolean
)

private val LightSemantic = SysmainSemanticColors(
    success = Color(0xFF137333),
    successContainer = Color(0xFFE6F4EA),
    onSuccessContainer = Color(0xFF0D652D),
    warning = Color(0xFFB06000),
    warningContainer = Color(0xFFFEF7E0),
    onWarningContainer = Color(0xFF8A4B00),
    primaryTint = Color(0xFFE8F0FE),
    chartGrid = Color(0xFFE2E8F0),
    isDark = false
)

private val DarkSemantic = SysmainSemanticColors(
    success = Color(0xFF81C995),
    successContainer = Color(0xFF123524),
    onSuccessContainer = Color(0xFFA8DAB5),
    warning = Color(0xFFFDD663),
    warningContainer = Color(0xFF3A2A0A),
    onWarningContainer = Color(0xFFFDE293),
    primaryTint = Color(0xFF1A2B45),
    chartGrid = Color(0xFF283244),
    isDark = true
)

val LocalSysmainColors = staticCompositionLocalOf { LightSemantic }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1557B0),
    secondary = Color(0xFF007B83),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = Color(0xFF004D54),
    tertiary = Color(0xFF7B1FA2),
    background = Color(0xFFF4F6F9),
    surface = Color(0xFFF8FAFC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5F9),
    surfaceContainer = Color(0xFFE8EEF5),
    surfaceContainerHigh = Color(0xFFDCE4EE),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFD93025),
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFFA50E0E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0B192E),
    primaryContainer = Color(0xFF1E3A5F),
    secondary = Color(0xFF4DD0E1),
    onSecondary = Color(0xFF052429),
    secondaryContainer = Color(0xFF0E343B),
    onSecondaryContainer = Color(0xFFB2EBF2),
    tertiary = Color(0xFFCE93D8),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF0F141E),
    surfaceContainerLowest = Color(0xFF161D2B),
    surfaceContainerLow = Color(0xFF121824),
    surfaceContainer = Color(0xFF1C2434),
    surfaceContainerHigh = Color(0xFF242E42),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF232C3D),
    error = Color(0xFFF28B82),
    onError = Color(0xFF3C0A07),
    errorContainer = Color(0xFF441614),
    onErrorContainer = Color(0xFFF6AEA9)
)

private val SysmainTypography = Typography(
    headlineLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
)

val MonoTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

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
