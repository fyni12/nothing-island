package com.fyno.nothing_island.data.model

enum class AppThemeMode {
    DARK,
    LIGHT,
    LIQUID_GLASS,
    SYSTEM,
    CUSTOM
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

enum class AccentColorPreset {
    NOTHING_RED,
    PURE_WHITE,
    ELECTRIC_BLUE,
    MATRIX_GREEN,
    AMBER,
    DYNAMIC_ARTWORK
}

enum class IslandBorderStyle {
    SUBTLE,
    ACCENT_GLOW,
    NONE
}

enum class MediaVisualStyle {
    SPINNING_VINYL,
    STATIC_ARTWORK,
    MINIMAL_ICON
}

enum class CompactLongPressAction {
    OPEN_APP,
    DISMISS,
    NONE
}

enum class HorizontalSwipeAction {
    CYCLE_OR_DISMISS,
    DISMISS_ONLY,
    DISABLED
}

enum class CompactRightIndicator {
    AUTO,
    DOT_ONLY,
    CLEAN
}

data class IslandSettings(
    val islandEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val customBackgroundColorArgb: Int = 0xFF0B1020.toInt(),
    val customAccentColorArgb: Int = 0xFF0EA5E9.toInt(),
    // Position & size (calibrated defaults for Nothing Phone (2a) centered punch-hole)
    val offsetXdp: Int = 0,
    val offsetYdp: Int = 7,
    val pillWidthDp: Int = 125,
    val pillHeightDp: Int = 29,
    val cutoutAlignment: CutoutAlignment = CutoutAlignment.CENTER,
    // Appearance & aesthetics
    val accentColorPreset: AccentColorPreset = AccentColorPreset.NOTHING_RED,
    val borderStyle: IslandBorderStyle = IslandBorderStyle.SUBTLE,
    val expandedCornerRadiusDp: Int = 26,
    val islandOpacity: Float = 1.0f,
    val mediaVisualStyle: MediaVisualStyle = MediaVisualStyle.SPINNING_VINYL,
    val showMediaVisualizer: Boolean = true,
    // Expanded card layout (calibrated so text sits cleanly below the front camera punch-hole)
    val expandedTopPaddingDp: Int = 34,
    val expandedWidthDp: Int = 336,
    val expandedFontScale: Float = 1.0f,
    val showExpandedActions: Boolean = true,
    val showExpandedFooterHint: Boolean = true,
    // Interactions & gestures
    val collapseOnOutsideTouch: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val compactLongPressAction: CompactLongPressAction = CompactLongPressAction.OPEN_APP,
    val horizontalSwipeAction: HorizontalSwipeAction = HorizontalSwipeAction.CYCLE_OR_DISMISS,
    val expandedAutoCollapseSec: Int = 0,
    // Privacy & compact display
    val hideSensitiveOnLockScreen: Boolean = false,
    val compactRightIndicator: CompactRightIndicator = CompactRightIndicator.AUTO,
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
    val hideInGameMode: Boolean = true,
    // Notification Peek (non-intrusive pop-up preview)
    val peekDurationSec: Int = 2,
    val peekNotificationPackages: Set<String> = emptySet(),
    // Manual game list (supplements automatic Android CATEGORY_GAME detection)
    val gameModePackages: Set<String> = emptySet(),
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
