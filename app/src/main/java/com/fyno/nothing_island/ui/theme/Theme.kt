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
    customBackgroundColorArgb: Int = 0xFF0B1020.toInt(),
    customAccentColorArgb: Int = 0xFF0EA5E9.toInt(),
    content: @Composable () -> Unit
) {
    val isLiquidGlass = themeMode == AppThemeMode.LIQUID_GLASS
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> NothingDarkColorScheme
        AppThemeMode.LIGHT -> NothingLightColorScheme
        AppThemeMode.LIQUID_GLASS -> NothingLiquidGlassColorScheme
        AppThemeMode.SYSTEM -> if (isSystemInDarkTheme()) NothingDarkColorScheme else NothingLightColorScheme
        AppThemeMode.CUSTOM -> buildCustomColorScheme(
            backgroundArgb = customBackgroundColorArgb,
            accentArgb = customAccentColorArgb
        )
    }

    CompositionLocalProvider(LocalIsLiquidGlass provides isLiquidGlass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NothingTypography,
            content = content
        )
    }
}

private fun buildCustomColorScheme(
    backgroundArgb: Int,
    accentArgb: Int
) = if (CustomColorUtils.isLightColor(backgroundArgb)) {
    val primary = Color(accentArgb)
    val onPrimary = Color(CustomColorUtils.deriveOnColorArgb(accentArgb))
    val background = Color(backgroundArgb)
    val surface = Color(CustomColorUtils.deriveSurfaceArgb(backgroundArgb))
    val surfaceVariant = Color(CustomColorUtils.deriveSurfaceVariantArgb(backgroundArgb))
    val border = Color(CustomColorUtils.deriveBorderArgb(backgroundArgb))
    val onBg = Color(CustomColorUtils.deriveOnColorArgb(backgroundArgb))
    val onBgSecondary = Color(CustomColorUtils.deriveSecondaryOnColorArgb(backgroundArgb))
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.16f),
        onPrimaryContainer = primary,
        secondary = onBg,
        onSecondary = surface,
        background = background,
        onBackground = onBg,
        surface = surface,
        onSurface = onBg,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onBgSecondary,
        outline = border,
        outlineVariant = border,
        error = NothingRed,
        onError = NothingSurfaceLight
    )
} else {
    val primary = Color(accentArgb)
    val onPrimary = Color(CustomColorUtils.deriveOnColorArgb(accentArgb))
    val background = Color(backgroundArgb)
    val surface = Color(CustomColorUtils.deriveSurfaceArgb(backgroundArgb))
    val surfaceVariant = Color(CustomColorUtils.deriveSurfaceVariantArgb(backgroundArgb))
    val border = Color(CustomColorUtils.deriveBorderArgb(backgroundArgb))
    val onBg = Color(CustomColorUtils.deriveOnColorArgb(backgroundArgb))
    val onBgSecondary = Color(CustomColorUtils.deriveSecondaryOnColorArgb(backgroundArgb))
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = primary,
        secondary = onBg,
        onSecondary = background,
        background = background,
        onBackground = onBg,
        surface = surface,
        onSurface = onBg,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onBgSecondary,
        outline = border,
        outlineVariant = border,
        error = NothingRed,
        onError = NothingTextPrimaryDark
    )
}
