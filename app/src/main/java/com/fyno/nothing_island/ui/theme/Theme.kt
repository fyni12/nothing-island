package com.fyno.nothing_island.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fyno.nothing_island.data.model.AppThemeMode

val LocalIsLiquidGlass = staticCompositionLocalOf { false }

private val NothingDarkColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = NothingTextPrimaryDark,
    primaryContainer = NothingRedSoft,
    onPrimaryContainer = NothingRed,
    secondary = NothingTextPrimaryDark,
    onSecondary = NothingBlack,
    background = NothingBlack,
    onBackground = NothingTextPrimaryDark,
    surface = NothingSurfaceDark,
    onSurface = NothingTextPrimaryDark,
    surfaceVariant = NothingSurfaceVariantDark,
    onSurfaceVariant = NothingTextSecondaryDark,
    outline = NothingBorderDark,
    outlineVariant = NothingBorderDark,
    error = NothingRed,
    onError = NothingTextPrimaryDark
)

private val NothingLightColorScheme = lightColorScheme(
    primary = NothingRed,
    onPrimary = NothingSurfaceLight,
    primaryContainer = NothingRedSoft,
    onPrimaryContainer = NothingRed,
    secondary = NothingTextPrimaryLight,
    onSecondary = NothingSurfaceLight,
    background = NothingBackgroundLight,
    onBackground = NothingTextPrimaryLight,
    surface = NothingSurfaceLight,
    onSurface = NothingTextPrimaryLight,
    surfaceVariant = NothingSurfaceVariantLight,
    onSurfaceVariant = NothingTextSecondaryLight,
    outline = NothingBorderLight,
    outlineVariant = NothingBorderLight,
    error = NothingRed,
    onError = NothingSurfaceLight
)

private val NothingLiquidGlassColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = NothingTextPrimaryDark,
    primaryContainer = NothingRedSoft,
    onPrimaryContainer = NothingRed,
    secondary = NothingTextPrimaryDark,
    onSecondary = LiquidGlassBackdrop,
    background = LiquidGlassBackdrop,
    onBackground = NothingTextPrimaryDark,
    surface = LiquidGlassSurface,
    onSurface = NothingTextPrimaryDark,
    surfaceVariant = LiquidGlassSurfaceVariant,
    onSurfaceVariant = Color(0xFFB8C0D0),
    outline = LiquidGlassBorder,
    outlineVariant = LiquidGlassBorderSoft,
    error = NothingRed,
    onError = NothingTextPrimaryDark
)

@Composable
fun NothingIslandTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isLiquidGlass = themeMode == AppThemeMode.LIQUID_GLASS
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> NothingDarkColorScheme
        AppThemeMode.LIGHT -> NothingLightColorScheme
        AppThemeMode.LIQUID_GLASS -> NothingLiquidGlassColorScheme
        AppThemeMode.SYSTEM -> if (isSystemInDarkTheme()) NothingDarkColorScheme else NothingLightColorScheme
    }

    CompositionLocalProvider(LocalIsLiquidGlass provides isLiquidGlass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NothingTypography,
            content = content
        )
    }
}
