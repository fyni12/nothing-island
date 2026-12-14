package com.fyno.nothing_island.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.system.PermissionStatusChecker
import com.fyno.nothing_island.ui.components.CustomThemeColorPickerCard
import com.fyno.nothing_island.ui.components.DotMatrixDivider
import com.fyno.nothing_island.ui.components.IslandPreviewPill
import com.fyno.nothing_island.ui.components.NothingCard
import com.fyno.nothing_island.ui.components.NothingSectionHeader
import com.fyno.nothing_island.ui.components.NothingStatusBadge
import com.fyno.nothing_island.ui.theme.LiquidGlassBackdrop
import com.fyno.nothing_island.ui.theme.LocalIsLiquidGlass
import com.fyno.nothing_island.ui.theme.NothingAmberWarn
import com.fyno.nothing_island.ui.theme.NothingGreenOk
import com.fyno.nothing_island.ui.theme.NothingRed

private enum class ConfiguratorTab(val label: String) {
    HOME("INICIO"),
    DESIGN("DISEÑO"),
    ENGINE("MOTOR"),
    APPS("APPS")
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTab by rememberSaveable { mutableStateOf(ConfiguratorTab.HOME) }
    var selectedAppsSubTab by rememberSaveable { mutableStateOf(AppsFilterSubTab.PEEK) }

    val currentTab by rememberUpdatedState(selectedTab)
    val currentCanShowGuide by rememberUpdatedState(
        uiState.permissions.accessibilityEnabled && uiState.settings.islandEnabled
    )

