package com.fyno.nothing_island.service

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.service.media.MediaSessionObserver
import com.fyno.nothing_island.service.notification.NotificationActionRecord
import com.fyno.nothing_island.service.notification.NotificationEventMapper
import com.fyno.nothing_island.service.notification.NotificationRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * 100% event-driven NotificationListenerService powering:
 * - Notification previews (filtered by ignored apps & module toggles in IslandStateManager)
 * - Incoming/ongoing call cards and active clock timers/chronometers
 * - Active MediaSessionManager playback observation with inline transport controls
 *
 * Battery guarantees:
 * - Zero polling, zero background network calls, lightweight in-memory app label cache.
 */
class NothingIslandNotificationListenerService : NotificationListenerService() {

    private val appNameCache = ConcurrentHashMap<String, String>()
    private val appIconCache = ConcurrentHashMap<String, Bitmap>()
    private var mediaSessionObserver: MediaSessionObserver? = null
    private var serviceScope: CoroutineScope? = null
    @Volatile
    private var islandEnabled = true

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope

        val settingsRepository = DataStoreIslandSettingsRepository(applicationContext)
        scope.launch {
            settingsRepository.settings.collectLatest { settings ->
                islandEnabled = settings.islandEnabled
                IslandRuntime.manager.updateSettings(settings)
                if (settings.islandEnabled) {
                    startMediaObserverIfNeeded()
                    syncOngoingCallsAndTimers()
                } else {
                    stopMediaObserver()
                }
            }
        }
    }

    override fun onListenerDisconnected() {
        stopMediaObserver()
        serviceScope?.cancel()
        serviceScope = null
        if (islandEnabled) {
            ServiceStartupCoordinator.requestNotificationListenerRebindIfNeeded(
                context = applicationContext,
                islandEnabled = true
            )
        }
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        stopMediaObserver()
        serviceScope?.cancel()
        serviceScope = null
        appNameCache.clear()
        appIconCache.clear()
        super.onDestroy()
    }

    private fun startMediaObserverIfNeeded() {
        if (mediaSessionObserver != null) return
        val observer = MediaSessionObserver(
            context = applicationContext,
            listenerComponent = ComponentName(this, NothingIslandNotificationListenerService::class.java),
            onMediaUpdated = { event -> IslandRuntime.manager.postEvent(event) },
            onMediaRemoved = { eventId -> IslandRuntime.manager.removeEvent(eventId) }
        )
        mediaSessionObserver = observer
        observer.start()
    }

    private fun stopMediaObserver() {
        mediaSessionObserver?.stop()
        mediaSessionObserver = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val record = extractRecord(statusBarNotification) ?: return
        val event = NotificationEventMapper.map(
            record = record,
            selfPackageName = packageName
        ) ?: return
        IslandRuntime.manager.postEvent(event)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        IslandRuntime.manager.removeEvent(
            NotificationEventMapper.eventIdForKey(statusBarNotification.key)
        )
    }

    private fun syncOngoingCallsAndTimers() {
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        active.forEach { sbn ->
            val record = extractRecord(sbn) ?: return@forEach
            val event = NotificationEventMapper.map(
                record = record,
                selfPackageName = packageName
            ) ?: return@forEach
            if (event.type == IslandEventType.CALL || event.type == IslandEventType.TIMER) {
                IslandRuntime.manager.postEvent(event)
            }
        }
    }

    private fun extractRecord(sbn: StatusBarNotification): NotificationRecord? {
        val notification = sbn.notification ?: return null
        val sourcePackage = sbn.packageName ?: return null
        if (sourcePackage == packageName) return null
        if (!IslandRuntime.manager.shouldProcessNotificationPackage(sourcePackage)) return null

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary) return null

        val extras = notification.extras ?: Bundle.EMPTY
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val hasMediaStyle = template.contains("MediaStyle", ignoreCase = true) ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        if (hasMediaStyle) return null

        var title = extras.extractFirstNonBlank(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TITLE_BIG,
            Notification.EXTRA_CONVERSATION_TITLE
        )
        var text = extras.extractFirstNonBlank(
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUMMARY_TEXT
        )
        val subText = extras.extractFirstNonBlank(Notification.EXTRA_SUB_TEXT)

        val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        var usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        var chronometerCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        var chronometerBaseMs = if (usesChronometer && notification.`when` > 0L) {
            notification.`when`
        } else {
            null
        }

        // Google Clock and several OEM clock apps render timers/stopwatches inside custom
        // RemoteViews with an embedded <Chronometer> instead of EXTRA_SHOW_CHRONOMETER/EXTRA_TITLE.
        // Security & battery guard: only inspect RemoteViews for known clock packages so we never
        // inflate arbitrary third-party views in our process.
        val isClockApp = NotificationEventMapper.isClockPackage(sourcePackage)
        if (isClockApp && (!usesChronometer || (title.isEmpty() && text.isEmpty()))) {
            val remoteInfo = extractRemoteViewsInfo(notification, sourcePackage)
            if (remoteInfo != null) {
                if (!usesChronometer && remoteInfo.chronometerBaseWallMs != null) {
                    usesChronometer = true
                    chronometerBaseMs = remoteInfo.chronometerBaseWallMs
                    chronometerCountDown = remoteInfo.chronometerCountDown
                }
                if (title.isEmpty() && remoteInfo.texts.isNotEmpty()) {
                    title = remoteInfo.texts.first()
                }
                if (text.isEmpty() && remoteInfo.texts.size >= 2) {
                    text = remoteInfo.texts[1]
                }
                if (text.isEmpty() && !remoteInfo.chronometerText.isNullOrEmpty() && remoteInfo.chronometerText != title) {
                    text = remoteInfo.chronometerText
                }
            }
        }

        // Google Clock fallback: on Android 14+, countdown timers often expose target finish time
        // in notification.when (in the future) even when EXTRA_SHOW_CHRONOMETER is false.
        val nowMs = System.currentTimeMillis()
        if (!usesChronometer &&
            isClockApp &&
            notification.`when` > nowMs + 1_000L
        ) {
            usesChronometer = true
            chronometerBaseMs = notification.`when`
            chronometerCountDown = true
        }

        if (title.isEmpty()) {
            val ticker = notification.tickerText?.toString()?.trim().orEmpty()
            if (ticker.isNotEmpty()) {
                title = ticker
            }
        }

        val actions = notification.actions.orEmpty().mapNotNull { action ->
            val label = action.title?.toString()?.trim().orEmpty()
            val pendingIntent = action.actionIntent
            if (label.isEmpty() || pendingIntent == null) {
                null
            } else {
                NotificationActionRecord(
                    label = label,
                    onClick = { PendingIntentLauncher.sendSafely(applicationContext, pendingIntent) }
                )
            }
        }

        val contentIntent = notification.contentIntent
        val onOpen: () -> Unit = {
            val opened = contentIntent != null && PendingIntentLauncher.sendSafely(applicationContext, contentIntent)
            if (!opened) {
                openPackageLauncher(sourcePackage)
            }
        }

        val artwork = extractNotificationArtwork(notification, extras, sourcePackage)

        return NotificationRecord(
            key = sbn.key,
            packageName = sourcePackage,
            appName = resolveAppName(sourcePackage),
            title = title,
            text = text,
            subText = subText,
            category = notification.category,
            isGroupSummary = isGroupSummary,
            isOngoing = isOngoing,
            isClearable = sbn.isClearable,
            usesChronometer = usesChronometer,
            chronometerBaseMs = chronometerBaseMs,
            chronometerCountDown = chronometerCountDown,
            hasMediaStyle = hasMediaStyle,
            postTimeMs = sbn.postTime,
            artwork = artwork,
            actions = actions,
            onOpen = onOpen
        )
    }

    private fun Bundle.extractFirstNonBlank(vararg keys: String): String {
        for (key in keys) {
            val value = getCharSequence(key)?.toString()?.trim()
            if (!value.isNullOrEmpty()) return value
        }
        return ""
    }

    private fun resolveAppName(packageName: String): String {
        return appNameCache.computeIfAbsent(packageName) { pkg ->
            runCatching {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)
        }
    }

    /**
     * Extracts the best visual avatar for a notification in priority order:
     * 1. Most recent MessagingStyle sender Person icon (WhatsApp, Telegram, Messages, Instagram…)
     * 2. EXTRA_PEOPLE_LIST Person icon (API 28+)
     * 3. Notification largeIcon (contact avatar / sender photo)
     * 4. Cached app launcher icon fallback
     *
     * Every bitmap is downscaled to [MAX_AVATAR_PX] to keep memory usage tiny.
     */
    private fun extractNotificationArtwork(
        notification: Notification,
        extras: Bundle,
        sourcePackage: String
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            extractMessagingPersonIcon(extras)?.let { icon ->
                loadIconAsBitmap(icon)?.let { return it }
            }
            extractPeopleListIcon(extras)?.let { icon ->
                loadIconAsBitmap(icon)?.let { return it }
            }
        }

        notification.getLargeIcon()?.let { icon ->
            loadIconAsBitmap(icon)?.let { return it }
        }

        extractLegacyLargeIconBitmap(extras)?.let { return it }

        return resolveAppIconBitmap(sourcePackage)
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingPersonIcon(extras: Bundle): Icon? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
        for (i in messages.lastIndex downTo 0) {
            val bundle = messages[i] as? Bundle ?: continue
            val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle.getParcelable("sender_person", Person::class.java)
            } else {
                bundle.getParcelable("sender_person") as? Person
            }
            val icon = person?.icon
            if (icon != null) return icon
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun extractPeopleListIcon(extras: Bundle): Icon? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val people = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST, Person::class.java)
        } else {
            extras.getParcelableArrayList<Person>(Notification.EXTRA_PEOPLE_LIST)
        } ?: return null
        return people.firstNotNullOfOrNull { it?.icon }
    }

    @Suppress("DEPRECATION")
    private fun extractLegacyLargeIconBitmap(extras: Bundle): Bitmap? {
        val raw = extras.get(Notification.EXTRA_LARGE_ICON)
            ?: extras.get(Notification.EXTRA_LARGE_ICON_BIG)
            ?: return null
        return when (raw) {
            is Icon -> loadIconAsBitmap(raw)
            is Bitmap -> downscaleBitmap(raw)
            else -> null
        }
    }

    private fun loadIconAsBitmap(icon: Icon): Bitmap? {
        val drawable = runCatching { icon.loadDrawable(applicationContext) }.getOrNull() ?: return null
        return drawableToBoundedBitmap(drawable)
    }

    private fun resolveAppIconBitmap(targetPackage: String): Bitmap? {
        appIconCache[targetPackage]?.let { cached ->
            if (!cached.isRecycled) return cached
            appIconCache.remove(targetPackage)
        }
        val drawable = runCatching { packageManager.getApplicationIcon(targetPackage) }.getOrNull()
            ?: return null
        val bitmap = drawableToBoundedBitmap(drawable) ?: return null
        if (appIconCache.size >= MAX_APP_ICON_CACHE_SIZE) {
            appIconCache.clear()
        }
        appIconCache[targetPackage] = bitmap
        return bitmap
    }

    private fun drawableToBoundedBitmap(drawable: Drawable): Bitmap? = runCatching {
        if (drawable is BitmapDrawable) {
            val bmp = drawable.bitmap
            if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                return@runCatching downscaleBitmap(bmp)
            }
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: MAX_AVATAR_PX
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: MAX_AVATAR_PX
        val scale = minOf(1f, MAX_AVATAR_PX.toFloat() / maxOf(rawW, rawH).toFloat())
        val targetW = (rawW * scale).toInt().coerceIn(1, MAX_AVATAR_PX)
        val targetH = (rawH * scale).toInt().coerceIn(1, MAX_AVATAR_PX)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetW, targetH)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()

    private fun downscaleBitmap(source: Bitmap): Bitmap? = runCatching {
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return@runCatching null
        val maxDim = maxOf(source.width, source.height)
        if (maxDim <= MAX_AVATAR_PX) {
            return@runCatching source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = MAX_AVATAR_PX.toFloat() / maxDim.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }.getOrNull()

    private companion object {
        const val MAX_AVATAR_PX = 96
        const val MAX_APP_ICON_CACHE_SIZE = 48
    }

    private fun openPackageLauncher(targetPackage: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return
        runCatching { startActivity(launchIntent) }
    }

    private data class RemoteViewsInfo(
        val texts: List<String>,
        val chronometerBaseWallMs: Long?,
        val chronometerCountDown: Boolean,
        val chronometerText: String?
    )

    @Suppress("DEPRECATION")
    private fun extractRemoteViewsInfo(notification: Notification, sourcePackage: String): RemoteViewsInfo? {
        val candidates = listOfNotNull(
            notification.contentView,
            notification.bigContentView,
            notification.headsUpContentView
        )
        if (candidates.isEmpty()) return null

        val inflateContext = runCatching {
            createPackageContext(sourcePackage, 0)
        }.getOrDefault(applicationContext)

        val texts = mutableListOf<String>()
        var chronoBaseWallMs: Long? = null
        var chronoCountDown = false
        var chronoText: String? = null

        for (remoteViews in candidates) {
            runCatching {
                val parent = FrameLayout(inflateContext)
                val root = remoteViews.apply(inflateContext, parent)

                fun traverse(view: View) {
                    when (view) {
                        is Chronometer -> {
                            val rendered = view.text?.toString()?.trim().orEmpty()
                            if (chronoText.isNullOrEmpty() && rendered.isNotEmpty()) {
                                chronoText = rendered
                            }
                            if (chronoBaseWallMs == null && view.base > 0L) {
                                val deltaFromElapsed = view.base - SystemClock.elapsedRealtime()
                                chronoBaseWallMs = System.currentTimeMillis() + deltaFromElapsed
                                chronoCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    view.isCountDown
                                } else {
                                    false
                                }
                            }
                        }
                        is TextView -> {
                            val value = view.text?.toString()?.trim().orEmpty()
                            if (value.isNotEmpty() && value !in texts) {
                                texts.add(value)
                            }
                        }
                    }
                    if (view is ViewGroup) {
                        for (i in 0 until view.childCount) {
                            traverse(view.getChildAt(i))
                        }
                    }
                }

                traverse(root)
            }
            if (chronoBaseWallMs != null && texts.isNotEmpty()) break
        }

        return if (texts.isEmpty() && chronoBaseWallMs == null && chronoText.isNullOrEmpty()) {
            null
        } else {
            RemoteViewsInfo(
                texts = texts,
                chronometerBaseWallMs = chronoBaseWallMs,
                chronometerCountDown = chronoCountDown,
                chronometerText = chronoText
            )
        }
    }
}
