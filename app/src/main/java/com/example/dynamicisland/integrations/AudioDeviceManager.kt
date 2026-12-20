package com.example.dynamicisland.integrations

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ConnectedAudioDevice(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isWireless: Boolean,
    val isActiveCommunication: Boolean,
    val batteryPercent: Int? = null
)

/**
 * Feature 176 — Real Android Audio Device Manager.
 * Enumerates connected output devices strictly via AudioManager.getDevices(GET_DEVICES_OUTPUTS),
 * attaches battery % only when reported by BluetoothIntegration broadcasts, and supports
 * communication-device switching (API 31+) or opening the system Bluetooth settings panel.
 */
class AudioDeviceManager(
    private val context: Context,
    private val bluetoothBatteryLookup: (String) -> Int? = { null }
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _devices = MutableStateFlow<List<ConnectedAudioDevice>>(emptyList())
    val devices: StateFlow<List<ConnectedAudioDevice>> = _devices.asStateFlow()

    private val _statusMessage = MutableStateFlow("Tap refresh to scan connected audio outputs")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    fun refresh(): List<ConnectedAudioDevice> {
        val am = audioManager ?: run {
            _statusMessage.value = "AudioManager unavailable on this device."
            return emptyList()
        }
        val activeCommId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.communicationDevice?.id }.getOrNull()
        } else {
            null
        }
        val rawDevices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }
            .getOrDefault(emptyArray())

        val mapped = rawDevices.mapNotNull { info ->
            val typeLabel = classifyLabel(info.type) ?: return@mapNotNull null
            val productName = info.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: typeLabel
            val isWireless = info.type in WIRELESS_TYPES
            val battery = if (isWireless) {
                bluetoothBatteryLookup(productName)
            } else null
            ConnectedAudioDevice(
                id = info.id,
                name = productName,
                typeLabel = typeLabel,
                isWireless = isWireless,
                isActiveCommunication = activeCommId != null && info.id == activeCommId,
                batteryPercent = battery?.takeIf { it in 0..100 }
            )
        }.distinctBy { "${it.name}:${it.typeLabel}" }
            .sortedWith(compareByDescending<ConnectedAudioDevice> { it.isWireless }.thenByDescending { it.isActiveCommunication })

        _devices.value = mapped
        _statusMessage.value = if (mapped.isEmpty()) {
            "No output devices reported by Android."
        } else {
            "${mapped.size} audio output${if (mapped.size == 1) "" else "s"} connected"
        }
        return mapped
    }

    fun selectCommunicationDevice(deviceId: Int): Boolean {
        val am = audioManager ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            _statusMessage.value = "Android 12+ required for direct audio switching — opening Bluetooth settings."
            openSystemBluetoothSettings()
            return false
        }
        val target = runCatching {
            am.availableCommunicationDevices.firstOrNull { it.id == deviceId }
        }.getOrNull()
        if (target == null) {
            _statusMessage.value = "Media A2DP switching requires system settings — opening Bluetooth settings."
            openSystemBluetoothSettings()
            return false
        }
        val ok = runCatching { am.setCommunicationDevice(target) }.getOrDefault(false)
        _statusMessage.value = if (ok) {
            "Switched active call/comm audio to ${target.productName ?: "selected device"}"
        } else {
            "System denied audio route switch."
        }
        refresh()
        return ok
    }

    fun openSystemBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun classifyLabel(type: Int): String? = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Call"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE Earbuds"
        AudioDeviceInfo.TYPE_BLE_SPEAKER -> "BLE Speaker"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
        AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset"
        AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
        else -> null
    }

    companion object {
        private val WIRELESS_TYPES = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER
        )
    }
}
