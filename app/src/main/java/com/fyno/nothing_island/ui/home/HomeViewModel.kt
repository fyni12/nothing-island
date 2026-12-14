package com.fyno.nothing_island.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import com.fyno.nothing_island.data.preferences.IslandSettingsRepository
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.system.PermissionSnapshot
import com.fyno.nothing_island.system.PermissionStatusChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val settings: IslandSettings = IslandSettings(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val activeOverlayTitle: String? = null
)

class HomeViewModel(
    application: Application,
    private val repository: IslandSettingsRepository = DataStoreIslandSettingsRepository(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = DataStoreIslandSettingsRepository(application)
    )

    private val permissionsFlow = MutableStateFlow(PermissionStatusChecker.check(application))

    val uiState: StateFlow<HomeUiState> = combine(
        repository.settings,
        permissionsFlow,
        IslandRuntime.manager.state
    ) { settings, permissions, islandState ->
        HomeUiState(
            settings = settings,
            permissions = permissions,
            activeOverlayTitle = if (islandState.isVisible) islandState.currentEvent?.title else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(permissions = permissionsFlow.value)
    )

    fun refreshPermissions() {
        permissionsFlow.value = PermissionStatusChecker.check(getApplication())
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setIslandEnabled(enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun toggleModule(
        notifications: Boolean? = null,
        media: Boolean? = null,
        charging: Boolean? = null,
        audioDevices: Boolean? = null,
        ringerMode: Boolean? = null,
        calls: Boolean? = null,
        timers: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateModules(
                notificationsEnabled = notifications,
                mediaEnabled = media,
                chargingEnabled = charging,
                audioDevicesEnabled = audioDevices,
                ringerModeEnabled = ringerMode,
                callsEnabled = calls,
                timersEnabled = timers
            )
        }
    }

    fun triggerSampleNotification() {
        IslandRuntime.manager.postEvent(
            IslandEvent(
                id = "demo-notification",
                type = IslandEventType.NOTIFICATION,
                title = "Nothing Island",
                subtitle = "Toca para expandir · desliza para descartar",
                compactLabel = "PREVIEW",
                badge = IslandBadgeType.NOTIFICATION,
                accentHighlight = true,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun triggerSampleMedia() {
        IslandRuntime.manager.postEvent(
            IslandEvent(
                id = "demo-media",
                type = IslandEventType.MEDIA,
                title = "Nothing OS Audio",
                subtitle = "Sesión local de prueba",
                compactLabel = "PLAYING",
                badge = IslandBadgeType.MUSIC,
                isPersistent = true,
                timestampMs = System.currentTimeMillis(),
                actions = listOf(
                    IslandAction(
                        id = "demo-prev",
                        label = "",
                        icon = IslandActionIcon.PREVIOUS,
                        onClick = {}
                    ),
                    IslandAction(
                        id = "demo-pause",
                        label = "Pausa",
                        icon = IslandActionIcon.PAUSE,
                        onClick = { IslandRuntime.manager.removeEvent("demo-media") }
                    ),
                    IslandAction(
                        id = "demo-next",
                        label = "",
                        icon = IslandActionIcon.NEXT,
                        onClick = {}
                    )
                )
            )
        )
    }

    fun clearPreviewIsland() {
        IslandRuntime.manager.clearAll()
    }
}
