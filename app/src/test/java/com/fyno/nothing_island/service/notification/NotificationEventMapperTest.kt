package com.fyno.nothing_island.service.notification

import com.fyno.nothing_island.island.ChronometerFormatter
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationEventMapperTest {

    private val selfPackage = "com.fyno.nothing_island"

    @Test
    fun ignoresSelfPackageAndIgnoredPackages() {
        val selfRecord = NotificationRecord(
            key = "0|self|1",
            packageName = selfPackage,
            appName = "Nothing Island",
            title = "Test",
            text = "Body"
        )
        assertNull(NotificationEventMapper.map(selfRecord, selfPackage))

        val ignoredRecord = NotificationRecord(
            key = "0|spam|1",
            packageName = "com.example.spam",
            appName = "Spam",
            title = "Promo",
            text = "Offer"
        )
        assertNull(
            NotificationEventMapper.map(
                record = ignoredRecord,
                selfPackageName = selfPackage,
                ignoredPackages = setOf("com.example.spam")
            )
        )
    }

    @Test
    fun ignoresGroupSummaryMediaStyleAndEmptyNotifications() {
        val groupSummary = NotificationRecord(
            key = "0|chat|summary",
            packageName = "com.example.chat",
            appName = "Chat",
            title = "3 mensajes",
            text = "Resumen",
            isGroupSummary = true
        )
        assertNull(NotificationEventMapper.map(groupSummary, selfPackage))

        val mediaStyle = NotificationRecord(
            key = "0|music|1",
            packageName = "com.example.music",
            appName = "Music",
            title = "Song",
            text = "Artist",
            hasMediaStyle = true
        )
        assertNull(NotificationEventMapper.map(mediaStyle, selfPackage))

        val empty = NotificationRecord(
            key = "0|empty|1",
            packageName = "com.example.empty",
            appName = "Empty",
            title = "   ",
            text = ""
        )
        assertNull(NotificationEventMapper.map(empty, selfPackage))
    }

    @Test
    fun ignoresNonClearableOngoingSystemNoise() {
        val ongoingSystem = NotificationRecord(
            key = "0|android|usb",
            packageName = "android",
            appName = "Sistema Android",
            title = "Cargando este dispositivo por USB",
            text = "Toca para ver más opciones",
            isOngoing = true,
            isClearable = false
        )
        assertNull(NotificationEventMapper.map(ongoingSystem, selfPackage))
    }

    @Test
    fun mapsStandardNotificationWithPreviewAndCompactLabel() {
        val record = NotificationRecord(
            key = "0|chat|42",
            packageName = "com.example.chat",
            appName = "WhatsApp",
            title = "Elena",
            text = "¿Nos vemos a las 8?",
            postTimeMs = 1234L
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals("notif:0|chat|42", event!!.id)
        assertEquals(IslandEventType.NOTIFICATION, event.type)
        assertEquals(IslandBadgeType.NOTIFICATION, event.badge)
        assertEquals("Elena", event.title)
        assertEquals("¿Nos vemos a las 8?", event.subtitle)
        assertEquals("WhatsApp", event.compactLabel)
        assertFalse(event.isPersistent)
        assertEquals("com.example.chat", event.sourcePackage)
    }

    @Test
    fun mapsIncomingAndOngoingCallWithHighPriorityAndCallActions() {
        val record = NotificationRecord(
            key = "0|dialer|7",
            packageName = "com.google.android.dialer",
            appName = "Teléfono",
            title = "Carlos",
            text = "Llamada entrante",
            category = NotificationEventMapper.CATEGORY_CALL,
            isOngoing = true,
            isClearable = false,
            actions = listOf(
                NotificationActionRecord("Responder") {},
                NotificationActionRecord("Rechazar") {}
            )
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals(IslandEventType.CALL, event!!.type)
        assertEquals(IslandBadgeType.CALL, event.badge)
        assertTrue(event.isPersistent)
        assertTrue(event.accentHighlight)
        assertEquals(100, event.priority)
        assertEquals(2, event.actions.size)
        assertEquals(IslandActionIcon.ANSWER, event.actions[0].icon)
        assertEquals(IslandActionIcon.HANG_UP, event.actions[1].icon)
    }

    @Test
    fun mapsChronometerAndClockNotificationsAsPersistentTimer() {
        val record = NotificationRecord(
            key = "0|clock|9",
            packageName = "com.google.android.deskclock",
            appName = "Reloj",
            title = "Temporizador",
            text = "04:32",
            isOngoing = true,
            isClearable = false,
            usesChronometer = true,
            actions = listOf(
                NotificationActionRecord("Pausar") {},
                NotificationActionRecord("Detener") {}
            )
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals(IslandEventType.TIMER, event!!.type)
        assertEquals(IslandBadgeType.TIMER, event.badge)
        assertTrue(event.isPersistent)
        assertEquals("04:32", event.compactLabel)
        assertEquals(IslandActionIcon.PAUSE, event.actions[0].icon)
        assertEquals(IslandActionIcon.PAUSE, event.actions[1].icon)
    }

    @Test
    fun mapsStopwatchWithLiveChronometerBaseAndEmptyText() {
        val record = NotificationRecord(
            key = "0|clock|10",
            packageName = "com.nothing.clock",
            appName = "Reloj",
            title = "Cronómetro",
            text = "",
            isOngoing = true,
            isClearable = false,
            usesChronometer = true,
            chronometerBaseMs = 100_000L,
            chronometerCountDown = false
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals(IslandEventType.TIMER, event!!.type)
        assertEquals(100_000L, event.chronometerBaseMs)
        assertEquals(false, event.chronometerCountDown)
        assertTrue(event.accentHighlight)
        assertTrue(event.isPersistent)
    }

    @Test
    fun mapsGoogleClockCustomRemoteViewsNotificationWithEmptyExtras() {
        val record = NotificationRecord(
            key = "0|clock|11",
            packageName = "com.google.android.deskclock",
            appName = "Reloj",
            title = "",
            text = "",
            isOngoing = true,
            isClearable = false,
            usesChronometer = false,
            actions = listOf(NotificationActionRecord("Pausar") {})
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals(IslandEventType.TIMER, event!!.type)
        assertEquals("Reloj", event.title)
        assertTrue(event.isPersistent)
    }

    @Test
    fun pausesLiveChronometerTickWhenResumeActionPresent() {
        val record = NotificationRecord(
            key = "0|clock|12",
            packageName = "com.google.android.deskclock",
            appName = "Reloj",
            title = "Cronómetro",
            text = "00:18",
            isOngoing = true,
            isClearable = false,
            usesChronometer = true,
            chronometerBaseMs = 100_000L,
            actions = listOf(NotificationActionRecord("Reanudar") {})
        )

        val event = NotificationEventMapper.map(record, selfPackage)

        assertNotNull(event)
        assertEquals(IslandEventType.TIMER, event!!.type)
        assertEquals(null, event.chronometerBaseMs)
        assertEquals("00:18", event.compactLabel)
    }

    @Test
    fun preservesNotificationAndCallArtworkAvatar() {
        val fakeAvatar = Any()
        val messageRecord = NotificationRecord(
            key = "0|wa|99",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Laura",
            text = "Ya estoy llegando",
            artwork = fakeAvatar
        )
        val mappedMessage = NotificationEventMapper.map(messageRecord, selfPackage)
        assertNotNull(mappedMessage)
        assertEquals(fakeAvatar, mappedMessage!!.artwork)

        val callRecord = NotificationRecord(
            key = "0|dialer|100",
            packageName = "com.google.android.dialer",
            appName = "Teléfono",
            title = "Laura",
            text = "Llamada entrante",
            category = NotificationEventMapper.CATEGORY_CALL,
            isOngoing = true,
            isClearable = false,
            artwork = fakeAvatar
        )
        val mappedCall = NotificationEventMapper.map(callRecord, selfPackage)
        assertNotNull(mappedCall)
        assertEquals(fakeAvatar, mappedCall!!.artwork)
    }

    @Test
    fun chronometerFormatterFormatsStopwatchAndCountdown() {
        assertEquals("00:45", ChronometerFormatter.format(nowMs = 145_000L, baseMs = 100_000L, countDown = false))
        assertEquals("1:02:05", ChronometerFormatter.format(nowMs = 3_725_000L, baseMs = 0L, countDown = false))
        assertEquals("01:30", ChronometerFormatter.format(nowMs = 10_000L, baseMs = 100_000L, countDown = true))
        assertEquals("00:00", ChronometerFormatter.format(nowMs = 200_000L, baseMs = 100_000L, countDown = true))
    }
}
