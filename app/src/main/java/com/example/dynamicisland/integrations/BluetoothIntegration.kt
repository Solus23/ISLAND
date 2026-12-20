package com.example.dynamicisland.integrations

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.BluetoothCategory
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager

class BluetoothIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val onStudioEvent: ((com.example.dynamicisland.studio.IslandEventType) -> Unit)? = null
) {
    private var registered = false
    private var enabled = true
    private val knownBatteryLevels = mutableMapOf<String, Int>()
    private val knownBatteryByName = mutableMapOf<String, Int>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!enabled || intent == null) return
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }

            when (intent.action) {
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    if (device != null && level in 0..100) {
                        knownBatteryLevels[device.address] = level
                        publishDevice(device, connected = true, battery = level)
                        onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.EARBUDS_BATTERY)
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)
                    if (device != null && bondState == BluetoothDevice.BOND_BONDED) {
                        onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.DEVICE_PAIRING)
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    if (device != null) {
                        publishDevice(device, connected = true, battery = knownBatteryLevels[device.address])
                        onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.BLUETOOTH_CONNECTED)
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (device != null) {
                        knownBatteryLevels.remove(device.address)
                        activityManager.removeActivity(activityIdFor(device.address))
                    }
                }
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_CONNECTION_STATE, -1)
                    if (device != null) {
                        if (state == BluetoothAdapter.STATE_CONNECTED) {
                            publishDevice(device, connected = true, battery = knownBatteryLevels[device.address])
                            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.BLUETOOTH_CONNECTED)
                        } else if (state == BluetoothAdapter.STATE_DISCONNECTED) {
                            knownBatteryLevels.remove(device.address)
                            activityManager.removeActivity(activityIdFor(device.address))
                        }
                    }
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(ACTION_BATTERY_LEVEL_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        registered = true
    }

    fun batteryLevelForDeviceName(deviceName: String): Int? =
        knownBatteryByName[deviceName.trim().lowercase()]

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
        activityManager.removeByType(ActivityType.BLUETOOTH)
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            activityManager.removeByType(ActivityType.BLUETOOTH)
        }
    }

    @SuppressLint("MissingPermission")
    private fun publishDevice(device: BluetoothDevice, connected: Boolean, battery: Int?) {
        if (!hasBluetoothPermission()) return
        val name = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: "Bluetooth Accessory"
        val deviceClass = runCatching { device.bluetoothClass?.deviceClass }.getOrNull()
        val category = classifyDevice(deviceClass)
        val validBattery = battery?.takeIf { it in 0..100 }
        if (validBattery != null) {
            knownBatteryByName[name.trim().lowercase()] = validBattery
        }

        activityManager.upsertActivity(
            IslandActivity.BluetoothDeviceActivity(
                id = activityIdFor(device.address),
                deviceName = name,
                category = category,
                isConnected = connected,
                batteryPercent = validBattery,
                priority = ActivityPriority.MEDIUM
            ),
            autoDismissAfterMs = 5500L
        )
    }

    private fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun classifyDevice(deviceClass: Int?): BluetoothCategory {
        return when (deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> BluetoothCategory.HEADPHONES
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> BluetoothCategory.SPEAKER
            BluetoothClass.Device.WEARABLE_WRIST_WATCH -> BluetoothCategory.WATCH
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> BluetoothCategory.CAR
            else -> BluetoothCategory.GENERIC
        }
    }

    private fun activityIdFor(address: String): String = "bt_$address"

    companion object {
        private const val ACTION_BATTERY_LEVEL_CHANGED =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL =
            "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
