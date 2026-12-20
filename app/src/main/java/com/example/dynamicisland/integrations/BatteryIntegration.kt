package com.example.dynamicisland.integrations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import kotlin.math.abs
import kotlin.math.roundToInt

data class BatteryTelemetry(
    val chargingWatts: Float? = null,
    val currentMa: Int? = null,
    val voltageVolts: Float? = null,
    val temperatureC: Float? = null
)

class BatteryIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val onStudioEvent: ((com.example.dynamicisland.studio.IslandEventType) -> Unit)? = null
) {
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private var registered = false
    private var enableCharging: Boolean = true
    private var enableBatteryAlerts: Boolean = true
    private var enableTelemetry: Boolean = true
    private var lastChargingState: Boolean? = null
    private var lastLowNotified: Boolean = false
    private var lastFullNotified: Boolean = false
    private var dismissedWhileCharging: Boolean = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryIntent(intent)
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> {
                    val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    if (sticky != null) handleBatteryIntent(sticky)
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val sticky = context.registerReceiver(receiver, filter)
        registered = true
        if (sticky != null) {
            handleBatteryIntent(sticky)
        }
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
        activityManager.removeByType(ActivityType.BATTERY)
    }

    fun updatePreferences(
        chargingEnabled: Boolean,
        batteryAlertsEnabled: Boolean,
        telemetryEnabled: Boolean = true
    ) {
        enableCharging = chargingEnabled
        enableBatteryAlerts = batteryAlertsEnabled
        enableTelemetry = telemetryEnabled
        if (!chargingEnabled && !batteryAlertsEnabled) {
            activityManager.removeByType(ActivityType.BATTERY)
        }
    }

    fun onUserDismissed() {
        if (lastChargingState == true) {
            dismissedWhileCharging = true
        }
    }

    internal fun evaluateBatteryUpdate(
        percentage: Int,
        isCharging: Boolean,
        isFull: Boolean,
        pluggedType: Int,
        telemetry: BatteryTelemetry = BatteryTelemetry()
    ) {
        val isLow = percentage in 1..20 && !isCharging
        val sourceLabel = when (pluggedType) {
            BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Battery"
        }

        val resolvedTelemetry = if (enableTelemetry) telemetry else BatteryTelemetry()
        val chargingTransition = lastChargingState != null && lastChargingState != isCharging
        lastChargingState = isCharging
        if (chargingTransition || !isCharging) {
            dismissedWhileCharging = false
        }

        val batterySaver = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        if (isCharging && enableCharging && !dismissedWhileCharging && (chargingTransition || !isFull)) {
            lastLowNotified = false
            val priority = if (chargingTransition) ActivityPriority.HIGH else ActivityPriority.LOW
            activityManager.upsertActivity(
                IslandActivity.BatteryStatus(
                    percentage = percentage,
                    isCharging = true,
                    isFull = isFull,
                    isLow = false,
                    sourceLabel = sourceLabel,
                    chargingWatts = resolvedTelemetry.chargingWatts,
                    currentMa = resolvedTelemetry.currentMa,
                    voltageVolts = resolvedTelemetry.voltageVolts,
                    temperatureC = resolvedTelemetry.temperatureC,
                    isBatterySaver = batterySaver
                ).copy(priority = priority),
                autoDismissAfterMs = if (chargingTransition) 5000L else 6000L
            )
            if (chargingTransition) {
                onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.CHARGING_START)
            }
            return
        }

        if (!isCharging && chargingTransition) {
            lastFullNotified = false
            activityManager.removeByType(ActivityType.BATTERY)
        }

        if (isFull && isCharging && enableBatteryAlerts && !lastFullNotified) {
            lastFullNotified = true
            activityManager.upsertActivity(
                IslandActivity.BatteryStatus(
                    percentage = percentage,
                    isCharging = true,
                    isFull = true,
                    isLow = false,
                    sourceLabel = "Fully Charged",
                    chargingWatts = resolvedTelemetry.chargingWatts,
                    currentMa = resolvedTelemetry.currentMa,
                    voltageVolts = resolvedTelemetry.voltageVolts,
                    temperatureC = resolvedTelemetry.temperatureC,
                    priority = ActivityPriority.MEDIUM
                ),
                autoDismissAfterMs = 5000L
            )
            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.BATTERY_FULL)
            return
        }

        if (isLow && enableBatteryAlerts && !lastLowNotified) {
            lastLowNotified = true
            activityManager.upsertActivity(
                IslandActivity.BatteryStatus(
                    percentage = percentage,
                    isCharging = false,
                    isFull = false,
                    isLow = true,
                    sourceLabel = "Low Battery",
                    voltageVolts = resolvedTelemetry.voltageVolts,
                    temperatureC = resolvedTelemetry.temperatureC,
                    isBatterySaver = batterySaver,
                    priority = ActivityPriority.HIGH
                ),
                autoDismissAfterMs = 6000L
            )
            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.BATTERY_LOW)
        }
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val percentage = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || (percentage >= 100 && isCharging)

        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val tempTenthsC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val rawCurrent = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull() ?: Int.MIN_VALUE

        val telemetry = computeChargingTelemetry(
            rawCurrentNow = rawCurrent,
            voltageMv = voltageMv,
            tempTenthsC = tempTenthsC,
            isCharging = isCharging
        )

        evaluateBatteryUpdate(
            percentage = percentage,
            isCharging = isCharging,
            isFull = isFull,
            pluggedType = plugged,
            telemetry = telemetry
        )
    }

    companion object {
        /**
         * Computes real battery telemetry strictly from OS-reported values.
         * Normalizes OEM quirks where CURRENT_NOW is reported in µA vs mA, and omits
         * wattage whenever the hardware reports zero or unsupported sentinel values.
         */
        fun computeChargingTelemetry(
            rawCurrentNow: Int,
            voltageMv: Int,
            tempTenthsC: Int,
            isCharging: Boolean
        ): BatteryTelemetry {
            val volts = if (voltageMv in 2500..25_000) voltageMv / 1000f else null
            val tempC = if (tempTenthsC in -100..900) tempTenthsC / 10f else null

            val validCurrent = rawCurrentNow != Int.MIN_VALUE &&
                rawCurrentNow != Int.MAX_VALUE &&
                rawCurrentNow != 0
            val absRaw = if (validCurrent) abs(rawCurrentNow.toLong()) else 0L
            // Values >= 10,000 are microamps (standard Android API); smaller values are OEM mA
            val currentMa = if (validCurrent && absRaw < 25_000_000L) {
                val ma = if (absRaw >= 10_000L) (absRaw / 1000.0).roundToInt() else absRaw.toInt()
                ma.takeIf { it in 10..25_000 }
            } else {
                null
            }

            val watts = if (isCharging && currentMa != null && volts != null) {
                val computed = (currentMa / 1000f) * volts
                if (computed in 0.2f..240f) computed else null
            } else {
                null
            }

            return BatteryTelemetry(
                chargingWatts = watts,
                currentMa = if (isCharging) currentMa else null,
                voltageVolts = volts,
                temperatureC = tempC
            )
        }
    }
}