    LaunchedEffect(selectedTab, uiState.permissions.accessibilityEnabled, uiState.settings.islandEnabled) {
        if (selectedTab == ConfiguratorTab.APPS) {
            viewModel.loadInstalledAppsIfNeeded()
        }
        val shouldShowGuide = selectedTab == ConfiguratorTab.DESIGN &&
            uiState.permissions.accessibilityEnabled &&
            uiState.settings.islandEnabled
        viewModel.setPositionGuideVisible(shouldShowGuide)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.setPositionGuideVisible(false) }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissions()
                    if (currentTab == ConfiguratorTab.DESIGN && currentCanShowGuide) {
                        viewModel.setPositionGuideVisible(true)
                    }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    viewModel.setPositionGuideVisible(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setPositionGuideVisible(false)
        }
    }

    val isLiquidGlass = LocalIsLiquidGlass.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isLiquidGlass) {
                        Modifier.background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1D2638),
                                    Color(0xFF0E1420),
                                    LiquidGlassBackdrop
                                ),
                                center = Offset(220f, 180f),
                                radius = 1200f
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeaderSection(
                    themeMode = uiState.settings.themeMode,
                    onThemeSelected = viewModel::setThemeMode
                )
            }

            if (uiState.settings.themeMode == AppThemeMode.CUSTOM &&
                (selectedTab == ConfiguratorTab.HOME || selectedTab == ConfiguratorTab.DESIGN)
            ) {
                item {
                    CustomThemeColorPickerCard(
                        backgroundColorArgb = uiState.settings.customBackgroundColorArgb,
                        accentColorArgb = uiState.settings.customAccentColorArgb,
                        onBackgroundColorChange = { bg ->
                            viewModel.updateCustomThemeColors(backgroundColorArgb = bg)
                        },
                        onAccentColorChange = { accent ->
                            viewModel.updateCustomThemeColors(accentColorArgb = accent)
                        }
                    )
                }
            }

            item {
                ConfiguratorTabBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }

            when (selectedTab) {
                ConfiguratorTab.HOME -> {
                    item {
                        IslandStatusHeroCard(
                            enabled = uiState.settings.islandEnabled,
                            accessibilityReady = uiState.permissions.accessibilityEnabled,
                            corePermissionsReady = uiState.permissions.corePermissionsReady,
                            activeOverlayTitle = uiState.activeOverlayTitle,
                            pillWidthDp = uiState.settings.pillWidthDp,
                            pillHeightDp = uiState.settings.pillHeightDp,
                            onToggleEnabled = viewModel::setIslandEnabled,
                            onTestNotification = viewModel::triggerSampleNotification,
                            onTestMedia = viewModel::triggerSampleMedia,
                            onTestStopwatch = viewModel::triggerSampleStopwatch,
                            onClearPreview = viewModel::clearPreviewIsland
                        )
                    }

                    item {
                        PermissionsCard(
                            accessibilityEnabled = uiState.permissions.accessibilityEnabled,
                            notificationListenerEnabled = uiState.permissions.notificationListenerEnabled,
                            bluetoothGranted = uiState.permissions.bluetoothConnectGranted,
                            batteryOptimizationIgnored = uiState.permissions.batteryOptimizationIgnored,
                            onOpenAccessibility = {
                                context.startActivity(PermissionStatusChecker.accessibilitySettingsIntent())
                            },
                            onOpenNotificationAccess = {
                                context.startActivity(PermissionStatusChecker.notificationListenerSettingsIntent())
                            },
                            onRequestBluetooth = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                }
                            },
                            onRequestBatteryUnrestricted = {
                                context.startActivity(PermissionStatusChecker.batteryOptimizationIntent(context))
                            }
                        )
                    }

                    item {
                        ModulesQuickCard(
                            notifications = uiState.settings.notificationsEnabled,
                            media = uiState.settings.mediaEnabled,
                            charging = uiState.settings.chargingEnabled,
                            audioDevices = uiState.settings.audioDevicesEnabled,
                            ringerMode = uiState.settings.ringerModeEnabled,
                            calls = uiState.settings.callsEnabled,
                            timers = uiState.settings.timersEnabled,
                            onToggle = viewModel::toggleModule
                        )
                    }

                    item {
                        ArchitecturePillarsFooter()
                    }
                }

                ConfiguratorTab.DESIGN -> {
                    geometryConfiguratorItems(
                        settings = uiState.settings,
                        accessibilityReady = uiState.permissions.accessibilityEnabled,
                        positionGuideActive = uiState.positionGuideActive,
                        onTogglePositionGuide = viewModel::setPositionGuideVisible,
                        onUpdateGeometry = viewModel::updateGeometry,
                        onUpdateAppearance = viewModel::updateAppearance,
                        onUpdateExpandedLayout = viewModel::updateExpandedLayout,
                        onUpdateCompactIndicator = { viewModel.updatePrivacyAndCompact(compactRightIndicator = it) },
                        onResetGeometry = viewModel::resetGeometry
                    )
                }

                ConfiguratorTab.ENGINE -> {
                    behaviorConfiguratorItems(
                        settings = uiState.settings,
                        onAnimationStyleSelected = viewModel::setAnimationStyle,
                        onAnimationSpeedChanged = viewModel::setAnimationSpeed,
                        onUpdateInteractions = viewModel::updateInteractions,
                        onUpdateTimeouts = viewModel::updateTimeouts,
                        onUpdateVisibilityGuards = viewModel::updateVisibilityGuards,
                        onPeekDurationChanged = viewModel::setPeekDurationSec,
                        onHideSensitiveOnLockScreenChanged = {
                            viewModel.updatePrivacyAndCompact(hideSensitiveOnLockScreen = it)
                        },
                        onAutoStartOnBootChanged = viewModel::setAutoStartOnBoot,
                        onResetAll = viewModel::resetToDefaults
                    )
                }

                ConfiguratorTab.APPS -> {
                    appsConfiguratorItems(
                        subTab = selectedAppsSubTab,
                        onSelectSubTab = { selectedAppsSubTab = it },
                        apps = uiState.installedApps,
                        settings = uiState.settings,
                        loading = uiState.appsLoading,
                        searchQuery = uiState.appSearchQuery,
                        onSearchQueryChange = viewModel::setAppSearchQuery,
                        onPeekDurationChanged = viewModel::setPeekDurationSec,
                        onTogglePackagePeek = viewModel::setPackagePeekEnabled,
                        onSelectMessagingForPeek = viewModel::selectInstalledMessagingForPeek,
                        onTestPeek = viewModel::triggerSamplePeekNotification,
                        onOpenAppNotificationSettings = { pkg ->
                            runCatching {
                                context.startActivity(
                                    PermissionStatusChecker.appNotificationSettingsIntent(context, pkg)
                                )
                            }
                        },
                        onToggleGameModePackage = viewModel::setGameModePackage,
                        onTogglePackageIgnored = viewModel::setPackageIgnored
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun HeaderSection(
    themeMode: AppThemeMode,
    onThemeSelected: (AppThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NOTHING ISLAND",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "100% OFFLINE · EVENT-DRIVEN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            NothingStatusBadge(
                label = "V1.0",
                dotColor = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppThemeMode.entries.forEach { mode ->
                val selected = mode == themeMode
                val label = when (mode) {
                    AppThemeMode.DARK -> "OSCURO"
                    AppThemeMode.LIGHT -> "CLARO"
                    AppThemeMode.LIQUID_GLASS -> "CRISTAL"
                    AppThemeMode.SYSTEM -> "AUTO"
                    AppThemeMode.CUSTOM -> "COLOR"
                }
                if (selected) {
                    Button(
                        onClick = { onThemeSelected(mode) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onThemeSelected(mode) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfiguratorTabBar(
    selectedTab: ConfiguratorTab,
    onSelectTab: (ConfiguratorTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ConfiguratorTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            if (selected) {
                Button(
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(text = tab.label, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                OutlinedButton(
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandStatusHeroCard(
    enabled: Boolean,
    accessibilityReady: Boolean,
    corePermissionsReady: Boolean,
    activeOverlayTitle: String?,
    pillWidthDp: Int,
    pillHeightDp: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onTestMedia: () -> Unit,
    onTestStopwatch: () -> Unit,
    onClearPreview: () -> Unit
) {
    NothingCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NothingSectionHeader(title = "Estado de la Isla", accentDot = true)
                Text(
                    text = when {
                        !enabled -> "Desactivada manualmente"
                        activeOverlayTitle != null -> "Activa · $activeOverlayTitle"
                        corePermissionsReady -> "Lista · Desmontada en reposo"
                        accessibilityReady -> "Overlay listo · Falta acceso a notificaciones"
                        else -> "Faltan permisos del sistema"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = NothingRed
                )
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        DotMatrixDivider()
        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IslandPreviewPill(
                enabled = enabled,
                widthDp = pillWidthDp,
                heightDp = pillHeightDp
            )
            Text(
                text = "Se oculta y desmonta automáticamente sin actividad para consumo 0%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (enabled && accessibilityReady) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestNotification,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "AVISO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onTestMedia,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "MÚSICA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onTestStopwatch,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "CRONO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (activeOverlayTitle != null) {
                    OutlinedButton(
                        onClick = onClearPreview,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NothingRed),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "OCULTAR ISLA",
                            style = MaterialTheme.typography.labelSmall,
                            color = NothingRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    accessibilityEnabled: Boolean,
    notificationListenerEnabled: Boolean,
    bluetoothGranted: Boolean,
    batteryOptimizationIgnored: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestBatteryUnrestricted: () -> Unit
) {
    NothingCard {
        NothingSectionHeader(title = "Permisos del Sistema", accentDot = true)
        Spacer(modifier = Modifier.height(12.dp))

        PermissionRow(
            title = "Servicio de Accesibilidad",
            description = "Dibuja la isla sobre la cámara/barra de estado sin notificación fija.",
            granted = accessibilityEnabled,
            required = true,
            actionLabel = "Activar",
            onAction = onOpenAccessibility
        )

        Spacer(modifier = Modifier.height(12.dp))
        DotMatrixDivider()
        Spacer(modifier = Modifier.height(12.dp))

        PermissionRow(
            title = "Acceso a Notificaciones",
            description = "Lee previews, música activa, llamadas y temporizadores localmente.",
            granted = notificationListenerEnabled,
            required = true,
            actionLabel = "Activar",
            onAction = onOpenNotificationAccess
        )

        Spacer(modifier = Modifier.height(12.dp))
        DotMatrixDivider()
        Spacer(modifier = Modifier.height(12.dp))

        PermissionRow(
            title = "Ejecución sin restricciones",
            description = "Mantiene la isla siempre activa y evita que el sistema la cierre tras reiniciar.",
            granted = batteryOptimizationIgnored,
            required = false,
            actionLabel = "Permitir",
            onAction = onRequestBatteryUnrestricted
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Spacer(modifier = Modifier.height(12.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            PermissionRow(
                title = "Dispositivos Bluetooth",
                description = "Opcional: muestra nombre y batería de auriculares conectados.",
                granted = bluetoothGranted,
                required = false,
                actionLabel = "Permitir",
                onAction = onRequestBluetooth
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    required: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                NothingStatusBadge(
                    label = when {
                        granted -> "OK"
                        required -> "REQ"
                        else -> "OPT"
                    },
                    dotColor = when {
                        granted -> NothingGreenOk
                        required -> NothingRed
                        else -> NothingAmberWarn
                    }
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!granted) {
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(
                onClick = onAction,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ModulesQuickCard(
    notifications: Boolean,
    media: Boolean,
    charging: Boolean,
    audioDevices: Boolean,
    ringerMode: Boolean,
    calls: Boolean,
    timers: Boolean,
    onToggle: (
        notifications: Boolean?,
        media: Boolean?,
        charging: Boolean?,
        audioDevices: Boolean?,
        ringerMode: Boolean?,
        calls: Boolean?,
        timers: Boolean?
    ) -> Unit
) {
    NothingCard {
        NothingSectionHeader(title = "Módulos Activos", accentDot = true)
        Spacer(modifier = Modifier.height(10.dp))

        ModuleToggleRow(
            icon = Icons.Outlined.NotificationsActive,
            title = "Notificaciones",
            checked = notifications,
            onCheckedChange = { onToggle(it, null, null, null, null, null, null) }
        )
        ModuleToggleRow(
            icon = Icons.Outlined.MusicNote,
            title = "Reproductor Multimedia",
            checked = media,
            onCheckedChange = { onToggle(null, it, null, null, null, null, null) }
        )
        ModuleToggleRow(
            icon = Icons.Outlined.BatteryChargingFull,
            title = "Carga de Batería",
            checked = charging,
            onCheckedChange = { onToggle(null, null, it, null, null, null, null) }
        )
        ModuleToggleRow(
            icon = Icons.Outlined.BluetoothAudio,
            title = "Auriculares BT y Cable",
            checked = audioDevices,
            onCheckedChange = { onToggle(null, null, null, it, null, null, null) }
        )
        ModuleToggleRow(
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            title = "Modo de Sonido",
            checked = ringerMode,
            onCheckedChange = { onToggle(null, null, null, null, it, null, null) }
        )
        ModuleToggleRow(
            icon = Icons.Outlined.Call,
            title = "Llamadas",
            checked = calls,
            onCheckedChange = { onToggle(null, null, null, null, null, it, null) }
        )
        ModuleToggleRow(
            icon = Icons.Outlined.Timer,
            title = "Temporizadores y Cronómetros",
            checked = timers,
            onCheckedChange = { onToggle(null, null, null, null, null, null, it) }
        )
    }
}

@Composable
private fun ModuleToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (checked) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = NothingRed
            )
        )
    }
}

@Composable
private fun ArchitecturePillarsFooter() {
    NothingCard {
        NothingSectionHeader(title = "Privacidad y Eficiencia")
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "• Sin permiso INTERNET: ningún dato sale del teléfono.\n" +
                "• Sin polling ni servicio permanente: solo reacciona a eventos del sistema.\n" +
                "• Overlay desmontado completamente en inactividad.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
