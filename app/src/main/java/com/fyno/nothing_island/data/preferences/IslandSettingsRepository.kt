package com.fyno.nothing_island.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nothing_island_settings"
)

interface IslandSettingsRepository {
    val settings: Flow<IslandSettings>

    suspend fun setIslandEnabled(enabled: Boolean)
    suspend fun setAutoStartOnBoot(enabled: Boolean)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun updateCustomThemeColors(
        backgroundColorArgb: Int? = null,
        accentColorArgb: Int? = null
    )
    suspend fun updateGeometry(
        offsetXdp: Int? = null,
        offsetYdp: Int? = null,
        pillWidthDp: Int? = null,
        pillHeightDp: Int? = null,
        cutoutAlignment: CutoutAlignment? = null
    )
    suspend fun updateAppearance(
        accentColorPreset: AccentColorPreset? = null,
        borderStyle: IslandBorderStyle? = null,
        expandedCornerRadiusDp: Int? = null,
        islandOpacity: Float? = null,
        mediaVisualStyle: MediaVisualStyle? = null,
        showMediaVisualizer: Boolean? = null
    )
    suspend fun updateExpandedLayout(
        expandedTopPaddingDp: Int? = null,
        expandedWidthDp: Int? = null,
        expandedFontScale: Float? = null,
        showExpandedActions: Boolean? = null,
        showExpandedFooterHint: Boolean? = null
    )
    suspend fun updateInteractions(
        collapseOnOutsideTouch: Boolean? = null,
        hapticFeedbackEnabled: Boolean? = null,
        compactLongPressAction: CompactLongPressAction? = null,
        horizontalSwipeAction: HorizontalSwipeAction? = null,
        expandedAutoCollapseSec: Int? = null
    )
    suspend fun updatePrivacyAndCompact(
        hideSensitiveOnLockScreen: Boolean? = null,
        compactRightIndicator: CompactRightIndicator? = null
    )
    suspend fun setAnimationStyle(style: AnimationStyle)
    suspend fun setAnimationSpeed(speed: Float)
    suspend fun updateTimeouts(
        notificationAutoHideSec: Int? = null,
        systemEventAutoHideSec: Int? = null,
        autoHideMediaWhenIdle: Boolean? = null,
        mediaAutoHideSec: Int? = null
    )
    suspend fun updateVisibilityGuards(
        hideInFullscreen: Boolean? = null,
        hideInLandscape: Boolean? = null,
        hideOnLockScreen: Boolean? = null,
        hideInGameMode: Boolean? = null
    )
    suspend fun setPeekDurationSec(seconds: Int)
    suspend fun setPackagePeekEnabled(packageName: String, enabled: Boolean)
    suspend fun setPeekPackages(packages: Set<String>)
    suspend fun setGameModePackage(packageName: String, enabled: Boolean)
    suspend fun updateModules(
        notificationsEnabled: Boolean? = null,
        mediaEnabled: Boolean? = null,
        chargingEnabled: Boolean? = null,
        audioDevicesEnabled: Boolean? = null,
        ringerModeEnabled: Boolean? = null,
        callsEnabled: Boolean? = null,
        timersEnabled: Boolean? = null
    )
    suspend fun setPackageIgnored(packageName: String, ignored: Boolean)
    suspend fun resetToDefaults()
}

class DataStoreIslandSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : IslandSettingsRepository {

    constructor(context: Context) : this(context.applicationContext.islandDataStore)

