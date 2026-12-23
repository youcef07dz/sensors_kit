package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SensorKitAccents(
    val cyan: Color,
    val amber: Color,
    val emerald: Color,
    val coral: Color,
    val indigo: Color,
    val border: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val textMuted: Color,
    val isDark: Boolean,
)

private val DarkAccents = SensorKitAccents(
    cyan = SignalCyan,
    amber = PrecisionAmber,
    emerald = VerifiedEmerald,
    coral = AlertCoral,
    indigo = ElectricIndigo,
    border = DarkBorder,
    surfaceElevated = DarkSurfaceElevated,
    surfaceHigh = DarkSurfaceHigh,
    textMuted = DarkTextMuted,
    isDark = true,
)

private val LightAccents = SensorKitAccents(
    cyan = SignalCyanDark,
    amber = PrecisionAmberDark,
    emerald = VerifiedEmeraldDark,
    coral = AlertCoralDark,
    indigo = ElectricIndigoDark,
    border = LightBorder,
    surfaceElevated = LightSurfaceElevated,
    surfaceHigh = LightSurfaceHigh,
    textMuted = LightTextMuted,
    isDark = false,
)

val LocalSensorKitAccents = staticCompositionLocalOf { DarkAccents }

private val DarkColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = Color(0xFF04222A),
    primaryContainer = SignalCyanContainerDark,
    onPrimaryContainer = Color(0xFF9CEBFA),
    secondary = PrecisionAmber,
    onSecondary = Color(0xFF281900),
    secondaryContainer = PrecisionAmberContainerDark,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = VerifiedEmerald,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = VerifiedEmeraldContainerDark,
    onTertiaryContainer = Color(0xFF6EE7B7),
    error = AlertCoral,
    onError = Color(0xFF2E040C),
    errorContainer = AlertCoralContainerDark,
    onErrorContainer = Color(0xFFFDA4AF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1C2531),
)

private val LightColorScheme = lightColorScheme(
    primary = SignalCyanDark,
    onPrimary = Color.White,
    primaryContainer = SignalCyanContainerLight,
    onPrimaryContainer = Color(0xFF083344),
    secondary = PrecisionAmberDark,
    onSecondary = Color.White,
    secondaryContainer = PrecisionAmberContainerLight,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = VerifiedEmeraldDark,
    onTertiary = Color.White,
    tertiaryContainer = VerifiedEmeraldContainerLight,
    onTertiaryContainer = Color(0xFF022C22),
    error = AlertCoralDark,
    onError = Color.White,
    errorContainer = AlertCoralContainerLight,
    onErrorContainer = Color(0xFF4C0519),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFDDE4EE),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object SensorKitTheme {
    val accents: SensorKitAccents
        @Composable get() = LocalSensorKitAccents.current
}

@Composable
fun SensorKitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val accents = if (darkTheme) DarkAccents else LightAccents

    CompositionLocalProvider(LocalSensorKitAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
