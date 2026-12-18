package com.example.dynamicisland.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? DynamicIslandApplication ?: return
        val pendingResult = goAsync()
        app.container.applicationScope.launch {
            try {
                val prefs = app.container.preferencesRepository.preferences.first()
                if (prefs.islandEnabled && prefs.autoStartOnBoot &&
                    app.container.permissionManager.readSnapshot().overlayGranted
                ) {
                    app.container.syncOverlayServiceState(prefs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
