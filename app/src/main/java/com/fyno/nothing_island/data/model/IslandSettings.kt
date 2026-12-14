package com.fyno.nothing_island.data.model

enum class AppThemeMode {
    DARK,
    LIGHT,
    LIQUID_GLASS,
    SYSTEM
}

enum class CutoutAlignment {
    LEFT,
    CENTER,
    RIGHT
}

enum class AnimationStyle {
    FLUID_SPRING,
    SNAPPY,
    MINIMAL_POWER_SAVE
}

data class IslandSettings(
    val islandEnabled: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    // Position & size (calibrated defaults for Nothing Phone (2a) centered punch-hole)
    val offsetXdp: Int = 0,
    val offsetYdp: Int = 8,
    val pillWidthDp: Int = 124,
    val pillHeightDp: Int = 34,
    val cutoutAlignment: CutoutAlignment = CutoutAlignment.CENTER,
    // Animations & power
    val animationStyle: AnimationStyle = AnimationStyle.FLUID_SPRING,
    val animationSpeed: Float = 1.0f,
    // Timeouts (seconds)
    val notificationAutoHideSec: Int = 5,
    val systemEventAutoHideSec: Int = 3,
    val autoHideMediaWhenIdle: Boolean = false,
    val mediaAutoHideSec: Int = 12,
    // Visibility guards
    val hideInFullscreen: Boolean = true,
    val hideInLandscape: Boolean = true,
    val hideOnLockScreen: Boolean = false,
    // Module toggles
    val notificationsEnabled: Boolean = true,
    val mediaEnabled: Boolean = true,
    val chargingEnabled: Boolean = true,
    val audioDevicesEnabled: Boolean = true,
    val ringerModeEnabled: Boolean = true,
    val callsEnabled: Boolean = true,
    val timersEnabled: Boolean = true,
    // Filtered packages
    val ignoredPackages: Set<String> = emptySet()
)
