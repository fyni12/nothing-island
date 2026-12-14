package com.fyno.nothing_island.island

import com.fyno.nothing_island.data.model.IslandSettings

enum class IslandDisplayMode {
    HIDDEN,
    COMPACT,
    PEEK,
    EXPANDED
}

data class VisibilitySuppression(
    val screenOff: Boolean = false,
    val inFullscreen: Boolean = false,
    val inLandscape: Boolean = false,
    val onLockScreen: Boolean = false,
    val inGameMode: Boolean = false
) {
    fun isSuppressed(settings: IslandSettings): Boolean {
        if (!settings.islandEnabled) return true
        if (screenOff) return true
        if (inGameMode && settings.hideInGameMode) return true
        if (inFullscreen && settings.hideInFullscreen) return true
        if (inLandscape && settings.hideInLandscape) return true
        if (onLockScreen && settings.hideOnLockScreen) return true
        return false
    }
}

data class IslandState(
    val displayMode: IslandDisplayMode = IslandDisplayMode.HIDDEN,
    val activeEvents: List<IslandEvent> = emptyList(),
    val currentIndex: Int = 0,
    val suppressed: Boolean = false,
    val isDeviceLocked: Boolean = false
) {
    val currentEvent: IslandEvent?
        get() = activeEvents.getOrNull(currentIndex)

    val hasMultipleEvents: Boolean
        get() = activeEvents.size > 1

    val isVisible: Boolean
        get() = !suppressed && displayMode != IslandDisplayMode.HIDDEN && currentEvent != null
}
