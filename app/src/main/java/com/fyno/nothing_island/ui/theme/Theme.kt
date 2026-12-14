package com.fyno.nothing_island.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.fyno.nothing_island.data.model.AppThemeMode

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

@Composable
fun NothingIslandTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) NothingDarkColorScheme else NothingLightColorScheme,
        typography = NothingTypography,
        content = content
    )
}
