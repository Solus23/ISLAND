package com.example.dynamicisland.integrations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager

class BatteryIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager
) {
    private var registered = false
    private var enableCharging: Boolean = true
    private var enableBatteryAlerts: Boolean = true
    private var lastChargingState: Boolean? = null
    private var lastLowNotified: Boolean = false
    private var lastFullNotified: Boolean = false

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

    fun updatePreferences(chargingEnabled: Boolean, batteryAlertsEnabled: Boolean) {
        enableCharging = chargingEnabled
        enableBatteryAlerts = batteryAlertsEnabled
        if (!chargingEnabled && !batteryAlertsEnabled) {
            activityManager.removeByType(ActivityType.BATTERY)
        }
    }

    internal fun evaluateBatteryUpdate(
        percentage: Int,
        isCharging: Boolean,
        isFull: Boolean,
        pluggedType: Int
    ) {
        val isLow = percentage in 1..20 && !isCharging
        val sourceLabel = when (pluggedType) {
            BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Battery"
        }

        val chargingTransition = lastChargingState != null && lastChargingState != isCharging
        lastChargingState = isCharging

        if (isCharging && enableCharging && (chargingTransition || !isFull)) {
            lastLowNotified = false
            val priority = if (chargingTransition) ActivityPriority.HIGH else ActivityPriority.LOW
            activityManager.upsertActivity(
                IslandActivity.BatteryStatus(
                    percentage = percentage,
                    isCharging = true,
                    isFull = isFull,
                    isLow = false,
                    sourceLabel = sourceLabel
                ).copy(priority = priority),
                autoDismissAfterMs = if (chargingTransition) 4500L else 6000L
            )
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
                    priority = ActivityPriority.MEDIUM
                ),
                autoDismissAfterMs = 5000L
            )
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
                    priority = ActivityPriority.HIGH
                ),
                autoDismissAfterMs = 6000L
            )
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
        evaluateBatteryUpdate(
            percentage = percentage,
            isCharging = isCharging,
            isFull = isFull,
            pluggedType = plugged
        )
    }
}
