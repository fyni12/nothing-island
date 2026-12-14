package com.fyno.nothing_island.service

import android.app.Notification
import android.content.ComponentName
import android.content.Intent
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
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.service.media.MediaSessionObserver
import com.fyno.nothing_island.service.notification.NotificationActionRecord
import com.fyno.nothing_island.service.notification.NotificationEventMapper
import com.fyno.nothing_island.service.notification.NotificationRecord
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
    private var mediaSessionObserver: MediaSessionObserver? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        val observer = MediaSessionObserver(
            context = applicationContext,
            listenerComponent = ComponentName(this, NothingIslandNotificationListenerService::class.java),
            onMediaUpdated = { event -> IslandRuntime.manager.postEvent(event) },
            onMediaRemoved = { eventId -> IslandRuntime.manager.removeEvent(eventId) }
        )
        mediaSessionObserver = observer
        observer.start()

        syncOngoingCallsAndTimers()
    }

    override fun onListenerDisconnected() {
        mediaSessionObserver?.stop()
        mediaSessionObserver = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        mediaSessionObserver?.stop()
        mediaSessionObserver = null
        appNameCache.clear()
        super.onDestroy()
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
        val extras = notification.extras ?: Bundle.EMPTY
        val sourcePackage = sbn.packageName ?: return null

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

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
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
        if (!usesChronometer || (title.isEmpty() && text.isEmpty())) {
            val remoteInfo = extractRemoteViewsInfo(notification)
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
            }
        }

        if (title.isEmpty()) {
            val ticker = notification.tickerText?.toString()?.trim().orEmpty()
            if (ticker.isNotEmpty()) {
                title = ticker
            }
        }
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val hasMediaStyle = template.contains("MediaStyle", ignoreCase = true) ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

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

    private fun openPackageLauncher(targetPackage: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return
        runCatching { startActivity(launchIntent) }
    }

    private data class RemoteViewsInfo(
        val texts: List<String>,
        val chronometerBaseWallMs: Long?,
        val chronometerCountDown: Boolean
    )

    @Suppress("DEPRECATION")
    private fun extractRemoteViewsInfo(notification: Notification): RemoteViewsInfo? {
        val remoteViews: RemoteViews = notification.contentView ?: notification.bigContentView ?: return null
        return runCatching {
            val parent = FrameLayout(applicationContext)
            val root = remoteViews.apply(applicationContext, parent)
            val texts = mutableListOf<String>()
            var chronoBaseWallMs: Long? = null
            var chronoCountDown = false

            fun traverse(view: View) {
                when (view) {
                    is Chronometer -> {
                        if (chronoBaseWallMs == null) {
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
            if (texts.isEmpty() && chronoBaseWallMs == null) {
                null
            } else {
                RemoteViewsInfo(
                    texts = texts,
                    chronometerBaseWallMs = chronoBaseWallMs,
                    chronometerCountDown = chronoCountDown
                )
            }
        }.getOrNull()
    }
}
