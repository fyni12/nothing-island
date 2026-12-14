package com.fyno.nothing_island.service.system

import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType

data class ChargingSnapshot(
    val connected: Boolean,
    val batteryPercent: Int? = null,
    val isFastCharging: Boolean = false,
    val isWireless: Boolean = false
)

data class AudioDeviceSnapshot(
    val name: String,
    val isConnected: Boolean,
    val isBluetooth: Boolean,
    val batteryPercent: Int? = null
)

enum class RingerModeValue {
    NORMAL,
    VIBRATE,
    SILENT
}

/**
 * Pure Kotlin mapper that transforms system hardware/OS snapshots into [IslandEvent] instances.
 * Keeping this decoupled from Android framework classes enables deterministic JVM unit testing.
 */
object SystemEventMapper {

    const val EVENT_ID_CHARGING = "system-charging"
    const val EVENT_ID_AUDIO_DEVICE = "system-audio-device"
    const val EVENT_ID_RINGER_MODE = "system-ringer-mode"

    fun calculateBatteryPercent(level: Int, scale: Int): Int? {
        if (level < 0 || scale <= 0) return null
        return ((level * 100f) / scale).toInt().coerceIn(0, 100)
    }

    fun mapChargingEvent(
        snapshot: ChargingSnapshot,
        timestampMs: Long = 0L
    ): IslandEvent {
        val percent = snapshot.batteryPercent?.coerceIn(0, 100)
        val percentText = percent?.let { "$it%" }

        val title = when {
            !snapshot.connected -> "Cargador desconectado"
            snapshot.isWireless -> "Carga inalámbrica"
            snapshot.isFastCharging -> "Carga rápida"
            else -> "Cargando"
        }

        val subtitle = when {
            !snapshot.connected && percentText != null -> "Batería al $percentText"
            !snapshot.connected -> "Alimentación desconectada"
            percentText != null -> "Batería al $percentText"
            else -> "Alimentación conectada"
        }

        val compactLabel = when {
            percentText != null -> percentText
            snapshot.connected && snapshot.isFastCharging -> "FAST"
            snapshot.connected -> "CHG"
            else -> "OFF"
        }

        val badge = if (snapshot.connected && snapshot.isFastCharging) {
            IslandBadgeType.BATTERY_FAST
        } else {
            IslandBadgeType.BATTERY_CHARGING
        }

        return IslandEvent(
            id = EVENT_ID_CHARGING,
            type = IslandEventType.CHARGING,
            title = title,
            subtitle = subtitle,
            compactLabel = compactLabel,
            badge = badge,
            accentHighlight = snapshot.connected,
            timestampMs = timestampMs
        )
    }

    fun mapAudioDeviceEvent(
        snapshot: AudioDeviceSnapshot,
        timestampMs: Long = 0L
    ): IslandEvent {
        val cleanName = snapshot.name.trim().ifEmpty {
            if (snapshot.isBluetooth) "Auriculares Bluetooth" else "Auriculares por cable"
        }
        val validBattery = snapshot.batteryPercent?.takeIf { it in 0..100 }

        val subtitle = when {
            snapshot.isConnected && validBattery != null -> "Conectado · Batería $validBattery%"
            snapshot.isConnected -> "Dispositivo de audio conectado"
            else -> "Dispositivo desconectado"
        }

        val compactLabel = when {
            !snapshot.isConnected -> "OFF"
            validBattery != null -> "$validBattery%"
            snapshot.isBluetooth -> "BT"
            else -> "AUX"
        }

        return IslandEvent(
            id = EVENT_ID_AUDIO_DEVICE,
            type = IslandEventType.AUDIO_DEVICE,
            title = cleanName,
            subtitle = subtitle,
            compactLabel = compactLabel,
            badge = IslandBadgeType.HEADPHONES,
            accentHighlight = snapshot.isConnected,
            timestampMs = timestampMs
        )
    }

    fun mapRingerModeEvent(
        mode: RingerModeValue,
        timestampMs: Long = 0L
    ): IslandEvent {
        val (title, compactLabel, badge) = when (mode) {
            RingerModeValue.NORMAL -> Triple("Sonido activado", "SONIDO", IslandBadgeType.SOUND_NORMAL)
            RingerModeValue.VIBRATE -> Triple("Modo vibración", "VIBR.", IslandBadgeType.SOUND_VIBRATE)
            RingerModeValue.SILENT -> Triple("Modo silencio", "SILENCIO", IslandBadgeType.SOUND_SILENT)
        }

        return IslandEvent(
            id = EVENT_ID_RINGER_MODE,
            type = IslandEventType.RINGER_MODE,
            title = title,
            subtitle = "Perfil de timbre actualizado",
            compactLabel = compactLabel,
            badge = badge,
            accentHighlight = mode == RingerModeValue.SILENT,
            timestampMs = timestampMs
        )
    }
}
