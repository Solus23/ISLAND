package com.example.dynamicisland.ai.expansion

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.security.SecureRandom

data class InterpreterConfig(
    val sourceLanguage: String = "Auto-Detect",
    val targetLanguage: String = "English",
    val speakTranslation: Boolean = true,
    val isActive: Boolean = false
) {
    fun buildPrompt(utterance: String): String =
        "Translate accurately from $sourceLanguage to $targetLanguage. Reply ONLY with the translation, preserving natural tone:\n$utterance"

    companion object {
        val supportedLanguages = listOf(
            "Auto-Detect", "English", "Hindi", "Bengali", "Spanish", "French", "Arabic", "Japanese", "Korean", "German"
        )
    }
}

data class PairedDeviceRecord(
    val id: String,
    val name: String,
    val syncTimers: Boolean = true,
    val syncMediaSummary: Boolean = true,
    val syncProfiles: Boolean = true,
    val syncPrivateNotifications: Boolean = false,
    val isConnected: Boolean = false,
    val lastSeenLabel: String = "Offline (same-LAN pairing required)"
)

/**
 * Feature 241 — Offline-first Cross-Device Island pairing & sync policy manager.
 * Generates one-time pairing codes and stores per-device sync consent rules locally.
 * Does NOT fabricate fake connected peers or upload private notifications by default.
 */
class CrossDeviceManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val random = SecureRandom()

    private val _pairingCode = MutableStateFlow(generateCode())
    val pairingCode: StateFlow<String> = _pairingCode.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedDeviceRecord>>(emptyList())
    val pairedDevices: StateFlow<List<PairedDeviceRecord>> = _pairedDevices.asStateFlow()

    private val _statusText = MutableStateFlow("Offline — ready for same-LAN pairing")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    fun regeneratePairingCode() {
        _pairingCode.value = generateCode()
        _statusText.value = "Generated new 6-digit pairing code"
    }

    fun disconnectAll() {
        _pairedDevices.update { list -> list.map { it.copy(isConnected = false) } }
        _statusText.value = "Disconnected all devices"
    }

    fun removeDevice(id: String) {
        _pairedDevices.update { it.filterNot { d -> d.id == id } }
        _statusText.value = "Removed paired device"
    }

    fun togglePrivateNotificationSync(id: String, enabled: Boolean) {
        _pairedDevices.update { list ->
            list.map { if (it.id == id) it.copy(syncPrivateNotifications = enabled) else it }
        }
    }

    private fun generateCode(): String {
        val code = 100000 + random.nextInt(900000)
        return code.toString()
    }

    companion object {
        private const val PREFS_NAME = "og_island_cross_device"
    }
}