    override val settings: Flow<IslandSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> mapPreferences(prefs) }

    override suspend fun setIslandEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ISLAND_ENABLED] = enabled }
    }

    override suspend fun setAutoStartOnBoot(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun updateCustomThemeColors(
        backgroundColorArgb: Int?,
        accentColorArgb: Int?
    ) {
        dataStore.edit { prefs ->
            backgroundColorArgb?.let { prefs[Keys.CUSTOM_BACKGROUND_COLOR_ARGB] = it or 0xFF000000.toInt() }
            accentColorArgb?.let { prefs[Keys.CUSTOM_ACCENT_COLOR_ARGB] = it or 0xFF000000.toInt() }
        }
    }

    override suspend fun updateGeometry(
        offsetXdp: Int?,
        offsetYdp: Int?,
        pillWidthDp: Int?,
        pillHeightDp: Int?,
        cutoutAlignment: CutoutAlignment?
    ) {
        dataStore.edit { prefs ->
            offsetXdp?.let { prefs[Keys.OFFSET_X_DP] = it.coerceIn(-120, 120) }
            offsetYdp?.let { prefs[Keys.OFFSET_Y_DP] = it.coerceIn(0, 80) }
            pillWidthDp?.let { prefs[Keys.PILL_WIDTH_DP] = it.coerceIn(88, 260) }
            pillHeightDp?.let { prefs[Keys.PILL_HEIGHT_DP] = it.coerceIn(24, 56) }
            cutoutAlignment?.let { prefs[Keys.CUTOUT_ALIGNMENT] = it.name }
        }
    }

    override suspend fun updateAppearance(
        accentColorPreset: AccentColorPreset?,
        borderStyle: IslandBorderStyle?,
        expandedCornerRadiusDp: Int?,
        islandOpacity: Float?,
        mediaVisualStyle: MediaVisualStyle?,
        showMediaVisualizer: Boolean?
    ) {
        dataStore.edit { prefs ->
            accentColorPreset?.let { prefs[Keys.ACCENT_COLOR_PRESET] = it.name }
            borderStyle?.let { prefs[Keys.BORDER_STYLE] = it.name }
            expandedCornerRadiusDp?.let { prefs[Keys.EXPANDED_CORNER_RADIUS_DP] = it.coerceIn(14, 36) }
            islandOpacity?.let { prefs[Keys.ISLAND_OPACITY] = it.coerceIn(0.60f, 1.0f) }
            mediaVisualStyle?.let { prefs[Keys.MEDIA_VISUAL_STYLE] = it.name }
            showMediaVisualizer?.let { prefs[Keys.SHOW_MEDIA_VISUALIZER] = it }
        }
    }

    override suspend fun updateExpandedLayout(
        expandedTopPaddingDp: Int?,
        expandedWidthDp: Int?,
        expandedFontScale: Float?,
        showExpandedActions: Boolean?,
        showExpandedFooterHint: Boolean?
    ) {
        dataStore.edit { prefs ->
            expandedTopPaddingDp?.let { prefs[Keys.EXPANDED_TOP_PADDING_DP] = it.coerceIn(12, 56) }
            expandedWidthDp?.let { prefs[Keys.EXPANDED_WIDTH_DP] = it.coerceIn(260, 360) }
            expandedFontScale?.let { prefs[Keys.EXPANDED_FONT_SCALE] = it.coerceIn(0.85f, 1.25f) }
            showExpandedActions?.let { prefs[Keys.SHOW_EXPANDED_ACTIONS] = it }
            showExpandedFooterHint?.let { prefs[Keys.SHOW_EXPANDED_FOOTER_HINT] = it }
        }
    }

    override suspend fun updateInteractions(
        collapseOnOutsideTouch: Boolean?,
        hapticFeedbackEnabled: Boolean?,
        compactLongPressAction: CompactLongPressAction?,
        horizontalSwipeAction: HorizontalSwipeAction?,
        expandedAutoCollapseSec: Int?
    ) {
        dataStore.edit { prefs ->
            collapseOnOutsideTouch?.let { prefs[Keys.COLLAPSE_ON_OUTSIDE_TOUCH] = it }
            hapticFeedbackEnabled?.let { prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = it }
            compactLongPressAction?.let { prefs[Keys.COMPACT_LONG_PRESS_ACTION] = it.name }
            horizontalSwipeAction?.let { prefs[Keys.HORIZONTAL_SWIPE_ACTION] = it.name }
            expandedAutoCollapseSec?.let { prefs[Keys.EXPANDED_AUTO_COLLAPSE_SEC] = it.coerceIn(0, 20) }
        }
    }

    override suspend fun updatePrivacyAndCompact(
        hideSensitiveOnLockScreen: Boolean?,
        compactRightIndicator: CompactRightIndicator?
    ) {
        dataStore.edit { prefs ->
            hideSensitiveOnLockScreen?.let { prefs[Keys.HIDE_SENSITIVE_ON_LOCK_SCREEN] = it }
            compactRightIndicator?.let { prefs[Keys.COMPACT_RIGHT_INDICATOR] = it.name }
        }
    }

    override suspend fun setAnimationStyle(style: AnimationStyle) {
        dataStore.edit { it[Keys.ANIMATION_STYLE] = style.name }
    }

    override suspend fun setAnimationSpeed(speed: Float) {
        dataStore.edit { it[Keys.ANIMATION_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    override suspend fun updateTimeouts(
        notificationAutoHideSec: Int?,
        systemEventAutoHideSec: Int?,
        autoHideMediaWhenIdle: Boolean?,
        mediaAutoHideSec: Int?
    ) {
        dataStore.edit { prefs ->
            notificationAutoHideSec?.let { prefs[Keys.NOTIFICATION_AUTO_HIDE_SEC] = it.coerceIn(2, 30) }
            systemEventAutoHideSec?.let { prefs[Keys.SYSTEM_EVENT_AUTO_HIDE_SEC] = it.coerceIn(1, 15) }
            autoHideMediaWhenIdle?.let { prefs[Keys.AUTO_HIDE_MEDIA_WHEN_IDLE] = it }
            mediaAutoHideSec?.let { prefs[Keys.MEDIA_AUTO_HIDE_SEC] = it.coerceIn(5, 60) }
        }
    }

    override suspend fun updateVisibilityGuards(
        hideInFullscreen: Boolean?,
        hideInLandscape: Boolean?,
        hideOnLockScreen: Boolean?,
        hideInGameMode: Boolean?
    ) {
        dataStore.edit { prefs ->
            hideInFullscreen?.let { prefs[Keys.HIDE_IN_FULLSCREEN] = it }
            hideInLandscape?.let { prefs[Keys.HIDE_IN_LANDSCAPE] = it }
            hideOnLockScreen?.let { prefs[Keys.HIDE_ON_LOCK_SCREEN] = it }
            hideInGameMode?.let { prefs[Keys.HIDE_IN_GAME_MODE] = it }
        }
    }

    override suspend fun setPeekDurationSec(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.PEEK_DURATION_SEC] = seconds.coerceIn(1, 8)
        }
    }

    override suspend fun setPackagePeekEnabled(packageName: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.PEEK_NOTIFICATION_PACKAGES].orEmpty()
            prefs[Keys.PEEK_NOTIFICATION_PACKAGES] = if (enabled) {
                current + packageName
            } else {
                current - packageName
            }
        }
    }

    override suspend fun setPeekPackages(packages: Set<String>) {
        dataStore.edit { prefs ->
            prefs[Keys.PEEK_NOTIFICATION_PACKAGES] = packages
        }
    }

    override suspend fun setGameModePackage(packageName: String, enabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.GAME_MODE_PACKAGES].orEmpty()
            prefs[Keys.GAME_MODE_PACKAGES] = if (enabled) {
                current + packageName
            } else {
                current - packageName
            }
        }
    }

    override suspend fun updateModules(
        notificationsEnabled: Boolean?,
        mediaEnabled: Boolean?,
        chargingEnabled: Boolean?,
        audioDevicesEnabled: Boolean?,
        ringerModeEnabled: Boolean?,
        callsEnabled: Boolean?,
        timersEnabled: Boolean?
    ) {
        dataStore.edit { prefs ->
            notificationsEnabled?.let { prefs[Keys.NOTIFICATIONS_ENABLED] = it }
            mediaEnabled?.let { prefs[Keys.MEDIA_ENABLED] = it }
            chargingEnabled?.let { prefs[Keys.CHARGING_ENABLED] = it }
            audioDevicesEnabled?.let { prefs[Keys.AUDIO_DEVICES_ENABLED] = it }
            ringerModeEnabled?.let { prefs[Keys.RINGER_MODE_ENABLED] = it }
            callsEnabled?.let { prefs[Keys.CALLS_ENABLED] = it }
            timersEnabled?.let { prefs[Keys.TIMERS_ENABLED] = it }
        }
    }

    override suspend fun setPackageIgnored(packageName: String, ignored: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_PACKAGES].orEmpty()
            prefs[Keys.IGNORED_PACKAGES] = if (ignored) {
                current + packageName
            } else {
                current - packageName
            }
        }
    }

    override suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
    }

    private fun mapPreferences(prefs: Preferences): IslandSettings {
        val defaults = IslandSettings()
        return IslandSettings(
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: defaults.islandEnabled,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: defaults.autoStartOnBoot,
            themeMode = prefs[Keys.THEME_MODE]?.let { parseEnum(it, defaults.themeMode) } ?: defaults.themeMode,
            customBackgroundColorArgb = prefs[Keys.CUSTOM_BACKGROUND_COLOR_ARGB]
                ?: defaults.customBackgroundColorArgb,
            customAccentColorArgb = prefs[Keys.CUSTOM_ACCENT_COLOR_ARGB]
                ?: defaults.customAccentColorArgb,
            offsetXdp = prefs[Keys.OFFSET_X_DP] ?: defaults.offsetXdp,
            offsetYdp = prefs[Keys.OFFSET_Y_DP] ?: defaults.offsetYdp,
            pillWidthDp = prefs[Keys.PILL_WIDTH_DP] ?: defaults.pillWidthDp,
            pillHeightDp = prefs[Keys.PILL_HEIGHT_DP] ?: defaults.pillHeightDp,
            cutoutAlignment = prefs[Keys.CUTOUT_ALIGNMENT]?.let { parseEnum(it, defaults.cutoutAlignment) }
                ?: defaults.cutoutAlignment,
            accentColorPreset = prefs[Keys.ACCENT_COLOR_PRESET]?.let { parseEnum(it, defaults.accentColorPreset) }
                ?: defaults.accentColorPreset,
            borderStyle = prefs[Keys.BORDER_STYLE]?.let { parseEnum(it, defaults.borderStyle) }
                ?: defaults.borderStyle,
            expandedCornerRadiusDp = prefs[Keys.EXPANDED_CORNER_RADIUS_DP] ?: defaults.expandedCornerRadiusDp,
            islandOpacity = prefs[Keys.ISLAND_OPACITY] ?: defaults.islandOpacity,
            mediaVisualStyle = prefs[Keys.MEDIA_VISUAL_STYLE]?.let { parseEnum(it, defaults.mediaVisualStyle) }
                ?: defaults.mediaVisualStyle,
            showMediaVisualizer = prefs[Keys.SHOW_MEDIA_VISUALIZER] ?: defaults.showMediaVisualizer,
            expandedTopPaddingDp = prefs[Keys.EXPANDED_TOP_PADDING_DP] ?: defaults.expandedTopPaddingDp,
            expandedWidthDp = prefs[Keys.EXPANDED_WIDTH_DP] ?: defaults.expandedWidthDp,
            expandedFontScale = prefs[Keys.EXPANDED_FONT_SCALE] ?: defaults.expandedFontScale,
            showExpandedActions = prefs[Keys.SHOW_EXPANDED_ACTIONS] ?: defaults.showExpandedActions,
            showExpandedFooterHint = prefs[Keys.SHOW_EXPANDED_FOOTER_HINT] ?: defaults.showExpandedFooterHint,
            collapseOnOutsideTouch = prefs[Keys.COLLAPSE_ON_OUTSIDE_TOUCH] ?: defaults.collapseOnOutsideTouch,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: defaults.hapticFeedbackEnabled,
            compactLongPressAction = prefs[Keys.COMPACT_LONG_PRESS_ACTION]?.let {
                parseEnum(it, defaults.compactLongPressAction)
            } ?: defaults.compactLongPressAction,
            horizontalSwipeAction = prefs[Keys.HORIZONTAL_SWIPE_ACTION]?.let {
                parseEnum(it, defaults.horizontalSwipeAction)
            } ?: defaults.horizontalSwipeAction,
            expandedAutoCollapseSec = prefs[Keys.EXPANDED_AUTO_COLLAPSE_SEC] ?: defaults.expandedAutoCollapseSec,
            hideSensitiveOnLockScreen = prefs[Keys.HIDE_SENSITIVE_ON_LOCK_SCREEN]
                ?: defaults.hideSensitiveOnLockScreen,
            compactRightIndicator = prefs[Keys.COMPACT_RIGHT_INDICATOR]?.let {
                parseEnum(it, defaults.compactRightIndicator)
            } ?: defaults.compactRightIndicator,
            animationStyle = prefs[Keys.ANIMATION_STYLE]?.let { parseEnum(it, defaults.animationStyle) }
                ?: defaults.animationStyle,
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: defaults.animationSpeed,
            notificationAutoHideSec = prefs[Keys.NOTIFICATION_AUTO_HIDE_SEC] ?: defaults.notificationAutoHideSec,
            systemEventAutoHideSec = prefs[Keys.SYSTEM_EVENT_AUTO_HIDE_SEC] ?: defaults.systemEventAutoHideSec,
            autoHideMediaWhenIdle = prefs[Keys.AUTO_HIDE_MEDIA_WHEN_IDLE] ?: defaults.autoHideMediaWhenIdle,
            mediaAutoHideSec = prefs[Keys.MEDIA_AUTO_HIDE_SEC] ?: defaults.mediaAutoHideSec,
            hideInFullscreen = prefs[Keys.HIDE_IN_FULLSCREEN] ?: defaults.hideInFullscreen,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: defaults.hideInLandscape,
            hideOnLockScreen = prefs[Keys.HIDE_ON_LOCK_SCREEN] ?: defaults.hideOnLockScreen,
            hideInGameMode = prefs[Keys.HIDE_IN_GAME_MODE] ?: defaults.hideInGameMode,
            peekDurationSec = prefs[Keys.PEEK_DURATION_SEC] ?: defaults.peekDurationSec,
            peekNotificationPackages = prefs[Keys.PEEK_NOTIFICATION_PACKAGES] ?: defaults.peekNotificationPackages,
            gameModePackages = prefs[Keys.GAME_MODE_PACKAGES] ?: defaults.gameModePackages,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: defaults.notificationsEnabled,
            mediaEnabled = prefs[Keys.MEDIA_ENABLED] ?: defaults.mediaEnabled,
            chargingEnabled = prefs[Keys.CHARGING_ENABLED] ?: defaults.chargingEnabled,
            audioDevicesEnabled = prefs[Keys.AUDIO_DEVICES_ENABLED] ?: defaults.audioDevicesEnabled,
            ringerModeEnabled = prefs[Keys.RINGER_MODE_ENABLED] ?: defaults.ringerModeEnabled,
            callsEnabled = prefs[Keys.CALLS_ENABLED] ?: defaults.callsEnabled,
            timersEnabled = prefs[Keys.TIMERS_ENABLED] ?: defaults.timersEnabled,
            ignoredPackages = prefs[Keys.IGNORED_PACKAGES] ?: defaults.ignoredPackages
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String, fallback: T): T =
        runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)

    private object Keys {
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CUSTOM_BACKGROUND_COLOR_ARGB = intPreferencesKey("custom_background_color_argb")
        val CUSTOM_ACCENT_COLOR_ARGB = intPreferencesKey("custom_accent_color_argb")
        val OFFSET_X_DP = intPreferencesKey("offset_x_dp")
        val OFFSET_Y_DP = intPreferencesKey("offset_y_dp")
        val PILL_WIDTH_DP = intPreferencesKey("pill_width_dp")
        val PILL_HEIGHT_DP = intPreferencesKey("pill_height_dp")
        val CUTOUT_ALIGNMENT = stringPreferencesKey("cutout_alignment")
        val ACCENT_COLOR_PRESET = stringPreferencesKey("accent_color_preset")
        val BORDER_STYLE = stringPreferencesKey("border_style")
        val EXPANDED_CORNER_RADIUS_DP = intPreferencesKey("expanded_corner_radius_dp")
        val ISLAND_OPACITY = floatPreferencesKey("island_opacity")
        val MEDIA_VISUAL_STYLE = stringPreferencesKey("media_visual_style")
        val SHOW_MEDIA_VISUALIZER = booleanPreferencesKey("show_media_visualizer")
        val EXPANDED_TOP_PADDING_DP = intPreferencesKey("expanded_top_padding_dp")
        val EXPANDED_WIDTH_DP = intPreferencesKey("expanded_width_dp")
        val EXPANDED_FONT_SCALE = floatPreferencesKey("expanded_font_scale")
        val SHOW_EXPANDED_ACTIONS = booleanPreferencesKey("show_expanded_actions")
        val SHOW_EXPANDED_FOOTER_HINT = booleanPreferencesKey("show_expanded_footer_hint")
        val COLLAPSE_ON_OUTSIDE_TOUCH = booleanPreferencesKey("collapse_on_outside_touch")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val COMPACT_LONG_PRESS_ACTION = stringPreferencesKey("compact_long_press_action")
        val HORIZONTAL_SWIPE_ACTION = stringPreferencesKey("horizontal_swipe_action")
        val EXPANDED_AUTO_COLLAPSE_SEC = intPreferencesKey("expanded_auto_collapse_sec")
        val HIDE_SENSITIVE_ON_LOCK_SCREEN = booleanPreferencesKey("hide_sensitive_on_lock_screen")
        val COMPACT_RIGHT_INDICATOR = stringPreferencesKey("compact_right_indicator")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val NOTIFICATION_AUTO_HIDE_SEC = intPreferencesKey("notification_auto_hide_sec")
        val SYSTEM_EVENT_AUTO_HIDE_SEC = intPreferencesKey("system_event_auto_hide_sec")
        val AUTO_HIDE_MEDIA_WHEN_IDLE = booleanPreferencesKey("auto_hide_media_when_idle")
        val MEDIA_AUTO_HIDE_SEC = intPreferencesKey("media_auto_hide_sec")
        val HIDE_IN_FULLSCREEN = booleanPreferencesKey("hide_in_fullscreen")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val HIDE_ON_LOCK_SCREEN = booleanPreferencesKey("hide_on_lock_screen")
        val HIDE_IN_GAME_MODE = booleanPreferencesKey("hide_in_game_mode")
        val PEEK_DURATION_SEC = intPreferencesKey("peek_duration_sec")
        val PEEK_NOTIFICATION_PACKAGES = stringSetPreferencesKey("peek_notification_packages")
        val GAME_MODE_PACKAGES = stringSetPreferencesKey("game_mode_packages")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MEDIA_ENABLED = booleanPreferencesKey("media_enabled")
        val CHARGING_ENABLED = booleanPreferencesKey("charging_enabled")
        val AUDIO_DEVICES_ENABLED = booleanPreferencesKey("audio_devices_enabled")
        val RINGER_MODE_ENABLED = booleanPreferencesKey("ringer_mode_enabled")
        val CALLS_ENABLED = booleanPreferencesKey("calls_enabled")
        val TIMERS_ENABLED = booleanPreferencesKey("timers_enabled")
        val IGNORED_PACKAGES = stringSetPreferencesKey("ignored_packages")
    }
}
