package com.fyno.nothing_island.island

import com.fyno.nothing_island.data.model.IslandSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Pure Kotlin, event-driven state machine for Nothing Island.
 *
 * Battery guarantees:
 * - Zero polling: uses a single cancellable coroutine timer only while a transient event is visible.
 * - Immediately transitions to [IslandDisplayMode.HIDDEN] when idle or suppressed so the
 *   WindowManager overlay can be completely unmounted.
 */
class IslandStateManager(
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(IslandState())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    @Volatile
    private var settings: IslandSettings = IslandSettings()
    private var suppression: VisibilitySuppression = VisibilitySuppression()
    private var autoHideJob: Job? = null
    private var expandedAutoCollapseJob: Job? = null

    /**
     * Fast, lock-free pre-filter for NotificationListenerService so disabled island states
     * or ignored packages are discarded before inspecting extras or inflating RemoteViews.
     */
    fun shouldProcessNotificationPackage(sourcePackage: String): Boolean {
        val currentSettings = settings
        if (!currentSettings.islandEnabled) return false
        if (sourcePackage in currentSettings.ignoredPackages) return false
        return currentSettings.notificationsEnabled ||
            currentSettings.callsEnabled ||
            currentSettings.timersEnabled
    }

    fun updateSettings(newSettings: IslandSettings) {
        settings = newSettings
        val filteredEvents = _state.value.activeEvents.filter { event ->
            event.isModuleEnabled(settings) &&
                (event.sourcePackage == null || event.sourcePackage !in settings.ignoredPackages)
        }
        val suppressed = suppression.isSuppressed(settings)

        if (filteredEvents.isEmpty()) {
            cancelAutoHide()
            _state.value = IslandState(
                displayMode = IslandDisplayMode.HIDDEN,
                activeEvents = emptyList(),
                currentIndex = 0,
                suppressed = suppressed,
                isDeviceLocked = suppression.onLockScreen
            )
            return
        }

        val currentId = _state.value.currentEvent?.id
        val nextIndex = filteredEvents.indexOfFirst { it.id == currentId }.takeIf { it >= 0 } ?: 0
        val nextMode = when {
            suppressed -> IslandDisplayMode.HIDDEN
            _state.value.displayMode == IslandDisplayMode.HIDDEN -> {
                if (filteredEvents[nextIndex].isPersistent &&
                    filteredEvents[nextIndex].autoHideTimeoutMillis(settings) == null
                ) {
                    IslandDisplayMode.COMPACT
                } else {
                    IslandDisplayMode.HIDDEN
                }
            }
            else -> _state.value.displayMode
        }

        _state.value = IslandState(
            displayMode = nextMode,
            activeEvents = filteredEvents,
            currentIndex = nextIndex,
            suppressed = suppressed,
            isDeviceLocked = suppression.onLockScreen
        )
        rescheduleAutoHide()
    }

    fun updateSuppression(transform: (VisibilitySuppression) -> VisibilitySuppression) {
        suppression = transform(suppression)
        val isNowSuppressed = suppression.isSuppressed(settings)
        val current = _state.value

        if (isNowSuppressed) {
            cancelAutoHide()
            _state.value = current.copy(
                displayMode = IslandDisplayMode.HIDDEN,
                suppressed = true,
                isDeviceLocked = suppression.onLockScreen
            )
        } else if (current.suppressed) {
            val persistentIndex = current.activeEvents.indexOfFirst { it.isPersistent }
            val nextMode = if (persistentIndex >= 0) {
                IslandDisplayMode.COMPACT
            } else {
                IslandDisplayMode.HIDDEN
            }
            _state.value = current.copy(
                displayMode = nextMode,
                currentIndex = if (persistentIndex >= 0) persistentIndex else 0,
                suppressed = false,
                isDeviceLocked = suppression.onLockScreen
            )
            rescheduleAutoHide()
        } else if (current.isDeviceLocked != suppression.onLockScreen) {
            _state.value = current.copy(isDeviceLocked = suppression.onLockScreen)
        }
    }

    fun postEvent(event: IslandEvent) {
        if (!settings.islandEnabled) return
        if (!event.isModuleEnabled(settings)) return
        if (event.sourcePackage != null && event.sourcePackage in settings.ignoredPackages) return

        val current = _state.value
        val previousCurrent = current.currentEvent
        val previousCurrentId = previousCurrent?.id
        val wasAlreadyActive = current.activeEvents.any { it.id == event.id }
        val existingList = current.activeEvents.filterNot { it.id == event.id }
        val updatedEvents = (existingList + event)
            .sortedWith(compareByDescending<IslandEvent> { it.priority }.thenByDescending { it.timestampMs })

        val isSuppressed = suppression.isSuppressed(settings)
        val newEventIndex = updatedEvents.indexOfFirst { it.id == event.id }.coerceAtLeast(0)
        val previousEventIndex = updatedEvents.indexOfFirst { it.id == previousCurrentId }

        val isPeekEvent = event.preferPeek || (
            event.type == IslandEventType.NOTIFICATION &&
                event.sourcePackage != null &&
                event.sourcePackage in settings.peekNotificationPackages
            )

        val currentCallActive = previousCurrent != null &&
            previousCurrent.id != event.id &&
            previousCurrent.type == IslandEventType.CALL &&
            current.displayMode != IslandDisplayMode.HIDDEN

        val currentPeekProtected = current.displayMode == IslandDisplayMode.PEEK &&
            previousCurrent != null &&
            previousCurrent.id != event.id &&
            !isPeekEvent &&
            event.type != IslandEventType.CALL

        // Routine updates to an already-active persistent event (e.g. media metadata or timer tick)
        // must not steal focus away from a currently visible transient notification.
        val routinePersistentUpdateWhileNotifVisible = wasAlreadyActive &&
            event.isPersistent &&
            previousCurrent != null &&
            previousCurrent.id != event.id &&
            !previousCurrent.isPersistent &&
            current.displayMode != IslandDisplayMode.HIDDEN

        // Focus the newly posted event unless an even higher-priority event is currently expanded.
        val currentExpandedHigher = current.displayMode == IslandDisplayMode.EXPANDED &&
            previousCurrent != null &&
            previousCurrent.id != event.id &&
            previousCurrent.priority > event.priority

        val keepPreviousFocus = previousEventIndex >= 0 && when {
            isPeekEvent -> currentCallActive
            currentPeekProtected -> true
            routinePersistentUpdateWhileNotifVisible -> true
            currentExpandedHigher -> true
            else -> false
        }

        val targetIndex = if (keepPreviousFocus) previousEventIndex else newEventIndex
        val targetEventId = updatedEvents.getOrNull(targetIndex)?.id

        val targetMode = when {
            isSuppressed -> IslandDisplayMode.HIDDEN
            isPeekEvent && !currentCallActive -> IslandDisplayMode.PEEK
            keepPreviousFocus -> current.displayMode
            current.displayMode == IslandDisplayMode.EXPANDED && previousCurrentId == event.id -> IslandDisplayMode.EXPANDED
            else -> IslandDisplayMode.COMPACT
        }

        _state.value = IslandState(
            displayMode = targetMode,
            activeEvents = updatedEvents,
            currentIndex = targetIndex,
            suppressed = isSuppressed,
            isDeviceLocked = suppression.onLockScreen
        )

        val focusOrModeChanged = targetEventId != previousCurrentId ||
            targetMode != current.displayMode ||
            targetEventId == event.id
        if (focusOrModeChanged) {
            rescheduleAutoHide()
        }
    }

    fun removeEvent(eventId: String) {
        val current = _state.value
        val remaining = current.activeEvents.filterNot { it.id == eventId }
        if (remaining.isEmpty()) {
            cancelAutoHide()
            _state.value = current.copy(
                displayMode = IslandDisplayMode.HIDDEN,
                activeEvents = emptyList(),
                currentIndex = 0
            )
            return
        }

        val currentId = current.currentEvent?.id
        val nextIndex = if (currentId == eventId) {
            0
        } else {
            remaining.indexOfFirst { it.id == currentId }.takeIf { it >= 0 } ?: 0
        }

        val nextMode = if (current.suppressed || current.displayMode == IslandDisplayMode.HIDDEN) {
            IslandDisplayMode.HIDDEN
        } else {
            IslandDisplayMode.COMPACT
        }

        _state.value = current.copy(
            displayMode = nextMode,
            activeEvents = remaining,
            currentIndex = nextIndex
        )
        rescheduleAutoHide()
    }

    fun toggleExpand() {
        val current = _state.value
        if (!current.isVisible) return

        val nextMode = when (current.displayMode) {
            IslandDisplayMode.COMPACT,
            IslandDisplayMode.PEEK -> IslandDisplayMode.EXPANDED
            IslandDisplayMode.EXPANDED -> IslandDisplayMode.COMPACT
            IslandDisplayMode.HIDDEN -> IslandDisplayMode.HIDDEN
        }
        _state.value = current.copy(displayMode = nextMode)
        rescheduleAutoHide()
    }

    fun collapse() {
        val current = _state.value
        if (current.displayMode != IslandDisplayMode.EXPANDED) return
        _state.value = current.copy(displayMode = IslandDisplayMode.COMPACT)
        rescheduleAutoHide()
    }

    fun cycleNext() {
        val current = _state.value
        if (!current.isVisible || current.activeEvents.size <= 1) return
        val nextIndex = (current.currentIndex + 1) % current.activeEvents.size
        val nextMode = if (current.displayMode == IslandDisplayMode.PEEK) {
            IslandDisplayMode.COMPACT
        } else {
            current.displayMode
        }
        _state.value = current.copy(displayMode = nextMode, currentIndex = nextIndex)
        rescheduleAutoHide()
    }

    fun cyclePrevious() {
        val current = _state.value
        if (!current.isVisible || current.activeEvents.size <= 1) return
        val prevIndex = (current.currentIndex - 1 + current.activeEvents.size) % current.activeEvents.size
        val nextMode = if (current.displayMode == IslandDisplayMode.PEEK) {
            IslandDisplayMode.COMPACT
        } else {
            current.displayMode
        }
        _state.value = current.copy(displayMode = nextMode, currentIndex = prevIndex)
        rescheduleAutoHide()
    }

    fun dismissCurrent() {
        val current = _state.value
        val active = current.currentEvent ?: return

        if (active.isPersistent) {
            // For persistent events (like active media), hide the pill without destroying the session.
            val otherEvents = current.activeEvents.filterNot { it.id == active.id }
            if (otherEvents.isNotEmpty()) {
                val nextIndex = (current.currentIndex + 1) % current.activeEvents.size
                _state.value = current.copy(
                    displayMode = IslandDisplayMode.COMPACT,
                    currentIndex = nextIndex
                )
                rescheduleAutoHide()
            } else {
                cancelAutoHide()
                _state.value = current.copy(displayMode = IslandDisplayMode.HIDDEN)
            }
        } else {
            removeEvent(active.id)
        }
    }

    fun clearAll() {
        cancelAutoHide()
        _state.value = IslandState(
            suppressed = suppression.isSuppressed(settings),
            isDeviceLocked = suppression.onLockScreen
        )
    }

    private fun rescheduleAutoHide() {
        cancelAutoHide()
        val current = _state.value
        val event = current.currentEvent ?: return
        if (!current.isVisible) return

        if (current.displayMode == IslandDisplayMode.EXPANDED && settings.expandedAutoCollapseSec > 0) {
            val collapseDelayMs = settings.expandedAutoCollapseSec.coerceIn(3, 20) * 1_000L
            expandedAutoCollapseJob = scope.launch {
                delay(collapseDelayMs)
                collapse()
            }
        }

        val effectiveTimeout = when (current.displayMode) {
            IslandDisplayMode.PEEK -> settings.peekDurationSec.coerceIn(1, 8) * 1_000L
            IslandDisplayMode.EXPANDED -> {
                val baseTimeout = event.autoHideTimeoutMillis(settings) ?: return
                maxOf(baseTimeout, EXPANDED_MIN_TIMEOUT_MS)
            }
            IslandDisplayMode.COMPACT -> event.autoHideTimeoutMillis(settings) ?: return
            IslandDisplayMode.HIDDEN -> return
        }

        val targetEventId = event.id
        autoHideJob = scope.launch {
            delay(effectiveTimeout)
            onAutoHideExpired(targetEventId)
        }
    }

    private fun onAutoHideExpired(eventId: String) {
        val current = _state.value
        val active = current.currentEvent ?: return
        if (active.id != eventId) return

        if (active.isPersistent) {
            _state.value = current.copy(displayMode = IslandDisplayMode.HIDDEN)
            return
        }

        // Remove expired transient event; if a persistent event (e.g. active media) remains,
        // fall back to it in compact mode instead of hiding completely.
        val remaining = current.activeEvents.filterNot { it.id == eventId }
        val fallbackIndex = remaining.indexOfFirst { it.isPersistent && it.autoHideTimeoutMillis(settings) == null }
        if (fallbackIndex >= 0 && !current.suppressed) {
            _state.value = current.copy(
                displayMode = IslandDisplayMode.COMPACT,
                activeEvents = remaining,
                currentIndex = fallbackIndex
            )
            rescheduleAutoHide()
        } else {
            _state.value = current.copy(
                displayMode = IslandDisplayMode.HIDDEN,
                activeEvents = remaining,
                currentIndex = 0
            )
        }
    }

    private fun cancelAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = null
        expandedAutoCollapseJob?.cancel()
        expandedAutoCollapseJob = null
    }

    companion object {
        private const val EXPANDED_MIN_TIMEOUT_MS = 10_000L
    }
}

/**
 * Process-wide singleton holder bridging the AccessibilityService overlay,
 * future NotificationListener / BroadcastReceivers, and the Configurator UI.
 */
object IslandRuntime {
    private val runtimeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val manager: IslandStateManager = IslandStateManager(runtimeScope)
}
