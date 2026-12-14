package com.fyno.nothing_island.island

import com.fyno.nothing_island.data.model.IslandSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IslandStateManagerTest {

    @Test
    fun transientNotificationShowsCompactThenAutoHidesToHidden() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(IslandSettings(notificationAutoHideSec = 4))

        val notification = IslandEvent(
            id = "notif-1",
            type = IslandEventType.NOTIFICATION,
            title = "WhatsApp",
            subtitle = "Nuevo mensaje",
            timestampMs = 100L
        )

        manager.postEvent(notification)
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertTrue(manager.state.value.isVisible)
        assertEquals("notif-1", manager.state.value.currentEvent?.id)

        advanceTimeBy(3_999L)
        runCurrent()
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)

        advanceTimeBy(1L)
        runCurrent()
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)
        assertFalse(manager.state.value.isVisible)
        assertNull(manager.state.value.currentEvent)
    }

    @Test
    fun persistentMediaStaysVisibleByDefaultAndFallsBackAfterNotificationExpires() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                notificationAutoHideSec = 3,
                autoHideMediaWhenIdle = false
            )
        )

        val media = IslandEvent(
            id = "media",
            type = IslandEventType.MEDIA,
            title = "Midnight City",
            subtitle = "M83",
            badge = IslandBadgeType.MUSIC,
            isPersistent = true,
            timestampMs = 100L
        )
        manager.postEvent(media)

        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertEquals("media", manager.state.value.currentEvent?.id)

        // Higher-priority notification takes over temporarily
        val notification = IslandEvent(
            id = "notif-2",
            type = IslandEventType.NOTIFICATION,
            title = "Telegram",
            subtitle = "Hola",
            timestampMs = 200L
        )
        manager.postEvent(notification)
        assertEquals("notif-2", manager.state.value.currentEvent?.id)

        // After notification expires, island returns to persistent media pill
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertEquals("media", manager.state.value.currentEvent?.id)
    }

    @Test
    fun mediaAutoHidesWhenOptionEnabled() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                autoHideMediaWhenIdle = true,
                mediaAutoHideSec = 5
            )
        )

        manager.postEvent(
            IslandEvent(
                id = "media",
                type = IslandEventType.MEDIA,
                title = "Track",
                isPersistent = true,
                timestampMs = 100L
            )
        )
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)
    }

    @Test
    fun ignoredPackageAndDisabledModuleAreFilteredOut() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                chargingEnabled = false,
                ignoredPackages = setOf("com.spam.app")
            )
        )

        manager.postEvent(
            IslandEvent(
                id = "spam",
                type = IslandEventType.NOTIFICATION,
                title = "Spam",
                sourcePackage = "com.spam.app"
            )
        )
        manager.postEvent(
            IslandEvent(
                id = "charging",
                type = IslandEventType.CHARGING,
                title = "Cargando"
            )
        )

        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)
        assertTrue(manager.state.value.activeEvents.isEmpty())
    }

    @Test
    fun toggleExpandAndCycleBetweenMultipleEvents() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(IslandSettings(autoHideMediaWhenIdle = false))

        manager.postEvent(
            IslandEvent(
                id = "media",
                type = IslandEventType.MEDIA,
                title = "Song",
                isPersistent = true,
                timestampMs = 100L
            )
        )
        manager.postEvent(
            IslandEvent(
                id = "timer",
                type = IslandEventType.TIMER,
                title = "Temporizador",
                compactLabel = "04:59",
                isPersistent = true,
                timestampMs = 200L
            )
        )

        assertEquals("timer", manager.state.value.currentEvent?.id)
        assertTrue(manager.state.value.hasMultipleEvents)

        manager.toggleExpand()
        assertEquals(IslandDisplayMode.EXPANDED, manager.state.value.displayMode)

        manager.cycleNext()
        assertEquals("media", manager.state.value.currentEvent?.id)

        manager.cyclePrevious()
        assertEquals("timer", manager.state.value.currentEvent?.id)

        manager.collapse()
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
    }

    @Test
    fun suppressionHidesOverlayAndRestoresPersistentEventOnResume() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                hideInLandscape = true,
                autoHideMediaWhenIdle = false
            )
        )

        manager.postEvent(
            IslandEvent(
                id = "media",
                type = IslandEventType.MEDIA,
                title = "Song",
                isPersistent = true
            )
        )
        assertTrue(manager.state.value.isVisible)

        manager.updateSuppression { it.copy(inLandscape = true) }
        assertFalse(manager.state.value.isVisible)
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)

        manager.updateSuppression { it.copy(inLandscape = false) }
        assertTrue(manager.state.value.isVisible)
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
    }

    @Test
    fun dismissCurrentRemovesTransientAndHidesPersistent() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(IslandSettings(autoHideMediaWhenIdle = false))

        manager.postEvent(
            IslandEvent(
                id = "notif-1",
                type = IslandEventType.NOTIFICATION,
                title = "Ping"
            )
        )
        manager.dismissCurrent()
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)
        assertTrue(manager.state.value.activeEvents.isEmpty())

        manager.postEvent(
            IslandEvent(
                id = "media",
                type = IslandEventType.MEDIA,
                title = "Song",
                isPersistent = true
            )
        )
        manager.dismissCurrent()
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)
        // Session stays registered so removing/updating works cleanly
        assertEquals(1, manager.state.value.activeEvents.size)
    }

    @Test
    fun shouldProcessNotificationPackagePreFiltersDisabledAndIgnoredApps() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                islandEnabled = true,
                ignoredPackages = setOf("com.spam.app")
            )
        )

        assertTrue(manager.shouldProcessNotificationPackage("com.whatsapp"))
        assertFalse(manager.shouldProcessNotificationPackage("com.spam.app"))

        manager.updateSettings(IslandSettings(islandEnabled = false))
        assertFalse(manager.shouldProcessNotificationPackage("com.whatsapp"))

        manager.updateSettings(
            IslandSettings(
                islandEnabled = true,
                notificationsEnabled = false,
                callsEnabled = false,
                timersEnabled = false
            )
        )
        assertFalse(manager.shouldProcessNotificationPackage("com.whatsapp"))
    }

    @Test
    fun peekNotificationInterruptsPersistentEventsAndReturnsAfterDuration() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                peekDurationSec = 2,
                peekNotificationPackages = setOf("com.whatsapp"),
                autoHideMediaWhenIdle = false
            )
        )

        manager.postEvent(
            IslandEvent(
                id = "media",
                type = IslandEventType.MEDIA,
                title = "Midnight City",
                isPersistent = true,
                timestampMs = 100L
            )
        )
        manager.postEvent(
            IslandEvent(
                id = "timer",
                type = IslandEventType.TIMER,
                title = "Temporizador",
                isPersistent = true,
                timestampMs = 150L
            )
        )

        // Peek notification arrives while media & timer are active
        manager.postEvent(
            IslandEvent(
                id = "wa-1",
                type = IslandEventType.NOTIFICATION,
                title = "Alex",
                subtitle = "¿Bajamos a tomar un café?",
                sourcePackage = "com.whatsapp",
                timestampMs = 200L
            )
        )
        assertEquals(IslandDisplayMode.PEEK, manager.state.value.displayMode)
        assertEquals("wa-1", manager.state.value.currentEvent?.id)

        // Background timer update during Peek must NOT steal focus or reset Peek mode
        advanceTimeBy(1_000L)
        runCurrent()
        manager.postEvent(
            IslandEvent(
                id = "timer",
                type = IslandEventType.TIMER,
                title = "Temporizador",
                compactLabel = "04:58",
                isPersistent = true,
                timestampMs = 250L
            )
        )
        assertEquals(IslandDisplayMode.PEEK, manager.state.value.displayMode)
        assertEquals("wa-1", manager.state.value.currentEvent?.id)

        // Remaining 1s expires: notification is discarded and persistent event returns in COMPACT
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertEquals("timer", manager.state.value.currentEvent?.id)
        assertFalse(manager.state.value.activeEvents.any { it.id == "wa-1" })
    }

    @Test
    fun peekNotificationDoesNotInterruptActiveCall() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                peekDurationSec = 2,
                peekNotificationPackages = setOf("com.whatsapp")
            )
        )

        manager.postEvent(
            IslandEvent(
                id = "call-1",
                type = IslandEventType.CALL,
                title = "Mamá",
                isPersistent = true,
                timestampMs = 100L
            )
        )
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertEquals("call-1", manager.state.value.currentEvent?.id)

        manager.postEvent(
            IslandEvent(
                id = "wa-1",
                type = IslandEventType.NOTIFICATION,
                title = "Grupo",
                sourcePackage = "com.whatsapp",
                timestampMs = 200L
            )
        )
        assertEquals(IslandDisplayMode.COMPACT, manager.state.value.displayMode)
        assertEquals("call-1", manager.state.value.currentEvent?.id)
    }

    @Test
    fun routinePersistentUpdateDoesNotStealFocusFromRegularNotification() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(IslandSettings(notificationAutoHideSec = 5))

        manager.postEvent(
            IslandEvent(
                id = "timer",
                type = IslandEventType.TIMER,
                title = "Temporizador",
                isPersistent = true,
                timestampMs = 100L
            )
        )
        manager.postEvent(
            IslandEvent(
                id = "notif-1",
                type = IslandEventType.NOTIFICATION,
                title = "Telegram",
                sourcePackage = "org.telegram.messenger",
                timestampMs = 200L
            )
        )
        assertEquals("notif-1", manager.state.value.currentEvent?.id)

        // Timer ticks while notification is visible -> notification must stay focused
        manager.postEvent(
            IslandEvent(
                id = "timer",
                type = IslandEventType.TIMER,
                title = "Temporizador",
                compactLabel = "00:59",
                isPersistent = true,
                timestampMs = 250L
            )
        )
        assertEquals("notif-1", manager.state.value.currentEvent?.id)
    }

    @Test
    fun gameModeSuppressesIslandIncludingPeekNotifications() = runTest {
        val manager = IslandStateManager(this)
        manager.updateSettings(
            IslandSettings(
                hideInGameMode = true,
                peekNotificationPackages = setOf("com.whatsapp"),
                autoHideMediaWhenIdle = false
            )
        )

        manager.updateSuppression { it.copy(inGameMode = true) }
        manager.postEvent(
            IslandEvent(
                id = "wa-game",
                type = IslandEventType.NOTIFICATION,
                title = "Alex",
                sourcePackage = "com.whatsapp",
                timestampMs = 100L
            )
        )
        assertFalse(manager.state.value.isVisible)
        assertEquals(IslandDisplayMode.HIDDEN, manager.state.value.displayMode)

        // Disabling hideInGameMode allows the island to show
        manager.updateSettings(
            IslandSettings(
                hideInGameMode = false,
                peekNotificationPackages = setOf("com.whatsapp")
            )
        )
        manager.postEvent(
            IslandEvent(
                id = "wa-game-2",
                type = IslandEventType.NOTIFICATION,
                title = "Alex",
                sourcePackage = "com.whatsapp",
                timestampMs = 200L
            )
        )
        assertTrue(manager.state.value.isVisible)
        assertEquals(IslandDisplayMode.PEEK, manager.state.value.displayMode)
    }
}
