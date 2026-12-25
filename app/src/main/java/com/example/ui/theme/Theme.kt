package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SolvoraDarkScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF15346B),
    onPrimaryContainer = Color(0xFFD8E7FF),
    secondary = CyanAccent,
    onSecondary = NavyVoid,
    secondaryContainer = CyanTint,
    onSecondaryContainer = Color(0xFFCFF2FF),
    tertiary = GoldPro,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = IceWhite,
    surface = NavyDeep,
    onSurface = IceWhite,
    surfaceVariant = NavySurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyDeep,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavyElevated,
    surfaceContainerHighest = Color(0xFF1D3052),
    outline = NavyBorder,
    outlineVariant = Color(0xFF182947),
    error = RoseError,
    onError = PureWhite,
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFFCBD4)
)

private val SolvoraLightScheme = lightColorScheme(
    primary = ElectricBlueDeep,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFDAE8FF),
    onPrimaryContainer = Color(0xFF0A2A66),
    secondary = Color(0xFF0284C7),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    onTertiary = PureWhite,
    background = LightCanvas,
    onBackground = LightNavyInk,
    surface = LightCard,
    onSurface = LightNavyInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = LightCard,
    surfaceContainerHigh = Color(0xFFEEF3FA),
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = PureWhite,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF881337)
)

val SolvoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class SolvoraExtendedColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroDeep: Color,
    val cardBorder: Color,
    val subtleText: Color
)

val LocalSolvoraColors = staticCompositionLocalOf {
    SolvoraExtendedColors(
        isDark = true,
        success = EmeraldSuccess,
        successContainer = EmeraldContainerDark,
        warning = AmberWarning,
        warningContainer = AmberContainerDark,
        heroDeep = NavyVoid,
        cardBorder = NavyBorder,
        subtleText = SlateMuted
    )
}

@Composable
fun SolvoraTheme(
    darkTheme: Boolean = true,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) {
        SolvoraExtendedColors(
            isDark = true,
            success = EmeraldSuccess,
            successContainer = EmeraldContainerDark,
            warning = AmberWarning,
            warningContainer = AmberContainerDark,
            heroDeep = NavyVoid,
            cardBorder = NavyBorder,
            subtleText = SlateMuted
        )
    } else {
        SolvoraExtendedColors(
            isDark = false,
            success = Color(0xFF059669),
            successContainer = EmeraldContainerLight,
            warning = Color(0xFFD97706),
            warningContainer = AmberContainerLight,
            heroDeep = NavyDeep,
            cardBorder = LightBorder,
            subtleText = Color(0xFF64748B)
        )
    }

    CompositionLocalProvider(LocalSolvoraColors provides extended) {
        MaterialTheme(
            colorScheme = if (darkTheme) SolvoraDarkScheme else SolvoraLightScheme,
            typography = solvoraTypography(isArabic),
            shapes = SolvoraShapes,
            content = content
        )
    }
}

object SolvoraDesign {
    val colors: SolvoraExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSolvoraColors.current
}
