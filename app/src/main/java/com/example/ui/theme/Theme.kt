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
import com.example.data.local.ThemePreference

@Immutable
data class TruthLensExtendedColors(
    val navBackground: Color,
    val navContent: Color,
    val navMuted: Color,
    val reliable: Color,
    val reliableContainer: Color,
    val verify: Color,
    val verifyContainer: Color,
    val misleading: Color,
    val misleadingContainer: Color,
    val border: Color,
    val cardElevationTint: Color,
    val textTertiary: Color
)

private val LightExtendedColors = TruthLensExtendedColors(
    navBackground = DeepNavy,
    navContent = Color.White,
    navMuted = Color(0xFFB5C4DF),
    reliable = ReliableGreen,
    reliableContainer = ReliableGreenContainer,
    verify = VerifyAmber,
    verifyContainer = VerifyAmberContainer,
    misleading = MisleadingRed,
    misleadingContainer = MisleadingRedContainer,
    border = LightBorder,
    cardElevationTint = Color(0x0A0F1F3D),
    textTertiary = LightTextTertiary
)

private val DarkExtendedColors = TruthLensExtendedColors(
    navBackground = Color(0xFF070E1A),
    navContent = Color(0xFFF1F5F9),
    navMuted = Color(0xFF94A3B8),
    reliable = Color(0xFF34D399),
    reliableContainer = ReliableGreenDarkContainer,
    verify = Color(0xFFFBBF24),
    verifyContainer = VerifyAmberDarkContainer,
    misleading = Color(0xFFF87171),
    misleadingContainer = MisleadingRedDarkContainer,
    border = DarkBorder,
    cardElevationTint = Color(0x33000000),
    textTertiary = DarkTextTertiary
)

val LocalTruthLensColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealLightContainer,
    onPrimaryContainer = TealDark,
    secondary = DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6ECF5),
    onSecondaryContainer = DeepNavy,
    tertiary = VerifyAmber,
    onTertiary = Color.White,
    tertiaryContainer = VerifyAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFEDF2F7),
    error = MisleadingRed,
    onError = Color.White,
    errorContainer = MisleadingRedContainer,
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = TealDarkContainer,
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = Color(0xFF93B4E8),
    onSecondary = DeepNavy,
    secondaryContainer = DeepNavyContainer,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = VerifyAmberDarkContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1E2D47),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = MisleadingRedDarkContainer,
    onErrorContainer = Color(0xFFFECACA)
)

val TruthLensShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun TruthLensTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTruthLensColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TruthLensTypography,
            shapes = TruthLensShapes,
            content = content
        )
    }
}

val MaterialTheme.truthColors: TruthLensExtendedColors
    @Composable get() = LocalTruthLensColors.current
