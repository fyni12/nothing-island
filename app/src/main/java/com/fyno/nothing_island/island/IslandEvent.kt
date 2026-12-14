package com.fyno.nothing_island.island

import com.fyno.nothing_island.data.model.IslandSettings

enum class IslandEventType {
    NOTIFICATION,
    MEDIA,
    CHARGING,
    AUDIO_DEVICE,
    RINGER_MODE,
    CALL,
    TIMER
}

enum class IslandBadgeType {
    NOTIFICATION,
    MUSIC,
    BATTERY_CHARGING,
    BATTERY_FAST,
    HEADPHONES,
    SOUND_NORMAL,
    SOUND_VIBRATE,
    SOUND_SILENT,
    CALL,
    TIMER
}

enum class IslandActionIcon {
    PLAY,
    PAUSE,
    PREVIOUS,
    NEXT,
    ANSWER,
    HANG_UP,
    DISMISS,
    OPEN
}

data class IslandAction(
    val id: String,
    val label: String,
    val icon: IslandActionIcon,
    val onClick: () -> Unit
)

data class IslandEvent(
    val id: String,
    val type: IslandEventType,
    val title: String,
    val subtitle: String = "",
    val compactLabel: String = "",
    val badge: IslandBadgeType = IslandBadgeType.NOTIFICATION,
    val accentHighlight: Boolean = false,
    val priority: Int = defaultPriorityFor(type),
    val isPersistent: Boolean = false,
    val isPlaying: Boolean = false,
    val artwork: Any? = null,
    val accentColorArgb: Int? = null,
    val chronometerBaseMs: Long? = null,
    val chronometerCountDown: Boolean = false,
    val sourcePackage: String? = null,
    val timestampMs: Long = 0L,
    val preferPeek: Boolean = false,
    val actions: List<IslandAction> = emptyList(),
    val onOpen: (() -> Unit)? = null
) {
    fun isModuleEnabled(settings: IslandSettings): Boolean = when (type) {
        IslandEventType.NOTIFICATION -> settings.notificationsEnabled
        IslandEventType.MEDIA -> settings.mediaEnabled
        IslandEventType.CHARGING -> settings.chargingEnabled
        IslandEventType.AUDIO_DEVICE -> settings.audioDevicesEnabled
        IslandEventType.RINGER_MODE -> settings.ringerModeEnabled
        IslandEventType.CALL -> settings.callsEnabled
        IslandEventType.TIMER -> settings.timersEnabled
    }

    /**
     * Returns the auto-hide timeout in milliseconds for this event, or null if the event
     * should remain visible in compact mode until explicitly updated/removed.
     */
    fun autoHideTimeoutMillis(settings: IslandSettings): Long? = when (type) {
        IslandEventType.MEDIA -> if (settings.autoHideMediaWhenIdle) {
            settings.mediaAutoHideSec.coerceAtLeast(3) * 1_000L
        } else {
            null
        }
        IslandEventType.CALL,
        IslandEventType.TIMER -> if (isPersistent) null else settings.notificationAutoHideSec.coerceAtLeast(2) * 1_000L
        IslandEventType.NOTIFICATION -> settings.notificationAutoHideSec.coerceAtLeast(2) * 1_000L
        IslandEventType.CHARGING,
        IslandEventType.AUDIO_DEVICE,
        IslandEventType.RINGER_MODE -> settings.systemEventAutoHideSec.coerceAtLeast(2) * 1_000L
    }

    companion object {
        fun defaultPriorityFor(type: IslandEventType): Int = when (type) {
            IslandEventType.CALL -> 100
            IslandEventType.TIMER -> 80
            IslandEventType.NOTIFICATION -> 60
            IslandEventType.CHARGING -> 50
            IslandEventType.AUDIO_DEVICE -> 50
            IslandEventType.RINGER_MODE -> 45
            IslandEventType.MEDIA -> 30
        }
    }
}

/**
 * Pure Kotlin chronometer/timer formatter (`MM:SS` or `H:MM:SS`) for live stopwatch and countdown pills.
 */
object ChronometerFormatter {
    fun format(nowMs: Long, baseMs: Long, countDown: Boolean): String {
        val diffMs = if (countDown) {
            (baseMs - nowMs).coerceAtLeast(0L)
        } else {
            (nowMs - baseMs).coerceAtLeast(0L)
        }
        val totalSeconds = diffMs / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
