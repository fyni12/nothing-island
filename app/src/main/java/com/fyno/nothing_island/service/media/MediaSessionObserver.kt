package com.fyno.nothing_island.service.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.service.PendingIntentLauncher
import java.util.concurrent.ConcurrentHashMap

/**
 * 100% event-driven media session observer backed by [MediaSessionManager].
 *
 * Battery guarantees:
 * - Zero polling: reacts solely to active session list changes and MediaController callbacks.
 * - Immediately removes the media island event when playback stops or the session is destroyed,
 *   allowing the overlay window to unmount completely.
 */
class MediaSessionObserver(
    private val context: Context,
    private val listenerComponent: ComponentName,
    private val onMediaUpdated: (IslandEvent) -> Unit,
    private val onMediaRemoved: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mediaSessionManager: MediaSessionManager? =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager

    private val registeredCallbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private val appNameCache = ConcurrentHashMap<String, String>()
    private var isStarted = false
    private var lastSignature: String? = null

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            syncControllers(controllers.orEmpty())
        }

    fun start() {
        if (isStarted) return
        val manager = mediaSessionManager ?: return
        try {
            manager.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
                mainHandler
            )
            isStarted = true
            syncControllers(manager.getActiveSessions(listenerComponent).orEmpty())
        } catch (_: SecurityException) {
            isStarted = false
        }
    }

    fun stop() {
        if (isStarted) {
            runCatching {
                mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            }
            isStarted = false
        }
        clearControllerCallbacks()
        appNameCache.clear()
        if (lastSignature != null) {
            lastSignature = null
            onMediaRemoved(MEDIA_EVENT_ID)
        }
    }

    private fun syncControllers(controllers: List<MediaController>) {
        clearControllerCallbacks()

        controllers.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    publishBestSession(controllers)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    publishBestSession(controllers)
                }

                override fun onSessionDestroyed() {
                    registeredCallbacks.remove(controller)?.let { cb ->
                        runCatching { controller.unregisterCallback(cb) }
                    }
                    publishBestSession(registeredCallbacks.keys.toList())
                }
            }
            controller.registerCallback(callback, mainHandler)
            registeredCallbacks[controller] = callback
        }

        publishBestSession(controllers)
    }

    private fun publishBestSession(controllers: List<MediaController>) {
        val selected = selectPrimaryController(controllers)
        if (selected == null) {
            if (lastSignature != null) {
                lastSignature = null
                onMediaRemoved(MEDIA_EVENT_ID)
            }
            return
        }

        // Compute lightweight signature BEFORE scaling album art or running pixel analysis so
        // frequent playback progress/buffer ticks do zero bitmap work.
        val state = selected.playbackState?.state
        val isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        val sourcePackage = selected.packageName
        val appName = resolveAppName(sourcePackage)
        val title = extractTitle(selected).orEmpty().ifBlank { appName }
        val artist = extractArtist(selected).orEmpty().ifBlank { appName }
        val rawArtwork = extractRawAlbumArt(selected)
        val artworkKey = rawArtwork?.let { "${it.width}x${it.height}:${it.generationId}" } ?: "none"

        val signature = "$sourcePackage|$title|$artist|$isPlaying|$artworkKey"
        if (signature == lastSignature) return
        lastSignature = signature

        val event = buildMediaEvent(
            controller = selected,
            isPlaying = isPlaying,
            title = title,
            artist = artist,
            rawArtwork = rawArtwork
        )
        onMediaUpdated(event)
    }

    private fun selectPrimaryController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null

        val playing = controllers.firstOrNull { controller ->
            val state = controller.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        }
        if (playing != null) return playing

        return controllers.firstOrNull { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PAUSED &&
                !extractTitle(controller).isNullOrBlank()
        }
    }

    private fun buildMediaEvent(
        controller: MediaController,
        isPlaying: Boolean,
        title: String,
        artist: String,
        rawArtwork: Bitmap?
    ): IslandEvent {
        val artwork = scaleAlbumArt(rawArtwork)

        val actions = listOf(
            IslandAction(
                id = "media_prev",
                label = "Anterior",
                icon = IslandActionIcon.PREVIOUS,
                onClick = { runCatching { controller.transportControls.skipToPrevious() } }
            ),
            IslandAction(
                id = "media_play_pause",
                label = if (isPlaying) "Pausar" else "Reproducir",
                icon = if (isPlaying) IslandActionIcon.PAUSE else IslandActionIcon.PLAY,
                onClick = {
                    runCatching {
                        if (isPlaying) {
                            controller.transportControls.pause()
                        } else {
                            controller.transportControls.play()
                        }
                    }
                }
            ),
            IslandAction(
                id = "media_next",
                label = "Siguiente",
                icon = IslandActionIcon.NEXT,
                onClick = { runCatching { controller.transportControls.skipToNext() } }
            )
        )

        return IslandEvent(
            id = MEDIA_EVENT_ID,
            type = IslandEventType.MEDIA,
            title = title,
            subtitle = artist,
            compactLabel = title.take(MAX_COMPACT_CHARS),
            badge = IslandBadgeType.MUSIC,
            accentHighlight = isPlaying,
            isPersistent = true,
            isPlaying = isPlaying,
            artwork = artwork,
            accentColorArgb = artwork?.let(::extractAccentColor),
            sourcePackage = controller.packageName,
            timestampMs = System.currentTimeMillis(),
            actions = actions,
            onOpen = { openMediaApp(controller) }
        )
    }

    private fun extractTitle(controller: MediaController): String? {
        val metadata = controller.metadata ?: return null
        return metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() }
    }

    private fun extractArtist(controller: MediaController): String? {
        val metadata = controller.metadata ?: return null
        return metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?.takeIf { it.isNotBlank() }
    }

    private fun extractRawAlbumArt(controller: MediaController): Bitmap? {
        val metadata = controller.metadata ?: return null
        val raw = runCatching {
            metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        }.getOrNull() ?: return null
        return if (raw.width > 0 && raw.height > 0) raw else null
    }

    private fun scaleAlbumArt(raw: Bitmap?): Bitmap? {
        if (raw == null) return null
        if (raw.width <= ARTWORK_SIZE_PX && raw.height <= ARTWORK_SIZE_PX) return raw
        return runCatching {
            Bitmap.createScaledBitmap(raw, ARTWORK_SIZE_PX, ARTWORK_SIZE_PX, true)
        }.getOrNull() ?: raw
    }

    /**
     * Fast, zero-dependency vibrant accent color sampler on the 96x96 artwork bitmap.
     * Picks the highest-saturation readable color so DYNAMIC_ARTWORK looks crisp on OLED black.
     */
    private fun extractAccentColor(bitmap: Bitmap): Int? {
        return runCatching {
            val step = 6
            val hsv = FloatArray(3)
            var bestColor: Int? = null
            var bestScore = 0f
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    val pixel = bitmap.getPixel(x, y)
                    if (AndroidColor.alpha(pixel) >= 200) {
                        AndroidColor.colorToHSV(pixel, hsv)
                        val sat = hsv[1]
                        val value = hsv[2]
                        if (value in 0.35f..0.98f && sat >= 0.25f) {
                            val score = sat * 0.7f + value * 0.3f
                            if (score > bestScore) {
                                bestScore = score
                                // Boost brightness slightly so it pops cleanly on OLED black.
                                hsv[2] = value.coerceAtLeast(0.75f)
                                bestColor = AndroidColor.HSVToColor(hsv)
                            }
                        }
                    }
                    x += step
                }
                y += step
            }
            bestColor
        }.getOrNull()
    }

    private fun resolveAppName(packageName: String): String {
        return appNameCache.computeIfAbsent(packageName) { pkg ->
            runCatching {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)
        }
    }

    private fun openMediaApp(controller: MediaController) {
        val pendingIntent = controller.sessionActivity
        if (pendingIntent != null && PendingIntentLauncher.sendSafely(context, pendingIntent)) {
            return
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(controller.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
        }
    }

    private fun clearControllerCallbacks() {
        registeredCallbacks.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
        registeredCallbacks.clear()
    }

    companion object {
        const val MEDIA_EVENT_ID = "media"
        private const val MAX_COMPACT_CHARS = 18
        private const val ARTWORK_SIZE_PX = 96
    }
}
