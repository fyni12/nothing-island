package com.fyno.nothing_island.service.system

import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemEventMapperTest {

    @Test
    fun `calculateBatteryPercent handles valid and invalid ranges`() {
        assertEquals(75, SystemEventMapper.calculateBatteryPercent(level = 75, scale = 100))
        assertEquals(100, SystemEventMapper.calculateBatteryPercent(level = 200, scale = 100))
        assertNull(SystemEventMapper.calculateBatteryPercent(level = -1, scale = 100))
        assertNull(SystemEventMapper.calculateBatteryPercent(level = 50, scale = 0))
    }

    @Test
    fun `fast charging connected emits fast badge and highlight`() {
        val event = SystemEventMapper.mapChargingEvent(
            snapshot = ChargingSnapshot(
                connected = true,
                batteryPercent = 64,
                isFastCharging = true
            ),
            timestampMs = 1_000L
        )

        assertEquals(SystemEventMapper.EVENT_ID_CHARGING, event.id)
        assertEquals(IslandEventType.CHARGING, event.type)
        assertEquals(IslandBadgeType.BATTERY_FAST, event.badge)
        assertEquals("Carga rápida", event.title)
        assertEquals("Batería al 64%", event.subtitle)
        assertEquals("64%", event.compactLabel)
        assertTrue(event.accentHighlight)
    }

    @Test
    fun `wireless and disconnected charging map cleanly`() {
        val wireless = SystemEventMapper.mapChargingEvent(
            ChargingSnapshot(connected = true, batteryPercent = 80, isWireless = true)
        )
        assertEquals("Carga inalámbrica", wireless.title)
        assertEquals(IslandBadgeType.BATTERY_CHARGING, wireless.badge)
        assertTrue(wireless.accentHighlight)

        val disconnected = SystemEventMapper.mapChargingEvent(
            ChargingSnapshot(connected = false, batteryPercent = 91)
        )
        assertEquals("Cargador desconectado", disconnected.title)
        assertEquals("Batería al 91%", disconnected.subtitle)
        assertFalse(disconnected.accentHighlight)
    }

    @Test
    fun `bluetooth audio device includes battery percentage when available`() {
        val event = SystemEventMapper.mapAudioDeviceEvent(
            AudioDeviceSnapshot(
                name = "Nothing Ear (2)",
                isConnected = true,
                isBluetooth = true,
                batteryPercent = 85
            )
        )

        assertEquals(IslandEventType.AUDIO_DEVICE, event.type)
        assertEquals(IslandBadgeType.HEADPHONES, event.badge)
        assertEquals("Nothing Ear (2)", event.title)
        assertEquals("Conectado · Batería 85%", event.subtitle)
        assertEquals("85%", event.compactLabel)
        assertTrue(event.accentHighlight)
    }

    @Test
    fun `wired headset fallback name and disconnect state`() {
        val connected = SystemEventMapper.mapAudioDeviceEvent(
            AudioDeviceSnapshot(name = "  ", isConnected = true, isBluetooth = false, batteryPercent = null)
        )
        assertEquals("Auriculares por cable", connected.title)
        assertEquals("AUX", connected.compactLabel)

        val disconnected = SystemEventMapper.mapAudioDeviceEvent(
            AudioDeviceSnapshot(name = "Nothing Ear", isConnected = false, isBluetooth = true, batteryPercent = -1)
        )
        assertEquals("Dispositivo desconectado", disconnected.subtitle)
        assertEquals("OFF", disconnected.compactLabel)
        assertFalse(disconnected.accentHighlight)
    }

    @Test
    fun `ringer modes map to expected badges and highlights`() {
        val normal = SystemEventMapper.mapRingerModeEvent(RingerModeValue.NORMAL)
        assertEquals(IslandBadgeType.SOUND_NORMAL, normal.badge)
        assertFalse(normal.accentHighlight)

        val vibrate = SystemEventMapper.mapRingerModeEvent(RingerModeValue.VIBRATE)
        assertEquals(IslandBadgeType.SOUND_VIBRATE, vibrate.badge)
        assertFalse(vibrate.accentHighlight)

        val silent = SystemEventMapper.mapRingerModeEvent(RingerModeValue.SILENT)
        assertEquals(IslandBadgeType.SOUND_SILENT, silent.badge)
        assertTrue(silent.accentHighlight)
    }
}
