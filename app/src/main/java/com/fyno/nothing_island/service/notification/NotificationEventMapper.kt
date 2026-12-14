package com.fyno.nothing_island.service.notification

import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType

data class NotificationActionRecord(
    val label: String,
    val onClick: () -> Unit
)

/**
 * Pure Kotlin representation of a StatusBarNotification so parsing and classification
 * can be unit-tested deterministically on the JVM without Android framework mocks.
 */
data class NotificationRecord(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val subText: String = "",
    val category: String? = null,
    val isGroupSummary: Boolean = false,
    val isOngoing: Boolean = false,
    val isClearable: Boolean = true,
    val usesChronometer: Boolean = false,
    val chronometerBaseMs: Long? = null,
    val chronometerCountDown: Boolean = false,
    val hasMediaStyle: Boolean = false,
    val postTimeMs: Long = 0L,
    val actions: List<NotificationActionRecord> = emptyList(),
    val onOpen: (() -> Unit)? = null
)

object NotificationEventMapper {

    const val CATEGORY_CALL = "call"
    const val CATEGORY_ALARM = "alarm"
    const val CATEGORY_STOPWATCH = "stopwatch"

    private val KNOWN_CLOCK_PACKAGES = setOf(
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.nothing.deskclock",
        "com.nothing.clock",
        "com.oneplus.deskclock",
        "com.miui.clock",
        "com.coloros.alarmclock"
    )

    private val TIMER_KEYWORDS = listOf(
        "stopwatch", "cronómetro", "cronometro", "timer", "temporizador"
    )

    private val ANSWER_KEYWORDS = listOf("answer", "accept", "responder", "contestar", "aceptar")
    private val HANGUP_KEYWORDS = listOf("decline", "reject", "hang", "end", "colgar", "rechazar", "finalizar")
    private val PAUSE_KEYWORDS = listOf("pause", "pausar", "detener", "stop")
    private val PLAY_KEYWORDS = listOf("resume", "start", "reanudar", "iniciar")
    private val DISMISS_KEYWORDS = listOf("dismiss", "cancel", "delete", "descartar", "cancelar", "cerrar")

    fun eventIdForKey(notificationKey: String): String = "notif:$notificationKey"

    fun map(
        record: NotificationRecord,
        selfPackageName: String,
        ignoredPackages: Set<String> = emptySet()
    ): IslandEvent? {
        if (record.packageName == selfPackageName) return null
        if (record.packageName in ignoredPackages) return null
        if (record.isGroupSummary) return null
        if (record.hasMediaStyle) return null

        val cleanTitle = record.title.trim()
        val cleanText = record.text.trim()
        val cleanSubText = record.subText.trim()
        val cleanAppName = record.appName.trim()

        if (cleanTitle.isEmpty() && cleanText.isEmpty() && !record.usesChronometer) return null

        return when {
            isCallNotification(record) -> mapCall(record, cleanAppName, cleanTitle, cleanText, cleanSubText)
            isTimerNotification(record) -> mapTimer(record, cleanAppName, cleanTitle, cleanText, cleanSubText)
            record.isOngoing && !record.isClearable -> null
            else -> mapStandardNotification(record, cleanAppName, cleanTitle, cleanText, cleanSubText)
        }
    }

    private fun isCallNotification(record: NotificationRecord): Boolean {
        return record.category == CATEGORY_CALL
    }

    private fun isTimerNotification(record: NotificationRecord): Boolean {
        if (record.category == CATEGORY_ALARM || record.category == CATEGORY_STOPWATCH) {
            return true
        }
        if (record.usesChronometer && record.isOngoing) {
            return true
        }
        if (record.isOngoing && record.packageName in KNOWN_CLOCK_PACKAGES) {
            return true
        }
        if (record.isOngoing) {
            val combined = "${record.title} ${record.subText}".lowercase()
            if (TIMER_KEYWORDS.any { combined.contains(it) }) {
                return true
            }
        }
        return false
    }

