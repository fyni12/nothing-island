package com.fyno.nothing_island.service.system

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import com.fyno.nothing_island.island.IslandStateManager
import com.fyno.nothing_island.system.PermissionStatusChecker
import kotlin.math.abs

/**
 * 100% event-driven system hardware/OS event monitor.
 *
 * Battery-efficiency guarantees:
 * - Zero polling loops or timers.
 * - Does NOT register a continuous `ACTION_BATTERY_CHANGED` receiver (which wakes on every 1% drop);
 *   instead it only listens to `ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED` and reads the
 *   sticky battery snapshot once on demand.
 * - Ignores initial sticky broadcasts on registration for headset/ringer to avoid spurious popups.
 */
class SystemEventsMonitor(
    private val context: Context,
    private val stateManager: IslandStateManager
) {

    private var registered = false
    private var lastRingerMode: Int? = null
    private var lastWiredHeadsetState: Int? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_POWER_CONNECTED -> handlePowerChanged(connected = true)
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerChanged(connected = false)
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothAcl(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothAcl(intent, connected = false)
                AudioManager.ACTION_HEADSET_PLUG -> handleHeadsetPlug(intent, isInitialStickyBroadcast)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerModeChanged(intent, isInitialStickyBroadcast)
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun start() {
        if (registered) return

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        lastRingerMode = audioManager?.ringerMode
        lastWiredHeadsetState = null

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // All listened actions are protected system broadcasts; keep receiver non-exported
            // so third-party apps cannot spoof intents.
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        registered = true
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun handlePowerChanged(connected: Boolean) {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = SystemEventMapper.calculateBatteryPercent(level, scale)

        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isWireless = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
        val isAc = plugged == BatteryManager.BATTERY_PLUGGED_AC
        val isFastCharging = connected && detectFastCharging(isAc = isAc, batteryIntent = batteryIntent)

        val event = SystemEventMapper.mapChargingEvent(
            snapshot = ChargingSnapshot(
                connected = connected,
                batteryPercent = percent,
                isFastCharging = isFastCharging,
                isWireless = isWireless
            ),
            timestampMs = System.currentTimeMillis()
        )
        stateManager.postEvent(event)
    }

    private fun detectFastCharging(isAc: Boolean, batteryIntent: Intent?): Boolean {
        if (!isAc) return false
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentMicroAmps = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE && it != 0 }
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        if (currentMicroAmps != null && voltageMv > 0) {
            // Power in watts = (|uA| / 1_000_000) * (mV / 1_000)
            val watts = (abs(currentMicroAmps.toDouble()) * voltageMv.toDouble()) / 1_000_000_000.0
            if (watts >= 12.0) return true
        }
        return false
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetoothAcl(intent: Intent, connected: Boolean) {
        val device = extractBluetoothDevice(intent) ?: return
        val hasBtPermission = PermissionStatusChecker.isBluetoothConnectGranted(context)

        // Filter out non-audio Bluetooth peripherals (e.g. keyboards/watches) when device class is readable
        if (hasBtPermission) {
            val majorClass = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
            if (majorClass != null &&
                majorClass != BluetoothClass.Device.Major.AUDIO_VIDEO &&
                majorClass != BluetoothClass.Device.Major.UNCATEGORIZED
            ) {
                return
            }
        }

        val deviceName = if (hasBtPermission) {
            runCatching { device.name }.getOrNull().orEmpty()
        } else {
            ""
        }

        val batteryPercent = if (connected && hasBtPermission) {
            readBluetoothBatteryLevel(device)
        } else {
            null
        }

        val event = SystemEventMapper.mapAudioDeviceEvent(
            snapshot = AudioDeviceSnapshot(
                name = deviceName,
                isConnected = connected,
                isBluetooth = true,
                batteryPercent = batteryPercent
            ),
            timestampMs = System.currentTimeMillis()
        )
        stateManager.postEvent(event)
    }

    private fun handleHeadsetPlug(intent: Intent, isInitialSticky: Boolean) {
        val state = intent.getIntExtra("state", -1)
        if (state != 0 && state != 1) return

        if (isInitialSticky) {
            lastWiredHeadsetState = state
            return
        }
        if (lastWiredHeadsetState == state) return
        lastWiredHeadsetState = state

        val name = intent.getStringExtra("name").orEmpty()
        val event = SystemEventMapper.mapAudioDeviceEvent(
            snapshot = AudioDeviceSnapshot(
                name = name,
                isConnected = state == 1,
                isBluetooth = false,
                batteryPercent = null
            ),
            timestampMs = System.currentTimeMillis()
        )
        stateManager.postEvent(event)
    }

    private fun handleRingerModeChanged(intent: Intent, isInitialSticky: Boolean) {
        val ringerMode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
        if (ringerMode == -1) return

        if (isInitialSticky) {
            lastRingerMode = ringerMode
            return
        }
        if (lastRingerMode == ringerMode) return
        lastRingerMode = ringerMode

        val mappedMode = when (ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> RingerModeValue.NORMAL
            AudioManager.RINGER_MODE_VIBRATE -> RingerModeValue.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> RingerModeValue.SILENT
            else -> return
        }

        stateManager.postEvent(
            SystemEventMapper.mapRingerModeEvent(
                mode = mappedMode,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun readBluetoothBatteryLevel(device: BluetoothDevice): Int? {
        return runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            level.takeIf { it in 0..100 }
        }.getOrNull()
    }
}
