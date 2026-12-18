package com.example.dynamicisland.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (context == null || action !in SUPPORTED_ACTIONS) return
        val app = context.applicationContext as? DynamicIslandApplication ?: return
        val pendingResult = goAsync()
        app.container.applicationScope.launch {
            try {
                val prefs = app.container.preferencesRepository.preferences.first()
                if (prefs.islandEnabled && (prefs.autoStartOnBoot || action == Intent.ACTION_MY_PACKAGE_REPLACED)) {
                    app.container.attemptSelfHealIfGranted()
                    app.container.requestNotificationListenerRebind()
                    app.container.syncOverlayServiceState(prefs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON"
        )
    }
}
