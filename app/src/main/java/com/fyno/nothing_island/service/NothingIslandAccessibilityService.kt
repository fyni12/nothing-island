package com.fyno.nothing_island.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.overlay.IslandWindowController
import com.fyno.nothing_island.service.system.SystemEventsMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Event-driven AccessibilityService hosting the Nothing Island overlay.
 *
 * Uses [android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] to render over the
 * status bar and camera cutout without requiring a persistent foreground notification.
 * Never reads screen text content (`canRetrieveWindowContent = false`).
 */
class NothingIslandAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private var windowController: IslandWindowController? = null
    private var systemEventsMonitor: SystemEventsMonitor? = null
    private var gameModeDetector: GameModeDetector? = null
    private var screenReceiverRegistered = false
    private var isScreenOff = false
    private var islandEnabled = true
    private var hideInFullscreen = true
    private var hideInGameMode = true
    private var gameModePackages: Set<String> = emptySet()
    private var lastForegroundPackage: String? = null
    private var lastIslandEnabled: Boolean? = null

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOff = true
                    IslandRuntime.manager.updateSuppression {
                        it.copy(screenOff = true, onLockScreen = isKeyguardLocked())
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenOff = false
                    IslandRuntime.manager.updateSuppression {
                        it.copy(screenOff = false, onLockScreen = isKeyguardLocked())
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    isScreenOff = false
                    IslandRuntime.manager.updateSuppression {
                        it.copy(screenOff = false, onLockScreen = false)
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope

        val controller = IslandWindowController(
            context = this,
            stateManager = IslandRuntime.manager
        )
        windowController = controller

        registerScreenReceiver()
        syncInitialVisibilityGuards()

        val monitor = SystemEventsMonitor(
            context = applicationContext,
            stateManager = IslandRuntime.manager
        )
        systemEventsMonitor = monitor
        gameModeDetector = GameModeDetector(applicationContext)
        lastIslandEnabled = null

        val settingsRepository = DataStoreIslandSettingsRepository(applicationContext)
        scope.launch {
            settingsRepository.settings.collectLatest { settings ->
                val enabledChanged = lastIslandEnabled != settings.islandEnabled
                lastIslandEnabled = settings.islandEnabled
                islandEnabled = settings.islandEnabled
                hideInFullscreen = settings.hideInFullscreen
                hideInGameMode = settings.hideInGameMode
                gameModePackages = settings.gameModePackages
                IslandRuntime.manager.updateSettings(settings)
                controller.updateSettings(settings)

                if (settings.islandEnabled) {
                    monitor.start()
                    val inGame = if (hideInGameMode) {
                        gameModeDetector?.isGamePackage(lastForegroundPackage, gameModePackages) == true
                    } else {
                        false
                    }
                    IslandRuntime.manager.updateSuppression { it.copy(inGameMode = inGame) }
                    if (enabledChanged) {
                        syncInitialVisibilityGuards()
                        ServiceStartupCoordinator.requestNotificationListenerRebindIfNeeded(
                            context = applicationContext,
                            islandEnabled = true
                        )
                    }
                } else {
                    monitor.stop()
                    controller.detach()
                }
            }
        }

        scope.launch {
            IslandRuntime.manager.state.collectLatest { state ->
                controller.onStateChanged(state)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!islandEnabled || isScreenOff) return

        val eventPkg = event.packageName?.toString()
        if (!GameModePolicy.shouldIgnoreWindowPackage(eventPkg, packageName)) {
            lastForegroundPackage = eventPkg
        }

        val inGame = if (hideInGameMode) {
            gameModeDetector?.isGamePackage(lastForegroundPackage, gameModePackages) == true
        } else {
            false
        }
        val fullscreen = if (hideInFullscreen) detectFullscreenFromSystemWindows() else false
        IslandRuntime.manager.updateSuppression {
            it.copy(
                inFullscreen = fullscreen,
                inGameMode = inGame,
                onLockScreen = isKeyguardLocked()
            )
        }
    }

    override fun onInterrupt() {
        windowController?.detach()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val inLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        IslandRuntime.manager.updateSuppression { it.copy(inLandscape = inLandscape) }
    }

    override fun onDestroy() {
        systemEventsMonitor?.stop()
        systemEventsMonitor = null
        gameModeDetector?.clearCache()
        gameModeDetector = null
        unregisterScreenReceiver()
        windowController?.detach()
        windowController = null
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    private fun syncInitialVisibilityGuards() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val screenOff = powerManager?.isInteractive == false
        isScreenOff = screenOff
        val inLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        IslandRuntime.manager.updateSuppression {
            it.copy(
                screenOff = screenOff,
                inLandscape = inLandscape,
                onLockScreen = isKeyguardLocked(),
                inFullscreen = detectFullscreenFromSystemWindows()
            )
        }
    }

    private fun isKeyguardLocked(): Boolean {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguardManager?.isKeyguardLocked == true
    }

    /**
     * Lightweight fullscreen heuristic using system window bounds only (zero content scraping).
     * When the status bar window is hidden (immersive video/game), no top system bar window exists.
     */
    private fun detectFullscreenFromSystemWindows(): Boolean {
        val currentWindows = runCatching { windows }.getOrNull().orEmpty()
        if (currentWindows.isEmpty()) return false

        val hasApplicationWindow = currentWindows.any {
            it.type == AccessibilityWindowInfo.TYPE_APPLICATION
        }
        if (!hasApplicationWindow) return false

        val bounds = Rect()
        val hasTopSystemBar = currentWindows.any { window ->
            if (window.type != AccessibilityWindowInfo.TYPE_SYSTEM) return@any false
            window.getBoundsInScreen(bounds)
            bounds.top == 0 && bounds.height() in 1..250
        }
        return !hasTopSystemBar
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenStateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenStateReceiver, filter)
        }
        screenReceiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenStateReceiver) }
        screenReceiverRegistered = false
    }
}
