package com.fyno.nothing_island.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fyno.nothing_island.data.model.AccentColorPreset
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.CompactLongPressAction
import com.fyno.nothing_island.data.model.CompactRightIndicator
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.HorizontalSwipeAction
import com.fyno.nothing_island.data.model.IslandBorderStyle
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.data.model.MediaVisualStyle
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import com.fyno.nothing_island.data.preferences.IslandSettingsRepository
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.service.ServiceStartupCoordinator
import com.fyno.nothing_island.service.system.ChargingSnapshot
import com.fyno.nothing_island.service.system.SystemEventMapper
import com.fyno.nothing_island.system.InstalledAppInfo
import com.fyno.nothing_island.system.InstalledAppsProvider
import com.fyno.nothing_island.system.PermissionSnapshot
import com.fyno.nothing_island.system.PermissionStatusChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val settings: IslandSettings = IslandSettings(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val activeOverlayTitle: String? = null,
    val positionGuideActive: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appsLoading: Boolean = false,
    val appSearchQuery: String = ""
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
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val appsLoadingFlow = MutableStateFlow(false)
    private val appSearchQueryFlow = MutableStateFlow("")
    private var appsLoadedOnce = false

    private val appsStateFlow = combine(
        installedAppsFlow,
        appsLoadingFlow,
        appSearchQueryFlow
    ) { apps, loading, query ->
        Triple(apps, loading, query)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.settings,
        permissionsFlow,
        IslandRuntime.manager.state,
        appsStateFlow
    ) { settings, permissions, islandState, (apps, loading, query) ->
        HomeUiState(
            settings = settings,
            permissions = permissions,
            activeOverlayTitle = if (islandState.isVisible) islandState.currentEvent?.title else null,
            positionGuideActive = islandState.activeEvents.any { it.id == CALIBRATION_GUIDE_ID },
            installedApps = apps,
            appsLoading = loading,
            appSearchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(permissions = permissionsFlow.value)
    )

    fun refreshPermissions() {
        permissionsFlow.value = PermissionStatusChecker.check(getApplication())
    }

    fun loadInstalledAppsIfNeeded() {
        if (appsLoadedOnce || appsLoadingFlow.value) return
        appsLoadingFlow.value = true
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                InstalledAppsProvider.loadLaunchableApps(getApplication())
            }
            installedAppsFlow.value = apps
            appsLoadingFlow.value = false
            appsLoadedOnce = true
        }
    }

    fun setAppSearchQuery(query: String) {
        appSearchQueryFlow.value = query
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setIslandEnabled(enabled)
            if (enabled) {
                ServiceStartupCoordinator.requestNotificationListenerRebindIfNeeded(
                    context = getApplication(),
                    islandEnabled = true
                )
            }
        }
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoStartOnBoot(enabled)
            ServiceStartupCoordinator.syncBootReceiverComponent(
                context = getApplication(),
                enabled = enabled
            )
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun updateCustomThemeColors(
        backgroundColorArgb: Int? = null,
        accentColorArgb: Int? = null
    ) {
        viewModelScope.launch {
            repository.updateCustomThemeColors(
                backgroundColorArgb = backgroundColorArgb,
                accentColorArgb = accentColorArgb
            )
        }
    }

    fun updateGeometry(
        offsetXdp: Int? = null,
        offsetYdp: Int? = null,
        pillWidthDp: Int? = null,
        pillHeightDp: Int? = null,
        cutoutAlignment: CutoutAlignment? = null
    ) {
        viewModelScope.launch {
            repository.updateGeometry(
                offsetXdp = offsetXdp,
                offsetYdp = offsetYdp,
                pillWidthDp = pillWidthDp,
                pillHeightDp = pillHeightDp,
                cutoutAlignment = cutoutAlignment
            )
        }
    }

    fun resetGeometry() {
        val defaults = IslandSettings()
        updateGeometry(
            offsetXdp = defaults.offsetXdp,
            offsetYdp = defaults.offsetYdp,
            pillWidthDp = defaults.pillWidthDp,
            pillHeightDp = defaults.pillHeightDp,
            cutoutAlignment = defaults.cutoutAlignment
        )
    }

    fun updateAppearance(
        accentColorPreset: AccentColorPreset? = null,
        borderStyle: IslandBorderStyle? = null,
        expandedCornerRadiusDp: Int? = null,
        islandOpacity: Float? = null,
        mediaVisualStyle: MediaVisualStyle? = null,
        showMediaVisualizer: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateAppearance(
                accentColorPreset = accentColorPreset,
                borderStyle = borderStyle,
                expandedCornerRadiusDp = expandedCornerRadiusDp,
                islandOpacity = islandOpacity,
                mediaVisualStyle = mediaVisualStyle,
                showMediaVisualizer = showMediaVisualizer
            )
        }
    }

    fun updateExpandedLayout(
        expandedTopPaddingDp: Int? = null,
        expandedWidthDp: Int? = null,
        expandedFontScale: Float? = null,
        showExpandedActions: Boolean? = null,
        showExpandedFooterHint: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateExpandedLayout(
                expandedTopPaddingDp = expandedTopPaddingDp,
                expandedWidthDp = expandedWidthDp,
                expandedFontScale = expandedFontScale,
                showExpandedActions = showExpandedActions,
                showExpandedFooterHint = showExpandedFooterHint
            )
        }
    }

    fun updateInteractions(
        collapseOnOutsideTouch: Boolean? = null,
        hapticFeedbackEnabled: Boolean? = null,
        compactLongPressAction: CompactLongPressAction? = null,
        horizontalSwipeAction: HorizontalSwipeAction? = null,
        expandedAutoCollapseSec: Int? = null
    ) {
        viewModelScope.launch {
            repository.updateInteractions(
                collapseOnOutsideTouch = collapseOnOutsideTouch,
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                compactLongPressAction = compactLongPressAction,
                horizontalSwipeAction = horizontalSwipeAction,
                expandedAutoCollapseSec = expandedAutoCollapseSec
            )
        }
    }

    fun updatePrivacyAndCompact(
        hideSensitiveOnLockScreen: Boolean? = null,
        compactRightIndicator: CompactRightIndicator? = null
    ) {
        viewModelScope.launch {
            repository.updatePrivacyAndCompact(
                hideSensitiveOnLockScreen = hideSensitiveOnLockScreen,
                compactRightIndicator = compactRightIndicator
            )
        }
    }

    fun setAnimationStyle(style: AnimationStyle) {
        viewModelScope.launch { repository.setAnimationStyle(style) }
    }

    fun setAnimationSpeed(speed: Float) {
        viewModelScope.launch { repository.setAnimationSpeed(speed) }
    }

    fun updateTimeouts(
        notificationAutoHideSec: Int? = null,
        systemEventAutoHideSec: Int? = null,
        autoHideMediaWhenIdle: Boolean? = null,
        mediaAutoHideSec: Int? = null
    ) {
        viewModelScope.launch {
            repository.updateTimeouts(
                notificationAutoHideSec = notificationAutoHideSec,
                systemEventAutoHideSec = systemEventAutoHideSec,
                autoHideMediaWhenIdle = autoHideMediaWhenIdle,
                mediaAutoHideSec = mediaAutoHideSec
            )
        }
    }

    fun updateVisibilityGuards(
        hideInFullscreen: Boolean? = null,
        hideInLandscape: Boolean? = null,
        hideOnLockScreen: Boolean? = null,
        hideInGameMode: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateVisibilityGuards(
                hideInFullscreen = hideInFullscreen,
                hideInLandscape = hideInLandscape,
                hideOnLockScreen = hideOnLockScreen,
                hideInGameMode = hideInGameMode
            )
        }
    }

    fun setPeekDurationSec(seconds: Int) {
        viewModelScope.launch { repository.setPeekDurationSec(seconds) }
    }

    fun setPackagePeekEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch { repository.setPackagePeekEnabled(packageName, enabled) }
    }

    fun selectInstalledMessagingForPeek() {
        viewModelScope.launch {
            val installedMessaging = InstalledAppsProvider.filterInstalledMessagingPackages(installedAppsFlow.value)
            if (installedMessaging.isNotEmpty()) {
                val merged = uiState.value.settings.peekNotificationPackages + installedMessaging
                repository.setPeekPackages(merged)
            }
        }
    }

    fun setGameModePackage(packageName: String, enabled: Boolean) {
        viewModelScope.launch { repository.setGameModePackage(packageName, enabled) }
    }

    fun setPackageIgnored(packageName: String, ignored: Boolean) {
        viewModelScope.launch { repository.setPackageIgnored(packageName, ignored) }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetToDefaults()
            ServiceStartupCoordinator.syncBootReceiverComponent(
                context = getApplication(),
                enabled = false
            )
        }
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

    fun triggerSamplePeekNotification() {
        IslandRuntime.manager.postEvent(
            IslandEvent(
                id = "demo-peek-${System.currentTimeMillis()}",
                type = IslandEventType.NOTIFICATION,
                title = "Alex · WhatsApp",
                subtitle = "¿Bajamos a tomar un café en 10 minutos?",
                compactLabel = "WhatsApp",
                badge = IslandBadgeType.NOTIFICATION,
                accentHighlight = true,
                preferPeek = true,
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
                accentHighlight = true,
                isPersistent = true,
                isPlaying = true,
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

    fun triggerSampleCharging() {
        IslandRuntime.manager.postEvent(
            SystemEventMapper.mapChargingEvent(
                snapshot = ChargingSnapshot(
                    connected = true,
                    batteryPercent = 82,
                    isFastCharging = true
                ),
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun triggerSampleStopwatch() {
        IslandRuntime.manager.postEvent(
            IslandEvent(
                id = "demo-stopwatch",
                type = IslandEventType.TIMER,
                title = "Cronómetro",
                subtitle = "En marcha",
                compactLabel = "00:00",
                badge = IslandBadgeType.TIMER,
                accentHighlight = true,
                isPersistent = true,
                chronometerBaseMs = System.currentTimeMillis(),
                chronometerCountDown = false,
                timestampMs = System.currentTimeMillis(),
                actions = listOf(
                    IslandAction(
                        id = "demo-stopwatch-stop",
                        label = "Detener",
                        icon = IslandActionIcon.PAUSE,
                        onClick = { IslandRuntime.manager.removeEvent("demo-stopwatch") }
                    )
                )
            )
        )
    }

    fun setPositionGuideVisible(visible: Boolean) {
        if (visible) {
            val s = uiState.value.settings
            IslandRuntime.manager.postEvent(
                IslandEvent(
                    id = CALIBRATION_GUIDE_ID,
                    type = IslandEventType.TIMER,
                    title = "Guía de posición",
                    subtitle = "X ${s.offsetXdp}dp · Y ${s.offsetYdp}dp · ${s.pillWidthDp}×${s.pillHeightDp}dp",
                    compactLabel = "GUÍA · X${s.offsetXdp} Y${s.offsetYdp}",
                    badge = IslandBadgeType.NOTIFICATION,
                    accentHighlight = true,
                    priority = 120,
                    isPersistent = true,
                    timestampMs = System.currentTimeMillis()
                )
            )
        } else {
            IslandRuntime.manager.removeEvent(CALIBRATION_GUIDE_ID)
        }
    }

    fun clearPreviewIsland() {
        IslandRuntime.manager.clearAll()
    }

    companion object {
        const val CALIBRATION_GUIDE_ID = "calibration-position-guide"
    }
}