    private fun mapCall(
        record: NotificationRecord,
        appName: String,
        title: String,
        text: String,
        subText: String
    ): IslandEvent {
        val displayTitle = title.ifEmpty { appName.ifEmpty { "Llamada" } }
        val displaySubtitle = text.ifEmpty { subText.ifEmpty { appName } }
        return IslandEvent(
            id = eventIdForKey(record.key),
            type = IslandEventType.CALL,
            title = displayTitle,
            subtitle = displaySubtitle,
            compactLabel = displayTitle.take(MAX_COMPACT_LABEL_CHARS),
            badge = IslandBadgeType.CALL,
            accentHighlight = true,
            isPersistent = record.isOngoing,
            sourcePackage = record.packageName,
            timestampMs = record.postTimeMs,
            actions = mapActions(record.actions, IslandEventType.CALL),
            onOpen = record.onOpen
        )
    }

    private fun mapTimer(
        record: NotificationRecord,
        appName: String,
        title: String,
        text: String,
        subText: String
    ): IslandEvent {
        val defaultTitle = if (record.chronometerCountDown) "Temporizador" else "Cronómetro"
        val displayTitle = title.ifEmpty { appName.ifEmpty { defaultTitle } }
        val displaySubtitle = text.ifEmpty { subText }
        val activeChronoBase = if (record.usesChronometer) {
            record.chronometerBaseMs?.takeIf { it > 0L }
        } else {
            null
        }
        val compact = if (displaySubtitle.isNotEmpty() && displaySubtitle.length <= MAX_COMPACT_LABEL_CHARS) {
            displaySubtitle
        } else {
            displayTitle.take(MAX_COMPACT_LABEL_CHARS)
        }
        return IslandEvent(
            id = eventIdForKey(record.key),
            type = IslandEventType.TIMER,
            title = displayTitle,
            subtitle = displaySubtitle,
            compactLabel = compact,
            badge = IslandBadgeType.TIMER,
            accentHighlight = activeChronoBase != null,
            isPersistent = record.isOngoing,
            chronometerBaseMs = activeChronoBase,
            chronometerCountDown = record.chronometerCountDown,
            sourcePackage = record.packageName,
            timestampMs = record.postTimeMs,
            actions = mapActions(record.actions, IslandEventType.TIMER),
            onOpen = record.onOpen
        )
    }

    private fun mapStandardNotification(
        record: NotificationRecord,
        appName: String,
        title: String,
        text: String,
        subText: String
    ): IslandEvent {
        val displayTitle = title.ifEmpty { appName }
        val displaySubtitle = text.ifEmpty { subText }
        val compact = appName.ifEmpty { displayTitle }.take(MAX_COMPACT_LABEL_CHARS)
        return IslandEvent(
            id = eventIdForKey(record.key),
            type = IslandEventType.NOTIFICATION,
            title = displayTitle,
            subtitle = displaySubtitle,
            compactLabel = compact,
            badge = IslandBadgeType.NOTIFICATION,
            accentHighlight = false,
            isPersistent = false,
            sourcePackage = record.packageName,
            timestampMs = record.postTimeMs,
            actions = mapActions(record.actions, IslandEventType.NOTIFICATION),
            onOpen = record.onOpen
        )
    }

    private fun mapActions(
        actions: List<NotificationActionRecord>,
        eventType: IslandEventType
    ): List<IslandAction> {
        return actions
            .filter { it.label.isNotBlank() }
            .take(MAX_ACTIONS)
            .mapIndexed { index, action ->
                val cleanLabel = action.label.trim()
                IslandAction(
                    id = "notif_action_$index",
                    label = cleanLabel,
                    icon = inferActionIcon(cleanLabel, eventType),
                    onClick = action.onClick
                )
            }
    }

    private fun inferActionIcon(label: String, eventType: IslandEventType): IslandActionIcon {
        val normalized = label.lowercase()
        if (eventType == IslandEventType.CALL) {
            if (ANSWER_KEYWORDS.any { normalized.contains(it) }) return IslandActionIcon.ANSWER
            if (HANGUP_KEYWORDS.any { normalized.contains(it) }) return IslandActionIcon.HANG_UP
        }
        if (PAUSE_KEYWORDS.any { normalized.contains(it) }) return IslandActionIcon.PAUSE
        if (PLAY_KEYWORDS.any { normalized.contains(it) }) return IslandActionIcon.PLAY
        if (DISMISS_KEYWORDS.any { normalized.contains(it) }) return IslandActionIcon.DISMISS
        return IslandActionIcon.OPEN
    }

    private const val MAX_COMPACT_LABEL_CHARS = 18
    private const val MAX_ACTIONS = 2
}
